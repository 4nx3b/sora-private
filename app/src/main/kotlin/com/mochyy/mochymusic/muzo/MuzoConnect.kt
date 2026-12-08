// MuzoConnect.kt
// "Connect with Muzo": the Muzo Data Connect sign-in in place of the old email/password forms. start() opens
// data.kouzu.in's authorize page in the browser with PKCE S256; the browser returns to sora-muzo://connect, which
// MainActivity hands to complete(). The code is swapped at POST /api/connect/token for a key, and the key is saved as the
// Muzo session only after the Muzo server answers /api/auth/me with it (never an unchecked session).

package com.mochyy.mochymusic.muzo

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.edit
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.MuzoConnectStateKey
import com.mochyy.mochymusic.constants.MuzoConnectVerifierKey
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object MuzoConnect {
    sealed interface Status {
        object Idle : Status
        object Waiting : Status
        object Working : Status
        object Done : Status
        data class Failed(val message: String) : Status
    }

    val status = MutableStateFlow<Status>(Status.Idle)

    const val Scheme = "sora-muzo"
    const val Host = "connect"

    fun isConnectUri(uri: Uri?): Boolean = uri?.scheme == Scheme && uri.host == Host

    /** opens the Muzo Data sign-in in the browser; false when no browser could take it */
    suspend fun start(context: Context): Boolean {
        val state = MuzoConnectCore.newState()
        val verifier = MuzoConnectCore.newVerifier()
        withContext(Dispatchers.IO) {
            context.dataStore.edit {
                it[MuzoConnectStateKey] = state
                it[MuzoConnectVerifierKey] = verifier
            }
        }
        val url = MuzoConnectCore.authorizeUrl(state, MuzoConnectCore.challenge(verifier))
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            status.value = Status.Waiting
            true
        }.getOrElse {
            status.value = Status.Failed(context.getString(R.string.muzo_connect_no_browser))
            false
        }
    }

    private suspend fun clearPending(context: Context) = withContext(Dispatchers.IO) {
        context.dataStore.edit {
            it.remove(MuzoConnectStateKey)
            it.remove(MuzoConnectVerifierKey)
        }
    }

    private class Http(val code: Int, val body: String)

    private fun postJson(url: String, body: String): Http {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 15000
            c.readTimeout = 20000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("Accept", "application/json")
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            return Http(code, stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally {
            c.disconnect()
        }
    }

    /** the browser came back to sora-muzo://connect: swap the code, check the key with Muzo, then save the session */
    suspend fun complete(context: Context, uri: Uri) {
        status.value = Status.Working
        val result = runCatching { finish(context, uri) }.getOrElse { context.getString(R.string.muzo_unreachable) }
        clearPending(context)
        status.value = if (result == null) Status.Done else Status.Failed(result)
    }

    /** null when signed in, otherwise the message to show */
    private suspend fun finish(context: Context, uri: Uri): String? {
        uri.getQueryParameter("error")?.let { e ->
            return uri.getQueryParameter("error_description")?.ifBlank { null } ?: e
        }
        val code = uri.getQueryParameter("code")?.takeIf { it.isNotBlank() }
            ?: return context.getString(R.string.muzo_connect_no_code)
        val prefs = withContext(Dispatchers.IO) { context.dataStore.data.first() }
        val state = prefs[MuzoConnectStateKey]
        val verifier = prefs[MuzoConnectVerifierKey]
        if (state.isNullOrBlank() || verifier.isNullOrBlank() || uri.getQueryParameter("state") != state) {
            return context.getString(R.string.muzo_connect_state_mismatch)
        }
        val answer = withContext(Dispatchers.IO) {
            postJson(MuzoConnectCore.AUTH_BASE + "/api/connect/token", MuzoConnectCore.tokenBody(code, verifier))
        }
        if (answer.code !in 200..299) {
            return MuzoConnectCore.errorOf(answer.body) ?: context.getString(R.string.muzo_connect_failed, answer.code)
        }
        val parsed = MuzoConnectCore.parseToken(answer.body)
        if (parsed == null) {
            // key names only, never values
            Log.w("MuzoConnect", "unexpected token answer: " + MuzoConnectCore.shapeOf(answer.body))
            return context.getString(R.string.muzo_connect_no_key)
        }
        // the key counts only once the Muzo server itself answers with the account
        return when (val me = MuzoAuthService.me(muzoBackendUrl(context), parsed.key)) {
            is MuzoAuthService.Answer.Ok -> {
                saveMuzoSession(context, parsed.key, me.value)
                null
            }
            is MuzoAuthService.Answer.Fail ->
                if (me.code == 401 || me.code == 403) context.getString(R.string.muzo_connect_key_refused) else me.error
        }
    }
}
