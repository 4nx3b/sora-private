// SongShareSession.kt

package com.mochyy.mochymusic.ui.player.share.song

import android.net.Uri
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import com.mochyy.mochymusic.constants.LyricsMotionStyle
import com.mochyy.mochymusic.backend.ServiceLinkResolver
import com.mochyy.mochymusic.lyrics.LyricsEntry
import com.mochyy.mochymusic.models.MediaMetadata
import com.mochyy.mochymusic.ui.player.LineReading
import com.mochyy.mochymusic.ui.player.share.LyricsShareSession
import com.mochyy.mochymusic.ui.player.share.ShareBackground
import com.mochyy.mochymusic.ui.player.share.ShareSong
import com.mochyy.mochymusic.ui.player.share.ShareStyle
import com.mochyy.mochymusic.ui.player.share.contentColorOn
import com.mochyy.mochymusic.utils.VideoStreams

// how much of the song a share plays: 10 seconds to start with, anything from 2 to 40 with the timeline's arrows
internal const val ShareWindowMs = 10_000L
internal const val ShortestWindowMs = 2_000L
internal const val LongestWindowMs = 40_000L

// a lyrics video starts a breath before the first picked word and ends a breath after the last
private const val LeadInMs = 400L
private const val LeadOutMs = 600L

// how far the background can be zoomed in by pinching
internal const val ShareMaxZoom = 4f

internal enum class SongShareKind { MusicOnly, Lyrics }

// what fills the card itself when "Card only" removes the outer story background
internal sealed interface CardOnlyBackground {
    data object Colour : CardOnlyBackground

    data object BlurredCover : CardOnlyBackground

    // any video background works inside Card only too: flowing cover, moving cover, music video, or your own video
    data class Video(val source: ShareVideoSource) : CardOnlyBackground
}

internal sealed interface ShareVideoSource {
    // the song's blurred cover swirling and liquid-warping like Apple Music's animated backdrop
    data object LiquidCover : ShareVideoSource

    // a clip from the phone: where the picked part starts, how long it runs, and how long the whole video is
    data class Own(val uri: Uri, val startMs: Long, val lengthMs: Long, val durationMs: Long) : ShareVideoSource

    // the song's music video, lined up with the song
    data object MusicVideo : ShareVideoSource

    // any YouTube video found via search inside the share flow
    data object YouTube : ShareVideoSource

    // the album's looping animated cover
    data object AnimatedCover : ShareVideoSource
}

// true when the video comes from an external decoder/TextureView rather than Compose itself
internal val ShareVideoSource.isTextureVideo: Boolean
    get() = this !is ShareVideoSource.LiquidCover

internal sealed interface SongBackground {
    data class Still(val background: ShareBackground) : SongBackground

    // dim fades the video toward black so the card stays readable on a bright one
    data class Video(val source: ShareVideoSource, val dim: Float = 0.85f) : SongBackground
}

// something fetched while the share is open: still looking, nothing found, or here it is
internal sealed interface Fetched<out T> {
    data object Looking : Fetched<Nothing>

    data object Missing : Fetched<Nothing>

    data class Found<T>(val value: T) : Fetched<T>
}

internal val <T> Fetched<T>.found: T? get() = (this as? Fetched.Found<T>)?.value

// the song's music video and where on it each moment of the song is
@Immutable
internal class ShareMusicVideo(val videoId: String, val streams: VideoStreams, val videoMsAt: (Long) -> Long)

// pictures drawn from memory, so an export frame never waits on an image load
@Immutable
internal data class ShareArt(
    val cover: ImageBitmap? = null,
    val coverBlur: ImageBitmap? = null,
    // your own picture, sharp and blurred, and which picture they are
    val pictureUri: Uri? = null,
    val picture: ImageBitmap? = null,
    val pictureBlur: ImageBitmap? = null,
)

