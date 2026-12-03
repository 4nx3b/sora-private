package com.mochyy.mochymusic.ui.screens.settings.telegram

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.asImageBitmap
import com.mochyy.mochymusic.telegram.TgStrippedJpeg
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.TelegramShortcutsKey
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.playback.queues.ListQueue
import com.mochyy.mochymusic.telegram.TelegramChannel
import com.mochyy.mochymusic.telegram.TelegramClient
import com.mochyy.mochymusic.telegram.TelegramMessageFilter
import com.mochyy.mochymusic.telegram.TelegramShortcuts
import com.mochyy.mochymusic.telegram.TelegramTrack
import com.mochyy.mochymusic.telegram.TrackSort
import com.mochyy.mochymusic.telegram.detailLine
import com.mochyy.mochymusic.telegram.sortTracks
import com.mochyy.mochymusic.telegram.telegramArtworkModel
import com.mochyy.mochymusic.telegram.toMediaMetadata
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import com.mochyy.mochymusic.ui.component.TelegramChatAvatar
import com.mochyy.mochymusic.ui.component.rememberSettingsHaptics
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.screens.muzo.MuzoPillButton
import com.mochyy.mochymusic.ui.theme.Radius
import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val TelegramChatRoutePattern = "telegram_chat/{chatId}"

fun telegramChatRoute(chatId: Long) = "telegram_chat/$chatId"

private const val PageSize = 50

private val SortLabels = mapOf(
    TrackSort.NEWEST to R.string.telegram_sort_newest,
    TrackSort.OLDEST to R.string.telegram_sort_oldest,
    TrackSort.TITLE to R.string.telegram_sort_title,
    TrackSort.ARTIST to R.string.telegram_sort_artist,
    TrackSort.DURATION to R.string.telegram_sort_duration,
)

