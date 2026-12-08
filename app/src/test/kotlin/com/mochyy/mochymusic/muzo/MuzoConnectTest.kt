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

    @Test fun authorizeUrl() {
        val u = MuzoConnectCore.authorizeUrl("st", "ch")
        assertTrue(u.startsWith("https://data.kouzu.in/api/connect/authorize?"))
        assertTrue(u.contains("redirect_uri=sora-muzo%3A%2F%2Fconnect"))
        assertTrue(u.contains("code_challenge=ch"))
        assertTrue(u.contains("code_challenge_method=S256"))
        assertTrue(u.contains("state=st"))
    }

    @Test fun tokenBodyCarriesAllThree() {
        val b = MuzoConnectCore.tokenBody("c1", "v1")
        assertTrue(b.contains("\"code\":\"c1\""))
        assertTrue(b.contains("\"code_verifier\":\"v1\""))
        assertTrue(b.contains("sora-muzo://connect"))
    }

    @Test fun parsesKeyShapes() {
        assertEquals("k1", MuzoConnectCore.parseToken("{\"key\":\"k1\"}")?.key)
        assertEquals("k2", MuzoConnectCore.parseToken("{\"access_token\":\"k2\"}")?.key)
        val nested = MuzoConnectCore.parseToken("{\"data\":{\"api_key\":\"k3\",\"user\":{\"name\":\"Reze\"}}}")
        assertNotNull(nested)
        assertEquals("k3", nested!!.key)
        assertEquals("Reze", nested.name)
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
