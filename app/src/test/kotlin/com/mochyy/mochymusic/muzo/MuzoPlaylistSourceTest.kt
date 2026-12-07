package com.mochyy.mochymusic.muzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MuzoPlaylistSourceTest {

    private fun ref(code: String?) = MuzoPlaylistRef("p1", "Mix", null, 3, code)

    @Test
    fun shareCodeWinsOnAnyProfile() {
        assertEquals(MuzoPlaylistSource.Public("abc"), muzoPlaylistSource(ref("abc"), own = false))
        assertEquals(MuzoPlaylistSource.Public("abc"), muzoPlaylistSource(ref("abc"), own = true))
    }

    @Test
    fun ownProfileFallsBackToTheId() {
        assertEquals(MuzoPlaylistSource.Own("p1"), muzoPlaylistSource(ref(null), own = true))
        assertEquals(MuzoPlaylistSource.Own("p1"), muzoPlaylistSource(ref("  "), own = true))
    }

    @Test
    fun otherProfileWithoutCodeHasNothingToOpen() {
        assertNull(muzoPlaylistSource(ref(null), own = false))
    }
}
