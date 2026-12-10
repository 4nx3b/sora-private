// MuzoSongLink.kt
// The Muzo app's song share: a chat message whose text is
//   muzo:song?k=yt%3A<videoId>&t=<title>&a=<artist>&th=<thumbnail>&d=<durationMs>&v=<0|1>
// form-encoded ('+' for spaces). Sending a song as this text is what the Muzo server and app expect; a message with a
// "song" object and no text is rejected as "Message is empty". Pure Kotlin, no Android imports, so JUnit can test it.

package com.mochyy.mochymusic.muzo

import java.net.URLDecoder
import java.net.URLEncoder

object MuzoSongLink {
    const val PREFIX = "muzo:song?"

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
    private fun dec(s: String): String = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)

    /** the share text for a song, in the Muzo app's own format */
    fun encode(song: MuzoSharedSong): String = buildString {
        append(PREFIX)
        append("k=").append(enc((if (song.isUpload) "up:" else "yt:") + song.videoId))
        append("&t=").append(enc(song.title))
        append("&a=").append(enc(song.artist))
        song.thumbnail?.takeIf { it.isNotBlank() }?.let { append("&th=").append(enc(it)) }
        song.durationMs?.takeIf { it > 0 }?.let { append("&d=").append(it) }
        append("&v=").append(if (song.isVideo) 1 else 0)
    }

    /** the song in a chat message's text, or null when the text is not a muzo:song link */
    fun parse(text: String?): MuzoSharedSong? {
        val t = text?.trim() ?: return null
        if (!t.startsWith(PREFIX)) return null
        val q = t.removePrefix(PREFIX).split('&').mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else part.substring(0, i) to dec(part.substring(i + 1))
        }.toMap()
        val key = q["k"]?.takeIf { it.isNotBlank() } ?: return null
        val colon = key.indexOf(':')
        val source = if (colon > 0) key.substring(0, colon) else "yt"
        val id = if (colon > 0) key.substring(colon + 1) else key
        if (id.isBlank()) return null
        return MuzoSharedSong(
            videoId = id,
            title = q["t"].orEmpty(),
            artist = q["a"].orEmpty(),
            thumbnail = q["th"]?.takeIf { it.isNotBlank() },
            durationMs = q["d"]?.toLongOrNull()?.takeIf { it > 0 },
            isVideo = q["v"] == "1",
            isUpload = source == "up",
        )
    }

    /** m:ss for a duration in milliseconds, or null when unknown */
    fun formatDuration(ms: Long?): String? {
        val total = (ms ?: return null) / 1000
        if (total <= 0) return null
        return "%d:%02d".format(total / 60, total % 60)
    }
}
