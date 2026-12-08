package com.mochyy.mochymusic.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class NavBarOrderTest {
    @Test fun emptyGivesDefault() = assertEquals(NavTabIds, parseNavOrder(""))

    @Test fun keepsSavedOrder() =
        assertEquals(listOf("library", "home", "search", "listen_together"), parseNavOrder("library,home,search,listen_together"))

    @Test fun dropsUnknownAndDuplicates() =
        assertEquals(listOf("search", "home", "library", "listen_together"), parseNavOrder("search, nope ,search,home"))

    @Test fun appendsMissingInDefaultOrder() =
        assertEquals(listOf("listen_together", "home", "search", "library"), parseNavOrder("listen_together"))

    @Test fun roundTrip() {
        val o = listOf("search", "listen_together", "home", "library")
        assertEquals(o, parseNavOrder(serializeNavOrder(o)))
    }

    @Test fun ordersItemsAndKeepsHiddenOnesOut() =
        assertEquals(listOf("library", "home", "search"), orderNavItems(listOf("home", "search", "library"), "library,listen_together,home") { it })

    @Test fun moves() {
        assertEquals(listOf("search", "home", "library", "listen_together"), moveNavTab(NavTabIds, 0, 1))
        assertEquals(NavTabIds, moveNavTab(NavTabIds, 0, -5))
        assertEquals(listOf("search", "library", "listen_together", "home"), moveNavTab(NavTabIds, 0, 99))
    }
}
