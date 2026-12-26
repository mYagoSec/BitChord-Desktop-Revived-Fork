package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopPlaylistReorderGestureTest {
    @Test
    fun halfRowMovementReordersOnePositionAndRetainsTheRemainder() {
        val next = advanceDesktopPlaylistReorder(
            currentIndex = 2,
            itemCount = 8,
            accumulatedOffsetPx = 32f,
            rowStepPx = 56f,
        )

        assertEquals(3, next.index)
        assertEquals(-24f, next.remainingOffsetPx)
        assertEquals(listOf(2 to 3), next.moves)
    }

    @Test
    fun longMovementProducesEveryAdjacentSwapInOrder() {
        val next = advanceDesktopPlaylistReorder(
            currentIndex = 1,
            itemCount = 8,
            accumulatedOffsetPx = 125f,
            rowStepPx = 56f,
        )

        assertEquals(3, next.index)
        assertEquals(13f, next.remainingOffsetPx)
        assertEquals(listOf(1 to 2, 2 to 3), next.moves)
    }

    @Test
    fun topAndBottomBoundariesDiscardExcessMovementSoReversalRespondsImmediately() {
        val bottom = advanceDesktopPlaylistReorder(1, 3, 120f, 56f)
        assertEquals(2, bottom.index)
        assertEquals(0f, bottom.remainingOffsetPx)
        assertEquals(listOf(1 to 2), bottom.moves)

        val reversed = advanceDesktopPlaylistReorder(
            currentIndex = bottom.index,
            itemCount = 3,
            accumulatedOffsetPx = -30f,
            rowStepPx = 56f,
        )
        assertEquals(1, reversed.index)
        assertEquals(listOf(2 to 1), reversed.moves)
    }

    @Test
    fun upwardMovementReordersTowardTheTop() {
        val next = advanceDesktopPlaylistReorder(
            currentIndex = 3,
            itemCount = 6,
            accumulatedOffsetPx = -120f,
            rowStepPx = 56f,
        )

        assertEquals(1, next.index)
        assertEquals(-8f, next.remainingOffsetPx)
        assertEquals(listOf(3 to 2, 2 to 1), next.moves)
    }

    @Test
    fun topBoundaryAlsoDiscardsExcessMovement() {
        val top = advanceDesktopPlaylistReorder(1, 3, -120f, 56f)
        assertEquals(0, top.index)
        assertEquals(0f, top.remainingOffsetPx)
        assertEquals(listOf(1 to 0), top.moves)
    }

    @Test
    fun invalidIndicesOrMovementProduceNoSwaps() {
        assertEquals(
            DesktopPlaylistReorderAdvance(4, 0f, emptyList()),
            advanceDesktopPlaylistReorder(4, 3, 100f, 56f),
        )
        assertEquals(
            DesktopPlaylistReorderAdvance(0, 0f, emptyList()),
            advanceDesktopPlaylistReorder(0, 1, Float.NaN, 56f),
        )
    }
    @Test
    fun filteredRowsTranslateMovesAcrossHiddenEntriesWithoutReorderingByVisibleIndex() {
        val mapped = mapDesktopFilteredReorderMoves(
            visibleIndices = listOf(0, 2, 3, 4),
            visibleMoves = listOf(0 to 1, 1 to 2),
        )

        assertEquals(listOf(0 to 2, 2 to 3), mapped.moves)
        assertEquals(listOf(1, 2, 3, 4), mapped.visibleIndices)
    }

    @Test
    fun filteredRowsTranslateUpwardMovesWhileKeepingHiddenEntriesInPlace() {
        val mapped = mapDesktopFilteredReorderMoves(
            visibleIndices = listOf(1, 2, 4, 5),
            visibleMoves = listOf(2 to 1, 1 to 0),
        )

        assertEquals(listOf(4 to 2, 2 to 1), mapped.moves)
        assertEquals(listOf(1, 2, 3, 5), mapped.visibleIndices)
    }

}
