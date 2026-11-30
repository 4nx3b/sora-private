package com.mochyy.mochymusic.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class TrimActionTest {

    @Test
    fun mapsAndroidTrimLevels() {
        assertEquals(TrimAction.None, trimActionFor(5))
        assertEquals(TrimAction.HalveImages, trimActionFor(10))
        assertEquals(TrimAction.HalveImages, trimActionFor(15))
        assertEquals(TrimAction.HalveImages, trimActionFor(20))
        assertEquals(TrimAction.HalveImages, trimActionFor(40))
        assertEquals(TrimAction.ClearAll, trimActionFor(60))
        assertEquals(TrimAction.ClearAll, trimActionFor(80))
    }

    @Test
    fun moderateTrimTouchesNothing() {
        val calls = mutableListOf<String>()
        applyTrim(trimActionFor(5), { calls += "half" }, { calls += "clear" })
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun halvingAndClearingRunOnlyTheirOwnAction() {
        val half = mutableListOf<String>()
        applyTrim(trimActionFor(20), { half += "half" }, { half += "clear" })
        assertEquals(listOf("half"), half)
        val clear = mutableListOf<String>()
        applyTrim(trimActionFor(80), { clear += "half" }, { clear += "clear" })
        assertEquals(listOf("clear"), clear)
    }

    @Test
    fun imageCacheFallbackIsTheDefault() {
        assertEquals(ImageDiskCacheDefaultMb, imageDiskCacheMb(null))
    }
}
