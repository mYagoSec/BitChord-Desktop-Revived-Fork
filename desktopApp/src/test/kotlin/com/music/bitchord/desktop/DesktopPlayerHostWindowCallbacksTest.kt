package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopPlayerHostWindowCallbacksTest {
    @Test
    fun `clear releases all callbacks that belong to a window composition`() {
        val callbacks = DesktopPlayerHostWindowCallbacks()
        var volumeWrites = 0
        var connectOpens = 0

        callbacks.onVolumeChange = { volumeWrites++ }
        callbacks.onOpenConnect = { connectOpens++ }
        callbacks.pipelineDialog = { _ -> }

        callbacks.clear()
        callbacks.onVolumeChange(0.5f)
        callbacks.onOpenConnect?.invoke()

        assertEquals(0, volumeWrites)
        assertEquals(0, connectOpens)
        assertNull(callbacks.onOpenConnect)
        assertNull(callbacks.pipelineDialog)
    }
}
