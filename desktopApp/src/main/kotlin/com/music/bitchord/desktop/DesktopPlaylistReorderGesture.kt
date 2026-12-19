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
