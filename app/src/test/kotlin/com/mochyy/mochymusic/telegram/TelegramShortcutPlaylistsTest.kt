package com.mochyy.mochymusic.telegram

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramShortcutPlaylistsTest {
    private fun track(id: Long) = TelegramTrack(
        chatId = -100L,
        messageId = id,
        fileId = id.toInt(),
        fileUniqueId = "u$id",
        title = "Song $id",
        performer = "Artist",
        fileName = "song$id.mp3",
        mimeType = "audio/mpeg",
        durationSeconds = 180,
        sizeBytes = 1000L,
        dateSeconds = id.toInt(),
        albumCoverMinithumbnail = null,
        thumbnailFileId = 0,
    )

    private val pageOne = TelegramAudioPage(tracks = listOf(track(1), track(2)), nextFromMessageId = 2L)
    private val pageTwo = TelegramAudioPage(tracks = listOf(track(2), track(3)), nextFromMessageId = 0L)

    private fun audioOnly(vararg pages: Pair<Long, TelegramAudioPage>): suspend (TelegramMessageFilter, Long) -> TelegramAudioPage? {
        val byFrom = pages.toMap()
        return { filter, from -> if (filter == TelegramMessageFilter.AUDIO) byFrom[from] else TelegramAudioPage(emptyList(), 0L) }
    }

    @Test
    fun twoPagesInOrderWithoutDuplicates() = runBlocking {
        val got = TelegramShortcutPlaylists.collectFresh(HashSet(), 50, audioOnly(0L to pageOne, 2L to pageTwo))
        assertEquals(listOf(1L, 2L, 3L), got.map { it.messageId })
    }

    @Test
    fun knownTracksAreSkipped() = runBlocking {
        val known = hashSetOf(track(1).mediaId)
        val got = TelegramShortcutPlaylists.collectFresh(known, 50, audioOnly(0L to pageOne, 2L to pageTwo))
        assertEquals(listOf(2L, 3L), got.map { it.messageId })
    }

    @Test
    fun failingSecondPageKeepsFirstPage() = runBlocking {
        val fetch: suspend (TelegramMessageFilter, Long) -> TelegramAudioPage? = { filter, from ->
            when {
                filter != TelegramMessageFilter.AUDIO -> null
                from == 0L -> pageOne
                else -> throw java.io.IOException("Telegram engine is not running")
            }
        }
        val got = TelegramShortcutPlaylists.collectFresh(HashSet(), 50, fetch)
        assertEquals(listOf(1L, 2L), got.map { it.messageId })
    }

    @Test
    fun emptyChannelGivesNothing() = runBlocking {
        val got = TelegramShortcutPlaylists.collectFresh(HashSet(), 50) { _, _ -> TelegramAudioPage(emptyList(), 0L) }
        assertTrue(got.isEmpty())
    }
}
