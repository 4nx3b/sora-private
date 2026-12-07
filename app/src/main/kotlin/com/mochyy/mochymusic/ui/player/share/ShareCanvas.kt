// ShareCanvas.kt
//
// The Cinematic lyrics picture: the words straight on the background, word by word, laid out on
// the share's fixed 360 x 640 picture with the font scale held at 1, so it looks the same on every
// phone and in every export. The song share (share/song) puts it over its background.

package com.mochyy.mochymusic.ui.player.share

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.LyricsMotionStyle
import com.mochyy.mochymusic.ui.player.MotionBleed
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.utils.resize
import kotlin.math.sqrt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy

internal val ShareWidth = 360.dp
internal val ShareHeight = 640.dp

/**
 * The Cinematic editor outlines the song and the words; these are where they sit on the picture,
 * in its own coordinates, updated as they move. Null until laid out.
 */
@Stable
internal class ShareRegions {
    var header by mutableStateOf<Rect?>(null)
    var words by mutableStateOf<Rect?>(null)
}

// The Cinematic layout, on the 360 x 640 picture
private val CinematicSide = 34.dp
private val CinematicTop = 70.dp
private val CinematicMarkBottom = 44.dp
private val CinematicMarkGap = 28.dp
private val CinematicHeaderGap = 22.dp
private val CinematicLineGap = 2.dp
private val CinematicTopFade = 48.dp
private const val CinematicTextSize = 23f
private const val CinematicSmallestText = 12f

/** Room the words get when the song sits with them: the picture less the margins, the mark and the song. */
private val CinematicWordsRoom = ShareHeight - CinematicTop - CinematicMarkBottom - 16.dp - CinematicMarkGap - 38.dp - CinematicHeaderGap

private fun shareText(size: Float, weight: FontWeight = FontWeight.Bold, color: Color, tracking: Float = -0.5f) =
    TextStyle(fontFamily = InterFontFamily, fontWeight = weight, fontSize = size.sp, letterSpacing = tracking.sp, color = color)

@Composable
internal fun MochyMark(color: Color, size: Float = 14f) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(R.drawable.ic_mochy_mark),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size((size + 2f).dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Mochy", style = shareText(size, color = color, tracking = -0.4f))
    }
}

