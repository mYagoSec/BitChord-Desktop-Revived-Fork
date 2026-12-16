package com.music.bitchord.desktop

import com.music.bitchord.data.model.BrowseType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopCollectionHeaderWashTest {
    @Test
    fun `wash appears for enabled albums and playlists at the top item`() {
        assertTrue(shouldShowCollectionHeaderWash(BrowseType.PLAYLIST, enabled = true, firstVisibleItemIndex = 0))
        assertTrue(shouldShowCollectionHeaderWash(BrowseType.ALBUM, enabled = true, firstVisibleItemIndex = 0))
        assertFalse(shouldShowCollectionHeaderWash(BrowseType.ARTIST, enabled = true, firstVisibleItemIndex = 0))
        assertFalse(shouldShowCollectionHeaderWash(BrowseType.OTHER, enabled = true, firstVisibleItemIndex = 0))
    }

    @Test
    fun `wash is hidden when disabled or after the release header scrolls away`() {
        assertFalse(shouldShowCollectionHeaderWash(BrowseType.PLAYLIST, enabled = false, firstVisibleItemIndex = 0))
        assertFalse(shouldShowCollectionHeaderWash(BrowseType.ALBUM, enabled = false, firstVisibleItemIndex = 0))
        assertFalse(shouldShowCollectionHeaderWash(BrowseType.PLAYLIST, enabled = true, firstVisibleItemIndex = 1))
        assertFalse(shouldShowCollectionHeaderWash(BrowseType.ALBUM, enabled = true, firstVisibleItemIndex = 1))
    }

    @Test
    fun `wash follows the header as it scrolls through the first item`() {
        assertEquals(32f, playlistHeaderWashTranslationY(topInsetPx = 32f, scrollOffsetPx = 0), 0.001f)
        assertEquals(-68f, playlistHeaderWashTranslationY(topInsetPx = 32f, scrollOffsetPx = 100), 0.001f)
    }
}
