package com.mochyy.mochymusic.ui.utils

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import kotlin.math.abs

suspend fun LazyListState.jumpTo(index: Int, animate: Boolean = AppMotion.enabled) {
    if (!animate) return scrollToItem(index)
    val distance = index - firstVisibleItemIndex
    if (abs(distance) > 30) scrollToItem(if (distance > 0) index - 10 else index + 10)
    animateScrollToItem(index)
}

suspend fun LazyGridState.jumpTo(index: Int, animate: Boolean = AppMotion.enabled) {
    if (!animate) return scrollToItem(index)
    val distance = index - firstVisibleItemIndex
    if (abs(distance) > 30) scrollToItem(if (distance > 0) index - 10 else index + 10)
    animateScrollToItem(index)
}

suspend fun ScrollState.jumpTo(value: Int, animate: Boolean = AppMotion.enabled) {
    if (animate) animateScrollTo(value) else scrollTo(value)
}
