package com.mochyy.mochymusic.ui.player.share.song.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareBitrateTest {

    private fun fullHd(fps: Int) = shareBitrate(fps, 14_000_000, 20_000_000, 30_000_000)

    @Test
    fun existingRatesKeepTheirBitrate() {
        assertEquals(14_000_000, fullHd(30))
        assertEquals(20_000_000, fullHd(60))
        assertEquals(30_000_000, fullHd(120))
        assertEquals(14_000_000, fullHd(24))
    }

    @Test
    fun customRateSitsBetween() {
        assertEquals(25_000_000, fullHd(90))
    }

    @Test
    fun neverDropsAsFpsRises() {
        var last = 0
        for (fps in 1..240) {
            val b = fullHd(fps)
            assertTrue(b >= last)
            last = b
        }
    }
}
