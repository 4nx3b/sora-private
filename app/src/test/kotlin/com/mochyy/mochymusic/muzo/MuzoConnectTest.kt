package com.mochyy.mochymusic.muzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuzoConnectTest {
    // RFC 7636 appendix B
    @Test fun challengeMatchesRfcVector() =
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", MuzoConnectCore.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))

    @Test fun verifierLengthAndCharacters() {
        val v = MuzoConnectCore.newVerifier()
        assertEquals(64, v.length)
        assertTrue(v.all { it.isLetterOrDigit() || it in "-._~" })
        assertEquals(43, MuzoConnectCore.newVerifier(43).length)
    }

    @Test fun statesDiffer() = assertFalse(MuzoConnectCore.newState() == MuzoConnectCore.newState())

    @Test fun redirectUriIsTheCallback() = assertEquals("sora-muzo://connect/callback", MuzoConnectCore.REDIRECT_URI)

    @Test fun authorizeUrl() {
        val u = MuzoConnectCore.authorizeUrl("st", "ch")
        assertTrue(u.startsWith("https://data.kouzu.in/api/connect/authorize?"))
        assertTrue(u.contains("app=Sora"))
        assertTrue(u.contains("redirect_uri=sora-muzo%3A%2F%2Fconnect%2Fcallback"))
        assertTrue(u.contains("code_challenge=ch"))
        assertTrue(u.contains("code_challenge_method=S256"))
        assertTrue(u.contains("state=st"))
    }

    @Test fun tokenBodyUsesTheSameRedirect() {
        val b = MuzoConnectCore.tokenBody("c1", "v1")
        assertTrue(b.contains("\"code\":\"c1\""))
        assertTrue(b.contains("\"code_verifier\":\"v1\""))
        assertTrue(b.contains(MuzoConnectCore.REDIRECT_URI))
    }

    @Test fun connectLinkNewAndLegacy() {
        assertTrue(MuzoConnectCore.isConnectLink("sora-muzo", "connect", "/callback"))
        assertTrue(MuzoConnectCore.isConnectLink("sora-muzo", "connect", ""))
        assertTrue(MuzoConnectCore.isConnectLink("sora-muzo", "connect", null))
        assertTrue(MuzoConnectCore.isConnectLink("sora-muzo", "muzo-connect", ""))
        assertTrue(MuzoConnectCore.isConnectLink("sora-muzo", "muzo-connect", null))
        assertFalse(MuzoConnectCore.isConnectLink("sora-muzo", "muzo-connect", "/callback"))
        assertFalse(MuzoConnectCore.isConnectLink("sora-muzo", "other", "/callback"))
        assertFalse(MuzoConnectCore.isConnectLink("https", "connect", "/callback"))
        assertFalse(MuzoConnectCore.isConnectLink("sora-muzo", "connect", "/elsewhere"))
    }

    @Test fun documentedShape() {
        val r = MuzoConnectCore.parseToken("{\"apiKey\":\"muzo_live_x\",\"user\":{\"name\":\"Reze\",\"email\":\"r@x.in\"},\"isNewUser\":false}")
        assertNotNull(r)
        assertEquals("muzo_live_x", r!!.apiKey)
        assertNull(r.sessionToken)
        assertEquals("Reze", r.name)
        assertEquals("r@x.in", r.email)
        assertEquals(listOf("muzo_live_x"), r.candidates)
        assertEquals(false, r.isNewUser)
    }

    @Test fun expiredGrant() {
        assertTrue(MuzoConnectCore.isExpiredGrant("{\"error\":\"invalid_grant\"}"))
        assertFalse(MuzoConnectCore.isExpiredGrant("{\"error\":\"invalid_request\"}"))
        assertFalse(MuzoConnectCore.isExpiredGrant("not json"))
    }

    @Test fun jwtOnly() {
        val r = MuzoConnectCore.parseToken("{\"whatever\":\"aaa.bbb.ccc\"}")
        assertEquals("aaa.bbb.ccc", r?.sessionToken)
        assertNull(r?.apiKey)
    }

    @Test fun apiKeyOnlyNotTakenForAJwt() {
        val r = MuzoConnectCore.parseToken("{\"api_key\":\"aaa.bbb.ccc\"}")
        assertEquals("aaa.bbb.ccc", r?.apiKey)
        assertNull(r?.sessionToken)
    }

    @Test fun sessionPreferredOverKey() {
        val r = MuzoConnectCore.parseToken("{\"token\":\"s1\",\"apiKey\":\"k1\"}")
        assertEquals(listOf("s1", "k1"), r?.candidates)
    }

    @Test fun nestedDataAndUser() {
        val r = MuzoConnectCore.parseToken("{\"data\":{\"key\":\"k3\",\"user\":{\"name\":\"Reze\",\"session_token\":\"s3\"}}}")
        assertEquals("k3", r?.apiKey)
        assertEquals("s3", r?.sessionToken)
        assertEquals("Reze", r?.name)
    }

    @Test fun garbageGivesNull() {
        assertNull(MuzoConnectCore.parseToken("not json"))
        assertNull(MuzoConnectCore.parseToken("{\"key\":\"\"}"))
        assertNull(MuzoConnectCore.parseToken("{\"other\":1}"))
    }

    @Test fun errorAndShape() {
        assertEquals("expired", MuzoConnectCore.errorOf("{\"error\":\"invalid_grant\",\"error_description\":\"expired\"}"))
        assertEquals("a, b", MuzoConnectCore.shapeOf("{\"a\":\"secret\",\"b\":2}"))
        assertEquals("not JSON", MuzoConnectCore.shapeOf("x"))
    }
}
