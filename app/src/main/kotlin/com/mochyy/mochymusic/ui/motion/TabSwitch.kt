package com.mochyy.mochymusic.ui.motion

fun isTabSwitch(from: String?, to: String?, tabs: Set<String>): Boolean =
    from != null && to != null && from != to && from in tabs && to in tabs
