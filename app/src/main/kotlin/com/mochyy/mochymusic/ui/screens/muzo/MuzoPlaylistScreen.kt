// MuzoPlaylistScreen.kt
// A Muzo playlist opened from a profile: its songs as a list. Nothing plays until a song, Play or Shuffle is tapped.

package com.mochyy.mochymusic.ui.screens.muzo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.importer.ImportedTrack
import com.mochyy.mochymusic.muzo.MuzoPlaylistSongs
import com.mochyy.mochymusic.muzo.muzoPlaylistSourceOf
import com.mochyy.mochymusic.ui.theme.Space

const val MuzoPlaylistRoute = "muzo_playlist/{kind}/{key}?name={name}"

@Composable
fun MuzoPlaylistScreen(navController: NavController, kind: String?, key: String?, name: String) {
    val context = LocalContext.current
    val player = LocalPlayerConnection.current
    val source = remember(kind, key) { muzoPlaylistSourceOf(kind, key) }
    var attempt by remember { mutableIntStateOf(0) }
    // null while loading; the songs load here, on this screen's lifetime, and nothing plays on open
    var songs by remember(kind, key) { mutableStateOf<List<ImportedTrack>?>(null) }
    LaunchedEffect(source, attempt) {
        // no source: nothing can be fetched, so nothing is tried (the screen says it can't be opened)
        if (source == null) return@LaunchedEffect
        songs = null
        songs = MuzoPlaylistSongs.load(context, source)
    }

    MuzoPage {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = MuzoGutter, vertical = Space.s),
        ) {
            MuzoRoundIconButton(
                R.drawable.arrow_back_ios,
                stringResource(R.string.back_content_desc),
                { navController.navigateUp() },
                Modifier.align(Alignment.CenterStart),
            )
            Text(
                name,
                color = MuzoColors.Text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 64.dp),
            )
        }
        val list = songs
        when {
            // another user's playlist with no share code: it can't be fetched, so no Retry
            source == null -> MuzoNote(stringResource(R.string.muzo_playlist_cant_open))
            list == null -> MuzoNote(stringResource(R.string.muzo_loading))
            // a real fetch that came back empty: Retry can help
            list.isEmpty() -> MuzoNote(
                stringResource(R.string.muzo_playlist_empty),
                actionLabel = stringResource(R.string.muzo_playlist_retry),
                onAction = { attempt++ },
            )
            else -> {
                // the count and Play / Shuffle stay above the list, so they don't scroll away
                Text(
                    pluralStringResource(R.plurals.muzo_song_count, list.size, list.size),
                    color = MuzoColors.Muted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = MuzoGutter, vertical = Space.s),
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = MuzoGutter, vertical = Space.s)) {
                    MuzoPillButton(
                        stringResource(R.string.muzo_playlist_play),
                        primary = true,
                        onClick = {
                            player?.let {
                                it.player.shuffleModeEnabled = false
                                it.playQueue(MuzoPlaylistSongs.queue(name, list, 0))
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(Space.s))
                    MuzoPillButton(
                        stringResource(R.string.muzo_playlist_shuffle),
                        primary = false,
                        onClick = {
                            // the player's own shuffle, so the queue shows it on and next/previous follow it
                            player?.let {
                                it.playQueue(MuzoPlaylistSongs.queue(name, list, 0))
                                it.player.shuffleModeEnabled = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = muzoBottomPadding()) {
                    itemsIndexed(list, key = { i, t -> "${t.videoId}#$i" }) { i, t ->
                        // the tapped song starts, with the playlist (in order) as the queue
                        com.mochyy.mochymusic.ui.design.TrackRow(
                            cover = t.thumbnailUrl,
                            title = t.title,
                            meta = t.artist,
                            onClick = {
                                player?.let {
                                    it.player.shuffleModeEnabled = false
                                    it.playQueue(MuzoPlaylistSongs.queue(name, list, i))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
