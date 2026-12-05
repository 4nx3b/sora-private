package com.mochyy.mochymusic.ui.player.share

import com.mochyy.mochymusic.lyrics.LyricsEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsShareSessionTest {

    private fun session(count: Int): LyricsShareSession {
        val lines = (0 until count).map { "line number $it with several words in it" }
        return LyricsShareSession(
            song = ShareSong("Song", "Artist", null),
            lines = lines,
            entries = lines.mapIndexed { i, text -> LyricsEntry(i * 2_000L, text) },
            held = 0,
            flightSource = null,
        )
    }

    @Test
    fun everyLineCanBePicked() {
        val s = session(200)
        assertTrue((0 until 200).all(s::canPick))
    }

    @Test
    fun oneTapPicksTheWholeSong() {
        val s = session(200)
        assertTrue(s.toggle(199))
        assertEquals(0..199, s.range)
        assertEquals(200, s.lineCount)
        assertFalse(s.atLimit)
    }

    @Test
    fun cardsStillWarn() {
        val s = session(200)
        s.toggle(199)
        assertFalse(s.fits(ShareStyle.Card))
    }
}
