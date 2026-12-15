package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song

/**
 * Maps a backup's ordered video-id occurrences onto the fresh set-video-ids
 * minted by YouTube Music. Repeated video IDs are deliberately kept as separate
 * playlist entries; a map keyed only by videoId would lose those occurrences.
 */
internal fun remotePlaylistRestoreOrder(
    expectedVideoIds: List<String>,
    actualRows: List<Song>,
): List<String>? {
    if (expectedVideoIds.isEmpty()) return if (actualRows.isEmpty()) emptyList() else null
    if (expectedVideoIds.any(String::isBlank) || actualRows.size != expectedVideoIds.size) return null

    val actualEntryIds = actualRows.map { it.setVideoId?.takeIf(String::isNotBlank) ?: return null }
    if (actualEntryIds.size != actualEntryIds.distinct().size) return null

    val expectedCounts = expectedVideoIds.groupingBy { it }.eachCount()
    val actualCounts = actualRows.groupingBy(Song::videoId).eachCount()
    if (expectedCounts != actualCounts) return null

    val availableIds = actualRows.groupBy(Song::videoId)
        .mapValues { (_, rows) -> rows.map { it.setVideoId.orEmpty() }.toMutableList() }
    val result = ArrayList<String>(expectedVideoIds.size)
    for (videoId in expectedVideoIds) {
        val entryId = availableIds[videoId]?.removeFirstOrNull() ?: return null
        result += entryId
    }
    if (availableIds.values.any { it.isNotEmpty() }) return null
    return result
}
