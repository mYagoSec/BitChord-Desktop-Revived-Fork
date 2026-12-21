package com.music.bitchord.desktop

/**
 * Formats the collection facts shown under a release title.
 * Playlist visibility is intentionally not queried or displayed.
 */
internal fun desktopCollectionMetadataLine(
    typeLabel: String,
    genre: String?,
    releaseYear: String?,
    songCount: Int,
    duration: String?,
): String = buildList {
    typeLabel.trim().takeIf(String::isNotEmpty)?.let(::add)
    genre?.trim()?.takeIf { it.isNotEmpty() && !it.equals(typeLabel, ignoreCase = true) }?.let(::add)
    releaseYear?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
    if (songCount > 0) add("$songCount songs")
    duration?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
}.joinToString(" · ")
