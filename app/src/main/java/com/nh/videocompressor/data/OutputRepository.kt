package com.nh.videocompressor.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.nh.videocompressor.compress.OutputValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Owns compressed outputs (app-specific storage) and temporary job files. */
class OutputRepository(private val context: Context) {

    val outputDir: File =
        File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir, "compressed")
            .apply { mkdirs() }

    private val tempDir: File = File(context.cacheDir, "tmp").apply { mkdirs() }

    fun newTempFile(): File {
        tempDir.mkdirs()
        return File(tempDir, "job_${System.currentTimeMillis()}.mp4")
    }

    /** Free bytes on the volume that will hold the output. */
    fun freeBytes(): Long = try {
        StatFs(outputDir.path).availableBytes
    } catch (e: Exception) {
        Long.MAX_VALUE
    }

    /** Moves a validated temp file into the output folder with a unique "<name>_compressed.mp4" name. */
    suspend fun commit(temp: File, sourceName: String): File = withContext(Dispatchers.IO) {
        outputDir.mkdirs()
        val base = sourceName.substringBeforeLast('.', sourceName)
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "video" }
        var target = File(outputDir, "${base}_compressed.mp4")
        var i = 1
        while (target.exists()) {
            target = File(outputDir, "${base}_compressed_$i.mp4"); i++
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = false)
            temp.delete()
        }
        target
    }

    /** Checks the output is a readable video with a real duration. */
    suspend fun validate(file: File): OutputValidator.Result = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext OutputValidator.evaluate(false, 0, 0, false)
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(file.absolutePath)
            val hasVideo = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
            val duration = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            OutputValidator.evaluate(true, file.length(), duration, hasVideo)
        } catch (e: Exception) {
            OutputValidator.Result(false, "The output file could not be read.")
        } finally {
            try { r.release() } catch (_: Exception) {}
        }
    }

    suspend fun list(): List<CompressedVideo> = withContext(Dispatchers.IO) {
        val files = outputDir.listFiles { f -> f.isFile && f.extension.equals("mp4", true) } ?: emptyArray()
        files.mapNotNull { f ->
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(f.absolutePath)
                if (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) != "yes") return@mapNotNull null
                val dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                var w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                var h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                if (rot == 90 || rot == 270) { val t = w; w = h; h = t }
                CompressedVideo(f, f.name, dur, w, h, f.length(), f.lastModified())
            } catch (e: Exception) {
                null
            } finally {
                try { r.release() } catch (_: Exception) {}
            }
        }
    }

    suspend fun delete(file: File): Boolean = withContext(Dispatchers.IO) { file.delete() }

    /** Renames within the output folder. Returns the new file or null (invalid / already exists). */
    suspend fun rename(file: File, newBaseName: String): File? = withContext(Dispatchers.IO) {
        val clean = newBaseName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").removeSuffix(".mp4")
        if (clean.isBlank()) return@withContext null
        val target = File(file.parentFile, "$clean.mp4")
        if (target.exists()) return@withContext null
        if (file.renameTo(target)) target else null
    }

    /** Deletes leftover temp files. Returns bytes freed. */
    suspend fun clearTemp(): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        tempDir.listFiles()?.forEach { f ->
            freed += f.length()
            f.delete()
        }
        freed
    }

    fun tempSize(): Long = tempDir.listFiles()?.sumOf { it.length() } ?: 0L

    fun shareIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Share video").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Copies the video to Movies/VideoCompressor so it shows up in the gallery. */
    suspend fun saveToGallery(file: File): Boolean = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/VideoCompressor")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri: Uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                try {
                    resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                        ?: return@withContext false
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    true
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    false
                }
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "VideoCompressor")
                dir.mkdirs()
                val target = File(dir, file.name)
                file.copyTo(target, overwrite = true)
                MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf("video/mp4"), null)
                true
            }
        } catch (e: Exception) {
            false
        }
    }
}
