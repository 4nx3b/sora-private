// BlurPreviewLook.kt
// Pure: what the Blur customisation preview shows for the chosen chrome material and that material's own sliders. No
// Android imports, so plain JUnit can test it. Values are clamped to the ranges the sliders allow.

package com.mochyy.mochymusic.ui.screens.settings

data class BlurLook(
    val blurDp: Float,
    val tint: Float,
    val brightness: Float,
    val edge: Float,
    val grain: Float,
)

/** material is ChromeMaterial.name (OFF, LIQUID, ACRYLIC, FROSTED); anything else reads as OFF */
fun blurPreviewLook(
    material: String,
    acrylicBlur: Float,
    acrylicTint: Float,
    acrylicGrain: Float,
    acrylicGrainOn: Boolean,
    frostedBlur: Float,
    frostedBrightness: Float,
    frostedTint: Float,
    frostedEdge: Float,
    frostedEdgeOn: Boolean,
): BlurLook = when (material) {
    "ACRYLIC" -> BlurLook(
        blurDp = acrylicBlur.coerceIn(0f, 64f),
        tint = acrylicTint.coerceIn(0f, 1f),
        brightness = 0f,
        edge = 0f,
        grain = if (acrylicGrainOn) acrylicGrain.coerceIn(0f, 0.36f) else 0f,
    )
    "FROSTED" -> BlurLook(
        blurDp = frostedBlur.coerceIn(0f, 48f),
        tint = frostedTint.coerceIn(0f, 1f),
        brightness = frostedBrightness.coerceIn(-0.1f, 0.2f),
        edge = if (frostedEdgeOn) frostedEdge.coerceIn(0f, 0.5f) else 0f,
        grain = 0f,
    )
    // Liquid glass has no sliders on this page; a light approximation
    "LIQUID" -> BlurLook(blurDp = 12f, tint = 0.3f, brightness = 0f, edge = 0.25f, grain = 0f)
    // Off: solid bars, nothing blurred
    else -> BlurLook(blurDp = 0f, tint = 1f, brightness = 0f, edge = 0f, grain = 0f)
}
