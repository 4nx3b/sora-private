// MornyeSwitch.kt
// The Mornye switch, ported one to one from Mornye's lib/widgets/app_switch.dart (_MornyeSwitch):
// a 63 x 28 track rounded to 14 with 2dp inner padding, the wide white 37 x 24 oval thumb that
// travels 22dp, CupertinoColors.systemGreen (#30d158 dark) when on and #39393d when off, the
// snappy spring (350 ms, bounce 0.15) that carries the thumb — starting from the finger's
// velocity on release — and a tap anywhere on a 71 x 44 area that flips it.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as T

/** how far the thumb travels, from off to on (app_switch.dart: _travel) */
private val ThumbTravel = 22.dp

/**
 * One switch in the Mornye settings style. Tap anywhere to flip it, or drag the thumb; the thumb
 * rides the snappy spring (350 ms, bounce 0.15) to the side it is headed for, leaving the finger
 * at the finger's own speed.
 */
@Composable
fun MornyeSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val travelPx = with(density) { ThumbTravel.toPx() }
    val scope = rememberCoroutineScope()

    // the thumb's position, from off (0) to on (1); a drag places it under the finger
    val thumb = remember { Animatable(if (checked) 1f else 0f) }
    var dragging by remember { mutableFloatStateOf(0f) }
    var dragPosition by remember { mutableFloatStateOf(0f) }

    fun snapThumbTo(target: Float, velocity: Float = 0f) {
        scope.launch {
            thumb.animateTo(target, MornyeMotion.snappy, initialVelocity = velocity)
        }
    }

    LaunchedEffect(checked) {
        if (dragging == 0f) thumb.animateTo(if (checked) 1f else 0f, MornyeMotion.snappy)
    }

    val position = if (dragging == 1f) dragPosition else thumb.value
    val trackColor = if (position >= 0.5f) MornyeColors.switchOn else MornyeColors.switchOff

    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            // the 71 x 44 the gesture area spans (app_switch.dart's SizedBox)
            .size(T.SwitchTouchWidth, T.SwitchTouchHeight),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .width(T.SwitchWidth)
                .height(T.SwitchHeight)
                .clip(RoundedCornerShape(T.SwitchRadius))
                .background(trackColor)
                .draggable(
                    interactionSource = interaction,
                    orientation = Orientation.Horizontal,
                    enabled = enabled && onCheckedChange != null,
                    state = rememberDraggableState { delta ->
                        // the thumb follows the finger one to one, clamped to its track
                        if (dragging == 0f) {
                            dragging = 1f
                            dragPosition = thumb.value.coerceIn(0f, 1f)
                            scope.launch { thumb.stop() }
                        }
                        dragPosition = (dragPosition + delta / travelPx).coerceIn(0f, 1f)
                        scope.launch { thumb.snapTo(dragPosition) }
                    },
                    onDragStopped = { velocity ->
                        // the thumb leaves the finger at its own speed
                        dragging = 0f
                        val target = if (dragPosition >= 0.5f) 1f else 0f
                        if (target >= 0.5f != checked) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onCheckedChange?.invoke(target == 1f)
                        snapThumbTo(target, velocity / travelPx)
                    },
                )
                // a tap flips the switch from anywhere on the track, as InkWell does in Mornye
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled && onCheckedChange != null,
                    role = Role.Switch,
                    onClick = {
                        val next = !checked
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        snapThumbTo(if (next) 1f else 0f)
                        onCheckedChange?.invoke(next)
                    },
                )
                .padding(T.SwitchPadding),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = ThumbTravel * thumb.value)
                    .size(T.SwitchThumbWidth, T.SwitchThumbHeight)
                    .clip(RoundedCornerShape(T.SwitchThumbRadius))
                    .background(MornyeColors.switchThumb),
            )
        }
    }
}
