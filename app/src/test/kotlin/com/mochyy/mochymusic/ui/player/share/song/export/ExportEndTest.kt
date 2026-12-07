package com.mochyy.mochymusic.ui.player.share.song.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportEndTest {

    private val rates = listOf(24, 30, 60, 90, 120)
    private val lengths = listOf(1L, 999L, 10_001L, 183_457L, 240_013L)

    // the carrier asks for frames at i/fps while the timestamp is below the window length
    private fun requested(lengthMs: Long, fps: Int): Long {
        var i = 0L
        while (exportFrameTimeUs(i, fps) < lengthMs * 1000L) i++
        return i
    }

    @Test
    fun lastRequestedFrameIsInsideTheCount() {
        for (fps in rates) for (len in lengths) {
            val count = exportFrameCount(len, fps)
            assertEquals(count, requested(len, fps))
            assertTrue(count - 1 < count)
        }
    }

    @Test
    fun lastPlayheadStaysInsideTheWindow() {
        for (fps in rates) for (len in lengths) {
            val last = exportFrameTimeUs(exportFrameCount(len, fps) - 1, fps)
            val ms = exportPlayheadMs(last, len)
            assertTrue(ms in 0L until len)
        }
    }

    @Test
    fun playheadIsClampedPastTheEnd() {
        assertEquals(9_999L, exportPlayheadMs(20_000_000L, 10_000L))
        assertEquals(0L, exportPlayheadMs(0L, 10_000L))
    }
}
