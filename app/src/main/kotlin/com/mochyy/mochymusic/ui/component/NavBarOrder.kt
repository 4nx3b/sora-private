// NavBarOrder.kt
// The navigation bar's saved tab order (NavBarOrderKey): a comma-separated list of tab ids. Pure Kotlin, no Android, so
// it is unit-tested directly (NavBarOrderTest).

package com.mochyy.mochymusic.ui.component

/** every tab the bar can show, in the default order */
val NavTabIds: List<String> = listOf("home", "search", "library", "listen_together")

/** the saved order: known ids in their saved order, unknown and repeated ids dropped, missing ids appended in [all]'s order */
fun parseNavOrder(csv: String, all: List<String> = NavTabIds): List<String> {
    val saved = csv.split(',').map { it.trim() }.filter { it in all }.distinct()
    return saved + all.filterNot { it in saved }
}

fun serializeNavOrder(order: List<String>): String = order.joinToString(",")

/** [items] sorted by the saved order; items whose id isn't in it keep their place after the known ones */
fun <T> orderNavItems(items: List<T>, csv: String, id: (T) -> String): List<T> {
    val order = parseNavOrder(csv, NavTabIds + items.map(id).filterNot { it in NavTabIds })
    return items.sortedBy { order.indexOf(id(it)).let { i -> if (i < 0) Int.MAX_VALUE else i } }
}

/** [order] with the entry at [from] moved to [to] (clamped) */
fun moveNavTab(order: List<String>, from: Int, to: Int): List<String> {
    if (from !in order.indices) return order
    val target = to.coerceIn(0, order.lastIndex)
    if (target == from) return order
    return order.toMutableList().apply { add(target, removeAt(from)) }
}
