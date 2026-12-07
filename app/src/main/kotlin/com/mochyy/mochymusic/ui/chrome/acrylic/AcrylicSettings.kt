// Acrylic blur's own settings section. Writes only the acrylicChrome* keys; imports nothing from the frosted material.

package com.mochyy.mochymusic.ui.chrome.acrylic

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
fun AcrylicSettings(enabled: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val grainOn by rememberPreference(AcrylicChromeGrainOnKey, true)
    Column(modifier.padding(horizontal = 16.dp)) {
        Text("Acrylic blur", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f), modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
        AcrylicSlider("Blur", AcrylicChromeBlurKey, AcrylicDefaultBlurDp, 0f..AcrylicMaxBlurDp, enabled)
        AcrylicSlider("Tint", AcrylicChromeTintKey, AcrylicDefaultTint, 0.3f..0.95f, enabled)
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Grain", modifier = Modifier.weight(1f))
            Switch(
                checked = grainOn,
                enabled = enabled,
                onCheckedChange = { on -> PreferencesCache.edit(context.applicationContext.dataStore) { it[AcrylicChromeGrainOnKey] = on } },
            )
        }
        AcrylicSlider("Grain amount", AcrylicChromeGrainKey, AcrylicDefaultGrain, 0f..0.36f, enabled && grainOn)
        TextButton(
            enabled = enabled,
            modifier = Modifier.heightIn(min = 44.dp),
            onClick = {
                PreferencesCache.edit(context.applicationContext.dataStore) {
                    it[AcrylicChromeBlurKey] = AcrylicDefaultBlurDp
                    it[AcrylicChromeTintKey] = AcrylicDefaultTint
                    it[AcrylicChromeGrainKey] = AcrylicDefaultGrain
                    it[AcrylicChromeGrainOnKey] = true
                }
            },
        ) { Text("Reset to default") }
    }
}

// follows the finger locally and writes once on release, so a drag makes no disk writes
@Composable
private fun AcrylicSlider(title: String, key: Preferences.Key<Float>, default: Float, range: ClosedFloatingPointRange<Float>, enabled: Boolean) {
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
