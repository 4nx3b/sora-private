// AccompanistLyrics.kt
// Turns sora's lyric lines into Accompanist's model (com.mocharealm.accompanist, Apache-2.0) for the
// Accompanist lyrics style. The syllable conversion follows 4nx3b/ArchiveTune's LyricsEnhanced.kt.

package com.mochyy.mochymusic.lyrics

import com.mocharealm.accompanist.lyrics.core.model.ISyncedLine
import com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeAlignment
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeLine
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeSyllable
import com.mocharealm.accompanist.lyrics.core.model.synced.SyncedLine
import kotlin.math.roundToInt

object AccompanistLyrics {
    /** how long the last plain line stays lit when nothing follows it */
    internal const val LastLineHoldMs = 5_000

    /** a syllable never ends before it starts, and always lasts at least this long */
    internal const val MinSyllableMs = 1

    /**
     * Builds the Accompanist model for [entries]. Pure and allocation-bounded by the song; call it off the
     * main thread, once per song. Returns empty lyrics when nothing usable is there, so the caller falls back.
     */
    fun build(entries: List<LyricsEntry>): SyncedLyrics {
        val sorted = entries.filter { it.text.isNotBlank() }.sortedBy { it.time }
        val out = ArrayList<ISyncedLine>(sorted.size)
        var lastMain = -1
        sorted.forEachIndexed { i, entry ->
            val start = entry.time.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            val nextStart = sorted.getOrNull(i + 1)?.time?.coerceIn(0L, Int.MAX_VALUE.toLong())?.toInt()
            val words = (entry.syllables ?: entry.words)?.takeIf { it.isNotEmpty() }
            val translation = entry.translatedTextFlow.value
            if (words == null) {
                val end = maxOf(start, nextStart ?: (start + LastLineHoldMs))
                out.add(SyncedLine(content = entry.text, translation = translation, start = start, end = end))
                return@forEachIndexed
            }
            val syllables = words.toKaraokeSyllables(entry.text)
            val end = maxOf(start, syllables.last().end)
            val previous = out.getOrNull(lastMain) as? KaraokeLine.MainKaraokeLine
            if (entry.isBackground && previous != null) {
                val backing = KaraokeLine.AccompanimentKaraokeLine(
                    syllables = syllables,
                    translation = translation,
                    alignment = previous.alignment,
                    start = start,
                    end = end,
                )
                out[lastMain] = previous.copy(accompanimentLines = (previous.accompanimentLines ?: emptyList()) + backing)
            } else {
                out.add(
                    KaraokeLine.MainKaraokeLine(
                        syllables = syllables,
                        translation = translation,
                        alignment = KaraokeAlignment.Unspecified,
                        start = start,
                        end = end,
                    ),
                )
                lastMain = out.lastIndex
            }
        }
        return SyncedLyrics(lines = out)
    }

    // ArchiveTune's conversion (seconds -> ms, a syllable ends by the next one's start), with the spacing
    // taken from the line's own text so the words don't run together when the view joins them
    private fun List<WordTimestamp>.toKaraokeSyllables(lineText: String): List<KaraokeSyllable> {
        var cursor = 0
        return mapIndexed { index, word ->
            val start = word.startTime.toMilliseconds()
            val rawEnd = word.endTime.toMilliseconds()
            val end = getOrNull(index + 1)?.startTime?.toMilliseconds()?.let { minOf(rawEnd, it) } ?: rawEnd
            val needle = word.text.trim()
            val at = if (needle.isEmpty()) -1 else lineText.indexOf(needle, cursor)
            val content = if (at >= 0) {
                var stop = at + needle.length
                while (stop < lineText.length && lineText[stop].isWhitespace()) stop++
                cursor = stop
                lineText.substring(at, stop)
            } else {
                word.text
            }
            KaraokeSyllable(content = content, start = start, end = end.coerceAtLeast(start + MinSyllableMs))
        }
    }

    private fun Double.toMilliseconds(): Int = (this * 1000.0).roundToInt().coerceAtLeast(0)
}
