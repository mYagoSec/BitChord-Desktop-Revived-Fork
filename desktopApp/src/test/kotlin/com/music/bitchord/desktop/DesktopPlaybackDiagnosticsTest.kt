package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopPlaybackDiagnosticsTest {

    @Test
    fun `playback counters are isolated between traces`() {
        val first = DesktopPlaybackTrace(1, System.nanoTime())
        val second = DesktopPlaybackTrace(2, System.nanoTime())

        first.recordRangeCacheHit()
        first.recordRangeCacheMiss()
        second.recordRangeCacheMiss()
        second.recordDecodeUnderrun()

        assertEquals(
            DesktopPlaybackCounts(rangeCacheHits = 1, rangeCacheMisses = 1, rangeCacheBypasses = 0, decodeUnderruns = 0),
            first.snapshotCounts(),
        )
        assertEquals(
            DesktopPlaybackCounts(rangeCacheHits = 0, rangeCacheMisses = 1, rangeCacheBypasses = 0, decodeUnderruns = 1),
            second.snapshotCounts(),
        )
    }

    @Test
    fun `pending prefetch counters transfer once when a playback trace attaches`() {
        val binding = DesktopPlaybackDiagnosticsBinding()
        binding.recordRangeCacheHit()
        binding.recordRangeCacheMiss()
        binding.recordRangeCacheBypass()
        binding.recordDecodeUnderrun()

        val trace = DesktopPlaybackTrace(3, System.nanoTime())
        binding.attach(trace)
        binding.attach(trace) // Idempotent: never replay the same pending activity twice.
        binding.recordRangeCacheMiss()
        binding.recordDecodeUnderrun()

        assertEquals(
            DesktopPlaybackCounts(rangeCacheHits = 1, rangeCacheMisses = 2, rangeCacheBypasses = 1, decodeUnderruns = 2),
            trace.snapshotCounts(),
        )
    }
}
