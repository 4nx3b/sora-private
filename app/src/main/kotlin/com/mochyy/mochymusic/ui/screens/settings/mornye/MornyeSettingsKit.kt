// MornyeSettingsKit.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// Source: lib/widgets/settings_group.dart, ONLY the context.isMornye branches (SettingsGroup L311-313, SettingsItem L718-823,
// SettingsSwitchItem L871-993, SettingsSectionHeader), and lib/theme/mornye_theme.dart MornyeSettingsTheme colours.
// Sora has one settings style: Mornye's. There is no Material settings variant and no style setting.

package com.mochyy.mochymusic.ui.screens.settings.mornye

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as T

// _GroupRowScope: the last row of a group hides its divider
private val LocalLastRow = staticCompositionLocalOf { false }

/** mornye_theme.dart MornyeSettingsTheme page fill (black / #F2F2F7) */
@Composable
internal fun mornyePageColor(): Color = if (isSystemInDarkTheme()) T.MornyePageDark else T.MornyePageLight

/** settings_group.dart L24 settingsGroupColor: isMornye -> surfaceContainer (#1C1C1E / white) */
@Composable
internal fun mornyeGroupColor(): Color = if (isSystemInDarkTheme()) T.MornyeGroupDark else T.MornyeGroupLight

/** Mornye label colour (Cupertino label: white / black) */
@Composable
internal fun mornyeLabelColor(): Color = if (isSystemInDarkTheme()) Color.White else Color.Black

/** mornye_theme.dart onSurfaceVariant (#98989F / #6C6C70) */
@Composable
internal fun mornyeSecondaryColor(): Color = if (isSystemInDarkTheme()) T.MornyeSecondaryDark else T.MornyeSecondaryLight

/** mornye_theme.dart outlineVariant, row dividers (#38383A / #C6C6C8) */
@Composable
internal fun mornyeDividerColor(): Color = if (isSystemInDarkTheme()) T.MornyeOutlineVariantDark else T.MornyeOutlineVariantLight

/** Mornye bodyLarge: Inter 17 sp, -0.41 (Cupertino default text) */
internal fun mornyeTitleStyle(): TextStyle =
    TextStyle(fontFamily = MornyeFonts.Inter, fontSize = T.MornyeBodyLargeSize.sp, letterSpacing = T.MornyeBodyLargeSpacing.sp)

/** Mornye bodySmall: Inter 13 sp, -0.08 (settings_group.dart isMornye subtitle) */
internal fun mornyeSubtitleStyle(): TextStyle =
    TextStyle(fontFamily = MornyeFonts.Inter, fontSize = T.MornyeBodySmallSize.sp, letterSpacing = T.MornyeBodySmallSpacing.sp)

/** settings_group.dart SettingsGroup, isMornye: 28 dp radius, no border, surfaceContainer */
@Composable
internal fun MornyeSettingsGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(T.MornyeGroupRadius)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupHorizontalInset, vertical = T.GroupVerticalInset)
            .clip(shape)
            .background(mornyeGroupColor()),
    ) {
        rows.forEachIndexed { i, row ->
            CompositionLocalProvider(LocalLastRow provides (i == rows.lastIndex)) { row() }
        }
    }
}

/** settings_group.dart SettingsItem, isMornye: icon only when showIconInMornye, forward chevron, bodySmall subtitle */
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
    /** settings_tab.dart _iconColorFor: the home's per-destination colour; null keeps Mornye's grey */
    iconColor: Color? = null,
) {
    val showIcon = icon != null && showIconInMornye
    RowShell(onClick = onClick, enabled = enabled, vertical = T.RowPaddingV, role = Role.Button, showIcon = showIcon) {
        if (showIcon) {
            Icon(painterResource(icon!!), contentDescription = null, tint = iconColor ?: mornyeSecondaryColor(), modifier = Modifier.size(T.IconSize))
            Spacer(Modifier.width(T.RowIconGap))
        }
        RowTexts(title, subtitle, titleColor, Modifier.weight(1f))
        if (trailing != null) {
            Spacer(Modifier.width(T.TrailingGap)); trailing()
        } else if (onClick != null) {
            Spacer(Modifier.width(T.TrailingGap))
            // Mornye draws CupertinoIcons.forward; its bundled symbols carry chevron_right_rounded
            MornyeIcon(MornyeIcons.ChevronRight, tint = mornyeSecondaryColor(), size = T.RowChevronSize)
        }
    }
}

/** settings_group.dart SettingsSwitchItem, isMornye: no icon, compact padding, Mornye switch, disabled at 0.5 */
@Composable
internal fun MornyeSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    icon: Int? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val active = enabled && onCheckedChange != null
    RowShell(onClick = if (active) ({ onCheckedChange!!(!checked) }) else null, enabled = active, vertical = T.RowPaddingVCompact, role = Role.Switch, showIcon = false) {
        RowTexts(title, subtitle, null, Modifier.weight(1f))
        Spacer(Modifier.width(T.SwitchTrailingGap))
        MornyeSwitch(checked, if (active) onCheckedChange else null)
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
    // mornye_theme.dart isMornye pressed fill: 10% (dark) / 7% (light) of the label colour
    val pressed = mornyeLabelColor().copy(alpha = if (isSystemInDarkTheme()) T.ControlFillDark else T.ControlFillLight)
    Column(Modifier.fillMaxWidth().alpha(if (enabled || onClick == null) 1f else T.DimmedAlpha)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) Modifier.clickable(
                        interactionSource = source,
                        indication = ripple(color = pressed),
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
                color = mornyeDividerColor(),
                modifier = Modifier.padding(start = if (showIcon) T.RowIconDividerIndent else T.RowPaddingH, end = T.RowPaddingH),
            )
        }
    }
}

@Composable
private fun RowTexts(title: String, subtitle: String?, titleColor: Color?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.Center) {
        Text(title, style = mornyeTitleStyle(), color = titleColor ?: mornyeLabelColor())
        if (subtitle != null) {
            Spacer(Modifier.height(T.SubtitleGap))
            Text(subtitle, style = mornyeSubtitleStyle(), color = mornyeSecondaryColor())
        }
    }
}

/** settings_group.dart SettingsSectionHeader, isMornye: bodyLarge w600 in onSurfaceVariant, fromLTRB(inset + 16, 24, inset + 16, 8) */
@Composable
internal fun MornyeSectionHeader(title: String) {
    Text(
        title,
        style = mornyeTitleStyle().copy(fontWeight = FontWeight.W600),
        color = mornyeSecondaryColor(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = T.GroupHorizontalInset + T.SectionHeaderInset, end = T.GroupHorizontalInset + T.SectionHeaderInset, top = T.SectionHeaderTop, bottom = T.SectionHeaderBottom)
            .semantics { heading() },
    )
}
