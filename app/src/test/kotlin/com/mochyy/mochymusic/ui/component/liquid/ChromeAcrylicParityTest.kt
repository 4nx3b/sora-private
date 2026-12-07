package com.mochyy.mochymusic.ui.component.liquid

import com.mochyy.mochymusic.ui.component.ChromeSurface
import com.mochyy.mochymusic.ui.player.MiniGlassOutBy
import com.mochyy.mochymusic.ui.player.miniGlassAcrylicAlpha
import org.junit.Assert.assertEquals
import org.junit.Test

class ChromeAcrylicParityTest {

    @Test
    fun navMatchesMiniAtRestUnderAcrylic() {
        val mini = chromeGlassLayerAlpha(ChromeSurface.MiniPlayer, sheetProgress = 0f)
        assertEquals(1f, mini, 0f)
        for (dial in listOf(0.6f, 0.9f, 1f)) {
            assertEquals(mini, chromeGlassLayerAlpha(ChromeSurface.NavBar, acrylic = true, styleSurfaceAlpha = dial), 0f)
            assertEquals(mini, chromeGlassLayerAlpha(ChromeSurface.WideBar, acrylic = true, styleSurfaceAlpha = dial), 0f)
        }
    }

    @Test
    fun miniValuesUnchangedThroughTheSharedFunction() {
        for (p in listOf(0f, 0.005f, 0.01f, MiniGlassOutBy, 1f)) {
            assertEquals(miniGlassAcrylicAlpha(p), chromeGlassLayerAlpha(ChromeSurface.MiniPlayer, sheetProgress = p), 0f)
        }
        assertEquals(0f, chromeGlassLayerAlpha(ChromeSurface.MiniPlayer, sheetProgress = MiniGlassOutBy), 0f)
    }

    @Test
    fun otherLooksKeepTheDial() {
        assertEquals(0.6f, chromeGlassLayerAlpha(ChromeSurface.NavBar, acrylic = false, styleSurfaceAlpha = 0.6f), 0f)
    }
}
