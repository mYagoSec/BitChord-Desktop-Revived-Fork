package com.music.bitchord.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import com.music.bitchord.data.model.Song
import java.awt.datatransfer.StringSelection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopSongDragAndDropTest {
    @Test
    fun sidebarAutoScrollAcceptsBothSongAndPlaylistOrganizationDragPayloads() {
        val songPayload = DesktopSongDragRegistry.register(
            listOf(Song("auto-scroll-song", "Auto scroll", "BitChord", null)),
        )
        val organizationPayload = DesktopPlaylistOrganizationDragRegistry.register(
            DesktopPlaylistOrganizationDragItem.Playlist(
                DesktopPlaylistOrganizationIdentity.Remote("auto-scroll-account", "VLauto-scroll"),
            ),
        )
        try {
            assertTrue(desktopSidebarAcceptsDragForAutoScroll(StringSelection(songPayload)))
            assertTrue(desktopSidebarAcceptsDragForAutoScroll(StringSelection(organizationPayload)))
            assertFalse(desktopSidebarAcceptsDragForAutoScroll(StringSelection("foreign-payload")))
        } finally {
            DesktopSongDragRegistry.discard(songPayload)
            DesktopPlaylistOrganizationDragRegistry.discard(organizationPayload)
        }
    }

    @Test
    fun mapsPointerPositionProportionallyFromSourceRowToCompactPreview() {
        val mapped = desktopSongDragDecorationOffset(
            offset = Offset(500f, 30f),
            sourceSize = IntSize(1000, 60),
            decorationSize = Size(252f, 68f),
        )

        assertEquals(Offset(126f, 34f), mapped)
    }

    @Test
    fun clampsPointerOutsideSourceBoundsToPreviewEdges() {
        val rightBottom = desktopSongDragDecorationOffset(
            offset = Offset(1200f, 90f),
            sourceSize = IntSize(1000, 60),
            decorationSize = Size(252f, 68f),
        )
        val leftTop = desktopSongDragDecorationOffset(
            offset = Offset(-10f, -2f),
            sourceSize = IntSize(1000, 60),
            decorationSize = Size(252f, 68f),
        )

        assertEquals(Offset(252f, 68f), rightBottom)
        assertEquals(Offset.Zero, leftTop)
    }

    @Test
    fun invalidSourceOrPreviewDimensionsReturnZeroOffset() {
        assertEquals(
            Offset.Zero,
            desktopSongDragDecorationOffset(
                Offset(20f, 20f),
                IntSize.Zero,
                Size(252f, 68f),
            ),
        )
        assertEquals(
            Offset.Zero,
            desktopSongDragDecorationOffset(
                Offset(20f, 20f),
                IntSize(100, 50),
                Size(0f, 68f),
            ),
        )
    }

    @Test
    fun nonFinitePointerCoordinatesReturnZeroOffset() {
        val source = IntSize(1000, 60)
        val preview = Size(252f, 68f)

        assertEquals(
            Offset.Zero,
            desktopSongDragDecorationOffset(Offset(Float.NaN, 10f), source, preview),
        )
        assertEquals(
            Offset.Zero,
            desktopSongDragDecorationOffset(Offset(10f, Float.POSITIVE_INFINITY), source, preview),
        )
    }
}
