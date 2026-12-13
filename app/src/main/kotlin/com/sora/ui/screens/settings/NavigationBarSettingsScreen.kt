// Neiro's Navigation bar page (SettingsSheet's NavigationBarSettingsPage): the glass glow and
// its strength, the labels under the tabs, and the six dimension dials — which now shape both
// the standard bar and the Liquid Glass bar, so every dial moves something on screen. On the muzostyle kit.

package com.sora.ui.screens.settings

import com.sora.ui.theme.Space
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.sora.R
import com.sora.constants.NavBarCornerRadiusDefault
import com.sora.constants.NavBarCornerRadiusKey
import com.sora.constants.NavBarGlassGlowIntensityKey
import com.sora.constants.NavBarGlassGlowKey
import com.sora.constants.NavBarGlowIntensityDefault
import com.sora.constants.NavBarHeightDefault
import com.sora.constants.NavBarHeightKey
import com.sora.constants.NavBarLabelSpacingDefault
import com.sora.constants.NavBarLabelSpacingKey
import com.sora.constants.NavBarOpacityDefault
import com.sora.constants.NavBarOpacityKey
import com.sora.constants.NavBarShowLabelsKey
import com.sora.constants.NavBarTransparencyDefault
import com.sora.constants.NavBarTransparencyKey
import com.sora.constants.NavBarWidthDefault
import com.sora.constants.NavBarWidthKey
import com.sora.ui.screens.settings.muzostyle.MuzoGroup
import com.sora.ui.screens.settings.muzostyle.MuzoRow
import com.sora.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.sora.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.sora.ui.screens.settings.muzostyle.MuzoSliderRow
import com.sora.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.sora.utils.rememberPreference
import kotlin.math.roundToInt

const val NavigationBarSettingsRoute = "customisation_settings/navigation_bar"

