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
    fun playlistPrivacyIsEmbeddedBesidePlaylistTypeInTheSameMetadataLine() {
        assertEquals(
            "Playlist · Public · 2026 · 35 songs · 2 hr 10 min",
            desktopCollectionMetadataLine(
                typeLabel = "Playlist",
                genre = null,
                releaseYear = "2026",
                songCount = 35,
                duration = "2 hr 10 min",
                privacy = " Public ",
            ),
        )
    }

    @Test
    fun albumMetadataNeverReceivesPlaylistPrivacy() {
        assertEquals(
            "Album · 2024 · 12 songs · 48 min",
            desktopCollectionMetadataLine(
                typeLabel = "Album",
                genre = null,
                releaseYear = "2024",
                songCount = 12,
                duration = "48 min",
                privacy = "Private",
            ),
        )
    }

    @Test
    fun blankPlaylistPrivacyDoesNotCreateAnEmptySeparator() {
        assertEquals(
            "Playlist · 2026 · 35 songs",
            desktopCollectionMetadataLine(
                typeLabel = "Playlist",
                genre = null,
                releaseYear = "2026",
                songCount = 35,
                duration = null,
                privacy = " ",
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