// how the lyrics page is set up, read once so an export never waits for the settings to load
@Immutable
internal data class ShareLyricsLook(
    val motionStyle: LyricsMotionStyle = LyricsMotionStyle.MOTION,
    val highBloom: Boolean = true,
    val lineBlur: Boolean = true,
    /** a style the user built; null keeps the built-in look exactly as it was */
    val customStyle: com.mochyy.mochymusic.lyrics.CustomLyricsStyle? = null,
) {
    /**
     * What the share animates with. ACCOMPANIST stays ACCOMPANIST on Android 10+: the share draws the library's own
     * view (ShareAccompanistLyrics). Below 10 (the library's floor) it falls back to the rise-plus-glow built-in; a
     * custom style picks the built-in whose flags match it.
     */
    val effectiveMotionStyle: LyricsMotionStyle
        get() {
            val custom = customStyle
            val wanted: Pair<Boolean, Boolean> = when {
                custom != null -> custom.risesWords to custom.shaded
                motionStyle == LyricsMotionStyle.ACCOMPANIST ->
                    if (android.os.Build.VERSION.SDK_INT >= 29) return motionStyle else true to true
                else -> return motionStyle
            }
            return LyricsMotionStyle.entries.firstOrNull {
                it.risesWords == wanted.first && it.shaded == wanted.second
            } ?: custom?.base ?: LyricsMotionStyle.MOTION
        }

    /** a custom style's glow above 1 asks for the stronger bloom; Accompanist glows by nature */
    val effectiveHighBloom: Boolean
        get() = customStyle?.let { it.glow > 1f }
            ?: (motionStyle == LyricsMotionStyle.ACCOMPANIST || highBloom)

    /** how far words rise and how dim unsung lines sit: 1f keeps the built-in look */
    val effectiveWordRise: Float get() = customStyle?.wordRise ?: 1f
    val effectiveGlow: Float get() = customStyle?.glow ?: 1f
    val effectiveInactiveAlpha: Float get() = customStyle?.inactiveAlpha ?: 1f
    val effectiveActiveScale: Float get() = customStyle?.activeScale ?: 1f
}

/**
 * A video window kept inside the song: at least [minMs] long, at most the whole song when [durationMs] is known
 * (above 0), and at most [LongestWindowMs] only while the length is unknown.
 */
internal fun clampWindow(startMs: Long, lengthMs: Long, durationMs: Long, minMs: Long = ShortestWindowMs): Pair<Long, Long> {
    val longest = if (durationMs > 0L) durationMs else LongestWindowMs
    val length = lengthMs.coerceIn(minOf(minMs, longest), longest)
    val lastStart = if (durationMs > 0L) (durationMs - length).coerceAtLeast(0L) else Long.MAX_VALUE
    return startMs.coerceIn(0L, lastStart) to length
}

/**
 * The audio window for the picked lines: the whole song when every line is picked (and its length is known),
 * otherwise the picked span from [firstStartMs] to [lastEndMs] plus a short lead-in and lead-out, shifted by the
 * lyrics offset and kept inside the song.
 */
internal fun selectionWindow(
    firstStartMs: Long,
    lastEndMs: Long,
    allPicked: Boolean,
    durationMs: Long,
    offsetMs: Long,
    leadInMs: Long = LeadInMs,
    leadOutMs: Long = LeadOutMs,
): Pair<Long, Long> {
    if (allPicked && durationMs > 0L) return 0L to durationMs
    val start = firstStartMs - offsetMs - leadInMs
    val length = lastEndMs - firstStartMs + leadInMs + leadOutMs
    return clampWindow(start, length, durationMs)
}

@Stable
internal class SongShareSession(val song: MediaMetadata) {
    val share = ShareSong(song.title, song.artists.joinToString { it.name }, song.thumbnailUrl)

    // starts with YouTube Music fallback and upgrades asynchronously to Spotify / Apple Music when preferred
    var link by mutableStateOf<String?>(ServiceLinkResolver.youtubeFallback(song))
    var linkProvider by mutableStateOf<String?>(null)

