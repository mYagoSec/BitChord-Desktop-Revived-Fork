package com.music.bitchord.desktop

import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopPlaylistHistoryTest {
    private val folder = Files.createTempDirectory("bitchord-playlist-history")
    private val file = folder.resolve("playlist-history.json")
    private val store = DesktopPlaylistHistoryStore(file)

    @AfterTest
    fun tearDown() {
        Files.deleteIfExists(file)
        Files.deleteIfExists(folder)
    }

    @Test
    fun renameHistorySurvivesStoreRecreationAndCanBeRemovedIndividually() {
        store.recordRename("playlist-one", "After", "Before", "After").getOrThrow()

        val reloaded = DesktopPlaylistHistoryStore(file)
        val entry = reloaded.entries("playlist-one").single()
        assertEquals(DesktopPlaylistHistoryAction.RENAME, entry.action)
        assertEquals("Before", entry.beforeTitle)
        assertEquals("After", entry.afterTitle)

        reloaded.markUndone("playlist-one", entry.id).getOrThrow()
        assertTrue(reloaded.entries("playlist-one").single().undoneAtEpochMs != null)
        reloaded.remove("playlist-one", entry.id).getOrThrow()
        assertTrue(reloaded.entries("playlist-one").isEmpty())
    }

    @Test
    fun historyRecordReturnsTheExactPersistedEntryForImmediateUndoFeedback() {
        val entry = assertNotNull(
            store.recordRename("playlist-one", "Mix", "Before", "After").getOrThrow(),
        )

        assertEquals(DesktopPlaylistHistoryAction.RENAME, entry.action)
        assertEquals("Renamed “Mix”", entry.undoNoticeMessage())
        assertEquals(entry, store.entries("playlist-one").single())
    }

    @Test
    fun noOpHistoryChangesDoNotCreateUndoNotices() {
        assertNull(store.recordRename("playlist-one", "Mix", "Same", "Same").getOrThrow())
        assertNull(store.recordReorder("playlist-one", "Mix", listOf("a"), listOf("a")).getOrThrow())
        assertTrue(store.entries("playlist-one").isEmpty())
    }

    @Test
    fun undoNoticeMessagesDescribeEachPlaylistChange() {
        val rename = DesktopPlaylistHistoryEntry(
            id = "rename",
            playlistId = "playlist-one",
            playlistTitle = "Mix",
            action = DesktopPlaylistHistoryAction.RENAME,
            createdAtEpochMs = 1L,
            beforeTitle = "Old",
            afterTitle = "Mix",
        )
        val reorder = DesktopPlaylistHistoryEntry(
            id = "reorder",
            playlistId = "playlist-one",
            playlistTitle = "Mix",
            action = DesktopPlaylistHistoryAction.REORDER,
            createdAtEpochMs = 2L,
            afterOrder = listOf("a", "b", "c"),
        )
        val add = DesktopPlaylistHistoryEntry(
            id = "add",
            playlistId = "playlist-one",
            playlistTitle = "Mix",
            action = DesktopPlaylistHistoryAction.ADD,
            createdAtEpochMs = 3L,
            tracks = listOf(DesktopPlaylistHistoryTrack("a", "video-a")),
        )
        val remove = DesktopPlaylistHistoryEntry(
            id = "remove",
            playlistId = "playlist-one",
            playlistTitle = "Mix",
            action = DesktopPlaylistHistoryAction.REMOVE,
            createdAtEpochMs = 4L,
            tracks = listOf(
                DesktopPlaylistHistoryTrack("a", "video-a"),
                DesktopPlaylistHistoryTrack("b", "video-b"),
            ),
        )

        assertEquals("Renamed “Mix”", rename.undoNoticeMessage())
        assertEquals("Reordered 3 tracks in “Mix”", reorder.undoNoticeMessage())
        assertEquals("Added 1 track to “Mix”", add.undoNoticeMessage())
        assertEquals("Removed 2 tracks from “Mix”", remove.undoNoticeMessage())
    }

    @Test
    fun reorderHistoryPreservesExactEntryOrderForRepeatedTracks() {
        val before = listOf("entry-a", "entry-b", "entry-c")
        val after = listOf("entry-b", "entry-a", "entry-c")
        store.recordReorder("playlist-one", "Mix", before, after).getOrThrow()

        val entry = DesktopPlaylistHistoryStore(file).entries("playlist-one").single()
        assertEquals(before, entry.beforeOrder)
        assertEquals(after, entry.afterOrder)
        assertTrue(canUndoPlaylistHistoryOrder(after, entry.afterOrder))
        assertFalse(canUndoPlaylistHistoryOrder(before, entry.afterOrder))
        assertFalse(canUndoPlaylistHistoryOrder(listOf("entry-b", "entry-a", "entry-c", "entry-extra"), entry.afterOrder))
    }

    @Test
    fun onePlaylistCannotDeleteAnotherPlaylistsHistory() {
        store.recordRename("playlist-one", "One", "Before", "After").getOrThrow()
        store.recordRename("playlist-two", "Two", "Old", "New").getOrThrow()

        val first = store.entries("playlist-one").single()
        store.remove("playlist-one", first.id).getOrThrow()

        assertTrue(store.entries("playlist-one").isEmpty())
        assertEquals(1, store.entries("playlist-two").size)
    }

    @Test
    fun addHistoryKeepsRepeatedTrackOccurrencesAsSeparateEntries() {
        val tracks = listOf(
            DesktopPlaylistHistoryTrack("entry-one", "same-video", "Song", "Artist"),
            DesktopPlaylistHistoryTrack("entry-two", "same-video", "Song", "Artist"),
        )
        store.recordAdded(
            playlistId = "playlist-one",
            playlistTitle = "Mix",
            tracks = tracks,
            beforeOrder = listOf("existing"),
            afterOrder = listOf("existing", "entry-one", "entry-two"),
        ).getOrThrow()

        val entry = DesktopPlaylistHistoryStore(file).entries("playlist-one").single()
        assertEquals(DesktopPlaylistHistoryAction.ADD, entry.action)
        assertEquals(listOf("entry-one", "entry-two"), entry.tracks.map { it.entryId })
        assertEquals(listOf("same-video", "same-video"), entry.tracks.map { it.videoId })
    }

    @Test
    fun removeHistoryCanRestoreDuplicateTracksUsingNewEntryIds() {
        val removed = listOf(
            DesktopPlaylistHistoryTrack("removed-one", "same-video", "Song", "Artist"),
            DesktopPlaylistHistoryTrack("removed-two", "same-video", "Song", "Artist"),
        )
        store.recordRemoved(
            playlistId = "playlist-one",
            playlistTitle = "Mix",
            tracks = removed,
            beforeOrder = listOf("first", "removed-one", "removed-two", "last"),
            afterOrder = listOf("first", "last"),
        ).getOrThrow()

        val entry = DesktopPlaylistHistoryStore(file).entries("playlist-one").single()
        val currentAfterReadd = listOf(
            DesktopPlaylistHistoryTrack("first", "first-video"),
            DesktopPlaylistHistoryTrack("last", "last-video"),
            DesktopPlaylistHistoryTrack("new-one", "same-video"),
            DesktopPlaylistHistoryTrack("new-two", "same-video"),
        )
        assertEquals(
            listOf("first", "new-one", "new-two", "last"),
            restoredOrderAfterReadding(entry, currentAfterReadd),
        )
    }

    @Test
    fun removeUndoRefusesAnIncompleteOrExternallyReorderedPlaylist() {
        val entry = DesktopPlaylistHistoryEntry(
            id = "history",
            playlistId = "playlist-one",
            playlistTitle = "Mix",
            action = DesktopPlaylistHistoryAction.REMOVE,
            createdAtEpochMs = 1L,
            beforeOrder = listOf("first", "removed", "last"),
            afterOrder = listOf("first", "last"),
            tracks = listOf(DesktopPlaylistHistoryTrack("removed", "removed-video")),
        )
        assertEquals(
            null,
            restoredOrderAfterReadding(
                entry,
                listOf(
                    DesktopPlaylistHistoryTrack("last", "last-video"),
                    DesktopPlaylistHistoryTrack("first", "first-video"),
                    DesktopPlaylistHistoryTrack("new", "removed-video"),
                ),
            ),
        )
        assertEquals(
            null,
            restoredOrderAfterReadding(
                entry,
                listOf(
                    DesktopPlaylistHistoryTrack("first", "first-video"),
                    DesktopPlaylistHistoryTrack("last", "last-video"),
                ),
            ),
        )
    }

    @Test
    fun replacementHistoryPersistsBothTracksAndShowsAnUndoNotice() {
        val entry = assertNotNull(
            store.recordReplaced(
                playlistId = "playlist-one",
                playlistTitle = "Mix",
                beforeOrder = listOf("a", "old", "b"),
                afterOrder = listOf("a", "new", "b"),
                replacedTrack = DesktopPlaylistHistoryTrack("old", "unavailable", "Old song", "Artist"),
                replacementTrack = DesktopPlaylistHistoryTrack("new", "replacement", "New song", "Artist"),
            ).getOrThrow(),
        )

        assertEquals(DesktopPlaylistHistoryAction.REPLACE, entry.action)
        assertEquals("Replaced “Old song” with “New song” in “Mix”", entry.undoNoticeMessage())
        assertEquals(entry, DesktopPlaylistHistoryStore(file).entries("playlist-one").single())
        store.markUndone("playlist-one", entry.id).getOrThrow()
        assertNotNull(DesktopPlaylistHistoryStore(file).entries("playlist-one").single().undoneAtEpochMs)
    }

    @Test
    fun replacementHistoryRejectsAnOrderThatDidNotReplaceOneEntryInPlace() {
        assertTrue(
            store.recordReplaced(
                playlistId = "playlist-one",
                playlistTitle = "Mix",
                beforeOrder = listOf("a", "old", "b"),
                afterOrder = listOf("a", "b", "new"),
                replacedTrack = DesktopPlaylistHistoryTrack("old", "unavailable"),
                replacementTrack = DesktopPlaylistHistoryTrack("new", "replacement"),
            ).isFailure,
        )
        assertTrue(store.entries("playlist-one").isEmpty())
    }

    @Test
    fun moveHistoryIsVisibleFromBothPlaylistEndpointsAndSurvivesReload() {
        val move = DesktopPlaylistHistoryMove(
            sourceKind = DesktopPlaylistHistoryEndpointKind.LOCAL,
            sourcePlaylistId = "local-source",
            sourcePlaylistTitle = "Local Source",
            destinationKind = DesktopPlaylistHistoryEndpointKind.ACCOUNT,
            destinationPlaylistId = "account-target",
            destinationPlaylistTitle = "Account Target",
            sourceBeforeSnapshot = "source-before",
            sourceAfterSnapshot = "source-after",
            destinationBeforeOrder = listOf("existing"),
            destinationAfterOrder = listOf("existing", "new-entry"),
            destinationTracks = listOf(DesktopPlaylistHistoryTrack("new-entry", "video")),
        )
        val movedTracks = listOf(DesktopPlaylistHistoryTrack("0", "video", "Track", "Artist"))

        val entry = assertNotNull(store.recordMove(move, movedTracks).getOrThrow())
        val reloaded = DesktopPlaylistHistoryStore(file)

        assertEquals(DesktopPlaylistHistoryAction.MOVE, entry.action)
        assertEquals("Moved 1 track from “Local Source” to “Account Target”", entry.undoNoticeMessage())
        assertEquals(entry, reloaded.entries("local-source").single())
        assertEquals(entry, reloaded.entries("account-target").single())

        reloaded.markUndone("account-target", entry.id).getOrThrow()
        assertNotNull(reloaded.entries("local-source").single().undoneAtEpochMs)
        reloaded.remove("local-source", entry.id).getOrThrow()
        assertTrue(reloaded.entries("account-target").isEmpty())
    }

    @Test
    fun moveHistoryRejectsAIncompleteEndpointSnapshot() {
        val invalid = DesktopPlaylistHistoryMove(
            sourceKind = DesktopPlaylistHistoryEndpointKind.LOCAL,
            sourcePlaylistId = "local-source",
            sourcePlaylistTitle = "Source",
            destinationKind = DesktopPlaylistHistoryEndpointKind.LOCAL,
            destinationPlaylistId = "local-destination",
            destinationPlaylistTitle = "Destination",
            sourceBeforeSnapshot = "source-before",
            sourceAfterSnapshot = "source-after",
            destinationBeforeSnapshot = "destination-before",
            destinationAfterSnapshot = null,
        )
        assertTrue(store.recordMove(invalid, listOf(DesktopPlaylistHistoryTrack("0", "video"))).isFailure)
        assertTrue(store.entries("local-source").isEmpty())
    }

    @Test
    fun addHistorySupportsStartingFromAnEmptyPlaylist() {
        store.recordAdded(
            playlistId = "empty-add",
            playlistTitle = "Empty",
            tracks = listOf(DesktopPlaylistHistoryTrack("new-entry", "video")),
            beforeOrder = emptyList(),
            afterOrder = listOf("new-entry"),
        ).getOrThrow()

        val entry = DesktopPlaylistHistoryStore(file).entries("empty-add").single()
        assertTrue(entry.beforeOrder.isEmpty())
        assertEquals(listOf("new-entry"), entry.afterOrder)
    }

    @Test
    fun removeHistorySupportsRemovingEveryTrack() {
        store.recordRemoved(
            playlistId = "empty-remove",
            playlistTitle = "One track",
            tracks = listOf(DesktopPlaylistHistoryTrack("only-entry", "video")),
            beforeOrder = listOf("only-entry"),
            afterOrder = emptyList(),
        ).getOrThrow()

        val entry = DesktopPlaylistHistoryStore(file).entries("empty-remove").single()
        assertEquals(listOf("only-entry"), entry.beforeOrder)
        assertTrue(entry.afterOrder.isEmpty())
        assertEquals(
            listOf("restored-entry"),
            restoredOrderAfterReadding(
                entry,
                listOf(DesktopPlaylistHistoryTrack("restored-entry", "video")),
            ),
        )
    }
}
