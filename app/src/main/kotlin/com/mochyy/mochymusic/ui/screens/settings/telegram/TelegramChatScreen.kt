package com.mochyy.mochymusic.ui.screens.settings.telegram

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.extensions.toMediaItem
import com.mochyy.mochymusic.playback.queues.ListQueue
import com.mochyy.mochymusic.telegram.TelegramChannel
import com.mochyy.mochymusic.telegram.TelegramClient
import com.mochyy.mochymusic.telegram.TelegramMessageFilter
import com.mochyy.mochymusic.telegram.TelegramTrack
import com.mochyy.mochymusic.telegram.telegramArtworkModel
import com.mochyy.mochymusic.telegram.toMediaMetadata
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import com.mochyy.mochymusic.ui.component.TelegramChatAvatar
import com.mochyy.mochymusic.ui.component.rememberSettingsHaptics
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.screens.muzo.MuzoPillButton
import kotlinx.coroutines.launch

const val TelegramChatRoutePattern = "telegram_chat/{chatId}"

fun telegramChatRoute(chatId: Long) = "telegram_chat/$chatId"

private const val PageSize = 50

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

    fun play(shuffle: Boolean, start: Int = 0) {
        if (tracks.isEmpty()) return
        val title = channel?.title
        val list = if (shuffle) tracks.shuffled() else tracks
        val items = list.map { it.toMediaMetadata(title).toMediaItem() }
        player?.playQueue(ListQueue(title = title, items = items, startIndex = if (shuffle) 0 else start))
    }

    SubSettingsScaffold(
        title = channel?.title ?: stringResource(R.string.telegram_title),
        onBack = { navController.navigateUp() },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            channel?.let { TelegramChatAvatar(it, 96.dp) }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MuzoPillButton(stringResource(R.string.telegram_play_all), primary = true, enabled = tracks.isNotEmpty(), onClick = { haptics.tap(); play(false) }, modifier = Modifier.weight(1f))
                MuzoPillButton(stringResource(R.string.telegram_shuffle), primary = false, enabled = tracks.isNotEmpty(), onClick = { haptics.tap(); play(true) }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            when {
                failed -> Text(stringResource(R.string.telegram_songs_failed), color = MuzoColors.Muted, fontSize = 14.sp)
                tracks.isEmpty() && loading -> Text(stringResource(R.string.telegram_starting), color = MuzoColors.Muted, fontSize = 14.sp)
                tracks.isEmpty() -> Text(stringResource(R.string.telegram_no_songs), color = MuzoColors.Muted, fontSize = 14.sp)
            }
            tracks.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    pair.forEachIndexed { col, track ->
                        SongTile(track, channel?.title, Modifier.weight(1f)) { haptics.tap(); play(false, row * 2 + col) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (tracks.isNotEmpty() && !ended) {
                MuzoPillButton(stringResource(R.string.telegram_load_more), primary = false, enabled = !loading, onClick = { haptics.tap(); scope.launch { loadPage() } }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SongTile(track: TelegramTrack, channelTitle: String?, modifier: Modifier, onClick: () -> Unit) {
    val meta = remember(track.messageId) { track.toMediaMetadata(channelTitle) }
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(shape).background(MuzoColors.Field).clickable(onClick = onClick).padding(8.dp)) {
        AsyncImage(
            model = telegramArtworkModel(track),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(MuzoColors.Raised),
        )
        Spacer(Modifier.height(6.dp))
        Text(meta.title, color = MuzoColors.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(meta.artists.joinToString { it.name }, color = MuzoColors.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
