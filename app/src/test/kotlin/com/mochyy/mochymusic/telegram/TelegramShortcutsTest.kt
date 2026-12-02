package com.mochyy.mochymusic.telegram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramShortcutsTest {
    @Test
    fun roundTrip() {
        val list = listOf(TelegramShortcut(-100123L, "Lossless Hub"), TelegramShortcut(42L, "Tab\tand\nnewline"))
        val decoded = TelegramShortcuts.decode(TelegramShortcuts.encode(list))
        assertEquals(listOf(-100123L, 42L), decoded.map { it.chatId })
        assertEquals("Lossless Hub", decoded[0].title)
        assertEquals("Tab and newline", decoded[1].title)
    }

    @Test
    fun malformedInputIsIgnored() {
        assertTrue(TelegramShortcuts.decode(null).isEmpty())
        assertTrue(TelegramShortcuts.decode("").isEmpty())
        assertEquals(listOf(7L), TelegramShortcuts.decode("garbage\n7\tOk\n\tno id").map { it.chatId })
    }

    @Test
    fun toggleAddsThenRemoves() {
        val added = TelegramShortcuts.toggle("", 5L, "Five")
        assertEquals(listOf(5L), TelegramShortcuts.decode(added).map { it.chatId })
        assertTrue(TelegramShortcuts.decode(TelegramShortcuts.toggle(added, 5L, "Five")).isEmpty())
    }
}
