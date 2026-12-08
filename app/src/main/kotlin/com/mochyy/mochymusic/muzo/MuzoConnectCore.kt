// MuzoConnectCore.kt
// The pure half of "Connect to Muzo Data" (OAuth-style code flow with PKCE S256): verifier, challenge, the authorize
// URL and a tolerant reader for the /api/connect/token answer. No Android imports, so plain JUnit can test it.

package com.mochyy.mochymusic.muzo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object MuzoConnectCore {
    const val AUTH_BASE = "https://data.kouzu.in"
    const val REDIRECT = "sora-muzo://connect"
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

    fun authorizeUrl(state: String, challenge: String, redirect: String = REDIRECT): String =
        "$AUTH_BASE/api/connect/authorize" +
            "?app=" + enc(APP_NAME) +
            "&state=" + enc(state) +
            "&redirect_uri=" + enc(redirect) +
            "&code_challenge=" + enc(challenge) +
            "&code_challenge_method=S256"

    /** the JSON body for POST /api/connect/token */
    fun tokenBody(code: String, verifier: String, redirect: String = REDIRECT): String =
        JsonObject(
            mapOf(
                "code" to JsonPrimitive(code),
                "code_verifier" to JsonPrimitive(verifier),
                "redirect_uri" to JsonPrimitive(redirect),
            ),
        ).toString()

    data class Result(val key: String, val name: String? = null, val email: String? = null)

    private val KeyNames = listOf("key", "api_key", "apiKey", "token", "access_token")

    private fun JsonObject.text(name: String): String? =
        (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.takeIf { it.isNotBlank() }

    /** the key from a token answer, at the top level or under "data"; null for anything else */
    fun parseToken(body: String): Result? {
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        for (o in listOfNotNull(root, root["data"] as? JsonObject)) {
            val key = KeyNames.firstNotNullOfOrNull { o.text(it) } ?: continue
            val user = o["user"] as? JsonObject
            return Result(key, user?.text("name"), user?.text("email"))
        }
        return null
    }

    /** the top-level key names of an unexpected answer (never its values), for the debug log */
    fun shapeOf(body: String): String =
        runCatching { (json.parseToJsonElement(body) as? JsonObject)?.keys?.joinToString() }.getOrNull() ?: "not JSON"

    /** error_description, else error, from a failed token answer */
    fun errorOf(body: String): String? {
        val o = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        return o.text("error_description") ?: o.text("error") ?: o.text("message")
    }
}
