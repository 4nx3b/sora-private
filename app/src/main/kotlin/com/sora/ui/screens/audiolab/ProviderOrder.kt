// the provider order card on audio quality: drag a row by its handle and the others slide out of the way, a tap on a row is the page's to handle

package com.sora.ui.screens.audiolab

import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.sora.ui.component.pressBounce
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sora.ui.theme.RoundedCornerShape
import kotlin.math.roundToInt

@Composable
fun ProviderOrder(
    order: List<String>,
    name: (String) -> String,
    logo: (String) -> Int?,
    usable: (String) -> Boolean,
    onReorder: (List<String>) -> Unit,
    /** the small line under a provider's name */
    status: (String) -> String? = { null },
    onTap: (String) -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    // rows sit on fixed slots so they can slide; a big system font makes the slots taller
    val rowHeight = 60.dp + 24.dp * (density.fontScale - 1f).coerceAtLeast(0f)
    val slotPx = with(density) { rowHeight.toPx() }
    var items by remember { mutableStateOf(order) }
    var dragging by remember { mutableStateOf<String?>(null) }
    var orderBeforeDrag by remember { mutableStateOf<List<String>?>(null) }
    // a saved order coming back in mustn't yank the list while a row is held
    LaunchedEffect(order) { if (dragging == null) items = order }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val currentItems by rememberUpdatedState(items)
    val currentOnReorder by rememberUpdatedState(onReorder)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(OrderGroupShape)
            .background(GroupTokens.Group),
    ) {
        Box(Modifier.fillMaxWidth().height(rowHeight * items.size)) {
            // the hairlines stay put between the slots; the rows move over them
            for (i in 0 until items.size - 1) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = rowHeight * (i + 1) - 0.5.dp)
                        .padding(start = DividerStart, end = GroupTokens.RowPaddingH)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(GroupTokens.Divider),
                )
            }
            items.forEachIndexed { index, id ->
                key(id) {
                    val isDragged = dragging == id
                    // one position per row: follows the finger while held, springs to its slot after
                    val y = remember { Animatable(index * slotPx) }
                    val held = remember { floatArrayOf(index * slotPx) }
                    LaunchedEffect(isDragged, index) {
                        if (!isDragged) {
                            y.snapTo(held[0])
                            y.animateTo(index * slotPx, spring(dampingRatio = 0.8f, stiffness = 500f))
                        }
                    }
                    val lift by animateFloatAsState(if (isDragged) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 600f), label = "lift")
                    val on = usable(id)
                    val press = remember(id) { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .zIndex(if (isDragged) 1f else 0f)
                            .offset {
                                if (isDragged) held[0] = index * slotPx + dragOffset
                                IntOffset(0, (if (isDragged) held[0] else y.value).roundToInt())
                            }
                            .graphicsLayer {
                                scaleX = 1f + 0.03f * lift
                                scaleY = 1f + 0.03f * lift
                            }
                            .fillMaxWidth()
                            .height(rowHeight)
                            .clip(RoundedCornerShape(if (isDragged) 18.dp else 0.dp))
                            .background(
                                when {
                                    isDragged -> GroupTokens.Text.copy(alpha = 0.12f)
                                    else -> Color.Transparent
                                }
                            )
                            .pressBounce(press, pressedScale = 0.97f)
                            .clickable(interactionSource = press, indication = androidx.compose.foundation.LocalIndication.current) { onTap(id) }
                            .padding(start = GroupTokens.RowPaddingH, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.graphicsLayer { alpha = if (on) 1f else 0.45f }) {
                            ProviderLogo(logo(id), size = 38, name = name(id))
                        }
                        Spacer(Modifier.width(14.dp))
                        val dim by animateFloatAsState(if (on) 1f else 0.5f, tween(260, easing = RowEasing), label = "rowDim")
                        Column(Modifier.weight(1f).graphicsLayer { alpha = dim }) {
                            Text(name(id), fontFamily = com.sora.ui.screens.settings.mornye.MornyeFontFamily, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, color = com.sora.ui.theme.ActivePalette.current.text, maxLines = 1)
                            status(id)?.let { line ->
                                androidx.compose.animation.AnimatedContent(
                                    targetState = line,
                                    transitionSpec = {
                                        androidx.compose.animation.fadeIn(tween(240, easing = RowEasing)) togetherWith
                                            androidx.compose.animation.fadeOut(tween(160))
                                    },
                                    label = "rowStatus",
                                ) { text ->
                                    Text(text, fontFamily = com.sora.ui.screens.settings.mornye.MornyeFontFamily, style = MaterialTheme.typography.labelSmall, color = GroupTokens.Secondary, maxLines = 1)
                                }
                            }
                        }
                        // the handle: dragging it moves the row, a tap on it does nothing rather than reaching the row and switching the provider
                        Canvas(
                            Modifier
                                .size(48.dp)
                                .pointerInput(Unit) { detectTapGestures {} }
                                .pointerInput(id) {
                                    detectDragGestures(
                                        onDragStart = {
                                            dragging = id
                                            orderBeforeDrag = currentItems
                                            dragOffset = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount.y
                                            val list = currentItems
                                            val from = list.indexOf(id)
                                            val to = (from + (dragOffset / slotPx).roundToInt()).coerceIn(0, list.size - 1)
                                            if (to != from) {
                                                items = list.toMutableList().apply { add(to, removeAt(from)) }
                                                dragOffset -= (to - from) * slotPx
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                        onDragEnd = {
                                            val before = orderBeforeDrag
                                            dragging = null
                                            orderBeforeDrag = null
                                            dragOffset = 0f
                                            if (before != null && currentItems != before) currentOnReorder(currentItems)
                                        },
                                        onDragCancel = {
                                            val before = orderBeforeDrag
                                            dragging = null
                                            orderBeforeDrag = null
                                            dragOffset = 0f
                                            if (before != null && currentItems != before) currentOnReorder(currentItems)
                                        },
                                    )
                                },
                        ) {
                            val w = 26.dp.toPx()
                            val x0 = (size.width - w) / 2
                            val c = Color.White
                            drawLine(c, Offset(x0, size.height / 2 - 4.dp.toPx()), Offset(x0 + w, size.height / 2 - 4.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                            drawLine(c, Offset(x0, size.height / 2 + 4.dp.toPx()), Offset(x0 + w, size.height / 2 + 4.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                        }
                    }
                }
            }
        }
    }
}

private val RowEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

// the Mornye route: the rows sit flush on one group surface, hairlines between them
private val GroupTokens = com.sora.ui.screens.settings.muzostyle.MuzoSettingsTokens
private val OrderGroupShape = RoundedCornerShape(GroupTokens.GroupRadius)
// where a row's hairline starts: past the logo, the way Mornye's rowIconDividerIndent clears the icon
private val DividerStart = 68.dp
