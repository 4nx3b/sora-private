package com.mochyy.mochymusic.muzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuzoProfileCardTest {

    @Test
    fun roundTripKeepsTrimmedFields() {
        val c = MuzoProfileCard(bio = "  hi there ", interests = "anime, games", links = "a.dev b.dev", featured = "my mix")
        assertEquals(c.capped(), decodeProfileCard(encodeProfileCard(c)))
        assertEquals("hi there", decodeProfileCard(encodeProfileCard(c))!!.bio)
    }

    @Test
    fun blankFieldsAreLeftOut() {
        val text = encodeProfileCard(MuzoProfileCard(bio = "x"))
        assertFalse(text.contains("links"))
        assertTrue(text.contains("\"sora_profile\":1"))
    }

    @Test
    fun nonCardDescriptionsAreNull() {
        assertNull(decodeProfileCard(null))
        assertNull(decodeProfileCard(""))
        assertNull(decodeProfileCard("Songs for the road"))
        assertNull(decodeProfileCard("{\"bio\":\"x\"}"))
        assertNull(decodeProfileCard("{\"sora_profile\":2,\"bio\":\"x\"}"))
    }

    @Test
    fun unknownKeysAreIgnored() {
        val c = decodeProfileCard("{\"sora_profile\":1,\"bio\":\"x\",\"theme\":\"dark\",\"n\":3}")
        assertEquals(MuzoProfileCard(bio = "x"), c)
    }

    @Test
    fun fieldsAreCapped() {
        val c = MuzoProfileCard(bio = "b".repeat(500), links = "a b c d e f").capped()
        assertEquals(MuzoProfileCardFieldMax, c.bio.length)
        assertEquals("a b c d", c.links)
    }

    @Test
    fun profileCardIsRecognisedByNameAndCard() {
        assertTrue(isProfileCard("Sora profile", encodeProfileCard(MuzoProfileCard(bio = "x"))))
        assertTrue(isProfileCard("Sora profile", null))
        assertFalse(isProfileCard("Sora profile", "my real playlist"))
        assertFalse(isProfileCard("Road trip", encodeProfileCard(MuzoProfileCard(bio = "x"))))
    }

    @Test
    fun ownCardIdsAndCreatedId() {
        val card = encodeProfileCard(MuzoProfileCard(bio = "x")).replace("\"", "\\\"")
        val body = "[{\"id\":5,\"name\":\"Sora profile\",\"description\":\"$card\",\"is_owner\":true}," +
            "{\"id\":6,\"name\":\"Sora profile\",\"description\":\"$card\",\"is_owner\":false}," +
            "{\"id\":7,\"name\":\"Gym\",\"is_owner\":true}]"
        assertEquals(listOf("5"), muzoOwnProfileCardIds(body))
        assertEquals("17", muzoCreatedPlaylistId("{\"message\":\"Playlist created\",\"playlist\":{\"id\":17}}"))
    }

    @Test
    fun profileParseFillsFieldsFromTheCardAndHidesIt() {
        val card = encodeProfileCard(MuzoProfileCard(bio = "Absolute Sigma", interests = "Anime Games", links = "reze.dev")).replace("\"", "\\\"")
        val body = "{\"profile\":{\"id\":42,\"username\":\"reze\",\"name\":\"Reze\"," +
            "\"playlists\":[{\"id\":9,\"name\":\"Sora profile\",\"description\":\"$card\",\"song_count\":0}," +
            "{\"id\":3,\"name\":\"Road trip\",\"song_count\":12}]," +
            "\"privacy\":{\"showListeningStats\":false,\"shareListeningActivity\":true}}}"
        val p = MuzoSocialParse.profile(body)!!
        assertEquals("Absolute Sigma", p.bio)
        assertEquals("Anime Games", p.interests)
        assertEquals("reze.dev", p.links)
        assertNull(p.featured)
        assertEquals(listOf("Road trip"), p.playlists.map { it.name })
        assertNull(p.cardShareCode)
        assertEquals(false, p.showListeningStats)
        assertEquals(true, p.shareListeningActivity)
    }

    @Test
    fun cardWithoutDescriptionAsksForItsShareCode() {
        val body = "{\"profile\":{\"username\":\"reze\",\"playlists\":[{\"id\":9,\"name\":\"Sora profile\",\"share_code\":\"aB3kPq9x\"}]}}"
        val p = MuzoSocialParse.profile(body)!!
        assertEquals("aB3kPq9x", p.cardShareCode)
        assertTrue(p.playlists.isEmpty())
        assertNull(p.bio)
    }

    @Test
    fun privacyRouteParses() {
        val p = MuzoSocialParse.privacy("{\"privacy\":{\"showListeningStats\":true,\"shareListeningActivity\":false}}")
        assertEquals(MuzoPrivacy(true, false), p)
    }
}
