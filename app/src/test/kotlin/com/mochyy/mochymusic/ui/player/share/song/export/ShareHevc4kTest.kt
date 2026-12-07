package com.mochyy.mochymusic.ui.player.share.song.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareHevc4kTest {

    @Test
    fun hevcAt4kIsAlwaysSelectable() {
        assertTrue(codecSelectable(ShareCodec.HEVC, ShareQuality.UltraHd, encodes = true))
        assertTrue(codecSelectable(ShareCodec.HEVC, ShareQuality.UltraHd, encodes = false))
        assertTrue(forcedHevc4k(ShareCodec.HEVC, ShareQuality.UltraHd))
    }

    @Test
    fun hevcAt4kIsNeverSwitchedBack() {
        assertEquals(ShareCodec.HEVC, keepCodecOnChange(ShareCodec.HEVC, ShareQuality.UltraHd, encodes = false))
    }

    @Test
    fun otherPairsKeepTheOldRule() {
        assertTrue(codecSelectable(ShareCodec.H264, ShareQuality.UltraHd, encodes = false))
        assertFalse(codecSelectable(ShareCodec.HEVC, ShareQuality.FullHd, encodes = false))
        assertTrue(codecSelectable(ShareCodec.HEVC, ShareQuality.FullHd, encodes = true))
        assertFalse(codecSelectable(ShareCodec.AV1, ShareQuality.UltraHd, encodes = false))
        assertFalse(codecSelectable(ShareCodec.VP9, ShareQuality.UltraHd, encodes = false))
        assertEquals(ShareCodec.H264, keepCodecOnChange(ShareCodec.AV1, ShareQuality.UltraHd, encodes = false))
        assertEquals(ShareCodec.H264, keepCodecOnChange(ShareCodec.HEVC, ShareQuality.FullHd, encodes = false))
        assertFalse(forcedHevc4k(ShareCodec.H264, ShareQuality.UltraHd))
    }
}
