// MuzoConnect.kt
// "Connect with Muzo": the Muzo Data Connect sign-in in place of the old email/password forms. start() opens
// data.kouzu.in's authorize page in the browser with PKCE S256; the browser returns to MuzoConnectCore.REDIRECT_URI, which
// MainActivity hands to complete(). The code is swapped at POST /api/connect/token, which (per the Muzo Data docs) answers
// { apiKey, user, isNewUser }: a Muzo Data key for data.kouzu.in, with no session token documented for muzo-api.kouzu.in.
// A credential is saved as the Muzo session only after the Muzo server answers /api/auth/me with it (never unchecked).

package com.mochyy.mochymusic.muzo

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.edit
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.MuzoConnectStateKey
import com.mochyy.mochymusic.constants.MuzoConnectVerifierKey
import com.mochyy.mochymusic.constants.MuzoDataApiKey
import com.mochyy.mochymusic.constants.MuzoDataEmailKey
import com.mochyy.mochymusic.constants.MuzoDataNameKey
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
        /** Muzo Data connected (its key is stored), but the Muzo server has no session for it */
        data class DataOnly(val name: String?, val email: String?) : Status
        data class Failed(val message: String) : Status
    }

    val status = MutableStateFlow<Status>(Status.Idle)

    const val Scheme = MuzoConnectCore.SCHEME
    const val Host = MuzoConnectCore.HOST

    /** MuzoConnectCore.REDIRECT_URI, or the legacy form with an empty path */
    fun isConnectUri(uri: Uri?): Boolean =
        uri != null && MuzoConnectCore.isConnectLink(uri.scheme, uri.host, uri.path)

    // one browser return at a time (onNewIntent and the cold-start path can both see it)
    private val running = java.util.concurrent.atomic.AtomicBoolean(false)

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

    /** the browser came back to REDIRECT_URI: swap the code, check the credential with Muzo, then save the session */
    suspend fun complete(context: Context, uri: Uri) {
        if (!running.compareAndSet(false, true)) return
        try {
            status.value = Status.Working
            val result = runCatching { finish(context, uri) }
                .getOrElse { Status.Failed(context.getString(R.string.muzo_unreachable)) }
            clearPending(context)
            status.value = result
        } finally {
            running.set(false)
        }
    }

    /** removes the stored Muzo Data key and who it belongs to */
    suspend fun disconnectData(context: Context) {
        withContext(Dispatchers.IO) {
            context.dataStore.edit {
                it.remove(MuzoDataApiKey)
                it.remove(MuzoDataNameKey)
                it.remove(MuzoDataEmailKey)
            }
        }
        status.value = Status.Idle
    }

    private fun fail(context: Context, id: Int) = Status.Failed(context.getString(id))

    /** Done when signed in, DataOnly when only Muzo Data is connected, otherwise Failed with the message to show */
    private suspend fun finish(context: Context, uri: Uri): Status {
        uri.getQueryParameter("error")?.let { e ->
            return Status.Failed(uri.getQueryParameter("error_description")?.ifBlank { null } ?: e)
        }
        val code = uri.getQueryParameter("code")?.takeIf { it.isNotBlank() }
            ?: return fail(context, R.string.muzo_connect_no_code)
        val prefs = withContext(Dispatchers.IO) { context.dataStore.data.first() }
        val state = prefs[MuzoConnectStateKey]
        val verifier = prefs[MuzoConnectVerifierKey]
        if (state.isNullOrBlank() || verifier.isNullOrBlank() || uri.getQueryParameter("state") != state) {
            return fail(context, R.string.muzo_connect_state_mismatch)
        }
        val answer = withContext(Dispatchers.IO) {
            postJson(MuzoConnectCore.AUTH_BASE + "/api/connect/token", MuzoConnectCore.tokenBody(code, verifier))
        }
        if (answer.code !in 200..299) {
            if (MuzoConnectCore.isExpiredGrant(answer.body)) return fail(context, R.string.muzo_connect_code_expired)
            return Status.Failed(MuzoConnectCore.errorOf(answer.body) ?: context.getString(R.string.muzo_connect_failed, answer.code))
        }
        val parsed = MuzoConnectCore.parseToken(answer.body)
        if (parsed == null) {
            // key names only, never values
            Log.w("MuzoConnect", "unexpected token answer: " + MuzoConnectCore.shapeOf(answer.body))
            return fail(context, R.string.muzo_connect_no_key)
        }
        // the Muzo Data key is kept for data.kouzu.in, separately from the Muzo session (never logged)
        parsed.apiKey?.let { key ->
            withContext(Dispatchers.IO) {
                context.dataStore.edit {
                    it[MuzoDataApiKey] = key
                    it[MuzoDataNameKey] = parsed.name.orEmpty()
                    it[MuzoDataEmailKey] = parsed.email.orEmpty()
                }
            }
        }
        // a credential counts only once the Muzo server itself answers /api/auth/me with the account: the session token
        // first (if Muzo Data ever sends one), then the API key; the docs document only the Muzo Data apiKey
        val backend = muzoBackendUrl(context)
        for (candidate in parsed.candidates) {
            when (val me = MuzoAuthService.me(backend, candidate)) {
                is MuzoAuthService.Answer.Ok -> {
                    saveMuzoSession(context, candidate, me.value)
                    return Status.Done
                }
                is MuzoAuthService.Answer.Fail ->
                    if (me.code != 401 && me.code != 403) return Status.Failed(me.error)
            }
        }
        // key names only, never values
        Log.w("MuzoConnect", "Muzo refused every credential; token answer keys: " + MuzoConnectCore.shapeOf(answer.body))
        // llms.txt documents no way to turn the Muzo Data key into a Muzo session: report Muzo Data as connected
        return if (parsed.apiKey != null) Status.DataOnly(parsed.name, parsed.email)
        else fail(context, R.string.muzo_connect_key_refused)
    }
}
