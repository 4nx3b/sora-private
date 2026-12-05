package com.mochyy.mochymusic.lyrics

import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeLine
import com.mocharealm.accompanist.lyrics.core.model.synced.SyncedLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccompanistLyricsTest {

    @Test
    fun plainLrcBecomesLineLevelLinesEndingAtTheNextLine() {
        val lyrics = AccompanistLyrics.build(
            listOf(
                LyricsEntry(1_000L, "first line"),
                LyricsEntry(4_000L, ""),
                LyricsEntry(6_000L, "second line"),
            ),
        )
        assertEquals(2, lyrics.lines.size)
        val first = lyrics.lines[0] as SyncedLine
        assertEquals("first line", first.content)
        assertEquals(1_000, first.start)
        assertEquals(6_000, first.end)
        assertEquals(6_000 + AccompanistLyrics.LastLineHoldMs, lyrics.lines[1].end)
    }

    @Test
    fun wordTimedLinesBecomeKaraokeWithMsSyllablesAndSpacing() {
        val entry = LyricsEntry(
            time = 2_000L,
            text = "hello world",
            words = listOf(WordTimestamp("hello", 2.0, 2.6), WordTimestamp("world", 2.5, 3.2)),
        )
        val line = AccompanistLyrics.build(listOf(entry)).lines.single() as KaraokeLine.MainKaraokeLine
        assertEquals(listOf("hello ", "world"), line.syllables.map { it.content })
        assertEquals(2_000, line.syllables[0].start)
        // ends by the next syllable's start
        assertEquals(2_500, line.syllables[0].end)
        assertEquals(3_200, line.end)
    }

    @Test
    fun backgroundVocalsAttachToTheLineBefore() {
        val main = LyricsEntry(0L, "lead", words = listOf(WordTimestamp("lead", 0.0, 1.0)))
        val back = LyricsEntry(500L, "echo", words = listOf(WordTimestamp("echo", 0.5, 1.5)), isBackground = true)
        val line = AccompanistLyrics.build(listOf(main, back)).lines.single() as KaraokeLine.MainKaraokeLine
        assertEquals(1, line.accompanimentLines?.size)
    }

    @Test
    fun badTimingNeverBreaksTheModel() {
        val entry = LyricsEntry(5_000L, "x", words = listOf(WordTimestamp("x", 3.0, 1.0)))
        val line = AccompanistLyrics.build(listOf(entry)).lines.single()
        assertTrue(line.end >= line.start)
    }

    @Test
    fun nothingUsableGivesEmptyLyricsSoTheScreenFallsBack() {
        assertTrue(AccompanistLyrics.build(emptyList()).lines.isEmpty())
        assertTrue(AccompanistLyrics.build(listOf(LyricsEntry(0L, "  "))).lines.isEmpty())
    }
}
