@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
/*
 * Telegram for sora, on the TDLib port from ArchiveTune (github.com/4nx3b/ArchiveTune, GPL-3.0).
 * The native library is fetched for this device's ABI the first time the page opens; nothing ships in the APK.
 */

package com.mochyy.mochymusic.ui.screens.settings.telegram

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mochyy.mochymusic.ui.theme.Space
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.telegram.TelegramAuthState
import com.mochyy.mochymusic.telegram.TelegramChannel
import com.mochyy.mochymusic.telegram.TelegramChannelSync
import com.mochyy.mochymusic.telegram.TelegramClient
import com.mochyy.mochymusic.ui.component.SettingsGroup
import com.mochyy.mochymusic.ui.component.SettingsGroupStyle
import com.mochyy.mochymusic.ui.component.SettingsItem
import com.mochyy.mochymusic.ui.component.rememberSettingsHaptics
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.screens.muzo.MuzoPillButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import com.mochyy.mochymusic.telegram.TelegramFolder
import com.mochyy.mochymusic.telegram.TelegramInvitePreview
import com.mochyy.mochymusic.telegram.TelegramTarget
import com.mochyy.mochymusic.telegram.filterChats
import com.mochyy.mochymusic.telegram.parseTelegramTarget
import com.mochyy.mochymusic.ui.component.TelegramChatAvatar
import com.mochyy.mochymusic.ui.screens.muzo.MuzoSegmented
import kotlinx.coroutines.launch

const val TelegramSettingsRoute = "telegram_settings"

@Composable
fun TelegramSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val scope = rememberCoroutineScope()
    val haptics = rememberSettingsHaptics()
    val auth by TelegramClient.authState.collectAsStateWithLifecycle()
    val download by TelegramClient.nativeDownloadProgress.collectAsStateWithLifecycle()
    var starting by remember { mutableStateOf(true) }
    var problem by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }

    LaunchedEffect(attempt) {
        starting = true
        problem = null
        val ok = runCatching { TelegramClient.ensureStartedAwait(context.applicationContext) }
            .onFailure { problem = it.message }
            .getOrDefault(false)
        if (!ok && problem == null) problem = context.getString(R.string.telegram_engine_failed)
        starting = false
    }

    DisposableEffect(Unit) {
        onDispose { TelegramClient.releaseIfSignedOut() }
    }

    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage(
        title = stringResource(R.string.telegram_title),
        onBack = { navController.navigateUp() },
    ) {
        Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            val progress = download
            when {
                progress != null -> {
                    Text(stringResource(R.string.telegram_downloading), color = MuzoColors.Text)
                    LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
                starting -> Text(stringResource(R.string.telegram_starting), color = MuzoColors.Muted)
                problem != null -> {
                    Text(problem.orEmpty(), color = MuzoColors.Muted)
                    MuzoPillButton(stringResource(R.string.telegram_retry), primary = true, onClick = { haptics.confirm(); attempt++ })
                }
            }
            if (!starting && problem == null && progress == null) {
                when (val state = auth) {
                    is TelegramAuthState.WaitPhoneNumber -> Entry(R.string.telegram_phone, KeyboardType.Phone, secret = false) { value ->
                        scope.launch { runCatching { TelegramClient.submitPhoneNumber(value) }.onFailure { problem = it.message } }
                    }
                    is TelegramAuthState.WaitCode -> {
                        Text(stringResource(R.string.telegram_code_sent, state.phoneNumber), color = MuzoColors.Muted)
                        Entry(R.string.telegram_code, KeyboardType.Number, secret = false) { value ->
                            scope.launch { runCatching { TelegramClient.submitCode(value) }.onFailure { problem = it.message } }
                        }
                        MuzoPillButton(stringResource(R.string.telegram_edit_number), primary = false, onClick = { haptics.tap(); scope.launch { runCatching { TelegramClient.editPhoneNumber(context.applicationContext) }.onFailure { problem = it.message } } })
                    }
                    is TelegramAuthState.WaitPassword -> {
                        state.passwordHint?.takeIf { it.isNotBlank() }?.let { Text(stringResource(R.string.telegram_password_hint, it), color = MuzoColors.Muted) }
                        Entry(R.string.telegram_password, KeyboardType.Password, secret = true) { value ->
                            scope.launch { runCatching { TelegramClient.submitPassword(value) }.onFailure { problem = it.message } }
                        }
                        MuzoPillButton(stringResource(R.string.telegram_edit_number), primary = false, onClick = { haptics.tap(); scope.launch { runCatching { TelegramClient.editPhoneNumber(context.applicationContext) }.onFailure { problem = it.message } } })
                    }
                    is TelegramAuthState.Ready -> Signed(onOpen = { navController.navigate(telegramChatRoute(it.chatId)) }, onLogOut = { haptics.confirm(); scope.launch { TelegramClient.logOut() } }, onSync = { channel ->
                        haptics.confirm()
                        TelegramChannelSync.syncAsync(database, channel.chatId, channel.title, losslessOnly = false)
                    })
                    is TelegramAuthState.RuntimeFailed -> Text(state.detail ?: stringResource(R.string.telegram_engine_failed), color = MuzoColors.Muted)
                    is TelegramAuthState.Unsupported -> Text(stringResource(R.string.telegram_engine_failed), color = MuzoColors.Muted)
                    else -> Text(stringResource(R.string.telegram_starting), color = MuzoColors.Muted)
                }
            }
        }
    }
}

