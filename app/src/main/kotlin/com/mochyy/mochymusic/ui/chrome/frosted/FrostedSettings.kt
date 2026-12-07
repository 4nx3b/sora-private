// Frosted glass's own settings section. Writes only the frostedChrome* keys; imports nothing from the acrylic material.

package com.mochyy.mochymusic.ui.chrome.frosted

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import com.mochyy.mochymusic.utils.PreferencesCache
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.utils.rememberPreference

@Composable
fun FrostedSettings(enabled: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val edgeOn by rememberPreference(FrostedChromeEdgeOnKey, true)
    Column(modifier.padding(horizontal = 16.dp)) {
        Text("Frosted glass", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f), modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
        FrostedSlider("Blur", FrostedChromeBlurKey, FrostedDefaultBlurDp, 0f..48f, enabled)
        FrostedSlider("Saturation", FrostedChromeSaturationKey, FrostedDefaultSaturation, 1f..2f, enabled)
        FrostedSlider("Brightness", FrostedChromeBrightnessKey, FrostedDefaultBrightness, -0.1f..0.2f, enabled)
        // floor 0.08 so nav labels keep their contrast on light content
        FrostedSlider("Tint opacity", FrostedChromeTintKey, FrostedDefaultTint, 0.08f..0.6f, enabled)
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Light edge", modifier = Modifier.weight(1f))
            Switch(
                checked = edgeOn,
                enabled = enabled,
                onCheckedChange = { on -> PreferencesCache.edit(context.applicationContext.dataStore) { it[FrostedChromeEdgeOnKey] = on } },
            )
        }
        FrostedSlider("Edge strength", FrostedChromeEdgeKey, FrostedDefaultEdge, 0f..0.5f, enabled && edgeOn)
        TextButton(
            enabled = enabled,
            modifier = Modifier.heightIn(min = 44.dp),
            onClick = {
                PreferencesCache.edit(context.applicationContext.dataStore) {
                    it[FrostedChromeBlurKey] = FrostedDefaultBlurDp
                    it[FrostedChromeSaturationKey] = FrostedDefaultSaturation
                    it[FrostedChromeBrightnessKey] = FrostedDefaultBrightness
                    it[FrostedChromeTintKey] = FrostedDefaultTint
                    it[FrostedChromeEdgeKey] = FrostedDefaultEdge
                    it[FrostedChromeEdgeOnKey] = true
                }
            },
        ) { Text("Reset to default") }
    }
}

// follows the finger locally and writes once on release, so a drag makes no disk writes
@Composable
private fun FrostedSlider(title: String, key: Preferences.Key<Float>, default: Float, range: ClosedFloatingPointRange<Float>, enabled: Boolean) {
    val context = LocalContext.current
    val stored by rememberPreference(key, default)
    var draft by remember(stored) { mutableFloatStateOf(stored.coerceIn(range)) }
    Column(Modifier.fillMaxWidth().heightIn(min = 44.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = draft,
            onValueChange = { draft = it },
            onValueChangeFinished = { PreferencesCache.edit(context.applicationContext.dataStore) { it[key] = draft } },
            valueRange = range,
            enabled = enabled,
        )
    }
}
