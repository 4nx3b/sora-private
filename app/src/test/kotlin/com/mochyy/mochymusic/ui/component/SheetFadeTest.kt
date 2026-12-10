package com.mochyy.mochymusic.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetFadeTest {
    @Test fun endValues() {
        assertEquals(0f, sheetBackgroundAlpha(0f), 0f)
        assertEquals(1f, sheetBackgroundAlpha(SheetBackgroundOpaqueAt), 0f)
        assertEquals(1f, sheetBackgroundAlpha(1f), 0f)
        assertEquals(0f, sheetBackgroundAlpha(-0.2f), 0f)
    }

    @Test fun continuousAndNeverDecreasing() {
        var prev = sheetBackgroundAlpha(0f)
        var maxStep = 0f
        for (i in 1..1000) {
            val v = sheetBackgroundAlpha(i / 1000f)
            assertTrue("decreased at ${i / 1000f}", v >= prev)
            maxStep = maxOf(maxStep, v - prev)
            prev = v
        }
        assertTrue("largest step $maxStep", maxStep < 0.02f)
    }

    @Test fun notGoneBeforeTheMiniPlayerShows() {
        // the old curve was exactly 0 here while the mini player (1 - 4p) was only 60% opaque
        assertTrue(sheetBackgroundAlpha(0.1f) > 0f)
        assertTrue(sheetBackgroundAlpha(0.05f) > 0f)
    }
}