@Composable
private fun Entry(label: Int, keyboard: KeyboardType, secret: Boolean, onSubmit: (String) -> Unit) {
    var value by remember(label) { mutableStateOf("") }
    OutlinedTextField(
        value = value,
        onValueChange = { value = it },
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
    )
    MuzoPillButton(stringResource(R.string.telegram_continue), primary = true, onClick = { if (value.isNotBlank()) onSubmit(value.trim()) })
}

@Composable
private fun Signed(onOpen: (TelegramChannel) -> Unit, onLogOut: () -> Unit, onSync: (TelegramChannel) -> Unit) {
    val scope = rememberCoroutineScope()
    val haptics = rememberSettingsHaptics()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<TelegramChannel>>(emptyList()) }
    var invite by remember { mutableStateOf<TelegramInvitePreview?>(null) }
    var joined by remember { mutableStateOf(emptySet<Long>()) }
    var folder by remember { mutableStateOf(TelegramFolder.All) }
    var searching by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text(stringResource(R.string.telegram_find_channel)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    MuzoPillButton(stringResource(R.string.telegram_search), primary = false, onClick = {
        haptics.tap()
        scope.launch {
            searching = true
            val target = parseTelegramTarget(query)
            invite = (target as? TelegramTarget.InviteLink)?.let { TelegramClient.previewInvite(it.link) }
            results = if (target == TelegramTarget.Invalid) emptyList() else runCatching { TelegramClient.searchChannels(query.trim()) }.getOrDefault(emptyList())
            searching = false
            searched = true
        }
    })
    invite?.let { preview ->
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(preview.title, color = MuzoColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.telegram_members, preview.memberCount), color = MuzoColors.Muted)
            if (!preview.alreadyJoined) {
                MuzoPillButton(stringResource(R.string.telegram_join), primary = true, onClick = {
                    haptics.confirm()
                    scope.launch {
                        TelegramClient.joinInvite(preview.link)?.let { id ->
                            joined = joined + id
                            invite = preview.copy(chatId = id, alreadyJoined = true)
                        }
                    }
                })
            }
        }
    }
    when {
        searching -> Text(stringResource(R.string.telegram_searching), color = MuzoColors.Muted)
        results.isNotEmpty() -> {
            val folders = listOf(
                stringResource(R.string.telegram_folder_all),
                stringResource(R.string.telegram_folder_channels),
                stringResource(R.string.telegram_folder_groups),
                stringResource(R.string.telegram_folder_joined),
            )
            com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSegmentedControl(folders, folder.ordinal, { haptics.tick(); folder = TelegramFolder.entries[it] })
            val shown = filterChats(results, folder, joined)
            if (shown.isEmpty()) {
                Text(stringResource(R.string.telegram_no_results), color = MuzoColors.Muted)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    shown.forEach { channel ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.m),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .combinedClickable(onClick = { haptics.tap(); onOpen(channel) }, onLongClick = { haptics.confirm(); onSync(channel) })
                                .padding(vertical = 6.dp),
                        ) {
                            TelegramChatAvatar(channel, 40.dp)
                            Column(Modifier.weight(1f)) {
                                Text(channel.title, color = MuzoColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(stringResource(R.string.telegram_members, channel.memberCount), color = MuzoColors.Muted, maxLines = 1)
                            }
                            if (channel.chatId !in joined) {
                                MuzoPillButton(stringResource(R.string.telegram_join), primary = true, onClick = {
                                    haptics.confirm()
                                    scope.launch { if (TelegramClient.joinChat(channel.chatId)) joined = joined + channel.chatId }
                                })
                            }
                        }
                    }
                    Text(stringResource(R.string.telegram_sync_hint), color = MuzoColors.Muted)
                }
            }
        }
        searched && invite == null -> Text(stringResource(R.string.telegram_no_results), color = MuzoColors.Muted)
    }
    MuzoPillButton(stringResource(R.string.telegram_log_out), primary = false, onClick = onLogOut)
}
