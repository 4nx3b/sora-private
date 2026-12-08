// The Muzo account, signed in from the YouTube sync page right under the YouTube Music login:
// one row that expands into every option the back end's auth reference documents — login,
// sign-up, password reset, change-password and the three-step account deletion.

package com.mochyy.mochymusic.ui.screens.settings.importsync

import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.ui.theme.Radius
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoAuthToken
import com.mochyy.mochymusic.muzo.MuzoAuthUser
import com.mochyy.mochymusic.muzo.MuzoBackendUrl
import com.mochyy.mochymusic.muzo.clearMuzoSession
import com.mochyy.mochymusic.muzo.saveMuzoSession
import com.mochyy.mochymusic.muzo.saveMuzoUser
import com.mochyy.mochymusic.muzo.setMuzoBackendUrl
import com.mochyy.mochymusic.ui.component.SheetLabel
import com.mochyy.mochymusic.ui.component.SheetPillButton
import com.mochyy.mochymusic.ui.component.SheetTextField
import com.mochyy.mochymusic.ui.component.TopToaster
import com.mochyy.mochymusic.ui.screens.search.SearchColors
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource

private val MuzoProblemColor = Color(0xFFFF8A80)
private val MuzoDangerColor = Color(0xFFE5484D)
private val muzoJson = Json { ignoreUnknownKeys = true; isLenient = true }


/**
 * The panel the Muzo row expands into. Every option lives on one dark card: the auth forms while
 * signed out, the account with change-password and the deletion steps while signed in, and the
 * server the routes are asked of at the bottom of both.
 */
@Composable
fun MuzoLoginPanel() {
    val token by rememberPreference(MuzoAuthToken, "")
    val userJson by rememberPreference(MuzoAuthUser, "")
    val user = remember(userJson) {
        userJson.takeIf { it.isNotBlank() }?.let { runCatching { muzoJson.decodeFromString<MuzoAuthService.MuzoUser>(it) }.getOrNull() }
    }

    Column {
        if (token.isBlank()) {
            MuzoSignedOutContent()
        } else {
            MuzoSignedInContent(token, user)
        }
        MuzoBackendSelector()
    }
}

/**
 * The Muzo row's one-line status: signed-out prompt, or the account the app is signed in as.
 * Kept here so the sync page's own row stays one call, like its YouTube row.
 */
@Composable
fun rememberMuzoRowStatus(): Pair<Boolean, String> {
    val token by rememberPreference(MuzoAuthToken, "")
    val userJson by rememberPreference(MuzoAuthUser, "")
    val user = remember(userJson) {
        userJson.takeIf { it.isNotBlank() }?.let { runCatching { muzoJson.decodeFromString<MuzoAuthService.MuzoUser>(it) }.getOrNull() }
    }
    val signedIn = token.isNotBlank()
    val label = if (!signedIn) {
        stringResource(R.string.muzo_login_desc)
    } else {
        user?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
            ?: user?.email?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.muzo_signed_in)
    }
    return signedIn to label
}

// ------------------------------------------------------------------ signed out

