// SheetFade.kt
// The full player's background alpha over the sheet's open progress. The old curve, 1.4 * (p - 0.1)^0.5, reached 0 at
// progress 0.1 with an almost vertical slope, so the background vanished in a few frames while the mini player was still
// mostly transparent and the page behind flashed through at the end of every minimise. This is a smoothstep: 0 when
// collapsed, 1 from half open, continuous with a bounded slope. Pure Kotlin, so JUnit can check it.

package com.mochyy.mochymusic.ui.component

/** the progress the background is fully opaque from */
internal const val SheetBackgroundOpaqueAt = 0.5f

/** 0 at progress 0 (collapsed), 1 at [SheetBackgroundOpaqueAt] and above, smooth in between */
internal fun sheetBackgroundAlpha(progress: Float): Float {
    val t = (progress / SheetBackgroundOpaqueAt).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
