package com.mochyy.mochymusic.ui.screens.muzo

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class MuzoTokensContrastTest {

    private fun channel(v: Long): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(argb: Long): Double =
        0.2126 * channel((argb shr 16) and 0xFF) + 0.7152 * channel((argb shr 8) and 0xFF) + 0.0722 * channel(argb and 0xFF)

    private fun ratio(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun textReadsOnTheSurface() {
        assertTrue(ratio(MuzoThreadsArgb.Text, MuzoThreadsArgb.Surface) >= 4.5)
    }

    @Test
    fun mutedTextReadsOnTheSurface() {
        assertTrue(ratio(MuzoThreadsArgb.Muted, MuzoThreadsArgb.Surface) >= 4.5)
    }

    @Test
    fun controlBordersAreVisible() {
        assertTrue(ratio(MuzoThreadsArgb.ControlOutline, MuzoThreadsArgb.Surface) >= 3.0)
    }

    @Test
    fun followLabelReadsOnTheAccentFill() {
        assertTrue(ratio(MuzoThreadsArgb.Surface, MuzoThreadsArgb.Accent) >= 4.5)
    }
}
