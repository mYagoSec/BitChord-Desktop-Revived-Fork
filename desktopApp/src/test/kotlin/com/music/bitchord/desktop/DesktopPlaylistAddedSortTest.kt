package com.music.bitchord.desktop

import com.music.bitchord.data.model.PlaylistVideoOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopPlaylistAddedSortTest {
    @Test
    fun addedSortCyclesOldestNewestThenDraggableManualNewest() {
        assertEquals(PlaylistVideoOrder.NEWEST_LAST, nextDesktopPlaylistAddedSort(null))
        assertEquals(PlaylistVideoOrder.NEWEST_FIRST, nextDesktopPlaylistAddedSort(PlaylistVideoOrder.NEWEST_LAST))
        assertEquals(PlaylistVideoOrder.MANUAL_NEWEST_FIRST, nextDesktopPlaylistAddedSort(PlaylistVideoOrder.NEWEST_FIRST))
        assertEquals(PlaylistVideoOrder.NEWEST_LAST, nextDesktopPlaylistAddedSort(PlaylistVideoOrder.MANUAL_NEWEST_FIRST))
        assertEquals(PlaylistVideoOrder.NEWEST_LAST, nextDesktopPlaylistAddedSort(PlaylistVideoOrder.MANUAL_OLDEST_FIRST))
    }

    @Test
    fun manualSeededOrdersReturnToDateSortingOnNextHeaderClick() {
        assertEquals(
            PlaylistVideoOrder.NEWEST_LAST,
            nextDesktopPlaylistAddedSort(PlaylistVideoOrder.MANUAL_NEWEST_FIRST),
        )
        assertEquals(
            PlaylistVideoOrder.NEWEST_LAST,
            nextDesktopPlaylistAddedSort(PlaylistVideoOrder.MANUAL_OLDEST_FIRST),
        )
    }

    @Test
    fun addedSortIndicatorOnlyAppearsForProviderDateOrders() {
        assertEquals("↑", desktopPlaylistAddedSortIndicator(PlaylistVideoOrder.NEWEST_LAST))
        assertEquals("↓", desktopPlaylistAddedSortIndicator(PlaylistVideoOrder.NEWEST_FIRST))
        assertNull(desktopPlaylistAddedSortIndicator(null))
        assertNull(desktopPlaylistAddedSortIndicator(PlaylistVideoOrder.MANUAL))
    }

    @Test
    fun onlyExplicitDateOrdersNeedRestoringAndOnlyOncePerSession() {
        assertFalse(shouldReapplyDesktopPlaylistServerSort(null, alreadyAppliedInSession = false))
        assertFalse(shouldReapplyDesktopPlaylistServerSort(PlaylistVideoOrder.MANUAL, alreadyAppliedInSession = false))
        assertFalse(shouldReapplyDesktopPlaylistServerSort(PlaylistVideoOrder.MANUAL_NEWEST_FIRST, alreadyAppliedInSession = false))
        assertTrue(shouldReapplyDesktopPlaylistServerSort(PlaylistVideoOrder.NEWEST_FIRST, alreadyAppliedInSession = false))
        assertTrue(shouldReapplyDesktopPlaylistServerSort(PlaylistVideoOrder.NEWEST_LAST, alreadyAppliedInSession = false))
        assertFalse(shouldReapplyDesktopPlaylistServerSort(PlaylistVideoOrder.NEWEST_FIRST, alreadyAppliedInSession = true))
    }
}
