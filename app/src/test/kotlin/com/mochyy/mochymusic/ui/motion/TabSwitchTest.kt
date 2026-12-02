package com.mochyy.mochymusic.ui.motion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabSwitchTest {

    private val tabs = setOf("home", "search", "library", "settings")

    @Test
    fun onlyTabToTabCountsAsASwitch() {
        assertTrue(isTabSwitch("home", "library", tabs))
        assertTrue(isTabSwitch("search", "home", tabs))
        assertFalse(isTabSwitch("home", "home", tabs))
        assertFalse(isTabSwitch("home", "album/{albumId}", tabs))
        assertFalse(isTabSwitch("mochy_settings", "playback_settings", tabs))
        assertFalse(isTabSwitch(null, "home", tabs))
        assertFalse(isTabSwitch("library", null, tabs))
    }
}