    val durationMs: Long = song.duration.coerceAtLeast(0) * 1000L

    var kind by mutableStateOf(SongShareKind.MusicOnly)

    // the lyrics half: which lines are picked, card or cinematic, and how each word looks; null for music only
    var pick by mutableStateOf<LyricsShareSession?>(null)

    // the part of the song a video plays
    var windowStartMs by mutableLongStateOf(0L)
        private set
    var windowLengthMs by mutableLongStateOf(ShareWindowMs)
        private set
    val windowEndMs: Long get() = windowStartMs + windowLengthMs

    // set once the timeline has been moved by hand, so a late lyrics load doesn't pull the window somewhere else
    var windowTouched = false

    // a page with the picture on it is up and wants the song playing under it
    var previewWanted by mutableStateOf(false)

    // mochy is the app in front; leaving for instagram or anywhere else stops the song
    var onScreen by mutableStateOf(true)

    var background by mutableStateOf<SongBackground>(SongBackground.Still(ShareBackground.FromMusic))

    // the last still and the last video background, so switching between the two kinds finds each as you left it
    var lastStill by mutableStateOf<ShareBackground>(ShareBackground.FromMusic)
    var lastVideo by mutableStateOf<SongBackground.Video?>(null)

    // the last video picked from the phone, kept while you swipe to other backgrounds
    var lastOwnVideo by mutableStateOf<ShareVideoSource.Own?>(null)

    // a still background makes a picture; this makes it a video with the song playing instead
    var shareAsVideo by mutableStateOf(false)

    // cut away the outer 9:16 background and share just the card itself
    var cardOnly by mutableStateOf(false)
    var cardOnlyBg by mutableStateOf<CardOnlyBackground>(CardOnlyBackground.Colour)
    var cardOnlyBgTouched = false
    var cardOnlyDim by mutableFloatStateOf(0.78f)

    // music only and the lyrics card have a card; cinematic words sit straight on the background
    val cinematic: Boolean get() = kind == SongShareKind.Lyrics && pick?.style == ShareStyle.Cinematic
    val hasCard: Boolean get() = !cinematic
    val isCardOnly: Boolean get() = hasCard && cardOnly

    // the active video background, whether on the full canvas or inside Card only
    val activeVideoSource: ShareVideoSource?
        get() = if (isCardOnly) {
            when (val bg = cardOnlyBg) {
                is CardOnlyBackground.Video -> when (bg.source) {
                    ShareVideoSource.LiquidCover -> ShareVideoSource.LiquidCover
                    ShareVideoSource.AnimatedCover -> ShareVideoSource.AnimatedCover.takeIf { animatedCover is Fetched.Found }
                    ShareVideoSource.MusicVideo -> ShareVideoSource.MusicVideo.takeIf { musicVideo is Fetched.Found }
                    ShareVideoSource.YouTube -> ShareVideoSource.YouTube.takeIf { pickedYouTubeVideo is Fetched.Found }
                    is ShareVideoSource.Own -> bg.source
                }
                else -> null
            }
        } else {
            (background as? SongBackground.Video)?.source?.takeIf {
                it != ShareVideoSource.YouTube || pickedYouTubeVideo is Fetched.Found
            }
        }

    val hasVideoBackground: Boolean get() = activeVideoSource != null

    val isVideo: Boolean get() = hasVideoBackground || shareAsVideo

    fun toggleCardOnly(on: Boolean) {
        if (on && !cardOnly && !cardOnlyBgTouched) {
            // Carry an already-chosen video background straight into Card only on first toggle
            (background as? SongBackground.Video)?.let { v ->
                cardOnlyBg = CardOnlyBackground.Video(v.source)
                cardOnlyDim = v.dim
            }
        }
        cardOnly = on
    }

    // only a video share has a song to hear; a picture stays quiet and leaves the app's own music alone
    val previewPlays: Boolean get() = isVideo && previewWanted && onScreen

