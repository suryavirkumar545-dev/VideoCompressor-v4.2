package com.nh.videocompressor.compress

import com.nh.videocompressor.data.CompressionOptions
import com.nh.videocompressor.data.QualityPreset
import com.nh.videocompressor.data.ResolutionOption
import kotlin.math.min
import kotlin.math.roundToInt

/** Plain-data description of a source video (no Android types, so it is unit-testable). */
data class SourceSpec(
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val bitrate: Int,
    val frameRate: Float,
    val hasAudio: Boolean
)

/** Maps UI presets to real encoder parameters. */
object PresetMapper {
    const val MIN_BITRATE = 300_000
    const val MAX_BITRATE = 20_000_000
    const val AUDIO_BITRATE = 128_000

    /** Bits per pixel per frame used to derive the video bitrate for each preset. */
    fun bitsPerPixel(preset: QualityPreset): Double = when (preset) {
        QualityPreset.HIGH -> 0.11
        QualityPreset.BALANCED -> 0.07
        QualityPreset.SMALL -> 0.04
        QualityPreset.CUSTOM -> 0.07
    }

    private fun even(v: Int) = (v / 2 * 2).coerceAtLeast(2)

    /** Output (width, height). Never upscales; the chosen value applies to the shorter side. */
    fun outputSize(src: SourceSpec, res: ResolutionOption): Pair<Int, Int> {
        val shortSide = min(src.width, src.height)
        val target = res.shortSide
        if (target == null || shortSide <= 0 || target >= shortSide) {
            return even(src.width) to even(src.height)
        }
        val scale = target.toDouble() / shortSide
        return even((src.width * scale).roundToInt()) to even((src.height * scale).roundToInt())
    }

    /** Target video bitrate in bits per second. */
    fun videoBitrate(src: SourceSpec, options: CompressionOptions): Int {
        if (options.preset == QualityPreset.CUSTOM) {
            return (options.customBitrateKbps * 1000).coerceIn(MIN_BITRATE, MAX_BITRATE)
        }
        val (w, h) = outputSize(src, options.resolution)
        val fps = if (src.frameRate in 1f..120f) src.frameRate.coerceIn(15f, 60f) else 30f
        var bitrate = (w.toDouble() * h * fps * bitsPerPixel(options.preset)).toInt()
        val sourceVideo = if (src.bitrate > 0) src.bitrate - (if (src.hasAudio) AUDIO_BITRATE else 0) else 0
        if (sourceVideo > 0) {
            // Never ask for more than the source already has (that would only grow the file).
            val cap = if (options.preset == QualityPreset.HIGH) sourceVideo.toDouble() else sourceVideo * 0.9
            bitrate = min(bitrate, cap.toInt())
        }
        return bitrate.coerceIn(MIN_BITRATE, MAX_BITRATE)
    }

    /** Rough estimate only: encoders do not hit the bitrate exactly. */
    fun estimateBytes(src: SourceSpec, options: CompressionOptions): Long {
        val seconds = src.durationMs / 1000.0
        val video = videoBitrate(src, options) * seconds / 8.0
        val audio = if (src.hasAudio && !options.removeAudio) AUDIO_BITRATE * seconds / 8.0 else 0.0
        return (video + audio).toLong()
    }
}
