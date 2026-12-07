package com.mochyy.mochymusic.ui.player.share.song

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareWindowTest {

    @Test
    fun wholeSongLengthIsAllowed() {
        assertEquals(0L to 240_000L, clampWindow(0L, 240_000L, 240_000L, minMs = 2_000L))
    }

    @Test
    fun startStaysInsideTheSong() {
        val (start, length) = clampWindow(200_000L, 100_000L, 240_000L, minMs = 2_000L)
        assertEquals(100_000L, length)
        assertTrue(start + length <= 240_000L)
        assertEquals(140_000L, start)
    }

    @Test
    fun unknownLengthFallsBackToTheOldLimit() {
        assertEquals(LongestWindowMs, clampWindow(0L, 600_000L, 0L, minMs = 2_000L).second)
    }

    @Test
    fun minimumLengthHolds() {
        assertEquals(2_000L, clampWindow(0L, 10L, 240_000L, minMs = 2_000L).second)
    }
}
