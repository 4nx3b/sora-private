// MuzoWorkosCore.kt
// The pure half of "Sign in with Muzo": the Muzo server's own WorkOS AuthKit sign-in (Google, GitHub, email), which gives a
// real Muzo session, unlike Muzo Data Connect's key. No Android imports, so plain JUnit can test it.
//
// How the Muzo server hands the session back (probed Dec 8, and read from the Muzo web app's useMuzoAuth bundle):
//   GET  /api/auth/workos/login     -> 302 to api.workos.com/user_management/authorize (redirect params are ignored)
//   GET  /api/auth/workos/callback  -> 302 to https://web.muzo.dpdns.org/#access_token=..&refresh_token=..
//                                      or #auth_error=<message> when it failed or expired
//   POST /api/auth/workos/refresh {refresh_token} -> {access_token, refresh_token}
// The web app needs both tokens before it counts the sign-in, and so does this.

package com.mochyy.mochymusic.muzo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.net.URLDecoder

object MuzoWorkosCore {
    const val LOGIN_PATH = "/api/auth/workos/login"
    const val REFRESH_PATH = "/api/auth/workos/refresh"
    /** where the callback sends the browser after sign-in */
    const val WEB_HOST = "web.muzo.dpdns.org"
    /** the Muzo server the login and callback run on */
    const val API_HOST = "muzo-api.kouzu.in"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    sealed interface Return {
        data class Tokens(val access: String, val refresh: String) : Return
        data class Error(val message: String) : Return
    }

    fun loginUrl(backend: String): String = backend.trim().trimEnd('/') + LOGIN_PATH

    private fun hostOf(url: String): String? =
        runCatching { java.net.URI(url).host }.getOrNull()?.lowercase()

    /** only the two hosts in the documented flow may hand a session over: the web app and the Muzo server */
    fun isTrustedHost(host: String?): Boolean = host == WEB_HOST || host == API_HOST

    private val JwtShape = Regex("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$")

    /** three non-empty base64url parts separated by dots */
    fun looksLikeJwt(value: String): Boolean = JwtShape.matches(value)

    private fun params(part: String): Map<String, String> =
        part.removePrefix("#").removePrefix("?").split('&').mapNotNull { pair ->
            if (pair.isBlank()) return@mapNotNull null
            val name = pair.substringBefore('=')
            val value = pair.substringAfter('=', "")
            runCatching { URLDecoder.decode(name, "UTF-8") to URLDecoder.decode(value, "UTF-8") }.getOrNull()
        }.toMap()

    /** the sign-in result in a return URL (fragment first, like the web app), or null when this URL is not a return */
    fun parseReturn(url: String): Return? {
        if (!isTrustedHost(hostOf(url))) return null
        val fragment = params(url.substringAfter('#', ""))
        val query = params(url.substringBefore('#').substringAfter('?', ""))
        val access = fragment["access_token"]?.takeIf { looksLikeJwt(it) }
        val refresh = fragment["refresh_token"]?.takeIf { it.isNotBlank() }
        if (access != null && refresh != null) return Return.Tokens(access, refresh)
        val error = (fragment["auth_error"] ?: fragment["error"] ?: query["auth_error"])?.takeIf { it.isNotBlank() }
        return error?.let { Return.Error(it) }
    }

    /** the {access_token, refresh_token} body of POST /api/auth/workos/refresh (the old refresh token is kept if none came) */
    fun parseRefresh(body: String, oldRefresh: String): Return.Tokens? {
        val o = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        fun text(name: String) = (o[name] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.takeIf { it.isNotBlank() }
        val access = text("access_token")?.takeIf { looksLikeJwt(it) } ?: return null
        return Return.Tokens(access, text("refresh_token") ?: oldRefresh)
    }

    /** {"refresh_token": ...} */
    fun refreshBody(refresh: String): String =
        JsonObject(mapOf("refresh_token" to JsonPrimitive(refresh))).toString()
}
