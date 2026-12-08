// AppearanceSettingsScreen.kt
// Settings > Appearance on the Muzo-style kit, after the user's Muzo screenshot (Theme / Size & shape / Accent color).
// Every row is backed by a setting the app already reads; the screenshot's Pure white has no setting in Sora and is not
// shown. Everything else from Customisation stays one tap away under More customisation.

package com.mochyy.mochymusic.ui.screens.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.DynamicThemeKey
import com.mochyy.mochymusic.constants.PureBlackKey
import com.mochyy.mochymusic.constants.SoftDarkModeKey
import com.mochyy.mochymusic.constants.ThumbnailCornerRadiusKey
import com.mochyy.mochymusic.ui.component.HomeCardCornerRadius
import com.mochyy.mochymusic.ui.screens.gesture.DefaultCoverRadius
import com.mochyy.mochymusic.ui.screens.gesture.MaxCoverRadius
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSliderRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.mochyy.mochymusic.utils.rememberPreference
import kotlin.math.roundToInt

const val AppearanceSettingsRoute = "customisation_settings/appearance"

// DensityScaler (com.dpi) reads this at start-up from its own SharedPreferences
private const val DensityPrefs = "mochy_settings"
private const val DensityKey = "density_scale_factor"

@Composable
fun AppearanceSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    var pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    var softDark by rememberPreference(SoftDarkModeKey, defaultValue = false)
    var dynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = true)
    var radius by rememberPreference(ThumbnailCornerRadiusKey, defaultValue = DefaultCoverRadius)
    val prefs = remember { context.getSharedPreferences(DensityPrefs, Context.MODE_PRIVATE) }
    var appSize by remember { mutableFloatStateOf(prefs.getFloat(DensityKey, 1f)) }

    MuzoSettingsPage(
        title = stringResource(R.string.muzo_settings_appearance),
        onBack = { navController.navigateUp() },
    ) {
        MuzoSectionHeading(stringResource(R.string.muzo_appearance_section_theme))
        MuzoGroup(listOf<@Composable () -> Unit>(
            {
                MuzoSwitchRow(
                    stringResource(R.string.pure_black),
                    checked = pureBlack,
                    onCheckedChange = { pureBlack = it },
                    icon = R.drawable.contrast,
                    description = stringResource(R.string.muzo_appearance_pure_black_desc),
                )
            },
            {
                MuzoSwitchRow(
                    stringResource(R.string.customise_soft_dark_enable),
                    checked = softDark,
                    onCheckedChange = { softDark = it },
                    icon = R.drawable.contrast,
                    description = stringResource(R.string.customise_soft_dark_desc),
                )
            },
        ))
        MuzoSectionHeading(stringResource(R.string.muzo_appearance_section_size))
        MuzoGroup(listOf<@Composable () -> Unit>(
            {
                MuzoSliderRow(
                    stringResource(R.string.muzo_appearance_app_size),
                    value = appSize,
                    onValueChange = { v ->
                        val snapped = (v * 20f).roundToInt() / 20f
                        appSize = snapped
                        prefs.edit().putFloat(DensityKey, snapped).apply()
                    },
                    valueRange = 0.85f..1.15f,
                    steps = 5,
                    valueText = "${(appSize * 100f).roundToInt()}%",
                    icon = R.drawable.palette,
                    description = stringResource(R.string.muzo_appearance_app_size_desc),
                )
            },
            {
                MuzoSliderRow(
                    stringResource(R.string.muzo_appearance_corner),
                    value = radius,
                    onValueChange = { v ->
                        val snapped = (v / 5f).roundToInt() * 5f
                        radius = snapped
                        HomeCardCornerRadius = snapped.dp
                    },
                    valueRange = 0f..MaxCoverRadius,
                    steps = (MaxCoverRadius / 5f).toInt() - 1,
                    valueText = "${radius.roundToInt()} px",
                    icon = R.drawable.palette,
                )
            },
        ))
        MuzoSectionHeading(stringResource(R.string.muzo_appearance_section_accent))
        MuzoGroup(listOf<@Composable () -> Unit>(
            {
                MuzoSwitchRow(
                    stringResource(R.string.muzo_appearance_dynamic),
                    checked = dynamicTheme,
                    onCheckedChange = { dynamicTheme = it },
                    icon = R.drawable.palette,
                    description = stringResource(R.string.muzo_appearance_dynamic_desc),
                )
            },
            {
                MuzoRow(
                    stringResource(R.string.muzo_appearance_more),
                    { navController.navigate("customisation_settings") },
                    icon = R.drawable.palette,
                    description = stringResource(R.string.muzo_appearance_more_desc),
                )
            },
        ))
    }
}