// the cover, the title and the artist; a cover already in memory is drawn straight away, so an export never waits on it
@Composable
private fun SongHeader(song: ShareSong, color: Color, cover: Float, title: Float, modifier: Modifier = Modifier, art: ImageBitmap? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        val coverModifier = Modifier
            .size(cover.dp)
            .clip(RoundedCornerShape((cover * 0.22f).dp))
            .background(color.copy(alpha = 0.2f))
        if (art != null) {
            Image(art, contentDescription = null, contentScale = ContentScale.Crop, modifier = coverModifier)
        } else {
            AsyncImage(
                model = song.thumbnailUrl?.resize(240, 240),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = coverModifier,
            )
        }
        Spacer(Modifier.width(11.dp))
        Column {
            Text(song.title, style = shareText(title, color = color), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                song.artist,
                style = shareText(title * 0.78f, FontWeight.SemiBold, color.copy(alpha = 0.75f), -0.2f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The cinematic style: the words straight on the background, each one as its look says - bigger,
 * in capitals, glowing. Lines sit on their own, so a big word only pushes its own line apart. The
 * words shrink to fit when there are many, the Mochy mark always keeps its place at the bottom,
 * and the song slides past the words when it moves above or below them.
 */
@Composable
internal fun CinematicLayout(
    session: LyricsShareSession,
    regions: ShareRegions?,
    ink: Color,
    cover: ImageBitmap? = null,
    // in a video the words animate with the regular lyrics view's karaoke engine; null keeps them all lit for a picture
    positionMs: (() -> Long)? = null,
    motionStyle: LyricsMotionStyle = LyricsMotionStyle.MOTION,
    highBloom: Boolean = true,
    // a user-made style's numbers; 1f keeps every built-in look byte for byte
    wordRise: Float = 1f,
    glow: Float = 1f,
    inactiveAlpha: Float = 1f,
    activeScale: Float = 1f,
    // the reading and the translation under each picked line, as the share's switches want them
    readings: List<List<String>> = emptyList(),
) {
    // a video: every picked line laid out once in a fixed, clipped room; only the draw phase moves it
    val video = positionMs != null
    val textSize = rememberCinematicTextSize(session, readings, if (video && session.chosen.size > CinematicWindowLines) CinematicWindowLines else null)
    val below = animateFloatAsState(
        if (session.headerBelow) 1f else 0f,
        spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "cinematicHeader",
    )
    val chosen = session.chosen
    // the share clock as one state, written once per frame (an export steps this same clock), read only in draw
    val clockMs = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    if (positionMs != null) {
        androidx.compose.runtime.LaunchedEffect(positionMs) {
            while (true) androidx.compose.runtime.withFrameNanos { clockMs.longValue = positionMs() }
        }
    }
    val starts = remember(chosen) { LongArray(chosen.size) { i -> session.entries.getOrNull(chosen[i].first)?.time ?: 0L } }
    val lineTops = remember(chosen) { FloatArray(chosen.size) }
    val calm = com.mochyy.mochymusic.ui.design.rememberCalmMotion()
    // the player's own recenter timing and curve (LyricsScreen), so the share glides the same way
    val scrollSpec = remember(motionStyle) { com.mochyy.mochymusic.ui.player.lyricsScrollSpec(motionStyle) }
    val scrollDensity = LocalDensity.current
    val roomPx = with(scrollDensity) { CinematicWordsRoom.toPx() }
    val fadePx = with(scrollDensity) { CinematicTopFade.toPx() }
    val scrollOffset: () -> Float = {
        val now = clockMs.longValue
        var active = 0
        for (k in starts.indices) if (starts[k] <= now) active = k
        shareScrollOffset(
            lineTops, active, (active - 1).coerceAtLeast(0), now, starts.getOrElse(active) { 0L },
            if (calm) 0 else scrollSpec.first, roomPx * 0.3f,
        ) { t -> scrollSpec.second.transform(t) }
    }
    val looksSnapshot = session.looks.toMap()
    val karaoke = if (positionMs != null) {
        val specs = remember(chosen, looksSnapshot) {
            chosen.map { (line, text) ->
                val entry = session.entries.getOrNull(line) ?: com.mochyy.mochymusic.lyrics.LyricsEntry(0L, text)
                val rendered = cinematicLine(session, line, text, Color.White).text
                val nextMs = session.entries.getOrNull(line + 1)?.time
                ShareKaraokeLineSpec(rendered, entry, nextMs)
            }
        }
        rememberShareKaraokeState(specs, positionMs, motionStyle.risesWords)
    } else {
        null
    }
    Layout(
        contents = listOf(
            {
                SongHeader(
                    session.song,
                    ink,
                    cover = 38f,
                    title = 14f,
                    modifier = if (regions != null) Modifier.onGloballyPositioned { regions.header = it.boundsInParent() } else Modifier,
                    art = cover,
                )
            },
            {
                val viewport = if (video) {
                    Modifier
                        .height(CinematicWordsRoom)
                        .clipToBounds()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithCache {
                            // a constant mask, cached per size: transparent at the top edge, opaque from 48 dp down (DstIn keeps the opaque part)
                            val fade = Brush.verticalGradient(0f to Color.Transparent, (fadePx / size.height).coerceIn(0f, 1f) to Color.Black)
                            onDrawWithContent {
                                drawContent()
                                if (scrollOffset() > 0f) drawRect(fade, blendMode = BlendMode.DstIn)
                            }
                        }
                } else {
                    Modifier
                }
                // Accompanist: the library's own view fills the fixed room and scrolls itself (no Sora offset on top)
                val accompanist = video && positionMs != null && motionStyle == LyricsMotionStyle.ACCOMPANIST &&
                    android.os.Build.VERSION.SDK_INT >= 29
                val accompanistEntries = remember(chosen) { chosen.mapNotNull { (line, _) -> session.entries.getOrNull(line) } }
                Box(viewport) {
                if (accompanist) ShareAccompanistLyrics(accompanistEntries, positionMs ?: { 0L }, ink, CinematicWordsRoom) else Column(
                    verticalArrangement = Arrangement.spacedBy(CinematicLineGap),
                    modifier = (if (regions != null) Modifier.onGloballyPositioned { regions.words = it.boundsInParent() } else Modifier)
                        .then(
                            if (video) Modifier.wrapContentHeight(Alignment.Top, unbounded = true).graphicsLayer { translationY = -scrollOffset() }
                            else Modifier,
                        ),
                ) {
                    val waitingInk = waitingInkOf(ink)
                    chosen.forEachIndexed { i, (line, text) ->
                      Column(
                        verticalArrangement = Arrangement.spacedBy(CinematicLineGap),
                        modifier = if (video) Modifier.onPlaced { lineTops[i] = it.positionInParent().y } else Modifier,
                      ) {
                        val style = shareText(textSize, color = ink, tracking = -1f)
                        val karaokeLine = karaoke?.lines?.getOrNull(i)
                        if (karaokeLine == null) {
                            Text(cinematicLine(session, line, text, ink, textSize), style = style)
                        } else {
                            val hasGlow = remember(line, text, looksSnapshot) {
                                wordsOf(text).indices.any { w -> session.look(WordKey(line, w)).glow }
                            }
                            val waiting = remember(line, text, waitingInk, textSize, looksSnapshot) {
                                cinematicLine(session, line, text, waitingInk, textSize)
                            }
                            val lit = remember(line, text, ink, textSize, looksSnapshot) {
                                cinematicLine(session, line, text, ink, textSize)
                            }
                            ShareKaraokeText(
                                line = karaokeLine,
                                waitingText = waiting,
                                litText = lit,
                                waitingColor = waitingInk,
                                style = style,
                                baseTextSizeSp = textSize,
                                motionStyle = motionStyle,
                                highBloom = highBloom,
                                wordRise = wordRise,
                                glow = glow,
                                inactiveAlpha = inactiveAlpha,
                                activeScale = activeScale,
                                bleed = if (hasGlow) 18.dp else MotionBleed,
                            )
                        }
                        readings.getOrNull(i)?.forEach { reading ->
                            Text(
                                reading,
                                style = readingText(textSize, ink),
                                modifier = if (karaokeLine != null) {
                                    Modifier.graphicsLayer { alpha = 0.6f + 0.4f * karaokeLine.activeZoom.floatValue }
                                } else {
                                    Modifier
                                },
                            )
                        }
                          }
                        }
                        }
                        }
                        },
                        { MochyMark(ink) },
        ),
        modifier = Modifier.fillMaxSize(),
    ) { (headerPart, wordsPart, markPart), constraints ->
        val side = CinematicSide.roundToPx()
        val loose = Constraints(maxWidth = constraints.maxWidth - 2 * side)
        val header = headerPart.first().measure(loose)
        val words = wordsPart.first().measure(loose)
        val mark = markPart.first().measure(loose)
        layout(constraints.maxWidth, constraints.maxHeight) {
            val markTop = constraints.maxHeight - CinematicMarkBottom.roundToPx() - mark.height
            val gap = CinematicHeaderGap.roundToPx()
            val areaTop = CinematicTop.roundToPx()
            val areaBottom = markTop - CinematicMarkGap.roundToPx()
            // a video: the lyric room is a constant, never the measured lyrics, so nothing here moves with the scroll
            val wordsH = if (video) CinematicWordsRoom.roundToPx() else words.height
            val block = header.height + gap + wordsH
            // a video: the title sits in a fixed slot, so it never moves
            val top = if (video) cinematicHeaderY(areaTop) else areaTop + ((areaBottom - areaTop - block) / 2).coerceAtLeast(0)
            // read here, so the user's 'title below' slide only places things again and never recomposes
            val p = below.value
            words.place(side, lerp(top + header.height + gap, top, p))
            header.placeWithLayer(side, lerp(top, top + wordsH + gap, p)) {
                // dips back a little as it passes the words, so it reads as going round them
                val dip = 4f * p * (1f - p)
                alpha = 1f - 0.45f * dip
                scaleX = 1f - 0.08f * dip
                scaleY = 1f - 0.08f * dip
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            mark.place(side, markTop)
        }
    }
}

/**
 * The biggest text size, up to the usual one, at which every picked line fits above the mark. Up
 * to 40 words with big ones mixed in can't all sit at full size.
 */
@Composable
private fun rememberCinematicTextSize(session: LyricsShareSession, readings: List<List<String>>, window: Int? = null): Float {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val chosen = session.chosen
    val looks = session.looks.toMap()
    return remember(chosen, looks, readings, density, window) {
        val width = with(density) { (ShareWidth - CinematicSide * 2).roundToPx() }
        val room = with(density) { CinematicWordsRoom.toPx() }
        val lineGap = with(density) { CinematicLineGap.toPx() }
        fun heightAt(size: Float): Float {
            val heights = chosen.mapIndexed { i, (line, text) ->
                measurer.measure(
                    cinematicLine(session, line, text, Color.White, size),
                    style = shareText(size, color = Color.White, tracking = -1f),
                    constraints = Constraints(maxWidth = width),
                ).size.height +
                    readings.getOrNull(i).orEmpty().sumOf { measurer.measure(it, readingText(size, Color.White), constraints = Constraints(maxWidth = width)).size.height }
            }
            // windowed (a long video): the tallest run of [window] lines, so the size holds while the window moves
            val n = window?.coerceAtMost(heights.size) ?: heights.size
            val tallest = if (n >= heights.size) heights.sum() else (0..heights.size - n).maxOf { s -> (s until s + n).sumOf { heights[it] } }
            return tallest + lineGap * (n - 1).coerceAtLeast(0)
        }

        val full = heightAt(CinematicTextSize)
        if (full <= room) return@remember CinematicTextSize
        // text area grows with the square of its size, so this lands close; then step down to be sure
        var size = (CinematicTextSize * sqrt(room / full)).coerceAtLeast(CinematicSmallestText)
        while (size > CinematicSmallestText && heightAt(size) > room) size -= 1f
        size
    }
}

// a reading or a translation under a cinematic line: half the size, softer, no bold
private fun readingText(base: Float, ink: Color) =
    shareText(base * CinematicReadingShare, weight = FontWeight.Medium, color = ink.copy(alpha = ink.alpha * CinematicReadingAlpha), tracking = -0.3f)

/** lines a long video shows at once around the sung one */
internal const val CinematicWindowLines = 5


private const val CinematicReadingShare = 0.5f
private const val CinematicReadingAlpha = 0.72f

internal fun cinematicLine(
    session: LyricsShareSession,
    line: Int,
    text: String,
    ink: Color,
    base: Float = CinematicTextSize,
): AnnotatedString =
    buildAnnotatedString {
        wordsOf(text).forEachIndexed { i, word ->
            if (i > 0) append(' ')
            val look = session.look(WordKey(line, i))
            withStyle(wordSpan(look, ink, base)) { append(if (look.caps) word.uppercase() else word) }
        }
    }

internal fun wordSpan(look: WordLook, ink: Color, base: Float = CinematicTextSize): SpanStyle = SpanStyle(
    color = ink,
    fontSize = if (look.big) (base * 2.1f).sp else base.sp,
    fontWeight = if (look.big) FontWeight.ExtraBold else FontWeight.Bold,
    letterSpacing = if (look.big) (-2.6).sp else (-1).sp,
    shadow = if (look.glow) Shadow(ink.copy(alpha = 0.9f * ink.alpha), Offset.Zero, blurRadius = 30f) else null,
)
