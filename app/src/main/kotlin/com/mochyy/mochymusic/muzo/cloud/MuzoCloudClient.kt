package com.mochyy.mochymusic.muzo.cloud

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json as ktorJson
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Unified client and session store for the Muzo Cloud backend (Auth, Library Sync, Friends, Privacy, and Public
 * Playlists). Sora wiring: its own OkHttp Ktor client, the backend from Sora's muzoBackendUrl setting (useBackend), and
 * private SharedPreferences (Sora has no security-crypto, so this is less protected than EncryptedSharedPreferences).
 */
object MuzoCloudClient {

    private const val PREFS_NAME = "MuzoCloudPrefs"
    private const val KEY_TOKEN = "jwt_token"
    private const val KEY_USER_JSON = "cached_user_json"

    private const val DEFAULT_MUZO_API_URL = "https://muzo-api.kouzu.in"

    @Volatile
    private var configuredBase: String? = null

    val baseUrl: String
        get() = configuredBase?.trim()?.trimEnd('/')?.ifBlank { null } ?: DEFAULT_MUZO_API_URL

    /** follow the backend chosen in Sora's Muzo settings (muzoBackendUrl) */
    suspend fun useBackend(context: Context) {
        configuredBase = runCatching { com.mochyy.mochymusic.muzo.muzoBackendUrl(context) }.getOrNull()
    }

    fun isBackendConfigured(): Boolean = baseUrl.isNotBlank()

