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
            DesktopPlaybackCounts(rangeCacheHits = 1, rangeCacheMisses = 1, decodeUnderruns = 0),
            first.snapshotCounts(),
        )
        assertEquals(
            DesktopPlaybackCounts(rangeCacheHits = 0, rangeCacheMisses = 1, decodeUnderruns = 1),
            second.snapshotCounts(),
        )
    }
}