@Composable
fun NavigationBarSettingsScreen(navController: NavController) {
    val (glow, onGlow) = rememberPreference(NavBarGlassGlowKey, false)
    val (labels, onLabels) = rememberPreference(NavBarShowLabelsKey, false)
    val (settingsBars, onSettingsBars) = rememberPreference(com.sora.constants.SettingsShowBarsKey, false)

    MuzoSettingsPage(
        title = stringResource(R.string.navigation_bar_settings_title),
        onBack = { navController.navigateUp() },
        backLabel = stringResource(R.string.settings_customisation_category),
    ) {
        com.sora.ui.screens.gesture.PortedPreviewHeader { com.sora.ui.screens.gesture.NavBarStylePreview() }
        Spacer(Modifier.height(16.dp))
        // tab order and the Listen together tab, with a live preview of this page's own settings
        NavBarLayoutEditor()
        Spacer(Modifier.height(16.dp))
        MuzoSectionHeading(stringResource(R.string.navigation_bar_general))
        MuzoGroup(
            listOf(
                {
                    MuzoSwitchRow(
                        title = stringResource(R.string.navigation_bar_glass_glow),
                        description = stringResource(R.string.navigation_bar_glass_glow_desc),
                        icon = R.drawable.tune,
                        checked = glow,
                        onCheckedChange = onGlow,
                        searchKey = "Glass glow",
                    )
                },
                {
                    MuzoSwitchRow(
                        title = stringResource(R.string.navigation_bar_labels),
                        description = stringResource(R.string.navigation_bar_labels_subtitle),
                        icon = R.drawable.tune,
                        checked = labels,
                        onCheckedChange = onLabels,
                        searchKey = "Show labels",
                    )
                },
                {
                    MuzoSwitchRow(
                        title = stringResource(R.string.navigation_bar_in_settings),
                        description = stringResource(R.string.navigation_bar_in_settings_desc),
                        icon = R.drawable.settings,
                        checked = settingsBars,
                        onCheckedChange = onSettingsBars,
                        searchKey = "Bars in Settings",
                    )
                },
            ),
        )
        NavBarFooter(stringResource(R.string.navigation_bar_footer))

        if (glow) {
            MuzoGroup(
                listOf(
                    dialRow(
                        R.string.navigation_bar_glass_glow_intensity,
                        NavBarGlassGlowIntensityKey, NavBarGlowIntensityDefault, 0.2f..2f, steps = 17,
                        description = R.string.navigation_bar_glass_glow_intensity_desc,
                    ) { "${(it * 100).roundToInt()}%" },
                ),
            )
        }

        val atDefaults = near(rememberPreference(NavBarWidthKey, NavBarWidthDefault).value, NavBarWidthDefault) &&
            near(rememberPreference(NavBarHeightKey, NavBarHeightDefault).value, NavBarHeightDefault) &&
            near(rememberPreference(NavBarOpacityKey, NavBarOpacityDefault).value, NavBarOpacityDefault) &&
            near(rememberPreference(NavBarTransparencyKey, NavBarTransparencyDefault).value, NavBarTransparencyDefault) &&
            near(rememberPreference(NavBarLabelSpacingKey, NavBarLabelSpacingDefault).value, NavBarLabelSpacingDefault) &&
            near(rememberPreference(NavBarCornerRadiusKey, NavBarCornerRadiusDefault).value, NavBarCornerRadiusDefault)
        val resetters = listOf(
            rememberPreference(NavBarWidthKey, NavBarWidthDefault),
            rememberPreference(NavBarHeightKey, NavBarHeightDefault),
            rememberPreference(NavBarOpacityKey, NavBarOpacityDefault),
            rememberPreference(NavBarTransparencyKey, NavBarTransparencyDefault),
            rememberPreference(NavBarLabelSpacingKey, NavBarLabelSpacingDefault),
            rememberPreference(NavBarCornerRadiusKey, NavBarCornerRadiusDefault),
        )
        val defaults = listOf(
            NavBarWidthDefault, NavBarHeightDefault, NavBarOpacityDefault,
            NavBarTransparencyDefault, NavBarLabelSpacingDefault, NavBarCornerRadiusDefault,
        )
        val percent: @Composable (Float) -> String = { "${(it * 100).roundToInt()}%" }
        val dp: @Composable (Float) -> String = { stringResource(R.string.navigation_bar_dp_value, it.roundToInt()) }

        MuzoSectionHeading(stringResource(R.string.navigation_bar_dimensions))
        MuzoGroup(
            listOf(
                dialRow(R.string.navigation_bar_width, NavBarWidthKey, NavBarWidthDefault, 0.5f..1f, steps = 9, format = percent),
                dialRow(R.string.navigation_bar_height, NavBarHeightKey, NavBarHeightDefault, 0.8f..1.4f, steps = 11, format = percent),
                dialRow(R.string.navigation_bar_opacity, NavBarOpacityKey, NavBarOpacityDefault, 0.2f..1f, steps = 15, format = percent),
                dialRow(R.string.navigation_bar_transparency, NavBarTransparencyKey, NavBarTransparencyDefault, 0f..0.95f, steps = 18, format = percent),
                dialRow(R.string.navigation_bar_label_spacing, NavBarLabelSpacingKey, NavBarLabelSpacingDefault, 0f..16f, steps = 15, format = dp),
                dialRow(R.string.navigation_bar_corner_radius, NavBarCornerRadiusKey, NavBarCornerRadiusDefault, 0f..48f, steps = 47, format = dp),
                {
                    MuzoRow(
                        title = stringResource(R.string.navigation_bar_reset_dimensions),
                        icon = R.drawable.restore,
                        enabled = !atDefaults,
                        showChevron = false,
                        searchKey = "Reset dimensions",
                        onClick = { if (!atDefaults) resetters.forEachIndexed { i, pref -> pref.value = defaults[i] } },
                    )
                },
            ),
        )
        NavBarFooter(stringResource(R.string.navigation_bar_dimensions_footer))
        Spacer(Modifier.height(40.dp))
    }
}

private fun near(a: Float, b: Float) = kotlin.math.abs(a - b) < 0.001f

@Composable
private fun NavBarFooter(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = com.sora.ui.theme.ActivePalette.current.muted,
        modifier = Modifier.padding(horizontal = 28.dp, vertical = Space.xs),
    )
}

// a titled slider bound to one float preference, its value on the right; same keys, defaults, ranges and steps as before
private fun dialRow(
    title: Int,
    key: androidx.datastore.preferences.core.Preferences.Key<Float>,
    default: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    description: Int? = null,
    format: @Composable (Float) -> String,
): @Composable () -> Unit = {
    val (value, onValue) = rememberPreference(key, default)
    val label = stringResource(title)
    MuzoSliderRow(
        title = label,
        value = value.coerceIn(range),
        onValueChange = onValue,
        valueRange = range,
        valueText = format(value.coerceIn(range)),
        icon = R.drawable.sliders,
        description = description?.let { stringResource(it) },
        steps = steps,
        searchKey = label,
    )
}
