// MuzoConnectCore.kt
// The pure half of "Connect to Muzo Data" (OAuth-style code flow with PKCE S256): verifier, challenge, the authorize
// URL, the redirect link check and a tolerant reader for the /api/connect/token answer. No Android imports, so plain JUnit
// can test it.
//
// What the Muzo Data docs say (data.kouzu.in/docs, Android sample): POST /api/connect/token answers
// { apiKey, user: { name, email }, isNewUser }, and the key is a Muzo Data API key (muzo_live_...) meant for data.kouzu.in
// calls as X-API-Key or Authorization: Bearer. The docs name no session token for muzo-api.kouzu.in.

package com.mochyy.mochymusic.muzo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object MuzoConnectCore {
    const val AUTH_BASE = "https://data.kouzu.in"
    const val SCHEME = "sora-muzo"
    const val HOST = "connect"
    const val PATH = "/callback"
    /** the host in the Muzo Data docs' Android sample (yourapp://muzo-connect), accepted too */
    const val DOCS_HOST = "muzo-connect"
    /** the one redirect_uri: sent to authorize and to the token call (they must match) */
    const val REDIRECT_URI = "$SCHEME://$HOST$PATH"
    const val APP_NAME = "Sora"

    private const val VerifierChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
    private val random = SecureRandom()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** a PKCE code verifier: 64 characters from the RFC 7636 unreserved set */
    fun newVerifier(length: Int = 64): String {
        require(length in 43..128)
        return buildString(length) { repeat(length) { append(VerifierChars[random.nextInt(VerifierChars.length)]) } }
    }

    /** a random state value (URL-safe) */
    fun newState(): String {
        val b = ByteArray(16).also(random::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b)
    }

    /** the S256 challenge: base64url(SHA-256(verifier)) without padding */
    fun challenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    fun authorizeUrl(state: String, challenge: String): String =
        "$AUTH_BASE/api/connect/authorize" +
            "?app=" + enc(APP_NAME) +
            "&state=" + enc(state) +
            "&redirect_uri=" + enc(REDIRECT_URI) +
            "&code_challenge=" + enc(challenge) +
            "&code_challenge_method=S256"

    /** the JSON body for POST /api/connect/token (same redirect_uri as authorize) */
    fun tokenBody(code: String, verifier: String): String =
        JsonObject(
            mapOf(
                "code" to JsonPrimitive(code),
                "code_verifier" to JsonPrimitive(verifier),
                "redirect_uri" to JsonPrimitive(REDIRECT_URI),
            ),
        ).toString()

    /**
     * REDIRECT_URI (SCHEME, HOST and PATH), or the legacy form with an empty path, and nothing else.
     * Takes plain strings so it is testable without android.net.Uri.
     */
    fun isConnectLink(scheme: String?, host: String?, path: String?): Boolean {
        if (!scheme.equals(SCHEME, ignoreCase = true)) return false
        val bare = path.isNullOrEmpty() || path == "/"
        return when {
            host.equals(HOST, ignoreCase = true) -> bare || path == PATH || path == "$PATH/"
            host.equals(DOCS_HOST, ignoreCase = true) -> bare
            else -> false
        }
    }

    /** the token call failed because the one-time code expired (five minutes) or was already used */
    fun isExpiredGrant(body: String): Boolean {
        val o = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return false
        return o.text("error").equals("invalid_grant", ignoreCase = true)
    }

    /** what the token answer carried: a session token (preferred) and/or an API key, plus who signed in */
    data class Result(
        val sessionToken: String? = null,
        val apiKey: String? = null,
        val name: String? = null,
        val email: String? = null,
        val username: String? = null,
        val isNewUser: Boolean? = null,
    ) {
        /** the values to try against the Muzo server, session first, without repeats */
        val candidates: List<String> get() = listOfNotNull(sessionToken, apiKey).distinct()
    }

    private val SessionNames = listOf("session_token", "sessionToken", "session", "jwt", "access_token", "token")
    private val KeyNames = listOf("apiKey", "api_key", "key")
    private val Jwt = Regex("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$")

    fun looksLikeJwt(s: String): Boolean = Jwt.matches(s)

    private fun JsonObject.text(name: String): String? =
        (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.takeIf { it.isNotBlank() }

    /** the session token and/or key from a token answer (top level, "data" or "user"); null when it has neither */
    fun parseToken(body: String): Result? {
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        val data = root["data"] as? JsonObject
        val scopes = listOfNotNull(root, data, root["user"] as? JsonObject, data?.get("user") as? JsonObject)
        val apiKey = scopes.firstNotNullOfOrNull { o -> KeyNames.firstNotNullOfOrNull { o.text(it) } }
        val session = scopes.firstNotNullOfOrNull { o -> SessionNames.firstNotNullOfOrNull { o.text(it) } }
            ?: scopes.firstNotNullOfOrNull { o ->
                o.keys.firstNotNullOfOrNull { k -> o.text(k)?.takeIf { it != apiKey && looksLikeJwt(it) } }
            }
        if (apiKey == null && session == null) return null
        val user = (root["user"] as? JsonObject) ?: (data?.get("user") as? JsonObject)
        return Result(
            sessionToken = session?.takeIf { it != apiKey },
            apiKey = apiKey,
            name = user?.text("name"),
            email = user?.text("email"),
            username = user?.text("username"),
            isNewUser = ((root["isNewUser"] ?: data?.get("isNewUser")) as? JsonPrimitive)?.booleanOrNull,
        )
    }

    /** the top-level key names of an answer (never its values), for the debug log */
    fun shapeOf(body: String): String =
        runCatching { (json.parseToJsonElement(body) as? JsonObject)?.keys?.joinToString() }.getOrNull() ?: "not JSON"

    /** error_description, else error, from a failed token answer */
    fun errorOf(body: String): String? {
        val o = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        return o.text("error_description") ?: o.text("error") ?: o.text("message")
    }
}
