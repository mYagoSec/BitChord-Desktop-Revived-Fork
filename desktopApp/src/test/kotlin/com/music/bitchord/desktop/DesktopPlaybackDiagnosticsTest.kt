package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopPlaybackDiagnosticsTest {

    @Test
    fun `stall classification prefers a blocked sink write over unrelated decoder activity`() {
        assertEquals(
            "audio-output-write-blocked",
            classifyPlaybackStall(
                phase = "sink-write",
                activeRangeRequests = 1,
                decodeUnderrunMs = 4_000,
                decoderState = "RUNNING",
                deviceNoProgressMs = 0,
                decoderStack = listOf("DesktopRangeStream.fetchRange"),
            ),
        )
    }

    @Test
    fun `stall classification identifies outstanding range requests`() {
        assertEquals(
            "network-range-request-pending",
            classifyPlaybackStall(
                phase = "audio-loop",
                activeRangeRequests = 1,
                decodeUnderrunMs = 0,
                decoderState = "RUNNING",
                deviceNoProgressMs = 0,
                decoderStack = emptyList(),
            ),
        )
    }

    @Test
    fun `stall classification notices a frozen audio device clock`() {
        assertEquals(
            "audio-device-clock-not-advancing",
            classifyPlaybackStall(
                phase = "audio-loop",
                activeRangeRequests = 0,
                decodeUnderrunMs = 0,
                decoderState = "RUNNING",
                deviceNoProgressMs = 2_000,
                decoderStack = emptyList(),
            ),
        )
    }

    @Test
    fun `stall classification distinguishes decoder network wait and queue starvation`() {
        assertEquals(
            "decoder-waiting-on-network-range",
            classifyPlaybackStall(
                phase = "decoder-read",
                activeRangeRequests = 0,
                decodeUnderrunMs = 1_200,
                decoderState = "RUNNING",
                deviceNoProgressMs = 0,
                decoderStack = listOf("DesktopRangeStream.fetchRange"),
            ),
        )
        assertEquals(
            "decoder-pcm-starvation",
            classifyPlaybackStall(
                phase = "audio-loop",
                activeRangeRequests = 0,
                decodeUnderrunMs = 1_200,
                decoderState = "RUNNING",
                deviceNoProgressMs = 0,
                decoderStack = listOf("DesktopDecodeAhead.decodeLoop"),
            ),
        )
    }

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
    fun `prefetched PCM readiness is measured at deck promotion, separately from click-relative stages`() {
        val binding = DesktopPlaybackDiagnosticsBinding()
        binding.mark("input")
        binding.mark("probe")
        binding.mark("open")
        binding.mark("pcm")

        val trace = DesktopPlaybackTrace(8, System.nanoTime())
        binding.attach(trace)

        assertTrue(trace.snapshotPrefetchedPcmAgeAtPromotionMs() != null)
        assertEquals(emptySet(), trace.snapshotStages(),
            "pre-promotion decoder stages must not appear in click-relative timings")

        // Subsequent PCM after promotion belongs to the live click trace.
        binding.mark("pcm")
        assertEquals(setOf("pcm"), trace.snapshotStages())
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
