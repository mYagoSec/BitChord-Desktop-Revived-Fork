package com.music.bitchord.ui.player

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LegacyBackdropMotionPolicyTest {
    @Test
    fun `visible player at rest may animate`() {
        assertFalse(shouldPauseLegacyBackdropMotion(playerVisible = true, transitionActive = false))
    }

    @Test
    fun `hidden player holds the current phase`() {
        assertTrue(shouldPauseLegacyBackdropMotion(playerVisible = false, transitionActive = false))
    }

    @Test
    fun `player transitions and open panels hold the current phase`() {
        assertTrue(shouldPauseLegacyBackdropMotion(playerVisible = true, transitionActive = true))
    }

    @Test
    fun `hidden transition also holds the current phase`() {
        assertTrue(shouldPauseLegacyBackdropMotion(playerVisible = false, transitionActive = true))
    }

    @Test
    fun `paced mesh advances one quarter orbit after one quarter cycle`() {
        val phase = continuousMeshPhase(0f, 250_000_000L, 1_000_000_000L)
        assertEquals((PI / 2.0).toFloat(), phase, 0.0001f)
    }

    @Test
    fun `paced mesh clamps negative and overrun elapsed time`() {
        assertEquals(0.5f, continuousMeshPhase(0.5f, -1L, 1_000_000_000L))
        assertEquals(
            0.5f + (2.0 * PI).toFloat(),
            continuousMeshPhase(0.5f, 2_000_000_000L, 1_000_000_000L),
            0.0001f,
        )
    }
}
