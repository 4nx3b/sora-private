// MuzoPlaylistPlay.kt
// Opening a playlist from a Muzo profile: where its songs come from, and fetching them through the existing signed
// requests (MuzoAuthService is not touched).

package com.mochyy.mochymusic.muzo

import android.content.Context
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.importer.ImportedTrack
import com.mochyy.mochymusic.muzo.MuzoAuthService.Answer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** where a profile playlist's songs can be read from */
sealed interface MuzoPlaylistSource {
    /** a shared playlist: /api/playlists/public/<code> */
    data class Public(val shareCode: String) : MuzoPlaylistSource

    /** one of your own playlists: /api/playlists, matched by id */
    data class Own(val id: String) : MuzoPlaylistSource
}

/** pure: the share code when there is one, your own list on your own profile, else null (nothing to open) */
fun muzoPlaylistSource(ref: MuzoPlaylistRef, own: Boolean): MuzoPlaylistSource? {
    val code = ref.shareCode?.takeIf { it.isNotBlank() }
    return when {
        code != null -> MuzoPlaylistSource.Public(code)
        own -> MuzoPlaylistSource.Own(ref.id)
        else -> null
    }
}

object MuzoPlaylistSongs {

    /** the playlist's playable songs (with a YouTube id); empty when Muzo returns nothing */
    suspend fun load(context: Context, source: MuzoPlaylistSource): List<ImportedTrack> = withContext(Dispatchers.IO) {
        val songs = when (source) {
            is MuzoPlaylistSource.Public ->
                read(context, "/api/playlists/public/${MuzoService.encode(source.shareCode)}")
                    ?.let(MuzoRestoreParse::publicPlaylist)?.songs.orEmpty()
            is MuzoPlaylistSource.Own -> {
                val mine = read(context, "/api/playlists")?.let(MuzoRestoreParse::playlists).orEmpty()
                    .firstOrNull { it.id == source.id }
                // a present-but-empty list still falls through to the public share-code load
                mine?.songs?.takeIf { it.isNotEmpty() } ?: mine?.shareCode?.let { load(context, MuzoPlaylistSource.Public(it)) }.orEmpty()
            }
        }
        songs.filter { !it.videoId.isNullOrBlank() }
    }

    /** the songs as a queue, built the way MuzoRadioQueue builds its items */
    fun queue(name: String, songs: List<ImportedTrack>): com.mochyy.mochymusic.playback.queues.ListQueue =
        com.mochyy.mochymusic.playback.queues.ListQueue(
            title = name,
            items = songs.mapNotNull { t ->
                val id = t.videoId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                com.mochyy.mochymusic.models.MediaMetadata(
                    id = id,
                    title = t.title,
                    artists = listOf(com.mochyy.mochymusic.models.MediaMetadata.Artist(id = null, name = t.artist)),
                    duration = ((t.durationMs ?: 0L) / 1000L).toInt(),
                    thumbnailUrl = t.thumbnailUrl,
                ).toMediaItem()
            },
        )

    private suspend fun read(context: Context, path: String): String? =
        when (val a = MuzoSocialService.get(context, path)) {
            is Answer.Ok -> a.value
            is Answer.Fail -> null
        }
}
