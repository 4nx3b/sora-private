package com.mochyy.mochymusic.muzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuzoProfileFieldsTest {

    // what the Muzo server returns today: no bio, links, interests, featured, badge or privacy
    private val oldBody = """
        {"profile":{"id":1,"username":"ada","name":"Ada","avatarUrl":"https://x/a.png",
        "counts":{"followers":2,"following":3,"friends":1,"publicPlaylists":4},
        "stats":{"totalPlays":9,"topSongs":[],"topArtists":[]},"statsHidden":false,"relationship":"none"}}
    """.trimIndent()

    // the same profile once the server stores and returns the new fields
    private val newBody = """
        {"profile":{"id":1,"username":"ada","name":"Ada Lovelace","avatarUrl":"https://x/a.png",
        "bio":"counting on it","links":"ada.dev","interests":"analytical engines","featured":"notes",
        "badge":true,"private":false,
        "counts":{"followers":2,"following":3,"friends":1,"publicPlaylists":4},
        "stats":{"totalPlays":9,"topSongs":[],"topArtists":[]},"statsHidden":false,"relationship":"none"}}
    """.trimIndent()

    @Test
    fun todaysResponseStillParses() {
        val p = MuzoSocialParse.profile(oldBody)!!
        assertEquals("Ada", p.name)
        assertEquals(2, p.followers)
        assertNull(p.bio)
        assertNull(p.links)
        assertNull(p.badge)
        assertNull(p.isPrivate)
    }

    @Test
    fun serverFieldsAreReadWhenPresent() {
        val p = MuzoSocialParse.profile(newBody)!!
        assertEquals("Ada Lovelace", p.name)
        assertEquals("counting on it", p.bio)
        assertEquals("ada.dev", p.links)
        assertEquals("analytical engines", p.interests)
        assertEquals("notes", p.featured)
        assertEquals(true, p.badge)
        assertEquals(false, p.isPrivate)
    }

    @Test
    fun localValueIsPushedOnceWhenTheServerHasNone() {
        assertTrue(muzoShouldPushLocal(serverValue = null, localValue = "counting on it", migrated = false))
        assertTrue(muzoShouldPushLocal(serverValue = "", localValue = "counting on it", migrated = false))
    }

    @Test
    fun migrationDoesNotRepeatOrOverwriteTheServer() {
        assertFalse(muzoShouldPushLocal(serverValue = null, localValue = "x", migrated = true))
        assertFalse(muzoShouldPushLocal(serverValue = "server wins", localValue = "x", migrated = false))
        assertFalse(muzoShouldPushLocal(serverValue = null, localValue = "   ", migrated = false))
    }

    @Test
    fun shownFieldPrefersTheServer() {
        assertEquals("server bio", muzoShownField("server bio", "local bio", self = true))
        assertEquals("server bio", muzoShownField("server bio", "local bio", self = false))
    }

    @Test
    fun shownFieldFallsBackToTheDeviceOnlyOnYourOwnProfile() {
        assertEquals("local bio", muzoShownField(null, "local bio", self = true))
        assertEquals("local bio", muzoShownField("  ", "local bio", self = true))
        assertEquals("", muzoShownField(null, "local bio", self = false))
        assertEquals("", muzoShownField("", "local bio", self = false))
    }

    @Test
    fun shownFieldTrimsTheLocalValue() {
        assertEquals("spaced", muzoShownField(null, "  spaced  ", self = true))
    }

    @Test
    fun serverKeptComparesAfterTrimming() {
        assertTrue(muzoServerKept("hello", " hello "))
        assertTrue(muzoServerKept(" hello", "hello"))
    }

    @Test
    fun serverNotKeptWhenItReturnsNothing() {
        assertFalse(muzoServerKept("hello", null))
        assertFalse(muzoServerKept("hello", "other"))
    }

    @Test
    fun blankSentValueCountsAsKept() {
        assertTrue(muzoServerKept("", null))
        assertTrue(muzoServerKept("  ", "anything"))
    }
}
