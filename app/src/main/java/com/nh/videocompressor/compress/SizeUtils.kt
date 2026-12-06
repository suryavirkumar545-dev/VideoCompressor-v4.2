package com.nh.videocompressor.compress

import java.util.Locale

object SizeUtils {
    /** (original - compressed) / original * 100. Null when the numbers are not meaningful. */
    fun savedPercent(originalBytes: Long, compressedBytes: Long): Double? {
        if (originalBytes <= 0L || compressedBytes < 0L) return null
        return (originalBytes - compressedBytes).toDouble() / originalBytes * 100.0
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "—"
        val kb = 1024.0
        val mb = kb * 1024
        val gb = mb * 1024
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatDuration(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }
}

/** Decides whether a finished output file can be trusted. Pure logic for unit testing. */
object OutputValidator {
    data class Result(val ok: Boolean, val reason: String? = null)

    fun evaluate(exists: Boolean, sizeBytes: Long, durationMs: Long, hasVideo: Boolean): Result = when {
        !exists -> Result(false, "The output file was not created.")
        sizeBytes <= 0L -> Result(false, "The output file is empty.")
        !hasVideo -> Result(false, "The output file has no video track.")
        durationMs <= 0L -> Result(false, "The output file is not readable.")
        else -> Result(true)
    }
}
