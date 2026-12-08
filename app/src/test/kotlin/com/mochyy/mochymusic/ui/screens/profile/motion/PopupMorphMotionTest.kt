package com.mochyy.mochymusic.ui.screens.profile.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupMorphMotionTest {
    private val avatar = MorphRect(980f, 60f, 1060f, 140f)
    private val card = MorphRect(380f, 160f, 982f, 796f)

    private fun run(m: PopupMorphMotion): Boolean {
        var settled = false
        repeat(600) { if (!settled) settled = m.advanceBy(1f / 60f) }
        return settled
    }

    @Test fun startsSmallInsideTheAvatar() {
        val m = PopupMorphMotion().apply { initialize(avatar, card, 52f, 2.6f) }
        val b = m.frame.bounds
        assertEquals(avatar.centerX, b.centerX, 0.5f)
        assertEquals(avatar.centerY, b.centerY, 0.5f)
        assertTrue(b.width < card.width)
        assertEquals(0f, m.frame.contentProgress, 0.001f)
    }

    @Test fun opensExactlyOntoTheCard() {
        val m = PopupMorphMotion().apply { initialize(avatar, card, 52f, 2.6f); retarget(true) }
        assertTrue(run(m))
        val b = m.frame.bounds
        assertEquals(card.left, b.left, 0.5f)
        assertEquals(card.top, b.top, 0.5f)
        assertEquals(card.right, b.right, 0.5f)
        assertEquals(card.bottom, b.bottom, 0.5f)
        assertEquals(52f, m.frame.radiusX, 0.5f)
        assertEquals(1f, m.frame.contentProgress, 0.001f)
    }

    @Test fun closesBackIntoTheAvatar() {
        val m = PopupMorphMotion().apply { initialize(avatar, card, 52f, 2.6f); retarget(true) }
        run(m)
        m.retarget(false)
        assertTrue(run(m))
        val b = m.frame.bounds
        assertEquals(avatar.centerX, b.centerX, 0.5f)
        assertEquals(avatar.centerY, b.centerY, 0.5f)
        assertTrue(b.width < card.width / 2f)
        assertEquals(0f, m.frame.contentProgress, 0.001f)
    }

    @Test fun contentFadesInDuringTheOpen() {
        val m = PopupMorphMotion().apply { initialize(avatar, card, 52f, 2.6f); retarget(true) }
        m.advanceBy(0.1f)
        val p = m.frame.contentProgress
        assertTrue(p > 0f && p < 1f)
    }

    @Test fun springSettlesOnItsTarget() {
        val s = PopupSpring().apply { reset(0f); target(100f, PopupSpringSpec(0.75f, 0.35f)) }
        repeat(300) { s.advance(1f / 60f) }
        assertEquals(100f, s.value, 0.01f)
        assertTrue(s.isSettled)
    }
}
