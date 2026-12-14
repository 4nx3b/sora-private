package com.sora.ui.launch

import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchIntroTimingTest {

    @Test
    fun markEntryTakes300Ms() {
        assertEquals(300, MarkEntryMillis)
    }
}
