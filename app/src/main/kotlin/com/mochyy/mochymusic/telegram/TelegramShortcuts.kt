package com.mochyy.mochymusic.telegram

data class TelegramShortcut(val chatId: Long, val title: String)

object TelegramShortcuts {
    fun encode(list: List<TelegramShortcut>): String =
        list.distinctBy { it.chatId }.joinToString("\n") { "${it.chatId}\t${it.title.replace('\n', ' ').replace('\t', ' ')}" }

    fun decode(raw: String?): List<TelegramShortcut> =
        raw.orEmpty().lineSequence().mapNotNull { line ->
            val id = line.substringBefore('\t').toLongOrNull() ?: return@mapNotNull null
            TelegramShortcut(id, line.substringAfter('\t', ""))
        }.distinctBy { it.chatId }.toList()

    fun toggle(raw: String?, chatId: Long, title: String): String {
        val list = decode(raw)
        return encode(if (list.any { it.chatId == chatId }) list.filterNot { it.chatId == chatId } else list + TelegramShortcut(chatId, title))
    }
}
