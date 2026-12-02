package com.mochyy.mochymusic.telegram

sealed interface TelegramTarget {
    data class Username(val name: String) : TelegramTarget
    data class InviteLink(val link: String) : TelegramTarget
    data class Query(val text: String) : TelegramTarget
    data object Invalid : TelegramTarget
}

private val UsernameRule = Regex("^[A-Za-z][A-Za-z0-9_]{3,31}$")
private val HashRule = Regex("^[A-Za-z0-9_-]{8,}$")

fun parseTelegramTarget(input: String): TelegramTarget {
    val raw = input.trim()
    if (raw.isEmpty()) return TelegramTarget.Invalid
    val lower = raw.lowercase()
    if (lower.startsWith("tg://join?invite=")) {
        val hash = raw.substringAfter("=").substringBefore('&')
        return if (HashRule.matches(hash)) TelegramTarget.InviteLink("https://t.me/+$hash") else TelegramTarget.Invalid
    }
    if (lower.startsWith("tg://resolve?domain=")) {
        val name = raw.substringAfter("=").substringBefore('&')
        return if (UsernameRule.matches(name)) TelegramTarget.Username(name) else TelegramTarget.Invalid
    }
    val path = lower.removePrefix("https://").removePrefix("http://").removePrefix("www.")
    if (path.startsWith("t.me/") || path.startsWith("telegram.me/")) {
        val rest = raw.substring(raw.length - path.length).substringAfter('/').substringBefore('?').trimEnd('/')
        if (rest.startsWith("+")) {
            val hash = rest.removePrefix("+")
            return if (HashRule.matches(hash)) TelegramTarget.InviteLink("https://t.me/+$hash") else TelegramTarget.Invalid
        }
        if (rest.lowercase().startsWith("joinchat/")) {
            val hash = rest.substringAfter('/')
            return if (HashRule.matches(hash)) TelegramTarget.InviteLink("https://t.me/+$hash") else TelegramTarget.Invalid
        }
        val name = rest.substringBefore('/')
        return if (UsernameRule.matches(name)) TelegramTarget.Username(name) else TelegramTarget.Invalid
    }
    if (raw.startsWith("@")) {
        val name = raw.removePrefix("@")
        return if (UsernameRule.matches(name)) TelegramTarget.Username(name) else TelegramTarget.Invalid
    }
    if (raw.contains("://")) return TelegramTarget.Invalid
    return TelegramTarget.Query(raw)
}

enum class TelegramFolder { All, Channels, Groups, Joined }

fun filterChats(chats: List<TelegramChannel>, folder: TelegramFolder, joinedIds: Set<Long>): List<TelegramChannel> = when (folder) {
    TelegramFolder.All -> chats
    TelegramFolder.Channels -> chats.filter { it.isBroadcastChannel }
    TelegramFolder.Groups -> chats.filter { !it.isBroadcastChannel }
    TelegramFolder.Joined -> chats.filter { it.chatId in joinedIds }
}
