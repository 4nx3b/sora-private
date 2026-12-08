package com.mochyy.mochymusic.muzo.cloud

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

enum class WsConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

sealed class RealtimeChatEvent {
    data class MessageReceived(val message: MuzoChatMessage, val fromUser: MuzoPublicUser? = null) : RealtimeChatEvent()
    data class MessageEcho(val message: MuzoChatMessage) : RealtimeChatEvent()
    data class MessageUpdated(val message: MuzoChatMessage) : RealtimeChatEvent()
    data class MessagesSynced(val messages: List<MuzoChatMessage>) : RealtimeChatEvent()
    data class ChatSeen(val byUserId: Long, val upTo: Long) : RealtimeChatEvent()
    data class FriendEvent(val type: String) : RealtimeChatEvent()
}

/**
 * Realtime WebSocket (`/ws`) client for Muzo Cloud Chat & Presence (04-chat-realtime.md).
 * Handles bearer auth, `hello` hydration, live presence, chat frames, `prev` gap sync,
 * and automatic exponential-backoff reconnects.
 */
object MuzoRealtimeClient {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json: Json get() = MuzoCloudClient.sharedJson

    private val wsOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .pingInterval(25, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .build()
    }

    private val _connectionState = MutableStateFlow(WsConnectionState.DISCONNECTED)
    val connectionState: StateFlow<WsConnectionState> = _connectionState.asStateFlow()

    private val _friendPresence = MutableStateFlow<Map<Long, MuzoPresence>>(emptyMap())
    val friendPresence: StateFlow<Map<Long, MuzoPresence>> = _friendPresence.asStateFlow()

    private val _unreadCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val unreadCounts: StateFlow<Map<Long, Int>> = _unreadCounts.asStateFlow()

    private val _typingByFriend = MutableStateFlow<Map<Long, Long>>(emptyMap())
    val typingByFriend: StateFlow<Map<Long, Long>> = _typingByFriend.asStateFlow()

    private val _seenByFriend = MutableStateFlow<Map<Long, Long>>(emptyMap())
    val seenByFriend: StateFlow<Map<Long, Long>> = _seenByFriend.asStateFlow()

    private val _chatEvents = MutableSharedFlow<RealtimeChatEvent>(extraBufferCapacity = 64)
    val chatEvents: SharedFlow<RealtimeChatEvent> = _chatEvents.asSharedFlow()

    @Volatile
    private var webSocket: WebSocket? = null

    @Volatile
    private var shouldStayConnected = false

    @Volatile
    private var reconnectAttempt = 0

    private var reconnectJob: Job? = null
    private var presenceHeartbeatJob: Job? = null
    private var syncJob: Job? = null

    @Volatile
    private var lastEpoch: String = ""

    @Volatile
    private var lastRevCursor: Long = 0L

    @Volatile
    private var lastPresencePayload: JsonObject? = null

    private val requestIdGen = AtomicLong(1L)
    private val pendingAcks = ConcurrentHashMap<Long, CompletableDeferred<Result<JsonObject>>>()
    private val lastTypingSentAt = ConcurrentHashMap<Long, Long>()

    fun connectIfAuthenticated() {
        val token = MuzoCloudClient.token.value?.trim()
        if (token.isNullOrBlank() || !MuzoCloudClient.isBackendConfigured()) {
            return
        }
        shouldStayConnected = true
        if (_connectionState.value == WsConnectionState.CONNECTED || _connectionState.value == WsConnectionState.CONNECTING) {
            return
        }
        openSocket(token)
    }

    fun disconnect() {
        shouldStayConnected = false
        reconnectJob?.cancel()
        presenceHeartbeatJob?.cancel()
        syncJob?.cancel()
        lastPresencePayload = null
        lastEpoch = ""
        lastRevCursor = 0L
        pendingAcks.values.forEach { it.complete(Result.failure(IllegalStateException("Disconnected"))) }
        pendingAcks.clear()
        webSocket?.close(1000, "Logged out")
        webSocket = null
        _connectionState.value = WsConnectionState.DISCONNECTED
        _friendPresence.value = emptyMap()
        _unreadCounts.value = emptyMap()
        _typingByFriend.value = emptyMap()
        _seenByFriend.value = emptyMap()
    }

