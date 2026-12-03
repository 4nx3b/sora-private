package com.mochyy.mochymusic.ui.design

enum class DayPart { Morning, Afternoon, Evening, LateNight }

fun dayPartOf(hour: Int): DayPart = when (hour) {
    in 5..11 -> DayPart.Morning
    in 12..16 -> DayPart.Afternoon
    in 17..21 -> DayPart.Evening
    else -> DayPart.LateNight
}

fun moodQueriesFor(part: DayPart): List<String> = when (part) {
    DayPart.Morning -> listOf("focus", "acoustic", "chill")
    DayPart.Afternoon -> listOf("pop", "upbeat", "workout")
    DayPart.Evening -> listOf("r&b", "indie", "dinner")
    DayPart.LateNight -> listOf("lo-fi", "ambient", "piano")
}

fun isTwoPane(widthDp: Int): Boolean = widthDp >= 600

fun revealDelayMs(index: Int): Long = index * 80L
