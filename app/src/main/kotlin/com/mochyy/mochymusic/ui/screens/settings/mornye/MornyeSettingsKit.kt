// MornyeSettingsKit.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// Source: lib/widgets/settings_group.dart (SettingsGroup, SettingsItem, SettingsSwitchItem, SettingsSectionHeader,
// _GroupRowScope) and lib/theme/mornye_theme.dart (MornyeSettingsTheme colours). Both app styles: Material and Mornye.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as T
import com.mochyy.mochymusic.utils.rememberPreference

/** the style every Mornye settings component draws in (theme_settings.dart AppThemeStyle) */
val LocalMornyeSettingsStyle = staticCompositionLocalOf { MornyeSettingsStyle.Material }

/** the saved style, MornyeSettingsStyleKey. theme_settings.dart defaultAppThemeStyle(): Mornye only on macOS, Material on mobile */
@Composable
fun rememberMornyeSettingsStyle(): MornyeSettingsStyle {
    val (raw) = rememberPreference(com.mochyy.mochymusic.constants.MornyeSettingsStyleKey, MornyeSettingsStyle.Material.name)
    return MornyeSettingsStyle.entries.firstOrNull { it.name == raw } ?: MornyeSettingsStyle.Material
}

// _GroupRowScope: the last row of a group hides its divider
private val LocalLastRow = staticCompositionLocalOf { false }

@Composable
private fun mornye(): Boolean = LocalMornyeSettingsStyle.current == MornyeSettingsStyle.Mornye

/** mornye_theme.dart MornyeSettingsTheme page fill; Material keeps the theme surface */
@Composable
internal fun mornyePageColor(): Color = if (mornye()) {
    if (isSystemInDarkTheme()) T.MornyePageDark else T.MornyePageLight
} else MaterialTheme.colorScheme.surface

@Composable
private fun groupColor(): Color {
    val dark = isSystemInDarkTheme()
    return if (mornye()) {
        if (dark) T.MornyeGroupDark else T.MornyeGroupLight
    } else {
        // settingsGroupOverlay alpha-blended over the surface
        val overlay = if (dark) Color.White.copy(alpha = T.MaterialGroupOverlayDark) else Color.Black.copy(alpha = T.MaterialGroupOverlayLight)
        overlay.compositeOver(MaterialTheme.colorScheme.surface)
    }
}

@Composable
private fun labelColor(): Color = if (mornye()) (if (isSystemInDarkTheme()) Color.White else Color.Black) else MaterialTheme.colorScheme.onSurface

@Composable
private fun secondaryColor(): Color = if (mornye()) {
    if (isSystemInDarkTheme()) T.MornyeSecondaryDark else T.MornyeSecondaryLight
} else MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun dividerColor(): Color = if (mornye()) {
    if (isSystemInDarkTheme()) T.MornyeOutlineVariantDark else T.MornyeOutlineVariantLight
} else MaterialTheme.colorScheme.outlineVariant.copy(alpha = T.MaterialDividerAlpha)

@Composable
private fun titleStyle(): TextStyle = if (mornye()) {
    TextStyle(fontFamily = MornyeFonts.Inter, fontSize = T.MornyeBodyLargeSize.sp, letterSpacing = T.MornyeBodyLargeSpacing.sp)
} else MaterialTheme.typography.bodyLarge.copy(fontFamily = MornyeFonts.GoogleSansFlex) // app_theme.dart bundledFontFamily

@Composable
private fun subtitleStyle(): TextStyle = if (mornye()) {
    TextStyle(fontFamily = MornyeFonts.Inter, fontSize = T.MornyeBodySmallSize.sp, letterSpacing = T.MornyeBodySmallSpacing.sp)
} else MaterialTheme.typography.bodyMedium.copy(fontFamily = MornyeFonts.GoogleSansFlex)

/** settings_group.dart SettingsGroup */
@Composable
internal fun MornyeSettingsGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    val m = mornye()
    val shape = RoundedCornerShape(if (m) T.MornyeGroupRadius else T.RadiusCard)
    val border = if (m) Modifier else Modifier.border(BorderStroke(androidx.compose.ui.unit.Dp.Hairline, MaterialTheme.colorScheme.outlineVariant.copy(alpha = T.MaterialGroupBorderAlpha)), shape)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupHorizontalInset, vertical = T.GroupVerticalInset)
            .clip(shape)
            .background(groupColor())
            .then(border),
    ) {
        rows.forEachIndexed { i, row ->
            CompositionLocalProvider(LocalLastRow provides (i == rows.lastIndex)) { row() }
        }
    }
}

