package com.music.bitchord.desktop

/**
 * Returns the first item for a one-viewport page movement when the pointer lands outside the
 * scrollbar thumb. A null result means the click is on the thumb (leave it to native dragging),
 * the list does not scroll, or the requested page would not move the list.
 */
internal fun collectionScrollbarPageTargetIndex(
    totalItemCount: Int,
    firstVisibleItemIndex: Int,
    visibleItemCount: Int,
    pointerY: Float,
    trackHeight: Float,
    minimumThumbHeight: Float,
): Int? {
    if (totalItemCount <= 0 || visibleItemCount <= 0 || trackHeight <= 0f) return null
    val visible = visibleItemCount.coerceAtMost(totalItemCount)
    if (visible >= totalItemCount) return null

    val maxFirstIndex = (totalItemCount - visible).coerceAtLeast(0)
    val current = firstVisibleItemIndex.coerceIn(0, maxFirstIndex)
    val thumbHeight = (trackHeight * visible / totalItemCount)
        .coerceAtLeast(minimumThumbHeight.coerceAtLeast(0f))
        .coerceAtMost(trackHeight)
    val thumbTop = (trackHeight - thumbHeight) * current / maxFirstIndex.coerceAtLeast(1)
    val boundedPointer = pointerY.coerceIn(0f, trackHeight)

    if (boundedPointer in thumbTop..(thumbTop + thumbHeight)) return null

    // Keep one row of overlap so the next viewport has a visible point of continuity.
    val pageStep = (visible - 1).coerceAtLeast(1)
    val target = if (boundedPointer < thumbTop) {
        (current - pageStep).coerceAtLeast(0)
    } else {
        (current + pageStep).coerceAtMost(maxFirstIndex)
    }
    return target.takeIf { it != current }
}
