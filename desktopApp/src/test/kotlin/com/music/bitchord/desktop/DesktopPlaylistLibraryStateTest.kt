package com.music.bitchord.desktop

import com.music.bitchord.data.model.LibraryState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopPlaylistLibraryStateTest {
    @Test
    fun explicitPageStateIsUsedWhileTheActiveLibraryIsStillLoading() {
        val pageState = LibraryState(playlistId = "VLplaylist", saved = true)

        assertEquals(
            pageState,
            resolveDesktopPlaylistLibraryState(
                pageState = pageState,
                playlistId = "VLplaylist",
                publicPlaylist = true,
                accountLibraryContainsPlaylist = null,
            ),
        )
    }

    @Test
    fun loadedActiveLibraryMembershipOverridesAnOmittedPageState() {
        assertEquals(
            LibraryState(playlistId = "VLplaylist", saved = true),
            resolveDesktopPlaylistLibraryState(
                pageState = null,
                playlistId = "VLplaylist",
                publicPlaylist = true,
                accountLibraryContainsPlaylist = true,
            ),
        )
        assertEquals(
            LibraryState(playlistId = "VLplaylist", saved = false),
            resolveDesktopPlaylistLibraryState(
                pageState = null,
                playlistId = "VLplaylist",
                publicPlaylist = true,
                accountLibraryContainsPlaylist = false,
            ),
        )
    }

    @Test
    fun loadedActiveLibraryMembershipOverridesAStalePageBookmarkValue() {
        assertEquals(
            LibraryState(playlistId = "VLplaylist", saved = true),
            resolveDesktopPlaylistLibraryState(
                pageState = LibraryState(playlistId = "VLplaylist", saved = false),
                playlistId = "VLplaylist",
                publicPlaylist = true,
                accountLibraryContainsPlaylist = true,
            ),
        )
        assertEquals(
            LibraryState(playlistId = "VLplaylist", saved = false),
            resolveDesktopPlaylistLibraryState(
                pageState = LibraryState(playlistId = "VLplaylist", saved = true),
                playlistId = "VLplaylist",
                publicPlaylist = true,
                accountLibraryContainsPlaylist = false,
            ),
        )
    }

    @Test
    fun publicPlaylistWithoutEitherSourceStillExposesAnUnsavedAction() {
        assertEquals(
            LibraryState(playlistId = "VLplaylist", saved = false),
            resolveDesktopPlaylistLibraryState(
                pageState = null,
                playlistId = "VLplaylist",
                publicPlaylist = true,
                accountLibraryContainsPlaylist = null,
            ),
        )
    }

    @Test
    fun ownedPlaylistsDoNotGainAFabricatedLibraryAction() {
        assertNull(
            resolveDesktopPlaylistLibraryState(
                pageState = null,
                playlistId = "VLplaylist",
                publicPlaylist = false,
                accountLibraryContainsPlaylist = true,
            ),
        )
    }

    @Test
    fun emptyPlaylistIdentityDoesNotCreateAAction() {
        assertNull(
            resolveDesktopPlaylistLibraryState(
                pageState = null,
                playlistId = "",
                publicPlaylist = true,
                accountLibraryContainsPlaylist = true,
            ),
        )
    }
}
