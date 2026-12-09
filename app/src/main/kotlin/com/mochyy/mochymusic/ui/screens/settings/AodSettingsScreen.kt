// Neiro's AOD page (SettingsSheet AodSettingsPage): what the always-on playing screen shows and how it holds
// the panel. Read by aod/AodDreamService and aod/AodScreen. Drawn on the muzostyle kit.

package com.mochyy.mochymusic.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.AodAutoDimmingKey
import com.mochyy.mochymusic.constants.AodAutoTimerSecondsKey
import com.mochyy.mochymusic.constants.AodBrightnessDefault
import com.mochyy.mochymusic.constants.AodBrightnessKey
import com.mochyy.mochymusic.constants.AodEnabledKey
import com.mochyy.mochymusic.constants.AodPixelShiftKey
import com.mochyy.mochymusic.constants.AodShowAlbumKey
import com.mochyy.mochymusic.constants.AodShowArtistKey
import com.mochyy.mochymusic.constants.AodShowBatteryKey
import com.mochyy.mochymusic.constants.AodShowClockKey
import com.mochyy.mochymusic.constants.AodShowControlsKey
import com.mochyy.mochymusic.constants.AodShowProgressKey
import com.mochyy.mochymusic.constants.AodShowThumbnailKey
import com.mochyy.mochymusic.constants.AodShowTimeLabelsKey
import com.mochyy.mochymusic.constants.AodTouchLockKey
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSliderRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.mochyy.mochymusic.utils.rememberPreference
import kotlin.math.roundToInt

const val AodSettingsRoute = "now_playing_settings/aod"

private val AodIcon = R.drawable.tune

/** a switch row bound to one AOD preference */
private fun aodToggle(key: Preferences.Key<Boolean>, default: Boolean, title: Int, desc: Int? = null): @Composable () -> Unit = {
    val (on, set) = rememberPreference(key, default)
    val label = stringResource(title)
    MuzoSwitchRow(
        // the old page keyed each row's settings-search highlight by its title string
        searchKey = label,
        title = label,
        checked = on,
        onCheckedChange = set,
        icon = AodIcon,
        description = desc?.let { stringResource(it) },
    )
}

@Composable
fun AodSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val (brightness, onBrightness) = rememberPreference(AodBrightnessKey, AodBrightnessDefault)
    val (timer, onTimer) = rememberPreference(AodAutoTimerSecondsKey, 0)

    MuzoSettingsPage(
        title = stringResource(R.string.aod_title),
        onBack = { navController.navigateUp() },
        backLabel = stringResource(R.string.settings_customisation_category),
    ) {
        com.mochyy.mochymusic.ui.screens.gesture.PortedPreviewHeader { com.mochyy.mochymusic.ui.screens.gesture.AodPreview() }
        Spacer(Modifier.height(16.dp))

        MuzoSectionHeading(stringResource(R.string.aod_title))
        MuzoGroup(
            listOf(
                aodToggle(AodEnabledKey, false, R.string.aod_enabled, R.string.aod_enabled_desc),
                {
                    MuzoRow(
                        title = stringResource(R.string.aod_open_system),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        icon = AodIcon,
                        description = stringResource(R.string.aod_open_system_desc),
                    )
                },
            ),
        )

        MuzoSectionHeading(stringResource(R.string.aod_section_screen))
        MuzoGroup(
            listOf(
                {
                    MuzoSliderRow(
                        title = stringResource(R.string.aod_brightness),
                        value = brightness,
                        onValueChange = onBrightness,
                        valueRange = 0.01f..1f,
                        valueText = "${(brightness * 100).roundToInt()}%",
                        icon = AodIcon,
                    )
                },
                aodToggle(AodAutoDimmingKey, true, R.string.aod_auto_dimming, R.string.aod_auto_dimming_desc),
                {
                    MuzoSliderRow(
                        title = stringResource(R.string.aod_auto_timer),
                        value = (timer / 60).toFloat(),
                        onValueChange = { onTimer(it.roundToInt() * 60) },
                        valueRange = 0f..120f,
                        valueText = if (timer == 0) stringResource(R.string.aod_auto_timer_off) else stringResource(R.string.aod_auto_timer_value, timer / 60),
                        icon = AodIcon,
                        steps = 23,
                    )
                },
                aodToggle(AodTouchLockKey, false, R.string.aod_touch_lock, R.string.aod_touch_lock_desc),
                aodToggle(AodPixelShiftKey, true, R.string.aod_pixel_shift, R.string.aod_pixel_shift_desc),
            ),
        )

        MuzoSectionHeading(stringResource(R.string.aod_section_show))
        MuzoGroup(
            listOf(
                aodToggle(AodShowThumbnailKey, true, R.string.aod_show_thumbnail),
                aodToggle(AodShowArtistKey, true, R.string.aod_show_artist),
                aodToggle(AodShowAlbumKey, false, R.string.aod_show_album),
                aodToggle(AodShowProgressKey, true, R.string.aod_show_progress),
                aodToggle(AodShowTimeLabelsKey, true, R.string.aod_show_time_labels),
                aodToggle(AodShowControlsKey, true, R.string.aod_show_controls),
                aodToggle(AodShowClockKey, true, R.string.aod_show_clock),
                aodToggle(AodShowBatteryKey, true, R.string.aod_show_battery),
            ),
        )
    }
}
