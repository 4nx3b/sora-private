// MornyePageSheet.kt
// The page sheet of the Mornye style, ported one to one from
// https://github.com/mornyeapp/Mornye (lib/widgets/mornye_page_sheet.dart):
//
// "Presents [builder]'s page as a page sheet, the iOS 27 convention for an account or settings
// sheet: it rises over the current page (tab bar included) to just under the status bar, and
// pages pushed from it open inside it. A drag down at the top of the first page, the Close
// button, or Back on the first page dismisses it."
//
//  - It rises over the app behind, which stays visible: the modal barrier dims it black at 0.5
//    (kCupertinoModalBarrierColor), and the caller can blur it following [presence].
//  - The sheet fills the screen from 10dp under the status bar with 38dp rounded top corners
//    over the dimmed page behind.
//  - The entrance runs the slow spring (500 ms, no bounce); the dismissal the fast one (250 ms).
//  - A finger dragging down at the top of the sheet moves the sheet itself (the reference's
//    _SheetScrollPosition); release closes it past a third of the way or on a quick flick
//    (velocity > 700), else it springs back open on the standard spring.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as T

/** The reference's dismissal speeds: a quick flick down closes; a slow one keeps it past a third. */
private const val FlingCloseVelocity = 700f
private const val FlingKeepVelocity = -300f

/** The drag band across the sheet's header area, as the reference's first page drags. */
private val SheetDragBand = T.SheetHeaderTop + T.SheetHeaderButton + T.SheetHeaderBottom

/**
 * One page sheet of the Mornye style over the app behind. Show it with [visible]; report the
 * open progress (0..1) through [presence] so the caller can dim and blur the page behind as the
 * reference does; [content] draws inside the sheet.
 */
@Composable
fun MornyePageSheetOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    presence: (Float) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    var dragPx by remember { mutableFloatStateOf(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }

    // the entrance and exit, exactly the reference's springs
    LaunchedEffect(visible) {
        if (visible) progress.animateTo(1f, animationSpec = MornyeMotion.slow)
        else progress.animateTo(0f, animationSpec = MornyeMotion.fast)
    }
    // report the open progress, the drag's dip included, so the page behind follows it whole
    SideEffect {
        presence((progress.value - dragPx / (sheetHeightPx * 4f)).coerceIn(0f, 1f))
    }
    if (!visible && progress.value <= 0.01f) return

    // a finger dragging the scrollable content past its own top moves the sheet itself
    val nested = remember(onDismiss) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // content scrolling back up while the sheet is pulled down: close that gap first
                if (available.y < 0f && dragPx > 0f) {
                    val take = (-available.y).coerceAtMost(dragPx)
                    dragPx -= take
                    return Offset(0f, -take)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                dragPx += available.y
                return available
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                release(available.y)
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                release(available.y)
                return Velocity.Zero
            }

            fun release(velocityPx: Float) {
                // the reference's _release: a quick flick closes, and so does a pull past a third
                val fraction = dragPx / sheetHeightPx.coerceAtLeast(1f)
                if (velocityPx > FlingCloseVelocity || (velocityPx > FlingKeepVelocity && fraction > 0.33f)) {
                    onDismiss()
                } else {
                    // settle back open on the standard spring, as the reference does
                    dragPx = 0f
                }
            }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                // the modal barrier over the page behind, following the sheet's presence
                drawRect(Color.Black.copy(alpha = 0.5f * progress.value))
            },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + T.SheetTopGap)
                .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                .graphicsLayer {
                    translationY = (1f - progress.value) * sheetHeightPx + dragPx
                }
                .clip(RoundedCornerShape(topStart = T.SheetRadius, topEnd = T.SheetRadius))
                .background(MornyeColors.sheet)
                .nestedScroll(nested),
        ) {
            content()
        }
        // the drag band across the sheet's header: a finger pulling there moves the sheet
        Box(
            Modifier
                .fillMaxWidth()
                .height(SheetDragBand)
                .pointerInput(onDismiss) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dy ->
                            change.consume()
                            dragPx = (dragPx + dy).coerceAtLeast(0f)
                        },
                        onDragEnd = {
                            // past a third of the sheet closes it; anything less springs back open
                            val fraction = dragPx / sheetHeightPx.coerceAtLeast(1f)
                            if (fraction > 0.33f) onDismiss() else dragPx = 0f
                        },
                    )
                },
        )
    }
}
