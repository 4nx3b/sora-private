// Neiro's liquid glass settings, read from sora's DataStore instead of Neiro's AppSettings flows. Everything defaults to off:
// a surface only turns glassy when its own switch and one of the two materials (liquid glass or acrylic) are on.

package com.mochyy.mochymusic.ui.component.liquid

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.core.Preferences
import com.mochyy.mochymusic.constants.AcrylicBlurKey
import com.mochyy.mochymusic.constants.AnimationSpeedKey
import com.mochyy.mochymusic.constants.DisableBlurKey
import com.mochyy.mochymusic.constants.GlassAdaptiveLuminanceKey
import com.mochyy.mochymusic.constants.GlassBlurRadiusEnabledKey
import com.mochyy.mochymusic.constants.GlassBlurRadiusKey
import com.mochyy.mochymusic.constants.GlassChromaticAberrationKey
import com.mochyy.mochymusic.constants.GlassChromaticAmountEnabledKey
import com.mochyy.mochymusic.constants.GlassChromaticAmountKey
import com.mochyy.mochymusic.constants.GlassClarityEnabledKey
import com.mochyy.mochymusic.constants.GlassClarityKey
import com.mochyy.mochymusic.constants.GlassCornerRadiusEnabledKey
import com.mochyy.mochymusic.constants.GlassCornerRadiusKey
import com.mochyy.mochymusic.constants.GlassDepth3DKey
import com.mochyy.mochymusic.constants.GlassEnabledKey
import com.mochyy.mochymusic.constants.GlassIntensityEnabledKey
import com.mochyy.mochymusic.constants.GlassIntensityKey
import com.mochyy.mochymusic.constants.GlassMiniPlayerKey
import com.mochyy.mochymusic.constants.GlassNavBarKey
import com.mochyy.mochymusic.constants.GlassPerformanceKey
import com.mochyy.mochymusic.constants.GlassQualityEnabledKey
import com.mochyy.mochymusic.constants.GlassQualityKey
import com.mochyy.mochymusic.constants.GlassRainbowEnabledKey
import com.mochyy.mochymusic.constants.GlassRainbowKey
import com.mochyy.mochymusic.constants.GlassRefractionAmountEnabledKey
import com.mochyy.mochymusic.constants.GlassRefractionAmountKey
import com.mochyy.mochymusic.constants.GlassRefractionHeightEnabledKey
import com.mochyy.mochymusic.constants.GlassRefractionHeightKey
import com.mochyy.mochymusic.constants.GlassRefractionWidthEnabledKey
import com.mochyy.mochymusic.constants.GlassRefractionWidthKey
import com.mochyy.mochymusic.constants.GlassRimEnabledKey
import com.mochyy.mochymusic.constants.GlassRimKey
import com.mochyy.mochymusic.constants.GlassSaturationEnabledKey
import com.mochyy.mochymusic.constants.GlassSaturationKey
import com.mochyy.mochymusic.constants.GlassShadowDepthEnabledKey
import com.mochyy.mochymusic.constants.GlassShadowDepthKey
import com.mochyy.mochymusic.constants.GlassSlidersKey
import com.mochyy.mochymusic.constants.GlassTintOpacityEnabledKey
import com.mochyy.mochymusic.constants.GlassTintOpacityKey
import com.mochyy.mochymusic.constants.GlassTogglesKey
import com.mochyy.mochymusic.constants.GlassVibrancyKey
import com.mochyy.mochymusic.utils.PreferencesCache
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference

enum class GlassIntensity { SUBTLE, STANDARD, VIVID }

/** One tuning value: its key, the switch that lets it count, Neiro's default and its range. */
class GlassValue(
    val key: Preferences.Key<Float>,
    val enabledKey: Preferences.Key<Boolean>,
    val default: Float,
    val range: ClosedFloatingPointRange<Float>,
)

