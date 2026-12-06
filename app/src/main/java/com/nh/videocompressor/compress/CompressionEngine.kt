package com.nh.videocompressor.compress

import android.net.Uri

class CompressionException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Everything an engine needs to run one job. */
data class CompressionRequest(
    val sourceUri: Uri,
    val outputPath: String,
    val videoBitrate: Int,
    val outputHeight: Int?,   // null = keep original size
    val removeAudio: Boolean
)

/** Abstraction so another engine (e.g. FFmpeg) can be plugged in later. */
interface CompressionEngine {
    /**
     * Transcodes the video. Suspends until finished; cancelling the coroutine cancels the encoder.
     * [onProgress] receives real progress (0..100) reported by the encoder.
     * Throws [CompressionException] on failure.
     */
    suspend fun compress(request: CompressionRequest, onProgress: (Int) -> Unit)
}
