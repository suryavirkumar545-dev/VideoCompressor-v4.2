package com.nh.videocompressor.data

import android.net.Uri
import com.nh.videocompressor.compress.SourceSpec
import java.io.File

enum class QualityPreset(val label: String, val description: String) {
    HIGH("High Quality", "More detail, larger file"),
    BALANCED("Balanced", "Good quality, smaller file"),
    SMALL("Smaller Size", "Strongest compression"),
    CUSTOM("Custom", "Choose your own bitrate")
}

enum class ResolutionOption(val label: String, val shortSide: Int?) {
    ORIGINAL("Keep Original", null),
    P1080("1080p", 1080),
    P720("720p", 720),
    P480("480p", 480)
}

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

data class CompressionOptions(
    val preset: QualityPreset = QualityPreset.BALANCED,
    val resolution: ResolutionOption = ResolutionOption.ORIGINAL,
    val removeAudio: Boolean = false,
    val customBitrateKbps: Int = 4000
)

data class AppSettings(
    val preset: QualityPreset = QualityPreset.BALANCED,
    val resolution: ResolutionOption = ResolutionOption.ORIGINAL,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val customBitrateKbps: Int = 4000,
    val removeAudio: Boolean = false
)

/** A video the user can pick. width/height are the displayed (rotation-corrected) size. */
data class VideoInfo(
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val bitrate: Int = 0,
    val frameRate: Float = 0f,
    val hasAudio: Boolean = true,
    val bucket: String? = null
) {
    val spec: SourceSpec
        get() = SourceSpec(width, height, durationMs, bitrate, frameRate, hasAudio)
}

data class CompressedVideo(
    val file: File,
    val name: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val modified: Long
)

data class CompressionResult(
    val file: File,
    val name: String,
    val originalBytes: Long,
    val compressedBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int
)

sealed interface JobState {
    data object Idle : JobState
    data class Running(val progress: Int, val status: String, val source: String, val destination: String) : JobState
    data class Success(val result: CompressionResult) : JobState
    data class Failed(val message: String) : JobState
}
