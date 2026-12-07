package com.mochyy.mochymusic.ui.component.liquid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AcrylicDefaultsTest {

    @Test
    fun newSettingsDefaultToTheOriginalLook() {
        assertEquals(ACRYLIC_NOISE, GlassValues.GrainAmount.default, 0f)
        assertEquals(1f, GlassValues.GrainSize.default, 0f)
        assertEquals(0.65f, GlassValues.BlurRadius.default, 0f)
        val t = GlassTuning()
        assertTrue(t.grainEnabled)
        assertEquals(ACRYLIC_NOISE, t.grainAmount, 0f)
        assertEquals(1f, t.grainSize, 0f)
    }

    @Test
    fun blurGoesTwiceAsFar() {
        assertEquals(2f, GlassValues.BlurRadius.range.endInclusive, 0f)
    }
}
