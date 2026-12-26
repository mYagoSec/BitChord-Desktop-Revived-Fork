package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopPlaylistOrganizationTest {
    private val remoteA = DesktopPlaylistOrganizationIdentity.Remote("account-a", "VLshared")
    private val remoteB = DesktopPlaylistOrganizationIdentity.Remote("account-b", "VLshared")
    private val local = DesktopPlaylistOrganizationIdentity.Local("local-one")

    @Test
    fun `organization round trips with account-safe playlist identities and folder state`() {
        val original = DesktopPlaylistOrganization(
            folders = listOf(
                DesktopPlaylistFolder(
                    id = "folder-one",
                    name = "Favorites",
                    colorArgb = 0xFFDC4C64L,
                    collapsed = true,
                    members = listOf(remoteA, local),
                ),
            ),
            unfiledOrder = listOf(remoteB),
            folderOrder = listOf("folder-one"),
        )

        assertEquals(original, DesktopPlaylistOrganizationStore.decode(DesktopPlaylistOrganizationStore.encode(original)))
    }

    @Test
    fun `same remote browse id stays isolated between accounts`() {
        val value = DesktopPlaylistOrganizationStore.createFolder(
            DesktopPlaylistOrganization(), "folder-one", "A",
        )
        val withA = DesktopPlaylistOrganizationStore.movePlaylist(value, remoteA, "folder-one")
        val withB = DesktopPlaylistOrganizationStore.movePlaylist(withA, remoteB, null)

        assertEquals("folder-one", DesktopPlaylistOrganizationStore.folderFor(withB, remoteA))
        assertNull(DesktopPlaylistOrganizationStore.folderFor(withB, remoteB))
        assertEquals(listOf(remoteB), withB.unfiledOrder)
    }

    @Test
    fun `folder order is manually reorderable and survives serialization`() {
        val first = DesktopPlaylistOrganizationStore.createFolder(
            DesktopPlaylistOrganization(),
            "first",
            "First",
        )
        val both = DesktopPlaylistOrganizationStore.createFolder(
            first,
            "second",
            "Second",
        )
        val reordered = DesktopPlaylistOrganizationStore.moveFolderBefore(both, "second", "first")
        val decoded = DesktopPlaylistOrganizationStore.decode(DesktopPlaylistOrganizationStore.encode(reordered))

        assertEquals(listOf("second", "first"), DesktopPlaylistOrganizationStore.orderedFolders(decoded).map { it.id })
    }

    @Test
    fun `moving a playlist between folders never duplicates its membership`() {
        val initial = DesktopPlaylistOrganization(
            folders = listOf(
                DesktopPlaylistFolder("one", "One", members = listOf(remoteA, local)),
                DesktopPlaylistFolder("two", "Two"),
            ),
        )

        val moved = DesktopPlaylistOrganizationStore.movePlaylist(initial, remoteA, "two")

        assertEquals(listOf(local), moved.folders[0].members)
        assertEquals(listOf(remoteA), moved.folders[1].members)
        assertEquals(1, moved.folders.sumOf { folder -> folder.members.count { it == remoteA } })
        assertEquals(1, moved.folders.sumOf { folder -> folder.members.count { it == local } })
    }

    @Test
    fun `moving out of a deleted folder preserves all playlist identities`() {
        val initial = DesktopPlaylistOrganization(
            folders = listOf(DesktopPlaylistFolder("one", "One", members = listOf(remoteA, local))),
        )

        val deleted = DesktopPlaylistOrganizationStore.deleteFolder(initial, "one")

        assertTrue(deleted.folders.isEmpty())
        assertEquals(listOf(remoteA, local), deleted.unfiledOrder)
    }

    @Test
    fun `missing remote memberships are retained for later account recovery`() {
        val initial = DesktopPlaylistOrganization(
            folders = listOf(DesktopPlaylistFolder("one", "One", members = listOf(remoteA))),
        )
        val normalized = DesktopPlaylistOrganizationStore.normalize(initial)
        val visible = DesktopPlaylistOrganizationStore.orderedFolderMembers(
            normalized.folders.single(),
            mapOf(local to "Local"),
        )

        assertEquals(listOf(remoteA), normalized.folders.single().members)
        assertEquals(emptyList(), visible)
    }

    @Test
    fun `folder member order is preserved and new records do not replace saved members`() {
        val third = DesktopPlaylistOrganizationIdentity.Local("local-three")
        val folder = DesktopPlaylistFolder("one", "One", members = listOf(remoteA, local))
        val ordered = DesktopPlaylistOrganizationStore.orderedFolderMembers(
            folder,
            mapOf(remoteA to "A", local to "B", third to "C"),
        )

        assertEquals(listOf(remoteA, local), ordered)
        assertNotEquals(listOf(local, remoteA), ordered)
    }

    @Test
    fun `provider order is the default and title sorting is explicit`() {
        val available = linkedMapOf(
            remoteB to "Zulu",
            local to "Bravo",
            remoteA to "Alpha",
        )

        assertEquals(
            listOf(remoteB, local, remoteA),
            DesktopPlaylistOrganizationStore.orderedUnfiled(DesktopPlaylistOrganization(), available),
        )
        assertEquals(
            listOf(remoteA, local, remoteB),
            DesktopPlaylistOrganizationStore.orderedUnfiled(
                DesktopPlaylistOrganization(unfiledSortMode = DesktopPlaylistSidebarSortMode.TITLE_ASC),
                available,
            ),
        )
        assertEquals(
            listOf(remoteB, local, remoteA),
            DesktopPlaylistOrganizationStore.orderedUnfiled(
                DesktopPlaylistOrganization(unfiledSortMode = DesktopPlaylistSidebarSortMode.TITLE_DESC),
                available,
            ),
        )
    }

    @Test
    fun `manual ordering retains saved entries and appends new playlists in provider order`() {
        val state = DesktopPlaylistOrganization(
            unfiledOrder = listOf(remoteB, remoteA),
            unfiledSortMode = DesktopPlaylistSidebarSortMode.MANUAL,
        )
        val available = linkedMapOf(
            remoteB to "Zulu",
            local to "Bravo",
            remoteA to "Alpha",
        )

        assertEquals(
            listOf(remoteB, remoteA, local),
            DesktopPlaylistOrganizationStore.orderedUnfiled(state, available),
        )
        val decoded = DesktopPlaylistOrganizationStore.decode(DesktopPlaylistOrganizationStore.encode(state))
        assertEquals(DesktopPlaylistSidebarSortMode.MANUAL, decoded.unfiledSortMode)
    }

    @Test
    fun `folder expansion state persists without changing folder membership`() {
        val folder = DesktopPlaylistFolder("one", "One", members = listOf(remoteA, local), collapsed = true)
        val expanded = DesktopPlaylistOrganizationStore.setFolderCollapsed(
            DesktopPlaylistOrganization(folders = listOf(folder)),
            "one",
            collapsed = false,
        )
        val decoded = DesktopPlaylistOrganizationStore.decode(DesktopPlaylistOrganizationStore.encode(expanded))

        assertEquals(false, decoded.folders.single().collapsed)
        assertEquals(listOf(remoteA, local), decoded.folders.single().members)
    }

    @Test
    fun `dragging a newly discovered playlist before another persists both positions`() {
        val moved = DesktopPlaylistOrganizationStore.movePlaylist(
            DesktopPlaylistOrganization(unfiledSortMode = DesktopPlaylistSidebarSortMode.MANUAL),
            remoteA,
            folderId = null,
            insertBefore = remoteB,
        )

        assertEquals(listOf(remoteA, remoteB), moved.unfiledOrder)
        assertEquals(
            listOf(remoteA, remoteB),
            DesktopPlaylistOrganizationStore.orderedUnfiled(
                moved,
                mapOf(remoteA to "Alpha", remoteB to "Zulu"),
            ),
        )
    }

    @Test
    fun `unfiled reorder accepts playlists that were not previously in saved order`() {
        val moved = DesktopPlaylistOrganizationStore.moveUnfiledBefore(
            DesktopPlaylistOrganization(),
            remoteA,
            remoteB,
        )

        assertEquals(listOf(remoteA, remoteB), moved.unfiledOrder)
    }

    @Test
    fun `normalization collapses duplicates but does not discard unknown remote references`() {
        val normalized = DesktopPlaylistOrganizationStore.normalize(
            DesktopPlaylistOrganization(
                folders = listOf(
                    DesktopPlaylistFolder("one", "One", members = listOf(remoteA, remoteA)),
                    DesktopPlaylistFolder("two", "Two", members = listOf(remoteA, remoteB)),
                ),
                unfiledOrder = listOf(remoteA, local),
            ),
        )

        assertEquals(listOf(remoteA), normalized.folders[0].members)
        assertEquals(listOf(remoteB), normalized.folders[1].members)
        assertEquals(listOf(local), normalized.unfiledOrder)
    }
    @Test
    fun `folder statistics sum known track counts and identify the largest playlist`() {
        val first = DesktopPlaylistFolderPageEntry(
            DesktopPlaylistOrganizationIdentity.Local("first"),
            "Short set",
            "4 songs",
            null,
            4,
        )
        val second = DesktopPlaylistFolderPageEntry(
            DesktopPlaylistOrganizationIdentity.Local("second"),
            "Long set",
            "12 videos",
            null,
            12,
        )
        val unknown = DesktopPlaylistFolderPageEntry(
            DesktopPlaylistOrganizationIdentity.Local("unknown"),
            "Unknown set",
            "Playlist",
            null,
        )

        val statistics = buildDesktopPlaylistFolderStatistics(listOf(first, second, unknown))

        assertEquals(3, statistics.playlistCount)
        assertEquals(2, statistics.playlistsWithKnownCount)
        assertEquals(16, statistics.tracksWithKnownCount)
        assertEquals("Long set", statistics.largestPlaylistTitle)
        assertEquals(12, statistics.largestPlaylistTrackCount)
    }

    @Test
    fun `folder page parses song video and track counts from provider subtitles`() {
        assertEquals(4, parseDesktopPlaylistEntryTrackCount("4 songs"))
        assertEquals(1200, parseDesktopPlaylistEntryTrackCount("1,200 videos"))
        assertEquals(13, parseDesktopPlaylistEntryTrackCount("Playlist · 13 tracks"))
        assertEquals(null, parseDesktopPlaylistEntryTrackCount("Playlist by creator"))
    }

}
