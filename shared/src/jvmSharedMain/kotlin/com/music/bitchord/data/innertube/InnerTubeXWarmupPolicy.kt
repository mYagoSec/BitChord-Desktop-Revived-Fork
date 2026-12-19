package com.music.bitchord.data.innertube

/**
 * Synchronized scheduling policy for InnerTubeX's expensive prewarm.
 *
 * Desktop startup requests a delayed warm-up. If playback begins before that delay elapses, the
 * request is promoted to immediate. Platforms without a startup hook warm on first extraction.
 */
internal class InnerTubeXWarmupPolicy {
    private var scheduled = false
    private var delayed = false
    private var generation = 0L

    @Synchronized
    fun scheduleAfterStartup(): Boolean {
        if (scheduled) return false
        scheduled = true
        delayed = true
        return true
    }

    @Synchronized
    fun ensureImmediate(): Boolean {
        if (!scheduled) {
            scheduled = true
            return true
        }
        if (!delayed) return false
        delayed = false
        return true
    }

    /** A fresh identity for every delayed, promoted or session-restarted warm-up job. */
    @Synchronized
    fun nextGeneration(): Long = ++generation

    @Synchronized
    fun isCurrentGeneration(expectedGeneration: Long): Boolean =
        expectedGeneration == generation

    /** A stale/cancelled job cannot mark a newer warm-up as started. */
    @Synchronized
    fun markStarted(expectedGeneration: Long): Boolean {
        if (expectedGeneration != generation) return false
        delayed = false
        return true
    }

    @Synchronized
    fun restartAfterSessionChange(): Boolean {
        if (!scheduled) return false
        delayed = false
        return true
    }
}
