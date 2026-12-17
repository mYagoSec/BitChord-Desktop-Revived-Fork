package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopPageWithSidePanelTest {
    @Test
    fun reflowReservesTheMeasuredTrailingPanelWidth() {
        assertEquals(840, desktopPageContentWidth(1_200, 360, overlayPanel = false))
    }

    @Test
    fun overlayModeRetainsTheFullPageWidth() {
        assertEquals(1_200, desktopPageContentWidth(1_200, 360, overlayPanel = true))
    }

    @Test
    fun animatedPanelMeasurementsContinuouslyUpdateTheAvailableWidth() {
        assertEquals(1_200, desktopPageContentWidth(1_200, 0, overlayPanel = false))
        assertEquals(1_020, desktopPageContentWidth(1_200, 180, overlayPanel = false))
        assertEquals(840, desktopPageContentWidth(1_200, 360, overlayPanel = false))
    }

    @Test
    fun mainScrollbarStopsBeforeTheTrailingPanelInBothPageModes() {
        // The scrollbar track uses this width whether the page reflows or stays underneath an overlay.
        assertEquals(840, desktopPageScrollbarWidth(1_200, 360))
        assertEquals(1_200, desktopPageScrollbarWidth(1_200, 0))
    }

    @Test
    fun mainScrollbarTracksTheAnimatedPanelWidth() {
        assertEquals(1_200, desktopPageScrollbarWidth(1_200, 0))
        assertEquals(1_020, desktopPageScrollbarWidth(1_200, 180))
        assertEquals(840, desktopPageScrollbarWidth(1_200, 360))
    }

    @Test
    fun mainScrollbarWidthClampsInvalidMeasurements() {
        assertEquals(0, desktopPageScrollbarWidth(240, 360))
        assertEquals(500, desktopPageScrollbarWidth(500, -40))
        assertEquals(0, desktopPageScrollbarWidth(-10, 0))
    }

    @Test
    fun aPanelWiderThanTheViewportClampsPageWidthToZero() {
        assertEquals(0, desktopPageContentWidth(240, 360, overlayPanel = false))
    }

    @Test
    fun negativeMeasurementsAreTreatedAsZero() {
        assertEquals(500, desktopPageContentWidth(500, -40, overlayPanel = false))
        assertEquals(0, desktopPageContentWidth(-10, 0, overlayPanel = false))
    }
}
