package com.mochyy.mochymusic.muzo.cloud

import androidx.annotation.Keep
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Keep
@Serializable
data class MuzoCloudUser(
    val id: Long = 0L,
    val username: String = "",
    val name: String? = null,
    val email: String? = null,
    val avatar: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("has_password") val hasPassword: Boolean = true,
    @SerialName("has_google") val hasGoogle: Boolean = false,
    val premium: Int = 0,
    @SerialName("premium_until") val premiumUntil: String? = null,
    @SerialName("is_lifetime") val isLifetime: Boolean = false,
    @SerialName("referral_code") val referralCode: String? = null,
    @SerialName("referred_by") val referredBy: String? = null
) {
    val bestAvatar: String? get() = avatarUrl?.takeIf { it.isNotBlank() } ?: avatar?.takeIf { it.isNotBlank() }
    val displayTitle: String get() = name?.takeIf { it.isNotBlank() } ?: username.ifBlank { "Muzo User" }
}

@Keep
@Serializable
data class AuthSessionResponse(
    val message: String = "",
    val token: String = "",
    val user: MuzoCloudUser? = null
)

@Keep
@Serializable
data class MeResponse(
    val user: MuzoCloudUser? = null
)

@Keep
@Serializable
data class DeleteSummaryData(
    val username: String = "",
    val email: String = "",
    val playlistsCount: Int = 0,
    val historyCount: Int = 0,
    val favoritesCount: Int = 0,
    val followedCount: Int = 0
)

@Keep
@Serializable
data class DeleteVerifyResponse(
    val message: String = "",
    val dataSummary: DeleteSummaryData? = null
)

@Keep
@Serializable
data class MuzoCloudSong(
    val videoId: String = "",
    val title: String = "",
    val channelName: String? = null,
    val thumbnail: String? = null,
    val duration: Int? = null,
    val albumName: String? = null,
    val albumId: String? = null,
    @SerialName("play_count") val playCount: Int? = null,
    @SerialName("added_at") val addedAt: String? = null
)

@Keep
@Serializable
data class MuzoFollowedArtist(
    val browseId: String = "",
    val name: String = "",
    val thumbnail: String? = null,
    val type: String = "artist"
)

