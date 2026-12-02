package com.mochyy.mochymusic.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class AppPalette(
    val surface: Color,
    val raised: Color,
    val field: Color,
    val text: Color,
    val muted: Color,
    val divider: Color,
    val track: Color,
    val selected: Color,
    val page: Color = Color.Black,
)

fun softOr(default: Color, soft: Color): Color =
    if (ActivePalette.current === AppPalettes.SoftDark) soft else default

object AppPalettes {
    val Dark = AppPalette(
        surface = Color(0xFF1C1C1E),
        raised = Color(0xFF3A3A3C),
        field = Color(0xFF1F1F21),
        text = Color.White,
        muted = Color(0xFFA1A1A6),
        divider = Color(0xFF38383A),
        track = Color(0xFF48484A),
        selected = Color(0xFF636366),
    )
    val PureBlack = AppPalette(
        surface = Color(0xFF000000),
        raised = Color(0xFF1E1E20),
        field = Color(0xFF121212),
        text = Color.White,
        muted = Color(0xFFA1A1A6),
        divider = Color(0xFF2A2A2C),
        track = Color(0xFF3A3A3C),
        selected = Color(0xFF4A4A4C),
    )
    val SoftDark = AppPalette(
        surface = Color(0xFF131417),
        raised = Color(0xFF262930),
        field = Color(0xFF1C1E22),
        text = Color(0xFFE9E7E4),
        muted = Color(0xFFA4A7AE),
        divider = Color(0xFF3A3E46),
        track = Color(0xFF4A4E57),
        selected = Color(0xFF5A5F69),
        page = Color(0xFF131417),
    )
}

object ActivePalette {
    var current by mutableStateOf(AppPalettes.Dark)
}
