package com.mochyy.mochymusic.ui.component.liquid

import com.mochyy.mochymusic.ui.player.MiniGlassOutBy
import com.mochyy.mochymusic.ui.player.miniGlassAcrylicAlpha
import org.junit.Assert.assertEquals
import org.junit.Test

class ChromeAcrylicParityTest {

    @Test
    fun navMatchesMiniAtRestUnderAcrylic() {
        val mini = miniGlassAcrylicAlpha(0f)
        for (dial in listOf(0.6f, 0.9f, 1f)) {
            assertEquals(mini, navGlassLayerAlpha(acrylic = true, styleSurfaceAlpha = dial), 0f)
        }
        assertEquals(1f, mini, 0f)
    }

    @Test
    fun otherLooksKeepTheDial() {
        assertEquals(0.6f, navGlassLayerAlpha(acrylic = false, styleSurfaceAlpha = 0.6f), 0f)
    }

    @Test
    fun miniStillHandsOverWhenOpening() {
        assertEquals(0f, miniGlassAcrylicAlpha(MiniGlassOutBy), 0f)
    }
}
