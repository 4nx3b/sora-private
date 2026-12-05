// AccompanistLyricsCache.kt
// The last Accompanist model built, so the lyrics page can show it on its first frame instead of
// building it while the page opens (that rebuild swapped the whole list in mid-transition).

package com.mochyy.mochymusic.lyrics

import com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AccompanistLyricsCache {
    private class Entry(val key: Long, val lyrics: SyncedLyrics)

    @Volatile
    private var last: Entry? = null

    /**
     * A key over the lyrics content, not the song id: an edited, re-fetched or translated lyric gets a
     * new key and is rebuilt. (The lyrics offset is applied to the position at playback, not to the model.)
     */
    internal fun keyOf(entries: List<LyricsEntry>): Long {
        var h = 1125899906842597L
        for (e in entries) {
            h = 31 * h + e.time
            h = 31 * h + e.text.hashCode()
            h = 31 * h + (if (e.isBackground) 1 else 0)
            h = 31 * h + (e.translatedTextFlow.value?.hashCode() ?: 0)
            val words = e.syllables ?: e.words
            if (words != null) {
                h = 31 * h + words.size
                for (w in words) h = 31 * h + w.startTime.hashCode()
            }
        }
        return 31 * h + entries.size
    }

    /** the cached model for exactly these lines, or null; cheap enough to call once per song on the main thread */
    fun peek(entries: List<LyricsEntry>): SyncedLyrics? {
        val entry = last ?: return null
        return if (entry.key == keyOf(entries)) entry.lyrics else null
    }

    /** the cached model, or builds it off the main thread and keeps it */
    suspend fun get(entries: List<LyricsEntry>): SyncedLyrics = peek(entries) ?: withContext(Dispatchers.Default) {
        val key = keyOf(entries)
        AccompanistLyrics.build(entries).also { last = Entry(key, it) }
    }
}
