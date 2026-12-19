package com.music.bitchord.desktop

import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.Song
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.prefs.Preferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopPlaylistPersistenceTest {
    private val node = Preferences.userRoot().node(
        "com.music.bitchord.desktop.test.playlists.${System.nanoTime()}",
    )

    @After
    fun tearDown() {
        runCatching { node.removeNode() }
    }

    @Test
    fun localPlaylistRoundTripPreservesImportedMetadataAndDuplicateEntries() {
        val first = Song(
            videoId = "same-video-id",
            title = "First occurrence",
            artist = "Beyoncé, 星野源",
            thumbnailUrl = "https://example.com/cover.jpg",
            durationText = "3:42",
            artistId = "UC-lead",
            artists = listOf(
                ArtistRef("Beyoncé", "UC-beyonce"),
                ArtistRef("星野源, Gen Hoshino", null),
                ArtistRef("Artist: Three", "UC:three"),
            ),
            albumId = "MPRE-album",
            albumName = "Album",
            isVideo = true,
            isVideoOrigin = true,
            setVideoId = "entry-one",
            fromAutoplay = true,
            localUri = "file:///music/first.flac",
            downloadFormat = "FLAC",
            localPath = "C:/music/first.flac",
            localDateAddedSeconds = 123L,
            localDateModifiedSeconds = 456L,
            sourceQuality = "LOSSLESS",
            isExplicit = true,
            playbackSource = "Listening history",
            playbackSourceType = PlaybackSourceType.HISTORY,
            playbackSourceId = "VLhistory",
            isAvailable = false,
        )
        val second = first.copy(
            title = "Second occurrence",
            setVideoId = "entry-two",
            playbackSource = "Search",
            playbackSourceType = PlaybackSourceType.SEARCH,
        )
        val playlist = DesktopPlaylist(
            id = "restored-playlist",
            title = "Imported playlist",
            songs = listOf(first, second),
        )

        DesktopPersistence(node).savePlaylists(listOf(playlist))

        val restored = DesktopPersistence(node).playlists().single()
        assertEquals(playlist.id, restored.id)
        assertEquals(playlist.title, restored.title)
        assertEquals(listOf(first, second), restored.songs)
        assertEquals(listOf("entry-one", "entry-two"), restored.songs.map(Song::setVideoId))
    }

    @Test
    fun legacyPlaylistRowsStillLoadWithDefaultsForNewMetadata() {
        val legacyFields = listOf(
            "legacy-video-id",
            "Legacy track",
            "Legacy artist",
            "",
            "3:20",
            "",
            "",
            "",
            "",
            "",
            "false",
            "false",
            "legacy-entry",
            "false",
            "",
            "",
            "",
            "",
            "true",
        )
        val encodedSong = legacyFields.joinToString("|", transform = ::encodeLegacyField)
        val legacyLine = listOf(
            encodeLegacyField("legacy-playlist"),
            encodeLegacyField("Legacy playlist"),
            encodedSong,
        ).joinToString("#")

        DesktopPreferenceChunks.write(node, "playlists", legacyLine)

        val restored = DesktopPersistence(node).playlists().single().songs.single()
        assertEquals("legacy-video-id", restored.videoId)
        assertEquals("legacy-entry", restored.setVideoId)
        assertEquals(emptyList<ArtistRef>(), restored.artists)
        assertNull(restored.downloadFormat)
        assertNull(restored.playbackSource)
        assertNull(restored.playbackSourceType)
        assertNull(restored.playbackSourceId)
    }

    private fun encodeLegacyField(value: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.toByteArray(StandardCharsets.UTF_8))
}
