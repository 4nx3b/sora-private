package com.mochyy.mochymusic.ui.screens.settings.sora

const val TileHeightFullDp = 64
const val TileHeightHalfDp = 76
const val TileGapDp = 8
const val SectionGapDp = 20
const val RowVerticalPaddingDp = 10

data class TileMetrics(val minHeightDp: Int, val gapDp: Int)

fun tileMetrics(half: Boolean): TileMetrics =
    TileMetrics(minHeightDp = if (half) TileHeightHalfDp else TileHeightFullDp, gapDp = TileGapDp)
