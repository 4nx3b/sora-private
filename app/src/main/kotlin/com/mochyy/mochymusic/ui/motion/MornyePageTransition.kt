/*
 * Page switch ported from Mornye (github.com/mornyeapp/Mornye, LGPL-3.0):
 * lib/theme/page_transitions.dart (_PhonePageTransition, _LeavingCard, _CoveredPage)
 * and lib/theme/app_motion.dart (M3EMotion.spatialDefault / effectsFast).
 */

package com.mochyy.mochymusic.ui.motion

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry

private val EaseInCubic = CubicBezierEasing(0.32f, 0f, 0.67f, 0f)

private fun slide(): FiniteAnimationSpec<IntOffset> =
    spring(dampingRatio = MornyeMotion.SpatialDamping, stiffness = MornyeMotion.SpatialStiffness)

private fun spatial(): FiniteAnimationSpec<Float> =
    spring(dampingRatio = MornyeMotion.SpatialDamping, stiffness = MornyeMotion.SpatialStiffness)

private fun fade(): FiniteAnimationSpec<Float> =
    spring(dampingRatio = MornyeMotion.EffectsDamping, stiffness = MornyeMotion.EffectsStiffness)

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyeEnter(): EnterTransition =
    slideInHorizontally(slide()) { MornyeMotion.shift(it, MornyeMotion.EnterShift) } + fadeIn(fade())

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyeExit(): ExitTransition =
    slideOutHorizontally(slide()) { -MornyeMotion.shift(it, MornyeMotion.CoveredShift) } +
        scaleOut(spatial(), targetScale = MornyeMotion.CoveredScale) +
        fadeOut(spatial(), targetAlpha = 1f - MornyeMotion.Scrim)

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyePopEnter(): EnterTransition =
    slideInHorizontally(slide()) { -MornyeMotion.shift(it, MornyeMotion.CoveredShift) } +
        scaleIn(spatial(), initialScale = MornyeMotion.CoveredScale) +
        fadeIn(spatial(), initialAlpha = 1f - MornyeMotion.Scrim)

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyePopExit(): ExitTransition =
    slideOutHorizontally(tween(MornyeMotion.LeaveMs, easing = EaseInCubic)) { it } +
        scaleOut(tween(MornyeMotion.LeaveMs, easing = EaseInCubic), targetScale = MornyeMotion.CardScale)
