package com.music.bitchord.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopCollectionAmbienceTest {
    @Test
    fun visibleSaturatedArtworkColorIsPreferredForOtherCollectionAuras() {
        val background = Color(0xFF101014)
        val artwork = Color(0xFF00B8F0)
        assertEquals(
            artwork,
            collectionAmbienceColor(
                artworkColors = listOf(Color(0xFF17141D), artwork),
                fallback = Color(0xFFFF375F),
                background = background,
            ),
        )
    }

    @Test
    fun otherCollectionAurasKeepTheOriginalLiftedAccentFallback() {
        val background = Color(0xFF15151B)
        val fallback = Color(0xFFFF375F)
        val selected = collectionAmbienceColor(
            artworkColors = listOf(Color(0xFF191720), Color(0xFF17151B)),
            fallback = fallback,
            background = background,
        )
        assertEquals(lerp(fallback, Color.White, 0.28f), selected)
        assertTrue(collectionAmbienceContrastRatio(selected, background) >= 2f)
    }

    @Test
    fun monochromeOtherCollectionArtworkKeepsTheOriginalFallback() {
        val background = Color(0xFF15151B)
        val fallback = Color(0xFFFF375F)
        val selected = collectionAmbienceColor(
            artworkColors = listOf(Color.DarkGray, Color.LightGray, Color.Black, Color.White),
            fallback = fallback,
            background = background,
        )
        assertEquals(lerp(fallback, Color.White, 0.28f), selected)
    }

    @Test
    fun warmArtworkSwatchesArePreferredForReleaseHeaders() {
        val background = Color(0xFF101014)
        val terracotta = Color(0xFFFF8055)
        val selected = collectionReleaseAmbienceColor(
            artworkColors = listOf(Color(0xFF00B8F0), terracotta, Color(0xFF7141A5)),
            fallback = Color(0xFFC45F3F),
            background = background,
        )
        assertEquals(terracotta, selected)
    }

    @Test
    fun coolSaturatedReleaseArtworkUsesItsOwnPaletteWhenNoWarmSwatchExists() {
        val blue = Color(0xFF00B8F0)
        assertEquals(
            blue,
            collectionReleaseAmbienceColor(
                artworkColors = listOf(blue, Color(0xFF5636B9), Color(0xFF28A8C8)),
                fallback = Color(0xFFC45F3F),
                background = Color(0xFF101014),
            ),
        )
    }

    @Test
    fun neutralReleaseArtworkKeepsTheWarmTerracottaFallback() {
        val fallback = Color(0xFFC45F3F)
        assertEquals(
            fallback,
            collectionReleaseAmbienceColor(
                artworkColors = listOf(Color(0xFF444450), Color(0xFF77777C), Color(0xFF202028)),
                fallback = fallback,
                background = Color(0xFF101014),
            ),
        )
    }

    @Test
    fun releaseAmbienceEndsSlightlyBeforeHeaderBoundaryAndFollowsScrolling() {
        assertEquals(
            516f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = 430f,
                scrollOffsetPx = 100,
                fallbackHeightPx = 280f,
                bottomInsetPx = 14f,
            ),
            0.001f,
        )
    }

    @Test
    fun releaseAmbienceUsesCompactSafeFallbackBeforeLayoutMeasurement() {
        assertEquals(
            266f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = null,
                scrollOffsetPx = 0,
                fallbackHeightPx = 280f,
                bottomInsetPx = 14f,
            ),
            0.001f,
        )
        assertEquals(
            266f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = Float.NaN,
                scrollOffsetPx = 0,
                fallbackHeightPx = 280f,
                bottomInsetPx = 14f,
            ),
            0.001f,
        )
    }
}
