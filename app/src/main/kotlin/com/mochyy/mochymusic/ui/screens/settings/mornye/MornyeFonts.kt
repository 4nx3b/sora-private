// MornyeFonts.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// Fonts bundled from Mornye: assets/fonts/InterVariable.ttf and GoogleSansFlex.ttf (SIL OFL 1.1),
// third_party/mornye_symbols/fonts/MornyeSymbolsRounded.ttf (Apache-2.0). Licences in assets/licenses/.
// lib/theme/mornye_theme.dart: text and display styles use 'Inter' on non-Apple platforms unless the system font is chosen.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.mochyy.mochymusic.R

internal object MornyeFonts {
    /** Mornye's text family on Android */
    val Inter = FontFamily(Font(R.font.inter_variable))

    /** Mornye's bundled display family (pubspec.yaml: family Google Sans Flex) */
    val GoogleSansFlex = FontFamily(Font(R.font.google_sans_flex))

    /** Mornye's icon font, a Material Symbols Rounded subset */
    val Symbols = FontFamily(Font(R.font.mornye_symbols_rounded))
}
