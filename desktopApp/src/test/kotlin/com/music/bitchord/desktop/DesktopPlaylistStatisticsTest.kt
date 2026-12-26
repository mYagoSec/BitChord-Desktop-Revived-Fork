package com.music.bitchord.desktop

import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopPlaylistStatisticsTest {
    private fun song(
        videoId: String,
        artist: String,
        albumId: String? = null,
        albumName: String? = null,
        artistCredits: List<ArtistRef> = emptyList(),
    ) = Song(
        videoId = videoId,
        title = "Track",
        artist = artist,
        thumbnailUrl = null,
        artists = artistCredits,
        albumId = albumId,
        albumName = albumName,
    )

    @Test
    fun countsTrackOccurrencesSeparatelyFromUniqueTracks() {
        val songs = listOf(
            song("track-one", "Artist A", "album-a", "Album A"),
            song("track-one", "Artist A", "album-a", "Album A"),
            song("track-two", "Artist B", "album-b", "Album B"),
        )

        val result = buildDesktopPlaylistStatistics(songs, totalDurationSeconds = 3720L)

        assertEquals(3, result.trackCount)
        assertEquals(2, result.uniqueTrackCount)
        assertEquals(2, result.artistCount)
        assertEquals(2, result.albumCount)
        assertEquals(1, result.duplicateGroups)
        assertEquals(1, result.extraCopies)
        assertEquals(3720L, result.totalDurationSeconds)
    }

    @Test
    fun normalizesArtistAndAlbumNamesWhenIdsAreMissing() {
        val songs = listOf(
            song("track-one", "Artist A", albumName = "Album"),
            song("track-two", "artist a", albumName = "album"),
        )

        val result = buildDesktopPlaylistStatistics(songs, totalDurationSeconds = 180L)

        assertEquals(1, result.artistCount)
        assertEquals(1, result.albumCount)
        assertEquals(0, result.duplicateGroups)
        assertEquals(0, result.extraCopies)
    }

    @Test
    fun countsIndividualArtistCreditsWhenTheRowProvidesThem() {
        val songs = listOf(
            song(
                "track-one",
                "Artist A, Artist B",
                artistCredits = listOf(ArtistRef("Artist A"), ArtistRef("Artist B")),
            ),
            song("track-two", "Artist A", artistCredits = listOf(ArtistRef("Artist A"))),
        )

        val result = buildDesktopPlaylistStatistics(songs, totalDurationSeconds = 240L)

        assertEquals(2, result.artistCount)
    }

    @Test
    fun compactHeaderSummaryCountsOccurrencesArtistsAndLoadedDuration() {
        val songs = listOf(
            song(
                "track-one",
                "Artist A",
                albumId = "album-a",
                albumName = "Album A",
                artistCredits = listOf(ArtistRef("Artist A"), ArtistRef("Artist B")),
            ).copy(durationText = "2:30"),
            song("track-two", "artist a", albumId = "album-b", albumName = "Album B").copy(durationText = "3:15"),
        )

        val result = buildDesktopPlaylistHeaderStatistics(songs)

        assertEquals(2, result.trackCount)
        assertEquals(2, result.uniqueTrackCount)
        assertEquals(2, result.artistCount)
        assertEquals(2, result.albumCount)
        assertEquals(345L, result.totalDurationSeconds)
    }

    @Test
    fun hidesPlaylistStatisticsUntilTheHeaderHasRoom() {
        assertEquals(false, shouldShowDesktopPlaylistStatistics(1_279.9f))
        assertEquals(true, shouldShowDesktopPlaylistStatistics(1_280f))
        assertEquals(true, shouldShowDesktopPlaylistStatistics(1_400f))
    }

    @Test
    fun ignoresBlankIdsAndUnknownMetadata() {
        val songs = listOf(
            song("", "", albumName = ""),
            song(" ", " ", albumName = null),
        )

        val result = buildDesktopPlaylistStatistics(songs, totalDurationSeconds = 0L)

        assertEquals(0, result.uniqueTrackCount)
        assertEquals(0, result.artistCount)
        assertEquals(0, result.albumCount)
        assertEquals(0L, result.totalDurationSeconds)
    }

    @Test
    fun parsesExactTrackCountsFromPortugueseShelfSubtitles() {
        assertEquals(42, parseDesktopPlaylistEntryTrackCount("Particular • 42 músicas"))
        assertEquals(128, parseDesktopPlaylistEntryTrackCount("Pública • 128 faixas"))
        assertEquals(9, parseDesktopPlaylistEntryTrackCount("9 vídeos"))
    }

    @Test
    fun hidesPrivacyStatusWordsFromPlaylistSubtitles() {
        assertEquals("42 songs", desktopVisiblePlaylistSubtitle("Particular • 42 songs"))
        assertEquals("Creator • 12 tracks", desktopVisiblePlaylistSubtitle("Private • Creator • 12 tracks"))
        assertEquals("42 songs", desktopVisiblePlaylistSubtitle("PUBLIC • 42 songs"))
        assertEquals("", desktopVisiblePlaylistSubtitle("Unlisted"))
        assertEquals("Creator • 20 songs", desktopVisiblePlaylistSubtitle("Playlist automática • Creator • 20 songs"))
        assertEquals("Creator • 20 songs", desktopVisiblePlaylistSubtitle("Automatic playlist • Creator • 20 songs"))
        assertEquals("", desktopVisiblePlaylistSubtitle("Playlist automatica"))
    }
}
