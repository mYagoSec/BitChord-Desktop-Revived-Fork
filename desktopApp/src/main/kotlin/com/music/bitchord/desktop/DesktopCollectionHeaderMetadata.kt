package com.music.bitchord.desktop

/**
 * Formats the collection facts shown under a release title.
 *
 * Verified playlist visibility is embedded in this same line; unknown values remain absent.
 */
internal fun desktopCollectionMetadataLine(
    typeLabel: String,
    genre: String?,
    releaseYear: String?,
    songCount: Int,
    duration: String?,
    privacy: String? = null,
): String = buildList {
    typeLabel.trim().takeIf(String::isNotEmpty)?.let(::add)
    if (typeLabel.equals("Playlist", ignoreCase = true)) {
        privacy?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
    }
    genre?.trim()?.takeIf { it.isNotEmpty() && !it.equals(typeLabel, ignoreCase = true) }?.let(::add)
    releaseYear?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
    if (songCount > 0) add("$songCount songs")
    duration?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
}.joinToString(" · ")
