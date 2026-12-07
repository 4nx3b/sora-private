package com.mochyy.mochymusic.muzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MuzoPlaylistRouteTest {

    private val same: (String) -> String = { it }

    @Test
    fun publicPlaylistRoute() {
        assertEquals("muzo_playlist/public/abc?name=Mix", muzoPlaylistRoute(MuzoPlaylistSource.Public("abc"), "Mix", same))
    }

    @Test
    fun ownPlaylistRoute() {
        assertEquals("muzo_playlist/own/p1?name=Mix", muzoPlaylistRoute(MuzoPlaylistSource.Own("p1"), "Mix", same))
    }

    @Test
    fun routeReadsBackToTheSameSource() {
        assertEquals(MuzoPlaylistSource.Public("abc"), muzoPlaylistSourceOf("public", "abc"))
        assertEquals(MuzoPlaylistSource.Own("p1"), muzoPlaylistSourceOf("own", "p1"))
    }

    @Test
    fun unknownOrBlankGivesNothing() {
        assertNull(muzoPlaylistSourceOf("other", "abc"))
        assertNull(muzoPlaylistSourceOf("public", " "))
        assertNull(muzoPlaylistSourceOf(null, null))
    }
}
