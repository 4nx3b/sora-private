package com.mochyy.mochymusic.ui.player

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf

private val NeverMoving: State<Boolean> = mutableStateOf(false)

/**
 * Whether the lyrics page is still moving into place (a player's open transition). A State, so every read
 * is observed: while it reads true the Accompanist position ticker requests no frames, and it restarts
 * the moment it reads false. Defaults to never moving, so a screen that doesn't provide it keeps ticking.
 */
val LocalLyricsPageMoving = staticCompositionLocalOf<State<Boolean>> { NeverMoving }
