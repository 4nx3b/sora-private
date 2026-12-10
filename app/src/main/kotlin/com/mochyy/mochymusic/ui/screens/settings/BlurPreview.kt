// BlurPreview.kt
// The Blur customisation page's own preview (the Navigation bar page has its own): a small phone frame with sample
// artwork you can drag, a top and a bottom bar drawn over a blurred copy of it in the chosen material with that material's
// own slider values, and a lyrics sample whose next line blurs only while Element blur is on. Values animate over 300 ms
// and snap when motion is turned down; nothing loops. Modifier.blur on a clipped copy, never drawBackdrop or glassChrome
// (they crash inside routed content). The blur shows on Android 12+; below that only the tint shows.

package com.mochyy.mochymusic.ui.screens.settings

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.ElementBlurKey
import com.mochyy.mochymusic.ui.chrome.acrylic.AcrylicChromeBlurKey
import com.mochyy.mochymusic.ui.chrome.acrylic.AcrylicChromeGrainKey
import com.mochyy.mochymusic.ui.chrome.acrylic.AcrylicChromeGrainOnKey
import com.mochyy.mochymusic.ui.chrome.acrylic.AcrylicChromeTintKey
import com.mochyy.mochymusic.ui.chrome.acrylic.AcrylicDefaultBlurDp
import com.mochyy.mochymusic.ui.chrome.acrylic.AcrylicDefaultGrain
import com.mochyy.mochymusic.ui.chrome.acrylic.AcrylicDefaultTint
import com.mochyy.mochymusic.ui.chrome.frosted.FrostedChromeBlurKey
import com.mochyy.mochymusic.ui.chrome.frosted.FrostedChromeBrightnessKey
import com.mochyy.mochymusic.ui.chrome.frosted.FrostedChromeEdgeKey
import com.mochyy.mochymusic.ui.chrome.frosted.FrostedChromeEdgeOnKey
import com.mochyy.mochymusic.ui.chrome.frosted.FrostedChromeTintKey
import com.mochyy.mochymusic.ui.chrome.frosted.FrostedDefaultBlurDp
import com.mochyy.mochymusic.ui.chrome.frosted.FrostedDefaultBrightness
import com.mochyy.mochymusic.ui.chrome.frosted.FrostedDefaultEdge
import com.mochyy.mochymusic.ui.chrome.frosted.FrostedDefaultTint
import com.mochyy.mochymusic.ui.chrome.rememberChromeMaterial
import com.mochyy.mochymusic.ui.design.rememberCalmMotion
import com.mochyy.mochymusic.utils.rememberPreference

private val FrameHeight = 180.dp
private val BarInset = 12.dp
private val TopBarHeight = 32.dp
private val BottomBarHeight = 40.dp

