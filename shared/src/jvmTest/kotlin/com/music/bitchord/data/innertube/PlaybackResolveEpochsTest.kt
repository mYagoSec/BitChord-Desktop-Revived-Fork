package com.music.bitchord.data.innertube

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaybackResolveEpochsTest {
    @Test
    fun `a CDN refusal makes every earlier resolve result stale for that track`() {
        val epochs = PlaybackResolveEpochs()
        val startedBeforeRefusal = epochs.current("track-a")

        val current = epochs.invalidate("track-a")

        assertEquals(1L, current)
        assertFalse(epochs.isCurrent("track-a", startedBeforeRefusal))
        assertTrue(epochs.isCurrent("track-a", current))
    }

    @Test
    fun `refusal epochs are isolated per video id`() {
        val epochs = PlaybackResolveEpochs()
        val trackA = epochs.current("track-a")
        val trackB = epochs.current("track-b")

        epochs.invalidate("track-a")

        assertFalse(epochs.isCurrent("track-a", trackA))
        assertTrue(epochs.isCurrent("track-b", trackB))
        assertEquals(0L, epochs.current("track-b"))
    }

    @Test
    fun `successive refusals keep advancing the epoch`() {
        val epochs = PlaybackResolveEpochs()

        assertEquals(1L, epochs.invalidate("track-a"))
        assertEquals(2L, epochs.invalidate("track-a"))
        assertEquals(3L, epochs.invalidate("track-a"))
        assertEquals(3L, epochs.current("track-a"))
    }
}
