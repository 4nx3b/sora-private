package com.mochyy.mochymusic.muzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuzoWorkosCoreTest {
    // a made-up three-part token (header {"alg":"HS256"}, payload {"sub":"42"}, fake signature)
    private val jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiI0MiJ9.c2lnbmF0dXJl"
    private val jwt2 = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiI0MyJ9.bmV3LXNpZw"

    @Test fun loginUrl() {
        assertEquals("https://muzo-api.kouzu.in/api/auth/workos/login", MuzoWorkosCore.loginUrl("https://muzo-api.kouzu.in/"))
    }

    @Test fun tokensFromTheWebAppFragment() {
        val r = MuzoWorkosCore.parseReturn("https://web.muzo.dpdns.org/#access_token=$jwt&refresh_token=r1")
        assertEquals(MuzoWorkosCore.Return.Tokens(jwt, "r1"), r)
    }

    @Test fun nonJwtAccessTokenIsRejected() {
        assertNull(MuzoWorkosCore.parseReturn("https://web.muzo.dpdns.org/#access_token=notajwt&refresh_token=r1"))
        assertNull(MuzoWorkosCore.parseReturn("https://web.muzo.dpdns.org/#access_token=a..c&refresh_token=r1"))
    }

    @Test fun bothTokensAreNeeded() {
        assertNull(MuzoWorkosCore.parseReturn("https://web.muzo.dpdns.org/#access_token=$jwt"))
    }

    @Test fun authErrorIsDecoded() {
        val r = MuzoWorkosCore.parseReturn("https://web.muzo.dpdns.org/#auth_error=Sign-in%20expired%2C%20please%20try%20again")
        assertEquals(MuzoWorkosCore.Return.Error("Sign-in expired, please try again"), r)
    }

    @Test fun authErrorInQuery() {
        val r = MuzoWorkosCore.parseReturn("https://web.muzo.dpdns.org/?auth_error=nope")
        assertEquals(MuzoWorkosCore.Return.Error("nope"), r)
    }

    @Test fun otherHostsAndPlainPagesAreIgnored() {
        assertNull(MuzoWorkosCore.parseReturn("https://evil.example/#access_token=$jwt&refresh_token=r"))
        assertNull(MuzoWorkosCore.parseReturn("https://other.kouzu.in/#access_token=$jwt&refresh_token=r"))
        assertNull(MuzoWorkosCore.parseReturn("https://web.muzo.dpdns.org/"))
        assertNull(MuzoWorkosCore.parseReturn("https://api.workos.com/user_management/authorize?state=x"))
        assertNull(MuzoWorkosCore.parseReturn("not a url"))
    }

    @Test fun trustedHosts() {
        assertTrue(MuzoWorkosCore.isTrustedHost("muzo-api.kouzu.in"))
        assertTrue(MuzoWorkosCore.isTrustedHost("web.muzo.dpdns.org"))
        assertFalse(MuzoWorkosCore.isTrustedHost("kouzu.in"))
        assertFalse(MuzoWorkosCore.isTrustedHost("data.kouzu.in"))
        assertFalse(MuzoWorkosCore.isTrustedHost("kouzu.in.evil.example"))
        assertFalse(MuzoWorkosCore.isTrustedHost(null))
    }

    @Test fun jwtShape() {
        assertTrue(MuzoWorkosCore.looksLikeJwt(jwt))
        assertFalse(MuzoWorkosCore.looksLikeJwt("muzo_live_abc"))
        assertFalse(MuzoWorkosCore.looksLikeJwt("a.b"))
        assertFalse(MuzoWorkosCore.looksLikeJwt("a.b.c d"))
    }

    @Test fun refreshAnswer() {
        assertEquals(MuzoWorkosCore.Return.Tokens(jwt2, "r2"), MuzoWorkosCore.parseRefresh("{\"access_token\":\"$jwt2\",\"refresh_token\":\"r2\"}", "r1"))
        assertEquals(MuzoWorkosCore.Return.Tokens(jwt2, "r1"), MuzoWorkosCore.parseRefresh("{\"access_token\":\"$jwt2\"}", "r1"))
        assertNull(MuzoWorkosCore.parseRefresh("{\"access_token\":\"plain\"}", "r1"))
        assertNull(MuzoWorkosCore.parseRefresh("{\"error\":\"x\"}", "r1"))
        assertNull(MuzoWorkosCore.parseRefresh("garbage", "r1"))
    }

    @Test fun refreshBody() {
        assertEquals("{\"refresh_token\":\"r1\"}", MuzoWorkosCore.refreshBody("r1"))
    }
}
