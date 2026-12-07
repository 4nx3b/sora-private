// ShareScrollMath.kt
// Pure maths for the cinematic share's lyric scroll, so the preview and the export (which steps the share clock
// frame by frame) get the same motion, and so it can be tested without a device.

package com.mochyy.mochymusic.ui.player.share

/** The song title's y: a fixed slot at the top of the area, never derived from the lyrics, so it never moves. */
internal fun cinematicHeaderY(areaTop: Int): Int = areaTop

/**
 * How far the lyric column is scrolled up, in px. [lineTops] are each picked line's top inside the column; the
 * active line settles at [anchor] px below the viewport top. Between line changes the offset eases from the
 * previous line's resting place to the active one's over [durationMs], so a line change never jumps. Never below
 * 0 (the first line starts at the top).
 */
internal fun shareScrollOffset(
    lineTops: FloatArray,
    active: Int,
    prev: Int,
    posMs: Long,
    startMs: Long,
    durationMs: Int,
    anchor: Float,
    easing: (Float) -> Float,
): Float {
    if (lineTops.isEmpty()) return 0f
    fun rest(i: Int): Float = (lineTops[i.coerceIn(0, lineTops.lastIndex)] - anchor).coerceAtLeast(0f)
    val to = rest(active)
    val from = rest(prev)
    val t = if (durationMs <= 0) 1f else ((posMs - startMs).toFloat() / durationMs).coerceIn(0f, 1f)
    return from + (to - from) * easing(t)
}