@Keep
@Serializable
data class MuzoCreatorSummary(
    val id: Long = 0L,
    val username: String = "",
    val name: String? = null,
    val avatar: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Keep
@Serializable
data class MuzoCloudPlaylist(
    val id: Long = 0L,
    val name: String = "",
    val description: String? = null,
    val cover: String? = null,
    @SerialName("is_public") val isPublic: Boolean = false,
    @SerialName("share_code") val shareCode: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("song_count") val songCount: Int = 0,
    @SerialName("is_owner") val isOwner: Boolean = true,
    @SerialName("is_saved") val isSaved: Boolean = false,
    val creator: MuzoCreatorSummary? = null,
    val songs: List<MuzoCloudSong> = emptyList()
)

@Keep
@Serializable
data class MuzoUserDataStats(
    @SerialName("history_count") val historyCount: Int = 0,
    @SerialName("favorites_count") val favoritesCount: Int = 0,
    @SerialName("playlists_count") val playlistsCount: Int = 0,
    @SerialName("followed_artists_count") val followedArtistsCount: Int = 0
)

@Keep
@Serializable
data class MuzoUserDataBundle(
    val source: String = "cache",
    val user: MuzoCloudUser? = null,
    val stats: MuzoUserDataStats = MuzoUserDataStats(),
    val history: List<MuzoCloudSong> = emptyList(),
    val favorites: List<MuzoCloudSong> = emptyList(),
    val followedArtists: List<MuzoFollowedArtist> = emptyList(),
    val playlists: List<MuzoCloudPlaylist> = emptyList()
)

@Keep
@Serializable
data class MuzoBulkPlaylistInput(
    val name: String,
    val description: String? = null,
    val cover: String? = null,
    @SerialName("is_public") val isPublic: Boolean = false,
    val songs: List<MuzoCloudSong> = emptyList()
)

@Keep
@Serializable
data class MuzoBulkResult(
    val message: String = "",
    val added: Int = 0,
    val updated: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
    @SerialName("playlists_created") val playlistsCreated: Int = 0,
    @SerialName("playlists_matched") val playlistsMatched: Int = 0,
    @SerialName("songs_added") val songsAdded: Int = 0
)

@Keep
@Serializable
data class MuzoPrivacySettings(
    val showListeningStats: Boolean = true,
    val shareListeningActivity: Boolean = true
)

@Keep
@Serializable
data class MuzoPrivacyResponse(
    val privacy: MuzoPrivacySettings = MuzoPrivacySettings()
)

@Keep
@Serializable
data class MuzoPublicUser(
    val id: Long = 0L,
    val username: String = "",
    val name: String? = null,
    val avatarUrl: String? = null,
    val avatar: String? = null,
    @SerialName("avatar_url") val avatarUrlSnake: String? = null,
    val relationship: String? = null
) {
    val bestAvatar: String?
        get() = avatarUrl?.takeIf { it.isNotBlank() }
            ?: avatarUrlSnake?.takeIf { it.isNotBlank() }
            ?: avatar?.takeIf { it.isNotBlank() }
    val displayTitle: String get() = name?.takeIf { it.isNotBlank() } ?: username.ifBlank { "User" }
}

@Keep
@Serializable
data class MuzoNowPlaying(
    val key: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnail: String? = null,
    val isVideo: Boolean = false,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val at: Long = 0L
)

@Keep
@Serializable
data class MuzoFriendItem(
    val user: MuzoPublicUser = MuzoPublicUser(),
    val since: String? = null,
    val userId: Long = 0L,
    val online: Boolean = false,
    val nowPlaying: MuzoNowPlaying? = null,
    val updatedAt: Long = 0L
)

@Keep
@Serializable
data class MuzoFriendsResponse(
    val friends: List<MuzoFriendItem> = emptyList()
)

@Keep
@Serializable
data class MuzoFriendRequestEntry(
    val user: MuzoPublicUser = MuzoPublicUser(),
    val createdAt: String? = null
)

@Keep
@Serializable
data class MuzoFriendRequestsResponse(
    val incoming: List<MuzoFriendRequestEntry> = emptyList(),
    val outgoing: List<MuzoFriendRequestEntry> = emptyList()
)

@Keep
@Serializable
data class MuzoUserSearchResponse(
    val users: List<MuzoPublicUser> = emptyList()
)

@Keep
@Serializable
data class MuzoProfileCounts(
    val publicPlaylists: Int = 0,
    val publicUploads: Int = 0,
    val friends: Int = 0,
    val followers: Int = 0,
    val following: Int = 0
)

@Keep
@Serializable
data class MuzoPublicProfile(
    val id: Long = 0L,
    val username: String = "",
    val name: String? = null,
    val avatarUrl: String? = null,
    val avatar: String? = null,
    @SerialName("avatar_url") val avatarUrlSnake: String? = null,
    val counts: MuzoProfileCounts = MuzoProfileCounts(),
    val isFollowing: Boolean? = null,
    val followsYou: Boolean? = null,
    val relationship: String = "none",
    val online: Boolean = false,
    val nowPlaying: MuzoNowPlaying? = null,
    val playlists: List<MuzoCloudPlaylist> = emptyList()
) {
    val bestAvatar: String?
        get() = avatarUrl?.takeIf { it.isNotBlank() }
            ?: avatarUrlSnake?.takeIf { it.isNotBlank() }
            ?: avatar?.takeIf { it.isNotBlank() }
    val displayTitle: String get() = name?.takeIf { it.isNotBlank() } ?: username.ifBlank { "Muzo Listener" }
}

@Keep
@Serializable
data class MuzoPublicProfileResponse(
    val profile: MuzoPublicProfile = MuzoPublicProfile()
)

@Keep
@Serializable
data class MuzoPublicPlaylistResult(
    val id: Long = 0L,
    val name: String = "",
    val description: String? = null,
    val cover: String? = null,
    @SerialName("share_code") val shareCode: String? = null,
    @SerialName("is_public") val isPublic: Boolean = true,
    @SerialName("song_count") val songCount: Int = 0,
    val creator: MuzoCreatorSummary? = null
)

@Keep
@Serializable
data class MuzoPublicPlaylistSearchResponse(
    val query: String = "",
    val total: Int = 0,
    val results: List<MuzoPublicPlaylistResult> = emptyList()
)

@Keep
@Serializable
data class MuzoSimpleMessageResponse(
    val message: String = "",
    val status: String? = null,
    val following: Boolean? = null
)

// -----------------------------------------------------------------------------
// Chat & Realtime Presence (04-chat-realtime.md)
// -----------------------------------------------------------------------------

@Keep
@Serializable
data class MuzoChatReplyTo(
    val id: String = "",
    val from: Long = 0L,
    val text: String = "",
    val deleted: Boolean = false
)

@Keep
@Serializable
data class MuzoChatMessage(
    val id: String = "",
    val seq: Long = 0L,
    val rev: Long = 0L,
    val from: Long = 0L,
    val to: Long = 0L,
    val text: String = "",
    val clientId: String? = null,
    val sentAt: Long = 0L,
    val expiresAt: Long = 0L,
    val editedAt: Long? = null,
    val deleted: Boolean = false,
    val replyTo: MuzoChatReplyTo? = null
)

@Keep
@Serializable
data class MuzoChatConversation(
    val friendId: Long = 0L,
    val last: MuzoChatMessage? = null,
    val unread: Int = 0,
    val friend: MuzoPublicUser? = null
)

@Keep
@Serializable
data class MuzoPresence(
    val userId: Long = 0L,
    val online: Boolean = false,
    val nowPlaying: MuzoNowPlaying? = null,
    val updatedAt: Long = 0L,
    val user: MuzoPublicUser? = null
)

@Keep
@Serializable
data class MuzoConversationsResponse(
    val conversations: List<MuzoChatConversation> = emptyList(),
    val retentionHours: Int = 0,
    val notice: String = ""
)

@Keep
@Serializable
data class MuzoUnreadResponse(
    val counts: Map<String, Int> = emptyMap(),
    val total: Int = 0,
    val retentionHours: Int = 0,
    val notice: String = ""
)

@Keep
@Serializable
data class MuzoMessageSyncResponse(
    val epoch: String = "",
    val cursor: Long = 0L,
    val messages: List<MuzoChatMessage> = emptyList(),
    val hasMore: Boolean = false,
    val retentionHours: Int = 0,
    val notice: String = ""
)

@Keep
@Serializable
data class MuzoFriendMessagesResponse(
    val messages: List<MuzoChatMessage> = emptyList(),
    val friend: MuzoPublicUser? = null,
    val epoch: String = "",
    val cursor: Long = 0L,
    val hasMore: Boolean = false,
    val retentionHours: Int = 0,
    val notice: String = ""
)

@Keep
@Serializable
data class MuzoSingleMessageResponse(
    val message: MuzoChatMessage = MuzoChatMessage(),
    val retentionHours: Int = 0,
    val notice: String = ""
)

@Keep
@Serializable
data class MuzoSuccessResponse(
    val success: Boolean = false
)