    // the background moved and zoomed by hand: zoom from 1, offsets as fractions of the picture
    var bgZoom by mutableFloatStateOf(1f)
    var bgOffsetX by mutableFloatStateOf(0f)
    var bgOffsetY by mutableFloatStateOf(0f)

    var palette by mutableStateOf<List<Color>>(emptyList())

    // null keeps the cover's own colour
    var cardColor by mutableStateOf<Color?>(null)
    var cardOpacity by mutableFloatStateOf(0.78f)
    var cardBlur by mutableFloatStateOf(0.6f)

    // where the card sits on the picture, as fractions of it, once a picture has been laid out
    var cardBounds by mutableStateOf<Rect?>(null)

    var lyrics by mutableStateOf<Fetched<List<LyricsEntry>>>(Fetched.Looking)

    // what the lines carry on the picture; set from the app's settings when the share opens, then only by the style page's switches
    var readingChoice by mutableStateOf(ShareReadingChoice())

    // a switch was touched, so the song's language turning up late never flips the romanisation back
    var readingChoiceTouched = false

    // each line's romanisation and translation, worked out for the share alone so the lyrics page keeps its own
    var lineReadings by mutableStateOf<Map<LyricsEntry, LineReading>>(emptyMap())
    var lineTranslations by mutableStateOf<Map<LyricsEntry, String>>(emptyMap())

    var lyricsOffsetMs by mutableLongStateOf(0L)
    var lyricsLook by mutableStateOf(ShareLyricsLook())
    // the share's own lyrics animation was picked, so the lyrics page's setting no longer seeds it
    var lyricsLookPicked by mutableStateOf(false)
    // the video's frame rate picked on the send page; 0 lets the export choose (60 when the encoder can, else 30)
    var exportFps by mutableStateOf(0)
    // the video codec picked on the send page; H.264 plays everywhere
    var exportCodec by mutableStateOf(com.mochyy.mochymusic.ui.player.share.song.export.ShareCodec.H264)
    // a bitrate set by hand, in bits per second; null keeps Auto
    var customBitrateBps by mutableStateOf<Int?>(null)
    var musicVideo by mutableStateOf<Fetched<ShareMusicVideo>>(Fetched.Looking)
    var pickedYouTubeVideo by mutableStateOf<Fetched<ShareMusicVideo>>(Fetched.Missing)
    var pickedYouTubeTitle by mutableStateOf<String?>(null)
    var animatedCover by mutableStateOf<Fetched<String>>(Fetched.Looking)
    var art by mutableStateOf(ShareArt())

    // the song playing under the pages; null until the host has made it
    var preview: SongPreviewPlayer? = null

    // an invisible spot in the share's window where export frames are drawn
    var offscreenHost: ViewGroup? = null

    // the song position the pictures draw at, moved on every frame while a video picture is up
    val playhead = mutableLongStateOf(0L)
    val playheadMs: () -> Long = { playhead.longValue }

    // the lyrics have line timing, so they can flow with the song
    val lyricsSynced: Boolean
        get() = lyrics.found?.let { lines ->
            lines.size > 1 && lines.any { it.time > 0L || !it.words.isNullOrEmpty() || !it.syllables.isNullOrEmpty() }
        } == true

    val cardTint: Color get() = cardColor ?: palette.firstOrNull() ?: Color(0xFF3A3A3C)

    // dark words on a light solid/opaque card, white over blurred/animated covers and dark cards
    val cardInk: Color
        get() = when {
            isCardOnly && cardOnlyBg != CardOnlyBackground.Colour -> Color.White
            isCardOnly -> if (cardTint.luminance() > 0.55f) Color(0xFF111111) else Color.White
            cardOpacity > 0.5f && cardTint.luminance() > 0.55f -> Color(0xFF111111)
            else -> Color.White
        }

    // the cinematic words: dark on a light plain colour, white on everything else
    val wordsInk: Color
        get() = when (val current = background) {
            is SongBackground.Still -> contentColorOn(current.background)
            is SongBackground.Video -> Color.White
        }