    private fun buildWsUrl(): String {
        val base = MuzoCloudClient.baseUrl
        val wsBase = when {
            base.startsWith("https://") -> "wss://" + base.removePrefix("https://")
            base.startsWith("http://") -> "ws://" + base.removePrefix("http://")
            else -> "wss://$base"
        }
        return "$wsBase/ws"
    }

    private fun openSocket(token: String) {
        _connectionState.value = WsConnectionState.CONNECTING
        val request = Request.Builder()
            .url(buildWsUrl())
            .header("Authorization", "Bearer $token")
            .build()

        webSocket = wsOkHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                _connectionState.value = WsConnectionState.CONNECTED
                lastPresencePayload?.let { payload ->
                    sendFrame("presence.set", payload)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingFrame(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onSocketLost(code)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onSocketLost(response?.code ?: 0)
            }
        })
    }

    private fun onSocketLost(code: Int) {
        webSocket = null
        _connectionState.value = WsConnectionState.DISCONNECTED
        pendingAcks.values.forEach { it.complete(Result.failure(IllegalStateException("Connection lost"))) }
        pendingAcks.clear()

        if (code == 4401) {
            shouldStayConnected = false
            return
        }
        if (shouldStayConnected) {
            scheduleReconnect()
        }
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val delayMs = (2000L * (1L shl reconnectAttempt.coerceAtMost(4))).coerceAtMost(30_000L)
            reconnectAttempt++
            delay(delayMs)
            if (shouldStayConnected) {
                val token = MuzoCloudClient.token.value?.trim()
                if (!token.isNullOrBlank()) {
                    openSocket(token)
                }
            }
        }
    }

    private fun handleIncomingFrame(raw: String) {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return
        val type = root["t"]?.jsonPrimitive?.contentOrNull ?: return
        val reqId = root["id"]?.jsonPrimitive?.longOrNull
        val data = root["d"] as? JsonObject ?: JsonObject(emptyMap())

        when (type) {
            "ack" -> {
                if (reqId != null) {
                    pendingAcks.remove(reqId)?.complete(Result.success(data))
                }
            }
            "error" -> {
                if (reqId != null) {
                    val msg = data["message"]?.jsonPrimitive?.contentOrNull ?: "WebSocket error"
                    pendingAcks.remove(reqId)?.complete(Result.failure(IllegalStateException(msg)))
                }
            }
            "ping" -> {
                sendFrame("pong", JsonObject(emptyMap()))
            }
            "hello" -> handleHello(data)
            "presence.update", "presence.self" -> handlePresenceUpdate(data)
            "chat.message" -> {
                val msg = data["message"]?.let { runCatching { json.decodeFromJsonElement<MuzoChatMessage>(it) }.getOrNull() }
                val fromUser = data["from"]?.let { runCatching { json.decodeFromJsonElement<MuzoPublicUser>(it) }.getOrNull() }
                val prev = data["prev"]?.jsonPrimitive?.longOrNull
                checkPrevAndAdvance(prev, msg?.rev)
                if (msg != null) {
                    _unreadCounts.value = _unreadCounts.value.toMutableMap().apply {
                        this[msg.from] = (this[msg.from] ?: 0) + 1
                    }
                    _chatEvents.tryEmit(RealtimeChatEvent.MessageReceived(msg, fromUser))
                }
            }
            "chat.echo" -> {
                val msg = data["message"]?.let { runCatching { json.decodeFromJsonElement<MuzoChatMessage>(it) }.getOrNull() }
                val prev = data["prev"]?.jsonPrimitive?.longOrNull
                checkPrevAndAdvance(prev, msg?.rev)
                if (msg != null) {
                    _chatEvents.tryEmit(RealtimeChatEvent.MessageEcho(msg))
                }
            }
            "chat.updated" -> {
                val msg = data["message"]?.let { runCatching { json.decodeFromJsonElement<MuzoChatMessage>(it) }.getOrNull() }
                val prev = data["prev"]?.jsonPrimitive?.longOrNull
                checkPrevAndAdvance(prev, msg?.rev)
                if (msg != null) {
                    _chatEvents.tryEmit(RealtimeChatEvent.MessageUpdated(msg))
                }
            }
            "chat.seen" -> {
                val by = data["by"]?.jsonPrimitive?.longOrNull ?: return
                val upTo = data["upTo"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis()
                _seenByFriend.value = _seenByFriend.value.toMutableMap().apply { this[by] = upTo }
                _chatEvents.tryEmit(RealtimeChatEvent.ChatSeen(by, upTo))
            }
            "chat.typing" -> {
                val from = data["from"]?.jsonPrimitive?.longOrNull ?: return
                val now = System.currentTimeMillis()
                _typingByFriend.value = _typingByFriend.value.toMutableMap().apply { this[from] = now }
                scope.launch {
                    delay(4000L)
                    val current = _typingByFriend.value[from]
                    if (current == now) {
                        _typingByFriend.value = _typingByFriend.value.toMutableMap().apply { remove(from) }
                    }
                }
            }
            "friend.request", "friend.accepted", "friend.request.removed", "friend.removed" -> {
                _chatEvents.tryEmit(RealtimeChatEvent.FriendEvent(type))
            }
        }
    }

    private fun handleHello(data: JsonObject) {
        val friendsArr = data["friends"]?.let { runCatching { it.jsonArray }.getOrNull() }
        if (friendsArr != null) {
            val map = mutableMapOf<Long, MuzoPresence>()
            friendsArr.forEach { el ->
                runCatching { json.decodeFromJsonElement<MuzoPresence>(el) }.getOrNull()?.let { p ->
                    val id = p.userId.takeIf { it > 0L } ?: p.user?.id ?: 0L
                    if (id > 0L) map[id] = p.copy(userId = id)
                }
            }
            _friendPresence.value = map
        }

        val unreadObj = data["unread"] as? JsonObject
        if (unreadObj != null) {
            val map = mutableMapOf<Long, Int>()
            unreadObj.forEach { (k, v) ->
                val id = k.toLongOrNull()
                val count = v.jsonPrimitive.contentOrNull?.toIntOrNull()
                if (id != null && count != null) map[id] = count
            }
            _unreadCounts.value = map
        }

        val chatInfo = data["chat"] as? JsonObject
        if (chatInfo != null) {
            val epoch = chatInfo["epoch"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val cursor = chatInfo["cursor"]?.jsonPrimitive?.longOrNull ?: 0L
            if (epoch.isNotBlank() && lastEpoch.isNotBlank() && epoch != lastEpoch) {
                lastRevCursor = 0L
                triggerCatchUpSync(0L)
            } else if (cursor > lastRevCursor && lastRevCursor > 0L) {
                triggerCatchUpSync(lastRevCursor)
            } else if (lastRevCursor == 0L && cursor > 0L) {
                lastRevCursor = cursor
            }
            if (epoch.isNotBlank()) lastEpoch = epoch
        }
    }

    private fun handlePresenceUpdate(data: JsonObject) {
        val presence = runCatching { json.decodeFromJsonElement<MuzoPresence>(data) }.getOrNull() ?: return
        val id = presence.userId.takeIf { it > 0L } ?: presence.user?.id ?: return
        _friendPresence.value = _friendPresence.value.toMutableMap().apply {
            this[id] = presence.copy(userId = id)
        }
    }

    private fun checkPrevAndAdvance(prev: Long?, newRev: Long?) {
        if (prev != null && lastRevCursor > 0L && prev > lastRevCursor) {
            triggerCatchUpSync(lastRevCursor)
        }
        if (newRev != null && newRev > lastRevCursor) {
            lastRevCursor = newRev
        }
    }

    private fun triggerCatchUpSync(afterRev: Long) {
        if (syncJob?.isActive == true) return
        syncJob = scope.launch {
            var cursor = afterRev
            var hasMore = true
            var safety = 0
            while (hasMore && safety < 10) {
                safety++
                val res = MuzoCloudClient.syncMessages(after = cursor, limit = 500, v = 2)
                val body = res.getOrNull() ?: break
                if (body.epoch.isNotBlank() && lastEpoch.isNotBlank() && body.epoch != lastEpoch && cursor > 0L) {
                    lastEpoch = body.epoch
                    cursor = 0L
                    continue
                }
                if (body.epoch.isNotBlank()) lastEpoch = body.epoch
                if (body.messages.isNotEmpty()) {
                    _chatEvents.tryEmit(RealtimeChatEvent.MessagesSynced(body.messages))
                }
                cursor = body.cursor
                lastRevCursor = maxOf(lastRevCursor, cursor)
                hasMore = body.hasMore
            }
        }
    }

    private fun sendFrame(type: String, data: JsonElement, id: Long? = null): Boolean {
        val ws = webSocket ?: return false
        val frame = buildJsonObject {
            put("t", type)
            if (id != null) put("id", id)
            put("d", data)
        }
        return ws.send(frame.toString())
    }

    private suspend fun sendRequest(type: String, data: JsonObject): Result<JsonObject> {
        val id = requestIdGen.getAndIncrement()
        val deferred = CompletableDeferred<Result<JsonObject>>()
        pendingAcks[id] = deferred
        if (!sendFrame(type, data, id)) {
            pendingAcks.remove(id)
            return Result.failure(IllegalStateException("WebSocket not connected"))
        }
        val result = withTimeoutOrNull(8_000L) { deferred.await() }
        pendingAcks.remove(id)
        return result ?: Result.failure(IllegalStateException("WebSocket request timed out"))
    }

    suspend fun sendChatMessage(
        toUserId: Long,
        text: String,
        clientId: String,
        replyToId: String? = null
    ): Result<MuzoChatMessage> {
        val payload = buildJsonObject {
            put("to", toUserId)
            put("text", text)
            put("clientId", clientId)
            if (!replyToId.isNullOrBlank()) put("replyTo", replyToId)
        }
        return sendRequest("chat.send", payload).mapCatching { ack ->
            val msg = json.decodeFromJsonElement<MuzoChatMessage>(ack["message"]!!)
            val prev = ack["prev"]?.jsonPrimitive?.longOrNull
            checkPrevAndAdvance(prev, msg.rev)
            msg
        }
    }

    suspend fun editChatMessage(messageId: String, text: String): Result<MuzoChatMessage> {
        val payload = buildJsonObject {
            put("id", messageId)
            put("text", text)
        }
        return sendRequest("chat.edit", payload).mapCatching { ack ->
            val msg = json.decodeFromJsonElement<MuzoChatMessage>(ack["message"]!!)
            val prev = ack["prev"]?.jsonPrimitive?.longOrNull
            checkPrevAndAdvance(prev, msg.rev)
            msg
        }
    }

    suspend fun deleteChatMessage(messageId: String): Result<MuzoChatMessage> {
        val payload = buildJsonObject {
            put("id", messageId)
        }
        return sendRequest("chat.delete", payload).mapCatching { ack ->
            val msg = json.decodeFromJsonElement<MuzoChatMessage>(ack["message"]!!)
            val prev = ack["prev"]?.jsonPrimitive?.longOrNull
            checkPrevAndAdvance(prev, msg.rev)
            msg
        }
    }

    fun sendChatRead(friendId: Long, upTo: Long = System.currentTimeMillis()) {
        _unreadCounts.value = _unreadCounts.value.toMutableMap().apply { remove(friendId) }
        val payload = buildJsonObject {
            put("friendId", friendId)
            put("upTo", upTo)
        }
        sendFrame("chat.read", payload)
    }

    fun sendTyping(toUserId: Long) {
        val now = System.currentTimeMillis()
        val last = lastTypingSentAt[toUserId] ?: 0L
        if (now - last < 2000L) return
        lastTypingSentAt[toUserId] = now
        sendFrame("chat.typing", buildJsonObject { put("to", toUserId) })
    }

    fun updatePresence(
        item: MuzoNowPlaying?,
        isPlaying: Boolean,
        positionMs: Long
    ) {
        val payload = buildJsonObject {
            if (item == null) {
                put("item", kotlinx.serialization.json.JsonNull)
            } else {
                put("item", buildJsonObject {
                    put("key", item.key)
                    put("title", item.title)
                    put("artist", item.artist)
                    if (!item.thumbnail.isNullOrBlank()) put("thumbnail", item.thumbnail)
                    put("isVideo", item.isVideo)
                    put("durationMs", item.durationMs)
                })
            }
            put("isPlaying", isPlaying)
            put("positionMs", positionMs)
        }
        lastPresencePayload = payload
        sendFrame("presence.set", payload)

        presenceHeartbeatJob?.cancel()
        if (item != null && isPlaying) {
            presenceHeartbeatJob = scope.launch {
                while (true) {
                    delay(30_000L)
                    lastPresencePayload?.let { sendFrame("presence.set", it) }
                }
            }
        }
    }
}
