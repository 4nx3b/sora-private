// the last.fm or libre.fm page: every song that counts is scrobbled, and offline plays wait for a network. On the muzostyle kit.

package com.mochyy.mochymusic.ui.screens.settings.integrations

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.LastFMUseNowPlaying
import com.mochyy.mochymusic.constants.LastFMUseSendLikes
import com.mochyy.mochymusic.constants.ScrobbleDelayPercentKey
import com.mochyy.mochymusic.constants.ScrobbleDelaySecondsKey
import com.mochyy.mochymusic.constants.ScrobbleMinSongDurationKey
import com.mochyy.mochymusic.scrobble.ScrobbleTimer
import com.mochyy.mochymusic.scrobble.ScrobbleSite
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState
import com.mochyy.mochymusic.ui.component.PopupSheetHandle
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.IntegrationsViewModel

const val ScrobbleServiceRoute = "integrations_settings/scrobble/{site}"

fun scrobbleServiceRoute(site: ScrobbleSite) = "integrations_settings/scrobble/${site.name}"

@Composable
fun ScrobbleServiceScreen(
    navController: NavController,
    site: ScrobbleSite,
    viewModel: IntegrationsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val overlay = LocalZoomOutOverlayState.current
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val sendResult by viewModel.sendResult.collectAsStateWithLifecycle()
    val (nowPlaying, onNowPlayingChange) = rememberPreference(LastFMUseNowPlaying, defaultValue = true)
    val (sendLikes, onSendLikesChange) = rememberPreference(LastFMUseSendLikes, defaultValue = false)
    val (minDuration, onMinDurationChange) = rememberPreference(ScrobbleMinSongDurationKey, defaultValue = ScrobbleTimer.DEFAULT_MIN_SONG_SECONDS)
    val (delayPercent, onDelayPercentChange) = rememberPreference(ScrobbleDelayPercentKey, defaultValue = ScrobbleTimer.DEFAULT_PLAYED_FRACTION)
    val (delaySeconds, onDelaySecondsChange) = rememberPreference(ScrobbleDelaySecondsKey, defaultValue = ScrobbleTimer.DEFAULT_MAX_WAIT_SECONDS)

    LaunchedEffect(sendResult) {
        sendResult?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearSendResult()
        }
    }

    fun signIn() {
        var sheet: PopupSheetHandle? = null
        sheet = overlay.showWithHandle {
            ScrobbleSignInContent(
                site = site,
                viewModel = viewModel,
                onSignedIn = { name ->
                    sheet?.dismiss()
                    Toast.makeText(context, context.getString(R.string.scrobble_signed_in, site.label, name), Toast.LENGTH_LONG).show()
                },
            )
        }
    }

    MuzoSettingsPage(
        title = site.label,
        onBack = { navController.navigateUp() },
        backLabel = stringResource(R.string.integrations),
    ) {
        IntegrationPageSubtitle(stringResource(R.string.scrobble_page_subtitle))
        ScrobbleAccountGroup(
            site = site,
            username = accounts[site],
            onSignIn = ::signIn,
            onSignOut = { viewModel.signOut(site) },
        )
        Spacer(Modifier.height(16.dp))

        // shared by both services, so it reads the same on either page
        val nowPlayingTitle = stringResource(R.string.scrobble_now_playing)
        val sendLikesTitle = stringResource(R.string.scrobble_send_likes)
        MuzoSectionHeading(stringResource(R.string.scrobble_while_listening))
        MuzoGroup(
            listOfNotNull(
                @Composable {
                    MuzoSwitchRow(
                        title = nowPlayingTitle,
                        checked = nowPlaying,
                        onCheckedChange = onNowPlayingChange,
                        icon = R.drawable.music_note,
                        searchKey = "Now Playing",
                    )
                },
                @Composable {
                    MuzoSwitchRow(
                        title = sendLikesTitle,
                        checked = sendLikes,
                        onCheckedChange = onSendLikesChange,
                        icon = R.drawable.favorite,
                        searchKey = "Send likes",
                    )
                },
                if (pending > 0) {
                    @Composable {
                        MuzoRow(
                            title = pluralStringResource(R.plurals.scrobble_plays_waiting, pending, pending),
                            icon = R.drawable.cloud,
                            onClick = viewModel::sendNow,
                        )
                    }
                } else null,
            ),
        )

        // the rule a play must meet before it counts, Last.fm's own; ListenBrainz shares the same sliders
        ScrobbleTimingGroup(
            minDuration = minDuration,
            onMinDuration = onMinDurationChange,
            delayPercent = delayPercent,
            onDelayPercent = onDelayPercentChange,
            delaySeconds = delaySeconds,
            onDelaySeconds = onDelaySecondsChange,
        )

        Spacer(Modifier.height(140.dp))
    }
}

/** sign in, or once signed in: scrobbling on or paused, the profile, and sign out */
@Composable
private fun ScrobbleAccountGroup(
    site: ScrobbleSite,
    username: String?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val (enabled, onEnabledChange) = rememberPreference(site.enabledKey, defaultValue = true)
    val uriHandler = LocalUriHandler.current
    val rows: List<@Composable () -> Unit> = if (username == null) {
        listOf(
            {
                MuzoRow(
                    title = stringResource(R.string.scrobble_sign_in_title, site.label),
                    description = if (site.backend.isConfigured) null else stringResource(R.string.scrobble_not_set_up),
                    icon = R.drawable.login,
                    enabled = site.backend.isConfigured,
                    searchKey = site.label,
                    onClick = onSignIn,
                )
            },
        )
    } else {
        listOf(
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.scrobble_to, site.label),
                    description = stringResource(
                        if (enabled) R.string.scrobble_signed_in_as else R.string.scrobble_paused_signed_in_as,
                        username,
                    ),
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    icon = R.drawable.music_history,
                    searchKey = site.label,
                )
            },
            {
                MuzoRow(
                    title = stringResource(R.string.scrobble_open_profile),
                    icon = R.drawable.web_link,
                    onClick = { uriHandler.openUri(site.profileUrl(username)) },
                )
            },
            {
                MuzoRow(
                    title = stringResource(R.string.scrobble_sign_out),
                    icon = R.drawable.logout,
                    showChevron = false,
                    onClick = onSignOut,
                )
            },
        )
    }
    MuzoSectionHeading(stringResource(R.string.scrobble_account))
    MuzoGroup(rows)
}
