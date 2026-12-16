package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPlaylistHeaderWashTest {
    @Test
    fun `wash appears only for an enabled playlist at the top item`() {
        assertTrue(shouldShowPlaylistHeaderWash(isPlaylist = true, enabled = true, firstVisibleItemIndex = 0))
        assertFalse(shouldShowPlaylistHeaderWash(isPlaylist = false, enabled = true, firstVisibleItemIndex = 0))
        assertFalse(shouldShowPlaylistHeaderWash(isPlaylist = true, enabled = false, firstVisibleItemIndex = 0))
        assertFalse(shouldShowPlaylistHeaderWash(isPlaylist = true, enabled = true, firstVisibleItemIndex = 1))
    }

    @Test
    fun `wash follows the header as it scrolls through the first item`() {
        assertEquals(32f, playlistHeaderWashTranslationY(topInsetPx = 32f, scrollOffsetPx = 0), 0.001f)
        assertEquals(-68f, playlistHeaderWashTranslationY(topInsetPx = 32f, scrollOffsetPx = 100), 0.001f)
    }
}
