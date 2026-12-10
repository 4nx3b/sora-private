// The ListenBrainz page, ported from the design in the screenshots: a user token instead of a
// sign-in, scrobbling on its own rules — a playing-now when a song starts, a listen whenever one
// runs to its end — the first-artist-only switch, and the timing sliders Last.fm's services read,
// shared here because this is the scrobbling home. On the muzostyle kit.

package com.mochyy.mochymusic.ui.screens.settings.integrations

import com.mochyy.mochymusic.ui.screens.settings.previews.ListenBrainzPreview
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.ListenBrainzEnabledKey
import com.mochyy.mochymusic.constants.ListenBrainzPrimaryArtistOnlyKey
import com.mochyy.mochymusic.constants.ListenBrainzTokenKey
import com.mochyy.mochymusic.constants.ScrobbleDelayPercentKey
import com.mochyy.mochymusic.constants.ScrobbleDelaySecondsKey
import com.mochyy.mochymusic.constants.ScrobbleMinSongDurationKey
import com.mochyy.mochymusic.scrobble.ScrobbleTimer
import com.mochyy.mochymusic.ui.component.TextFieldDialog
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSliderRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.mochyy.mochymusic.utils.rememberPreference
import kotlin.math.roundToInt

const val ListenBrainzRoute = "integrations_settings/listenbrainz"

@Composable
fun ListenBrainzScreen(navController: NavController) {
    val (enabled, setEnabled) = rememberPreference(ListenBrainzEnabledKey, defaultValue = false)
    val (token, setToken) = rememberPreference(ListenBrainzTokenKey, defaultValue = "")
    val (primaryOnly, setPrimaryOnly) = rememberPreference(ListenBrainzPrimaryArtistOnlyKey, defaultValue = false)
    val (minDuration, setMinDuration) = rememberPreference(ScrobbleMinSongDurationKey, defaultValue = ScrobbleTimer.DEFAULT_MIN_SONG_SECONDS)
    val (delayPercent, setDelayPercent) = rememberPreference(ScrobbleDelayPercentKey, defaultValue = ScrobbleTimer.DEFAULT_PLAYED_FRACTION)
    val (delaySeconds, setDelaySeconds) = rememberPreference(ScrobbleDelaySecondsKey, defaultValue = ScrobbleTimer.DEFAULT_MAX_WAIT_SECONDS)
    var tokenDialog by remember { mutableStateOf(false) }
    val connected = token.isNotBlank()

    MuzoSettingsPage(
        title = "ListenBrainz",
        onBack = { navController.navigateUp() },
        backLabel = stringResource(R.string.integrations),
    ) {
        com.mochyy.mochymusic.ui.screens.gesture.PortedPreviewHeader { ListenBrainzPreview() }
        Spacer(Modifier.height(16.dp))
        MuzoSectionHeading(stringResource(R.string.scrobble_account))
        MuzoGroup(
            listOf(
                {
                    MuzoRow(
                        title = if (connected) stringResource(R.string.listenbrainz_connected) else stringResource(R.string.listenbrainz_enter_token),
                        description = if (connected) stringResource(R.string.listenbrainz_connected_desc) else stringResource(R.string.listenbrainz_enter_token_desc),
                        icon = R.drawable.login,
                        onClick = { tokenDialog = true },
                    )
                },
                {
                    MuzoSwitchRow(
                        title = stringResource(R.string.scrobble_to, "ListenBrainz"),
                        description = stringResource(if (enabled) R.string.scrobble_listening_desc else R.string.scrobble_paused_desc),
                        checked = enabled && connected,
                        onCheckedChange = setEnabled,
                        icon = R.drawable.music_history,
                        enabled = connected,
                    )
                },
                {
                    MuzoSwitchRow(
                        title = stringResource(R.string.scrobble_primary_artist_only),
                        description = stringResource(R.string.scrobble_primary_artist_only_subtitle),
                        checked = primaryOnly,
                        onCheckedChange = setPrimaryOnly,
                        icon = R.drawable.music_note,
                        enabled = connected,
                    )
                },
            ),
        )
        Spacer(Modifier.height(16.dp))
        ScrobbleTimingGroup(
            minDuration = minDuration,
            onMinDuration = setMinDuration,
            delayPercent = delayPercent,
            onDelayPercent = setDelayPercent,
            delaySeconds = delaySeconds,
            onDelaySeconds = setDelaySeconds,
        )
        Spacer(Modifier.height(140.dp))
    }

    if (tokenDialog) {
        TextFieldDialog(
            title = { Text(stringResource(R.string.listenbrainz_token_title)) },
            initialTextFieldValue = androidx.compose.ui.text.input.TextFieldValue(token),
            placeholder = { Text(stringResource(R.string.listenbrainz_token_placeholder)) },
            isInputValid = { it.isNotBlank() },
            onDone = {
                setToken(it.trim())
                if (it.isNotBlank()) setEnabled(true)
                tokenDialog = false
            },
            onDismiss = { tokenDialog = false },
        )
    }
}

/** the timing sliders, the rule a play must meet before it counts; same ranges and steps as before */
@Composable
internal fun ScrobbleTimingGroup(
    minDuration: Int,
    onMinDuration: (Int) -> Unit,
    delayPercent: Float,
    onDelayPercent: (Float) -> Unit,
    delaySeconds: Int,
    onDelaySeconds: (Int) -> Unit,
) {
    MuzoSectionHeading(stringResource(R.string.scrobble_timing))
    MuzoGroup(
        listOf(
            {
                MuzoSliderRow(
                    title = stringResource(R.string.scrobble_min_duration),
                    description = stringResource(R.string.scrobble_min_duration_subtitle),
                    valueText = stringResource(R.string.scrobble_seconds_value, minDuration),
                    value = minDuration.toFloat(),
                    valueRange = 15f..120f,
                    steps = 20,
                    onValueChange = { onMinDuration(it.roundToInt()) },
                )
            },
            {
                MuzoSliderRow(
                    title = stringResource(R.string.scrobble_delay),
                    description = stringResource(R.string.scrobble_delay_subtitle),
                    valueText = "${(delayPercent * 100).roundToInt()}%",
                    value = delayPercent,
                    valueRange = 0.1f..1.0f,
                    steps = 8,
                    onValueChange = onDelayPercent,
                )
            },
            {
                MuzoSliderRow(
                    title = stringResource(R.string.scrobble_max_delay),
                    description = stringResource(R.string.scrobble_max_delay_subtitle),
                    valueText = stringResource(R.string.scrobble_seconds_value, delaySeconds),
                    value = delaySeconds.toFloat(),
                    valueRange = 30f..300f,
                    steps = 26,
                    onValueChange = { onDelaySeconds(it.roundToInt()) },
                )
            },
        ),
    )
}
