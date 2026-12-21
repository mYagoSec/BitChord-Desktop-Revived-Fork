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
    fun warmArtworkGetsAModestPreferenceAmongComparableSwatches() {
        val warmTerracotta = Color(0xFFC45F3F)
        val comparableCoolBlue = Color(0xFF4C93B5)
        assertEquals(
            warmTerracotta,
            collectionReleaseAmbienceColor(
                artworkColors = listOf(comparableCoolBlue, warmTerracotta),
                fallback = Color(0xFFC45F3F),
                background = Color(0xFF101014),
            ),
        )
    }

    @Test
    fun materiallyStrongerCoolArtworkWinsEvenWhenWarmSwatchExists() {
        val blue = Color(0xFF00B8F0)
        val warmTerracotta = Color(0xFFFF8055)
        assertEquals(
            blue,
            collectionReleaseAmbienceColor(
                artworkColors = listOf(blue, warmTerracotta, Color(0xFF7141A5)),
                fallback = Color(0xFFC45F3F),
                background = Color(0xFF101014),
            ),
        )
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
    fun releaseAmbienceUsesLongSoftFadeIntoThePageSurface() {
        val background = Color(0xFF101014)
        val stops = collectionAmbienceFadeStops(background)

        assertEquals(listOf(0f, 0.68f, 0.86f, 0.95f, 1f), stops.map { it.first })
        assertEquals(0f, stops[0].second.alpha, 0.001f)
        assertEquals(0f, stops[1].second.alpha, 0.001f)
        assertEquals(0.40f, stops[2].second.alpha, 0.001f)
        assertEquals(0.78f, stops[3].second.alpha, 0.001f)
        assertEquals(background, stops[4].second)
    }

    @Test
    fun releaseAmbienceEndsSlightlyBeforeHeaderBoundaryAndFollowsScrolling() {
        assertEquals(
            512f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = 430f,
                scrollOffsetPx = 100,
                fallbackHeightPx = 280f,
                bottomInsetPx = 18f,
            ),
            0.001f,
        )
    }

    @Test
    fun releaseAmbienceUsesCompactSafeFallbackBeforeLayoutMeasurement() {
        assertEquals(
            262f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = null,
                scrollOffsetPx = 0,
                fallbackHeightPx = 280f,
                bottomInsetPx = 18f,
            ),
            0.001f,
        )
        assertEquals(
            262f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = Float.NaN,
                scrollOffsetPx = 0,
                fallbackHeightPx = 280f,
                bottomInsetPx = 18f,
            ),
            0.001f,
        )
    }
}
