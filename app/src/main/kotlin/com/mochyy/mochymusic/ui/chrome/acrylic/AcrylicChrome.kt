// Acrylic blur for the app chrome, rebuilt on Haze after rukamori/ArchiveTune (GPL-3.0; Haze by chrisbanes, Apache-2.0).
// Independent of the frosted material: no import from ui.chrome.frosted or com.kyant.backdrop.

package com.mochyy.mochymusic.ui.chrome.acrylic

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/** the app-wide acrylic source state, provided once in MainActivity */
val LocalAcrylicHazeState = staticCompositionLocalOf<HazeState?> { null }

/** one spec for every bar, so the nav bar and the mini player always match */
data class AcrylicSpec(val blurDp: Float, val tint: Float, val grain: Float)

/** on the routed content container only (a sibling of the bars), so the bars never sample themselves */
@Composable
fun acrylicSource(enabled: Boolean): Modifier {
    val state = LocalAcrylicHazeState.current
    return if (enabled && state != null) Modifier.hazeSource(state) else Modifier
}

/** a dense grained acrylic pane; the opaque surface under it stands in until the source has drawn once */
@Composable
fun Modifier.acrylicChrome(shape: Shape, spec: AcrylicSpec): Modifier {
    val state = LocalAcrylicHazeState.current
    val surface = MaterialTheme.colorScheme.surface
    val base = this.clip(shape).background(surface)
    if (state == null) return base
    return base.hazeEffect(
        state = state,
        style = HazeStyle(
            backgroundColor = surface,
            tints = listOf(HazeTint(surface.copy(alpha = spec.tint.coerceIn(0f, 1f)))),
            blurRadius = spec.blurDp.dp,
            noiseFactor = spec.grain.coerceIn(0f, 1f),
        ),
    )
}