    internal val sharedJson: Json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false; encodeDefaults = true }
    private val json: Json get() = sharedJson

    internal val sharedHttpClient: HttpClient by lazy {
        HttpClient(OkHttp) { install(ContentNegotiation) { ktorJson(sharedJson) } }
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    // Sora bridge: every save or clear here is mirrored into Sora's own Muzo session (MuzoSession / saveMuzoSession),
    // which MuzoSocialService, sync, friends, chat, profile and Listen together read
    @Volatile
    private var appContext: Context? = null
    private val bridgeScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    // the last write into Sora's session; awaitSessionBridge() lets a caller wait until MuzoSession holds the new token
    @Volatile
    private var lastBridge: kotlinx.coroutines.Job? = null
    suspend fun awaitSessionBridge() { lastBridge?.join() }

    private fun MuzoCloudUser.toSoraUser() = com.mochyy.mochymusic.muzo.MuzoAuthService.MuzoUser(
        id = id,
        username = username,
        name = name,
        email = email,
        avatar = avatar,
        avatar_url = avatarUrl,
        has_password = hasPassword,
        has_google = hasGoogle,
        premium = kotlinx.serialization.json.JsonPrimitive(premium),
        premium_until = premiumUntil,
        is_lifetime = isLifetime,
        referral_code = referralCode,
    )

    @Volatile
    private var overrideHttpClient: HttpClient? = null

    private val client: HttpClient
        get() = overrideHttpClient ?: sharedHttpClient

    private val _token = MutableStateFlow<String?>(null)
    val token: StateFlow<String?> = _token.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _currentUser = MutableStateFlow<MuzoCloudUser?>(null)
    val currentUser: StateFlow<MuzoCloudUser?> = _currentUser.asStateFlow()


    @androidx.annotation.VisibleForTesting
    internal fun setHttpClientForTest(httpClient: HttpClient?) {
        overrideHttpClient = httpClient
    }

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val appCtx = context.applicationContext
            appContext = appCtx
            // use the backend chosen in Sora's Muzo settings (muzoBackendUrl), not only the built-in default
            bridgeScope.launch { useBackend(appCtx) }
            // private app storage; Sora ships no security-crypto dependency
            val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp

            val rawToken = sp.getString(KEY_TOKEN, null)?.trim()?.takeIf { it.isNotBlank() }
            // Clear any old Muzo Data apiKey (e.g. muzo_live_...) that muzo-api.kouzu.in rejects
            val savedToken = if (rawToken != null && !MuzoWorkosCore.isJwtShaped(rawToken)) {
                sp.edit {
                    remove(KEY_TOKEN)
                    remove(KEY_USER_JSON)
                    remove(MuzoWorkos.MUZO_REFRESH_TOKEN_KEY)
                }
                null
            } else {
                rawToken
            }
            val savedUser = if (savedToken != null) {
                sp.getString(KEY_USER_JSON, null)?.let { raw ->
                    runCatching { json.decodeFromString<MuzoCloudUser>(raw) }.getOrNull()
                }
            } else {
                null
            }
            _token.value = savedToken
            _currentUser.value = savedUser
            _isLoggedIn.value = !savedToken.isNullOrBlank()
        }
    }

    private fun saveSession(token: String, user: MuzoCloudUser?) {
        val clean = token.trim()
        _token.value = clean
        _isLoggedIn.value = clean.isNotBlank()
        if (user != null) _currentUser.value = user
        prefs?.edit {
            putString(KEY_TOKEN, clean)
            if (user != null) {
                putString(KEY_USER_JSON, json.encodeToString(user))
            }
        }
        // bridge into Sora's session (never the demo account)
        val ctx = appContext
        val known = user ?: _currentUser.value
        if (ctx != null && clean.isNotBlank() && known != null) {
            lastBridge = bridgeScope.launch { com.mochyy.mochymusic.muzo.saveMuzoSession(ctx, clean, known.toSoraUser()) }
        }
    }

    fun getWorkosRefreshToken(): String? =
        prefs?.getString(MuzoWorkos.MUZO_REFRESH_TOKEN_KEY, null)?.trim()?.takeIf { it.isNotBlank() }

    private fun saveWorkosSession(token: String, user: MuzoCloudUser, refreshToken: String?) {
        saveSession(token, user)
        prefs?.edit {
            if (!refreshToken.isNullOrBlank()) {
                putString(MuzoWorkos.MUZO_REFRESH_TOKEN_KEY, refreshToken.trim())
            }
        }
    }

    suspend fun verifyAndSaveWorkosSession(
        accessToken: String,
        refreshToken: String?
    ): Result<MuzoCloudUser> = withContext(Dispatchers.IO) {
        if (!isBackendConfigured()) {
            return@withContext Result.failure(IllegalStateException("MUZO_API_URL is not configured"))
        }
        val cleanAccess = accessToken.trim()
        if (!MuzoWorkosCore.isJwtShaped(cleanAccess)) {
            return@withContext Result.failure(IllegalArgumentException("Access token is not a valid JWT"))
        }
        try {
            val res = client.get("$baseUrl/api/auth/me") {
                header(HttpHeaders.Authorization, "Bearer $cleanAccess")
            }
            if (!res.status.isSuccess()) {
                return@withContext Result.failure(extractError(res))
            }
            val me = res.body<MeResponse>()
            val user = me.user ?: return@withContext Result.failure(IllegalStateException("Empty user profile from /api/auth/me"))
            saveWorkosSession(cleanAccess, user, refreshToken)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to verify Muzo session"))
        }
    }

    suspend fun refreshWorkosSession(refreshToken: String): Result<MuzoCloudUser> =
        withContext(Dispatchers.IO) {
            if (!isBackendConfigured()) {
                return@withContext Result.failure(IllegalStateException("MUZO_API_URL is not configured"))
            }
            try {
                val res = client.post(MuzoWorkosCore.refreshUrl(baseUrl)) {
                    contentType(ContentType.Application.Json)
                    setBody(buildJsonObject {
                        put("refresh_token", refreshToken.trim())
                    })
                }
                val raw = res.bodyAsText()
                if (!res.status.isSuccess()) {
                    return@withContext Result.failure(extractError(res))
                }
                when (val parsed = MuzoWorkosCore.parseRefreshResponse(raw)) {
                    is WorkosRefreshResult.Error -> Result.failure(IllegalStateException(parsed.message))
                    is WorkosRefreshResult.Success -> verifyAndSaveWorkosSession(
                        accessToken = parsed.accessToken,
                        refreshToken = parsed.refreshToken ?: refreshToken
                    )
                }
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "Failed to refresh Muzo session"))
            }
        }

    fun logout() {
        MuzoRealtimeClient.disconnect()
        MuzoWorkos.clearState()
        _token.value = null
        _isLoggedIn.value = false
        _currentUser.value = null
        prefs?.edit {
            remove(KEY_TOKEN)
            remove(KEY_USER_JSON)
            remove(MuzoWorkos.MUZO_REFRESH_TOKEN_KEY)
        }
        // bridge: sign Sora's own Muzo session out too
        appContext?.let { ctx -> lastBridge = bridgeScope.launch { com.mochyy.mochymusic.muzo.clearMuzoSession(ctx) } }
    }

    private suspend fun extractError(response: HttpResponse): Exception {
        val raw = runCatching { response.bodyAsText() }.getOrDefault("")
        val serverMsg = runCatching {
            json.decodeFromString<JsonObject>(raw)["error"]?.jsonPrimitive?.content
        }.getOrNull()
        val msg = serverMsg?.takeIf { it.isNotBlank() } ?: when (response.status.value) {
            400 -> "Invalid request parameters (400)"
            401 -> "Invalid credentials or expired session (401)"
            403 -> "Access denied (403)"
            404 -> "Not found (404)"
            409 -> "Account or item already exists (409)"
            429 -> "Too many requests. Please try again later (429)"
            503 -> "Service is starting up, please try again in a moment (503)"
            in 500..599 -> "Server error (${response.status.value})"
            else -> "Request failed (${response.status.value})"
        }
        return Exception(msg)
    }

    private suspend inline fun <reified T> safeCall(crossinline block: suspend () -> HttpResponse): Result<T> =
        withContext(Dispatchers.IO) {
            if (!isBackendConfigured()) {
                return@withContext Result.failure(IllegalStateException("MUZO_API_URL is not configured"))
            }
            try {
                val res = block()
                if (!res.status.isSuccess()) {
                    return@withContext Result.failure(extractError(res))
                }
                Result.success(res.body<T>())
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "Network request failed"))
            }
        }

    private fun requireToken(): String =
        _token.value?.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Please sign in to Muzo Cloud first")

    // =========================================================================
    // 1. AUTHENTICATION & ACCOUNT LIFECYCLE
    // =========================================================================

    suspend fun signup(
        username: String,
        email: String,
        password: String,
        name: String? = null,
        referralCode: String? = null
    ): Result<AuthSessionResponse> = safeCall<AuthSessionResponse> {
        client.post("$baseUrl/api/auth/signup") {
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject {
                put("username", username.trim())
                put("email", email.trim())
                put("password", password)
                if (!name.isNullOrBlank()) put("name", name.trim())
                if (!referralCode.isNullOrBlank()) put("referral_code", referralCode.trim())
            })
        }
    }.onSuccess { saveSession(it.token, it.user) }

    suspend fun login(emailOrUsername: String, password: String): Result<AuthSessionResponse> =
        safeCall<AuthSessionResponse> {
            client.post("$baseUrl/api/auth/login") {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("email", emailOrUsername.trim())
                    put("password", password)
                })
            }
        }.onSuccess { saveSession(it.token, it.user) }

    suspend fun loginWithGoogle(idToken: String, referralCode: String? = null): Result<AuthSessionResponse> =
        safeCall<AuthSessionResponse> {
            client.post("$baseUrl/api/auth/google") {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("idToken", idToken)
                    if (!referralCode.isNullOrBlank()) put("referral_code", referralCode.trim())
                })
            }
        }.onSuccess { saveSession(it.token, it.user) }

    suspend fun getMe(): Result<MuzoCloudUser> = safeCall<MeResponse> {
        val jwt = requireToken()
        client.get("$baseUrl/api/auth/me") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
        }
    }.mapCatching { resp ->
        val user = resp.user ?: throw Exception("Empty user profile")
        _currentUser.value = user
        prefs?.edit { putString(KEY_USER_JSON, json.encodeToString(user)) }
        user
    }

    suspend fun forgotPassword(email: String): Result<String> = safeCall<MuzoSimpleMessageResponse> {
        client.post("$baseUrl/api/auth/forgot-password") {
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("email", email.trim()) })
        }
    }.map { it.message }

    suspend fun resetPassword(token: String, newPassword: String): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            client.post("$baseUrl/api/auth/reset-password") {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("token", token.trim())
                    put("password", newPassword)
                })
            }
        }.map { it.message }

    suspend fun requestDeleteOtp(email: String, password: String): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            client.post("$baseUrl/api/auth/delete-request") {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("email", email.trim().lowercase())
                    put("password", password)
                })
            }
        }.map { it.message }

    suspend fun verifyDeleteOtp(email: String, password: String, otp: String): Result<DeleteVerifyResponse> =
        safeCall {
            client.post("$baseUrl/api/auth/delete-verify") {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("email", email.trim().lowercase())
                    put("password", password)
                    put("otp", otp.trim())
                })
            }
        }

    suspend fun confirmDelete(email: String, otp: String): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            client.post("$baseUrl/api/auth/delete-confirm") {
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("email", email.trim().lowercase())
                    put("otp", otp.trim())
                })
            }
        }.map { it.message }.onSuccess { logout() }

    // =========================================================================
    // 2. CLOUD LIBRARY & BULK SYNC
    // =========================================================================

    suspend fun getUserData(): Result<MuzoUserDataBundle> = safeCall<MuzoUserDataBundle> {
        val jwt = requireToken()
        client.get("$baseUrl/api/user/data") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
        }
    }.onSuccess { bundle ->
        bundle.user?.let {
            _currentUser.value = it
            prefs?.edit { putString(KEY_USER_JSON, json.encodeToString(it)) }
        }
    }

    suspend fun bulkSyncHistory(songs: List<MuzoCloudSong>): Result<Int> {
        if (songs.isEmpty()) return Result.success(0)
        var synced = 0
        for (chunk in songs.chunked(1000)) {
            val res = safeCall<MuzoBulkResult> {
                val jwt = requireToken()
                client.post("$baseUrl/api/history/bulk") {
                    header(HttpHeaders.Authorization, "Bearer $jwt")
                    contentType(ContentType.Application.Json)
                    setBody(buildJsonObject {
                        putJsonArray("songs") {
                            chunk.forEach { add(json.encodeToJsonElement(MuzoCloudSong.serializer(), it)) }
                        }
                    })
                }
            }
            if (res.isFailure) return Result.failure(res.exceptionOrNull()!!)
            val r = res.getOrThrow()
            synced += r.added + r.updated
        }
        return Result.success(synced)
    }

    suspend fun bulkSyncFavorites(songs: List<MuzoCloudSong>): Result<Int> {
        if (songs.isEmpty()) return Result.success(0)
        var synced = 0
        for (chunk in songs.chunked(1000)) {
            val res = safeCall<MuzoBulkResult> {
                val jwt = requireToken()
                client.post("$baseUrl/api/favorites/bulk") {
                    header(HttpHeaders.Authorization, "Bearer $jwt")
                    contentType(ContentType.Application.Json)
                    setBody(buildJsonObject {
                        putJsonArray("songs") {
                            chunk.forEach { add(json.encodeToJsonElement(MuzoCloudSong.serializer(), it)) }
                        }
                    })
                }
            }
            if (res.isFailure) return Result.failure(res.exceptionOrNull()!!)
            synced += res.getOrThrow().added
        }
        return Result.success(synced)
    }

    suspend fun bulkSyncPlaylists(playlists: List<MuzoBulkPlaylistInput>): Result<Int> {
        if (playlists.isEmpty()) return Result.success(0)
        var syncedPlaylists = 0
        for (chunk in playlists.chunked(100)) {
            val res = safeCall<MuzoBulkResult> {
                val jwt = requireToken()
                client.post("$baseUrl/api/playlists/bulk") {
                    header(HttpHeaders.Authorization, "Bearer $jwt")
                    contentType(ContentType.Application.Json)
                    setBody(buildJsonObject {
                        putJsonArray("playlists") {
                            chunk.forEach { add(json.encodeToJsonElement(MuzoBulkPlaylistInput.serializer(), it)) }
                        }
                    })
                }
            }
            if (res.isFailure) return Result.failure(res.exceptionOrNull()!!)
            val r = res.getOrThrow()
            syncedPlaylists += r.playlistsCreated + r.playlistsMatched
        }
        return Result.success(syncedPlaylists)
    }

    suspend fun togglePlaylistVisibility(identifier: String): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.patch("$baseUrl/api/playlists/$identifier/visibility") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.message }

    suspend fun createPlaylist(
        name: String,
        description: String? = null,
        isPublic: Boolean = false,
        songs: List<MuzoCloudSong> = emptyList()
    ): Result<String> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Playlist name is required"))
        return bulkSyncPlaylists(
            listOf(
                MuzoBulkPlaylistInput(
                    name = cleanName,
                    description = description?.trim()?.takeIf { it.isNotBlank() },
                    isPublic = isPublic,
                    songs = songs
                )
            )
        ).map { "Playlist \"$cleanName\" created" }
    }

    suspend fun addSongToPlaylist(
        playlist: MuzoCloudPlaylist,
        song: MuzoCloudSong
    ): Result<String> = bulkSyncPlaylists(
        listOf(
            MuzoBulkPlaylistInput(
                name = playlist.name,
                description = playlist.description,
                cover = playlist.cover,
                isPublic = playlist.isPublic,
                songs = listOf(song)
            )
        )
    ).map { "Added \"${song.title}\" to ${playlist.name}" }

    suspend fun renamePlaylist(
        identifier: String,
        name: String,
        description: String? = null
    ): Result<String> = safeCall<MuzoSimpleMessageResponse> {
        val jwt = requireToken()
        client.patch("$baseUrl/api/playlists/$identifier") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject {
                put("name", name.trim())
                if (description != null) put("description", description.trim())
            })
        }
    }.map { it.message.ifBlank { "Playlist updated" } }

    suspend fun deletePlaylist(identifier: String): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.delete("$baseUrl/api/playlists/$identifier") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.message.ifBlank { "Playlist deleted" } }

    suspend fun removeSongFromPlaylist(identifier: String, videoId: String): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.delete("$baseUrl/api/playlists/$identifier/songs/$videoId") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.message.ifBlank { "Song removed from playlist" } }

    suspend fun searchPublicPlaylists(
        query: String,
        sort: String = "relevance",
        limit: Int = 20
    ): Result<MuzoPublicPlaylistSearchResponse> = safeCall {
        client.get("$baseUrl/api/playlists/public/search") {
            parameter("q", query.trim())
            parameter("sort", sort)
            parameter("limit", limit.coerceIn(1, 100))
        }
    }

    suspend fun savePublicPlaylist(identifier: String): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.post("$baseUrl/api/playlists/import/$identifier") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.message }

    // =========================================================================
    // 3. PRIVACY, FRIENDS, FOLLOWS & PROFILES
    // =========================================================================

    suspend fun getPrivacy(): Result<MuzoPrivacySettings> =
        safeCall<MuzoPrivacyResponse> {
            val jwt = requireToken()
            client.get("$baseUrl/api/user/privacy") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.privacy }

    suspend fun updatePrivacy(
        showListeningStats: Boolean,
        shareListeningActivity: Boolean
    ): Result<MuzoPrivacySettings> = safeCall<MuzoPrivacyResponse> {
        val jwt = requireToken()
        client.patch("$baseUrl/api/user/privacy") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject {
                put("showListeningStats", showListeningStats)
                put("shareListeningActivity", shareListeningActivity)
            })
        }
    }.map { it.privacy }

    suspend fun searchUsers(query: String): Result<List<MuzoPublicUser>> =
        safeCall<MuzoUserSearchResponse> {
            val jwt = requireToken()
            client.get("$baseUrl/api/users/search") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
                parameter("q", query.trim())
            }
        }.map { it.users }

    suspend fun getPublicProfile(identifier: String): Result<MuzoPublicProfile> =
        safeCall<MuzoPublicProfileResponse> {
            val jwt = _token.value?.takeIf { it.isNotBlank() }
            client.get("$baseUrl/api/users/${identifier.trim().removePrefix("@")}/profile") {
                if (jwt != null) header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.profile }

    suspend fun getFriends(): Result<List<MuzoFriendItem>> =
        safeCall<MuzoFriendsResponse> {
            val jwt = requireToken()
            client.get("$baseUrl/api/friends") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.friends }

    suspend fun getFriendRequests(): Result<MuzoFriendRequestsResponse> = safeCall {
        val jwt = requireToken()
        client.get("$baseUrl/api/friends/requests") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
        }
    }

    suspend fun sendFriendRequest(usernameOrId: String): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.post("$baseUrl/api/friends/requests") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
                contentType(ContentType.Application.Json)
                val idLong = usernameOrId.toLongOrNull()
                setBody(buildJsonObject {
                    if (idLong != null) put("userId", idLong) else put("username", usernameOrId.trim().removePrefix("@"))
                })
            }
        }.map { it.status ?: "outgoing" }

    suspend fun acceptFriendRequest(fromId: Long): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.post("$baseUrl/api/friends/requests/$fromId/accept") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.status ?: "friend" }

    suspend fun declineFriendRequest(fromId: Long): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.post("$baseUrl/api/friends/requests/$fromId/decline") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.status ?: "none" }

    suspend fun unfriend(friendId: Long): Result<String> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.delete("$baseUrl/api/friends/$friendId") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.status ?: "none" }

    suspend fun followUser(userIdOrUsername: String): Result<Boolean> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.post("$baseUrl/api/users/${userIdOrUsername.trim().removePrefix("@")}/follow") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.following ?: true }

    suspend fun unfollowUser(userIdOrUsername: String): Result<Boolean> =
        safeCall<MuzoSimpleMessageResponse> {
            val jwt = requireToken()
            client.delete("$baseUrl/api/users/${userIdOrUsername.trim().removePrefix("@")}/follow") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.following ?: false }

    // -------------------------------------------------------------------------
    // Chat REST routes (04-chat-realtime.md)
    // -------------------------------------------------------------------------

    suspend fun getConversations(): Result<MuzoConversationsResponse> = safeCall {
        val jwt = requireToken()
        client.get("$baseUrl/api/messages") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
        }
    }

    suspend fun getUnreadCounts(): Result<MuzoUnreadResponse> = safeCall {
        val jwt = requireToken()
        client.get("$baseUrl/api/messages/unread") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
        }
    }

    suspend fun syncMessages(after: Long = 0L, limit: Int = 500, v: Int = 2): Result<MuzoMessageSyncResponse> = safeCall {
        val jwt = requireToken()
        client.get("$baseUrl/api/messages/sync") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
            parameter("after", after)
            parameter("limit", limit.coerceIn(1, 500))
            parameter("v", v)
        }
    }

    suspend fun getFriendMessages(
        friendId: Long,
        before: Long? = null,
        after: Long? = null,
        limit: Int = 50,
        v: Int = 2
    ): Result<MuzoFriendMessagesResponse> = safeCall {
        val jwt = requireToken()
        client.get("$baseUrl/api/messages/$friendId") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
            if (before != null) {
                parameter("before", before)
                parameter("limit", limit.coerceIn(1, 100))
            } else {
                if (after != null) parameter("after", after)
                parameter("v", v)
            }
        }
    }

    suspend fun sendMessage(
        friendId: Long,
        text: String,
        clientId: String? = null,
        replyToId: String? = null
    ): Result<MuzoChatMessage> = safeCall<MuzoSingleMessageResponse> {
        val jwt = requireToken()
        client.post("$baseUrl/api/messages/$friendId") {
            header(HttpHeaders.Authorization, "Bearer $jwt")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject {
                put("text", text)
                if (!clientId.isNullOrBlank()) put("clientId", clientId)
                if (!replyToId.isNullOrBlank()) put("replyTo", replyToId)
            })
        }
    }.map { it.message }

    suspend fun markMessagesRead(friendId: Long, upTo: Long = System.currentTimeMillis()): Result<Boolean> =
        safeCall<MuzoSuccessResponse> {
            val jwt = requireToken()
            client.post("$baseUrl/api/messages/$friendId/read") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("upTo", upTo)
                })
            }
        }.map { it.success }

    suspend fun editMessage(friendId: Long, messageId: String, text: String): Result<MuzoChatMessage> =
        safeCall<MuzoSingleMessageResponse> {
            val jwt = requireToken()
            client.patch("$baseUrl/api/messages/$friendId/$messageId") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
                contentType(ContentType.Application.Json)
                setBody(buildJsonObject {
                    put("text", text)
                })
            }
        }.map { it.message }

    suspend fun deleteMessage(friendId: Long, messageId: String): Result<MuzoChatMessage> =
        safeCall<MuzoSingleMessageResponse> {
            val jwt = requireToken()
            client.delete("$baseUrl/api/messages/$friendId/$messageId") {
                header(HttpHeaders.Authorization, "Bearer $jwt")
            }
        }.map { it.message }
}
