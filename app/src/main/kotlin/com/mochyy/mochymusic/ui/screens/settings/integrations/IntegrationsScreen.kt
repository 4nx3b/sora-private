// mochy → settings → integrations: a row per service, always all of them, tapping one opens its own page

package com.mochyy.mochymusic.ui.screens.settings.integrations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import com.mochyy.mochymusic.ui.screens.gesture.PreviewCard
import com.mochyy.mochymusic.ui.screens.settings.previews.DevicesPreview
import com.mochyy.mochymusic.ui.screens.settings.previews.DiscordPreview
import com.mochyy.mochymusic.ui.screens.settings.previews.ListenBrainzPreview
import com.mochyy.mochymusic.ui.screens.settings.previews.ScrobblePreview
import com.mochyy.mochymusic.ui.screens.settings.previews.YouTubeSyncPreview
import com.mochyy.mochymusic.constants.WorkOutGenresKey
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.backend.ServiceIntegrationBackend
import com.mochyy.mochymusic.constants.AccountNameKey
import com.mochyy.mochymusic.module.AccountState
import com.mochyy.mochymusic.module.ServiceIds
import com.mochyy.mochymusic.scrobble.ScrobbleSite
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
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

    SubSettingsScaffold(
        title = stringResource(R.string.integrations),
        onBack = { navController.navigateUp() },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // upstream's new services, as plain rows: apple music, spotify, navidrome and backup
            IntegrationRow(
                name = stringResource(R.string.integration_apple_music_name),
                description = appleDesc,
                icon = R.drawable.provider_apple_music,
                iconBackground = AppleMusicPink,
                onClick = { navController.navigate(AppleMusicIntegrationRoute) },
            )
            IntegrationRow(
                name = stringResource(R.string.integration_spotify_name),
                description = spotifyDesc,
                icon = R.drawable.provider_spotify,
                iconBackground = SpotifyGreen,
                onClick = { navController.navigate(SpotifyRoute) },
            )
            IntegrationRow(
                name = stringResource(R.string.integration_navidrome_name),
                description = navidromeDesc,
                icon = R.drawable.provider_navidrome,
                iconBackground = NavidromeBlue,
                onClick = { navController.navigate(NavidromeIntegrationRoute) },
            )
            IntegrationRow(
                name = stringResource(R.string.integration_backup_name),
                description = stringResource(R.string.integration_backup_desc),
                icon = R.drawable.backup,
                iconBackground = BackupBlue,
                iconPadding = 7.dp,
                onClick = { navController.navigate(BackupRoute) },
            )

            // sora's own preview cards, the fork's design with live previews
            PreviewCard(
                category = stringResource(if (rpc) R.string.preview_status_sharing else R.string.preview_status_off),
                title = "Discord",
                onClick = { navController.navigate(DiscordRoute) },
            ) { DiscordPreview() }
            PreviewCard(
                category = status(lastFm),
                title = ScrobbleSite.LASTFM.label,
                onClick = { navController.navigate(scrobbleServiceRoute(ScrobbleSite.LASTFM)) },
            ) { ScrobblePreview(ScrobbleSite.LASTFM) }
            PreviewCard(
                category = status(libreFm),
                title = ScrobbleSite.LIBREFM.label,
                onClick = { navController.navigate(scrobbleServiceRoute(ScrobbleSite.LIBREFM)) },
            ) { ScrobblePreview(ScrobbleSite.LIBREFM) }
            PreviewCard(
                category = status(listenBrainz),
                title = "ListenBrainz",
                onClick = { navController.navigate(ListenBrainzRoute) },
            ) { ListenBrainzPreview() }
            // the genres the stats page shows are asked of Last.fm, artist names only; the
            // switch travels with the scrobbling services that share its account
            var workOutGenres by rememberPreference(WorkOutGenresKey, defaultValue = true)
            IntegrationSwitchRow(
                name = stringResource(R.string.work_out_genres),
                description = stringResource(
                    if (workOutGenres) R.string.work_out_genres_on_desc else R.string.work_out_genres_off_desc,
                ),
                icon = R.drawable.music_note,
                checked = workOutGenres,
                onCheckedChange = { workOutGenres = it },
            )
            PreviewCard(
                category = stringResource(R.string.preview_cat_sync),
                title = stringResource(R.string.module_youtube_name),
                onClick = { navController.navigate(YouTubeSyncRoute) },
            ) { YouTubeSyncPreview() }
            // device integration opens as a sheet rather than its own page
            PreviewCard(
                category = stringResource(R.string.preview_cat_devices),
                title = stringResource(R.string.devices_title),
                onClick = { sheets.showDeviceIntegration(devices) },
            ) { DevicesPreview() }
        }

        Spacer(Modifier.height(140.dp))
    }
}

@Composable
private fun rememberScrobbleConnected(site: ScrobbleSite): Boolean {
    val (enabled) = rememberPreference(site.enabledKey, false)
    val (session) = rememberPreference(site.sessionKey, "")
    return enabled && session.isNotBlank()
}
