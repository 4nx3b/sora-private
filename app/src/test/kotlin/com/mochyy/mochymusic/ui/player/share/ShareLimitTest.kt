package com.mochyy.mochymusic.ui.player.share

import com.mochyy.mochymusic.lyrics.LyricsEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareLimitTest {

    private fun wholeSong(count: Int): LyricsShareSession {
        val lines = (0 until count).map { "line number $it with several words in it" }
        val s = LyricsShareSession(
            song = ShareSong("Song", "Artist", null),
            lines = lines,
            entries = lines.mapIndexed { i, text -> LyricsEntry(i * 2_000L, text) },
            held = 0,
            flightSource = null,
        )
        s.toggle(count - 1)
        return s
    }

    @Test
    fun wholeSongStaysPickableAndCinematicFits() {
        val s = wholeSong(200)
        assertEquals(200, s.lineCount)
        assertTrue((0 until 200).all(s::canPick))
        assertFalse(s.atLimit)
        assertTrue(s.fits(ShareStyle.Cinematic))
    }

    @Test
    fun cardOverItsCapStillWarns() {
        assertFalse(wholeSong(200).fits(ShareStyle.Card))
    }
}
