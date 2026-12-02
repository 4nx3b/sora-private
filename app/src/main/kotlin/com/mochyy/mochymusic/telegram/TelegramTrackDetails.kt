package com.mochyy.mochymusic.telegram

import java.util.Locale

enum class TrackSort { NEWEST, OLDEST, TITLE, ARTIST, DURATION }

fun formatTrackDuration(seconds: Int): String {
    if (seconds <= 0) return ""
    val h = seconds / 3600
    val m = seconds % 3600 / 60
    val s = seconds % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%d:%02d", m, s)
}

fun formatTrackSize(bytes: Long): String =
    when {
        bytes <= 0 -> ""
        bytes < 1024 * 1024 -> String.format(Locale.US, "%d KB", bytes / 1024)
        else -> String.format(Locale.US, "%.1f MB", bytes / 1048576.0)
    }

fun TelegramTrack.detailLine(): String =
    listOf(lookupMetadata.artist, formatTrackDuration(durationSeconds), formatTrackSize(sizeBytes))
        .filterNot { it.isNullOrBlank() }
        .joinToString(" · ")

fun sortTracks(list: List<TelegramTrack>, by: TrackSort): List<TelegramTrack> =
    when (by) {
        TrackSort.NEWEST -> list.sortedByDescending { it.messageId }
        TrackSort.OLDEST -> list.sortedBy { it.messageId }
        TrackSort.TITLE -> list.sortedBy { it.lookupMetadata.title.lowercase(Locale.ROOT) }
        TrackSort.ARTIST ->
            list.sortedWith(
                compareBy<TelegramTrack> { it.lookupMetadata.artist == null }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.lookupMetadata.artist.orEmpty() },
            )
        TrackSort.DURATION -> list.sortedByDescending { it.durationSeconds }
    }
