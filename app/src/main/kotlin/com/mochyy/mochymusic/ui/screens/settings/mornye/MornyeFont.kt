// MornyeFont.kt
// The Inter face the Mornye style draws all its settings text in, ported one to one from
// https://github.com/mornyeapp/Mornye (assets/fonts/InterVariable.ttf, registered as the family
// "Inter" and set as the Mornye theme's text in lib/theme/mornye_theme.dart: on Android Mornye
// runs Inter everywhere unless the person imports a font of their own). The variable ttf carries
// the full wght axis, so one file serves every weight the kit asks for.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.mochyy.mochymusic.R

/** The bundled Inter variable face (Mornye's "Inter"). */
val MornyeFontFamily: FontFamily = FontFamily(
    Font(R.font.mornye_inter, weight = FontWeight.Normal),
    Font(R.font.mornye_inter, weight = FontWeight.W400),
    Font(R.font.mornye_inter, weight = FontWeight.W500),
    Font(R.font.mornye_inter, weight = FontWeight.W600),
    Font(R.font.mornye_inter, weight = FontWeight.Bold),
    Font(R.font.mornye_inter, weight = FontWeight.W700),
)
