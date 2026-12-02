package com.mochyy.mochymusic.ui.screens.settings.sora

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsMetricsTest {

    @Test
    fun tilesUseTheCompactTokens() {
        assertEquals(TileMetrics(TileHeightFullDp, TileGapDp), tileMetrics(half = false))
        assertEquals(TileMetrics(TileHeightHalfDp, TileGapDp), tileMetrics(half = true))
        assertTrue(tileMetrics(false).minHeightDp >= 48)
        assertTrue(tileMetrics(true).minHeightDp >= 48)
    }
}
