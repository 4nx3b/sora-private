package com.mochyy.mochymusic.ui.player.share.song.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCodecBitrateTest {

    private val range = 1_000_000..100_000_000
    private fun fullHd(fps: Int) = shareBitrate(fps, 14_000_000, 20_000_000, 30_000_000)

    @Test
    fun h264AutoIsTodaysValue() {
        for (fps in listOf(30, 60, 120)) assertEquals(fullHd(fps), shareAutoBitrate(fullHd(fps), ShareCodec.H264, range))
    }

    @Test
    fun h264AutoIsNotClampedEvenOutsideTheRange() {
        assertEquals(150_000_000, shareAutoBitrate(150_000_000, ShareCodec.H264, range))
    }

    @Test
    fun moreEfficientCodecsAreLower() {
        val h264 = fullHd(60)
        assertTrue(shareAutoBitrate(h264, ShareCodec.HEVC, range) < h264)
        assertTrue(shareAutoBitrate(h264, ShareCodec.AV1, range) < shareAutoBitrate(h264, ShareCodec.HEVC, range))
    }

    @Test
    fun customIsClampedAndNullIsAuto() {
        assertEquals(100_000_000, shareEffectiveBitrate(500_000_000, 20_000_000, range))
        assertEquals(1_000_000, shareEffectiveBitrate(10, 20_000_000, range))
        assertEquals(20_000_000, shareEffectiveBitrate(null, 20_000_000, range))
    }

    @Test
    fun muxerGate() {
        assertTrue(shareMuxerTakes(ShareCodec.H264, 24))
        assertTrue(shareMuxerTakes(ShareCodec.HEVC, 24))
        assertFalse(shareMuxerTakes(ShareCodec.AV1, 33))
        assertTrue(shareMuxerTakes(ShareCodec.AV1, 34))
        assertFalse(shareMuxerTakes(ShareCodec.VP9, 35))
    }
}
