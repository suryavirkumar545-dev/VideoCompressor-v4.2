package com.nh.videocompressor.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads videos already on the device (MediaStore / system picker). Nothing is copied or uploaded. */
class MediaRepository(private val context: Context) {

    /** Lists device videos via MediaStore, newest first. Requires the media permission. */
    suspend fun queryDeviceVideos(): List<VideoInfo> = withContext(Dispatchers.IO) {
        val list = mutableListOf<VideoInfo>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME
        )
        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection, null, null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { c ->
                val id = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val name = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val dur = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val w = c.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val h = c.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val size = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val bucket = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                while (c.moveToNext()) {
                    val sizeBytes = c.getLong(size)
                    if (sizeBytes <= 0L) continue
                    list += VideoInfo(
                        uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, c.getLong(id)),
                        name = c.getString(name) ?: "video",
                        durationMs = c.getLong(dur),
                        width = c.getInt(w),
                        height = c.getInt(h),
                        sizeBytes = sizeBytes,
                        bucket = c.getString(bucket)
                    )
                }
            }
        } catch (e: SecurityException) {
            return@withContext emptyList()
        } catch (e: Exception) {
            return@withContext emptyList()
        }
        list
    }

    /**
     * Inspects the real file: tracks, size, duration, rotation, bitrate, frame rate.
     * Returns null when the file is not a readable video.
     */
    suspend fun probe(uri: Uri, bucket: String? = null): VideoInfo? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            if (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) != "yes") {
                return@withContext null
            }
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            var w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            var h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) { val t = w; w = h; h = t }
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
            var fps = if (Build.VERSION.SDK_INT >= 23)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull() ?: 0f
            else 0f
            if (fps <= 0f && Build.VERSION.SDK_INT >= 28 && duration > 0) {
                val frames = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)?.toLongOrNull() ?: 0L
                if (frames > 0) fps = frames * 1000f / duration
            }
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
            val (name, size) = queryNameAndSize(uri)
            if (w <= 0 || h <= 0 || duration <= 0 || size <= 0) return@withContext null
            VideoInfo(uri, name, duration, w, h, size, bitrate, fps, hasAudio, bucket)
        } catch (e: Exception) {
            null
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
    }

    private fun queryNameAndSize(uri: Uri): Pair<String, Long> {
        var name = "video.mp4"
        var size = -1L
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val s = c.getColumnIndex(OpenableColumns.SIZE)
                    if (n >= 0) c.getString(n)?.let { name = it }
                    if (s >= 0 && !c.isNull(s)) size = c.getLong(s)
                }
            }
            if (size <= 0) {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { size = it.length }
            }
        } catch (_: Exception) {
        }
        return name to size
    }
}
