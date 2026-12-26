package com.music.bitchord.ui.player

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerScrubTest {
    @Test
    fun `released seek keeps actual progress separate from requested destination`() {
        val scrub = PlayerScrub()
        var requested: Float? = null

        scrub.drag(0.82f)
        assertEquals(0.82f, scrub.shown(positionMs = 12_000L, durationMs = 100_000L), 0.0001f)

        scrub.release { requested = it }

        assertEquals(0.82f, requested)
        assertEquals(0.82f, scrub.pendingSeek)
        // The listener is still hearing the old deck while a staged target decoder opens.
        assertEquals(0.12f, scrub.shown(positionMs = 12_000L, durationMs = 100_000L), 0.0001f)
        // Progress continues to follow the old deck until the engine commits the new one.
        assertEquals(0.16f, scrub.shown(positionMs = 16_000L, durationMs = 100_000L), 0.0001f)
    }
}
