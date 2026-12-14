// The ArchiveTune types, locals and small helpers the vendored Neiro styles import, mapped onto sora's own.
// Only files in ported/bridge reach into com.sora outside ported/.

package com.sora.ported.bridge

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.sora.extensions.metadata as soraMetadata
import com.sora.extensions.move as soraMove
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

typealias PlayerConnection = com.sora.playback.PlayerConnection
typealias MediaMetadata = com.sora.models.MediaMetadata
typealias FormatEntity = com.sora.db.entities.FormatEntity
typealias ArtistEntity = com.sora.db.entities.ArtistEntity
typealias Artist = com.sora.db.entities.Artist
typealias SleepTimer = com.sora.playback.SleepTimer
typealias BottomSheetState = com.sora.ui.component.BottomSheetState
typealias GlassTuning = com.sora.ui.component.liquid.GlassTuning

val LocalPlayerConnection = com.sora.LocalPlayerConnection
val LocalDatabase = com.sora.LocalDatabase
val LocalSyncUtils = com.sora.LocalSyncUtils

val LocalAnimationsDisabled = staticCompositionLocalOf { false }
val LocalStableSystemBarsTopPadding = compositionLocalOf<Dp> { 0.dp }
val LocalLyricsScrollListener = compositionLocalOf<(Boolean) -> Unit> { {} }
val LocalGlassTuning = compositionLocalOf { GlassTuning() }

object PreferenceStore {
    fun <T> get(key: Preferences.Key<T>): T? = com.sora.utils.PreferencesCache.snapshot.value[key]
}

object AutoMixUiState {
    val mixing = MutableStateFlow(false)
}

object YouTube {
    suspend fun artist(browseId: String) = com.music.innertube.YouTube.artist(browseId)

    // sora's innertube exposes no like count, so the rail hides it rather than showing a made-up number
    suspend fun getLikeCount(@Suppress("UNUSED_PARAMETER") videoId: String): Result<Int?> = Result.success(null)
}

object LyricsEntity {
    const val LYRICS_NOT_FOUND = com.sora.db.entities.LyricsEntity.LYRICS_NOT_FOUND

    enum class Source(val value: String) {
        REMOTE("REMOTE"),
        EMBEDDED("EMBEDDED"),
        USER_SELECTION("USER_SELECTION"),
        USER_EDIT("USER_EDIT"),
        AI_TRANSLATION("AI_TRANSLATION"),
    }
}

val com.sora.db.entities.LyricsEntity.source: String get() = provider

val MediaItem.metadata: MediaMetadata? get() = soraMetadata

fun <T> MutableList<T>.move(fromIndex: Int, toIndex: Int): MutableList<T> = soraMove(fromIndex, toIndex)

val MediaMetadata.isMusicVideo: Boolean get() = isVideoSong

val PlayerConnection.localPlayer: androidx.media3.exoplayer.ExoPlayer get() = player

val com.sora.playback.MusicService.crossfadeMixing: StateFlow<Boolean> get() = AutoMixUiState.mixing

fun Player.togglePlayPause() {
    if (playbackState == Player.STATE_IDLE) prepare()
    playWhenReady = !playWhenReady
}

fun Player.toggleRepeatMode() {
    repeatMode = when (repeatMode) {
        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
        else -> Player.REPEAT_MODE_OFF
    }
}

fun makeTimeString(duration: Long?): String = com.sora.utils.makeTimeString(duration)

// Neiro's FormatEntity helpers, verbatim
fun FormatEntity.isLossless(): Boolean {
    val rawCodec = codecs.ifBlank { mimeType.substringAfter("/") }.uppercase()
    return rawCodec.contains("FLAC") || rawCodec.contains("ALAC")
}

fun FormatEntity.codecLabel(): String {
    val rawCodec = codecs.ifBlank { mimeType.substringAfter("/") }.uppercase()
    val rawMime = mimeType.substringAfter("/").substringBefore(";").uppercase()

    return when {
        rawCodec.contains("FLAC") || rawCodec.contains("ALAC") -> "Lossless"
        rawCodec.contains("OPUS") -> "OPUS"
        rawCodec.contains("AAC") || rawCodec.contains("MP4A") -> "AAC"
        rawCodec.contains("VORBIS") -> "VORBIS"
        rawMime.contains("AAC") || rawMime.contains("MP4A") -> "AAC"
        rawMime.contains("VORBIS") -> "VORBIS"
        rawMime.isNotBlank() -> rawMime
        else -> rawCodec
    }
}

object LyricsUtils {
    private val LrcLine = Regex("""^\[\d{1,3}:\d{2}([.:]\d{1,3})?].*""")

    fun isTtml(lyrics: String): Boolean = lyrics.trimStart().let { it.startsWith("<") && it.contains("<tt") }

    fun isLineSyncedLrc(lyrics: String): Boolean = lyrics.lineSequence().any { LrcLine.matches(it.trim()) }

    private val SyncedLinePrefixRegex = Regex("""^(\s*(?:\[[^\]]+])+)(\s*)(.*?)(\s*)$""")

    // Neiro's (archivetune lyrics/LyricsUtils.kt): a translation sits in the text as a second line on the same timestamp
    fun hasTranslation(lyrics: String): Boolean {
        if (lyrics.isBlank()) return false
        if (isTtml(lyrics)) {
            return lyrics.contains("data-archivetune", ignoreCase = true) &&
                lyrics.contains("translation", ignoreCase = true)
        }
        val seenPrefixes = HashSet<String>()
        lyrics.lineSequence().forEach { line ->
            val match = SyncedLinePrefixRegex.matchEntire(line) ?: return@forEach
            val prefix = match.groupValues[1]
            if (!seenPrefixes.add(prefix)) return true
        }
        return false
    }

    fun shouldAutoTranslate(lyrics: String, targetLanguage: String, excludedLanguageCodes: Set<String>): Boolean =
        lyrics.isNotBlank() && targetLanguage.isNotBlank() && targetLanguage !in excludedLanguageCodes
}

class LyricsMenuViewModel : androidx.lifecycle.ViewModel() {
    val translationDismissedMediaIds: StateFlow<Set<String>> = MutableStateFlow(emptySet())

    @Suppress("UNUSED_PARAMETER")
    fun translateLyricsWithAi(mediaMetadata: MediaMetadata, lyrics: String, targetLanguage: String) {
        com.sora.lyrics.LyricsTranslationHelper.triggerManualTranslation()
    }
}

enum class VideoAspectRatio {
    FIT,
    CROP,
    STRETCH,
    FILL,
    ;

    fun toExoResizeMode(): Int = when (this) {
        FIT -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
        CROP -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        STRETCH -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
        FILL -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
    }
}

// ArchiveTune's DAO has upsert(ArtistEntity); sora's insert ignores a conflict, so update after it
fun com.sora.db.DatabaseDao.upsert(artist: com.sora.db.entities.ArtistEntity) {
    insert(artist)
    update(artist)
}
