package com.music.bitchord.ui.screens

import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.LibrarySort
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopLibraryTrackShelvesTest {
    @Test
    fun separatesCatalogueSongsFromMusicVideosWithoutLosingRowMetadata() {
        val source = listOf(
            Song(
                videoId = "song-1",
                title = "First song",
                artist = "Artist A",
                thumbnailUrl = "https://example.test/song-1.jpg",
            ),
            Song(
                videoId = "video-1",
                title = "Official video",
                artist = "Artist B",
                thumbnailUrl = "https://example.test/video-1.jpg",
                isVideo = true,
            ),
            Song(
                videoId = "song-2",
                title = "Second song",
                artist = "Artist C",
                thumbnailUrl = null,
            ),
        )

        val shelves = desktopLibraryTrackShelves(source)

        assertEquals(listOf("song-1", "song-2"), shelves.songs.map { it.videoId })
        assertEquals(listOf("video-1"), shelves.musicVideos.map { it.videoId })
        assertEquals("First song", shelves.songs.first().title)
        assertEquals("Artist A", shelves.songs.first().subtitle)
        assertEquals("https://example.test/song-1.jpg", shelves.songs.first().thumbnailUrl)
        assertFalse(shelves.songs.any { it.isVideo })
        assertTrue(shelves.musicVideos.all { it.isVideo })
    }

    @Test
    fun returnsEmptyShelvesForAnEmptyLibrary() {
        val shelves = desktopLibraryTrackShelves(emptyList())

        assertTrue(shelves.songs.isEmpty())
        assertTrue(shelves.musicVideos.isEmpty())
    }
    @Test
    fun filtersAndSortsSongsWithoutChangingTheOriginalCollection() {
        val songs = listOf(
            Song(videoId = "zulu", title = "Zulu", artist = "Artist B", thumbnailUrl = null),
            Song(videoId = "alpha", title = "Alpha", artist = "Artist A", thumbnailUrl = null),
            Song(videoId = "middle", title = "Middle", artist = "Artist B", thumbnailUrl = null),
        )

        assertEquals(
            listOf("zulu", "alpha", "middle"),
            desktopLibrarySongsForTab(songs, "", LibrarySort.DEFAULT).map { it.videoId },
        )
        assertEquals(
            listOf("middle", "zulu"),
            desktopLibrarySongsForTab(songs, "artist b", LibrarySort.TITLE_ASC).map { it.videoId },
        )
        assertEquals(
            listOf("zulu", "middle"),
            desktopLibrarySongsForTab(songs, "artist b", LibrarySort.TITLE_DESC).map { it.videoId },
        )
        assertEquals(listOf("zulu", "alpha", "middle"), songs.map { it.videoId })
    }

}
