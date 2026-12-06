package com.mochyy.mochymusic.ui.player.share

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics
import com.mochyy.mochymusic.lyrics.AccompanistLyricsCache
import com.mochyy.mochymusic.lyrics.LyricsEntry

/**
 * The real Accompanist lyrics in a share: the library's own KaraokeLyricsView over the picked lines, with the same
 * arguments the lyrics page uses. [positionMs] is the share's clock (the preview playhead, or the export's per-frame
 * playhead, which also steps the offscreen frame clock), never the player, so its animations advance frame by frame
 * in an export too. Android 10+ only (the library's floor); callers gate on that.
 */
@Composable
internal fun ShareAccompanistLyrics(
    entries: List<LyricsEntry>,
    positionMs: () -> Long,
    textColor: Color,
    height: Dp,
) {
    val initial = remember(entries) { AccompanistLyricsCache.peek(entries)?.takeIf { it.lines.isNotEmpty() } }
    // built once per selection, off the main thread when not cached
    val model by produceState<SyncedLyrics?>(initial, entries) {
        value = initial ?: AccompanistLyricsCache.get(entries).takeIf { it.lines.isNotEmpty() }
    }
    val listState = rememberLazyListState()
    val position: () -> Int = remember(positionMs) { { positionMs().toInt() } }
    val lyrics = model ?: return
    com.mocharealm.accompanist.lyrics.ui.composable.lyrics.KaraokeLyricsView(
        listState = listState,
        lyrics = lyrics,
        currentPosition = position,
        onLineClicked = { },
        onLinePressed = { },
        textColor = textColor,
        blendMode = BlendMode.SrcOver,
        useBlurEffect = false,
        modifier = Modifier.fillMaxWidth().height(height),
    )
}
