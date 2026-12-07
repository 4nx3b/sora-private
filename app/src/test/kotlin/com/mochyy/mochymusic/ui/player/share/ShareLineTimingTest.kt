package com.mochyy.mochymusic.ui.player.share

import com.mochyy.mochymusic.lyrics.LyricsEntry
import com.mochyy.mochymusic.lyrics.WordTimestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareLineTimingTest {

    @Test
    fun lineSyncedLineIsOneRangeAtItsStart() {
        val text = "Can't get high on a love we burnt out"
        val ranges = buildShareTimedRanges(text, LyricsEntry(12_000L, text), nextLineMs = 16_000L)
        assertEquals(1, ranges.size)
        assertEquals(0, ranges[0].start)
        assertEquals(text.length, ranges[0].end)
        assertEquals(12.0, ranges[0].startTime, 0.0001)
    }

    @Test
    fun wordSyncedLineKeepsItsWords() {
        val text = "take it all"
        val words = listOf(
            WordTimestamp("take", 1.0, 1.4),
            WordTimestamp("it", 1.4, 1.7),
            WordTimestamp("all", 1.7, 2.5),
        )
        val ranges = buildShareTimedRanges(text, LyricsEntry(1_000L, text, words = words), nextLineMs = null)
        assertEquals(3, ranges.size)
        assertEquals(1.4, ranges[1].startTime, 0.0001)
        assertTrue(ranges.zipWithNext().all { (a, b) -> a.end <= b.start })
    }

    @Test
    fun emptyLineGivesNothing() {
        assertTrue(buildShareTimedRanges("", LyricsEntry(0L, ""), null).isEmpty())
    }
}
