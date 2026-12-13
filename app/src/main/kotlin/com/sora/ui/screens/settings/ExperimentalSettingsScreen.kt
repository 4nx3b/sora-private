package com.sora.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import com.sora.ui.screens.settings.mornye.MornyeSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.sora.R
import com.sora.constants.CrossmixTestToolsKey
import com.sora.constants.ForcePlaybackKey
import com.sora.constants.ShowStreamSourceToastKey
import com.sora.constants.ForceYtBackdropBlur1500Key
import com.sora.constants.HapticFocus
import com.sora.constants.HapticFocusKey
import com.sora.constants.HapticSensitivity
import com.sora.constants.MusicHapticsEnabledKey
import com.sora.constants.MusicHapticsSensitivityKey
import com.sora.constants.SetupCompletedKey
import com.sora.ui.component.LocalBottomSheetPageState
import com.sora.ui.component.SettingsGroup
import com.sora.ui.component.MuzoItemsGroup
import com.sora.ui.component.SettingsGroupStyle
import com.sora.ui.component.SettingsItem
import com.sora.ui.screens.recap.showRewarpStory
import com.sora.utils.dataStore
import com.sora.utils.rememberEnumPreference
import com.sora.utils.rememberPreference
import com.sora.constants.SimulateForkKey
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperimentalSettingsScreen(navController: NavController) {
    val (musicHapticsEnabled, onMusicHapticsEnabledChange) = rememberPreference(MusicHapticsEnabledKey, defaultValue = false)
    val (musicHapticsSensitivity, onMusicHapticsSensitivityChange) = rememberEnumPreference(MusicHapticsSensitivityKey, defaultValue = HapticSensitivity.MEDIUM)
    val (hapticFocus, onHapticFocusChange) = rememberEnumPreference(HapticFocusKey, defaultValue = HapticFocus.VIBE)
    val (showBigDiscStyles, onShowBigDiscStylesChange) = rememberPreference(
        com.sora.constants.ShowBigDiscStylesKey,
        defaultValue = false,
    )
    val (forceRecap, onForceRecapChange) = rememberPreference(
        com.sora.constants.ForceMonthlyRecapKey,
        defaultValue = false,
    )
    val (forceYtBackdropBlur1500, onForceYtBackdropBlur1500Change) = rememberPreference(
        ForceYtBackdropBlur1500Key,
        defaultValue = false,
    )

    val (crossmixTestTools, onCrossmixTestToolsChange) = rememberPreference(
        CrossmixTestToolsKey,
        defaultValue = false,
    )
    val crossmixTools = crossmixTestItems(isVisible = crossmixTestTools)
    val (sourceBanner, onSourceBannerChange) = rememberPreference(ShowStreamSourceToastKey, defaultValue = false)
    val (forcePlayback, onForcePlaybackChange) = rememberPreference(ForcePlaybackKey, defaultValue = false)
    val (simulateFork, onSimulateForkChange) = rememberPreference(SimulateForkKey, defaultValue = false)
    val (streamBackend, onStreamBackendChange) = rememberEnumPreference(
        com.sora.constants.StreamBackendKey,
        defaultValue = com.sora.constants.StreamBackend.INNERTUBEX,
    )
    val streamBackendTitle = stringResource(R.string.experimental_stream_backend)
    // off by default: the whole app stays upright until the wide layout is ready
    val (landscapeUnlocked, onLandscapeUnlockedChange) = rememberPreference(
        com.sora.constants.LandscapeUnlockedKey,
        defaultValue = false,
    )
    val unlockLandscapeTitle = stringResource(R.string.experimental_unlock_landscape)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = LocalBottomSheetPageState.current

    com.sora.ui.screens.settings.muzostyle.MuzoSettingsPage(
        title = stringResource(R.string.experimental_settings_title),
        onBack = { navController.navigateUp() },
    ) {
            MuzoItemsGroup(
                style = SettingsGroupStyle.Grouped,
                items = buildList {
                    if (com.sora.BuildConfig.DEBUG) {
                        add(
                            SettingsItem(
                                title = { Text(stringResource(R.string.debug_crash_now)) },
                                descriptionText = stringResource(R.string.debug_crash_now_desc),
                                icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.info),
                                iconShape = androidx.compose.foundation.shape.CircleShape,
                                onClick = { throw RuntimeException("forced crash test") },
                            )
                        )
                    }
                    add(
                        SettingsItem(
                            title = { Text(unlockLandscapeTitle) },
                            highlightKey = unlockLandscapeTitle,
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.screen_rotation),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { onLandscapeUnlockedChange(!landscapeUnlocked) },
                            trailingContent = {
                                MornyeSwitch(checked = landscapeUnlocked, onCheckedChange = onLandscapeUnlockedChange)
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_import_sync_title)) },
                            highlightKey = "Import & sync",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.sync),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { navController.navigate(com.sora.ui.screens.settings.importsync.ImportSyncRoute) }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_crossmix_tools_title)) },
                            highlightKey = "Crossmix test tools",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.graphic_eq),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { onCrossmixTestToolsChange(!crossmixTestTools) },
                            trailingContent = {
                                MornyeSwitch(
                                    checked = crossmixTestTools,
                                    onCheckedChange = onCrossmixTestToolsChange,
                                )
                            }
                        )
                    )
                    crossmixTools.forEach { add(it.copy(isSubOption = true)) }
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_show_stream_source_title)) },
                            highlightKey = "Show where songs play from",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.info),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { onSourceBannerChange(!sourceBanner) },
                            trailingContent = {
                                MornyeSwitch(checked = sourceBanner, onCheckedChange = onSourceBannerChange)
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(streamBackendTitle) },
                            highlightKey = streamBackendTitle,
                            description = {
                                Text(
                                    stringResource(
                                        when (streamBackend) {
                                            com.sora.constants.StreamBackend.INNERTUBEX -> R.string.experimental_stream_backend_innertubex
                                            com.sora.constants.StreamBackend.CLASSIC -> R.string.experimental_stream_backend_classic
                                        }
                                    )
                                )
                            },
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.key),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = {
                                onStreamBackendChange(
                                    when (streamBackend) {
                                        com.sora.constants.StreamBackend.INNERTUBEX -> com.sora.constants.StreamBackend.CLASSIC
                                        com.sora.constants.StreamBackend.CLASSIC -> com.sora.constants.StreamBackend.INNERTUBEX
                                    }
                                )
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_force_playback_title)) },
                            highlightKey = "Force playback",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.play),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { onForcePlaybackChange(!forcePlayback) },
                            trailingContent = {
                                MornyeSwitch(checked = forcePlayback, onCheckedChange = onForcePlaybackChange)
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_simulate_fork_title)) },
                            highlightKey = "Pretend to be a fork",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.lock),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { onSimulateForkChange(!simulateFork) },
                            trailingContent = {
                                MornyeSwitch(checked = simulateFork, onCheckedChange = onSimulateForkChange)
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_force_yt_blur_title)) },
                            highlightKey = "Force 1500 px YouTube blur",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.tune),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { onForceYtBackdropBlur1500Change(!forceYtBackdropBlur1500) },
                            trailingContent = {
                                MornyeSwitch(
                                    checked = forceYtBackdropBlur1500,
                                    onCheckedChange = onForceYtBackdropBlur1500Change,
                                )
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_force_recap_title)) },
                            highlightKey = "Force show monthly recap",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.history),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { onForceRecapChange(!forceRecap) },
                            trailingContent = {
                                MornyeSwitch(
                                    checked = forceRecap,
                                    onCheckedChange = onForceRecapChange,
                                )
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_rewarp_title)) },
                            highlightKey = "Rewarp",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.ic_mochy_mark),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { sheetState.showRewarpStory(anytime = true) },
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_big_disc_title)) },
                            highlightKey = "Big disc cover styles",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.album),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { onShowBigDiscStylesChange(!showBigDiscStyles) },
                            trailingContent = {
                                MornyeSwitch(
                                    checked = showBigDiscStyles,
                                    onCheckedChange = onShowBigDiscStylesChange,
                                )
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_music_haptics_title)) },
                            highlightKey = "Music haptics",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.music_note),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { onMusicHapticsEnabledChange(!musicHapticsEnabled) },
                            trailingContent = {
                                MornyeSwitch(checked = musicHapticsEnabled, onCheckedChange = onMusicHapticsEnabledChange)
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_haptic_sensitivity_title)) },
                            description = {
                                Text(
                                    when (musicHapticsSensitivity) {
                                        HapticSensitivity.LOW -> stringResource(R.string.experimental_haptic_sensitivity_low)
                                        HapticSensitivity.MEDIUM -> stringResource(R.string.experimental_haptic_sensitivity_medium)
                                        HapticSensitivity.HIGH -> stringResource(R.string.experimental_haptic_sensitivity_high)
                                    }
                                )
                            },
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.sliders),
                            iconShape = com.sora.ui.theme.CircleShape,
                            enabled = musicHapticsEnabled,
                            onClick = {
                                onMusicHapticsSensitivityChange(
                                    when (musicHapticsSensitivity) {
                                        HapticSensitivity.LOW -> HapticSensitivity.MEDIUM
                                        HapticSensitivity.MEDIUM -> HapticSensitivity.HIGH
                                        HapticSensitivity.HIGH -> HapticSensitivity.LOW
                                    }
                                )
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_haptic_focus_title)) },
                            description = {
                                Text(
                                    when (hapticFocus) {
                                        HapticFocus.BALANCE -> stringResource(R.string.experimental_haptic_focus_balance)
                                        HapticFocus.VOCAL -> stringResource(R.string.experimental_haptic_focus_vocal)
                                        HapticFocus.VIBE -> stringResource(R.string.experimental_haptic_focus_vibe)
                                        HapticFocus.BASS -> stringResource(R.string.experimental_haptic_focus_bass)
                                    }
                                )
                            },
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.equalizer),
                            iconShape = com.sora.ui.theme.CircleShape,
                            enabled = musicHapticsEnabled,
                            onClick = {
                                onHapticFocusChange(
                                    when (hapticFocus) {
                                        HapticFocus.BALANCE -> HapticFocus.VOCAL
                                        HapticFocus.VOCAL -> HapticFocus.VIBE
                                        HapticFocus.VIBE -> HapticFocus.BASS
                                        HapticFocus.BASS -> HapticFocus.BALANCE
                                    }
                                )
                            }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_cipher_title)) },
                            highlightKey = "Cipher",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.key),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { navController.navigate("cipher_settings") }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_playback_diagnostics_title)) },
                            highlightKey = "Playback diagnostics",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.info),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = { navController.navigate("playback_diagnostics") }
                        )
                    )
                    add(
                        SettingsItem(
                            title = { Text(stringResource(R.string.experimental_repeat_setup_title)) },
                            highlightKey = "Repeat initial setup",
                            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.restore),
                            iconShape = com.sora.ui.theme.CircleShape,
                            onClick = {
                                coroutineScope.launch {
                                    context.dataStore.updateData { prefs ->
                                        prefs.toMutablePreferences().apply {
                                            set(SetupCompletedKey, false)
                                        }
                                    }
                                }
                            }
                        )
                    )
                }
            )
    }
}