/** settings_group.dart SettingsItem */
@Composable
internal fun MornyeSettingsItem(
    title: String,
    onClick: (() -> Unit)? = null,
    icon: Int? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    showIconInMornye: Boolean = false,
    titleColor: Color? = null,
    enabled: Boolean = true,
) {
    val m = mornye()
    val showIcon = icon != null && (!m || showIconInMornye)
    RowShell(onClick = onClick, enabled = enabled, vertical = T.RowPaddingV, role = Role.Button, showIcon = showIcon) {
        if (showIcon) {
            Icon(painterResource(icon!!), contentDescription = null, tint = secondaryColor(), modifier = Modifier.size(T.IconSize))
            Spacer(Modifier.width(T.RowIconGap))
        }
        RowTexts(title, subtitle, titleColor, Modifier.weight(1f))
        if (trailing != null) {
            Spacer(Modifier.width(T.TrailingGap)); trailing()
        } else if (onClick != null) {
            Spacer(Modifier.width(T.TrailingGap))
            // symbols.dart chevron_right_rounded (Mornye's Mornye-style CupertinoIcons.forward is not in its bundled symbols)
            MornyeIcon(MornyeIcons.ChevronRight, tint = secondaryColor(), size = T.RowChevronSize)
        }
    }
}

/** settings_group.dart SettingsSwitchItem: compact padding, icon only in Material, disabled at 0.5 */
@Composable
internal fun MornyeSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    icon: Int? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val m = mornye()
    val active = enabled && onCheckedChange != null
    val showIcon = icon != null && !m
    RowShell(onClick = if (active) ({ onCheckedChange!!(!checked) }) else null, enabled = active, vertical = T.RowPaddingVCompact, role = Role.Switch, showIcon = showIcon) {
        if (showIcon) {
            Icon(painterResource(icon!!), contentDescription = null, tint = secondaryColor(), modifier = Modifier.size(T.IconSize))
            Spacer(Modifier.width(T.RowIconGap))
        }
        RowTexts(title, subtitle, null, Modifier.weight(1f))
        Spacer(Modifier.width(T.SwitchTrailingGap))
        if (m) MornyeSwitch(checked, if (active) onCheckedChange else null)
        else Switch(checked = checked, onCheckedChange = if (active) onCheckedChange else null)
    }
}

@Composable
private fun RowShell(
    onClick: (() -> Unit)?,
    enabled: Boolean,
    vertical: androidx.compose.ui.unit.Dp,
    role: Role,
    showIcon: Boolean,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Column(Modifier.fillMaxWidth().alpha(if (enabled || onClick == null) 1f else T.DimmedAlpha)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) Modifier.clickable(
                        interactionSource = source,
                        indication = ripple(color = MaterialTheme.colorScheme.primary.copy(alpha = T.SplashAlpha)),
                        enabled = enabled,
                        role = role,
                        onClick = onClick,
                    ) else Modifier,
                )
                .padding(horizontal = T.RowPaddingH, vertical = vertical),
            content = content,
        )
        if (!LocalLastRow.current) {
            HorizontalDivider(
                thickness = androidx.compose.ui.unit.Dp.Hairline,
                color = dividerColor(),
                modifier = Modifier.padding(start = if (showIcon) T.RowIconDividerIndent else T.RowPaddingH, end = T.RowPaddingH),
            )
        }
    }
}

@Composable
private fun RowTexts(title: String, subtitle: String?, titleColor: Color?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.Center) {
        Text(title, style = titleStyle(), color = titleColor ?: labelColor())
        if (subtitle != null) {
            Spacer(Modifier.height(T.SubtitleGap))
            Text(subtitle, style = subtitleStyle(), color = secondaryColor())
        }
    }
}

/** settings_group.dart SettingsSectionHeader: fromLTRB(inset + 16, 24, inset + 16, 8), w600 */
@Composable
internal fun MornyeSectionHeader(title: String) {
    val m = mornye()
    val style = if (m) {
        TextStyle(fontFamily = MornyeFonts.Inter, fontSize = T.MornyeBodyLargeSize.sp, letterSpacing = T.MornyeBodyLargeSpacing.sp, fontWeight = FontWeight.W600)
    } else MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.W600, fontFamily = MornyeFonts.GoogleSansFlex)
    Text(
        title,
        style = style,
        color = if (m) secondaryColor() else MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = T.GroupHorizontalInset + T.SectionHeaderInset, end = T.GroupHorizontalInset + T.SectionHeaderInset, top = T.SectionHeaderTop, bottom = T.SectionHeaderBottom)
            .semantics { heading() },
    )
}
