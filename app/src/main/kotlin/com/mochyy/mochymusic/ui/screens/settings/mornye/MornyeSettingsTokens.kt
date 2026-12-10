// MornyeSettingsTokens.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// Sources: lib/theme/app_tokens.dart (AppTokens.standard), lib/theme/mornye_theme.dart (MornyeTheme,
// MornyeSettingsTheme), lib/widgets/settings_group.dart (SettingsGroup, SettingsItem). Flutter logical px map 1:1 to dp.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Mornye's two app styles, lib/models/theme_settings.dart:43 `enum AppThemeStyle { material, mornye }` */
enum class MornyeSettingsStyle { Material, Mornye }

internal object MornyeSettingsTokens {
    // app_tokens.dart AppTokens() defaults
    val RowPaddingH = 20.dp
    val RowPaddingV = 16.dp
    val RowPaddingVCompact = 12.dp
    val RowIconGap = 16.dp
    val RowIconDividerIndent = 56.dp
    val RowChevronSize = 24.dp
    val RowMinHeight = 0.dp
    const val HeaderSubtitleSize = 16f

    // app_tokens.dart AppTokens.standard
    val RadiusBadge = 6.dp
    val RadiusThumb = 8.dp
    val RadiusCover = 12.dp
    val RadiusControl = 16.dp
    val RadiusCard = 20.dp // Material SettingsGroup (settings_group.dart: context.tokens.radiusCard)
    val RadiusSheet = 28.dp
    val GapXs = 4.dp
    val GapSm = 8.dp
    val GapMd = 12.dp
    val GapLg = 16.dp
    val GapXl = 24.dp
    val MinTouchTarget = 48.dp
    val HeaderExpandedHeight = 120.dp
    const val HeaderCollapsedTitleSize = 20f
    const val HeaderExpandedTitleSize = 28f
    const val MotionFastMs = 150
    const val MotionMediumMs = 250
    const val MotionSlowMs = 400

    // settings_group.dart SettingsGroup: Mornye groups are 28 radius with no border
    val MornyeGroupRadius = 28.dp
    const val MaterialGroupBorderAlpha = 0.5f // outlineVariant.withValues(alpha: 0.5)
    val GroupVerticalInset = 4.dp // inset(): vertical: 4

    // settings_group.dart SettingsItem
    val IconSize = 24.dp
    val TitleTrailingGap = 8.dp
    val SubtitleGap = 2.dp
    val FooterGap = 8.dp
    val TrailingGap = 8.dp
    val ChoiceMarkSize = 24.dp // SettingsChoiceMark empty slot
    const val SplashAlpha = 0.12f // primary.withValues(alpha: 0.12)
    const val MaterialDividerAlpha = 0.3f // outlineVariant.withValues(alpha: 0.3)
    const val DimmedAlpha = 0.5f // SettingsDimmed

    // mornye_theme.dart MornyeSettingsTheme.build: page and group fills
    val MornyePageDark = Color(0xFF000000)
    val MornyePageLight = Color(0xFFF2F2F7)
    val MornyeGroupDark = Color(0xFF1C1C1E)
    val MornyeGroupDarkInSheet = Color(0xFF2C2C2E)
    val MornyeGroupLight = Color(0xFFFFFFFF)

    // mornye_theme.dart MornyeTheme
    val MornyeAccentRedLight = Color(0xFFCC2E33) // lightAccent RGBO(204, 46, 51)
    val MornyeAccentRedDark = Color(0xFFFF453A) // darkAccent RGBO(255, 69, 58)
    const val ControlFillDark = 0.10f // controlFill
    const val ControlFillLight = 0.07f
    const val ControlFillDisabled = 0.04f
    const val DividerAlphaDark = 0.14f // metadataDividerColor
    const val DividerAlphaLight = 0.17f

    // settings_group.dart SettingsSwitchItem: rowPaddingVCompact, icon only in Material, disabled at 0.5 opacity
    val SwitchTrailingGap = 8.dp

    // settings_group.dart SettingsSectionHeader: fromLTRB(inset + 16, 24, inset + 16, 8), w600;
    // Material titleSmall in primary, Mornye bodyLarge in onSurfaceVariant
    val SectionHeaderInset = 16.dp
    val SectionHeaderTop = 24.dp
    val SectionHeaderBottom = 8.dp

