package com.mochyy.mochymusic.ui.chrome.acrylic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import com.mochyy.mochymusic.utils.rememberPreference

// acrylic's own settings; the defaults equal the old acrylic look, so nobody's bars change on update
val AcrylicChromeBlurKey = floatPreferencesKey("acrylicChromeBlur")
val AcrylicChromeTintKey = floatPreferencesKey("acrylicChromeTint")
val AcrylicChromeGrainKey = floatPreferencesKey("acrylicChromeGrain")
val AcrylicChromeGrainOnKey = booleanPreferencesKey("acrylicChromeGrainOn")

// no grain size: Haze's noiseFactor sets the grain's strength only and exposes no noise scale, so the size control was dropped
const val AcrylicDefaultBlurDp = 32f
const val AcrylicMaxBlurDp = 64f
const val AcrylicDefaultTint = 0.72f
const val AcrylicDefaultGrain = 0.12f

@Composable
fun rememberAcrylicSpec(): AcrylicSpec {
    val blur by rememberPreference(AcrylicChromeBlurKey, AcrylicDefaultBlurDp)
    val tint by rememberPreference(AcrylicChromeTintKey, AcrylicDefaultTint)
    val grain by rememberPreference(AcrylicChromeGrainKey, AcrylicDefaultGrain)
    val grainOn by rememberPreference(AcrylicChromeGrainOnKey, true)
    return AcrylicSpec(blur.coerceIn(0f, AcrylicMaxBlurDp), tint, if (grainOn) grain else 0f)
}
