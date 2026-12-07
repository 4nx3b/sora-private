package com.mochyy.mochymusic.ui.player.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareScrollMathTest {

    private val linear: (Float) -> Float = { it }
    private val tops = FloatArray(200) { it * 40f }

    @Test
    fun noJumpAtALineChange() {
        val endOfLine3 = shareScrollOffset(tops, 3, 2, 1_000L, 0L, 500, 120f, linear)
        val startOfLine4 = shareScrollOffset(tops, 4, 3, 2_000L, 2_000L, 500, 120f, linear)
        assertEquals(endOfLine3, startOfLine4, 0.001f)
    }

    @Test
    fun movesOneWayAcrossAChange() {
        var last = -1f
        for (ms in 0L..500L step 50L) {
            val v = shareScrollOffset(tops, 10, 9, ms, 0L, 500, 120f, linear)
            assertTrue(v >= last)
            last = v
        }
    }

    @Test
    fun clampedAtTheFirstLine() {
        assertEquals(0f, shareScrollOffset(tops, 0, 0, 0L, 0L, 500, 120f, linear), 0f)
        assertEquals(0f, shareScrollOffset(tops, 2, 1, 500L, 0L, 500, 120f, linear), 0f)
    }
}
