// MornyeSwitch.kt
// The Mornye switch, ported one to one from Mornye's lib/widgets/app_switch.dart (_MornyeSwitch):
// a 63 x 28 track rounded to 14 with 2dp inner padding, the wide white 37 x 24 oval thumb that
// travels 22dp, CupertinoColors.systemGreen when on and #39393d when off, a snappy spring that
// carries the thumb after the finger, and a tap anywhere on the track.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as T

/** how far the thumb travels, from off to on (app_switch.dart: _travel) */
private val ThumbTravel = 22.dp

/**
 * One switch in the Mornye settings style. Tap anywhere to flip it, or drag the thumb;
 * the thumb rides a snappy spring to the side it is headed for.
 */
@Composable
fun MornyeSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val density = LocalDensity.current
    val travelPx = with(density) { ThumbTravel.toPx() }
    val haptics = com.mochyy.mochymusic.ui.component.rememberSettingsHaptics()
    val scope = rememberCoroutineScope()

    // the thumb's position, from off (0) to on (1); a drag places it under the finger
    val thumb = remember { Animatable(if (checked) 1f else 0f) }
    var dragPosition by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableFloatStateOf(0f) }

    // the snappy spring Mornye's thumb runs on (MornyeMotion.fastSpring)
    val snap = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = 500f,
    )

    fun snapThumbTo(target: Float) {
        scope.launch { thumb.animateTo(target, snap) }
    }

    LaunchedEffect(checked) {
        if (dragging == 0f) thumb.animateTo(if (checked) 1f else 0f, snap)
    }

    val position = if (dragging != 0f) dragPosition else thumb.value
    val trackColor = if (position >= 0.5f) T.SwitchOn else T.SwitchOff

    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .width(T.SwitchWidth)
            .height(T.SwitchHeight)
            .clip(RoundedCornerShape(T.SwitchRadius))
            .background(trackColor)
            .pointerInput(enabled, onCheckedChange) {
                if (!enabled || onCheckedChange == null) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragging = 1f; dragPosition = thumb.value },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        dragPosition = (dragPosition + amount / travelPx).coerceIn(0f, 1f)
                        scope.launch { thumb.snapTo(dragPosition) }
                    },
                    onDragEnd = {
                        val target = if (dragPosition >= 0.5f) 1f else 0f
                        dragging = 0f
                        onCheckedChange(target == 1f)
                        snapThumbTo(target)
                    },
                    onDragCancel = {
                        dragging = 0f
                        snapThumbTo(if (checked) 1f else 0f)
                    },
                )
            }
            // a tap flips the switch from anywhere on the track, as InkWell does in Mornye
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && onCheckedChange != null,
                role = Role.Switch,
                onClick = {
                    val next = !checked
                    haptics.toggle(next)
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
                .background(T.SwitchThumb),
        )
    }
}
