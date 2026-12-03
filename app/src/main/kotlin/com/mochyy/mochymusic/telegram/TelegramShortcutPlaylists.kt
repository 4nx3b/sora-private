package com.mochyy.mochymusic.telegram

import android.content.Context
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.db.entities.PlaylistEntity
import com.mochyy.mochymusic.db.entities.PlaylistSongMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber

object TelegramShortcutPlaylists {
    private const val TAG = "TelegramShortcut"
    private const val PageSize = 100
    private const val MaxPages = 50
    private const val ReadyTimeoutMs = 15_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncLock = Mutex()

    suspend fun ensure(context: Context, database: MusicDatabase, shortcut: TelegramShortcut): String = withContext(Dispatchers.IO) {
        val existing = shortcut.playlistId?.let { database.playlist(it).first() }
        if (existing != null) {
            val id = existing.playlist.id
            if (database.playlistSongs(id).first().isEmpty()) {
                runCatching { sync(context, database, shortcut.chatId, id, maxPages = 1) }
                    .onFailure { Timber.tag(TAG).w(it, "Telegram shortcut sync failed for chat ${shortcut.chatId}") }
            }
            return@withContext id
        }
        val entity = PlaylistEntity(name = shortcut.title, isEditable = true)
        database.insert(entity)
        runCatching { sync(context, database, shortcut.chatId, entity.id, maxPages = 1) }
            .onFailure { Timber.tag(TAG).w(it, "Telegram shortcut sync failed for chat ${shortcut.chatId}") }
        entity.id
    }

    fun refresh(context: Context, database: MusicDatabase, chatId: Long, playlistId: String) {
        scope.launch {
            runCatching { sync(context, database, chatId, playlistId) }
                .onFailure { Timber.tag(TAG).w(it, "Telegram shortcut sync failed for chat $chatId") }
        }
    }

    private suspend fun awaitReady(context: Context): Boolean {
        if (TelegramClient.isReady) return true
        if (!TelegramClient.startIfSessionExists(context.applicationContext)) return false
        return withTimeoutOrNull(ReadyTimeoutMs) {
            TelegramClient.authState.first { it is TelegramAuthState.Ready }
        } != null
    }

    internal suspend fun collectFresh(
        known: MutableSet<String>,
        maxPages: Int,
        fetch: suspend (TelegramMessageFilter, Long) -> TelegramAudioPage?,
    ): List<TelegramTrack> {
        val fresh = mutableListOf<TelegramTrack>()
        for (filter in TelegramMessageFilter.entries) {
            var from = 0L
            var pages = 0
            while (pages++ < maxPages) {
                val page = runCatching { fetch(filter, from) }
                    .onFailure { Timber.tag(TAG).w(it, "Telegram shortcut page fetch failed") }
                    .getOrNull() ?: break
                page.tracks.filterTo(fresh) { known.add(it.mediaId) }
                if (page.tracks.isEmpty() || page.nextFromMessageId == 0L || page.nextFromMessageId == from) break
                from = page.nextFromMessageId
            }
        }
        return fresh
    }

    suspend fun sync(context: Context, database: MusicDatabase, chatId: Long, playlistId: String, maxPages: Int = MaxPages): Int = syncLock.withLock {
        withContext(Dispatchers.IO) {
            if (!awaitReady(context)) {
                Timber.tag(TAG).w("Telegram is not ready (logged out or timed out); shortcut playlist for chat $chatId not filled")
                return@withContext 0
            }
            val channelTitle = runCatching { TelegramClient.channelInfo(chatId)?.title }.getOrNull()
            val existing = database.playlistSongs(playlistId).first()
            val known = existing.mapTo(HashSet()) { it.map.songId }
            var position = existing.maxOfOrNull { it.map.position }?.plus(1) ?: 0
            val fresh = collectFresh(known, maxPages) { filter, from -> TelegramClient.fetchAudioPage(chatId, from, PageSize, filter) }
            if (fresh.isEmpty()) return@withContext 0
            val ordered = fresh.sortedBy { it.dateSeconds }
            database.withTransaction {
                ordered.forEach { track ->
                    insert(track.toMediaMetadata(channelTitle))
                    upsert(track.toFormatEntity())
                    insert(PlaylistSongMap(playlistId = playlistId, songId = track.mediaId, position = position++))
                }
            }
            val playlist = database.playlist(playlistId).first()?.playlist
            if (playlist != null && playlist.thumbnailUrl == null) {
                ordered.firstNotNullOfOrNull { it.toMediaMetadata(channelTitle).thumbnailUrl }
                    ?.let { database.update(playlist.copy(thumbnailUrl = it)) }
            }
            ordered.size
        }
    }
}
