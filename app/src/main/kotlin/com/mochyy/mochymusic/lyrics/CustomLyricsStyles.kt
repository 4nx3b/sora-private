// CustomLyricsStyles.kt
// Lyrics animation styles the user builds themselves: saved as one JSON list in DataStore (no schema
// change) and picked in the lyrics video share beside the built-in styles.

package com.mochyy.mochymusic.lyrics

import android.content.Context
import com.mochyy.mochymusic.constants.CustomLyricsStylesKey
import com.mochyy.mochymusic.constants.LyricsMotionStyle
import com.mochyy.mochymusic.utils.PreferencesCache
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One user-made lyrics animation. [base] decides the shape of the animation; the rest tune it. The
 * defaults are exactly the built-in MOTION values, so a style left untouched looks like today's default.
 */
@Serializable
data class CustomLyricsStyle(
    val id: String,
    val name: String,
    val base: LyricsMotionStyle = LyricsMotionStyle.MOTION,
    /** words rise one by one as they are sung */
    val risesWords: Boolean = true,
    /** the sung word carries a glow */
    val shaded: Boolean = true,
    /** how far a word rises, 1 = the built-in distance */
    val wordRise: Float = 1f,
    /** glow strength, 1 = the built-in glow */
    val glow: Float = 1f,
    /** how much the sung line grows, 1 = the built-in scale */
    val activeScale: Float = 1f,
    /** how dim the unsung lines sit, 1 = the built-in dimming */
    val inactiveAlpha: Float = 1f,
)

object CustomLyricsStyles {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** the saved styles; a string that cannot be read gives an empty list rather than throwing */
    fun decode(raw: String?): List<CustomLyricsStyle> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<CustomLyricsStyle>>(raw) }.getOrDefault(emptyList())
    }

    fun encode(styles: List<CustomLyricsStyle>): String = json.encodeToString(styles)

    /** read synchronously from the preferences snapshot, so a share sheet never opens without them */
    fun all(context: Context): List<CustomLyricsStyle> =
        decode(PreferencesCache.current(context.applicationContext.dataStore)[CustomLyricsStylesKey])

    fun save(context: Context, style: CustomLyricsStyle) {
        val store = context.applicationContext.dataStore
        PreferencesCache.edit(store) { prefs ->
            val kept = decode(prefs[CustomLyricsStylesKey]).filter { it.id != style.id }
            prefs[CustomLyricsStylesKey] = encode(kept + style)
        }
    }

    fun delete(context: Context, id: String) {
        val store = context.applicationContext.dataStore
        PreferencesCache.edit(store) { prefs ->
            prefs[CustomLyricsStylesKey] = encode(decode(prefs[CustomLyricsStylesKey]).filter { it.id != id })
        }
    }
}