// Muzo Data Connect in place of the old email/password forms: one button opens the Muzo Data sign-in in the browser,
// the browser returns to MuzoConnectCore.REDIRECT_URI (MainActivity) and the session is saved only once Muzo accepts the key
@Composable
private fun MuzoSignedOutContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by com.mochyy.mochymusic.muzo.MuzoConnect.status.collectAsState()
    val busy = status is com.mochyy.mochymusic.muzo.MuzoConnect.Status.Working
    val waiting = status is com.mochyy.mochymusic.muzo.MuzoConnect.Status.Waiting
    // Muzo Data connected without a Muzo session (its key is not a Muzo account session)
    val dataKey by rememberPreference(com.mochyy.mochymusic.constants.MuzoDataApiKey, "")
    val dataName by rememberPreference(com.mochyy.mochymusic.constants.MuzoDataNameKey, "")
    val dataEmail by rememberPreference(com.mochyy.mochymusic.constants.MuzoDataEmailKey, "")

    Column {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Icon(
                painterResource(R.drawable.ic_mochy_mark),
                contentDescription = null,
                tint = SearchColors.Primary,
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.muzo_title),
                color = SearchColors.Primary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.muzo_connect_explainer),
            color = SearchColors.Secondary,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 20.sp,
        )
        // the exact redirect, selectable, in case it has to be registered in the Muzo Data console
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(
                stringResource(R.string.muzo_connect_redirect, com.mochyy.mochymusic.muzo.MuzoConnectCore.REDIRECT_URI),
                color = SearchColors.Secondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        com.mochyy.mochymusic.ui.screens.muzo.MuzoPillButton(
            text = stringResource(R.string.muzo_connect_button),
            primary = true,
            enabled = !busy,
            onClick = { scope.launch { com.mochyy.mochymusic.muzo.MuzoConnect.start(context) } },
            modifier = Modifier.fillMaxWidth(),
        )
        if (dataKey.isNotBlank()) {
            val who = dataName.ifBlank { dataEmail }
            Spacer(Modifier.height(16.dp))
            Text(
                if (who.isBlank()) stringResource(R.string.muzo_connect_data_connected)
                else stringResource(R.string.muzo_connect_data_connected_as, who),
                color = SearchColors.Primary,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                stringResource(R.string.muzo_connect_data_only),
                color = SearchColors.Secondary,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            com.mochyy.mochymusic.ui.screens.muzo.MuzoPillButton(
                text = stringResource(R.string.muzo_connect_disconnect),
                primary = false,
                enabled = !busy,
                onClick = { scope.launch { com.mochyy.mochymusic.muzo.MuzoConnect.disconnectData(context) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        MuzoNotes(
            busy = busy,
            problem = (status as? com.mochyy.mochymusic.muzo.MuzoConnect.Status.Failed)?.message,
            info = if (waiting) stringResource(R.string.muzo_connect_waiting) else null,
        )
    }
}

// ------------------------------------------------------------------- signed in

@Composable
private fun MuzoSignedInContent(token: String, user: MuzoAuthService.MuzoUser?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val backend by rememberPreference(MuzoBackendUrl, "")

    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }

    var showChangePassword by rememberSaveable { mutableStateOf(false) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    // the deletion's three steps: credentials, code, then the confirmed summary
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    var deleteEmail by rememberSaveable(user?.email) { mutableStateOf(user?.email.orEmpty()) }
    var deletePassword by remember { mutableStateOf("") }
    var deleteOtp by rememberSaveable { mutableStateOf("") }
    var deleteSummary by remember { mutableStateOf<MuzoAuthService.MuzoDeleteSummary?>(null) }

    fun attempt(block: suspend () -> Unit) {
        if (busy) return
        keyboard?.hide()
        busy = true
        problem = null
        info = null
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                problem = context.getString(R.string.muzo_unreachable)
            } finally {
                busy = false
            }
        }
    }

    Column {
        // the account header
        Text(
            user?.name?.takeIf { it.isNotBlank() } ?: user?.username.orEmpty().ifBlank { stringResource(R.string.muzo_title) },
            color = SearchColors.Primary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        val username = user?.username?.takeIf { it.isNotBlank() }
        val handle = buildString {
            if (username != null) append('@').append(username)
            user?.email?.takeIf { it.isNotBlank() }?.let { if (isNotEmpty()) append(" · "); append(it) }
        }
        if (handle.isNotBlank()) {
            Text(handle, color = SearchColors.Secondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
        }
        val lifetime = user?.is_lifetime == true
        val premium = user?.isPremium == true
        if (lifetime || premium) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = Space.s)) {
                if (lifetime) MuzoBadge(stringResource(R.string.muzo_lifetime)) else MuzoBadge(stringResource(R.string.muzo_premium))
            }
        }
        user?.referral_code?.takeIf { it.isNotBlank() }?.let {
            Text(
                stringResource(R.string.muzo_referral_code, it),
                color = SearchColors.Secondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = Space.s),
            )
        }

        Spacer(Modifier.height(18.dp))
        Row {
            SheetPillButton(
                text = stringResource(if (busy) R.string.muzo_working else R.string.muzo_refresh),
                onClick = {
                    attempt {
                        when (val answer = MuzoAuthService.me(backend, token)) {
                            is MuzoAuthService.Answer.Ok -> {
                                saveMuzoUser(context, answer.value)
                                info = context.getString(R.string.muzo_refreshed)
                            }
                            is MuzoAuthService.Answer.Fail -> {
                                // a valid token for a deleted account: keep nothing
                                if (answer.code == 404) {
                                    clearMuzoSession(context)
                                    TopToaster.error(context.getString(R.string.muzo_account_gone))
                                } else {
                                    problem = answer.error
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            SheetPillButton(
                text = stringResource(R.string.muzo_sign_out),
                enabled = !busy,
                onClick = { scope.launch { clearMuzoSession(context) } },
                modifier = Modifier.weight(1f),
            )
        }

        // change password
        Spacer(Modifier.height(14.dp))
        MuzoDisclosureRow(
            label = stringResource(R.string.muzo_change_password),
            open = showChangePassword,
            onClick = { showChangePassword = !showChangePassword },
        )
        AnimatedVisibility(visible = showChangePassword, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                Spacer(Modifier.height(14.dp))
                if (user?.has_password != false) {
                    MuzoField(
                        label = stringResource(R.string.muzo_current_password),
                        value = currentPassword,
                        onValueChange = { currentPassword = it; problem = null },
                        placeholder = stringResource(R.string.muzo_current_password_hint),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                        secret = true,
                        contentType = ContentType.Password,
                    )
                    Spacer(Modifier.height(14.dp))
                }
                MuzoField(
                    label = stringResource(R.string.muzo_new_password),
                    value = newPassword,
                    onValueChange = { newPassword = it; problem = null },
                    placeholder = stringResource(R.string.muzo_new_password_hint),
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    secret = true,
                    contentType = ContentType.NewPassword,
                )
                Spacer(Modifier.height(18.dp))
                SheetPillButton(
                    text = stringResource(if (busy) R.string.muzo_working else R.string.muzo_change_password_button),
                    enabled = newPassword.length >= 6 && !busy,
                    onClick = {
                        attempt {
                            val current = currentPassword.takeIf { user?.has_password != false && it.isNotBlank() }
                            when (val answer = MuzoAuthService.changePassword(backend, token, current, newPassword)) {
                                is MuzoAuthService.Answer.Ok -> {
                                    info = answer.value.ifBlank { context.getString(R.string.muzo_password_changed) }
                                    currentPassword = ""
                                    newPassword = ""
                                    showChangePassword = false
                                }
                                is MuzoAuthService.Answer.Fail -> problem = answer.error
                            }
                        }
                    },
                )
            }
        }

        // delete account, the reference's three steps
        Spacer(Modifier.height(14.dp))
        MuzoDisclosureRow(
            label = stringResource(R.string.muzo_delete_account),
            open = deleteStep > 0,
            danger = true,
            onClick = {
                if (deleteStep > 0) {
                    deleteStep = 0
                    deleteSummary = null
                    deleteOtp = ""
                } else {
                    deleteStep = 1
                    problem = null
                    info = null
                }
            },
        )
        AnimatedVisibility(visible = deleteStep > 0, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                Spacer(Modifier.height(14.dp))
                if (deleteStep == 1) {
                    Text(
                        stringResource(R.string.muzo_delete_step1),
                        color = SearchColors.Secondary,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    MuzoField(
                        label = stringResource(R.string.muzo_delete_email),
                        value = deleteEmail,
                        onValueChange = { deleteEmail = it; problem = null },
                        placeholder = stringResource(R.string.muzo_signup_email_hint),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        contentType = ContentType.EmailAddress,
                    )
                    Spacer(Modifier.height(14.dp))
                    MuzoField(
                        label = stringResource(R.string.muzo_password),
                        value = deletePassword,
                        onValueChange = { deletePassword = it; problem = null },
                        placeholder = stringResource(R.string.muzo_password_hint),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        secret = true,
                        contentType = ContentType.Password,
                    )
                    Spacer(Modifier.height(18.dp))
                    SheetPillButton(
                        text = stringResource(if (busy) R.string.muzo_working else R.string.muzo_delete_send_code),
                        enabled = deleteEmail.isNotBlank() && deletePassword.isNotEmpty() && !busy,
                        onClick = {
                            attempt {
                                when (val answer = MuzoAuthService.deleteRequest(backend, deleteEmail.trim(), deletePassword)) {
                                    is MuzoAuthService.Answer.Ok -> {
                                        info = answer.value.ifBlank { context.getString(R.string.muzo_delete_code_sent) }
                                        deleteStep = 2
                                    }
                                    is MuzoAuthService.Answer.Fail -> problem = answer.error
                                }
                            }
                        },
                    )
                } else {
                    // steps 2 and 3: the code, then the summary it earned and the last press
                    MuzoField(
                        label = stringResource(R.string.muzo_delete_otp),
                        value = deleteOtp,
                        onValueChange = { deleteOtp = it; problem = null },
                        placeholder = stringResource(R.string.muzo_delete_otp_hint),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    )
                    Spacer(Modifier.height(18.dp))
                    if (deleteSummary == null) {
                        SheetPillButton(
                            text = stringResource(if (busy) R.string.muzo_working else R.string.muzo_delete_verify),
                            enabled = deleteOtp.isNotBlank() && !busy,
                            onClick = {
                                attempt {
                                    when (val answer = MuzoAuthService.deleteVerify(backend, deleteEmail.trim(), deletePassword, deleteOtp.trim())) {
                                        is MuzoAuthService.Answer.Ok -> deleteSummary = answer.value
                                        is MuzoAuthService.Answer.Fail -> problem = answer.error
                                    }
                                }
                            },
                        )
                    } else {
                        val summary = deleteSummary
                        Text(
                            stringResource(
                                R.string.muzo_delete_summary,
                                summary?.playlistsCount ?: 0,
                                summary?.historyCount ?: 0,
                                summary?.favoritesCount ?: 0,
                                summary?.followedCount ?: 0,
                            ),
                            color = MuzoProblemColor,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(top = Space.xs),
                        )
                        Spacer(Modifier.height(14.dp))
                        MuzoDangerPill(
                            text = stringResource(R.string.muzo_delete_confirm),
                            enabled = deleteOtp.isNotBlank() && !busy,
                            onClick = {
                                attempt {
                                    when (val answer = MuzoAuthService.deleteConfirm(backend, deleteEmail.trim(), deleteOtp.trim())) {
                                        is MuzoAuthService.Answer.Ok -> {
                                            clearMuzoSession(context)
                                            TopToaster.show(answer.value.ifBlank { context.getString(R.string.muzo_deleted) }, iconRes = R.drawable.delete)
                                        }
                                        is MuzoAuthService.Answer.Fail -> problem = answer.error
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }

        MuzoNotes(busy = busy, problem = problem, info = info)
    }
}

// -------------------------------------------------------------- server picker

/** the reference gives no host on purpose; this points the routes at a deployment of the back end */
@Composable
private fun MuzoBackendSelector() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stored by rememberPreference(MuzoBackendUrl, "")
    var open by rememberSaveable { mutableStateOf(false) }
    var url by rememberSaveable(stored) { mutableStateOf(stored) }

    Column {
        Spacer(Modifier.height(14.dp))
        MuzoDisclosureRow(
            label = stringResource(R.string.muzo_server),
            open = open,
            onClick = { open = !open },
        )
        AnimatedVisibility(visible = open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.muzo_server_desc, MuzoAuthService.DEFAULT_BACKEND),
                    color = SearchColors.Secondary,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(12.dp))
                MuzoField(
                    label = stringResource(R.string.muzo_server),
                    value = url,
                    onValueChange = { url = it },
                    placeholder = MuzoAuthService.DEFAULT_BACKEND,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                )
                Spacer(Modifier.height(14.dp))
                SheetPillButton(
                    text = stringResource(R.string.muzo_server_apply),
                    enabled = url.trim() != stored,
                    onClick = {
                        scope.launch {
                            setMuzoBackendUrl(context, url)
                            TopToaster.show(context.getString(R.string.muzo_server_saved), iconRes = R.drawable.cloud)
                        }
                    },
                )
            }
        }
    }
}

// ------------------------------------------------------------------- pieces

/** one labeled dark field, secret when it must be, on the sheet kit's own rounded shape */
@Composable
private fun MuzoField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    secret: Boolean = false,
    contentType: ContentType? = null,
    onSubmit: (() -> Unit)? = null,
) {
    SheetLabel(label)
    Spacer(Modifier.height(8.dp))
    val fieldModifier = if (contentType != null) {
        Modifier.semantics { this.contentType = contentType }
    } else {
        Modifier
    }
    SheetTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        keyboardOptions = keyboardOptions,
        keyboardActions = if (onSubmit != null) KeyboardActions(onDone = { onSubmit() }) else keyboardActions,
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = fieldModifier,
    )
}

/** the three ways in, as one row of pills */
@Composable
private fun MuzoDisclosureRow(label: String, open: Boolean, onClick: () -> Unit, danger: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = Space.m, horizontal = Space.xs),
    ) {
        Text(
            label,
            color = if (danger) MuzoProblemColor else SearchColors.Primary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(if (open) R.string.muzo_hide else R.string.muzo_show),
            color = SearchColors.Secondary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun MuzoBadge(text: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.s))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = Space.xs),
    ) {
        Text(text, color = SearchColors.Primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}

/** the one destructive press, red where the others are gray */
@Composable
private fun MuzoDangerPill(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(percent = 50))
            .background(if (enabled) MuzoDangerColor.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = Space.m),
    ) {
        Text(text, color = MuzoProblemColor, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** the panel's two voices: the spinner while it works, the failure in red, the answer in gray */
@Composable
private fun MuzoNotes(busy: Boolean, problem: String?, info: String?) {
    if (busy) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 14.dp)) {
            CircularProgressIndicator(Modifier.width(22.dp).height(22.dp), strokeWidth = 2.5.dp)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.muzo_working), color = SearchColors.Secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
    problem?.let {
        Text(
            it,
            color = MuzoProblemColor,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 18.sp,
            modifier = Modifier.padding(top = Space.m, start = Space.xs),
        )
    }
    info?.let {
        Text(
            it,
            color = SearchColors.Secondary,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 18.sp,
            modifier = Modifier.padding(top = Space.m, start = Space.xs),
        )
    }
}
