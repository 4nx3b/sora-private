package com.mochyy.mochymusic.muzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuzoSongLinkTest {
    // rebuilt from the text read out of the user's chat screenshot (the first thumbnail was cut off there)
    private val intoYou = "muzo:song?k=yt%3AEL3vUtdzeUO&t=Into+You+%28Super+Slowed%29&a=Altare.alt" +
        "&th=https%3A%2F%2Flh3.googleusercontent.com%2Fthumb%3Dw200-h200&d=5000&v=0"
    private val bye = "muzo:song?k=yt%3AasneRtEe-t8&t=Ariana+Grande+-+bye+%5BAltare+Remix%5D&a=Altare" +
        "&th=https%3A%2F%2Fi.ytimg.com%2Fvi%2FasneRtEe-t8%2Fhqdefault.jpg&d=154000&v=0"

    @Test fun parsesIntoYou() {
        val s = MuzoSongLink.parse(intoYou)!!
        assertEquals("EL3vUtdzeUO", s.videoId)
        assertEquals("Into You (Super Slowed)", s.title)
        assertEquals("Altare.alt", s.artist)
        assertEquals("https://lh3.googleusercontent.com/thumb=w200-h200", s.thumbnail)
        assertEquals(5000L, s.durationMs)
        assertFalse(s.isVideo)
        assertFalse(s.isUpload)
    }

    @Test fun parsesBye() {
        val s = MuzoSongLink.parse(bye)!!
        assertEquals("asneRtEe-t8", s.videoId)
        assertEquals("Ariana Grande - bye [Altare Remix]", s.title)
        assertEquals("Altare", s.artist)
        assertEquals("https://i.ytimg.com/vi/asneRtEe-t8/hqdefault.jpg", s.thumbnail)
        assertEquals(154000L, s.durationMs)
        assertEquals("2:34", MuzoSongLink.formatDuration(s.durationMs))
    }

    @Test fun encodesBackToTheSameText() {
        assertEquals(bye, MuzoSongLink.encode(MuzoSongLink.parse(bye)!!))
        assertEquals(intoYou, MuzoSongLink.encode(MuzoSongLink.parse(intoYou)!!))
    }

    @Test fun roundTrip() {
        val song = MuzoSharedSong("dQw4w9WgXcQ", "Song & (Live) #1", "A + B", null, 213000L)
        val text = MuzoSongLink.encode(song)
        assertTrue(text.startsWith("muzo:song?k=yt%3AdQw4w9WgXcQ&t=Song+%26+%28Live%29+%231"))
        assertEquals(song, MuzoSongLink.parse(text))
    }

    @Test fun toleratesMissingFieldsAndUploads() {
        val s = MuzoSongLink.parse("muzo:song?k=up%3Aabc123&t=Demo&a=Me")
        assertNotNull(s)
        assertTrue(s!!.isUpload)
        assertNull(s.thumbnail)
        assertNull(s.durationMs)
    }

    @Test fun ignoresOrdinaryText() {
        assertNull(MuzoSongLink.parse("hey, listen to this"))
        assertNull(MuzoSongLink.parse("muzo:song?t=no+key"))
        assertNull(MuzoSongLink.parse(null))
    }
}
