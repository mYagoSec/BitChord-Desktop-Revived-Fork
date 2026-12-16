package com.music.bitchord.ui.player

import kotlin.test.Test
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
}
