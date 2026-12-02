package com.mochyy.mochymusic.utils.logs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogSamplingTest {

    @Test
    fun aBurstOfLinesRedrawsAFewTimesAndTheLastHoldsEverything() {
        val times = (0 until 1000).map { it.toLong() }
        val emissions = sampledEmissions(times)
        assertTrue(emissions.size <= 5)
        assertEquals(1000, emissions.last())
    }

    @Test
    fun noLinesNoRedraw() {
        assertTrue(sampledEmissions(emptyList()).isEmpty())
    }
}
