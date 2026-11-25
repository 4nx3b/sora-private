package com.mochyy.mochymusic.ui.player.styles

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerModulesTest {

    private val all = PlayerModule.entries.size

    @Test
    fun blankFallsBack() {
        assertEquals(PlayerModules.PaperDefault, PlayerModules.parse(null, PlayerModules.PaperDefault))
        assertEquals(PlayerModules.StackDefault, PlayerModules.parse("", PlayerModules.StackDefault))
        assertEquals(PlayerModules.PaperDefault, PlayerModules.parse("nope,,x", PlayerModules.PaperDefault))
    }

    @Test
    fun roundTrips() {
        val stored = PlayerModules.serialize(PlayerModules.PaperDefault)
        assertEquals("cover,title,seek,controls,-lyrics,-queue", stored)
        assertEquals(PlayerModules.PaperDefault, PlayerModules.parse(stored, PlayerModules.StackDefault))
    }

    @Test
    fun keepsOrderDropsUnknownAndRepeatsAndFillsMissingAsOff() {
        val slots = PlayerModules.parse("seek,bogus,-cover,seek,title", PlayerModules.PaperDefault)
        assertEquals(all, slots.size)
        assertEquals(listOf(PlayerModule.SEEK, PlayerModule.COVER, PlayerModule.TITLE), slots.take(3).map { it.module })
        assertEquals(listOf(true, false, true), slots.take(3).map { it.on })
        assertEquals(listOf(PlayerModule.SEEK, PlayerModule.TITLE), PlayerModules.shown(slots))
    }

    @Test
    fun togglesOne() {
        val slots = PlayerModules.toggle(PlayerModules.PaperDefault, PlayerModule.LYRICS)
        assertEquals(true, slots.first { it.module == PlayerModule.LYRICS }.on)
        assertEquals(true, slots.first { it.module == PlayerModule.COVER }.on)
    }

    @Test
    fun movesWithinBounds() {
        val up = PlayerModules.move(PlayerModules.PaperDefault, PlayerModule.SEEK, -2)
        assertEquals(PlayerModule.SEEK, up[0].module)
        assertEquals(PlayerModule.COVER, up[1].module)
        val down = PlayerModules.move(PlayerModules.PaperDefault, PlayerModule.LYRICS, 10)
        assertEquals(PlayerModule.LYRICS, down.last().module)
        assertEquals(PlayerModules.PaperDefault, PlayerModules.move(PlayerModules.PaperDefault, PlayerModule.COVER, -1))
    }
}
