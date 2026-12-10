// MornyeIcons.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// Codepoints from third_party/mornye_symbols/lib/symbols.dart (font family 'MornyeSymbolsRounded',
// a Material Symbols Rounded subset, Apache-2.0). Drawn as text in MornyeFonts.Symbols.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal object MornyeIcons {
    const val ArrowBack = 0xe5c4 // symbols.dart line 19, matchTextDirection
    const val CheckCircle = 0xf0be // line 45
    const val Check = 0xe668 // line 46
    const val ChevronLeft = 0xe5cb // line 48, matchTextDirection
    const val ChevronRight = 0xe5cc // line 49, matchTextDirection
    const val ExpandMore = 0xe5cf // line 91
    const val MusicNote = 0xe405 // line 154
    const val Palette = 0xe40a // line 162
}

/** one Mornye Symbols glyph at [size] (Flutter Icon size: the glyph box is size x size) */
@Composable
internal fun MornyeIcon(
    codepoint: Int,
    tint: Color,
    size: Dp = 24.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val fontSize = with(density) { size.toSp() }
    Text(
        text = String(Character.toChars(codepoint)),
        color = tint,
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = MornyeFonts.Symbols, fontSize = fontSize, lineHeight = fontSize),
        modifier = modifier
            .size(size)
            .clearAndSetSemantics { if (contentDescription != null) this.contentDescription = contentDescription },
    )
}
