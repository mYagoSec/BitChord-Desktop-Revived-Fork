package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import java.util.Locale

/** One immutable row in the normalized, per-playlist search index. */
internal data class DesktopPlaylistSearchEntry(
    val indexedSong: IndexedValue<Song>,
    val normalizedSearchText: String,
    val normalizedTitle: String,
)

internal fun buildDesktopPlaylistSearchIndex(songs: List<Song>): List<DesktopPlaylistSearchEntry> =
    songs.mapIndexed { index, song ->
        DesktopPlaylistSearchEntry(
            indexedSong = IndexedValue(index, song),
            normalizedSearchText = listOf(song.title, song.artist, song.albumName.orEmpty())
                .joinToString(" ")
                .lowercase(Locale.ROOT),
            normalizedTitle = song.title.lowercase(Locale.ROOT),
        )
    }

/**
 * Filters the already-normalized index. Original row positions are kept so playlist
 * actions and stable set-video IDs still address the same occurrence after filtering.
 */
internal fun filterDesktopPlaylistSearchIndex(
    index: List<DesktopPlaylistSearchEntry>,
    query: String,
    sortMode: String,
): List<IndexedValue<Song>> {
    val needle = query.trim().lowercase(Locale.ROOT)
    val filtered = if (needle.isBlank()) {
        index
    } else {
        index.filter { it.normalizedSearchText.contains(needle) }
    }
    val ordered = when (sortMode) {
        "title-asc" -> filtered.sortedBy(DesktopPlaylistSearchEntry::normalizedTitle)
        "title-desc" -> filtered.sortedByDescending(DesktopPlaylistSearchEntry::normalizedTitle)
        else -> filtered
    }
    return ordered.map(DesktopPlaylistSearchEntry::indexedSong)
}
