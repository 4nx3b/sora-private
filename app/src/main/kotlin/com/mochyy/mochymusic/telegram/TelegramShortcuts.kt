package com.mochyy.mochymusic.telegram

data class TelegramShortcut(val chatId: Long, val title: String, val playlistId: String? = null)

object TelegramShortcuts {
    private fun clean(s: String) = s.replace('\n', ' ').replace('\t', ' ')

    fun encode(list: List<TelegramShortcut>): String =
        list.distinctBy { it.chatId }.joinToString("\n") { s ->
            listOfNotNull(s.chatId.toString(), clean(s.title), s.playlistId?.let(::clean)).joinToString("\t")
        }

    fun decode(raw: String?): List<TelegramShortcut> =
        raw.orEmpty().lineSequence().mapNotNull { line ->
            val parts = line.split('\t')
            val id = parts.firstOrNull()?.toLongOrNull() ?: return@mapNotNull null
            TelegramShortcut(id, parts.getOrElse(1) { "" }, parts.getOrNull(2)?.takeIf { it.isNotBlank() })
        }.distinctBy { it.chatId }.toList()

    fun toggle(raw: String?, chatId: Long, title: String): String {
        val list = decode(raw)
        return encode(if (list.any { it.chatId == chatId }) list.filterNot { it.chatId == chatId } else list + TelegramShortcut(chatId, title))
    }

    fun withPlaylist(raw: String?, chatId: Long, playlistId: String): String =
        encode(decode(raw).map { if (it.chatId == chatId) it.copy(playlistId = playlistId) else it })
}
