package com.mochyy.mochymusic.ui.player.share.song

import org.junit.Assert.assertEquals
import org.junit.Test

class ShareSelectionWindowTest {

    @Test
    fun fiveLinesGiveTheirSpan() {
        // 400 ms lead-in, 600 ms lead-out around 30 s to 52 s
        assertEquals(29_600L to 23_000L, selectionWindow(30_000L, 52_000L, false, 200_000L, 0L))
    }

    @Test
    fun allPickedGivesTheWholeSong() {
        assertEquals(0L to 200_000L, selectionWindow(30_000L, 52_000L, true, 200_000L, 0L))
    }

    @Test
    fun earlyFirstLineClampsAtZero() {
        assertEquals(0L, selectionWindow(100L, 10_000L, false, 200_000L, 0L).first)
    }

    @Test
    fun lateLastLineStaysInsideTheSong() {
        val (start, length) = selectionWindow(190_000L, 199_800L, false, 200_000L, 0L)
        assertEquals(true, start + length <= 200_000L)
    }

    @Test
    fun offsetShiftsTheStart() {
        assertEquals(29_100L, selectionWindow(30_000L, 52_000L, false, 200_000L, 500L).first)
    }
}
