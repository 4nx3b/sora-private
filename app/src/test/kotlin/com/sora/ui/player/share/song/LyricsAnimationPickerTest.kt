package com.sora.ui.player.share.song

import com.sora.constants.LyricsMotionStyle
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
