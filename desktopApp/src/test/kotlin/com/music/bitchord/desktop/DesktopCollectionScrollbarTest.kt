package com.music.bitchord.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopCollectionScrollbarTest {
    @Test
    fun clickBelowThumbMovesDownAboutOneViewport() {
        assertEquals(
            59,
            collectionScrollbarPageTargetIndex(
                totalItemCount = 100,
                firstVisibleItemIndex = 50,
                visibleItemCount = 10,
                pointerY = 900f,
                trackHeight = 1_000f,
                minimumThumbHeight = 24f,
            ),
        )
    }

    @Test
    fun clickAboveThumbMovesUpAboutOneViewport() {
        assertEquals(
            41,
            collectionScrollbarPageTargetIndex(
                totalItemCount = 100,
                firstVisibleItemIndex = 50,
                visibleItemCount = 10,
                pointerY = 100f,
                trackHeight = 1_000f,
                minimumThumbHeight = 24f,
            ),
        )
    }

    @Test
    fun clickInsideThumbLeavesNativeDraggingAlone() {
        assertNull(
            collectionScrollbarPageTargetIndex(
                totalItemCount = 100,
                firstVisibleItemIndex = 50,
                visibleItemCount = 10,
                pointerY = 530f,
                trackHeight = 1_000f,
                minimumThumbHeight = 24f,
            ),
        )
    }

    @Test
    fun pageMovementStopsAtBothEnds() {
        assertNull(
            collectionScrollbarPageTargetIndex(
                totalItemCount = 100,
                firstVisibleItemIndex = 0,
                visibleItemCount = 10,
                pointerY = 0f,
                trackHeight = 1_000f,
                minimumThumbHeight = 24f,
            ),
        )
        assertNull(
            collectionScrollbarPageTargetIndex(
                totalItemCount = 100,
                firstVisibleItemIndex = 90,
                visibleItemCount = 10,
                pointerY = 1_000f,
                trackHeight = 1_000f,
                minimumThumbHeight = 24f,
            ),
        )
    }

    @Test
    fun nonScrollableAndInvalidTracksDoNothing() {
        assertNull(collectionScrollbarPageTargetIndex(10, 0, 10, 500f, 1_000f, 24f))
        assertNull(collectionScrollbarPageTargetIndex(0, 0, 0, 500f, 1_000f, 24f))
        assertNull(collectionScrollbarPageTargetIndex(100, 50, 10, 500f, 0f, 24f))
    }
}
