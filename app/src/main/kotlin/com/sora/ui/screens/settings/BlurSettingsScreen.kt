// The Blur customisation page (formerly Acrylic blur): its own blur preview, Element blur, Off or Acrylic blur for the app chrome (frosted folded into acrylic), where it applies (bars, mini player, sliders, toggles) and the material's properties, with reset.

package com.sora.ui.screens.settings

import com.sora.ui.theme.Space
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.sora.utils.dataStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.navigation.NavController
import com.sora.ui.component.sliderDragScrollLock
import com.sora.constants.AcrylicBlurKey
import com.sora.constants.GlassAdaptiveLuminanceKey
import com.sora.constants.GlassChromaticAberrationKey
import com.sora.constants.GlassDepth3DKey
import com.sora.constants.GlassEnabledKey
import com.sora.constants.GlassMiniPlayerKey
import com.sora.constants.GlassNavBarKey
import com.sora.constants.GlassPerformanceKey
import com.sora.constants.GlassSlidersKey
import com.sora.constants.GlassTogglesKey
import com.sora.constants.GlassVibrancyKey
import com.sora.ui.component.liquid.GlassValue
import com.sora.ui.component.liquid.GlassValues
import com.sora.ui.component.liquid.isGlassSupported
import com.sora.ui.component.liquid.setGlassMaterial
import com.sora.utils.rememberPreference

const val GlassSettingsRoute = "customisation_settings/blur"

private val BlurTuning = listOf(
    "Blur radius" to GlassValues.BlurRadius,
    "Tint opacity" to GlassValues.TintOpacity,
    "Saturation" to GlassValues.Saturation,
    "Clarity" to GlassValues.Clarity,
    "Shadow depth" to GlassValues.ShadowDepth,
    "Corner radius" to GlassValues.CornerRadius,
    "Quality" to GlassValues.Quality,
)

