package com.music.bitchord.desktop

/**
 * Describes the scope of playlist search results. The filter itself only sees [loadedTrackCount]
 * tracks until continuation paging is complete, so the UI must not present those matches as final.
 */
internal fun playlistCollectionSearchStatus(
    query: String,
    matchCount: Int,
    loadedTrackCount: Int,
    hasMorePages: Boolean,
    loadingMore: Boolean,
): String? {
    if (query.isBlank()) return null

    val matchLabel = if (matchCount == 1) "1 match" else "$matchCount matches"
    val loadedTrackLabel = if (loadedTrackCount == 1) "1 loaded track" else "$loadedTrackCount loaded tracks"

    return when {
        loadingMore ->
            "$matchLabel among $loadedTrackLabel. More tracks are loading; results may change."
        hasMorePages ->
            "$matchLabel among $loadedTrackLabel. Results are partial. Use Retry loading tracks below to search the rest."
        else ->
            "$matchLabel across all $loadedTrackCount tracks."
    }
}
