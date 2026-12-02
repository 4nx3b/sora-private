package com.mochyy.mochymusic.utils.logs

const val LogSampleMs = 250L

fun sampledEmissions(eventTimesMs: List<Long>, intervalMs: Long = LogSampleMs): List<Int> {
    if (eventTimesMs.isEmpty()) return emptyList()
    val out = mutableListOf<Int>()
    var windowEnd = (eventTimesMs.first() / intervalMs + 1) * intervalMs
    eventTimesMs.forEachIndexed { i, t ->
        while (t >= windowEnd) windowEnd += intervalMs
        val next = eventTimesMs.getOrNull(i + 1)
        if (next == null || next >= windowEnd) out += i + 1
    }
    return out
}
