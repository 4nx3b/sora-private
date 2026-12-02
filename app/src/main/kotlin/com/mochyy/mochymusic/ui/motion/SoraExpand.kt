package com.mochyy.mochymusic.ui.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.unit.IntSize

const val TabFadeMs = 150

fun expandSpec(): FiniteAnimationSpec<IntSize> =
    if (motionOn()) spring(dampingRatio = 1f, stiffness = 500f) else snap()

fun <T> crossfadeSpec(): FiniteAnimationSpec<T> = if (motionOn()) tween(TabFadeMs) else snap()

fun soraExpandEnter(): EnterTransition = expandVertically(expandSpec()) + fadeIn(crossfadeSpec())

fun soraExpandExit(): ExitTransition = shrinkVertically(expandSpec()) + fadeOut(crossfadeSpec())

fun tabFadeIn(): EnterTransition = fadeIn(crossfadeSpec())

fun tabFadeOut(): ExitTransition = fadeOut(crossfadeSpec())
