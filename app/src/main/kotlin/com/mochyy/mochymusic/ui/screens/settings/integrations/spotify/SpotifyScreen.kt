package com.mochyy.mochymusic.ui.screens.settings.integrations.spotify

import com.mochyy.mochymusic.ui.theme.Space
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.canvas.SpotifyCanvasProvider
import com.mochyy.mochymusic.constants.SpotifyCanvasKey
import com.mochyy.mochymusic.importer.account.AccountService
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import android.webkit.CookieManager
import com.mochyy.mochymusic.ui.screens.settings.importsync.CaptureWebContent
import com.mochyy.mochymusic.ui.screens.settings.importsync.clearWebSession
import com.mochyy.mochymusic.ui.screens.settings.importsync.isSpotifyPostLoginUrl
import com.mochyy.mochymusic.ui.screens.settings.importsync.showBrowserSignInSheet
import com.mochyy.mochymusic.ui.screens.settings.integrations.IntegrationPageSubtitle
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordCard
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordCardTitle
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordColors
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordSectionTitle
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordSwitchCard
import com.mochyy.mochymusic.ui.screens.setup.onboarding.ProviderSquircle
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import com.mochyy.mochymusic.backend.CanvasBackend
import com.mochyy.mochymusic.backend.ServiceLinkResolver
import com.mochyy.mochymusic.constants.HomeSearchProviderKey
import com.mochyy.mochymusic.constants.PreferredShareLinkSourceKey
import com.mochyy.mochymusic.constants.SpotifyAutoSyncKey
import com.mochyy.mochymusic.constants.SpotifyClientModeKey
import com.mochyy.mochymusic.constants.SpotifySyncHistoryKey
import com.mochyy.mochymusic.constants.SpotifySyncLikesKey
import com.mochyy.mochymusic.constants.SpotifySyncPlaylistsKey
import com.mochyy.mochymusic.module.ServiceIds
import com.mochyy.mochymusic.ui.screens.settings.integrations.ServiceIntegrationPage

const val SpotifyRoute = "integrations_settings/spotify"

private val SpotifyGreen = Color(0xFF1DB954)

