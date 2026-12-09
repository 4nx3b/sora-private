// settings > security & privacy: the passcode lock, hiding from screenshots, blocking audio recording and allowing http,
// all off until turned on. Drawn on the muzostyle kit; the search field filters every row by its title.

package com.mochyy.mochymusic.ui.screens.settings

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.AllowHttpKey
import com.mochyy.mochymusic.constants.AllowLocalNetworkKey
import com.mochyy.mochymusic.constants.BlockAudioCaptureKey
import com.mochyy.mochymusic.constants.DisableScreenshotKey
import com.mochyy.mochymusic.profiles.Profiles
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState
import com.mochyy.mochymusic.ui.screens.profiles.PasscodeChange
import com.mochyy.mochymusic.ui.screens.profiles.showBackupQuestionSheet
import com.mochyy.mochymusic.ui.screens.profiles.showPasscodeSheet
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSearchField
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.mochyy.mochymusic.utils.rememberPreference

const val SecuritySettingsRoute = "security_settings"

/** one row with the title the search matches against */
private class SecurityRow(val title: String, val content: @Composable () -> Unit)

private fun List<SecurityRow>.matching(query: String): List<SecurityRow> {
    val q = query.trim()
    return if (q.isEmpty()) this else filter { it.title.contains(q, ignoreCase = true) }
}

@Composable
fun SecuritySettingsScreen(navController: NavController) {
    var query by remember { mutableStateOf("") }

    MuzoSettingsPage(
        title = stringResource(R.string.security_settings),
        onBack = { navController.navigateUp() },
    ) {
        MuzoSearchField(value = query, onValueChange = { query = it }, placeholder = stringResource(R.string.search))
        SecuritySection(stringResource(R.string.security_section_lock), lockRows().matching(query))
        SecuritySection(stringResource(R.string.security_section_privacy), privacyRows().matching(query))
        SecuritySection(stringResource(R.string.security_section_network), networkRows().matching(query))
    }
}

/** a heading and its group, left out when the search hides every row */
@Composable
private fun SecuritySection(heading: String, rows: List<SecurityRow>) {
    if (rows.isEmpty()) return
    MuzoSectionHeading(heading)
    MuzoGroup(rows.map { it.content })
}

// the same passcode a profile has, so it locks mochy at start through the who's listening screen
@Composable
private fun lockRows(): List<SecurityRow> {
    val overlay = LocalZoomOutOverlayState.current
    val profiles by Profiles.profiles.collectAsState()
    val activeId by Profiles.activeId.collectAsState()
    val active = profiles.firstOrNull { it.id == activeId } ?: return emptyList()
    val locked = active.hasPasscode
    val lockTitle = stringResource(R.string.security_passcode_lock)
    val changeTitle = stringResource(R.string.profiles_change_passcode)
    val backupTitle = stringResource(if (active.hasBackupQuestion) R.string.profiles_change_backup_question else R.string.profiles_add_backup_question)
    return buildList {
        // the switch only moves once the sheet has set or removed the passcode
        add(SecurityRow(lockTitle) {
            MuzoSwitchRow(
                title = lockTitle,
                checked = locked,
                onCheckedChange = { on -> overlay.showPasscodeSheet(active.id, if (on) PasscodeChange.Set else PasscodeChange.Remove) },
                icon = R.drawable.lock,
                searchKey = "Passcode lock",
            )
        })
        if (locked) {
            add(SecurityRow(changeTitle) {
                MuzoRow(title = changeTitle, onClick = { overlay.showPasscodeSheet(active.id, PasscodeChange.Change) }, icon = R.drawable.key, searchKey = "Change passcode")
            })
            add(SecurityRow(backupTitle) {
                MuzoRow(title = backupTitle, onClick = { overlay.showBackupQuestionSheet(active.id) }, icon = R.drawable.info, searchKey = "Backup question")
            })
        }
    }
}

@Composable
private fun privacyRows(): List<SecurityRow> {
    val (hidden, setHidden) = rememberPreference(DisableScreenshotKey, defaultValue = false)
    val (blockAudio, setBlockAudio) = rememberPreference(BlockAudioCaptureKey, defaultValue = false)
    val hideTitle = stringResource(R.string.disable_screenshot)
    val audioTitle = stringResource(R.string.security_block_audio)
    return buildList {
        add(SecurityRow(hideTitle) { MuzoSwitchRow(title = hideTitle, checked = hidden, onCheckedChange = setHidden, icon = R.drawable.screenshot, searchKey = "Hide from screenshots") })
        // other apps can only record what's playing from android 10 on, so there's nothing to block before it
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(SecurityRow(audioTitle) { MuzoSwitchRow(title = audioTitle, checked = blockAudio, onCheckedChange = setBlockAudio, icon = R.drawable.mic, searchKey = "Block audio recording") })
        }
    }
}

@Composable
private fun networkRows(): List<SecurityRow> {
    val (allowHttp, setAllowHttp) = rememberPreference(AllowHttpKey, defaultValue = false)
    val (allowLocalNetwork, setAllowLocalNetwork) = rememberPreference(AllowLocalNetworkKey, defaultValue = false)
    val httpTitle = stringResource(R.string.security_allow_http)
    val localTitle = stringResource(R.string.module_local_network)
    return listOf(
        SecurityRow(httpTitle) { MuzoSwitchRow(title = httpTitle, checked = allowHttp, onCheckedChange = setAllowHttp, icon = R.drawable.web_link, searchKey = "Allow HTTP") },
        SecurityRow(localTitle) { MuzoSwitchRow(title = localTitle, checked = allowLocalNetwork, onCheckedChange = setAllowLocalNetwork, icon = R.drawable.network_node, searchKey = "Local network & Tailscale") },
    )
}
