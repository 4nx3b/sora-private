// SettingsStyleSection.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// lib/screens/settings/appearance_settings_page.dart lines 56-95: one SettingsItem per AppThemeStyle, the Mornye row with
// a BetaBadge, the selected one marked by SettingsChoiceMark(icon: check_circle); tapping sets the style.
// Known differences: the leading palette / music-note icons are not drawn (MornyeSettingsItem takes drawables only),
// and the badge sits in the trailing slot instead of after the title.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.MornyeSettingsStyleKey
import com.mochyy.mochymusic.ui.component.BetaBadge
import com.mochyy.mochymusic.utils.rememberPreference

@Composable
internal fun SettingsStyleSection() {
    val (raw, setRaw) = rememberPreference(MornyeSettingsStyleKey, MornyeSettingsStyle.Material.name)
    val current = MornyeSettingsStyle.entries.firstOrNull { it.name == raw } ?: MornyeSettingsStyle.Material
    MornyeSettingsGroup(
        MornyeSettingsStyle.entries.map { style ->
            @Composable {
                MornyeSettingsItem(
                    title = stringResource(if (style == MornyeSettingsStyle.Mornye) R.string.settings_style_mornye else R.string.settings_style_material),
                    onClick = { setRaw(style.name) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (style == MornyeSettingsStyle.Mornye) {
                                BetaBadge()
                                Spacer(Modifier.width(8.dp))
                            }
                            if (style == current) {
                                MornyeIcon(MornyeIcons.CheckCircle, tint = MaterialTheme.colorScheme.primary, size = 24.dp)
                            } else {
                                Spacer(Modifier.size(24.dp))
                            }
                        }
                    },
                )
            }
        },
    )
}
