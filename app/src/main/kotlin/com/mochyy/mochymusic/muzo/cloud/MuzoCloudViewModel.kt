package com.mochyy.mochymusic.muzo.cloud

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mochyy.mochymusic.muzo.cloud.DeleteSummaryData
import com.mochyy.mochymusic.muzo.cloud.MuzoBulkPlaylistInput
import com.mochyy.mochymusic.muzo.cloud.MuzoChatConversation
import com.mochyy.mochymusic.muzo.cloud.MuzoChatMessage
import com.mochyy.mochymusic.muzo.cloud.MuzoChatReplyTo
import com.mochyy.mochymusic.muzo.cloud.MuzoCloudClient
import com.mochyy.mochymusic.muzo.cloud.MuzoCloudPlaylist
import com.mochyy.mochymusic.muzo.cloud.MuzoCloudSong
import com.mochyy.mochymusic.muzo.cloud.MuzoCloudUser
import com.mochyy.mochymusic.muzo.cloud.MuzoFriendItem
import com.mochyy.mochymusic.muzo.cloud.MuzoFriendRequestsResponse
import com.mochyy.mochymusic.muzo.cloud.MuzoPresence
import com.mochyy.mochymusic.muzo.cloud.MuzoPrivacySettings
import com.mochyy.mochymusic.muzo.cloud.MuzoPublicPlaylistResult
import com.mochyy.mochymusic.muzo.cloud.MuzoPublicProfile
import com.mochyy.mochymusic.muzo.cloud.MuzoPublicUser
import com.mochyy.mochymusic.muzo.cloud.MuzoRealtimeClient
import com.mochyy.mochymusic.muzo.cloud.MuzoUserDataBundle
import com.mochyy.mochymusic.muzo.cloud.MuzoWorkos
import com.mochyy.mochymusic.muzo.cloud.RealtimeChatEvent
import com.mochyy.mochymusic.muzo.cloud.WorkosCallbackResult
import com.mochyy.mochymusic.muzo.cloud.WorkosPanelState
import com.mochyy.mochymusic.muzo.cloud.WsConnectionState
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class MuzoCloudViewModel(application: Application) : AndroidViewModel(application) {

    val isLoggedIn: StateFlow<Boolean> = MuzoCloudClient.isLoggedIn
    val currentUser: StateFlow<MuzoCloudUser?> = MuzoCloudClient.currentUser
    val workosPanelState: StateFlow<WorkosPanelState> = MuzoWorkos.panelState

    private val _userData = MutableStateFlow<MuzoUserDataBundle?>(null)
    val userData: StateFlow<MuzoUserDataBundle?> = _userData.asStateFlow()

    private val _privacy = MutableStateFlow(MuzoPrivacySettings())
    val privacy: StateFlow<MuzoPrivacySettings> = _privacy.asStateFlow()

    private val _friends = MutableStateFlow<List<MuzoFriendItem>>(emptyList())
    val friends: StateFlow<List<MuzoFriendItem>> = _friends.asStateFlow()

    private val _friendRequests = MutableStateFlow(MuzoFriendRequestsResponse())
    val friendRequests: StateFlow<MuzoFriendRequestsResponse> = _friendRequests.asStateFlow()

    private val _userSearchResults = MutableStateFlow<List<MuzoPublicUser>>(emptyList())
    val userSearchResults: StateFlow<List<MuzoPublicUser>> = _userSearchResults.asStateFlow()

    private val _playlistSearchResults = MutableStateFlow<List<MuzoPublicPlaylistResult>>(emptyList())
    val playlistSearchResults: StateFlow<List<MuzoPublicPlaylistResult>> = _playlistSearchResults.asStateFlow()

    private val _selectedProfile = MutableStateFlow<MuzoPublicProfile?>(null)
    val selectedProfile: StateFlow<MuzoPublicProfile?> = _selectedProfile.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _deleteSummary = MutableStateFlow<DeleteSummaryData?>(null)
    val deleteSummary: StateFlow<DeleteSummaryData?> = _deleteSummary.asStateFlow()

    val wsConnectionState: StateFlow<WsConnectionState> = MuzoRealtimeClient.connectionState
    val friendPresence: StateFlow<Map<Long, MuzoPresence>> = MuzoRealtimeClient.friendPresence
    val unreadCounts: StateFlow<Map<Long, Int>> = MuzoRealtimeClient.unreadCounts
    val typingByFriend: StateFlow<Map<Long, Long>> = MuzoRealtimeClient.typingByFriend
    val seenByFriend: StateFlow<Map<Long, Long>> = MuzoRealtimeClient.seenByFriend

    private val _conversations = MutableStateFlow<List<MuzoChatConversation>>(emptyList())
    val conversations: StateFlow<List<MuzoChatConversation>> = _conversations.asStateFlow()

    private val _activeChatFriend = MutableStateFlow<MuzoPublicUser?>(null)
    val activeChatFriend: StateFlow<MuzoPublicUser?> = _activeChatFriend.asStateFlow()

    private val _chatMessages = MutableStateFlow<Map<Long, List<MuzoChatMessage>>>(emptyMap())
    val chatMessages: StateFlow<Map<Long, List<MuzoChatMessage>>> = _chatMessages.asStateFlow()

    private val _chatHasMore = MutableStateFlow<Map<Long, Boolean>>(emptyMap())
    val chatHasMore: StateFlow<Map<Long, Boolean>> = _chatHasMore.asStateFlow()

    private val _isLoadingChat = MutableStateFlow(false)
    val isLoadingChat: StateFlow<Boolean> = _isLoadingChat.asStateFlow()

    private val _replyingTo = MutableStateFlow<MuzoChatMessage?>(null)
    val replyingTo: StateFlow<MuzoChatMessage?> = _replyingTo.asStateFlow()

    private val _editingMessage = MutableStateFlow<MuzoChatMessage?>(null)
    val editingMessage: StateFlow<MuzoChatMessage?> = _editingMessage.asStateFlow()

    init {
        MuzoCloudClient.init(application)
        if (MuzoCloudClient.isLoggedIn.value) {
            MuzoRealtimeClient.connectIfAuthenticated()
            refreshAll()
        }
        viewModelScope.launch {
            MuzoRealtimeClient.chatEvents.collect { event ->
                handleRealtimeEvent(event)
            }
        }
    }

    fun refreshAll() {
        if (!MuzoCloudClient.isLoggedIn.value) return
        MuzoRealtimeClient.connectIfAuthenticated()
        viewModelScope.launch {
            _isLoading.value = true
            val dataDeferred = async { MuzoCloudClient.getUserData() }
            val privacyDeferred = async { MuzoCloudClient.getPrivacy() }
            val friendsDeferred = async { MuzoCloudClient.getFriends() }
            val reqsDeferred = async { MuzoCloudClient.getFriendRequests() }
            val convsDeferred = async { MuzoCloudClient.getConversations() }

            dataDeferred.await()
                .onSuccess { _userData.value = it }
                .onFailure { err ->
                    val msg = err.message.orEmpty()
                    if (msg.contains("401") || msg.contains("403") ||
                        msg.contains("invalid", ignoreCase = true) ||
                        msg.contains("expired", ignoreCase = true)
                    ) {
                        val refreshed = MuzoWorkos.refreshSession()
                        if (refreshed.isSuccess) {
                            MuzoCloudClient.getUserData().onSuccess { _userData.value = it }
                        } else {
                            logout()
                            MuzoWorkos.setProblem("Session invalid or expired. Please sign in with Muzo.")
                        }
                    }
                }
            privacyDeferred.await().onSuccess { _privacy.value = it }
            friendsDeferred.await().onSuccess { _friends.value = it }
            reqsDeferred.await().onSuccess { _friendRequests.value = it }
            convsDeferred.await().onSuccess { _conversations.value = it.conversations }
            _isLoading.value = false
        }
    }

    fun completeWorkosSignIn(result: WorkosCallbackResult, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val res = MuzoWorkos.completeSignIn(result)
            _isLoading.value = false
            res.onSuccess { user ->
                refreshAll()
                onResult(true, "Signed in as ${user.displayTitle}")
            }.onFailure { err ->
                onResult(false, err.message ?: "Muzo sign-in failed")
            }
        }
    }

    fun login(emailOrUsername: String, password: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val res = MuzoCloudClient.login(emailOrUsername, password)
            _isLoading.value = false
            res.onSuccess {
                refreshAll()
                onResult(true, "Signed in as ${it.user?.displayTitle ?: emailOrUsername}")
            }.onFailure {
                onResult(false, it.message ?: "Sign in failed")
            }
        }
    }

    fun forgotPassword(email: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val res = MuzoCloudClient.forgotPassword(email)
            _isLoading.value = false
            res.onSuccess { onResult(true, it) }
                .onFailure { onResult(false, it.message ?: "Failed to send reset link") }
        }
    }

    fun updatePrivacy(showStats: Boolean, shareActivity: Boolean, onError: (String) -> Unit) {
        val previous = _privacy.value
        _privacy.value = MuzoPrivacySettings(showStats, shareActivity)
        viewModelScope.launch {
            MuzoCloudClient.updatePrivacy(showStats, shareActivity)
                .onSuccess { _privacy.value = it }
                .onFailure {
                    _privacy.value = previous
                    onError(it.message ?: "Could not save privacy settings")
                }
        }
    }

    fun togglePlaylistVisibility(identifier: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            MuzoCloudClient.togglePlaylistVisibility(identifier)
                .onSuccess { msg ->
                    MuzoCloudClient.getUserData().onSuccess { _userData.value = it }
                    onResult(msg)
                }
                .onFailure { onResult(it.message ?: "Failed to update visibility") }
        }
    }

    fun createPlaylist(
        name: String,
        description: String?,
        isPublic: Boolean,
        initialSongs: List<MuzoCloudSong> = emptyList(),
        onResult: (Boolean, String) -> Unit
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            onResult(false, "Please enter a playlist name")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            MuzoCloudClient.createPlaylist(cleanName, description, isPublic, initialSongs)
                .onSuccess { msg ->
                    MuzoCloudClient.getUserData().onSuccess { _userData.value = it }
                    _isLoading.value = false
                    onResult(true, msg)
                }
                .onFailure {
                    _isLoading.value = false
                    onResult(false, it.message ?: "Could not create playlist")
                }
        }
    }

    fun addSongToPlaylist(
        playlist: MuzoCloudPlaylist,
        song: MuzoCloudSong,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            MuzoCloudClient.addSongToPlaylist(playlist, song)
                .onSuccess { msg ->
                    MuzoCloudClient.getUserData().onSuccess { _userData.value = it }
                    onResult(msg)
                }
                .onFailure { onResult(it.message ?: "Could not add song") }
        }
    }

    fun renamePlaylist(
        identifier: String,
        name: String,
        description: String?,
        onResult: (Boolean, String) -> Unit
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            onResult(false, "Playlist name cannot be empty")
            return
        }
        viewModelScope.launch {
            MuzoCloudClient.renamePlaylist(identifier, cleanName, description)
                .onSuccess { msg ->
                    MuzoCloudClient.getUserData().onSuccess { _userData.value = it }
                    onResult(true, msg)
                }
                .onFailure { onResult(false, it.message ?: "Could not rename playlist") }
        }
    }

    fun deletePlaylist(identifier: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            MuzoCloudClient.deletePlaylist(identifier)
                .onSuccess { msg ->
                    MuzoCloudClient.getUserData().onSuccess { _userData.value = it }
                    onResult(true, msg)
                }
                .onFailure { onResult(false, it.message ?: "Could not delete playlist") }
        }
    }

    fun removeSongFromPlaylist(identifier: String, videoId: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            MuzoCloudClient.removeSongFromPlaylist(identifier, videoId)
                .onSuccess { msg ->
                    MuzoCloudClient.getUserData().onSuccess { _userData.value = it }
                    onResult(msg)
                }
                .onFailure { onResult(it.message ?: "Could not remove song") }
        }
    }

    fun searchUsers(query: String) {
        val clean = query.trim()
        if (clean.length < 2) {
            _userSearchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            MuzoCloudClient.searchUsers(clean)
                .onSuccess { _userSearchResults.value = it }
        }
    }

    fun searchPublicPlaylists(query: String, sort: String = "relevance") {
        viewModelScope.launch {
            _isLoading.value = true
            MuzoCloudClient.searchPublicPlaylists(query, sort)
                .onSuccess { _playlistSearchResults.value = it.results }
            _isLoading.value = false
        }
    }

    fun savePublicPlaylist(identifier: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            MuzoCloudClient.savePublicPlaylist(identifier)
                .onSuccess { msg ->
                    MuzoCloudClient.getUserData().onSuccess { _userData.value = it }
                    onResult(msg)
                }
                .onFailure { onResult(it.message ?: "Could not save playlist") }
        }
    }

    fun sendFriendRequest(usernameOrId: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            MuzoCloudClient.sendFriendRequest(usernameOrId)
                .onSuccess { status ->
                    refreshAll()
                    onResult(if (status == "friend") "You are now friends!" else "Friend request sent")
                }
                .onFailure { onResult(it.message ?: "Could not send request") }
        }
    }

    fun acceptFriendRequest(fromId: Long, onResult: (String) -> Unit) {
        viewModelScope.launch {
            MuzoCloudClient.acceptFriendRequest(fromId)
                .onSuccess {
                    refreshAll()
                    onResult("Friend request accepted")
                }
                .onFailure { onResult(it.message ?: "Failed to accept") }
        }
    }

    fun declineFriendRequest(fromId: Long, onResult: (String) -> Unit) {
        viewModelScope.launch {
            MuzoCloudClient.declineFriendRequest(fromId)
                .onSuccess {
                    refreshAll()
                    onResult("Request declined")
                }
                .onFailure { onResult(it.message ?: "Failed to decline") }
        }
    }

    fun unfriend(friendId: Long, onResult: (String) -> Unit) {
        viewModelScope.launch {
            MuzoCloudClient.unfriend(friendId)
                .onSuccess {
                    refreshAll()
                    onResult("Removed friend")
                }
                .onFailure { onResult(it.message ?: "Failed to remove friend") }
        }
    }

    fun loadPublicProfile(identifier: String) {
        viewModelScope.launch {
            MuzoCloudClient.getPublicProfile(identifier)
                .onSuccess { _selectedProfile.value = it }
        }
    }

    fun clearSelectedProfile() {
        _selectedProfile.value = null
    }

    fun toggleFollow(username: String, currentlyFollowing: Boolean, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val res = if (currentlyFollowing) MuzoCloudClient.unfollowUser(username) else MuzoCloudClient.followUser(username)
            res.onSuccess { nowFollowing ->
                loadPublicProfile(username)
                onResult(if (nowFollowing) "Following @$username" else "Unfollowed @$username")
            }.onFailure {
                onResult(it.message ?: "Follow action failed")
            }
        }
    }

    fun requestDeleteOtp(email: String, password: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val res = MuzoCloudClient.requestDeleteOtp(email, password)
            _isLoading.value = false
            res.onSuccess { onResult(true, it) }
                .onFailure { onResult(false, it.message ?: "Failed to send OTP") }
        }
    }

    fun verifyDeleteOtp(email: String, password: String, otp: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val res = MuzoCloudClient.verifyDeleteOtp(email, password, otp)
            _isLoading.value = false
            res.onSuccess {
                _deleteSummary.value = it.dataSummary
                onResult(true, it.message)
            }.onFailure {
                onResult(false, it.message ?: "Invalid OTP")
            }
        }
    }

    fun confirmDelete(email: String, otp: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val res = MuzoCloudClient.confirmDelete(email, otp)
            _isLoading.value = false
            res.onSuccess {
                _deleteSummary.value = null
                _userData.value = null
                _friends.value = emptyList()
                onResult(true, it)
            }.onFailure {
                onResult(false, it.message ?: "Account deletion failed")
            }
        }
    }

    fun logout() {
        MuzoCloudClient.logout()
        _userData.value = null
        _friends.value = emptyList()
        _friendRequests.value = MuzoFriendRequestsResponse()
        _conversations.value = emptyList()
        _chatMessages.value = emptyMap()
        _chatHasMore.value = emptyMap()
        _activeChatFriend.value = null
        _replyingTo.value = null
        _editingMessage.value = null
    }

    // -------------------------------------------------------------------------
    // Realtime Chat & Presence
    // -------------------------------------------------------------------------

    fun openChat(friend: MuzoPublicUser) {
        _activeChatFriend.value = friend
        _replyingTo.value = null
        _editingMessage.value = null


        MuzoRealtimeClient.connectIfAuthenticated()
        viewModelScope.launch {
            _isLoadingChat.value = true
            MuzoCloudClient.getFriendMessages(friend.id).onSuccess { resp ->
                _chatMessages.value = _chatMessages.value.toMutableMap().apply {
                    this[friend.id] = mergeMessages(this[friend.id].orEmpty(), resp.messages)
                }
                _chatHasMore.value = _chatHasMore.value.toMutableMap().apply {
                    this[friend.id] = resp.hasMore
                }
                val upTo = resp.messages.lastOrNull()?.sentAt ?: System.currentTimeMillis()
                markRead(friend.id, upTo)
            }
            _isLoadingChat.value = false
        }
    }

    fun closeChat() {
        _activeChatFriend.value = null
        _replyingTo.value = null
        _editingMessage.value = null
    }

    fun loadOlderMessages(friendId: Long) {
        if (_isLoadingChat.value) return
        val oldestSeq = _chatMessages.value[friendId]?.firstOrNull()?.seq ?: return
        viewModelScope.launch {
            _isLoadingChat.value = true
            MuzoCloudClient.getFriendMessages(friendId, before = oldestSeq, limit = 50).onSuccess { resp ->
                _chatMessages.value = _chatMessages.value.toMutableMap().apply {
                    this[friendId] = mergeMessages(resp.messages, this[friendId].orEmpty())
                }
                _chatHasMore.value = _chatHasMore.value.toMutableMap().apply {
                    this[friendId] = resp.hasMore
                }
            }
            _isLoadingChat.value = false
        }
    }

    fun startReply(message: MuzoChatMessage) {
        _editingMessage.value = null
        _replyingTo.value = message
    }

    fun clearReply() {
        _replyingTo.value = null
    }

    fun startEditing(message: MuzoChatMessage) {
        _replyingTo.value = null
        _editingMessage.value = message
    }

    fun clearEditing() {
        _editingMessage.value = null
    }

    fun onChatInputChanged(friendId: Long, text: String) {
        if (text.isNotBlank()) {
            MuzoRealtimeClient.sendTyping(friendId)
        }
    }

    fun sendChatText(friendId: Long, rawText: String, onError: (String) -> Unit = {}) {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 2000) return
        val editing = _editingMessage.value
        if (editing != null) {
            _editingMessage.value = null
            viewModelScope.launch {
                val res = MuzoRealtimeClient.editChatMessage(editing.id, text)
                    .recoverCatching { MuzoCloudClient.editMessage(friendId, editing.id, text).getOrThrow() }
                res.onSuccess { updated -> upsertMessage(friendId, updated) }
                    .onFailure { onError(it.message ?: "Could not edit message") }
            }
            return
        }

        val reply = _replyingTo.value
        _replyingTo.value = null
        val myId = currentUser.value?.id ?: 0L
        val clientId = "sf-${UUID.randomUUID().toString().take(12)}"
        val now = System.currentTimeMillis()


        viewModelScope.launch {
            val res = MuzoRealtimeClient.sendChatMessage(friendId, text, clientId, reply?.id)
                .recoverCatching { MuzoCloudClient.sendMessage(friendId, text, clientId, reply?.id).getOrThrow() }
            res.onSuccess { sent -> upsertMessage(friendId, sent) }
                .onFailure { onError(it.message ?: "Could not send message") }
        }
    }

    fun deleteChatMessage(friendId: Long, messageId: String, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            val res = MuzoRealtimeClient.deleteChatMessage(messageId)
                .recoverCatching { MuzoCloudClient.deleteMessage(friendId, messageId).getOrThrow() }
            res.onSuccess { tombstone -> upsertMessage(friendId, tombstone) }
                .onFailure { onError(it.message ?: "Could not delete message") }
        }
    }

    private fun markRead(friendId: Long, upTo: Long) {
        if (MuzoRealtimeClient.connectionState.value == WsConnectionState.CONNECTED) {
            MuzoRealtimeClient.sendChatRead(friendId, upTo)
        } else {
            viewModelScope.launch { MuzoCloudClient.markMessagesRead(friendId, upTo) }
        }
        _conversations.value = _conversations.value.map {
            if (it.friendId == friendId) it.copy(unread = 0) else it
        }
    }

    private fun handleRealtimeEvent(event: RealtimeChatEvent) {
        val myId = currentUser.value?.id ?: 0L
        when (event) {
            is RealtimeChatEvent.MessageReceived -> {
                val peerId = event.message.from
                upsertMessage(peerId, event.message, event.fromUser)
                if (_activeChatFriend.value?.id == peerId) {
                    markRead(peerId, event.message.sentAt)
                }
            }
            is RealtimeChatEvent.MessageEcho -> {
                upsertMessage(event.message.to, event.message)
            }
            is RealtimeChatEvent.MessageUpdated -> {
                val peerId = if (event.message.from == myId) event.message.to else event.message.from
                upsertMessage(peerId, event.message)
            }
            is RealtimeChatEvent.MessagesSynced -> {
                event.messages.forEach { msg ->
                    val peerId = if (msg.from == myId) msg.to else msg.from
                    upsertMessage(peerId, msg)
                }
            }
            is RealtimeChatEvent.FriendEvent -> {
                viewModelScope.launch {
                    MuzoCloudClient.getFriends().onSuccess { _friends.value = it }
                    MuzoCloudClient.getFriendRequests().onSuccess { _friendRequests.value = it }
                }
            }
            is RealtimeChatEvent.ChatSeen -> Unit
        }
    }

    private fun upsertMessage(friendId: Long, message: MuzoChatMessage, friendUser: MuzoPublicUser? = null) {
        _chatMessages.value = _chatMessages.value.toMutableMap().apply {
            this[friendId] = mergeMessages(this[friendId].orEmpty(), listOf(message))
        }
        val existingConvs = _conversations.value.toMutableList()
        val idx = existingConvs.indexOfFirst { it.friendId == friendId }
        val resolvedFriend = friendUser
            ?: existingConvs.getOrNull(idx)?.friend
            ?: _friends.value.firstOrNull { it.user.id == friendId || it.userId == friendId }?.user
        val unread = if (_activeChatFriend.value?.id == friendId || message.from == currentUser.value?.id) {
            0
        } else {
            MuzoRealtimeClient.unreadCounts.value[friendId] ?: (existingConvs.getOrNull(idx)?.unread ?: 0) + 1
        }
        val updatedConv = MuzoChatConversation(
            friendId = friendId,
            last = message,
            unread = unread,
            friend = resolvedFriend
        )
        if (idx >= 0) {
            existingConvs.removeAt(idx)
        }
        existingConvs.add(0, updatedConv)
        _conversations.value = existingConvs
    }

    private fun mergeMessages(existing: List<MuzoChatMessage>, incoming: List<MuzoChatMessage>): List<MuzoChatMessage> {
        if (incoming.isEmpty()) return existing
        val byId = LinkedHashMap<String, MuzoChatMessage>(existing.size + incoming.size)
        existing.forEach { byId[it.id] = it }
        incoming.forEach { byId[it.id] = it }
        return byId.values.sortedWith(compareBy<MuzoChatMessage> { it.seq }.thenBy { it.sentAt })
    }
}