@Composable
fun TelegramChatScreen(navController: NavController, chatId: Long) {
    val player = LocalPlayerConnection.current
    val haptics = rememberSettingsHaptics()
    val scope = rememberCoroutineScope()
    var channel by remember(chatId) { mutableStateOf<TelegramChannel?>(null) }
    var tracks by remember(chatId) { mutableStateOf<List<TelegramTrack>>(emptyList()) }
    var next by remember(chatId) { mutableLongStateOf(0L) }
    var loading by remember(chatId) { mutableStateOf(true) }
    var failed by remember(chatId) { mutableStateOf(false) }
    var ended by remember(chatId) { mutableStateOf(false) }
    var query by rememberSaveable(chatId) { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(TrackSort.NEWEST) }
    var results by remember(chatId) { mutableStateOf<List<TelegramTrack>?>(null) }
    var shortcutsRaw by rememberPreference(TelegramShortcutsKey, defaultValue = "")
    val saved = remember(shortcutsRaw, chatId) { TelegramShortcuts.decode(shortcutsRaw).any { it.chatId == chatId } }

    suspend fun loadPage() {
        loading = true
        val page = runCatching { TelegramClient.fetchAudioPage(chatId, next, PageSize, TelegramMessageFilter.AUDIO) }.getOrNull()
        if (page == null) {
            failed = tracks.isEmpty()
        } else {
            failed = false
            val seen = tracks.mapTo(HashSet()) { it.messageId }
            tracks = tracks + page.tracks.filter { seen.add(it.messageId) }
            ended = page.tracks.isEmpty() || page.nextFromMessageId == 0L || page.nextFromMessageId == next
            next = page.nextFromMessageId
        }
        loading = false
    }

    LaunchedEffect(chatId) {
        channel = runCatching { TelegramClient.channelInfo(chatId) }.getOrNull()
        loadPage()
    }

    LaunchedEffect(chatId, query) {
        if (query.isBlank()) {
            results = null
            return@LaunchedEffect
        }
        delay(300)
        results = runCatching { TelegramClient.searchChatTracks(chatId, query.trim()) }.getOrDefault(emptyList())
    }

    val shown = remember(tracks, results, sort) { sortTracks(results ?: tracks, sort) }

    fun play(shuffle: Boolean, start: Int = 0) {
        if (shown.isEmpty()) return
        val title = channel?.title
        val list = if (shuffle) shown.shuffled() else shown
        val items = list.map { it.toMediaMetadata(title).toMediaItem() }
        player?.playQueue(ListQueue(title = title, items = items, startIndex = if (shuffle) 0 else start))
    }

    SubSettingsScaffold(
        title = channel?.title ?: stringResource(R.string.telegram_title),
        onBack = { navController.navigateUp() },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                channel?.let { TelegramChatAvatar(it, 56.dp) }
                Spacer(Modifier.width(Space.m))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = channel?.title ?: stringResource(R.string.telegram_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MuzoColors.Text,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    if (shown.isNotEmpty()) {
                        Text(
                            text = shown.size.toString(),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MuzoColors.Muted,
                        )
                    }
                }
            }
            Spacer(Modifier.height(Space.l))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s), modifier = Modifier.fillMaxWidth()) {
                MuzoPillButton(stringResource(R.string.telegram_play_all), primary = true, enabled = shown.isNotEmpty(), onClick = { haptics.tap(); play(false) }, modifier = Modifier.weight(1f))
                MuzoPillButton(stringResource(R.string.telegram_shuffle), primary = false, enabled = shown.isNotEmpty(), onClick = { haptics.tap(); play(true) }, modifier = Modifier.weight(1f))
                MuzoPillButton(
                    stringResource(if (saved) R.string.telegram_shortcut_saved else R.string.telegram_shortcut_save),
                    primary = false,
                    enabled = true,
                    onClick = {
                        haptics.tap()
                        shortcutsRaw = TelegramShortcuts.toggle(shortcutsRaw, chatId, channel?.title ?: chatId.toString())
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(Space.l))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text(stringResource(R.string.telegram_search_songs)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.telegram_search_clear))
                        }
                    }
                } else {
                    null
                },
                shape = RoundedCornerShape(Radius.m),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Space.s))
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            ) {
                TrackSort.entries.forEach { option ->
                    val selected = sort == option
                    FilterChip(
                        selected = selected,
                        onClick = { sort = option },
                        label = { Text(stringResource(SortLabels.getValue(option))) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        } else {
                            null
                        },
                    )
                }
            }
            Spacer(Modifier.height(Space.m))
            val muted = MaterialTheme.typography.bodyMedium
            when {
                failed -> Text(stringResource(R.string.telegram_songs_failed), color = MuzoColors.Muted, style = muted)
                shown.isEmpty() && loading && results == null -> Text(stringResource(R.string.telegram_starting), color = MuzoColors.Muted, style = muted)
                shown.isEmpty() -> Text(stringResource(R.string.telegram_no_songs), color = MuzoColors.Muted, style = muted)
            }
            shown.forEachIndexed { index, track ->
                SongRow(track) { haptics.tap(); play(false, index) }
            }
            if (results == null && tracks.isNotEmpty() && !ended) {
                Spacer(Modifier.height(Space.s))
                MuzoPillButton(stringResource(R.string.telegram_load_more), primary = false, enabled = !loading, onClick = { haptics.tap(); scope.launch { loadPage() } }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(Space.xl))
        }
    }
}

@Composable
private fun SongRow(track: TelegramTrack, onClick: () -> Unit) {
    val details = remember(track.messageId) { track.detailLine() }
    val preview = remember(track.messageId) {
        track.albumCoverMinithumbnail?.let { bytes ->
            val jpeg = TgStrippedJpeg.reconstruct(bytes) ?: bytes
            runCatching { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.asImageBitmap() }.getOrNull()
        }
    }
    com.mochyy.mochymusic.ui.design.TrackRow(
        cover = telegramArtworkModel(track),
        title = track.lookupMetadata.title,
        meta = details.ifEmpty { null },
        onClick = onClick,
        contentPadding = 0.dp,
        coverPlaceholder = if (preview != null) {
            { Image(preview, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        } else {
            null
        },
    )
}