@Composable
fun SpotifyScreen(navController: NavController) {
    val context = LocalContext.current
    // the canvas lookup reads this same key, so no viewmodel needed here
    var signingIn by remember { mutableStateOf(false) }
    var signedIn by remember { mutableStateOf(false) }
    // the cookie store can wake the whole web view engine, so it's asked off the main thread
    LaunchedEffect(signingIn) {
        if (!signingIn) signedIn = withContext(Dispatchers.IO) { SpotifyCanvasProvider.signedInCookie() != null }
    }

    val overlay = LocalZoomOutOverlayState.current

    // spotify's own page in the sign-in sheet; closing it however it closes asks the cookie store again
    fun signIn() {
        val spotify = AccountService.SPOTIFY
        clearWebSession(spotify.webOrigins)
        signingIn = true
        overlay.showBrowserSignInSheet(
            title = { stringResource(R.string.spotify_canvas_sign_in) },
            icon = { ProviderSquircle(spotify, size = 38.dp) },
            startUrl = spotify.loginUrl.orEmpty(),
            onClosed = { signingIn = false },
        ) { onUrlChange, close, modifier ->
            val done = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
            CaptureWebContent(
                startUrl = spotify.loginUrl.orEmpty(),
                playerOrigins = spotify.playerOrigins,
                apiHosts = spotify.apiHosts,
                desktopSite = spotify.desktopSite,
                onHeader = { _, _, _ -> },
                onTick = { view ->
                    // wait until spotify finishes login redirects and sets sp_dc so 2fa or captcha steps aren't cut short
                    if (isSpotifyPostLoginUrl(view.url) && SpotifyCanvasProvider.signedInCookie() != null && done.compareAndSet(false, true)) {
                        CookieManager.getInstance().flush()
                        close()
                        SpotifyCanvasProvider.warmUp(context)
                    }
                },
                onExit = close,
                onUrlChange = onUrlChange,
                modifier = modifier,
            )
        }
    }

    val name = stringResource(R.string.integration_spotify_name)
    val (homeProvider, setHomeProvider) = rememberPreference(HomeSearchProviderKey, defaultValue = "")
    val (legacySpotifyMode, setLegacySpotifyMode) = rememberPreference(SpotifyClientModeKey, defaultValue = false)
    val (preferredLinkSource, setPreferredLinkSource) = rememberPreference(
        PreferredShareLinkSourceKey,
        defaultValue = ServiceLinkResolver.SOURCE_AUTO,
    )
    val (canvasEnabled, setCanvasEnabled) = rememberPreference(SpotifyCanvasKey, defaultValue = false)
    val (autoSync, setAutoSync) = rememberPreference(SpotifyAutoSyncKey, defaultValue = true)
    val (syncHistory, setSyncHistory) = rememberPreference(SpotifySyncHistoryKey, defaultValue = true)
    val (syncLikes, setSyncLikes) = rememberPreference(SpotifySyncLikesKey, defaultValue = true)
    val (syncPlaylists, setSyncPlaylists) = rememberPreference(SpotifySyncPlaylistsKey, defaultValue = true)

    val isSpotifyHomeActive = homeProvider == ServiceIds.SPOTIFY || (homeProvider.isBlank() && legacySpotifyMode)

    ServiceIntegrationPage(
        serviceId = ServiceIds.SPOTIFY,
        title = name,
        subtitle = stringResource(R.string.spotify_integration_subtitle),
        packHighlights = stringResource(R.string.spotify_pack_highlights),
        brandIcon = R.drawable.provider_spotify,
        brandTint = SpotifyGreen,
        navController = navController,
        extraContent = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscordSectionTitle(stringResource(R.string.svc_home_search_section))
                DiscordSwitchCard(
                    title = stringResource(R.string.svc_use_for_home_search_title, name),
                    description = stringResource(R.string.svc_use_for_home_search_desc, name),
                    checked = isSpotifyHomeActive,
                    onCheckedChange = { on ->
                        setHomeProvider(if (on) ServiceIds.SPOTIFY else "")
                        setLegacySpotifyMode(on)
                    },
                )
                DiscordSwitchCard(
                    title = stringResource(R.string.spotify_copy_links_title),
                    description = stringResource(R.string.spotify_copy_links_desc),
                    checked = preferredLinkSource == ServiceLinkResolver.SOURCE_SPOTIFY,
                    onCheckedChange = { on ->
                        setPreferredLinkSource(
                            if (on) ServiceLinkResolver.SOURCE_SPOTIFY else ServiceLinkResolver.SOURCE_AUTO,
                        )
                    },
                )
                DiscordSwitchCard(
                    title = stringResource(R.string.spotify_canvas_use),
                    description = stringResource(R.string.spotify_canvas_use_desc),
                    checked = canvasEnabled,
                    onCheckedChange = { on ->
                        setCanvasEnabled(on)
                        if (on) CanvasBackend.warmUp()
                    },
                )

                DiscordSectionTitle(stringResource(R.string.svc_sync_section_title))
                DiscordSwitchCard(
                    title = stringResource(R.string.svc_sync_auto_title),
                    description = stringResource(R.string.svc_sync_auto_desc),
                    checked = autoSync,
                    onCheckedChange = setAutoSync,
                )
                DiscordSwitchCard(
                    title = stringResource(R.string.svc_sync_history_title),
                    description = stringResource(R.string.svc_sync_history_desc),
                    checked = syncHistory,
                    onCheckedChange = setSyncHistory,
                )
                DiscordSwitchCard(
                    title = stringResource(R.string.svc_sync_likes_title),
                    description = stringResource(R.string.svc_sync_likes_desc),
                    checked = syncLikes,
                    onCheckedChange = setSyncLikes,
                )
                DiscordSwitchCard(
                    title = stringResource(R.string.svc_sync_playlists_title),
                    description = stringResource(R.string.svc_sync_playlists_desc),
                    checked = syncPlaylists,
                    onCheckedChange = setSyncPlaylists,
                )

                // sora's own canvas account, the fork's spotify canvas provider with its web sign-in
                DiscordSectionTitle(stringResource(R.string.spotify_canvas_account))
                DiscordCard {
                    DiscordCardTitle(stringResource(if (signedIn) R.string.spotify_canvas_signed_in else R.string.spotify_canvas_signed_out))
                }
                Spacer(Modifier.height(12.dp))
                AccountButton(
                    signedIn = signedIn,
                    onSignIn = ::signIn,
                    onSignOut = {
                        clearWebSession(AccountService.SPOTIFY.webOrigins)
                        SpotifyCanvasProvider.forget()
                        signedIn = false
                    },
                )
                Text(
                    text = stringResource(R.string.spotify_canvas_note),
                    color = DiscordColors.Secondary,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, start = Space.s, end = Space.s),
                )
            }
        },
    )
}

@Composable
private fun AccountButton(signedIn: Boolean, onSignIn: () -> Unit, onSignOut: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(CircleShape)
            .background(if (signedIn) DiscordColors.Card else Color.White)
            .clickable(onClick = if (signedIn) onSignOut else onSignIn),
    ) {
        Text(
            text = stringResource(if (signedIn) R.string.spotify_canvas_sign_out else R.string.spotify_canvas_sign_in),
            color = if (signedIn) Color.White else Color.Black,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
