package com.mochyy.mochymusic.ui.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically

fun soraExpandEnter(): EnterTransition = expandVertically(SoraMotion.expand()) + fadeIn(SoraMotion.crossfade())

fun soraExpandExit(): ExitTransition = shrinkVertically(SoraMotion.expand()) + fadeOut(SoraMotion.crossfade())
