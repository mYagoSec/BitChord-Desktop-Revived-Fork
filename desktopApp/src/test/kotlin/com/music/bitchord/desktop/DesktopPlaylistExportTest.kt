package com.music.bitchord.desktop

import com.music.bitchord.data.model.ArtistRef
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
}