@Composable
fun BlurMaterialPreview(modifier: Modifier = Modifier) {
    val material = rememberChromeMaterial()
    val acrylicBlur by rememberPreference(AcrylicChromeBlurKey, AcrylicDefaultBlurDp)
    val acrylicTint by rememberPreference(AcrylicChromeTintKey, AcrylicDefaultTint)
    val acrylicGrain by rememberPreference(AcrylicChromeGrainKey, AcrylicDefaultGrain)
    val acrylicGrainOn by rememberPreference(AcrylicChromeGrainOnKey, true)
    val frostedBlur by rememberPreference(FrostedChromeBlurKey, FrostedDefaultBlurDp)
    val frostedBrightness by rememberPreference(FrostedChromeBrightnessKey, FrostedDefaultBrightness)
    val frostedTint by rememberPreference(FrostedChromeTintKey, FrostedDefaultTint)
    val frostedEdge by rememberPreference(FrostedChromeEdgeKey, FrostedDefaultEdge)
    val frostedEdgeOn by rememberPreference(FrostedChromeEdgeOnKey, true)
    val elementBlur by rememberPreference(ElementBlurKey, true)

    val look = blurPreviewLook(
        material.name, acrylicBlur, acrylicTint, acrylicGrain, acrylicGrainOn,
        frostedBlur, frostedBrightness, frostedTint, frostedEdge, frostedEdgeOn,
    )
    val calm = rememberCalmMotion()
    val spec: AnimationSpec<Float> = if (calm) snap() else tween(300, easing = FastOutSlowInEasing)
    val blur by animateFloatAsState(look.blurDp, spec, label = "previewBlur")
    val tint by animateFloatAsState(look.tint, spec, label = "previewTint")
    val brightness by animateFloatAsState(look.brightness, spec, label = "previewBrightness")
    val edge by animateFloatAsState(look.edge, spec, label = "previewEdge")
    val grain by animateFloatAsState(look.grain, spec, label = "previewGrain")
    val lyricBlur by animateFloatAsState(if (elementBlur) 3f else 0f, spec, label = "previewLyricBlur")

    // the sample moves only when dragged
    var drift by remember { mutableFloatStateOf(0f) }
    val scheme = MaterialTheme.colorScheme
    val description = stringResource(R.string.blur_preview_desc)
    val frameShape = RoundedCornerShape(20.dp)

    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(FrameHeight)
            .clip(frameShape)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dx -> drift = (drift + dx).coerceIn(-120f, 120f) }
            },
    ) {
        // the page, sharp
        SampleArt(drift, Modifier.matchParentSize())

        // the lyrics sample: the next line blurs only while Element blur is on
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center),
        ) {
            Text(stringResource(R.string.blur_preview_lyric_now), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
            Text(
                stringResource(R.string.blur_preview_lyric_next),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface.copy(alpha = 0.6f),
                modifier = if (lyricBlur > 0.05f) Modifier.blur(lyricBlur.dp) else Modifier,
            )
        }

        // the two bars: a blurred copy of the page clipped to each bar, then the material's tint, brightness, edge, grain
        Box(
            Modifier
                .matchParentSize()
                .drawWithContent {
                    val inset = BarInset.toPx()
                    val top = Rect(inset, inset, size.width - inset, inset + TopBarHeight.toPx())
                    val bottom = Rect(inset, size.height - inset - BottomBarHeight.toPx(), size.width - inset, size.height - inset)
                    for (bar in listOf(top, bottom)) {
                        val path = Path().apply { addRoundRect(RoundRect(bar, CornerRadius(bar.height / 2f))) }
                        clipPath(path) { this@drawWithContent.drawContent() }
                        drawPath(path, scheme.surface.copy(alpha = tint.coerceIn(0f, 1f)))
                        if (brightness > 0f) drawPath(path, Color.White.copy(alpha = brightness))
                        if (brightness < 0f) drawPath(path, Color.Black.copy(alpha = -brightness))
                        if (edge > 0f) drawPath(path, scheme.onSurface.copy(alpha = edge), style = Stroke(1.dp.toPx()))
                        if (grain > 0f) {
                            val random = java.util.Random(7)
                            repeat((grain * 400f).toInt()) {
                                val p = Offset(
                                    bar.left + random.nextFloat() * bar.width,
                                    bar.top + random.nextFloat() * bar.height,
                                )
                                drawCircle(scheme.onSurface.copy(alpha = 0.35f), radius = 0.6.dp.toPx(), center = p)
                            }
                        }
                    }
                    // tab dots in the bottom bar, a handle in the top bar
                    val dot = 3.dp.toPx()
                    for (i in 0 until 4) {
                        val x = bottom.left + bottom.width * (i + 0.5f) / 4f
                        drawCircle(scheme.onSurface, radius = dot, center = Offset(x, bottom.center.y))
                    }
                    drawRoundRect(
                        scheme.onSurface.copy(alpha = 0.8f),
                        topLeft = Offset(top.center.x - 24.dp.toPx(), top.center.y - 2.dp.toPx()),
                        size = Size(48.dp.toPx(), 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                },
        ) {
            SampleArt(drift, Modifier.matchParentSize().then(if (blur > 0.05f) Modifier.blur(blur.dp) else Modifier))
        }
    }
}

/** sample artwork in the theme's own colours */
@Composable
private fun SampleArt(drift: Float, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier.drawBehind {
            drawRect(c.surfaceVariant)
            val w = size.width
            val h = size.height
            val r = CornerRadius(12.dp.toPx())
            drawRoundRect(c.primary, Offset(w * 0.06f + drift, h * 0.04f), Size(w * 0.46f, h * 0.36f), r)
            drawRoundRect(c.tertiary, Offset(w * 0.52f + drift, h * 0.02f), Size(w * 0.40f, h * 0.30f), r)
            drawCircle(c.secondary, radius = h * 0.18f, center = Offset(w * 0.74f + drift, h * 0.78f))
            drawRoundRect(c.primaryContainer, Offset(w * 0.08f + drift, h * 0.62f), Size(w * 0.38f, h * 0.34f), r)
        },
    )
}
