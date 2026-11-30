package com.mochyy.mochymusic.utils

enum class TrimAction { None, HalveImages, ClearAll }

fun trimActionFor(level: Int): TrimAction = when {
    level >= 60 -> TrimAction.ClearAll
    level >= 10 -> TrimAction.HalveImages
    else -> TrimAction.None
}

internal fun applyTrim(action: TrimAction, trimToHalf: () -> Unit, clear: () -> Unit) {
    when (action) {
        TrimAction.None -> Unit
        TrimAction.HalveImages -> trimToHalf()
        TrimAction.ClearAll -> clear()
    }
}
