// mochy → settings → integrations: a row per service, always all of them, tapping one opens its own page

package com.mochyy.mochymusic.ui.screens.settings.integrations

import com.mochyy.mochymusic.ui.theme.Space
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.WorkOutGenresKey
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.backend.ServiceIntegrationBackend
import com.mochyy.mochymusic.constants.AccountNameKey
import com.mochyy.mochymusic.module.AccountState
import com.mochyy.mochymusic.module.ServiceIds
import com.mochyy.mochymusic.scrobble.ScrobbleSite
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState
import com.mochyy.mochymusic.ui.screens.devices.rememberDevicesLink
import com.mochyy.mochymusic.ui.screens.settings.importsync.YouTubeSyncRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordRoute
import com.mochyy.mochymusic.ui.screens.devices.showDeviceIntegration
import com.mochyy.mochymusic.ui.screens.settings.importsync.rememberYouTubeSignedIn
import com.mochyy.mochymusic.ui.screens.settings.integrations.apple.AppleMusicIntegrationRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.backup.BackupRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.navidrome.NavidromeIntegrationRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.spotify.SpotifyRoute

const val IntegrationsRoute = "integrations_settings"

// brand tile colours so round logos read as crisp tiles
private val YouTubeMusicRed = Color(0xFFFF0000)
private val AppleMusicPink = Color(0xFFFA233B)
private val SpotifyGreen = Color(0xFF1DB954)
private val NavidromeBlue = Color(0xFF0084FF)
// backup has no brand of its own, so its white cloud sits on a plain blue tile
private val BackupBlue = Color(0xFF2F7CF6)

@Composable
fun IntegrationsScreen(navController: NavController) {
    var refreshTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshTick++ }

    // device integration is a sheet over whatever page asked for it
    val sheets = LocalZoomOutOverlayState.current
    val devices = rememberDevicesLink()

    val (rpc) = rememberPreference(com.mochyy.mochymusic.constants.EnableDiscordRPCKey, false)
    val (listenBrainz) = rememberPreference(com.mochyy.mochymusic.constants.ListenBrainzEnabledKey, false)
    val lastFm = rememberScrobbleConnected(ScrobbleSite.LASTFM)
    val libreFm = rememberScrobbleConnected(ScrobbleSite.LIBREFM)
    val status: @Composable (Boolean) -> String = {
        stringResource(if (it) R.string.preview_status_connected else R.string.preview_status_not_connected)
    }

    val ytSignedIn = rememberYouTubeSignedIn()
    val ytName by rememberPreference(AccountNameKey, "")
    val appleMod = remember(refreshTick) { ServiceIntegrationBackend.module(ServiceIds.APPLE_MUSIC) }
    val appleState = remember(refreshTick) { appleMod?.accountState() }
    val appleProfile = remember(refreshTick) { appleMod?.profile() }
    val spotifyMod = remember(refreshTick) { ServiceIntegrationBackend.module(ServiceIds.SPOTIFY) }
    val spotifyState = remember(refreshTick) { spotifyMod?.accountState() }
    val spotifyProfile = remember(refreshTick) { spotifyMod?.profile() }
    val navidromeMod = remember(refreshTick) { ServiceIntegrationBackend.module(ServiceIds.NAVIDROME) }
    val navidromeState = remember(refreshTick) { navidromeMod?.accountState() }
    val navidromeProfile = remember(refreshTick) { navidromeMod?.profile() }

    val appleDesc = when {
        appleMod == null -> stringResource(R.string.integration_pack_not_installed)
        appleState is AccountState.SignedIn -> appleProfile?.region?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.integration_connected_as, it) }
            ?: stringResource(R.string.integration_connected)
        else -> stringResource(R.string.integration_apple_music_desc)
    }

    val spotifyDesc = when {
        spotifyMod == null -> stringResource(R.string.integration_pack_not_installed)
        spotifyState is AccountState.SignedIn -> spotifyProfile?.displayName?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.integration_connected_as, it) }
            ?: stringResource(R.string.integration_connected)
        else -> stringResource(R.string.integration_spotify_desc)
    }

    val navidromeDesc = when {
        navidromeMod == null -> stringResource(R.string.integration_pack_not_installed)
        navidromeState is AccountState.SignedIn -> navidromeProfile?.handle?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.integration_connected_as, it) }
            ?: stringResource(R.string.integration_connected)
        else -> stringResource(R.string.integration_navidrome_desc)
    }

    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage(
        title = stringResource(R.string.integrations),
        onBack = { navController.navigateUp() },
    ) {
        // the explainer under the page title, in the Mornye secondary colour
        androidx.compose.material3.Text(
            stringResource(R.string.integrations_explainer),
            color = com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens.Secondary,
            style = androidx.compose.ui.text.TextStyle(
                fontSize = com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens.RowSubtitleMedium,
                fontFamily = com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeFontFamily,
            ),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading(
            stringResource(R.string.integrations_section_sharing),
        )
        com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup(
            listOf(
                {
                    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow(
                        title = "Discord",
                        description = stringResource(if (rpc) R.string.preview_status_sharing else R.string.preview_status_off),
                        onClick = { navController.navigate(DiscordRoute) },
                    )
                },
            ),
        )
        com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading(
            stringResource(R.string.integrations_section_scrobbling),
        )
        com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup(
            listOf(
                {
                    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow(
                        title = ScrobbleSite.LASTFM.label,
                        description = status(lastFm),
                        onClick = { navController.navigate(scrobbleServiceRoute(ScrobbleSite.LASTFM)) },
                    )
                },
                {
                    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow(
                        title = ScrobbleSite.LIBREFM.label,
                        description = status(libreFm),
                        onClick = { navController.navigate(scrobbleServiceRoute(ScrobbleSite.LIBREFM)) },
                    )
                },
                {
                    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow(
                        title = "ListenBrainz",
                        description = status(listenBrainz),
                        onClick = { navController.navigate(ListenBrainzRoute) },
                    )
                },
                {
                    // the genres the stats page shows are asked of Last.fm, artist names only; the
                    // switch travels with the scrobbling services that share its account
                    var workOutGenres by rememberPreference(WorkOutGenresKey, defaultValue = true)
                    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow(
                        title = stringResource(R.string.work_out_genres),
                        description = stringResource(
                            if (workOutGenres) R.string.work_out_genres_on_desc else R.string.work_out_genres_off_desc,
                        ),
                        checked = workOutGenres,
                        onCheckedChange = { workOutGenres = it },
                    )
                },
            ),
        )
        com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading(
            stringResource(R.string.integrations_section_sync),
        )
        com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup(
            listOf(
                {
                    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow(
                        title = stringResource(R.string.module_youtube_name),
                        description = stringResource(R.string.preview_cat_sync),
                        onClick = { navController.navigate(YouTubeSyncRoute) },
                    )
                },
                {
                    // device integration opens as a sheet rather than its own page
                    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow(
                        title = stringResource(R.string.devices_title),
                        description = stringResource(R.string.preview_cat_devices),
                        onClick = { sheets.showDeviceIntegration(devices) },
                    )
                },
            ),
        )

        Spacer(Modifier.height(140.dp))
    }
}

@Composable
private fun rememberScrobbleConnected(site: ScrobbleSite): Boolean {
    val (enabled) = rememberPreference(site.enabledKey, false)
    val (session) = rememberPreference(site.sessionKey, "")
    return enabled && session.isNotBlank()
}
