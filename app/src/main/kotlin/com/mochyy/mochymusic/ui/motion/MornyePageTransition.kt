/*
 * Page switch ported from Mornye (github.com/mornyeapp/Mornye, LGPL-3.0):
 * lib/theme/page_transitions.dart (_PhonePageTransition, _LeavingCard, _CoveredPage)
 * and lib/theme/app_motion.dart (M3EMotion.spatialDefault / effectsFast).
 */

package com.mochyy.mochymusic.ui.motion

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry

private fun slide(): FiniteAnimationSpec<IntOffset> =
    spring(dampingRatio = MornyeMotion.SpatialDamping, stiffness = MornyeMotion.SpatialStiffness, visibilityThreshold = IntOffset(1, 1))

private fun spatial(): FiniteAnimationSpec<Float> =
    spring(dampingRatio = MornyeMotion.SpatialDamping, stiffness = MornyeMotion.SpatialStiffness)

/** which way the running settings switch goes, set when Navigation asks for its transitions */
object MornyeNav {
    @Volatile
    var popping: Boolean = false
        internal set
}

/** true while a settings page switch runs: blur backdrops hold their last frame instead of re-capturing */
val LocalPageTransitionRunning = compositionLocalOf { false }

// every page stays fully opaque the whole way: only position (and the leaving card's size) move,
// and the covered page darkens under a scrim it draws itself, so nothing behind ever shows through
fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyeEnter(): EnterTransition {
    MornyeNav.popping = false
    return slideInHorizontally(slide()) { it }
}

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyeExit(): ExitTransition {
    MornyeNav.popping = false
    return slideOutHorizontally(slide()) { -MornyeMotion.shift(it, MornyeMotion.CoveredShift) }
}

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyePopEnter(): EnterTransition {
    MornyeNav.popping = true
    return slideInHorizontally(slide()) { -MornyeMotion.shift(it, MornyeMotion.CoveredShift) }
}

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyePopExit(): ExitTransition {
    MornyeNav.popping = true
    return slideOutHorizontally(slide()) { it } + scaleOut(spatial(), targetScale = MornyeMotion.CardScale)
}

/**
 * A settings page under the switch: an opaque surface the size of the screen, darkened by the
 * scrim only while it is the covered one (going forward the scrim comes in as it leaves, going
 * back it clears as the page comes forward again).
 */
@Composable
fun AnimatedVisibilityScope.MornyePage(content: @Composable () -> Unit) {
    val transition = this.transition
    val scrim by transition.animateFloat(transitionSpec = { spatial() }, label = "mornye-scrim") { state ->
        val covered = if (MornyeNav.popping) state == EnterExitState.PreEnter else state == EnterExitState.PostExit
        if (covered) MornyeMotion.Scrim else 0f
    }
    val running = transition.currentState != transition.targetState
    CompositionLocalProvider(LocalPageTransitionRunning provides running) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.let { if (it.alpha < 1f) Color.Black else it })
                .drawWithContent {
                    drawContent()
                    if (scrim > 0f) drawRect(Color.Black.copy(alpha = scrim.coerceIn(0f, 1f)))
                },
        ) { content() }
    }
}
