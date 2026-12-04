package com.mochyy.mochymusic.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreloadPlannerTest {
    private val allUsable: (String) -> Boolean = { true }

    @Test
    fun youTubeFirstIsChosen() {
        assertEquals("youtube", PreloadPlanner.firstSource(listOf("youtube", "muzo"), emptySet(), allUsable))
    }

    @Test
    fun muzoDataFirstIsChosen() {
        assertEquals("muzo", PreloadPlanner.firstSource(listOf("muzo", "youtube"), emptySet(), allUsable))
        assertTrue(PreloadPlanner.canFetchAhead(false, listOf("muzo", "youtube"), allUsable))
    }

    @Test
    fun unusableFirstSourceFallsToTheSecond() {
        val usable: (String) -> Boolean = { it != "muzo" }
        assertEquals("youtube", PreloadPlanner.firstSource(listOf("muzo", "youtube"), emptySet(), usable))
        assertEquals("tidal", PreloadPlanner.firstSource(listOf("muzo", "tidal"), setOf(), usable))
    }

    @Test
    fun recentlyFailedSourceIsSkipped() {
        assertEquals("youtube", PreloadPlanner.firstSource(listOf("muzo", "youtube"), setOf("muzo"), allUsable))
        assertNull(PreloadPlanner.firstSource(listOf("muzo"), setOf("muzo"), allUsable))
    }

    @Test
    fun offlineOrNothingUsableFetchesNothing() {
        assertFalse(PreloadPlanner.canFetchAhead(true, listOf("youtube"), allUsable))
        assertFalse(PreloadPlanner.canFetchAhead(false, listOf("muzo"), { false }))
        assertFalse(PreloadPlanner.canFetchAhead(false, emptyList(), allUsable))
    }

    @Test
    fun meteredAndDataSaverKeepItToOne() {
        assertEquals(1, PreloadPlanner.aheadCount(3, metered = true, dataSaver = false))
        assertEquals(1, PreloadPlanner.aheadCount(3, metered = false, dataSaver = true))
        assertEquals(3, PreloadPlanner.aheadCount(3, metered = false, dataSaver = false))
        assertEquals(0, PreloadPlanner.aheadCount(0, metered = true, dataSaver = false))
    }

    @Test
    fun songsOnThePhoneAreSkipped() {
        val onPhone: (String) -> Boolean = { it.startsWith("LOCAL_") || it == "downloaded" }
        assertEquals(listOf("a", "b"), PreloadPlanner.idsToWarm(listOf("a", "LOCAL_1", "downloaded", "b"), emptyList(), onPhone))
    }

    @Test
    fun shuffleOrderIsKeptNextThenBackThenRest() {
        val ids = PreloadPlanner.idsToWarm(listOf("n3", "n1", "n2"), listOf("p"), { false })
        assertEquals(listOf("n3", "p", "n1", "n2"), ids)
    }

    @Test
    fun duplicatesAreWarmedOnce() {
        assertEquals(listOf("a", "b"), PreloadPlanner.idsToWarm(listOf("a", "b"), listOf("a"), { false }))
    }
}
