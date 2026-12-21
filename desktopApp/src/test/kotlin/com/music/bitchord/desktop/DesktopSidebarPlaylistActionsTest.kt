package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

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
        val menu = desktopSidebarPlaylistMenuActions(remote = false) {}

        assertNull(menu.onDownloadAll)
        assertNull(menu.onShare)
        assertNull(menu.onFind)
        assertNotNull(menu.onShuffle)
        assertNotNull(menu.onPlayNext)
        assertNotNull(menu.onAddToQueue)
        assertNotNull(menu.onStartMix)
        assertNotNull(menu.onExportJson)
        assertNotNull(menu.onExportCsv)
    }
}
