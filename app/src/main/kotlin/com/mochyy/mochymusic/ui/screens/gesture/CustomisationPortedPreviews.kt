// CustomisationPortedPreviews.kt
// The little live screens the ported settings keep: the navigation bar's dials on the Customisation
// page's navigation bar group and on the Navigation bar page itself. The font, always-on and glass
// previews are gone with the cards that showed them.

package com.mochyy.mochymusic.ui.screens.gesture

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.component.damageBoundary
import com.mochyy.mochymusic.ui.component.rememberNavBarStyle
import com.mochyy.mochymusic.ui.screens.audiolab.rememberOnScreen
import com.mochyy.mochymusic.ui.screens.audiolab.rememberPicturesHeld
import com.mochyy.mochymusic.ui.screens.audiolab.trackOnScreen
import com.mochyy.mochymusic.ui.utils.AppMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

private val StepSpec = tween<Float>(700, easing = FastOutSlowInEasing)
private val ChangeSpec = tween<Float>(260)
private const val HoldMs = 900L

// the real bar is 64dp tall; the preview's is this, so the dials' dp values are drawn at the same proportion
private val PreviewBarHeight = 22.dp
private const val BarScale = 22f / 64f

// waits while the picture is off screen or behind another page, so no loop runs where nobody can see it
private suspend fun awaitShown(held: androidx.compose.runtime.State<Boolean>) {
    snapshotFlow { held.value }.first { !it }
}

private fun DrawScope.pill(color: Color, left: Float, top: Float, width: Float, height: Float, alpha: Float = 1f) {
    drawRoundRect(color, Offset(left, top), Size(width, height), CornerRadius(height / 2f), alpha = alpha)
}

// a small player screen behind the bar: the cover and its two title bars
private fun DrawScope.playerBehind() {
    val side = 10.dp.toPx()
    drawRoundRect(ArtFill, Offset(side, 10.dp.toPx()), Size(size.width - side * 2, 54.dp.toPx()), CornerRadius(8.dp.toPx()))
    pill(Ink, side, 72.dp.toPx(), 42.dp.toPx(), 4.5.dp.toPx())
    pill(Ink, side, 80.5.dp.toPx(), 30.dp.toPx(), 4.5.dp.toPx())
}

// the navigation bar as its page sets it: width, height, corner, fill and labels, a lit tab sliding
// along it and, with the glass glow on, a sheen running across after each slide
@Composable
internal fun NavBarStylePreview() {
    val style = rememberNavBarStyle()
    val labels = animateFloatAsState(if (style.showLabels) 1f else 0f, ChangeSpec, label = "navPreviewLabels")
    val glow = animateFloatAsState(style.glow, ChangeSpec, label = "navPreviewGlow")
    val onScreen = rememberOnScreen()
    val held = rememberPicturesHeld(onScreen)
    val tab = remember { Animatable(0f) }
    val sheen = remember { Animatable(0f) }
    val motion = AppMotion.enabled
    LaunchedEffect(held, motion) {
        if (!motion) return@LaunchedEffect
        var next = 1
        while (true) {
            awaitShown(held)
            tab.animateTo(next.toFloat(), StepSpec)
            sheen.snapTo(0f)
            sheen.animateTo(1f, tween(700, easing = LinearEasing))
            delay(HoldMs)
            next = (next + 1) % 3
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .trackOnScreen(onScreen)
            .damageBoundary()
            .drawBehind {
                playerBehind()
                val margin = 8.dp.toPx()
                val width = (size.width - margin * 2) * style.widthFraction
                val height = PreviewBarHeight.toPx() * style.heightScale
                val left = (size.width - width) / 2f
                val top = size.height - 14.dp.toPx() - height
                val radius = (style.cornerRadius.toPx() * BarScale).coerceAtMost(height / 2f)
                val corner = CornerRadius(radius)
                drawRoundRect(Bone, Offset(left, top), Size(width, height), corner, alpha = style.surfaceAlpha)

                val tabWidth = width / 3f
                val lit = tab.value
                val capsuleWidth = tabWidth * 0.78f
                val capsuleHeight = height - 5.dp.toPx()
                val capsuleLeft = left + tabWidth * lit + (tabWidth - capsuleWidth) / 2f
                drawRoundRect(
                    Color.White,
                    Offset(capsuleLeft, top + (height - capsuleHeight) / 2f),
                    Size(capsuleWidth, capsuleHeight),
                    CornerRadius((radius - 2.5.dp.toPx()).coerceAtLeast(capsuleHeight / 4f)),
                    alpha = 0.9f,
                )

                val labelsBy = labels.value
                val dot = 2.6.dp.toPx()
                val labelHeight = 2.dp.toPx()
                val gap = 1.dp.toPx() + style.labelSpacing.toPx() * BarScale
                val stack = dot * 2 + (gap + labelHeight) * labelsBy
                repeat(3) { i ->
                    val cx = left + tabWidth * (i + 0.5f)
                    val cy = top + (height - stack) / 2f + dot
                    // the tab under the lit capsule turns dark so it reads on white
                    val onCapsule = (1f - kotlin.math.abs(lit - i)).coerceIn(0f, 1f)
                    val color = androidx.compose.ui.graphics.lerp(Ink, FrameFill, onCapsule)
                    drawCircle(color, dot, Offset(cx, cy))
                    if (labelsBy > 0f) {
                        pill(color, cx - 4.dp.toPx(), cy + dot + gap, 8.dp.toPx(), labelHeight, alpha = labelsBy)
                    }
                }

                val glowBy = glow.value
                if (glowBy > 0.01f) {
                    val shape = Path().apply { addRoundRect(RoundRect(left, top, left + width, top + height, corner)) }
                    drawPath(shape, Color.White, alpha = (0.25f * glowBy).coerceAtMost(0.5f), style = Stroke(1.dp.toPx()))
                    val band = width * 0.35f
                    val x = left - band + (width + band) * sheen.value
                    clipPath(shape) {
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = (0.35f * glowBy).coerceAtMost(0.7f)), Color.Transparent),
                                startX = x,
                                endX = x + band,
                            ),
                            Offset(x, top),
                            Size(band, height),
                        )
                    }
                }
            },
    )
}

// a ported page's own live preview under its title: the same card and little screen the Customisation cards use
@Composable
internal fun PortedPreviewHeader(
    modifier: Modifier = Modifier,
    second: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    preview: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(StyleCardHeight)
            .clip(CardShape)
            .background(com.mochyy.mochymusic.ui.screens.audiolab.LabColors.Card),
    ) {
        if (second == null) {
            PreviewFrame(modifier = Modifier.align(Alignment.BottomCenter).padding(start = 18.dp), content = preview)
        } else {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxSize(),
            ) {
                PreviewFrame(width = PairPreviewWidth, modifier = Modifier.padding(start = 18.dp), content = preview)
                PreviewFrame(width = PairPreviewWidth, content = second)
            }
        }
    }
}

private val PairPreviewWidth = 120.dp
