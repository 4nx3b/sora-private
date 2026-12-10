// MornyeSliderRow.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// lib/widgets/settings_percent_slider.dart (rowPaddingH 20 / rowPaddingV 16, description after gapSm 8)
// lib/widgets/slider_value_header.dart, isMornye branch: title bodyLarge, gapSm 8, value bodyLarge onSurfaceVariant, tabular figures.
// lib/widgets/settings_choice_item.dart + SettingsChoiceMark: a row whose trailing is a check when selected, else empty.
// Mornye style only. Known difference: the track and thumb are Compose's Material Slider, not Mornye's MornyeSlider drawing.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

/** SettingsPercentSlider: header (title, value), slider, then the description */
@Composable
internal fun MornyeSliderRow(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    description: String? = null,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val label = mornyeLabelColor()
    val secondary = mornyeSecondaryColor()
    // slider_value_header.dart: disabled = onSurface 38%
    val disabled = label.copy(alpha = 0.38f)
    val body = mornyeTitleStyle()
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = body, color = if (enabled) label else disabled, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(valueText, style = body.copy(fontFeatureSettings = "tnum"), color = if (enabled) secondary else disabled)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = title; stateDescription = valueText },
        )
        if (description != null) {
            Spacer(Modifier.height(8.dp))
            Text(description, style = mornyeSubtitleStyle(), color = secondary)
        }
    }
}

/** one choice of several: a Mornye row with SettingsChoiceMark's check on the selected one, an empty slot otherwise */
@Composable
internal fun MornyeChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: Int? = null,
    description: String? = null,
    enabled: Boolean = true,
) {
    val tint = mornyeLabelColor()
    MornyeSettingsItem(
        title = title,
        onClick = onClick,
        icon = icon,
        subtitle = description,
        enabled = enabled,
        trailing = {
            if (selected) MornyeIcon(MornyeIcons.Check, tint = tint, size = 24.dp) else Spacer(Modifier.size(24.dp))
        },
    )
}
