package com.music.bitchord.data.innertube

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InnerTubeXWarmupPolicyTest {

    @Test
    fun `startup schedules only one delayed warmup`() {
        val policy = InnerTubeXWarmupPolicy()

        assertTrue(policy.scheduleAfterStartup())
        assertFalse(policy.scheduleAfterStartup())
        policy.markStarted()
        assertFalse(policy.ensureImmediate())
    }

    @Test
    fun `first playback promotes a pending startup warmup to immediate`() {
        val policy = InnerTubeXWarmupPolicy()
        assertTrue(policy.scheduleAfterStartup())

        assertTrue(policy.ensureImmediate())
        assertFalse(policy.ensureImmediate())
        policy.markStarted()
        assertFalse(policy.ensureImmediate())
    }

    @Test
    fun `session change promotes a still-pending startup warmup to immediate`() {
        val policy = InnerTubeXWarmupPolicy()
        assertTrue(policy.scheduleAfterStartup())

        assertTrue(policy.restartAfterSessionChange())
        assertFalse(policy.ensureImmediate())
    }

    @Test
    fun `first playback schedules immediate warmup without desktop startup hook`() {
        val policy = InnerTubeXWarmupPolicy()

        assertTrue(policy.ensureImmediate())
        assertFalse(policy.ensureImmediate())
    }

    @Test
    fun `session change restarts an existing warmup without restoring the delay`() {
        val policy = InnerTubeXWarmupPolicy()
        assertFalse(policy.restartAfterSessionChange())
        assertTrue(policy.scheduleAfterStartup())
        policy.markStarted()

        assertTrue(policy.restartAfterSessionChange())
        assertFalse(policy.ensureImmediate())
    }
}
