package com.mochyy.mochymusic.ui.player.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.lyrics.LyricsEntry
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.ui.player.share.song.LyricsSongShare

/** one lyrics share waiting to be shown: the song, the picked session and the lines it came from */
internal class LyricsShareRequest(
    val song: MediaMetadata,
    val session: LyricsShareSession,
    val lines: List<LyricsEntry>,
)

/**
 * Where a player style's share lands. It lives outside the style (the TikTok and Apple Music
 * lyrics menu closes itself after a tap, which would take a dialog inside it down with it), and
 * [LyricsShareHost] in MainActivity shows it.
 */
internal object LyricsShareRequests {
    var pending by mutableStateOf<LyricsShareRequest?>(null)
}

/**
 * Opens the same lyrics share the default lyrics screen opens, from the lines a style already
 * shows (nothing is fetched again). [startIndex] is the held line in [lines]; null picks the first.
 */
@Composable
internal fun rememberLyricsShareLauncher(): (lines: List<LyricsEntry>, startIndex: Int?) -> Unit {
    val connection = LocalPlayerConnection.current
    val metadata = connection?.mediaMetadata?.collectAsState()?.value
    val current by rememberUpdatedState(metadata)
    return remember {
        { lines: List<LyricsEntry>, startIndex: Int? ->
            val meta = current
            if (meta != null) {
                val shareable = lines.mapIndexedNotNull { i, e -> e.text.trim().takeIf { it.isNotEmpty() }?.let { i to it } }
                if (shareable.isNotEmpty()) {
                    val held = startIndex?.let { s -> shareable.indexOfFirst { it.first == s } }?.takeIf { it >= 0 } ?: 0
                    LyricsShareRequests.pending = LyricsShareRequest(
                        song = meta,
                        session = LyricsShareSession(
                            song = ShareSong(meta.title, meta.artists.joinToString { it.name }, meta.thumbnailUrl),
                            lines = shareable.map { it.second },
                            entries = shareable.map { lines[it.first] },
                            held = held,
                            flightSource = null,
                        ),
                        lines = lines,
                    )
                }
            }
        }
    }
}

/** shows a style's pending lyrics share; placed once in MainActivity, over everything */
@Composable
internal fun LyricsShareHost() {
    val request = LyricsShareRequests.pending ?: return
    LyricsSongShare(request.song, request.session, request.lines, onDismiss = { LyricsShareRequests.pending = null })
}
