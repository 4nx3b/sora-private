// The Acrylic blur page: Off or Acrylic blur for the app chrome (frosted folded into acrylic), where it applies (bars, mini player, sliders, toggles) and the material's properties, with reset.

package com.mochyy.mochymusic.ui.screens.settings

import com.mochyy.mochymusic.ui.theme.Space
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
import com.mochyy.mochymusic.utils.dataStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.navigation.NavController
import com.mochyy.mochymusic.ui.component.sliderDragScrollLock
import com.mochyy.mochymusic.constants.AcrylicBlurKey
import com.mochyy.mochymusic.constants.GlassAdaptiveLuminanceKey
import com.mochyy.mochymusic.constants.GlassChromaticAberrationKey
import com.mochyy.mochymusic.constants.GlassDepth3DKey
import com.mochyy.mochymusic.constants.GlassEnabledKey
import com.mochyy.mochymusic.constants.GlassMiniPlayerKey
import com.mochyy.mochymusic.constants.GlassNavBarKey
import com.mochyy.mochymusic.constants.GlassPerformanceKey
import com.mochyy.mochymusic.constants.GlassSlidersKey
import com.mochyy.mochymusic.constants.GlassTogglesKey
import com.mochyy.mochymusic.constants.GlassVibrancyKey
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import com.mochyy.mochymusic.ui.component.SwitchPreference
import com.mochyy.mochymusic.ui.component.liquid.GlassValue
import com.mochyy.mochymusic.ui.component.liquid.GlassValues
import com.mochyy.mochymusic.ui.component.liquid.isGlassSupported
import com.mochyy.mochymusic.ui.component.liquid.setGlassMaterial
import com.mochyy.mochymusic.utils.rememberPreference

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
    val blurOff by rememberPreference(com.mochyy.mochymusic.constants.DisableBlurKey, false)
    val frostOn by rememberPreference(com.mochyy.mochymusic.constants.FrostedGlassKey, false)
    // 0 off, 1 acrylic blur, 2 frosted glass (on top of acrylic)
    val material = if (!((acrylic || frosted) && !blurOff)) 0 else if (frostOn) 2 else 1
    SubSettingsScaffold(
        title = "Acrylic blur",
        onBack = { navController.navigateUp() },
        backLabel = "Customisation",
    ) {
        com.mochyy.mochymusic.ui.screens.gesture.PortedPreviewHeader { com.mochyy.mochymusic.ui.screens.gesture.GlassPreview() }
        androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            if (!supported) Text("Blur needs Android 12 or newer.", modifier = Modifier.padding(horizontal = Space.l))
            com.mochyy.mochymusic.ui.screens.muzo.MuzoSegmented(
                options = listOf("Off", "Acrylic blur", "Frosted glass"),
                selected = material,
                onSelect = { picked ->
                    if (supported) when (picked) {
                        2 -> com.mochyy.mochymusic.ui.component.liquid.setFrostedGlass(context, true)
                        else -> com.mochyy.mochymusic.ui.component.liquid.setAcrylicBlur(context, picked == 1)
                    }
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
            com.mochyy.mochymusic.ui.design.SectionHeader(title = "Apply to", start = Space.l, end = Space.l, top = Space.l, bottom = Space.xs)
            BoolRow("Navigation bar", GlassNavBarKey, false, on)
            BoolRow("Miniplayer", GlassMiniPlayerKey, false, on)
            BoolRow("Sliders", GlassSlidersKey, false, on)
            BoolRow("Toggles", GlassTogglesKey, false, on)
            com.mochyy.mochymusic.ui.design.SectionHeader(title = "Acrylic properties", start = Space.l, end = Space.l, top = Space.l, bottom = Space.xs)
            BlurTuning.forEach { (title, value) -> ValueRow(title, value, on) }
            // the acrylic grain: on/off, how strong and how coarse (defaults: the original grain)
            com.mochyy.mochymusic.ui.design.SectionHeader(title = "Grain", start = Space.l, end = Space.l, top = Space.l, bottom = Space.xs)
            val grainOn by rememberPreference(com.mochyy.mochymusic.constants.AcrylicGrainEnabledKey, true)
            BoolRow("Grain", com.mochyy.mochymusic.constants.AcrylicGrainEnabledKey, true, on)
            ValueRow("Grain amount", com.mochyy.mochymusic.ui.component.liquid.GlassValues.GrainAmount, on && grainOn && material != 2)
            ValueRow("Grain size", com.mochyy.mochymusic.ui.component.liquid.GlassValues.GrainSize, on && grainOn && material != 2)
            BoolRow("Backdrop vibrancy", GlassVibrancyKey, true, on)
            BoolRow("Performance mode", GlassPerformanceKey, false, on)
            if (material == 2) {
                com.mochyy.mochymusic.ui.design.SectionHeader(title = "Frosted glass", start = Space.l, end = Space.l, top = Space.l, bottom = Space.xs)
                ValueRow("Frost blur", com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostBlur, on)
                ValueRow("Saturation boost", com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostSaturation, on)
                ValueRow("Brightness", com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostBrightness, on)
                ValueRow("Frost tint", com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostTint, on)
                BoolRow("Light edge", com.mochyy.mochymusic.constants.FrostEdgeEnabledKey, true, on)
                val frostEdgeOn by rememberPreference(com.mochyy.mochymusic.constants.FrostEdgeEnabledKey, true)
                ValueRow("Edge strength", com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostEdge, on && frostEdgeOn)
                BoolRow("Top highlight", com.mochyy.mochymusic.constants.FrostHighlightEnabledKey, true, on)
            }
            androidx.compose.material3.TextButton(
                onClick = {
                    com.mochyy.mochymusic.utils.PreferencesCache.edit(context.applicationContext.dataStore) { prefs ->
                        BlurTuning.forEach { (_, value) -> prefs[value.key] = value.default }
                        prefs[com.mochyy.mochymusic.ui.component.liquid.GlassValues.GrainAmount.key] = com.mochyy.mochymusic.ui.component.liquid.GlassValues.GrainAmount.default
                        prefs[com.mochyy.mochymusic.ui.component.liquid.GlassValues.GrainSize.key] = com.mochyy.mochymusic.ui.component.liquid.GlassValues.GrainSize.default
                        prefs[com.mochyy.mochymusic.constants.AcrylicGrainEnabledKey] = true
                        prefs[com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostBlur.key] = com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostBlur.default
                        prefs[com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostSaturation.key] = com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostSaturation.default
                        prefs[com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostBrightness.key] = com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostBrightness.default
                        prefs[com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostTint.key] = com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostTint.default
                        prefs[com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostEdge.key] = com.mochyy.mochymusic.ui.component.liquid.GlassValues.FrostEdge.default
                        prefs[com.mochyy.mochymusic.constants.FrostEdgeEnabledKey] = true
                        prefs[com.mochyy.mochymusic.constants.FrostHighlightEnabledKey] = true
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
    SwitchPreference(title = { Text(title) }, checked = on, onCheckedChange = setOn, isEnabled = enabled)
}

@Composable
private fun ValueRow(title: String, value: GlassValue, enabled: Boolean) {
    val (v, setV) = rememberPreference(value.key, value.default)
    val live = com.mochyy.mochymusic.ui.component.liquid.GlassLiveValues.dragging
    androidx.compose.runtime.DisposableEffect(value.key) { onDispose { live.remove(value.key) } }
    val shown = (live[value.key] ?: v).coerceIn(value.range)
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(start = Space.xl, end = Space.xl, top = Space.m),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), color = com.mochyy.mochymusic.ui.theme.ActivePalette.current.text.copy(alpha = if (enabled) 1f else 0.38f))
        Text(
            "%.2f".format(java.util.Locale.ROOT, shown),
            color = com.mochyy.mochymusic.ui.theme.ActivePalette.current.muted.copy(alpha = if (enabled) 1f else 0.5f),
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
        )
    }
    run {
        val onChange: (Float) -> Unit = { live[value.key] = it }
        val onFinished = {
            live.remove(value.key)?.let(setV)
            Unit
        }
        val glass = com.mochyy.mochymusic.ui.component.liquid.LocalGlass.current
        if (glass.surface(glass.sliders)) {
            com.mochyy.mochymusic.ui.component.liquid.GlassSlider(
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
