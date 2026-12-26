package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopFramePerformanceDiagnosticsTest {
    @Test
    fun summarizesSlowAndSevereFrameIntervals() {
        val stats = summarizeDesktopFrameIntervals(
            listOf(
                16_666_667L,
                33_333_333L,
                50_000_000L,
                16_666_667L,
                42_000_000L,
            ),
        )

        assertEquals(5, stats.frameCount)
        assertEquals(3, stats.slowFrames)
        assertEquals(1, stats.severeFrames)
        assertEquals((16_666_667L + 33_333_333L + 50_000_000L + 16_666_667L + 42_000_000L) / 5L, stats.averageFrameNanos)
        assertEquals(50_000_000L, stats.worstFrameNanos)
    }

    @Test
    fun emptyOrInvalidIntervalsHaveNoAverage() {
        val empty = summarizeDesktopFrameIntervals(emptyList())
        assertEquals(0, empty.frameCount)
        assertNull(empty.averageFrameNanos)
        assertNull(empty.worstFrameNanos)

        val invalid = summarizeDesktopFrameIntervals(listOf(0L, -1L))
        assertEquals(0, invalid.frameCount)
        assertNull(invalid.averageFrameNanos)
        assertNull(invalid.worstFrameNanos)
    }
}