    // the song's whole length: its own duration, else where its lyrics end, else 0 (unknown)
    val fullLengthMs: Long
        get() = durationMs.takeIf { it > 0L }
            ?: lyrics.found?.lastOrNull()?.time?.takeIf { it > 0L }?.let { it + 4_000L + LeadOutMs }
            ?: 0L

    // the part of the song, kept inside the song and at least 2 seconds long; it may run to the whole song
    // (40 s is only the limit while the song's length is unknown)
    fun setWindow(startMs: Long, lengthMs: Long, longestMs: Long = Long.MAX_VALUE) {
        val (start, length) = clampWindow(startMs, lengthMs.coerceAtMost(longestMs), fullLengthMs)
        windowLengthMs = length
        windowStartMs = start
        if (playhead.longValue !in windowStartMs..windowEndMs) playhead.longValue = windowStartMs
    }

    // the whole song, for the Whole song button and a cinematic share that hasn't been moved by hand
    fun fitWholeSong() {
        val full = fullLengthMs
        if (full > 0L) setWindow(0L, full)
    }

    fun startAt(positionMs: Long) = setWindow(positionMs, windowLengthMs)

    // the picked lines' stretch of the song, so a lyrics video plays exactly them
    fun fitWindowToPick() {
        val pick = pick ?: return
        val range = pick.range ?: return
        val first = pick.entries.getOrNull(range.first) ?: return
        val last = pick.entries.getOrNull(range.last) ?: return
        val firstStart = (first.syllables ?: first.words)
            ?.firstOrNull { it.text.isNotBlank() }
            ?.let { (it.startTime * 1000).toLong() }
            ?.takeIf { it in 0L..first.time }
            ?: first.time
        val end = (last.syllables ?: last.words)
            ?.lastOrNull { it.text.isNotBlank() }
            ?.let { (it.endTime * 1000).toLong() }
            ?.takeIf { it > last.time }
            ?: pick.entries.getOrNull(range.last + 1)?.time?.takeIf { it > last.time }
            ?: (last.time + 4_000L)
        // every sung line picked: the whole song; otherwise just the picked lines (lyrics run ahead by the offset)
        val allPicked = range.first <= 0 && range.last >= pick.entries.lastIndex
        val (start, length) = selectionWindow(firstStart, end, allPicked, fullLengthMs, lyricsOffsetMs)
        setWindow(start, length)
    }

    // the selection the window was last fitted to, so re-opening the editor on the same lines keeps a drag
    var fittedRange: IntRange? = null

    // a new selection always moves the audio to it; a drag or Whole song holds only until the next one
    fun onPickChanged() {
        windowTouched = false
        fittedRange = pick?.range
        fitWindowToPick()
    }

    // pan and zoom kept so the background always covers the whole picture
    fun moveBackground(zoomBy: Float, dx: Float, dy: Float) {
        val zoom = (bgZoom * zoomBy).coerceIn(1f, ShareMaxZoom)
        val reach = (zoom - 1f) / 2f
        bgZoom = zoom
        bgOffsetX = (bgOffsetX + dx).coerceIn(-reach, reach)
        bgOffsetY = (bgOffsetY + dy).coerceIn(-reach, reach)
    }

    fun setStill(background: ShareBackground) {
        lastStill = background
        this.background = SongBackground.Still(background)
    }

    fun setVideo(video: SongBackground.Video) {
        lastVideo = video
        background = video
    }

    // the song position for this frame: the preview's, or a loop of the window while there's no sound yet
    private var freeRunStart = Long.MIN_VALUE

    fun previewPositionMs(): Long {
        val now = AnimationUtils.currentAnimationTimeMillis()
        preview?.positionMs(now)?.let { return it }
        if (freeRunStart == Long.MIN_VALUE) freeRunStart = now
        return windowStartMs + (now - freeRunStart).mod(windowLengthMs)
    }
}
