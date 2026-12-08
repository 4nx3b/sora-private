package com.mochyy.mochymusic.muzo

import android.content.Context
import com.mochyy.mochymusic.muzo.MuzoAuthService.Answer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

object MuzoSocialService {

    private val JsonType = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private class Raw(val code: Int, val body: String?)

    private suspend fun request(context: Context, method: String, path: String, body: JsonObject?): Raw =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = muzoBackendUrl(context).trim().trimEnd('/')
                val builder = Request.Builder().url("$base$path").header("Accept", "application/json")
                MuzoSession.token(context)?.let { builder.header("Authorization", "Bearer $it") }
                val requestBody = body?.toString()?.toRequestBody(JsonType)
                    ?: if (method == "POST") "{}".toRequestBody(JsonType) else null
                builder.method(method, requestBody)
                MuzoAuthService.client.newCall(builder.build()).execute().use { r ->
                    Raw(r.code, r.body.string().takeIf { it.isNotBlank() })
                }
            }.getOrElse { Raw(0, null) }
        }

    private suspend fun <T> call(
        context: Context,
        method: String,
        path: String,
        body: JsonObject? = null,
        ok: (String) -> T,
    ): Answer<T> {
        val raw = request(context, method, path, body)
        if (raw.code !in 200..299) {
            val error = raw.body?.let { runCatching { (json.parseToJsonElement(it) as? JsonObject)?.get("error") as? JsonPrimitive }.getOrNull()?.contentOrNull }
                ?: if (raw.code == 0) "Unreachable" else "HTTP ${raw.code}"
            return Answer.Fail(error, raw.code)
        }
        return runCatching { Answer.Ok(ok(raw.body.orEmpty())) }.getOrElse { Answer.Fail("Unexpected answer", raw.code) }
    }

    private fun enc(value: String) = MuzoService.encode(value)

    internal suspend fun get(context: Context, path: String): Answer<String> = call(context, "GET", path) { it }

    /**
     * A user's public profile. Its bio, interests, links and featured come from the "Sora profile" card playlist
     * (MuzoProfileCard.kt); when the profile listed that playlist without its description, the card is read from the
     * public playlist route instead.
     */
    suspend fun profile(context: Context, username: String): Answer<MuzoProfile> {
        val r = call(context, "GET", "/api/users/${enc(username)}/profile") { MuzoSocialParse.profile(it) ?: error("no profile") }
        val p = (r as? Answer.Ok)?.value ?: return r
        val code = p.cardShareCode ?: return r
        val description = (call(context, "GET", "/api/playlists/public/${enc(code)}") { MuzoSocialParse.playlistDescription(it) } as? Answer.Ok)?.value
        return Answer.Ok(p.withCard(decodeProfileCard(description)))
    }

    /**
     * Saves what Muzo's account route stores (PUT /api/user/profile): the display name and the avatar URL. It stores
     * nothing else; the Threads-style fields go through saveProfileCard. A blank name is never sent (the server would
     * reset it to the username).
     */
    suspend fun updateProfile(
        context: Context,
        name: String? = null,
        avatarUrl: String? = null,
    ): Answer<Unit> =
        call(context, "PUT", "/api/user/profile", buildJsonObject {
            name?.takeIf { it.isNotBlank() }?.let { put("name", it.trim()) }
            avatarUrl?.takeIf { it.isNotBlank() }?.let { put("avatar_url", it.trim()) }
        }) {}

    /** GET /api/playlists, raw: your own and saved playlists */
    suspend fun myPlaylists(context: Context): Answer<String> = call(context, "GET", "/api/playlists") { it }

    /**
     * Publishes the card as a public, empty "Sora profile" playlist. Muzo can't change a playlist's description after
     * creation (PUT /api/playlists/:id takes only name, cover and visibility), so a new card is created first and the
     * old ones are deleted only after that succeeded: a failure part-way leaves the previous card in place.
     */
    suspend fun saveProfileCard(context: Context, card: MuzoProfileCard): Answer<String> {
        val listBody = when (val r = myPlaylists(context)) {
            is Answer.Ok -> r.value
            is Answer.Fail -> return r
        }
        val old = muzoOwnProfileCardIds(listBody)
        val newId = when (val r = call(context, "POST", "/api/playlists", buildJsonObject {
            put("name", MuzoProfileCardName)
            put("description", encodeProfileCard(card))
            put("is_public", true)
        }) { muzoCreatedPlaylistId(it) }) {
            is Answer.Ok -> r.value ?: return Answer.Fail("Unexpected answer")
            is Answer.Fail -> return r
        }
        // confirm Muzo kept the description, reading the new playlist back (a short bounded retry, as library writes are
        // write-behind). Only then is the old card deleted, so a dropped or failed save leaves the previous card in place.
        val want = card.capped()
        var kept = false
        for (attempt in 0 until 3) {
            if (attempt > 0) delay(1000)
            val d = (call(context, "GET", "/api/playlists/public/${enc(newId)}") { MuzoSocialParse.playlistDescription(it) } as? Answer.Ok)?.value
            if (decodeProfileCard(d) == want) { kept = true; break }
        }
        if (!kept) {
            call(context, "DELETE", "/api/playlists/${enc(newId)}") {}
            return Answer.Fail(context.getString(com.mochyy.mochymusic.R.string.muzo_edit_card_dropped))
        }
        // a leftover old card is harmless: readers take the newest
        old.filter { it != newId }.forEach { call(context, "DELETE", "/api/playlists/${enc(it)}") {} }
        return Answer.Ok(newId)
    }

    /** PATCH /api/user/privacy with only the switches that changed; answers 503 while Muzo's social layer starts */
    suspend fun updatePrivacy(context: Context, showListeningStats: Boolean? = null, shareListeningActivity: Boolean? = null): Answer<Unit> =
        call(context, "PATCH", "/api/user/privacy", buildJsonObject {
            showListeningStats?.let { put("showListeningStats", it) }
            shareListeningActivity?.let { put("shareListeningActivity", it) }
        }) {}

    /**
     * PUT /api/user/avatar as multipart/form-data with the image file. The docs don't name the file field, so it is sent
     * as "avatar" and retried once as "image" when Muzo answers 400 (no image file). Returns the new avatar URL.
     */
    suspend fun uploadAvatar(context: Context, bytes: ByteArray, mime: String): Answer<String> {
        suspend fun send(field: String): Raw = withContext(Dispatchers.IO) {
            runCatching {
                val base = muzoBackendUrl(context).trim().trimEnd('/')
                val body = okhttp3.MultipartBody.Builder()
                    .setType(okhttp3.MultipartBody.FORM)
                    .addFormDataPart(field, "avatar.jpg", bytes.toRequestBody(mime.toMediaType()))
                    .build()
                val builder = Request.Builder().url("$base/api/user/avatar").header("Accept", "application/json").put(body)
                MuzoSession.token(context)?.let { builder.header("Authorization", "Bearer $it") }
                MuzoAuthService.client.newCall(builder.build()).execute().use { r ->
                    Raw(r.code, r.body.string().takeIf { it.isNotBlank() })
                }
            }.getOrElse { Raw(0, null) }
        }
        var raw = send("avatar")
        if (raw.code == 400) raw = send("image")
        val obj = raw.body?.let { runCatching { json.parseToJsonElement(it) as? JsonObject }.getOrNull() }
        fun text(o: JsonObject?, k: String) = (o?.get(k) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        if (raw.code !in 200..299) {
            return Answer.Fail(text(obj, "error") ?: if (raw.code == 0) "Unreachable" else "HTTP ${raw.code}", raw.code)
        }
        val user = obj?.get("user") as? JsonObject
        val url = text(obj, "avatar_url") ?: text(obj, "avatar") ?: text(user, "avatar_url") ?: text(user, "avatar")
        return if (url != null) Answer.Ok(url) else Answer.Fail("Unexpected answer", raw.code)
    }

    suspend fun searchUsers(context: Context, query: String): Answer<List<MuzoPerson>> =
        call(context, "GET", "/api/users/search?q=${enc(query)}") { MuzoSocialParse.people(it) }

    suspend fun friends(context: Context): Answer<List<MuzoPerson>> =
        call(context, "GET", "/api/friends") { MuzoSocialParse.people(it) }

    suspend fun friendRequests(context: Context): Answer<List<MuzoFriendRequest>> =
        call(context, "GET", "/api/friends/requests") { MuzoSocialParse.requests(it) }

    suspend fun sendFriendRequest(context: Context, userId: String, username: String): Answer<Unit> =
        call(context, "POST", "/api/friends/requests", buildJsonObject {
            userId.toLongOrNull()?.let { put("userId", it) } ?: put("userId", userId)
            put("username", username)
        }) {}

    suspend fun acceptRequest(context: Context, requestId: String): Answer<Unit> =
        call(context, "POST", "/api/friends/requests/${enc(requestId)}/accept") {}

    suspend fun declineRequest(context: Context, requestId: String): Answer<Unit> =
        call(context, "POST", "/api/friends/requests/${enc(requestId)}/decline") {}

    suspend fun removeFriend(context: Context, userId: String): Answer<Unit> =
        call(context, "DELETE", "/api/friends/${enc(userId)}") {}

    suspend fun follow(context: Context, userId: String): Answer<Unit> =
        call(context, "POST", "/api/users/${enc(userId)}/follow") {}

    suspend fun unfollow(context: Context, userId: String): Answer<Unit> =
        call(context, "DELETE", "/api/users/${enc(userId)}/follow") {}

    suspend fun thread(context: Context, userId: String): Answer<List<MuzoMessage>> {
        val me = muzoCachedUser(context)?.id?.takeIf { it != 0L }?.toString()
        return call(context, "GET", "/api/messages/${enc(userId)}") { MuzoSocialParse.messages(it, me) }
    }

    suspend fun sendText(context: Context, userId: String, text: String): Answer<Unit> =
        call(context, "POST", "/api/messages/${enc(userId)}", buildJsonObject {
            put("content", text)
            put("text", text)
            put("type", "text")
        }) {}

    suspend fun sendSong(context: Context, userId: String, song: MuzoSharedSong): Answer<Unit> =
        call(context, "POST", "/api/messages/${enc(userId)}", buildJsonObject {
            put("content", song.title)
            put("type", "song")
            putJsonObject("song") {
                put("videoId", song.videoId)
                put("title", song.title)
                put("artist", song.artist)
                song.thumbnail?.let { put("thumbnail", it) }
            }
        }) {}

    suspend fun markRead(context: Context, userId: String): Answer<Unit> =
        call(context, "POST", "/api/messages/${enc(userId)}/read") {}
}
