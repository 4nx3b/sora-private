// MornyeIcon.kt
// One Cupertino glyph drawn the way Flutter's Icon draws it: a single character of the icon face
// (res/font/mornye_cupertino_icons.ttf, the set Mornye's lib/theme/mornye_icons.dart mornyeIconFor
// maps to), at the requested size, in its em box (line height = size, no font padding), centred in
// the slot. Android's own font engine renders it; the earlier hand-written glyf reader left every
// icon blank whenever one parsing step failed.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.mochyy.mochymusic.R

internal val MornyeIconFamily = FontFamily(Font(R.font.mornye_cupertino_icons))

/**
 * One Cupertino glyph at [size], tinted [tint]. The size goes from dp to sp through the density, so
 * the glyph keeps its slot at any system font scale. Decorative when [contentDescription] is null.
 */
@Composable
fun MornyeIcon(
    glyph: String,
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Box(
        modifier
            .size(size)
            .clearAndSetSemantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = tint,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = MornyeIconFamily,
                fontSize = fontSize,
                lineHeight = fontSize,
                textAlign = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            ),
        )
    }
}
