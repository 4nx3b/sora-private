package com.mochyy.mochymusic.ui.chrome.frosted

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import com.mochyy.mochymusic.utils.rememberPreference

// frosted's own settings; defaults from the frosted-glass themes (blur 18px, saturate 1.2), the tint raised to
// 0.35 so nav labels stay readable on light content
val FrostedChromeBlurKey = floatPreferencesKey("frostedChromeBlur")
val FrostedChromeSaturationKey = floatPreferencesKey("frostedChromeSaturation")
val FrostedChromeBrightnessKey = floatPreferencesKey("frostedChromeBrightness")
val FrostedChromeTintKey = floatPreferencesKey("frostedChromeTint")
val FrostedChromeEdgeKey = floatPreferencesKey("frostedChromeEdge")
val FrostedChromeEdgeOnKey = booleanPreferencesKey("frostedChromeEdgeOn")

const val FrostedDefaultBlurDp = 18f
const val FrostedDefaultSaturation = 1.2f
const val FrostedDefaultBrightness = 0.02f
const val FrostedDefaultTint = 0.35f
const val FrostedDefaultEdge = 0.18f

@Composable
fun rememberFrostedSpec(): FrostedSpec {
    val blur by rememberPreference(FrostedChromeBlurKey, FrostedDefaultBlurDp)
    val saturation by rememberPreference(FrostedChromeSaturationKey, FrostedDefaultSaturation)
    val brightness by rememberPreference(FrostedChromeBrightnessKey, FrostedDefaultBrightness)
    val tint by rememberPreference(FrostedChromeTintKey, FrostedDefaultTint)
    val edge by rememberPreference(FrostedChromeEdgeKey, FrostedDefaultEdge)
    val edgeOn by rememberPreference(FrostedChromeEdgeOnKey, true)
    return FrostedSpec(blur, saturation, brightness, tint, if (edgeOn) edge else 0f)
}
