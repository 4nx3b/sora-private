package com.mochyy.mochymusic.ui.component.liquid

import com.mochyy.mochymusic.ui.component.ChromeSurface
import com.mochyy.mochymusic.ui.player.miniGlassAcrylicAlpha

/**
 * The glass layer's opacity for any chrome bar, so the nav bar and the mini player go through one function
 * (reuses ui.component.ChromeSurface; the wide bar follows the nav bar). Under acrylic the nav bar is exactly 1,
 * the same as the mini player's pill at rest; the mini player keeps its own cross-fade (miniGlassAcrylicAlpha)
 * unchanged, so its look does not move.
 */
internal fun chromeGlassLayerAlpha(
    surface: ChromeSurface,
    acrylic: Boolean = true,
    styleSurfaceAlpha: Float = 1f,
    sheetProgress: Float = 0f,
): Float = when (surface) {
    ChromeSurface.NavBar, ChromeSurface.WideBar -> navGlassLayerAlpha(acrylic, styleSurfaceAlpha)
    ChromeSurface.MiniPlayer -> miniGlassAcrylicAlpha(sheetProgress)
}

/** the nav bar's branch: exactly 1 under acrylic (the dials faded the whole acrylic before); other looks keep the dial */
internal fun navGlassLayerAlpha(acrylic: Boolean, styleSurfaceAlpha: Float): Float =
    if (acrylic) 1f else styleSurfaceAlpha.coerceIn(0f, 1f)
