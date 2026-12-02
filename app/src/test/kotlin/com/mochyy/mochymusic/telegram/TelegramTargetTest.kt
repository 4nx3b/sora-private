package com.mochyy.mochymusic.telegram

import org.junit.Assert.assertEquals
import org.junit.Test

class TelegramTargetTest {

    @Test
    fun usernamesInEveryForm() {
        val want = TelegramTarget.Username("sorachannel")
        assertEquals(want, parseTelegramTarget("@sorachannel"))
        assertEquals(want, parseTelegramTarget("t.me/sorachannel"))
        assertEquals(want, parseTelegramTarget("  https://t.me/sorachannel/  "))
        assertEquals(want, parseTelegramTarget("tg://resolve?domain=sorachannel"))
    }

    @Test
    fun inviteLinksInEveryForm() {
        val want = TelegramTarget.InviteLink("https://t.me/+AbCdEf12345")
        assertEquals(want, parseTelegramTarget("https://t.me/+AbCdEf12345"))
        assertEquals(want, parseTelegramTarget("t.me/joinchat/AbCdEf12345"))
        assertEquals(want, parseTelegramTarget("tg://join?invite=AbCdEf12345"))
    }

    @Test
    fun plainTextIsAQueryAndJunkIsInvalid() {
        assertEquals(TelegramTarget.Query("lofi beats"), parseTelegramTarget(" lofi beats "))
        assertEquals(TelegramTarget.Invalid, parseTelegramTarget("   "))
        assertEquals(TelegramTarget.Invalid, parseTelegramTarget("@a"))
        assertEquals(TelegramTarget.Invalid, parseTelegramTarget("https://t.me/+x"))
        assertEquals(TelegramTarget.Invalid, parseTelegramTarget("ftp://example.com"))
    }

    @Test
    fun foldersFilterTheChatList() {
        val channel = TelegramChannel(1, "Channel", "ch", 10, true, null)
        val group = TelegramChannel(2, "Group", null, 5, false, null)
        val chats = listOf(channel, group)
        assertEquals(chats, filterChats(chats, TelegramFolder.All, emptySet()))
        assertEquals(listOf(channel), filterChats(chats, TelegramFolder.Channels, emptySet()))
        assertEquals(listOf(group), filterChats(chats, TelegramFolder.Groups, emptySet()))
        assertEquals(listOf(group), filterChats(chats, TelegramFolder.Joined, setOf(2L)))
    }
}
