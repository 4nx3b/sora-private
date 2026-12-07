package com.mochyy.mochymusic.lyrics

import com.mochyy.mochymusic.constants.LyricsMotionStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomLyricsStylesTest {

    @Test
    fun roundTripsThroughJson() {
        val styles = listOf(
            CustomLyricsStyle(id = "a", name = "Soft rise", glow = 0.4f, wordRise = 1.8f),
            CustomLyricsStyle(id = "b", name = "Flat", base = LyricsMotionStyle.PLAIN, risesWords = false, shaded = false),
        )
        assertEquals(styles, CustomLyricsStyles.decode(CustomLyricsStyles.encode(styles)))
    }

    @Test
    fun unreadableTextGivesNoStyles() {
        assertTrue(CustomLyricsStyles.decode("not json at all").isEmpty())
        assertTrue(CustomLyricsStyles.decode("").isEmpty())
        assertTrue(CustomLyricsStyles.decode(null).isEmpty())
    }

    @Test
    fun defaultsMatchTheBuiltInMotionStyle() {
        val fresh = CustomLyricsStyle(id = "x", name = "Mine")
        assertEquals(LyricsMotionStyle.MOTION, fresh.base)
        assertEquals(LyricsMotionStyle.MOTION.risesWords, fresh.risesWords)
        assertEquals(LyricsMotionStyle.MOTION.shaded, fresh.shaded)
        assertEquals(1f, fresh.wordRise, 0f)
        assertEquals(1f, fresh.glow, 0f)
        assertEquals(1f, fresh.activeScale, 0f)
        assertEquals(1f, fresh.inactiveAlpha, 0f)
    }
}