object GlassValues {
    val RefractionHeight = GlassValue(GlassRefractionHeightKey, GlassRefractionHeightEnabledKey, 0.30f, 0f..1f)
    val RefractionAmount = GlassValue(GlassRefractionAmountKey, GlassRefractionAmountEnabledKey, 0.75f, 0f..1f)
    val RefractionWidth = GlassValue(GlassRefractionWidthKey, GlassRefractionWidthEnabledKey, GlassUpstream.REFRACTION_WIDTH_DEFAULT, 0f..1f)
    // up to 2x the old strongest blur; the default (0.65) is unchanged
    val BlurRadius = GlassValue(GlassBlurRadiusKey, GlassBlurRadiusEnabledKey, 0.65f, 0f..2f)
    val TintOpacity = GlassValue(GlassTintOpacityKey, GlassTintOpacityEnabledKey, 1.40f, 0f..2f)
    val ShadowDepth = GlassValue(GlassShadowDepthKey, GlassShadowDepthEnabledKey, 0.45f, 0f..1f)
    val CornerRadius = GlassValue(GlassCornerRadiusKey, GlassCornerRadiusEnabledKey, GlassUpstream.CORNER_RADIUS_DEFAULT, 0f..1f)
    val ChromaticAmount = GlassValue(GlassChromaticAmountKey, GlassChromaticAmountEnabledKey, GlassUpstream.CHROMATIC_AMOUNT_DEFAULT, 0f..1f)
    val Clarity = GlassValue(GlassClarityKey, GlassClarityEnabledKey, GlassUpstream.CLARITY_DEFAULT, 0f..1f)
    val Saturation = GlassValue(GlassSaturationKey, GlassSaturationEnabledKey, GlassUpstream.SATURATION_DEFAULT, 0f..2f)
    val Rainbow = GlassValue(GlassRainbowKey, GlassRainbowEnabledKey, GlassUpstream.RAINBOW_DEFAULT, 0f..1f)
    val Rim = GlassValue(GlassRimKey, GlassRimEnabledKey, GlassUpstream.RIM_DEFAULT, 0f..1f)
    val Quality = GlassValue(GlassQualityKey, GlassQualityEnabledKey, GlassUpstream.QUALITY_DEFAULT, 0.2f..1f)
    // acrylic grain: the defaults are the original fixed grain (ACRYLIC_NOISE at its original size)
    val GrainAmount = GlassValue(com.mochyy.mochymusic.constants.GlassGrainAmountKey, com.mochyy.mochymusic.constants.GlassGrainAmountEnabledKey, ACRYLIC_NOISE, 0f..(ACRYLIC_NOISE * 3f))
    val GrainSize = GlassValue(com.mochyy.mochymusic.constants.GlassGrainSizeKey, com.mochyy.mochymusic.constants.GlassGrainSizeEnabledKey, 1f, 0.5f..3f)
    // frosted glass: blur(18px) saturate(1.2) and the bars' 10% tint from Wessam Lauf's frosted glass themes (MIT)
    val FrostBlur = GlassValue(com.mochyy.mochymusic.constants.FrostBlurKey, com.mochyy.mochymusic.constants.FrostBlurValueEnabledKey, 18f, 4f..48f)
    val FrostSaturation = GlassValue(com.mochyy.mochymusic.constants.FrostSaturationKey, com.mochyy.mochymusic.constants.FrostSaturationValueEnabledKey, 1.2f, 0.5f..2f)
    val FrostBrightness = GlassValue(com.mochyy.mochymusic.constants.FrostBrightnessKey, com.mochyy.mochymusic.constants.FrostBrightnessValueEnabledKey, 0.02f, -0.1f..0.2f)
    val FrostTint = GlassValue(com.mochyy.mochymusic.constants.FrostTintKey, com.mochyy.mochymusic.constants.FrostTintValueEnabledKey, 0.10f, 0.08f..0.35f)
    val FrostEdge = GlassValue(com.mochyy.mochymusic.constants.FrostEdgeKey, com.mochyy.mochymusic.constants.FrostEdgeValueEnabledKey, 0.25f, 0.05f..0.5f)
}

