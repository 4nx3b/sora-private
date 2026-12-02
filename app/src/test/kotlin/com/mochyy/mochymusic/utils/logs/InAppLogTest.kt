package com.mochyy.mochymusic.utils.logs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InAppLogTest {

    private fun line(p: Int, msg: String, tag: String = "T") = LogLine(0L, p, tag, msg, null)

    @Test
    fun capacityDropsTheOldest() {
        InAppLog.clear()
        InAppLog.capacity = 100
        repeat(150) { InAppLog.add(line(4, "m$it")) }
        val all = InAppLog.snapshot()
        assertEquals(100, all.size)
        assertEquals("m50", all.first().message)
        assertEquals("m149", all.last().message)
        InAppLog.clear()
    }

    @Test
    fun filtersByLevelAndQuery() {
        val lines = listOf(line(2, "verbose a"), line(5, "warn b"), line(6, "error b", tag = "Net"))
        assertEquals(3, filterLogs(lines, emptySet(), "").size)
        assertEquals(listOf("warn b"), filterLogs(lines, setOf(5), "").map { it.message })
        assertEquals(2, filterLogs(lines, emptySet(), "B").size)
        assertEquals(1, filterLogs(lines, emptySet(), "net").size)
    }

    @Test
    fun redactsSecrets() {
        val out = redact("key atp_0123456789abcdef Authorization: Bearer abc.def phone +44 7700 900123")
        assertFalse(out.contains("0123456789abcdef"))
        assertFalse(out.contains("abc.def"))
        assertFalse(out.contains("900123"))
        assertTrue(out.contains("atp_***"))
    }

    @Test
    fun formatsALine() {
        val text = formatLog(LogLine(0L, 5, "Tag", "hello", null))
        assertTrue(text.matches(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3} W/Tag: hello")))
    }
}
