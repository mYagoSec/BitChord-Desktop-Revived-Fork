package com.music.bitchord.desktop

import java.awt.datatransfer.StringSelection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopPlaylistOrganizationDragRegistryTest {
    private fun item() = DesktopPlaylistOrganizationDragItem.Playlist(
        DesktopPlaylistOrganizationIdentity.Remote("account-private", "VLprivate-playlist"),
    )

    @Test
    fun `registered payload contains only an opaque token and is consumed once`() {
        val expected = item()
        val payload = DesktopPlaylistOrganizationDragRegistry.register(expected)
        val transferable = StringSelection(payload)

        assertTrue(payload.startsWith("BITCHORD_CUSTOM_PLAYLIST_ORG:"))
        assertFalse(payload.contains("account-private"))
        assertFalse(payload.contains("VLprivate-playlist"))
        assertTrue(DesktopPlaylistOrganizationDragRegistry.accepts(transferable))
        assertEquals(expected, DesktopPlaylistOrganizationDragRegistry.take(transferable))
        assertFalse(DesktopPlaylistOrganizationDragRegistry.accepts(transferable))
        assertNull(DesktopPlaylistOrganizationDragRegistry.take(transferable))
    }

    @Test
    fun `drag activity remains true until the registered organization payload is consumed or discarded`() {
        val previousActivity = DesktopPlaylistOrganizationDragRegistry.isDragging
        val droppedPayload = DesktopPlaylistOrganizationDragRegistry.register(item())
        assertTrue(DesktopPlaylistOrganizationDragRegistry.isDragging)
        assertNotNull(DesktopPlaylistOrganizationDragRegistry.take(StringSelection(droppedPayload)))
        assertEquals(previousActivity, DesktopPlaylistOrganizationDragRegistry.isDragging)

        val cancelledPayload = DesktopPlaylistOrganizationDragRegistry.register(item())
        assertTrue(DesktopPlaylistOrganizationDragRegistry.isDragging)
        DesktopPlaylistOrganizationDragRegistry.discard(cancelledPayload)
        assertEquals(previousActivity, DesktopPlaylistOrganizationDragRegistry.isDragging)
    }

    @Test
    fun `an abandoned drag token is discarded and cannot be dropped later`() {
        val payload = DesktopPlaylistOrganizationDragRegistry.register(item())
        val transferable = StringSelection(payload)

        assertTrue(DesktopPlaylistOrganizationDragRegistry.accepts(transferable))
        DesktopPlaylistOrganizationDragRegistry.discard(payload)

        assertFalse(DesktopPlaylistOrganizationDragRegistry.accepts(transferable))
        assertNull(DesktopPlaylistOrganizationDragRegistry.take(transferable))
    }
}
