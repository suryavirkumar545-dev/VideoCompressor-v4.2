package com.nh.videocompressor.compress

import com.nh.videocompressor.data.CompressionOptions
import com.nh.videocompressor.data.QualityPreset
import com.nh.videocompressor.data.ResolutionOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompressionLogicTest {

    private val src1080 = SourceSpec(1920, 1080, 60_000, 12_000_000, 30f, true)

    @Test fun savedPercent_normalCase() {
        assertEquals(50.0, SizeUtils.savedPercent(1000, 500)!!, 0.001)
    }

    @Test fun savedPercent_largerOutputIsNegative() {
        assertTrue(SizeUtils.savedPercent(1000, 1500)!! < 0)
    }

    @Test fun savedPercent_invalidInputsReturnNull() {
        assertNull(SizeUtils.savedPercent(0, 100))
        assertNull(SizeUtils.savedPercent(-5, 100))
        assertNull(SizeUtils.savedPercent(100, -1))
    }

    @Test fun presetBitrates_areOrdered() {
        val high = PresetMapper.videoBitrate(src1080, CompressionOptions(preset = QualityPreset.HIGH))
        val bal = PresetMapper.videoBitrate(src1080, CompressionOptions(preset = QualityPreset.BALANCED))
        val small = PresetMapper.videoBitrate(src1080, CompressionOptions(preset = QualityPreset.SMALL))
        assertTrue(high > bal)
        assertTrue(bal > small)
    }

    @Test fun bitrate_neverExceedsSource() {
        val lowSource = src1080.copy(bitrate = 1_000_000)
        val b = PresetMapper.videoBitrate(lowSource, CompressionOptions(preset = QualityPreset.HIGH))
        assertTrue(b <= 1_000_000)
    }

    @Test fun customBitrate_isClamped() {
        val b = PresetMapper.videoBitrate(src1080, CompressionOptions(preset = QualityPreset.CUSTOM, customBitrateKbps = 999_999))
        assertEquals(PresetMapper.MAX_BITRATE, b)
    }

    @Test fun outputSize_downscalesAndKeepsEvenDimensions() {
        val (w, h) = PresetMapper.outputSize(src1080, ResolutionOption.P720)
        assertEquals(1280, w)
        assertEquals(720, h)
        assertTrue(w % 2 == 0 && h % 2 == 0)
    }

    @Test fun outputSize_neverUpscales() {
        val small = SourceSpec(640, 360, 1000, 0, 30f, true)
        assertEquals(640 to 360, PresetMapper.outputSize(small, ResolutionOption.P1080))
    }

    @Test fun outputSize_portraitUsesShortSide() {
        val portrait = SourceSpec(1080, 1920, 1000, 0, 30f, true)
        assertEquals(720 to 1280, PresetMapper.outputSize(portrait, ResolutionOption.P720))
    }

    @Test fun estimate_isPositiveAndAudioAddsSize() {
        val withAudio = PresetMapper.estimateBytes(src1080, CompressionOptions())
        val noAudio = PresetMapper.estimateBytes(src1080, CompressionOptions(removeAudio = true))
        assertTrue(noAudio > 0)
        assertTrue(withAudio > noAudio)
    }

    @Test fun validator_rejectsMissingEmptyAndUnreadableOutputs() {
        assertFalse(OutputValidator.evaluate(false, 0, 0, false).ok)
        assertFalse(OutputValidator.evaluate(true, 0, 1000, true).ok)
        assertFalse(OutputValidator.evaluate(true, 100, 1000, false).ok)
        assertFalse(OutputValidator.evaluate(true, 100, 0, true).ok)
        assertNotNull(OutputValidator.evaluate(true, 100, 1000, true).ok)
        assertTrue(OutputValidator.evaluate(true, 100, 1000, true).ok)
    }

    @Test fun formatters_handleEdgeValues() {
        assertEquals("05:32", SizeUtils.formatDuration(332_000))
        assertEquals("1:01:01", SizeUtils.formatDuration(3_661_000))
        assertEquals("—", SizeUtils.formatBytes(-1))
        assertEquals("512 B", SizeUtils.formatBytes(512))
    }
}
