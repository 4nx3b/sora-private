package com.mochyy.mochymusic.ui.design

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One size system for covers, avatars and previews, so every list and grid reads as one product. */
object CoverSize {
    val Xs = 40.dp
    val S = 56.dp
    val M = 72.dp
    val L = 120.dp
    val Xl = 160.dp
    val Hero = 240.dp

    /** 16:9, for video previews at the same widths. */
    const val VideoAspect = 16f / 9f

    /** Square music cover, its corner growing with its size. */
    fun musicShape(size: Dp): Shape = RoundedCornerShape(
        when {
            size <= Xs -> 4.dp
            size <= M -> 8.dp
            size <= L -> 12.dp
            else -> 16.dp
        }
    )

    /** People and artists are round. */
    val personShape: Shape = CircleShape
}
