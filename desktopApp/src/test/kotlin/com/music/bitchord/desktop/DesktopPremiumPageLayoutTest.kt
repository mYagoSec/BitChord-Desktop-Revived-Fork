package com.music.bitchord.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopPremiumPageLayoutTest {
    @Test
    fun releaseHeaderScalesCoverAndTypographyForWideDesktopWindows() {
        assertEquals(
            DesktopReleaseHeaderMetrics(
                artworkSizeDp = 300f,
                titleFontSizeSp = 32f,
                titleLineHeightSp = 38f,
                actionSizeDp = 42f,
            ),
            desktopReleaseHeaderMetrics(maxWidthDp = 1600f, stacked = false),
        )
        assertEquals(
            DesktopReleaseHeaderMetrics(
                artworkSizeDp = 280f,
                titleFontSizeSp = 30f,
                titleLineHeightSp = 36f,
                actionSizeDp = 40f,
            ),
            desktopReleaseHeaderMetrics(maxWidthDp = 1100f, stacked = false),
        )
    }

    @Test
    fun releaseHeaderKeepsExistingScaleAtMediumWidthsAndInStackedMode() {
        assertEquals(
            DesktopReleaseHeaderMetrics(
                artworkSizeDp = 246f,
                titleFontSizeSp = 26f,
                titleLineHeightSp = 32f,
                actionSizeDp = 36f,
            ),
            desktopReleaseHeaderMetrics(maxWidthDp = 900f, stacked = false),
        )
        assertEquals(
            DesktopReleaseHeaderMetrics(
                artworkSizeDp = 132f,
                titleFontSizeSp = 22f,
                titleLineHeightSp = 28f,
                actionSizeDp = 32f,
            ),
            desktopReleaseHeaderMetrics(maxWidthDp = 1600f, stacked = true),
        )
    }

    @Test
    fun artistHighlightsOnlyShareTheRowWhenBothSectionsFit() {
        assertFalse(desktopArtistHighlightsSideBySide(1079f, true, true))
        assertTrue(desktopArtistHighlightsSideBySide(1080f, true, true))
        assertFalse(desktopArtistHighlightsSideBySide(1440f, false, true))
        assertFalse(desktopArtistHighlightsSideBySide(1440f, true, false))
    }
}
