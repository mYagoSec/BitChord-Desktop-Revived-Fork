package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopPlaylistReplacementTest {
    private fun song(
        videoId: String,
        entryId: String,
        title: String = videoId,
        available: Boolean = true,
    ) = Song(
        videoId = videoId,
        title = title,
        artist = "Artist",
        thumbnailUrl = null,
        setVideoId = entryId,
        isAvailable = available,
    )

    private fun replaceEntry() = DesktopPlaylistHistoryEntry(
        id = "replace",
        playlistId = "playlist",
        playlistTitle = "Mix",
        action = DesktopPlaylistHistoryAction.REPLACE,
        createdAtEpochMs = 1L,
        beforeOrder = listOf("a", "old", "b"),
        afterOrder = listOf("a", "new", "b"),
        tracks = listOf(DesktopPlaylistHistoryTrack("old", "unavailable", "Old song", "Artist")),
        replacementTrack = DesktopPlaylistHistoryTrack("new", "replacement", "New song", "Artist"),
    )

    @Test
    fun replacementKeepsNewTrackInTheOriginalPosition() {
        val old = song("unavailable", "old", "Old song", available = false)
        val before = listOf(song("a-video", "a"), old, song("b-video", "b"))
        val afterAdd = before + song("replacement", "new", "New song")

        val plan = planUnavailableTrackReplacement(
            beforeRows = before,
            afterAddRows = afterAdd,
            unavailableTrack = old,
            replacement = song("replacement", "", "New song"),
            addedEntryId = "new",
        )

        assertEquals(listOf("a", "new", "old", "b"), plan?.orderWithBothEntries)
        assertEquals(listOf("a", "new", "b"), plan?.finalOrder)
        assertEquals("old", plan?.oldEntryId)
        assertEquals("new", plan?.replacementEntryId)
    }

    @Test
    fun replacementRefusesUnexpectedPlaylistChanges() {
        val old = song("unavailable", "old", "Old song", available = false)
        val before = listOf(song("a-video", "a"), old)
        val candidate = song("replacement", "", "New song")

        assertNull(
            planUnavailableTrackReplacement(
                beforeRows = before,
                afterAddRows = listOf(before[0], song("external", "external"), song("replacement", "new")),
                unavailableTrack = old,
                replacement = candidate,
                addedEntryId = "new",
            ),
        )
        assertNull(
            planUnavailableTrackReplacement(
                beforeRows = before,
                afterAddRows = before + song("different-video", "new"),
                unavailableTrack = old,
                replacement = candidate,
                addedEntryId = "new",
            ),
        )
    }

    @Test
    fun replacementUndoIdentifiesAllRecoverablePhases() {
        val entry = replaceEntry()
        val after = listOf(
            song("a-video", "a"),
            song("replacement", "new", "New song"),
            song("b-video", "b"),
        )

        assertEquals(
            DesktopPlaylistReplacementUndoPhase.ADD_ORIGINAL,
            planUnavailableTrackReplacementUndo(entry, after)?.phase,
        )
        assertEquals(
            DesktopPlaylistReplacementUndoPhase.REORDER_BOTH,
            planUnavailableTrackReplacementUndo(
                entry,
                after + song("unavailable", "restored", "Old song", available = false),
            )?.phase,
        )
        assertEquals(
            DesktopPlaylistReplacementUndoPhase.REMOVE_REPLACEMENT,
            planUnavailableTrackReplacementUndo(
                entry,
                listOf(
                    song("a-video", "a"),
                    song("unavailable", "restored", "Old song", available = false),
                    song("replacement", "new", "New song"),
                    song("b-video", "b"),
                ),
            )?.phase,
        )
        assertEquals(
            DesktopPlaylistReplacementUndoPhase.ALREADY_RESTORED,
            planUnavailableTrackReplacementUndo(
                entry,
                listOf(
                    song("a-video", "a"),
                    song("unavailable", "restored", "Old song", available = false),
                    song("b-video", "b"),
                ),
            )?.phase,
        )
    }

    @Test
    fun replacementUndoRecognizesTheOriginalTrackAfterReorderingBothRows() {
        val entry = replaceEntry()
        val restoredRows = listOf(
            song("a-video", "a"),
            song("unavailable", "restored", "Old song", available = false),
            song("replacement", "new", "New song"),
            song("b-video", "b"),
        )

        val plan = planUnavailableTrackReplacementUndo(entry, restoredRows)
        assertEquals(DesktopPlaylistReplacementUndoPhase.REMOVE_REPLACEMENT, plan?.phase)
        assertEquals("restored", plan?.restoredOriginalEntryId)
        assertEquals(listOf("a", "restored", "new", "b"), plan?.orderWithBothEntries)
    }

    @Test
    fun replacementUndoRejectsUnrelatedChanges() {
        assertNull(
            planUnavailableTrackReplacementUndo(
                replaceEntry(),
                listOf(
                    song("external", "external"),
                    song("replacement", "new", "New song"),
                    song("b-video", "b"),
                ),
            ),
        )
    }
}
