package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class DesktopSidePanelTest {
    @Test
    fun sidePanelWidthAdaptsToAvailableDesktopSpace() {
        assertEquals(320f, desktopSidePanelWidthDp(1_200f))
        assertEquals(360f, desktopSidePanelWidthDp(1_360f))
        assertEquals(360f, desktopSidePanelWidthDp(1_920f))
        assertEquals(400f, desktopSidePanelWidthDp(2_000f))
        assertEquals(400f, desktopSidePanelWidthDp(2_560f))
    }

    @Test
    fun narrowWindowKeepsMoreRoomForTheMainPage() {
        assertEquals(320f, desktopSidePanelWidthDp(1_100f))
        assertEquals(360f, desktopSidePanelWidthDp(1_500f))
        assertEquals(320f, desktopSidePanelWidthDp(1_200f))
    }

    @Test
    fun eachSidePanelHasItsOwnUsefulEmptyState() {
        val lyrics = desktopSidePanelEmptyCopy(DesktopSidePanel.LYRICS)
        val queue = desktopSidePanelEmptyCopy(DesktopSidePanel.QUEUE)
        val details = desktopSidePanelEmptyCopy(DesktopSidePanel.DETAILS)

        assertEquals("No lyrics yet", lyrics.title)
        assertEquals("Nothing queued", queue.title)
        assertEquals("Nothing playing", details.title)
        assertNotEquals(lyrics.description, queue.description)
        assertNotEquals(queue.description, details.description)
    }
}
