package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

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

    @Test
    fun lookupChecksOnlyTheChosenDestinationOnceAndPreservesItsBeforeSnapshot() = runBlocking {
        val selected = listOf(song("video-a", "Track A"), song("video-b", "Track B"))
        val before = listOf(
            song("video-a", "Track A", "existing-entry-a"),
            song("video-c", "Track C", "existing-entry-c"),
        )
        val requested = mutableListOf<String>()
        val result = lookupPlaylistMembershipForAdd(
            browseId = "VLchosen-playlist",
            selectedSongs = selected,
            fetchEntries = { browseId ->
                requested += browseId
                Result.success(before)
            },
        )

        val snapshot = result.getOrThrow()
        assertEquals(listOf("VLchosen-playlist"), requested)
        assertEquals(before, snapshot.entries)
        assertEquals(setOf("video-a", "video-c"), snapshot.existingVideoIds)
        assertEquals(setOf("video-a"), snapshot.alreadyPresentVideoIds)
    }

    @Test
    fun membershipLookupFailureIsNotTreatedAsAnEmptyPlaylist() = runBlocking {
        val failure = IllegalStateException("network unavailable")
        var calls = 0
        val result = lookupPlaylistMembershipForAdd(
            browseId = "VLchosen-playlist",
            selectedSongs = listOf(song("video-a", "Track A")),
            fetchEntries = {
                calls++
                Result.failure(failure)
            },
        )

        assertEquals(1, calls)
        assertTrue(result.isFailure)
        assertEquals(failure, result.exceptionOrNull())
    }

}
