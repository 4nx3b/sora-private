package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Stable
class ScrollHaze internal constructor(val state: GlassState, val progress: () -> Float)

@Composable
fun rememberColumnScrollHaze(scroll: ScrollState): ScrollHaze {
    val range = with(LocalDensity.current) { 48.dp.toPx() }
    return remember(scroll, range) { ScrollHaze(GlassState()) { (scroll.value / range).coerceIn(0f, 1f) } }
}

@Composable
fun rememberListScrollHaze(list: LazyListState, reversed: Boolean = false): ScrollHaze {
    val range = with(LocalDensity.current) { 48.dp.toPx() }
    return remember(list, range, reversed) {
        ScrollHaze(GlassState()) {
            when {
                reversed -> if (list.canScrollForward) 1f else 0f
                list.firstVisibleItemIndex > 0 -> 1f
                else -> (list.firstVisibleItemScrollOffset / range).coerceIn(0f, 1f)
            }
        }
    }
}

@Composable
fun Modifier.hazeSource(haze: ScrollHaze, alsoWhen: () -> Boolean = { false }): Modifier {
    val pageSwitching = com.mochyy.mochymusic.ui.motion.LocalPageTransitionRunning.current
    return glassRoot(haze.state, isActive = { !pageSwitching && (alsoWhen() || haze.progress() > 0f) })
}

@Composable
fun ScrollHazeBar(haze: ScrollHaze, modifier: Modifier = Modifier) {
    val progressive = rememberProgressiveBlur()
    Box(modifier.graphicsLayer { alpha = haze.progress() }) {
        ProgressiveGlassBackground(
            state = haze.state,
            maxBlurRadius = { 40f * haze.progress() },
            foundationColor = Color.Black.copy(alpha = 0.55f),
            direction = BlurDirection.BottomToTop,
            steps = 2,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    val gradient = if (progressive) {
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.90f),
                            0.20f to Color.Black.copy(alpha = 0.50f),
                            0.45f to Color.Black.copy(alpha = 0.18f),
                            0.75f to Color.Transparent,
                        )
                    } else {
                        SolidColor(Color.Black.copy(alpha = FlatBarScrimAlpha))
                    }
                    onDrawBehind { drawRect(brush = gradient) }
                },
        )
    }
}

@Composable
fun ChromeGlassPill(state: GlassState, shape: androidx.compose.ui.graphics.Shape, tint: Color, modifier: Modifier = Modifier) {
    val blurs = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    GlassPillBackground(
        state = state,
        blurRadius = { GlassChromeBlurRadius },
        tint = tint.copy(alpha = if (blurs) 0.42f else 0.8f),
        shape = shape,
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clip(shape)
            .then(
                if (blurs) {
                    Modifier.drawWithContent {
                        drawContent()
                        drawRect(brush = com.mochyy.mochymusic.ui.component.liquid.acrylicGrainBrush(), alpha = 0.06f)
                    }
                } else {
                    Modifier
                },
            ),
    )
}
