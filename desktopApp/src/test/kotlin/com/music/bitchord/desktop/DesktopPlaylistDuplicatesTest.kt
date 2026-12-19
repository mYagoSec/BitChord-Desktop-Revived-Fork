package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopPlaylistDuplicatesTest {
    private fun song(id: String, entry: String?, title: String = "Track", artist: String = "Artist") = Song(
        videoId = id,
        title = title,
        artist = artist,
        thumbnailUrl = null,
        setVideoId = entry,
    )

    @Test
    fun findsExactRepeatedTrackIdsInOriginalPlaylistOrder() {
        val songs = listOf(
            song("video-one", "entry-1", "First"),
            song("video-two", "entry-2", "Second"),
            song("video-one", "entry-3", "First"),
            song("video-three", "entry-4", "Third"),
            song("video-two", "entry-5", "Second"),
        )

        val groups = findPlaylistDuplicateGroups(songs)

        assertEquals(listOf("video-one", "video-two"), groups.map { it.videoId })
        assertEquals(listOf(1, 3), groups[0].entries.map { it.position })
        assertEquals(listOf(2, 5), groups[1].entries.map { it.position })
    }

    @Test
    fun doesNotGroupDifferentTrackIdsWhenTitleAndArtistMatch() {
        val songs = listOf(
            song("video-original", "entry-1", "Same title", "Same artist"),
            song("video-live", "entry-2", "Same title", "Same artist"),
        )

        assertEquals(emptyList<DesktopPlaylistDuplicateGroup>(), findPlaylistDuplicateGroups(songs))
    }

    @Test
    fun keepsDuplicateOccurrencesSeparatelyAddressableByEntryId() {
        val songs = listOf(
            song("video-one", "entry-first"),
            song("video-one", "entry-second"),
        )

        val group = findPlaylistDuplicateGroups(songs).single()

        assertEquals(listOf("entry-first", "entry-second"), group.entries.map { it.entryId })
    }

    @Test
    fun locksEntriesWithoutUniqueSetVideoId() {
        val songs = listOf(
            song("video-one", "reused-entry"),
            song("video-one", "reused-entry"),
            song("video-one", null),
        )

        val group = findPlaylistDuplicateGroups(songs).single()

        group.entries.forEach { assertNull(it.entryId) }
    }

    @Test
    fun ignoresBlankVideoIds() {
        val songs = listOf(song("", "entry-1"), song("", "entry-2"))

        assertEquals(emptyList<DesktopPlaylistDuplicateGroup>(), findPlaylistDuplicateGroups(songs))
    }
}
