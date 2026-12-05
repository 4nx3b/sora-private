package com.mochyy.mochymusic.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniGlassBlendTest {

    @Test
    fun restIsFullAcrylic() {
        assertEquals(1f, miniGlassAcrylicAlpha(0f), 0f)
        assertEquals(1f, miniGlassAcrylicAlpha(0.005f), 0f)
        assertEquals(1f, miniGlassAcrylicAlpha(0.01f), 0f)
    }

    @Test
    fun handedOverByOutBy() {
        assertEquals(0f, miniGlassAcrylicAlpha(MiniGlassOutBy), 0f)
        assertEquals(0f, miniGlassAcrylicAlpha(0.5f), 0f)
        assertEquals(0f, miniGlassAcrylicAlpha(1f), 0f)
    }

    @Test
    fun negativeProgressStaysAcrylic() {
        assertEquals(1f, miniGlassAcrylicAlpha(-0.05f), 0f)
    }

    @Test
    fun monotonicAndBounded() {
        var previous = miniGlassAcrylicAlpha(0f)
        for (i in 1..1000) {
            val value = miniGlassAcrylicAlpha(i / 1000f)
            assertTrue("alpha out of range at $i", value in 0f..1f)
            assertTrue("alpha rose at $i", value <= previous)
            previous = value
        }
    }
}
