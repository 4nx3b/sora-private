// MornyeIcon.kt
// One Cupertino glyph drawn the way Flutter's Icon draws it (a RichText of the glyph at the
// requested size, in the em box, centred): the glyphs and their code points come from
// Mornye's own icon mapping (lib/theme/mornye_icons.dart + cupertino_icons), the face is the
// bundled res/font/mornye_cupertino_icons.ttf.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp

/**
 * One Cupertino glyph at [size], tinted [tint]: the way Mornye draws its icons — the glyph in the
 * icon font's em box, centred in a [size]-square slot (Flutter's Icon).
 */
@Composable
fun MornyeIcon(
    glyph: String,
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    weight: FontWeight = FontWeight.Normal,
) {
    Box(
        modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription ?: "" },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.text.BasicText(
            text = glyph,
            style = TextStyle(
                fontFamily = MornyeIconFont,
                fontSize = size.value.sp,
                fontWeight = weight,
                color = tint,
                textAlign = TextAlign.Center,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = null,
            ),
            maxLines = 1,
        )
    }
}
