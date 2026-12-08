// MuzoWorkos.kt
// "Sign in with Muzo": the Android half of the Muzo server's WorkOS sign-in (see MuzoWorkosCore). The sheet catches the
// return URL; finish() checks the access token with /api/auth/me and saves the session only when Muzo answers with the
// account. refresh() renews it with the stored refresh token. working/problem let the Muzo panel show progress and errors.
// Tokens are never logged.

package com.mochyy.mochymusic.muzo

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.mochyy.mochymusic.constants.MuzoDataApiKey
import com.mochyy.mochymusic.constants.MuzoDataEmailKey
import com.mochyy.mochymusic.constants.MuzoDataNameKey
import com.mochyy.mochymusic.constants.MuzoRefreshTokenKey
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object MuzoWorkos {
    private val workingState = MutableStateFlow(false)
    private val problemState = MutableStateFlow<String?>(null)
    /** true while a returned session is being checked with Muzo */
    val working: StateFlow<Boolean> = workingState.asStateFlow()
    /** the last sign-in error, or null */
    val problem: StateFlow<String?> = problemState.asStateFlow()

    /** the sign-in page reported an error (for example #auth_error) */
    fun report(message: String?) {
        problemState.value = message
    }

    /** null when signed in, else Muzo's error text */
    suspend fun finish(context: Context, access: String, refresh: String): String? {
        workingState.value = true
        problemState.value = null
        try {
            val backend = muzoBackendUrl(context)
            return when (val me = MuzoAuthService.me(backend, access)) {
                is MuzoAuthService.Answer.Ok -> {
                    saveMuzoSession(context, access, me.value)
                    withContext(Dispatchers.IO) {
                        context.dataStore.edit {
                            it[MuzoRefreshTokenKey] = refresh
                            // a Muzo Data key from the old Connect flow has no use (and no UI) once signed in properly
                            it.remove(MuzoDataApiKey)
                            it.remove(MuzoDataNameKey)
                            it.remove(MuzoDataEmailKey)
                        }
                    }
                    null
                }
                is MuzoAuthService.Answer.Fail -> me.error.also { problemState.value = it }
            }
        } finally {
            workingState.value = false
        }
    }

    /** renews the session with the stored refresh token; true when a new, accepted session was saved */
    suspend fun refresh(context: Context): Boolean {
        val old = withContext(Dispatchers.IO) {
            runCatching { context.dataStore.data.first()[MuzoRefreshTokenKey] }.getOrNull()
        }?.takeIf { it.isNotBlank() } ?: return false
        val backend = muzoBackendUrl(context)
        val body = withContext(Dispatchers.IO) {
            runCatching {
                val c = URL(backend.trimEnd('/') + MuzoWorkosCore.REFRESH_PATH).openConnection() as HttpURLConnection
                try {
                    c.requestMethod = "POST"
                    c.connectTimeout = 15_000
                    c.readTimeout = 15_000
                    c.doOutput = true
                    c.setRequestProperty("Content-Type", "application/json")
                    c.outputStream.use { it.write(MuzoWorkosCore.refreshBody(old).toByteArray()) }
                    if (c.responseCode !in 200..299) null else c.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    c.disconnect()
                }
            }.getOrNull()
        } ?: return false
        val tokens = MuzoWorkosCore.parseRefresh(body, old) ?: return false
        return finish(context, tokens.access, tokens.refresh) == null
    }
}