    // mornye_theme.dart text theme (Mornye style): size sp to letter spacing sp
    const val MornyeTitleLargeSize = 20f; const val MornyeTitleLargeSpacing = 0.38f // w600
    const val MornyeTitleSmallSize = 15f; const val MornyeTitleSmallSpacing = -0.23f // w600
    const val MornyeBodyMediumSize = 15f; const val MornyeBodyMediumSpacing = -0.23f
    const val MornyeBodySmallSize = 13f; const val MornyeBodySmallSpacing = -0.08f
    const val MornyeLabelMediumSize = 13f; const val MornyeLabelMediumSpacing = -0.08f // w500
    const val MornyeLabelSmallSize = 11f; const val MornyeLabelSmallSpacing = -0.24f // w500
    const val MornyeHeadlineMediumSize = 28f; const val MornyeHeadlineMediumSpacing = 0.36f

    // Flutter cupertino/text_theme.dart _kDefaultTextStyle: Mornye's `text` base (bodyLarge = text, titleMedium = text w500)
    const val MornyeBodyLargeSize = 17f; const val MornyeBodyLargeSpacing = -0.41f
    // _kDefaultLargeTitleTextStyle: Mornye's `display` base, w700, letterSpacing 0.38
    const val MornyeDisplaySpacing = 0.38f

    // mornye_theme.dart scheme (Mornye style)
    val MornyeSecondaryDark = Color(0xFF98989F) // onSurfaceVariant, outline
    val MornyeSecondaryLight = Color(0xFF6C6C70)
    val MornyeOutlineVariantDark = Color(0xFF38383A) // row dividers
    val MornyeOutlineVariantLight = Color(0xFFC6C6C8)
    val MornyeSurfaceHighDark = Color(0xFF2C2C2E) // surfaceContainerHigh
    val MornyeSurfaceHighestDark = Color(0xFF3A3A3C) // surfaceContainerHighest
    val MornyeSurfaceHighestLight = Color(0xFFE5E5EA)

    // settings_group.dart settingsGroupOverlay: Material group = overlay alpha-blended over the page surface
    const val MaterialGroupOverlayDark = 0.08f // Colors.white
    const val MaterialGroupOverlayLight = 0.04f // Colors.black
    // settings_group.dart connectedRowRadius: outer = radiusCard, inner = 4
    val MaterialConnectedInnerRadius = 4.dp
    val MaterialConnectedGap = 2.dp
    // settings_group.dart settingsHorizontalInset: 16 on a phone
    val GroupHorizontalInset = 16.dp

    // motion (lib/theme MornyeMotion): SwiftUI-style spring(duration, bounce)
    const val SpringFastMs = 250
    const val SpringStandardMs = 350
    const val SpringSlowMs = 500
    const val SpringSnappyMs = 350; const val SpringSnappyBounce = 0.15f // switch thumb
    const val SpringEffectsFastMs = 150 // switch press lens
    const val SpringEffectsMs = 250
    const val SwitchThumbTravel = 22f // app_switch.dart _travel
    const val SwitchLiftDelayMs = 200 // app_switch.dart _liftDelay
}

/**
 * Flutter SpringDescription.withDurationAndBounce (mass 1): stiffness = (2π / duration s)^2, damping ratio = 1 - bounce.
 * Returned as (dampingRatio, stiffness) for Compose's spring().
 */
// Flutter physics/spring_simulation.dart SpringDescription.withDurationAndBounce: mass 1,
// stiffness = 4*pi^2*mass / duration^2, dampingRatio = bounce > 0 ? 1 - bounce : 1 / (bounce + 1).
// Flutter's duration is the perceptual settle time, so 350 ms really is stiffness ~322 (not Compose's StiffnessMedium).
internal fun mornyeSpring(durationMs: Int, bounce: Float = 0f): Pair<Float, Float> {
    val seconds = durationMs / 1000.0
    val stiffness = 4.0 * Math.PI * Math.PI / (seconds * seconds)
    // clamped: Flutter's 1 / (bounce + 1) divides by zero at -1; Mornye only ever passes bounce >= 0
    val b = bounce.coerceIn(-0.99f, 1f)
    val ratio = if (b > 0f) 1f - b else 1f / (b + 1f)
    return ratio to stiffness.toFloat()
}
