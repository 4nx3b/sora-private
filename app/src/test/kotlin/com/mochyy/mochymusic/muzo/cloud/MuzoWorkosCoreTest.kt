package com.mochyy.mochymusic.muzo.cloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuzoWorkosCoreTest {
    private val jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiI0MiJ9.c2lnbmF0dXJl"

    @Test fun successFromFragment() {
        val r = MuzoWorkosCore.parseWorkosCallback("https://web.muzo.dpdns.org/#access_token=$jwt&refresh_token=rt_1")
        assertTrue(r is WorkosCallbackResult.Success)
        r as WorkosCallbackResult.Success
        assertEquals(jwt, r.accessToken)
        assertEquals("rt_1", r.refreshToken)
    }

    @Test fun authErrorIsDecoded() {
        val r = MuzoWorkosCore.parseWorkosCallback("https://web.muzo.dpdns.org/#auth_error=Sign-in%20expired%2C%20please%20try%20again")
        assertEquals(WorkosCallbackResult.Error("Sign-in expired, please try again"), r)
    }

    @Test fun nonJwtAccessTokenIsAnError() {
        assertTrue(MuzoWorkosCore.parseWorkosCallback("https://web.muzo.dpdns.org/#access_token=notajwt") is WorkosCallbackResult.Error)
    }

    @Test fun otherHostsAndPlainPagesAreIgnored() {
        assertNull(MuzoWorkosCore.parseWorkosCallback("https://evil.example/#access_token=$jwt"))
        assertNull(MuzoWorkosCore.parseWorkosCallback("https://data.kouzu.in/#access_token=$jwt"))
        assertNull(MuzoWorkosCore.parseWorkosCallback("https://web.muzo.dpdns.org/home"))
        assertNull(MuzoWorkosCore.parseWorkosCallback(null))
    }

    @Test fun jwtShape() {
        assertTrue(MuzoWorkosCore.isJwtShaped(jwt))
        assertFalse(MuzoWorkosCore.isJwtShaped("a.b"))
        assertFalse(MuzoWorkosCore.isJwtShaped("a..c"))
    }

    @Test fun refreshResponse() {
        val ok = MuzoWorkosCore.parseRefreshResponse("{\"access_token\":\"$jwt\",\"refresh_token\":\"rt_2\"}")
        assertEquals(WorkosRefreshResult.Success(jwt, "rt_2"), ok)
        assertTrue(MuzoWorkosCore.parseRefreshResponse("{\"error\":\"invalid_grant\"}") is WorkosRefreshResult.Error)
        assertTrue(MuzoWorkosCore.parseRefreshResponse("") is WorkosRefreshResult.Error)
    }

    @Test fun urls() {
        assertEquals("https://muzo-api.kouzu.in/api/auth/workos/login", MuzoWorkosCore.loginUrl("https://muzo-api.kouzu.in/"))
        assertEquals("https://muzo-api.kouzu.in/api/auth/workos/refresh", MuzoWorkosCore.refreshUrl("https://muzo-api.kouzu.in"))
    }
}
