package com.mochyy.mochymusic.ui.component.liquid

/**
 * The nav bar glass layer's opacity. Under acrylic it is exactly 1, the same as the mini player's pill at
 * rest, so both bars show one intensity (the nav-bar opacity/transparency dials faded the whole acrylic,
 * blur and tint together, which left the nav bar a bit weaker). Other looks keep the dial value.
 */
internal fun navGlassLayerAlpha(acrylic: Boolean, styleSurfaceAlpha: Float): Float =
    if (acrylic) 1f else styleSurfaceAlpha.coerceIn(0f, 1f)