/** frosted glass, drawn by the acrylic path in place of its tint and grain (after wessamlauf/homeassistant-frosted-glass-themes, MIT) */
@Immutable
data class FrostSpec(
    val blurDp: Float = 18f,
    val saturation: Float = 1.2f,
    val brightness: Float = 0.02f,
    val tint: Float = 0.10f,
    val edge: Float = 0.25f,
    val highlight: Boolean = true,
)

@Immutable
data class GlassConfig(
    val enabled: Boolean = false,
    val acrylic: Boolean = false,
    val navBar: Boolean = false,
    val miniPlayer: Boolean = false,
    val sliders: Boolean = false,
    val toggles: Boolean = false,
    val performance: Boolean = false,
    val reduceBlur: Boolean = false,
    val reduceMotion: Boolean = false,
    val tuning: GlassTuning = GlassTuning(),
    // frosted glass on top of acrylic; null = plain acrylic
    val frost: FrostSpec? = null,
) {
    fun surface(on: Boolean): Boolean = on && (enabled || acrylic) && isGlassSupported()

    val anySurface: Boolean get() = surface(navBar) || surface(miniPlayer) || surface(sliders) || surface(toggles)
}

val LocalGlass = staticCompositionLocalOf { GlassConfig() }

/** The two materials exclude each other, so both are written in one edit. */
fun setGlassMaterial(context: Context, liquid: Boolean? = null, acrylic: Boolean? = null) {
    PreferencesCache.edit(context.applicationContext.dataStore) {
        if (liquid != null) {
            it[GlassEnabledKey] = liquid
            if (liquid) it[AcrylicBlurKey] = false
        }
        if (acrylic != null) {
            it[AcrylicBlurKey] = acrylic
            if (acrylic) it[GlassEnabledKey] = false
        }
    }
}

/** the one "Acrylic blur" switch: on is the blur plus the acrylic chrome, off is no blur at all (frosted folds into acrylic) */
fun setAcrylicBlur(context: Context, on: Boolean) {
    PreferencesCache.edit(context.applicationContext.dataStore) {
        it[DisableBlurKey] = !on
        it[AcrylicBlurKey] = on
        it[GlassEnabledKey] = false
        // picking Acrylic blur (or Off) always returns to plain acrylic
        it[com.mochyy.mochymusic.constants.FrostedGlassKey] = false
    }
}

/** Frosted glass: the acrylic chrome turned on with the frosted look over it */
fun setFrostedGlass(context: Context, on: Boolean) {
    PreferencesCache.edit(context.applicationContext.dataStore) {
        if (on) {
            it[DisableBlurKey] = false
            it[AcrylicBlurKey] = true
            it[GlassEnabledKey] = false
        }
        it[com.mochyy.mochymusic.constants.FrostedGlassKey] = on
    }
}

private val AcrylicBlurMergedKey = androidx.datastore.preferences.core.booleanPreferencesKey("acrylicBlurMerged")

/** once: the old Blur switch and the Acrylic/Frosted choice become the one Acrylic blur setting, keeping blur for anyone who had it */
fun migrateAcrylicBlur(context: Context) {
    PreferencesCache.edit(context.applicationContext.dataStore) {
        if (it[AcrylicBlurMergedKey] != true) {
            val on = it[DisableBlurKey] != true || it[AcrylicBlurKey] == true || it[GlassEnabledKey] == true
            it[DisableBlurKey] = !on
            it[AcrylicBlurKey] = on
            it[GlassEnabledKey] = false
            it[AcrylicBlurMergedKey] = true
        }
    }
}

/** a tuning value while its slider is held, so the glass follows the finger before the value is saved on release */
object GlassLiveValues {
    val dragging = androidx.compose.runtime.mutableStateMapOf<Preferences.Key<Float>, Float>()
}

@Composable
private fun tuningValue(value: GlassValue): Float {
    // a slider always counts now; its old per-value switch key is kept so saved settings still read
    val v by rememberPreference(value.key, value.default)
    val live = GlassLiveValues.dragging[value.key]
    return (live ?: v).coerceIn(value.range)
}

