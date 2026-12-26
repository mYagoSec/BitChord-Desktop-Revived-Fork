package com.music.bitchord.desktop

internal data class DesktopPlaylistReorderAdvance(
    val index: Int,
    val remainingOffsetPx: Float,
    val moves: List<Pair<Int, Int>>,
)

/** Convert accumulated pointer movement into explicit adjacent swaps, clamping at list boundaries. */
internal fun advanceDesktopPlaylistReorder(
    currentIndex: Int,
    itemCount: Int,
    accumulatedOffsetPx: Float,
    rowStepPx: Float,
): DesktopPlaylistReorderAdvance {
    if (
        itemCount <= 0 ||
        currentIndex !in 0 until itemCount ||
        !accumulatedOffsetPx.isFinite() ||
        !rowStepPx.isFinite() ||
        rowStepPx <= 0f
    ) {
        return DesktopPlaylistReorderAdvance(currentIndex, 0f, emptyList())
    }

    var index = currentIndex
    var remaining = accumulatedOffsetPx
    val threshold = rowStepPx / 2f
    val moves = mutableListOf<Pair<Int, Int>>()
    while (remaining >= threshold && index < itemCount - 1) {
        moves += index to (index + 1)
        index++
        remaining -= rowStepPx
    }
    while (remaining <= -threshold && index > 0) {
        moves += index to (index - 1)
        index--
        remaining += rowStepPx
    }
    if (index == 0 && remaining < 0f || index == itemCount - 1 && remaining > 0f) {
        remaining = 0f
    }
    return DesktopPlaylistReorderAdvance(index, remaining, moves)
}

/**
 * Translates moves made in a filtered visible list into the current full-list indices.
 * Hidden/unavailable entries remain in the full list and keep their relative position.
 */
internal data class DesktopFilteredReorderMoves(
    val moves: List<Pair<Int, Int>>,
    val visibleIndices: List<Int>,
)

internal fun mapDesktopFilteredReorderMoves(
    visibleIndices: List<Int>,
    visibleMoves: List<Pair<Int, Int>>,
): DesktopFilteredReorderMoves {
    var positions = visibleIndices.toList()
    val mapped = mutableListOf<Pair<Int, Int>>()
    visibleMoves.forEach { (visibleFrom, visibleTo) ->
        if (visibleFrom !in positions.indices || visibleTo !in positions.indices || visibleFrom == visibleTo) {
            return@forEach
        }
        val from = positions[visibleFrom]
        val to = positions[visibleTo]
        if (from == to) return@forEach
        mapped += from to to
        // Reproduce removeAt(from)/add(to, item) on every full-list position, then sort
        // the remaining visible rows back into their new on-screen order.
        positions = positions.map { position ->
            when {
                position == from -> to
                from < to && position in (from + 1)..to -> position - 1
                from > to && position in to until from -> position + 1
                else -> position
            }
        }.sorted()
    }
    return DesktopFilteredReorderMoves(mapped, positions)
}
