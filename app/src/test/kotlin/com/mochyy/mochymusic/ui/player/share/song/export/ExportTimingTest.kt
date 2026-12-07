package com.mochyy.mochymusic.ui.player.share.song.export

import org.junit.Assert.assertEquals
import org.junit.Test

class ExportTimingTest {

    @Test
    fun frameCountFollowsTheRate() {
        assertEquals(1_200L, exportFrameCount(10_000L, 120))
        assertEquals(300L, exportFrameCount(10_000L, 30))
        assertEquals(240L, exportFrameCount(10_000L, 24))
    }

    @Test
    fun partialFrameRoundsUpAndNeverZero() {
        assertEquals(2L, exportFrameCount(10L, 120))
        assertEquals(1L, exportFrameCount(0L, 60))
    }

    @Test
    fun frameTimesAreEvenlySpaced() {
        assertEquals(0L, exportFrameTimeUs(0, 120))
        assertEquals(8_333L, exportFrameTimeUs(1, 120))
        assertEquals(1_000_000L, exportFrameTimeUs(120, 120))
        assertEquals(33_333L, exportFrameTimeUs(1, 30))
    }
}
