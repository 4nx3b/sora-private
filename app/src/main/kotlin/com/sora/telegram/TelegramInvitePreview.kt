package com.sora.telegram

data class TelegramInvitePreview(
    val link: String,
    val chatId: Long,
    val title: String,
    val memberCount: Int,
    val alreadyJoined: Boolean,
)
