package com.mochyy.mochymusic.telegram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TelegramTrackDetailsTest {
    @Test
    fun taggedAudioKeepsTags() {
        val m = deriveTrackMetadata(tagTitle = "Veridis Quo", tagPerformer = "Daft Punk", fileName = "track01.mp3")
        assertEquals("Veridis Quo", m.title)
        assertEquals("Daft Punk", m.artist)
    }

    @Test
    fun documentNameSplitsArtistAndTitle() {
        val m = deriveTrackMetadata(tagTitle = "", tagPerformer = null, fileName = "Daft Punk - Veridis Quo.flac")
        assertEquals("Veridis Quo", m.title)
        assertEquals("Daft Punk", m.artist)
    }

    @Test
    fun documentWithoutDashHasNoArtist() {
        val m = deriveTrackMetadata(tagTitle = "", tagPerformer = null, fileName = "Veridis Quo.flac")
        assertEquals("Veridis Quo", m.title)
        assertNull(m.artist)
    }

    @Test
    fun durations() {
        assertEquals("", formatTrackDuration(0))
        assertEquals("0:59", formatTrackDuration(59))
        assertEquals("1:01", formatTrackDuration(61))
        assertEquals("1:02:05", formatTrackDuration(3725))
    }

    @Test
    fun sizes() {
        assertEquals("", formatTrackSize(0))
        assertEquals("512 KB", formatTrackSize(512L * 1024))
        assertEquals("3.5 MB", formatTrackSize((3.5 * 1048576).toLong()))
    }
}
