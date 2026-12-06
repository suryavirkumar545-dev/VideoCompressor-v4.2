package com.nh.videocompressor.compress

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Real on-device transcoding with AndroidX Media3 Transformer (Apache-2.0, uses the device's
 * hardware MediaCodec encoders). Output: MP4 with H.264 video and AAC audio.
 *
 * Transformer must be used from a thread with a Looper, so the job runs on the main thread;
 * the actual encoding happens on Transformer's own background threads.
 */
@UnstableApi
class Media3CompressionEngine(private val context: Context) : CompressionEngine {

    override suspend fun compress(request: CompressionRequest, onProgress: (Int) -> Unit) {
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<Unit> { cont ->
                val handler = Handler(Looper.getMainLooper())
                val holder = ProgressHolder()
                var transformer: Transformer? = null

                val poller = object : Runnable {
                    override fun run() {
                        val t = transformer ?: return
                        if (t.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(holder.progress.coerceIn(0, 100))
                        }
                        handler.postDelayed(this, 300)
                    }
                }

                val listener = object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        handler.removeCallbacks(poller)
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        handler.removeCallbacks(poller)
                        if (cont.isActive) {
                            cont.resumeWithException(CompressionException(friendly(exportException), exportException))
                        }
                    }
                }

                try {
                    val encoderFactory = DefaultEncoderFactory.Builder(context)
                        .setRequestedVideoEncoderSettings(
                            VideoEncoderSettings.Builder().setBitrate(request.videoBitrate).build()
                        )
                        .build()

                    val t = Transformer.Builder(context)
                        .setVideoMimeType(MimeTypes.VIDEO_H264)
                        .setAudioMimeType(MimeTypes.AUDIO_AAC)
                        .setEncoderFactory(encoderFactory)
                        .addListener(listener)
                        .build()
                    transformer = t

                    val videoEffects = mutableListOf<Effect>()
                    request.outputHeight?.let { videoEffects += Presentation.createForHeight(it) }

                    val edited = EditedMediaItem.Builder(MediaItem.fromUri(request.sourceUri))
                        .setRemoveAudio(request.removeAudio)
                        .setEffects(Effects(emptyList(), videoEffects))
                        .build()

                    cont.invokeOnCancellation {
                        handler.post {
                            handler.removeCallbacks(poller)
                            try { t.cancel() } catch (_: Exception) {}
                        }
                    }

                    t.start(edited, request.outputPath)
                    handler.post(poller)
                } catch (e: Exception) {
                    handler.removeCallbacks(poller)
                    if (cont.isActive) cont.resumeWithException(CompressionException(friendly(e), e))
                }
            }
        }
    }

    private fun friendly(e: Throwable): String {
        if (e is ExportException) {
            return when (e.errorCode) {
                ExportException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
                    "This video's format is not supported by this device's decoder."
                ExportException.ERROR_CODE_ENCODING_FORMAT_UNSUPPORTED ->
                    "This device cannot encode H.264 at the selected settings. Try a lower resolution."
                else -> "Compression failed (${e.errorCodeName})."
            }
        }
        return e.message?.let { "Compression failed: $it" } ?: "Compression failed."
    }
}
