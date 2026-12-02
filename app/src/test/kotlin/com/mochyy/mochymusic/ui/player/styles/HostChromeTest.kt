package com.mochyy.mochymusic.ui.player.styles

import com.mochyy.mochymusic.constants.PlayerStyle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostChromeTest {

    @Test
    fun appleMusicKeepsOnlyItsOwnTopControl() {
        assertFalse(showsHostHandle(PlayerStyle.APPLE_MUSIC))
        assertTrue(showsHostHandle(PlayerStyle.FLAGSHIP))
        assertTrue(showsHostHandle(PlayerStyle.TIKTOK))
        assertTrue(showsHostHandle(PlayerStyle.HALO))
    }
}
