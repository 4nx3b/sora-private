package com.mochyy.mochymusic.telegram

import org.junit.Assert.assertEquals
import org.junit.Test

class TelegramTrackSortTest {
    private fun track(id: Long, title: String, performer: String?, seconds: Int) =
        TelegramTrack(
            chatId = 1L,
            messageId = id,
            fileId = id.toInt(),
            fileUniqueId = "u$id",
            title = title,
            performer = performer,
            fileName = "$title.mp3",
            mimeType = "audio/mpeg",
            durationSeconds = seconds,
            sizeBytes = 0L,
            dateSeconds = 0,
            albumCoverMinithumbnail = null,
            thumbnailFileId = 0,
        )

    private val list = listOf(
        track(2, "beta", "Zed", 120),
        track(3, "Alpha", null, 300),
        track(1, "gamma", "abba", 60),
    )

    @Test
    fun newest() = assertEquals(listOf(3L, 2L, 1L), sortTracks(list, TrackSort.NEWEST).map { it.messageId })

    @Test
    fun oldest() = assertEquals(listOf(1L, 2L, 3L), sortTracks(list, TrackSort.OLDEST).map { it.messageId })

    @Test
    fun title() = assertEquals(listOf(3L, 2L, 1L), sortTracks(list, TrackSort.TITLE).map { it.messageId })

    @Test
    fun artistNullsLast() = assertEquals(listOf(1L, 2L, 3L), sortTracks(list, TrackSort.ARTIST).map { it.messageId })

    @Test
    fun durationLongestFirst() = assertEquals(listOf(3L, 2L, 1L), sortTracks(list, TrackSort.DURATION).map { it.messageId })
}
