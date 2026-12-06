package com.nh.videocompressor

import android.app.Application
import android.media.MediaCodecList
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.nh.videocompressor.compress.CompressionEngine
import com.nh.videocompressor.compress.CompressionException
import com.nh.videocompressor.compress.CompressionRequest
import com.nh.videocompressor.compress.CompressionService
import com.nh.videocompressor.compress.Media3CompressionEngine
import com.nh.videocompressor.compress.PresetMapper
import com.nh.videocompressor.compress.SizeUtils
import com.nh.videocompressor.data.AppSettings
import com.nh.videocompressor.data.CompressedVideo
import com.nh.videocompressor.data.CompressionOptions
import com.nh.videocompressor.data.CompressionResult
import com.nh.videocompressor.data.JobState
import com.nh.videocompressor.data.MediaRepository
import com.nh.videocompressor.data.OutputRepository
import com.nh.videocompressor.data.QualityPreset
import com.nh.videocompressor.data.ResolutionOption
import com.nh.videocompressor.data.SettingsRepository
import com.nh.videocompressor.data.VideoInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(UnstableApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {

    val media = MediaRepository(app)
    val outputs = OutputRepository(app)
    private val settingsRepo = SettingsRepository(app)
    private val engine: CompressionEngine = Media3CompressionEngine(app)

    val settings: StateFlow<AppSettings> = settingsRepo.settings

    private val _selected = MutableStateFlow<VideoInfo?>(null)
    val selected: StateFlow<VideoInfo?> = _selected.asStateFlow()

    private val _options = MutableStateFlow(CompressionOptions())
    val options: StateFlow<CompressionOptions> = _options.asStateFlow()

    private val _job = MutableStateFlow<JobState>(JobState.Idle)
    val job: StateFlow<JobState> = _job.asStateFlow()

    private val _compressed = MutableStateFlow<List<CompressedVideo>>(emptyList())
    val compressed: StateFlow<List<CompressedVideo>> = _compressed.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var jobHandle: Job? = null

    fun toast(msg: String) { _messages.tryEmit(msg) }

    // ---------- Startup ----------

    /** Initialization + dependency checks for the splash screen. Returns false if no H.264 encoder exists. */
    suspend fun runStartupChecks(): Boolean = withContext(Dispatchers.IO) {
        // Delete leftovers from a job that was interrupted by a process death.
        if (_job.value !is JobState.Running) outputs.clearTemp()
        outputs.outputDir.mkdirs()
        try {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals("video/avc", ignoreCase = true) }
            }
        } catch (e: Exception) {
            true
        }
    }

    // ---------- Settings ----------

    fun updateSettings(transform: (AppSettings) -> AppSettings) = settingsRepo.update(transform)

    // ---------- Selection ----------

    /** Probes the chosen file; on success makes it the current video and applies default options. */
    fun selectVideo(uri: Uri, bucket: String?, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val info = media.probe(uri, bucket)
            if (info == null) {
                toast("This file could not be read as a video.")
                onDone(false)
                return@launch
            }
            _selected.value = info
            val s = settings.value
            val short = minOf(info.width, info.height)
            val res = if (s.resolution.shortSide != null && s.resolution.shortSide < short) s.resolution else ResolutionOption.ORIGINAL
            _options.value = CompressionOptions(
                preset = s.preset, resolution = res,
                removeAudio = s.removeAudio, customBitrateKbps = s.customBitrateKbps
            )
            onDone(true)
        }
    }

    fun setPreset(p: QualityPreset) { _options.value = _options.value.copy(preset = p) }
    fun setResolution(r: ResolutionOption) { _options.value = _options.value.copy(resolution = r) }
    fun setRemoveAudio(b: Boolean) { _options.value = _options.value.copy(removeAudio = b) }
    fun setCustomBitrate(kbps: Int) { _options.value = _options.value.copy(customBitrateKbps = kbps) }

    // ---------- Compression ----------

    fun startCompression() {
        val video = _selected.value ?: return
        if (_job.value is JobState.Running) return // prevent duplicate jobs

        val opts = _options.value
        val spec = video.spec
        val estimate = PresetMapper.estimateBytes(spec, opts)
        val needed = (estimate * 1.3).toLong() + 30L * 1024 * 1024
        if (outputs.freeBytes() < needed) {
            _job.value = JobState.Failed(
                "Not enough free storage. About ${SizeUtils.formatBytes(needed)} is needed; " +
                    "${SizeUtils.formatBytes(outputs.freeBytes())} is available."
            )
            return
        }

        val (outW, outH) = PresetMapper.outputSize(spec, opts.resolution)
        val resizing = opts.resolution.shortSide != null &&
            opts.resolution.shortSide < minOf(video.width, video.height)
        val temp: File = outputs.newTempFile()
        val request = CompressionRequest(
            sourceUri = video.uri,
            outputPath = temp.absolutePath,
            videoBitrate = PresetMapper.videoBitrate(spec, opts),
            outputHeight = if (resizing) outH else null,
            removeAudio = opts.removeAudio || !video.hasAudio
        )
        val srcLabel = "${video.name} • ${SizeUtils.formatBytes(video.sizeBytes)}"
        val dstLabel = "${video.name.substringBeforeLast('.')}_compressed.mp4"

        _job.value = JobState.Running(0, "Preparing…", srcLabel, dstLabel)
        CompressionService.start(getApplication())

        jobHandle = viewModelScope.launch {
            try {
                engine.compress(request) { p ->
                    _job.value = JobState.Running(p, "Compressing with high quality settings…", srcLabel, dstLabel)
                }
                _job.value = JobState.Running(100, "Checking the compressed file…", srcLabel, dstLabel)
                val check = outputs.validate(temp)
                if (!check.ok) {
                    temp.delete()
                    _job.value = JobState.Failed(check.reason ?: "The output file is not valid.")
                } else {
                    val finalFile = outputs.commit(temp, video.name)
                    _job.value = JobState.Success(
                        CompressionResult(
                            file = finalFile,
                            name = finalFile.name,
                            originalBytes = video.sizeBytes,
                            compressedBytes = finalFile.length(),
                            durationMs = video.durationMs,
                            width = if (resizing) outW else video.width,
                            height = if (resizing) outH else video.height
                        )
                    )
                    refreshCompressed()
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable) { temp.delete() }
                _job.value = JobState.Idle
                throw e
            } catch (e: CompressionException) {
                temp.delete()
                _job.value = JobState.Failed(e.message ?: "Compression failed.")
            } catch (e: Exception) {
                temp.delete()
                _job.value = JobState.Failed("Compression failed: ${e.message ?: "unknown error"}")
            } finally {
                CompressionService.stop(getApplication())
            }
        }
    }

    fun cancelCompression() { jobHandle?.cancel() }

    fun resetJob() {
        if (_job.value !is JobState.Running) _job.value = JobState.Idle
    }

    // ---------- My Videos ----------

    fun refreshCompressed() {
        viewModelScope.launch { _compressed.value = outputs.list() }
    }

    fun deleteVideo(v: CompressedVideo) {
        viewModelScope.launch {
            if (outputs.delete(v.file)) toast("Deleted") else toast("Could not delete the file")
            refreshCompressed()
        }
    }

    fun renameVideo(v: CompressedVideo, newName: String) {
        viewModelScope.launch {
            if (outputs.rename(v.file, newName) != null) toast("Renamed")
            else toast("Could not rename (empty name or file already exists)")
            refreshCompressed()
        }
    }

    fun saveToGallery(file: File) {
        viewModelScope.launch {
            if (outputs.saveToGallery(file)) toast("Saved to Movies/VideoCompressor")
            else toast("Could not save to gallery")
        }
    }

    fun clearTemp() {
        if (_job.value is JobState.Running) {
            toast("Wait until the current compression finishes")
            return
        }
        viewModelScope.launch {
            val freed = outputs.clearTemp()
            toast("Cleared ${SizeUtils.formatBytes(freed)} of temporary files")
        }
    }
}
