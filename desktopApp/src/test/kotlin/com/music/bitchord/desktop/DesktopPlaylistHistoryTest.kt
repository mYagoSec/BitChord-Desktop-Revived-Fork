package com.music.bitchord.desktop

import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
}
