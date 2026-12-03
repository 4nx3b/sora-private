package com.mochyy.mochymusic.telegram

import com.mochyy.mochymusic.db.MusicDatabase
import com.music.innertube.YouTube
import com.music.innertube.models.MediaInfo
import com.music.innertube.models.SongItem
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

object TelegramSongInfo {
    private val matches = ConcurrentHashMap<String, String>()

    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    suspend fun youTubeMatchInfo(database: MusicDatabase, mediaId: String): MediaInfo? = withContext(Dispatchers.IO) {
        val id = TelegramMediaId.decode(mediaId) ?: return@withContext null
        val track = runCatching { TelegramClient.resolveTrack(id.chatId, id.messageId) }.getOrNull()
        if (track != null) runCatching { database.upsert(track.toFormatEntity()) }
        val stored = runCatching { database.song(mediaId).first() }.getOrNull()
        val title = track?.lookupMetadata?.title ?: stored?.song?.title ?: return@withContext null
        val artist = track?.lookupMetadata?.artist ?: stored?.artists?.firstOrNull()?.name
        val duration = track?.durationSeconds ?: 0
        val videoId = matches[mediaId] ?: run {
            val items = YouTube.search(listOfNotNull(title, artist).joinToString(" "), YouTube.SearchFilter.FILTER_SONG)
                .getOrNull()?.items.orEmpty().filterIsInstance<SongItem>()
            val want = norm(title)
            val wantArtist = artist?.let(::norm).orEmpty()
            items.firstOrNull { item ->
                val got = norm(item.title)
                val itemDuration = item.duration ?: return@firstOrNull false
                val artistOk = wantArtist.isNotEmpty() && item.artists.any { norm(it.name).let { a -> a.contains(wantArtist) || wantArtist.contains(a) } }
                val titleOk = want.isNotEmpty() && (got == want || ((want.length >= 6 || artistOk) && (got.contains(want) || want.contains(got))))
                titleOk && duration > 0 && abs(itemDuration - duration) <= 5
            }?.id?.also { matches[mediaId] = it }
        } ?: return@withContext null
        YouTube.getMediaInfo(videoId).getOrNull()
    }
}
