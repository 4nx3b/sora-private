package com.mochyy.mochymusic.ui.player.share

import org.junit.Assert.assertEquals
import org.junit.Test

class ShareClockTest {

    @Test
    fun smallDriftIsEasedIn() {
        assertEquals(1_002.0, shareClockStep(1_000.0, 1_020.0), 1e-9)
    }

    @Test
    fun bigDriftSnaps() {
        assertEquals(5_000.0, shareClockStep(1_000.0, 5_000.0), 1e-9)
        assertEquals(200.0, shareClockStep(1_000.0, 200.0), 1e-9)
    }

    @Test
    fun noDriftStaysPut() {
        assertEquals(1_000.0, shareClockStep(1_000.0, 1_000.0), 1e-9)
    }

    @Test
    fun clockMovesWithFrameTimeBetweenReports() {
        val clock = ShareClock()
        assertEquals(1_000L, clock.next(0L, 1_000L))
        // 8.33 ms frame, report unchanged but recent: predicted 1_008, pulled 10% toward 1_000
        val v = clock.next(8_333_333L, 1_000L)
        assertEquals(1_007L, v)
    }
}