@Composable
fun rememberGlassConfig(): GlassConfig {
    val enabled by rememberPreference(GlassEnabledKey, false)
    val acrylic by rememberPreference(AcrylicBlurKey, false)
    val navBar by rememberPreference(GlassNavBarKey, false)
    val miniPlayer by rememberPreference(GlassMiniPlayerKey, false)
    val sliders by rememberPreference(GlassSlidersKey, false)
    val toggles by rememberPreference(GlassTogglesKey, false)
    val performance by rememberPreference(GlassPerformanceKey, false)
    val reduceBlur by rememberPreference(DisableBlurKey, false)
    val speed by rememberPreference(AnimationSpeedKey, 1f)
    val depth3D by rememberPreference(GlassDepth3DKey, true)
    val chromatic by rememberPreference(GlassChromaticAberrationKey, true)
    val vibrancy by rememberPreference(GlassVibrancyKey, true)
    val adaptive by rememberPreference(GlassAdaptiveLuminanceKey, true)
    val intensityOn by rememberPreference(GlassIntensityEnabledKey, false)
    val intensity by rememberEnumPreference(GlassIntensityKey, GlassIntensity.STANDARD)
    val grainOn by rememberPreference(com.mochyy.mochymusic.constants.AcrylicGrainEnabledKey, true)
    val tuning = GlassTuning(
        intensity = if (intensityOn) intensity else GlassIntensity.STANDARD,
        refractionHeightFraction = tuningValue(GlassValues.RefractionHeight),
        refractionAmountFraction = tuningValue(GlassValues.RefractionAmount),
        blurFraction = tuningValue(GlassValues.BlurRadius),
        tintFraction = tuningValue(GlassValues.TintOpacity),
        shadowFraction = tuningValue(GlassValues.ShadowDepth),
        depth3D = depth3D,
        chromaticAberration = chromatic,
        backdropVibrancy = vibrancy,
        adaptiveLuminance = adaptive,
        cornerRadius = tuningValue(GlassValues.CornerRadius),
        chromaticAmount = tuningValue(GlassValues.ChromaticAmount),
        clarity = tuningValue(GlassValues.Clarity),
        saturation = tuningValue(GlassValues.Saturation),
        refractionWidth = tuningValue(GlassValues.RefractionWidth),
        rainbow = tuningValue(GlassValues.Rainbow),
        rim = tuningValue(GlassValues.Rim),
        quality = tuningValue(GlassValues.Quality),
        grainEnabled = grainOn,
        grainAmount = tuningValue(GlassValues.GrainAmount),
        grainSize = tuningValue(GlassValues.GrainSize),
    )
    val frostedOn by rememberPreference(com.mochyy.mochymusic.constants.FrostedGlassKey, false)
    val frostEdgeOn by rememberPreference(com.mochyy.mochymusic.constants.FrostEdgeEnabledKey, true)
    val frostHighlightOn by rememberPreference(com.mochyy.mochymusic.constants.FrostHighlightEnabledKey, true)
    val frostBlur = tuningValue(GlassValues.FrostBlur)
    val frostSaturation = tuningValue(GlassValues.FrostSaturation)
    val frostBrightness = tuningValue(GlassValues.FrostBrightness)
    val frostTint = tuningValue(GlassValues.FrostTint)
    val frostEdge = tuningValue(GlassValues.FrostEdge)
    val (liquidOn, acrylicOn) = resolveMaterial(enabled, acrylic)
    val frost = if (frostedOn && acrylicOn) {
        FrostSpec(frostBlur, frostSaturation, frostBrightness, frostTint, if (frostEdgeOn) frostEdge else 0f, frostHighlightOn)
    } else null
    return remember(liquidOn, acrylicOn, navBar, miniPlayer, sliders, toggles, performance, reduceBlur, speed, tuning, frost) {
        GlassConfig(liquidOn, acrylicOn, navBar, miniPlayer, sliders, toggles, performance, reduceBlur, speed == 0f, tuning, frost)
    }
}

internal fun resolveMaterial(liquid: Boolean, acrylic: Boolean): Pair<Boolean, Boolean> =
    if (acrylic) false to true else liquid to false
