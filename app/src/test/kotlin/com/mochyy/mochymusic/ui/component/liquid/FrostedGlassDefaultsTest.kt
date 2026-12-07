package com.mochyy.mochymusic.ui.component.liquid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FrostedGlassDefaultsTest {

    @Test
    fun offByDefaultSoAcrylicIsUnchanged() {
        assertNull(GlassConfig().frost)
    }

    @Test
    fun defaultsFollowTheReferenceTheme() {
        val f = FrostSpec()
        assertEquals(18f, f.blurDp, 0f)
        assertEquals(1.2f, f.saturation, 0f)
        assertEquals(0.10f, f.tint, 0f)
        assertEquals(f.blurDp, GlassValues.FrostBlur.default, 0f)
        assertEquals(f.saturation, GlassValues.FrostSaturation.default, 0f)
        assertEquals(f.tint, GlassValues.FrostTint.default, 0f)
    }
}
