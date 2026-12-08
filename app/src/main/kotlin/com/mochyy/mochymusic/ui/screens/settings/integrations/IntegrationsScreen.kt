// mochy -> settings -> integrations, on the Muzo-style kit (muzostyle, measured from the user's Muzo screenshot):
// large title and explainer, then one Services group with a row per service (Set up / Connect / Connected), the
// genres switch and a footer note. Every destination the old page opened is kept.

package com.mochyy.mochymusic.ui.screens.settings.integrations

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.WorkOutGenresKey
import com.mochyy.mochymusic.scrobble.ScrobbleSite
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState
import com.mochyy.mochymusic.ui.screens.devices.rememberDevicesLink
import com.mochyy.mochymusic.ui.screens.devices.showDeviceIntegration
import com.mochyy.mochymusic.ui.screens.settings.importsync.YouTubeSyncRoute
import com.mochyy.mochymusic.ui.screens.settings.importsync.rememberYouTubeSignedIn
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordRoute
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoFooterNote
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.mochyy.mochymusic.utils.rememberPreference

const val IntegrationsRoute = "integrations_settings"

@Composable
fun IntegrationsScreen(navController: NavController) {
    // device integration is a sheet over whatever page asked for it
    val sheets = LocalZoomOutOverlayState.current
    val devices = rememberDevicesLink()

    val (rpc) = rememberPreference(com.mochyy.mochymusic.constants.EnableDiscordRPCKey, false)
    val (listenBrainz) = rememberPreference(com.mochyy.mochymusic.constants.ListenBrainzEnabledKey, false)
    val lastFm = rememberScrobbleConnected(ScrobbleSite.LASTFM)
    val libreFm = rememberScrobbleConnected(ScrobbleSite.LIBREFM)
    val ytSignedIn = rememberYouTubeSignedIn()
    var workOutGenres by rememberPreference(WorkOutGenresKey, defaultValue = true)

    val connected = stringResource(R.string.preview_status_connected)
    val setUp = stringResource(R.string.muzo_settings_set_up)
    val connect = stringResource(R.string.muzo_settings_connect)

    MuzoSettingsPage(
        title = stringResource(R.string.integrations),
        onBack = { navController.navigateUp() },
        largeTitle = stringResource(R.string.integrations),
        explainer = stringResource(R.string.integrations_explainer),
    ) {
        MuzoSectionHeading(stringResource(R.string.muzo_settings_section_services))
        MuzoGroup(listOf<@Composable () -> Unit>(
            {
                MuzoRow(
                    stringResource(R.string.module_youtube_name),
                    { navController.navigate(YouTubeSyncRoute) },
                    icon = R.drawable.music_note,
                    description = stringResource(R.string.muzo_settings_youtube_desc),
                    value = if (ytSignedIn) connected else setUp,
                )
            },
            {
                MuzoRow(
                    "Discord",
                    { navController.navigate(DiscordRoute) },
                    icon = R.drawable.discord,
                    description = stringResource(R.string.muzo_settings_discord_desc),
                    value = if (rpc) connected else connect,
                )
            },
            {
                MuzoRow(
                    ScrobbleSite.LASTFM.label,
                    { navController.navigate(scrobbleServiceRoute(ScrobbleSite.LASTFM)) },
                    icon = R.drawable.integration_lastfm_wordmark,
                    description = stringResource(R.string.muzo_settings_scrobble_desc),
                    value = if (lastFm) connected else connect,
                )
            },
            {
                MuzoRow(
                    ScrobbleSite.LIBREFM.label,
                    { navController.navigate(scrobbleServiceRoute(ScrobbleSite.LIBREFM)) },
                    icon = R.drawable.music_note,
                    description = stringResource(R.string.muzo_settings_scrobble_desc),
                    value = if (libreFm) connected else connect,
                )
            },
            {
                MuzoRow(
                    "ListenBrainz",
                    { navController.navigate(ListenBrainzRoute) },
                    icon = R.drawable.integration_listenbrainz,
                    description = stringResource(R.string.muzo_settings_scrobble_desc),
                    value = if (listenBrainz) connected else connect,
                )
            },
            {
                MuzoRow(
                    stringResource(R.string.devices_title),
                    { sheets.showDeviceIntegration(devices) },
                    icon = R.drawable.cast,
                    value = setUp,
                )
            },
        ))
        // the genres the stats page shows are asked of Last.fm, artist names only
        MuzoGroup(listOf<@Composable () -> Unit>(
            {
                MuzoSwitchRow(
                    stringResource(R.string.work_out_genres),
                    checked = workOutGenres,
                    onCheckedChange = { workOutGenres = it },
                    icon = R.drawable.music_note,
                    description = stringResource(
                        if (workOutGenres) R.string.work_out_genres_on_desc else R.string.work_out_genres_off_desc,
                    ),
                )
            },
        ))
        MuzoFooterNote(stringResource(R.string.muzo_settings_integrations_footer))
    }
}

@Composable
private fun rememberScrobbleConnected(site: ScrobbleSite): Boolean {
    val (enabled) = rememberPreference(site.enabledKey, false)
    val (session) = rememberPreference(site.sessionKey, "")
    return enabled && session.isNotBlank()
}
