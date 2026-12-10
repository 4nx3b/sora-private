// CustomisationPreviews.kt
// The pieces the kept previews are drawn from: the little phone screen a preview sits in, and the
// bars, fills and inks BlurPreview and NavBarStylePreview build their pictures out of. The style
// previews for the playlist, home, player and lyric pagers are gone with the pagers themselves.

package com.mochyy.mochymusic.ui.screens.gesture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.screens.audiolab.LabColors
import com.mochyy.mochymusic.ui.theme.RoundedCornerShape
import com.mochyy.mochymusic.ui.theme.squarable

internal val PreviewWidth = 133.dp

private val FrameShape by squarable { RoundedCornerShape(topStart = 15.dp, topEnd = 15.dp) }
internal val FrameFill = Color(0xFF2B2B2D)
internal val ArtFill = Brush.verticalGradient(listOf(Color(0xFF636365), Color(0xFF3F3F41)))
internal val Ink = Color.White.copy(alpha = 0.92f)
internal val Bone = Color.White.copy(alpha = 0.2f)
internal val BoneDim = Color.White.copy(alpha = 0.1f)
private val Pill by squarable { RoundedCornerShape(50) }

// the little phone screen peeking up from a preview card's bottom right, sinking into the card at its foot
@Composable
internal fun PreviewFrame(
    modifier: Modifier = Modifier,
    width: Dp = PreviewWidth,
    top: Dp = 23.dp,
    // the whole screen, lifted off the card's foot, for a preview whose point sits at its bottom edge
    floating: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .padding(top = top, end = 18.dp, bottom = if (floating) 18.dp else 0.dp)
            .width(width)
            .fillMaxHeight()
            .clip(if (floating) FloatingFrameShape else FrameShape)
            .background(FrameFill)
            .then(if (floating) Modifier else SinkingFoot),
        content = content,
    )
}

private val FloatingFrameShape by squarable { RoundedCornerShape(15.dp) }

private val SinkingFoot = Modifier.drawWithCache {
    val top = size.height * 0.72f
    val foot = Brush.verticalGradient(0f to Color.Transparent, 1f to LabColors.Card, startY = top, endY = size.height)
    onDrawWithContent {
        drawContent()
        drawRect(foot, topLeft = Offset(0f, top))
    }
}

@Composable
internal fun Bar(width: Dp, height: Dp, color: Color = Ink) {
    Box(Modifier.size(width, height).background(color, Pill))
}
