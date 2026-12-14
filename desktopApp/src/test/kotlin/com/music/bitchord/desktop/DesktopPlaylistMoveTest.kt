package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DesktopPlaylistMoveTest {
    private fun song(videoId: String, title: String, entryId: String? = null) = Song(
        videoId = videoId,
        title = title,
        artist = "Artist",
        thumbnailUrl = null,
        setVideoId = entryId,
    )

    @Test
    fun accountDragMapsRepeatedTracksByTheirDistinctSetVideoIds() {
        val first = song("same-video", "Same track", "entry-one")
        val second = song("same-video", "Same track", "entry-two")
        val sourceSongs = listOf(first, second)
        val source = assertNotNull(
            createDesktopPlaylistDragSource(
                kind = DesktopPlaylistDragSourceKind.ACCOUNT,
                playlistId = "playlist-one",
                playlistTitle = "Source",
                sourceSongs = sourceSongs,
                draggedSongs = listOf(second, first),
                anchorSong = second,
                anchorIndex = 1,
            ),
        )

        assertEquals(listOf("entry-two", "entry-one"), source.entries.map { it.accountEntryId })
        assertEquals(
            listOf("entry-two" to "same-video", "entry-one" to "same-video"),
            resolveAccountPlaylistMoveEntries(source, sourceSongs),
        )
    }

    @Test
    fun accountMoveRefusesMissingOrMismatchedSourceEntries() {
        val selected = song("video-one", "Track", "entry-one")
        val source = assertNotNull(
            createDesktopPlaylistDragSource(
                DesktopPlaylistDragSourceKind.ACCOUNT,
                "playlist-one",
                "Source",
                listOf(selected),
                listOf(selected),
                selected,
                0,
            ),
        )

        assertNull(resolveAccountPlaylistMoveEntries(source, emptyList()))
        assertNull(resolveAccountPlaylistMoveEntries(source, listOf(song("different-video", "Track", "entry-one"))))
    }

    @Test
    fun localDragUsesAnchorIndexToIdentifyOneOfTwoIdenticalOccurrences() {
        val duplicate = song("same-video", "Same track")
        val sourceSongs = listOf(duplicate, duplicate)
        val source = assertNotNull(
            createDesktopPlaylistDragSource(
                kind = DesktopPlaylistDragSourceKind.LOCAL,
                playlistId = "local-one",
                playlistTitle = "Local source",
                sourceSongs = sourceSongs,
                draggedSongs = listOf(duplicate),
                anchorSong = duplicate,
                anchorIndex = 1,
            ),
        )

        assertEquals(listOf(1), source.entries.map { it.localIndex })
    }

    @Test
    fun localToLocalMoveRemovesOnlyCapturedOccurrencesAndAppendsThemAtDestination() {
        val first = song("same-video", "Duplicate")
        val second = song("same-video", "Duplicate")
        val keep = song("keep-video", "Keep")
        val targetSong = song("target-video", "Target")
        val source = assertNotNull(
            createDesktopPlaylistDragSource(
                DesktopPlaylistDragSourceKind.LOCAL,
                "local-source",
                "Source",
                listOf(first, second, keep),
                listOf(second),
                second,
                1,
            ),
        )
        val playlists = listOf(
            DesktopPlaylist(id = "local-source", title = "Source", songs = listOf(first, second, keep)),
            DesktopPlaylist(id = "local-target", title = "Target", songs = listOf(targetSong)),
        )

        val moved = moveLocalPlaylistDragEntries(playlists, source, "local-target", listOf(second))

        assertNotNull(moved)
        assertEquals(listOf(first, keep), moved.first { it.id == "local-source" }.songs)
        assertEquals(listOf(targetSong, second), moved.first { it.id == "local-target" }.songs)
    }

    @Test
    fun localMoveRefusesAChangedSourceOrTheSameDestination() {
        val selected = song("video-one", "Track")
        val source = assertNotNull(
            createDesktopPlaylistDragSource(
                DesktopPlaylistDragSourceKind.LOCAL,
                "local-source",
                "Source",
                listOf(selected),
                listOf(selected),
                selected,
                0,
            ),
        )
        val changed = listOf(
            DesktopPlaylist(id = "local-source", title = "Source", songs = listOf(song("other-video", "Changed"))),
            DesktopPlaylist(id = "local-target", title = "Target"),
        )
        val unchanged = listOf(
            DesktopPlaylist(id = "local-source", title = "Source", songs = listOf(selected)),
            DesktopPlaylist(id = "local-target", title = "Target"),
        )

        assertNull(moveLocalPlaylistDragEntries(changed, source, "local-target", listOf(selected)))
        assertNull(moveLocalPlaylistDragEntries(unchanged, source, "local-source", listOf(selected)))
        assertNull(moveLocalPlaylistDragEntries(unchanged, source, "missing-target", listOf(selected)))
    }
}
