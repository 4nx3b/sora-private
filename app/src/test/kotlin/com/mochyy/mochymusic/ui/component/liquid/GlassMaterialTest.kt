package com.mochyy.mochymusic.ui.component.liquid

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassMaterialTest {
    @Test
    fun acrylicAlwaysWins() {
        assertEquals(false to true, resolveMaterial(liquid = true, acrylic = true))
        assertEquals(true to false, resolveMaterial(liquid = true, acrylic = false))
        assertEquals(false to true, resolveMaterial(liquid = false, acrylic = true))
        assertEquals(false to false, resolveMaterial(liquid = false, acrylic = false))
    }
}
