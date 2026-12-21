package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopSidebarPlaylistActionsTest {
    @Test
    fun `remote playlist menu dispatches playback download share and export actions`() {
        val dispatched = mutableListOf<DesktopSidebarPlaylistAction>()
        val menu = desktopSidebarPlaylistMenuActions(remote = true, dispatch = dispatched::add)

        assertNull(menu.onFind)
        assertNotNull(menu.onShuffle)
        assertNotNull(menu.onPlayNext)
        assertNotNull(menu.onAddToQueue)
        assertNotNull(menu.onStartMix)
        assertNotNull(menu.onDownloadAll)
        assertNotNull(menu.onShare)
        assertNotNull(menu.onExportJson)
        assertNotNull(menu.onExportCsv)

        menu.onShuffle()
        menu.onPlayNext?.invoke()
        menu.onAddToQueue?.invoke()
        menu.onStartMix?.invoke()
        menu.onDownloadAll?.invoke()
        menu.onShare?.invoke()
        menu.onExportJson?.invoke()
        menu.onExportCsv?.invoke()

        assertEquals(
            listOf(
                DesktopSidebarPlaylistAction.SHUFFLE,
                DesktopSidebarPlaylistAction.PLAY_NEXT,
                DesktopSidebarPlaylistAction.ADD_TO_QUEUE,
                DesktopSidebarPlaylistAction.START_MIX,
                DesktopSidebarPlaylistAction.DOWNLOAD_ALL,
                DesktopSidebarPlaylistAction.SHARE,
                DesktopSidebarPlaylistAction.EXPORT_JSON,
                DesktopSidebarPlaylistAction.EXPORT_CSV,
            ),
            dispatched,
        )
    }

    @Test
    fun `local playlist menu omits remote download and share actions`() {
        val menu = desktopSidebarPlaylistMenuActions(
            remote = false,
            canStartMix = false,
            onRemovePlaylistDownload = {},
        ) {}

        assertNull(menu.onDownloadAll)
        assertNull(menu.onShare)
        assertNull(menu.onFind)
        assertNotNull(menu.onShuffle)
        assertNotNull(menu.onPlayNext)
        assertNotNull(menu.onAddToQueue)
        assertNull(menu.onStartMix)
        assertNull(menu.onRemovePlaylistDownload)
        assertNotNull(menu.onExportJson)
        assertNotNull(menu.onExportCsv)
    }
    @Test
    fun `local playlist exposes start mix when it has a YouTube seed`() {
        val menu = desktopSidebarPlaylistMenuActions(remote = false, canStartMix = true) {}

        assertNotNull(menu.onStartMix)
    }

    @Test
    fun `remote playlist menu carries download state and removal action`() {
        val progress = DesktopPlaylistDownloadProgress(total = 4, done = 2, active = 1)
        var removed = false
        val menu = desktopSidebarPlaylistMenuActions(
            remote = true,
            playlistProgress = progress,
            playlistStale = true,
            onRemovePlaylistDownload = { removed = true },
        ) {}

        assertEquals(progress, menu.playlistProgress)
        assertTrue(menu.playlistStale)
        menu.onRemovePlaylistDownload?.invoke()
        assertTrue(removed)
    }
}
