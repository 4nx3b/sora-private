package com.mochyy.mochymusic.ui.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConditionsTest {
    @Test
    fun dayPartBoundaries() {
        assertEquals(DayPart.LateNight, dayPartOf(4))
        assertEquals(DayPart.Morning, dayPartOf(5))
        assertEquals(DayPart.Morning, dayPartOf(11))
        assertEquals(DayPart.Afternoon, dayPartOf(12))
        assertEquals(DayPart.Afternoon, dayPartOf(16))
        assertEquals(DayPart.Evening, dayPartOf(17))
        assertEquals(DayPart.Evening, dayPartOf(21))
        assertEquals(DayPart.LateNight, dayPartOf(22))
        assertEquals(DayPart.LateNight, dayPartOf(0))
    }

    @Test
    fun everyPartHasThreeMoods() {
        for (part in DayPart.entries) {
            val moods = moodQueriesFor(part)
            assertEquals(3, moods.size)
            assertTrue(moods.all { it.isNotBlank() })
        }
    }

    @Test
    fun twoPaneThreshold() {
        assertFalse(isTwoPane(599))
        assertTrue(isTwoPane(600))
    }

    @Test
    fun revealDelays() {
        assertEquals(0L, revealDelayMs(0))
        assertEquals(240L, revealDelayMs(3))
    }
}
