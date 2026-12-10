package com.mochyy.mochymusic.ui.screens.settings.mornye

import org.junit.Assert.assertEquals
import org.junit.Test

class MornyeTokensTest {
    // Flutter's documented example: SpringDescription.withDurationAndBounce(duration: 300 ms, bounce: 0.3)
    // gives mass 1, stiffness 4*pi^2/0.09 = 438.65, damping 0.7 * 2 * sqrt(438.65) = 29.32.
    @Test fun matchesFlutterDocumentedExample() {
        val (ratio, stiffness) = mornyeSpring(300, 0.3f)
        assertEquals(438.65f, stiffness, 0.05f)
        assertEquals(0.7f, ratio, 1e-6f)
        assertEquals(29.32f, (ratio * 2.0 * Math.sqrt(stiffness.toDouble())).toFloat(), 0.05f)
    }

    // Flutter: bounce <= 0 uses dampingRatio = 1 / (bounce + 1)
    @Test fun negativeBounceIsOverdampedLikeFlutter() {
        assertEquals(1f, mornyeSpring(250).first, 0f)
        assertEquals(2f, mornyeSpring(250, -0.5f).first, 1e-6f)
    }

    @Test fun styleNamesRoundTrip() {
        for (s in MornyeSettingsStyle.entries) {
            assertEquals(s, MornyeSettingsStyle.entries.first { it.name == s.name })
        }
    }
}
