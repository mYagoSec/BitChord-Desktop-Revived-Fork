package com.music.bitchord.desktop

import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopAlbumArtistPresentationTest {
    private fun song(
        artist: String = "",
        artistId: String? = null,
        credits: List<ArtistRef> = emptyList(),
    ) = Song(
        videoId = "video-id",
        title = "Track",
        artist = artist,
        thumbnailUrl = null,
        artists = credits,
        artistId = artistId,
    )

    @Test
    fun usesTheFirstExplicitArtistCreditAndItsBrowseId() {
        val result = desktopAlbumArtistPresentation(
            songs = listOf(
                song(
                    artist = "Track artist",
                    artistId = "UC-track",
                    credits = listOf(
                        ArtistRef(name = "Lead artist", browseId = "UC-lead"),
                        ArtistRef(name = "Featured artist", browseId = "UC-featured"),
                    ),
                ),
            ),
            collectionCredit = "Header credit",
        )

        assertEquals("Lead artist", result.name)
        assertEquals("UC-lead", result.browseId)
    }

    @Test
    fun usesTheCollectionCreditWhenTrackRowsHaveNoArtistCredits() {
        val result = desktopAlbumArtistPresentation(
            songs = listOf(song(artist = "Track artist", artistId = "UC-track")),
            collectionCredit = "Album header artist",
        )

        assertEquals("Album header artist", result.name)
        assertEquals("UC-track", result.browseId)
    }

    @Test
    fun fallsBackToTheFirstTrackArtistWhenTheCollectionCreditIsBlank() {
        val result = desktopAlbumArtistPresentation(
            songs = listOf(song(artist = "Track artist", artistId = "UC-track")),
            collectionCredit = " ",
        )

        assertEquals("Track artist", result.name)
        assertEquals("UC-track", result.browseId)
    }

    @Test
    fun canUseALaterTrackBrowseIdWhenTheLeadArtistCreditHasNoChannelId() {
        val result = desktopAlbumArtistPresentation(
            songs = listOf(
                song(credits = listOf(ArtistRef(name = "Lead artist"))),
                song(artistId = "UC-artist"),
            ),
            collectionCredit = "",
        )

        assertEquals("Lead artist", result.name)
        assertEquals("UC-artist", result.browseId)
    }

    @Test
    fun emptyMetadataDoesNotInventAnArtistOrDestination() {
        val result = desktopAlbumArtistPresentation(
            songs = listOf(song()),
            collectionCredit = "",
        )

        assertEquals("", result.name)
        assertNull(result.browseId)
    }
}
