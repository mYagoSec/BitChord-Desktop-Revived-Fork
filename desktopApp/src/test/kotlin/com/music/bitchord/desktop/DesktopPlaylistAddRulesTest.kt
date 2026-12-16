package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopPlaylistAddRulesTest {
    private fun song(videoId: String, title: String, entryId: String? = null) = Song(
        videoId = videoId,
        title = title,
        artist = "Artist",
        thumbnailUrl = null,
        setVideoId = entryId,
    )

    @Test
    fun duplicateDetectionUsesVideoIdRatherThanTitleOrPlaylistEntryId() {
        val selected = listOf(
            song("video-a", "Same title", "selected-entry-a"),
            song("video-b", "Same title", "selected-entry-b"),
        )
        assertEquals(setOf("video-a"), findAlreadyPresentPlaylistVideoIds(selected, setOf("video-a")))
    }

    @Test
    fun addAllKeepsEverySelectedTrackIncludingIntentionalDuplicates() {
        val selected = listOf(
            song("video-a", "Track A"),
            song("video-a", "Track A again"),
            song("video-b", "Track B"),
        )
        val result = songsForPlaylistAdd(selected, setOf("video-a"), DesktopPlaylistDuplicateChoice.ADD_ALL)
        assertEquals(selected, result)
    }

    @Test
    fun addOnlyNewRemovesOnlyTracksAlreadyPresentInTheDestination() {
        val selected = listOf(
            song("video-a", "Track A", "occurrence-a"),
            song("video-b", "Track B", "occurrence-b"),
            song("video-c", "Track C", "occurrence-c"),
        )
        val result = songsForPlaylistAdd(
            selected,
            setOf("video-a", "video-c"),
            DesktopPlaylistDuplicateChoice.ADD_ONLY_NEW,
        )
        assertEquals(listOf("video-b"), result.map(Song::videoId))
        assertEquals("occurrence-b", result.single().setVideoId)
    }

    @Test
    fun emptyDestinationDoesNotReportAnyDuplicates() {
        val selected = listOf(song("video-a", "Track A"))
        assertTrue(findAlreadyPresentPlaylistVideoIds(selected, emptySet()).isEmpty())
    }
}
