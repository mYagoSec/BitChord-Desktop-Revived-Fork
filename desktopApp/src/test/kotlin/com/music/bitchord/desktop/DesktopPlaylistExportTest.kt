package com.music.bitchord.desktop

import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopPlaylistExportTest {
    @Test
    fun `JSON preserves playlist order duplicate entries and stable entry ids`() {
        val first = Song(
            videoId = "same-video-id",
            title = "First",
            artist = "Artist",
            thumbnailUrl = "https://example.com/cover.jpg",
            setVideoId = "entry-one",
            artists = listOf(ArtistRef("Artist", "UC-artist")),
        )
        val second = first.copy(title = "Second occurrence", setVideoId = "entry-two", isAvailable = false)

        val json = DesktopPlaylistExport.encodeJson(
            playlistId = "VLplaylist",
            title = "My playlist",
            songs = listOf(first, second),
            exportedAt = "2026-12-13T12:00:00Z",
        )

        assertTrue(json.contains("\"trackCount\": 2"))
        assertTrue(json.indexOf("\"title\": \"First\"") < json.indexOf("\"title\": \"Second occurrence\""))
        assertTrue(json.contains("\"setVideoId\": \"entry-one\""))
        assertTrue(json.contains("\"setVideoId\": \"entry-two\""))
        assertTrue(json.contains("\"isAvailable\": true"))
        assertTrue(json.contains("\"isAvailable\": false"))
        assertTrue(json.contains("\"browseId\": \"UC-artist\""))
        assertTrue(json.contains("\"exportedAt\": \"2026-12-13T12:00:00Z\""))
    }

    @Test
    fun `CSV quotes delimiters quotes and embedded newlines`() {
        val song = Song(
            videoId = "video-id",
            title = "A \"quoted\", title\nwith another line",
            artist = "Artist, featured",
            thumbnailUrl = null,
            setVideoId = "entry-id",
        )

        val csv = DesktopPlaylistExport.encodeCsv(listOf(song))
        assertTrue(csv.startsWith("\"position\",\"videoId\",\"setVideoId\""))
        assertTrue(csv.contains("\"A \"\"quoted\"\", title\nwith another line\""))
        assertTrue(csv.contains("\"Artist, featured\""))
        assertTrue(csv.contains("\"entry-id\""))
        assertTrue(csv.contains("\"isAvailable\""))
        assertEquals(2, csv.split("\r\n").size - 1)
    }

    @Test
    fun `empty playlists still export a valid CSV header`() {
        val csv = DesktopPlaylistExport.encodeCsv(emptyList())
        assertTrue(csv.startsWith("\"position\","))
        assertEquals(1, csv.split("\r\n").size - 1)
    }

    @Test
    fun jsonImportReconstructsMetadataAndKeepsDuplicateEntries() {
        val first = Song(
            videoId = "same-video-id",
            title = "First",
            artist = "Artist",
            thumbnailUrl = "https://example.com/cover.jpg",
            durationText = "3:42",
            artistId = "UC-artist",
            artists = listOf(ArtistRef("Artist", "UC-artist")),
            albumId = "MPRE-album",
            albumName = "Album",
            isVideo = true,
            isVideoOrigin = true,
            setVideoId = "entry-one",
            localUri = "file:///music/first.flac",
            downloadFormat = "FLAC",
            localPath = "C:/music/first.flac",
            localDateAddedSeconds = 123L,
            localDateModifiedSeconds = 456L,
            sourceQuality = "LOSSLESS",
            isExplicit = true,
            playbackSource = "Library",
            playbackSourceType = PlaybackSourceType.HISTORY,
            playbackSourceId = "VLhistory",
        )
        val second = first.copy(
            title = "Second occurrence",
            setVideoId = "entry-two",
            isAvailable = false,
            playbackSourceType = PlaybackSourceType.SEARCH,
        )

        val json = DesktopPlaylistExport.encodeJson(
            playlistId = "VLplaylist",
            title = "My playlist",
            songs = listOf(first, second),
            exportedAt = "2026-12-13T12:00:00Z",
        )
        val restored = DesktopPlaylistExport.decodeJson(json)

        assertEquals("My playlist", restored.title)
        assertEquals(2, restored.songs.size)
        assertEquals(listOf("First", "Second occurrence"), restored.songs.map(Song::title))
        assertEquals(listOf("entry-one", "entry-two"), restored.songs.map(Song::setVideoId))
        assertEquals(first.videoId, restored.songs[0].videoId)
        assertEquals(first.artists, restored.songs[0].artists)
        assertEquals(first.albumId, restored.songs[0].albumId)
        assertEquals(first.localUri, restored.songs[0].localUri)
        assertEquals(first.downloadFormat, restored.songs[0].downloadFormat)
        assertEquals(first.sourceQuality, restored.songs[0].sourceQuality)
        assertEquals(PlaybackSourceType.HISTORY, restored.songs[0].playbackSourceType)
        assertEquals(PlaybackSourceType.SEARCH, restored.songs[1].playbackSourceType)
        assertTrue(restored.songs[0].isAvailable)
        assertTrue(!restored.songs[1].isAvailable)
    }

    @Test
    fun jsonImportRejectsForeignUnsupportedInconsistentAndMalformedBackups() {
        val json = DesktopPlaylistExport.encodeJson(
            playlistId = "VLplaylist",
            title = "My playlist",
            songs = listOf(Song("video-id", "Track", "Artist", null)),
        )
        val invalidBackups = listOf(
            json.replace("\"app\": \"bitchord-custom\"", "\"app\": \"another-app\""),
            json.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"),
            json.replace("\"trackCount\": 1", "\"trackCount\": 2"),
            json.replace("\"position\": 1", "\"position\": 2"),
            json.replace("\"videoId\": \"video-id\"", "\"videoId\": \" \""),
        )

        invalidBackups.forEach { invalid ->
            assertTrue(runCatching { DesktopPlaylistExport.decodeJson(invalid) }.isFailure)
        }
    }

}