@Composable
fun GlassSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val frosted by rememberPreference(GlassEnabledKey, false)
    val acrylic by rememberPreference(AcrylicBlurKey, false)
    val supported = isGlassSupported()
    // one Acrylic blur setting: frosted folded into acrylic (see setAcrylicBlur / migrateAcrylicBlur)
    val blurOff by rememberPreference(com.sora.constants.DisableBlurKey, false)
    val frostOn by rememberPreference(com.sora.constants.FrostedGlassKey, false)
    // 0 off, 1 acrylic blur, 2 frosted glass (on top of acrylic)
    val material = if (!((acrylic || frosted) && !blurOff)) 0 else if (frostOn) 2 else 1
    com.sora.ui.screens.settings.muzostyle.MuzoSettingsPage(
        title = androidx.compose.ui.res.stringResource(com.sora.R.string.customise_liquid_glass),
        onBack = { navController.navigateUp() },
        backLabel = "Customisation",
    ) {
        BlurMaterialPreview(Modifier.padding(vertical = Space.s))
        androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            // Element blur moved here from Customisation: blur on lyric lines, the cover zoom, titles, menus, page swipes
            BoolRow(androidx.compose.ui.res.stringResource(com.sora.R.string.customise_element_blur), com.sora.constants.ElementBlurKey, true, true)
            if (!supported) Text("Blur needs Android 12 or newer.", modifier = Modifier.padding(horizontal = Space.l))
            com.sora.ui.screens.settings.mornye.MornyeSegmentedControl(
                labels = listOf("Off", "Acrylic blur", "Frosted glass"),
                selectedIndex = material,
                onSelect = { picked ->
                    // one edit writes the material and the matching switches (see setChromeMaterial)
                    if (supported) com.sora.ui.chrome.setChromeMaterial(
                        context,
                        when (picked) {
                            1 -> com.sora.ui.chrome.ChromeMaterial.ACRYLIC
                            2 -> com.sora.ui.chrome.ChromeMaterial.FROSTED
                            else -> com.sora.ui.chrome.ChromeMaterial.OFF
                        },
                    )
                },
                modifier = Modifier.padding(horizontal = Space.l, vertical = Space.s),
            )
            Text(
                when (material) {
                    1 -> "Acrylic blur: a dark tint with a fine grain over the blur."
                    2 -> "Frosted glass: a bright, saturated blur with a light edge and a soft top highlight."
                    else -> "No blur behind the bars and pills."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Space.l),
            )
            val on = supported && material != 0
            // only the chosen material's own section
            if (material == 1) com.sora.ui.chrome.acrylic.AcrylicSettings(on)
            if (material == 2) com.sora.ui.chrome.frosted.FrostedSettings(on)
            com.sora.ui.design.SectionHeader(title = "Apply to", start = Space.l, end = Space.l, top = Space.l, bottom = Space.xs)
            BoolRow("Navigation bar", GlassNavBarKey, false, on)
            BoolRow("Miniplayer", GlassMiniPlayerKey, false, on)
            BoolRow("Sliders", GlassSlidersKey, false, on)
            BoolRow("Toggles", GlassTogglesKey, false, on)
            // the old acrylic controls write keys the new materials don't read: shown only when neither new material is picked
            val newMaterial = material == 1 || material == 2
            if (!newMaterial) {
                com.sora.ui.design.SectionHeader(title = "Acrylic properties", start = Space.l, end = Space.l, top = Space.l, bottom = Space.xs)
                BlurTuning.forEach { (title, value) -> ValueRow(title, value, on) }
                com.sora.ui.design.SectionHeader(title = "Grain", start = Space.l, end = Space.l, top = Space.l, bottom = Space.xs)
                val grainOn by rememberPreference(com.sora.constants.AcrylicGrainEnabledKey, true)
                BoolRow("Grain", com.sora.constants.AcrylicGrainEnabledKey, true, on)
                ValueRow("Grain amount", com.sora.ui.component.liquid.GlassValues.GrainAmount, on && grainOn)
                ValueRow("Grain size", com.sora.ui.component.liquid.GlassValues.GrainSize, on && grainOn)
            }
            BoolRow("Backdrop vibrancy", GlassVibrancyKey, true, on)
            BoolRow("Performance mode", GlassPerformanceKey, false, on)
            // the old keys' reset; each new material section has its own Reset to default
            if (!newMaterial) androidx.compose.material3.TextButton(
                onClick = {
                    com.sora.utils.PreferencesCache.edit(context.applicationContext.dataStore) { prefs ->
                        BlurTuning.forEach { (_, value) -> prefs[value.key] = value.default }
                        prefs[com.sora.ui.component.liquid.GlassValues.GrainAmount.key] = com.sora.ui.component.liquid.GlassValues.GrainAmount.default
                        prefs[com.sora.ui.component.liquid.GlassValues.GrainSize.key] = com.sora.ui.component.liquid.GlassValues.GrainSize.default
                        prefs[com.sora.constants.AcrylicGrainEnabledKey] = true
                        prefs[com.sora.ui.component.liquid.GlassValues.FrostBlur.key] = com.sora.ui.component.liquid.GlassValues.FrostBlur.default
                        prefs[com.sora.ui.component.liquid.GlassValues.FrostSaturation.key] = com.sora.ui.component.liquid.GlassValues.FrostSaturation.default
                        prefs[com.sora.ui.component.liquid.GlassValues.FrostBrightness.key] = com.sora.ui.component.liquid.GlassValues.FrostBrightness.default
                        prefs[com.sora.ui.component.liquid.GlassValues.FrostTint.key] = com.sora.ui.component.liquid.GlassValues.FrostTint.default
                        prefs[com.sora.ui.component.liquid.GlassValues.FrostEdge.key] = com.sora.ui.component.liquid.GlassValues.FrostEdge.default
                        prefs[com.sora.constants.FrostEdgeEnabledKey] = true
                        prefs[com.sora.constants.FrostHighlightEnabledKey] = true
                    }
                },
                enabled = on,
                modifier = Modifier.padding(horizontal = Space.s),
            ) { Text("Reset properties") }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun BoolRow(title: String, key: Preferences.Key<Boolean>, default: Boolean, enabled: Boolean) {
    val (on, setOn) = rememberPreference(key, default)
    com.sora.ui.screens.settings.muzostyle.MuzoSwitchRow(title = title, checked = on, onCheckedChange = setOn, enabled = enabled)
}

@Composable
private fun ValueRow(title: String, value: GlassValue, enabled: Boolean) {
    val (v, setV) = rememberPreference(value.key, value.default)
    val live = com.sora.ui.component.liquid.GlassLiveValues.dragging
    androidx.compose.runtime.DisposableEffect(value.key) { onDispose { live.remove(value.key) } }
    val shown = (live[value.key] ?: v).coerceIn(value.range)
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(start = Space.xl, end = Space.xl, top = Space.m),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), color = com.sora.ui.theme.ActivePalette.current.text.copy(alpha = if (enabled) 1f else 0.38f))
        Text(
            "%.2f".format(java.util.Locale.ROOT, shown),
            color = com.sora.ui.theme.ActivePalette.current.muted.copy(alpha = if (enabled) 1f else 0.5f),
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
        )
    }
    run {
        val onChange: (Float) -> Unit = { live[value.key] = it }
        val onFinished = {
            live.remove(value.key)?.let(setV)
            Unit
        }
        val glass = com.sora.ui.component.liquid.LocalGlass.current
        if (glass.surface(glass.sliders)) {
            com.sora.ui.component.liquid.GlassSlider(
                value = shown,
                onValueChange = onChange,
                valueRange = value.range,
                enabled = enabled,
                onValueChangeFinished = onFinished,
                modifier = Modifier
                    .padding(horizontal = Space.xl)
                    .sliderDragScrollLock(),
            )
        } else {
            Slider(
                value = shown,
                onValueChange = onChange,
                onValueChangeFinished = onFinished,
                valueRange = value.range,
                enabled = enabled,
                modifier = Modifier
                    .padding(horizontal = Space.xl)
                    .sliderDragScrollLock(),
            )
        }
    }
}
