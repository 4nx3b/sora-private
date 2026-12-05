/*
 * Ported from 4nx3b/ArchiveTune (GPL-3.0), ui/screens/HomeFeedDesign.kt.
 * ArchiveTune (2026) © Rukamori — github.com/rukamori. Haze by chrisbanes (Apache-2.0).
 * The code between the markers is copied as-is; only package and import lines differ.
 * Verify with scripts/haze_diff.sh.
 */

package com.mochyy.mochymusic.ui.component.haze

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

val LocalHomeHazeState = compositionLocalOf<HazeState?> { null }

val LocalSearchHazeState = compositionLocalOf<HazeState?> { null }

val LocalLibraryHazeState = compositionLocalOf<HazeState?> { null }

// --- ArchiveTune HomeTopFadeBlur (copied as-is) ---
private val HomeTopFadeRun = 88.dp

private const val HomeTopFadePeak = 0.75f

private const val HomeTopScrimPeak = 0.42f

private const val HomeTopScrimStops = 12

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun HomeTopFadeBlur(
    hazeState: HazeState,
    pageColor: Color,
    barHeight: Dp,
    modifier: Modifier = Modifier,
    intensityFraction: Float = 1f,
) {
    if (intensityFraction <= 0.01f) {
        return
    }
    val height = barHeight + HomeTopFadeRun
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                .graphicsLayer { alpha = intensityFraction }
                .hazeEffect(
                    state = hazeState,

                    style = HazeMaterials.ultraThin(pageColor),
                ) {
                    progressive =
                        HazeProgressive.verticalGradient(
                            easing = EaseOutCubic,
                            startIntensity = HomeTopFadePeak,
                            endIntensity = 0f,
                        )

                    noiseFactor = 0f
                },
    )
    val scrim =
        remember(pageColor) {
            Brush.verticalGradient(

                colorStops =
                    Array(HomeTopScrimStops) { i ->
                        val t = i / (HomeTopScrimStops - 1f)
                        t to pageColor.copy(alpha = HomeTopScrimPeak * (1f - EaseOutCubic.transform(t)))
                    },
            )
        }
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                .graphicsLayer { alpha = intensityFraction }
                .background(scrim),
    )
}

@Composable
fun rememberScreenHeaderHaze(): HazeState = remember { HazeState() }
// --- end of copied block ---

/** sora helper (not from ArchiveTune): the plain hazeSource, named so call sites need no extra import */
fun Modifier.hazeSourceCompat(state: HazeState): Modifier = this.hazeSource(state)
