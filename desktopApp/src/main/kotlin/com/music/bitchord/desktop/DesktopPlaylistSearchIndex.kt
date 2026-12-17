package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import java.util.Locale

/** One immutable row in the normalized, per-playlist search index. */
internal data class DesktopPlaylistSearchEntry(
    val indexedSong: IndexedValue<Song>,
    val normalizedSearchText: String,
    val normalizedTitle: String,
)

internal class DesktopPlaylistSearchIndex internal constructor(
    private val entries: List<DesktopPlaylistSearchEntry>,
) {
    // Title order is needed only when the user selects it. Compute each direction once
    // per playlist snapshot, then reuse that ordering for every subsequent keystroke.
    private val titleAscending by lazy {
        entries.sortedBy(DesktopPlaylistSearchEntry::normalizedTitle)
    }
    private val titleDescending by lazy {
        entries.sortedByDescending(DesktopPlaylistSearchEntry::normalizedTitle)
    }

    fun ordered(sortMode: String): List<DesktopPlaylistSearchEntry> = when (sortMode) {
        "title-asc" -> titleAscending
        "title-desc" -> titleDescending
        else -> entries
    }
}

internal fun buildDesktopPlaylistSearchIndex(songs: List<Song>): DesktopPlaylistSearchIndex =
    DesktopPlaylistSearchIndex(
        songs.mapIndexed { index, song ->
            DesktopPlaylistSearchEntry(
                indexedSong = IndexedValue(index, song),
                normalizedSearchText = listOf(song.title, song.artist, song.albumName.orEmpty())
                    .joinToString(" ")
                    .lowercase(Locale.ROOT),
                normalizedTitle = song.title.lowercase(Locale.ROOT),
            )
        },
    )

/**
 * Filters the already-normalized index. Original row positions are kept so playlist
 * actions and stable set-video IDs still address the same occurrence after filtering.
 * Alphabetical orders are cached per index, so typing does not sort the matches again.
 */
internal fun filterDesktopPlaylistSearchIndex(
    index: DesktopPlaylistSearchIndex,
    query: String,
    sortMode: String,
): List<IndexedValue<Song>> {
    val needle = query.trim().lowercase(Locale.ROOT)
    val ordered = index.ordered(sortMode)
    val matches = if (needle.isBlank()) {
        ordered.asSequence()
    } else {
        ordered.asSequence().filter { it.normalizedSearchText.contains(needle) }
    }
    return matches.map(DesktopPlaylistSearchEntry::indexedSong).toList()
}
