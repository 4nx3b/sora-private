// MuzoTheme.kt
// MuzoSettingsTokens were sampled from screenshots taken on the pure-black dark theme. Shared settings components use
// them only while the active palette is that dark; on every other palette they keep the palette's own colours, so
// light and tinted themes keep their contrast.

package com.mochyy.mochymusic.ui.screens.settings.muzostyle

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** true while the app's page surface is (near) black, the look the Muzo screenshots were measured in */
@Composable
internal fun muzoDark(): Boolean = com.mochyy.mochymusic.ui.theme.ActivePalette.current.page.luminance() < 0.05f

/** the measured Muzo colour on a dark palette, otherwise the palette's own colour */
@Composable
internal fun muzoOr(muzo: Color, palette: Color): Color = if (muzoDark()) muzo else palette
