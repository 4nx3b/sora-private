// MornyeSwitch.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// Source: lib/widgets/app_switch.dart _MornyeSwitchState._build (the lens: false path). The held glass lens
// (58 x 38.33, refractive shader) is not ported; Mornye draws this plain thumb wherever its shader lens is unavailable.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val TrackWidth = 63.dp
private val TrackHeight = 28.dp
private val TrackPadding = 2.dp
private val ThumbWidth = 37.dp
private val ThumbHeight = 24.dp
private val ActiveLight = Color(0xFF34C759) // CupertinoColors.systemGreen
private val ActiveDark = Color(0xFF30D158)
private val InactiveDark = Color(0xFF39393D)
private val InactiveLight = Color(0xFF8E8E93)

@Composable
internal fun MornyeSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    val motion = com.mochyy.mochymusic.ui.design.rememberCalmMotion().not()
    val enabled = onCheckedChange != null
    val thumb = remember { Animatable(if (checked) 1f else 0f) }
    val scope = rememberCoroutineScope()
    val (ratio, stiffness) = mornyeSpring(MornyeSettingsTokens.SpringSnappyMs, MornyeSettingsTokens.SpringSnappyBounce)
    LaunchedEffect(checked, motion) {
        val target = if (checked) 1f else 0f
        if (motion) thumb.animateTo(target, spring(dampingRatio = ratio, stiffness = stiffness)) else thumb.snapTo(target)
    }
    val track by animateColorAsState(
        if (thumb.value >= 0.5f) (if (dark) ActiveDark else ActiveLight) else (if (dark) InactiveDark else InactiveLight),
        tween(if (motion) MornyeSettingsTokens.SpringEffectsFastMs else 0),
        label = "mornyeSwitchTrack",
    )
    val travelPx = with(androidx.compose.ui.platform.LocalDensity.current) { (TrackWidth - ThumbWidth - TrackPadding * 2).toPx() }
    Box(
        modifier
            .alpha(if (enabled) 1f else MornyeSettingsTokens.DimmedAlpha)
            .size(TrackWidth, TrackHeight)
            .background(track, RoundedCornerShape(14.dp))
            .toggleable(value = checked, enabled = enabled, role = Role.Switch) { onCheckedChange?.invoke(it) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val on = thumb.value >= 0.5f
                        if (on != checked) onCheckedChange?.invoke(on)
                        else scope.launch { thumb.animateTo(if (checked) 1f else 0f, spring(dampingRatio = ratio, stiffness = stiffness)) }
                    },
                ) { change, drag ->
                    change.consume()
                    scope.launch { thumb.snapTo((thumb.value + drag / travelPx).coerceIn(0f, 1f)) }
                }
            }
            .padding(TrackPadding),
    ) {
        Box(
            Modifier
                .offset { IntOffset((thumb.value.coerceIn(0f, 1f) * travelPx).roundToInt(), 0) }
                .size(ThumbWidth, ThumbHeight)
                .background(Color.White, RoundedCornerShape(12.dp)),
        )
    }
}
