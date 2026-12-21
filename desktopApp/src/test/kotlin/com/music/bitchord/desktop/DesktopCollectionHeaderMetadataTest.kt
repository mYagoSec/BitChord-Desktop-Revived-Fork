package com.music.bitchord.desktop

import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopCollectionHeaderMetadataTest {
    @Test
    fun metadataStartsWithCollectionTypeAndContainsReleaseFacts() {
        assertEquals(
            "Album · Pop · 2024 · 12 songs · 48 min",
            desktopCollectionMetadataLine(
                typeLabel = "Album",
                genre = "Pop",
                releaseYear = "2024",
                songCount = 12,
                duration = "48 min",
            ),
        )
    }

    @Test
    fun emptyOptionalMetadataDoesNotCreateEmptySeparators() {
        assertEquals(
            "Playlist",
            desktopCollectionMetadataLine(
                typeLabel = "Playlist",
                genre = " ",
                releaseYear = null,
                songCount = 0,
                duration = null,
            ),
        )
    }
}
