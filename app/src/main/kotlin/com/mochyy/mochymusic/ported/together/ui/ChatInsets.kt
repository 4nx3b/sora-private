package com.mochyy.mochymusic.ported.together.ui

internal fun chatBottomInset(imePx: Int, playerAwarePx: Int): Int = maxOf(imePx, playerAwarePx, 0)

internal fun chatHidesNavBar(route: String?, hidePreference: Boolean, wideLayout: Boolean): Boolean =
    hidePreference && !wideLayout && route == "listen_together_chat"
