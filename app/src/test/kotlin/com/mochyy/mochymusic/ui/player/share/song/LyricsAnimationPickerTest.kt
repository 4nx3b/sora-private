package com.mochyy.mochymusic.ui.player.share.song

import com.mochyy.mochymusic.constants.LyricsMotionStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsAnimationPickerTest {

    @Test
    fun everyStyleOfferedOnApi29() {
        assertEquals(LyricsMotionStyle.entries.toList(), shareAnimationStyles(29))
    }

    @Test
    fun onlyAccompanistMissingBelow29() {
        assertEquals(
            LyricsMotionStyle.entries.filter { it != LyricsMotionStyle.ACCOMPANIST },
            shareAnimationStyles(28),
        )
    }
}
