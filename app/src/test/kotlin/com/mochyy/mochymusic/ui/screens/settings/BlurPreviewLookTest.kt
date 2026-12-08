package com.mochyy.mochymusic.ui.screens.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class BlurPreviewLookTest {
    private fun look(material: String, grainOn: Boolean = true, edgeOn: Boolean = true) = blurPreviewLook(
        material,
        acrylicBlur = 32f, acrylicTint = 0.72f, acrylicGrain = 0.12f, acrylicGrainOn = grainOn,
        frostedBlur = 18f, frostedBrightness = 0.02f, frostedTint = 0.35f, frostedEdge = 0.18f, frostedEdgeOn = edgeOn,
    )

    @Test fun acrylicUsesItsOwnSliders() {
        assertEquals(BlurLook(32f, 0.72f, 0f, 0f, 0.12f), look("ACRYLIC"))
        assertEquals(0f, look("ACRYLIC", grainOn = false).grain, 0f)
    }

    @Test fun frostedUsesItsOwnSliders() {
        assertEquals(BlurLook(18f, 0.35f, 0.02f, 0.18f, 0f), look("FROSTED"))
        assertEquals(0f, look("FROSTED", edgeOn = false).edge, 0f)
    }

    @Test fun offIsSolidAndUnknownReadsAsOff() {
        assertEquals(BlurLook(0f, 1f, 0f, 0f, 0f), look("OFF"))
        assertEquals(look("OFF"), look("nonsense"))
    }

    @Test fun valuesAreClampedToTheSliderRanges() {
        val l = blurPreviewLook("FROSTED", 0f, 0f, 0f, false, 99f, 9f, 5f, 9f, true)
        assertEquals(48f, l.blurDp, 0f)
        assertEquals(0.2f, l.brightness, 0f)
        assertEquals(1f, l.tint, 0f)
        assertEquals(0.5f, l.edge, 0f)
    }
}
