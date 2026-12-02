package com.mochyy.mochymusic.telegram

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

object TelegramShortcutPlaylists {
    private const val PageSize = 100
    private const val MaxPages = 50
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncLock = Mutex()

    suspend fun ensure(database: MusicDatabase, shortcut: TelegramShortcut): String = withContext(Dispatchers.IO) {
        val existing = shortcut.playlistId?.let { database.playlist(it).first() }
        if (existing != null) return@withContext existing.playlist.id
        val entity = PlaylistEntity(name = shortcut.title, isEditable = true)
        database.insert(entity)
        runCatching { sync(database, shortcut.chatId, entity.id, maxPages = 1) }
        entity.id
    }

    fun refresh(database: MusicDatabase, chatId: Long, playlistId: String) {
        scope.launch { runCatching { sync(database, chatId, playlistId) } }
    }

    suspend fun sync(database: MusicDatabase, chatId: Long, playlistId: String, maxPages: Int = MaxPages) = syncLock.withLock {
        withContext(Dispatchers.IO) {
            val channelTitle = runCatching { TelegramClient.channelInfo(chatId)?.title }.getOrNull()
            val existing = database.playlistSongs(playlistId).first()
            val known = existing.mapTo(HashSet()) { it.map.songId }
            var position = existing.maxOfOrNull { it.map.position }?.plus(1) ?: 0
            val fresh = mutableListOf<TelegramTrack>()
            for (filter in TelegramMessageFilter.entries) {
                var from = 0L
                var pages = 0
                while (pages++ < maxPages) {
                    val page = runCatching { TelegramClient.fetchAudioPage(chatId, from, PageSize, filter) }.getOrNull() ?: break
                    page.tracks.filterTo(fresh) { known.add(it.mediaId) }
                    if (page.tracks.isEmpty() || page.nextFromMessageId == 0L || page.nextFromMessageId == from) break
                    from = page.nextFromMessageId
                }
            }
            if (fresh.isEmpty()) return@withContext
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
        }
    }
}
