// CustomisationLivePreviews.kt
// The blur preview the Customisation page keeps: a little screen under a real top bar and nav pill,
// blurred by the same glass the app uses, so every blur setting shows there as it is. The element
// blur, animation, lyric style and bar previews are gone with the cards that showed them.

package com.mochyy.mochymusic.ui.screens.gesture

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.component.BlurDirection
import com.mochyy.mochymusic.ui.component.GlassChromeBlurRadius
import com.mochyy.mochymusic.ui.component.GlassChromeColor
import com.mochyy.mochymusic.ui.component.GlassPillBackground
import com.mochyy.mochymusic.ui.component.GlassState
import com.mochyy.mochymusic.ui.component.ProgressiveGlassBackground
import com.mochyy.mochymusic.ui.component.damageBoundary
import com.mochyy.mochymusic.ui.component.glassRoot
import com.mochyy.mochymusic.ui.theme.CircleShape
import com.mochyy.mochymusic.ui.theme.RoundedCornerShape

// the colours under the blur preview's bars, bright enough that the frost shows
internal val PreviewArt = Brush.linearGradient(listOf(Color(0xFFF28BA8), Color(0xFF8C9EF2), Color(0xFFF2A46B)))
internal val PreviewTile = Brush.linearGradient(listOf(Color(0xFF6BD9C4), Color(0xFFB98CF2)))

// a little screen under a real top bar and nav pill, blurred by the same glass the app uses, so every blur setting shows here as it is
@Composable
internal fun BlurPreview() {
    val glass = remember { GlassState() }
    Box(Modifier.fillMaxSize().damageBoundary()) {
        // only the page sits in the glass root, the bars are its siblings so they never capture themselves
        Box(Modifier.fillMaxSize().glassRoot(glass)) { BlurPreviewPage() }
        ProgressiveGlassBackground(
            state = glass,
            maxBlurRadius = { 24f },
            foundationColor = FrameFill,
            tint = Color.Black.copy(alpha = 0.12f),
            direction = BlurDirection.BottomToTop,
            steps = 3,
            modifier = Modifier.fillMaxWidth().height(40.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, top = 13.dp),
        ) {
            Box(Modifier.size(13.dp).background(Ink.copy(alpha = 0.7f), CircleShape))
            Spacer(Modifier.weight(1f))
            Bar(16.dp, 4.dp, Ink.copy(alpha = 0.7f))
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .size(width = 80.dp, height = 20.dp),
        ) {
            GlassPillBackground(
                state = glass,
                blurRadius = { GlassChromeBlurRadius },
                tint = GlassChromeColor.copy(alpha = 0.45f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun BlurPreviewPage() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(FrameFill)
        val side = 9.dp.toPx()
        drawRoundRect(
            brush = PreviewArt,
            topLeft = Offset(side, 6.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(size.width - side * 2, 64.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
        )
        var y = 78.dp.toPx()
        repeat(4) { row ->
            drawRoundRect(
                brush = if (row == 3) PreviewTile else Brush.linearGradient(listOf(Bone, Bone)),
                topLeft = Offset(side, y),
                size = androidx.compose.ui.geometry.Size(14.dp.toPx(), 14.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
            )
            drawRoundRect(
                color = Ink.copy(alpha = 0.6f),
                topLeft = Offset(side + 19.dp.toPx(), y + 2.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(38.dp.toPx(), 4.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            )
            drawRoundRect(
                color = BoneDim,
                topLeft = Offset(side + 19.dp.toPx(), y + 8.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(24.dp.toPx(), 3.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5f.dp.toPx()),
            )
            y += 20.dp.toPx()
        }
    }
}
