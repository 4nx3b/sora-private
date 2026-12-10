package com.mochyy.mochymusic.muzo.cloud

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

sealed class WorkosCallbackResult {
    data class Success(val accessToken: String, val refreshToken: String?) : WorkosCallbackResult()
    data class Error(val message: String) : WorkosCallbackResult()
}

sealed class WorkosRefreshResult {
    data class Success(val accessToken: String, val refreshToken: String?) : WorkosRefreshResult()
    data class Error(val message: String) : WorkosRefreshResult()
}

/**
 * Pure parser and URL builder for Muzo WorkOS AuthKit sign-in & token refresh.
 */
object MuzoWorkosCore {

    val ALLOWED_CALLBACK_HOSTS: Set<String> = setOf(
        "web.muzo.dpdns.org",
        "muzo-api.kouzu.in"
    )

    private val jwtSegmentRegex = Regex("^[A-Za-z0-9_-]+$")
    private val lenientJson = Json { ignoreUnknownKeys = true; isLenient = true }

    fun loginUrl(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        return "$clean/api/auth/workos/login"
    }

    fun refreshUrl(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        return "$clean/api/auth/workos/refresh"
    }

    fun isJwtShaped(token: String?): Boolean {
        val clean = token?.trim().orEmpty()
        if (clean.isEmpty()) return false
        val parts = clean.split('.')
        return parts.size == 3 && parts.all { it.isNotEmpty() && jwtSegmentRegex.matches(it) }
    }

    fun parseWorkosCallback(urlString: String?): WorkosCallbackResult? {
        val raw = urlString?.trim().orEmpty()
        if (raw.isEmpty()) return null

        val uri = runCatching { URI(raw) }.getOrNull() ?: return null
        val host = uri.host?.lowercase()?.trim().orEmpty()
        if (host !in ALLOWED_CALLBACK_HOSTS) return null

        val params = LinkedHashMap<String, String>()
        // Parse query first, then fragment (#access_token=..&refresh_token=.. or #auth_error=..)
        parseUrlParams(uri.rawQuery, params)
        parseUrlParams(uri.rawFragment, params)

        val authError = params["auth_error"] ?: params["error"]
        if (!authError.isNullOrBlank()) {
            return WorkosCallbackResult.Error(authError)
        }

        val accessToken = params["access_token"]?.trim()
        if (!accessToken.isNullOrBlank()) {
            if (!isJwtShaped(accessToken)) {
                return WorkosCallbackResult.Error("Received invalid non-JWT access token")
            }
            val refreshToken = params["refresh_token"]?.trim()?.takeIf { it.isNotEmpty() }
            return WorkosCallbackResult.Success(accessToken = accessToken, refreshToken = refreshToken)
        }

        return null
    }

    fun parseRefreshResponse(rawJson: String?): WorkosRefreshResult {
        val text = rawJson?.trim().orEmpty()
        if (text.isEmpty()) return WorkosRefreshResult.Error("Empty refresh response")

        val obj = runCatching { lenientJson.decodeFromString<JsonObject>(text) }.getOrNull()
            ?: return WorkosRefreshResult.Error("Invalid refresh response format")

        val errorMsg = obj["error"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        if (errorMsg != null) {
            return WorkosRefreshResult.Error(errorMsg)
        }

        val accessToken = (obj["access_token"] ?: obj["token"] ?: obj["accessToken"])
            ?.jsonPrimitive?.contentOrNull?.trim()
        if (!isJwtShaped(accessToken)) {
            return WorkosRefreshResult.Error("Refresh response did not return a valid JWT access token")
        }

        val refreshToken = (obj["refresh_token"] ?: obj["refreshToken"])
            ?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

        return WorkosRefreshResult.Success(accessToken = accessToken!!, refreshToken = refreshToken)
    }

    private fun parseUrlParams(raw: String?, out: MutableMap<String, String>) {
        if (raw.isNullOrBlank()) return
        raw.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            val key = if (idx >= 0) pair.substring(0, idx) else pair
            val value = if (idx >= 0) pair.substring(idx + 1) else ""
            val decodedKey = decodeComponent(key)
            if (decodedKey.isNotBlank()) {
                out[decodedKey] = decodeComponent(value)
            }
        }
    }

    private fun decodeComponent(s: String): String =
        runCatching { URLDecoder.decode(s, StandardCharsets.UTF_8.name()) }.getOrDefault(s)
}
