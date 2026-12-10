// MornyeSliderRow.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// lib/widgets/settings_percent_slider.dart (row padding rowPaddingH 20 / rowPaddingV 16, description bodySmall after gapSm 8)
// lib/widgets/slider_value_header.dart (title bodyLarge, gapSm 8, Mornye: value bodyLarge onSurfaceVariant;
// Material: StadiumBorder secondaryContainer, padding gapMd 12 / gapXs 4, labelLarge onSecondaryContainer; tabular figures;
// disabled = onSurface 38%)
// lib/widgets/settings_choice_item.dart + SettingsChoiceMark: a row whose trailing is a check when selected, else empty.
// Known difference: the track and thumb are Compose's Material Slider, not Mornye's MornyeSlider drawing.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    val mornye = LocalMornyeSettingsStyle.current == MornyeSettingsStyle.Mornye
    val colors = MaterialTheme.colorScheme
    val disabled = colors.onSurface.copy(alpha = 0.38f)
    // Mornye bodyLarge = Cupertino default 17 sp, -0.41 in Inter; Material bodyLarge in Google Sans Flex
    val body = if (mornye) {
        TextStyle(fontFamily = MornyeFonts.Inter, fontSize = 17.sp, letterSpacing = (-0.41).sp)
    } else MaterialTheme.typography.bodyLarge.copy(fontFamily = MornyeFonts.GoogleSansFlex)
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = body, color = if (enabled) colors.onSurface else disabled, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            if (mornye) {
                Text(valueText, style = body.copy(fontFeatureSettings = "tnum"), color = if (enabled) colors.onSurfaceVariant else disabled)
            } else {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (enabled) colors.secondaryContainer else colors.onSurface.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        valueText,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MornyeFonts.GoogleSansFlex, fontFeatureSettings = "tnum"),
                        color = if (enabled) colors.onSecondaryContainer else disabled,
                    )
                }
            }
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
            Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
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
    val tint = MaterialTheme.colorScheme.primary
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
