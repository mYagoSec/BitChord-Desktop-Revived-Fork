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
        val generation = policy.nextGeneration()
        assertTrue(policy.markStarted(generation))
        assertFalse(policy.ensureImmediate())
    }

    @Test
    fun `first playback promotes a pending startup warmup to immediate`() {
        val policy = InnerTubeXWarmupPolicy()
        assertTrue(policy.scheduleAfterStartup())

        assertTrue(policy.ensureImmediate())
        assertFalse(policy.ensureImmediate())
        val generation = policy.nextGeneration()
        assertTrue(policy.markStarted(generation))
        assertFalse(policy.ensureImmediate())
    }

    @Test
    fun `a superseded cancelled warmup generation cannot mark a newer job started`() {
        val policy = InnerTubeXWarmupPolicy()
        assertTrue(policy.scheduleAfterStartup())

        val staleGeneration = policy.nextGeneration()
        val currentGeneration = policy.nextGeneration()

        assertFalse(policy.markStarted(staleGeneration))
        assertTrue(policy.isCurrentGeneration(currentGeneration))
        assertTrue(policy.markStarted(currentGeneration))
        assertFalse(policy.isCurrentGeneration(staleGeneration))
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
        val generation = policy.nextGeneration()
        assertTrue(policy.markStarted(generation))

        assertTrue(policy.restartAfterSessionChange())
        assertFalse(policy.ensureImmediate())
    }
}
