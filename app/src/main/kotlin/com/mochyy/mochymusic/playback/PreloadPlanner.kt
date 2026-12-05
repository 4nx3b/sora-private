package com.mochyy.mochymusic.playback

/**
 * The pure decisions behind fetching songs ahead: whether it runs at all, how many songs,
 * which ids and in what order, and which source the user's priority tries first. Kept free of
 * Android so it can be unit-tested.
 */
object PreloadPlanner {
    /** preload runs unless offline or no source at all can give a stream */
    fun canFetchAhead(offline: Boolean, order: List<String>, usable: (String) -> Boolean): Boolean =
        !offline && order.any(usable)

    /** data saver and a metered connection keep it to the next song only */
    fun aheadCount(wanted: Int, metered: Boolean, dataSaver: Boolean): Int =
        if (metered || dataSaver) minOf(wanted, 1) else wanted

    /** the next song first, then the previous one (blend skips), then the rest; songs on the phone need nothing */
    fun idsToWarm(upcoming: List<String>, back: List<String>, onPhone: (String) -> Boolean): List<String> =
        (upcoming.take(1) + back + upcoming.drop(1))
            .filter { it.isNotBlank() }
            .distinct()
            .filterNot(onPhone)

    /** the first source in the user's order that can give the song, skipping ones that just failed on it */
    fun firstSource(order: List<String>, skip: Set<String>, usable: (String) -> Boolean): String? =
        order.firstOrNull { it !in skip && usable(it) }
}
