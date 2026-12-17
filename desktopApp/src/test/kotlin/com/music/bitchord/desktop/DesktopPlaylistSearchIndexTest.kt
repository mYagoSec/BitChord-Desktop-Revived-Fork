package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class DesktopPlaylistSearchIndexTest {
    private fun song(
        videoId: String,
        title: String,
        artist: String,
        album: String? = null,
    ) = Song(
        videoId = videoId,
        title = title,
        artist = artist,
        thumbnailUrl = null,
        albumName = album,
    )

    @Test
    fun searchMatchesTitleArtistAndAlbumWithoutCaseSensitivity() {
        val index = buildDesktopPlaylistSearchIndex(
            listOf(
                song("a", "Night Drive", "Nova", "City Lights"),
                song("b", "Morning", "The Signals", "Open Roads"),
                song("c", "Quiet", "Another Artist", "Night Collection"),
            ),
        )

        assertEquals(
            listOf(0),
            filterDesktopPlaylistSearchIndex(index, "  NIGHT DRIVE ", "default").map { it.index },
        )
        assertEquals(
            listOf(1),
            filterDesktopPlaylistSearchIndex(index, "THE SIGNALS", "default").map { it.index },
        )
        assertEquals(
            listOf(0, 2),
            filterDesktopPlaylistSearchIndex(index, "night", "default").map { it.index },
        )
    }

    @Test
    fun titleSortKeepsDuplicateTitlesStableAndSearchUsesTheSameCachedOrder() {
        val index = buildDesktopPlaylistSearchIndex(
            listOf(
                song("a", "Same title", "Other"),
                song("b", "alpha", "Nova"),
                song("c", "ALPHA", "Nova"),
                song("d", "Mellow", "Other"),
            ),
        )

        assertSame(index.ordered("title-asc"), index.ordered("title-asc"))
        assertSame(index.ordered("title-desc"), index.ordered("title-desc"))
        assertEquals(
            listOf(1, 2, 3, 0),
            filterDesktopPlaylistSearchIndex(index, "", "title-asc").map { it.index },
        )
        assertEquals(
            listOf(0, 3, 1, 2),
            filterDesktopPlaylistSearchIndex(index, "", "title-desc").map { it.index },
        )
        assertEquals(
            listOf(1, 2),
            filterDesktopPlaylistSearchIndex(index, "NOVA", "title-asc").map { it.index },
        )
        assertEquals(
            listOf(1, 2),
            filterDesktopPlaylistSearchIndex(index, "nova", "title-desc").map { it.index },
        )
    }

    @Test
    fun titleSortUsesPrecomputedKeysAndRetainsOriginalPositions() {
        val index = buildDesktopPlaylistSearchIndex(
            listOf(
                song("a", "Zulu", "Artist"),
                song("b", "alpha", "Artist"),
                song("c", "Mellow", "Artist"),
            ),
        )

        assertEquals(
            listOf(1, 2, 0),
            filterDesktopPlaylistSearchIndex(index, "", "title-asc").map { it.index },
        )
        assertEquals(
            listOf(0, 2, 1),
            filterDesktopPlaylistSearchIndex(index, "", "title-desc").map { it.index },
        )
    }

    @Test
    fun filteringKeepsTheOriginalPlaylistEntryIndices() {
        val index = buildDesktopPlaylistSearchIndex(
            listOf(
                song("a", "One", "A"),
                song("b", "Two", "B"),
                song("c", "Three", "A"),
                song("d", "Four", "B"),
            ),
        )

        assertEquals(
            listOf(1, 3),
            filterDesktopPlaylistSearchIndex(index, "B", "default").map { it.index },
        )
    }
}
