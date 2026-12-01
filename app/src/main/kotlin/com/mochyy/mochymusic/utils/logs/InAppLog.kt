package com.mochyy.mochymusic.utils.logs

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

data class LogLine(val time: Long, val priority: Int, val tag: String?, val message: String, val throwable: String?)

object InAppLog : Timber.Tree() {
    private val lines = ArrayDeque<LogLine>()
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    @Volatile
    var capacity: Int = 5000
        set(value) {
            field = value.coerceIn(100, 20_000)
            synchronized(lines) { while (lines.size > field) lines.removeFirst() }
        }

    @Volatile
    var enabled: Boolean = false

    override fun isLoggable(tag: String?, priority: Int): Boolean = enabled

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (!enabled) return
        add(LogLine(System.currentTimeMillis(), priority, tag, redact(message), t?.stackTraceToString()?.let(::redact)))
    }

    fun add(line: LogLine) {
        synchronized(lines) {
            lines.addLast(line)
            while (lines.size > capacity) lines.removeFirst()
        }
        _version.value++
    }

    fun snapshot(): List<LogLine> = synchronized(lines) { lines.toList() }

    fun clear() {
        synchronized(lines) { lines.clear() }
        _version.value++
    }
}

private val PoolKey = Regex("atp_[0-9a-fA-F]{8,}")
private val Bearer = Regex("(?i)bearer\\s+\\S+")
private val Phone = Regex("\\+?\\d[\\d\\s-]{9,}\\d")
private val LongHex = Regex("\\b[0-9a-f]{32}\\b")

fun redact(message: String): String = message
    .replace(PoolKey, "atp_***")
    .replace(Bearer, "Bearer ***")
    .replace(LongHex, "***")
    .replace(Phone, "***")

fun filterLogs(lines: List<LogLine>, levels: Set<Int>, query: String): List<LogLine> {
    val q = query.trim()
    return lines.filter { line ->
        (levels.isEmpty() || line.priority in levels) &&
            (q.isEmpty() || line.message.contains(q, ignoreCase = true) || line.tag?.contains(q, ignoreCase = true) == true)
    }
}

fun levelLetter(priority: Int): Char = when (priority) {
    Log.VERBOSE -> 'V'
    Log.DEBUG -> 'D'
    Log.INFO -> 'I'
    Log.WARN -> 'W'
    Log.ERROR -> 'E'
    Log.ASSERT -> 'A'
    else -> '?'
}

fun formatLog(line: LogLine): String {
    val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(line.time))
    val head = "$stamp ${levelLetter(line.priority)}/${line.tag ?: "-"}: ${line.message}"
    return if (line.throwable == null) head else head + "\n" + line.throwable
}
