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

        assertEquals(listOf(0f, 0.30f, 0.46f, 0.60f, 0.74f, 0.86f, 0.94f, 1f), stops.map { it.first })
        assertEquals(0f, stops[0].second.alpha, 0.001f)
        assertEquals(0f, stops[1].second.alpha, 0.001f)
        assertEquals(0.04f, stops[2].second.alpha, 0.001f)
        assertEquals(0.13f, stops[3].second.alpha, 0.001f)
        // Compose's sRGB Color representation rounds these alpha stops to 8-bit channel values.
        assertEquals(0.32f, stops[4].second.alpha, 0.002f)
        assertEquals(0.61f, stops[5].second.alpha, 0.002f)
        assertEquals(0.88f, stops[6].second.alpha, 0.002f)
        assertEquals(background, stops[7].second)
        assertEquals(0.92f, COLLECTION_AMBIENCE_FADE_END_FRACTION, 0.001f)
    }

    @Test
    fun releaseAmbienceEndsSlightlyBeforeHeaderBoundaryAndFollowsScrolling() {
        assertEquals(
            494f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = 430f,
                scrollOffsetPx = 100,
                fallbackHeightPx = 280f,
                bottomInsetPx = 36f,
            ),
            0.001f,
        )
    }

    @Test
    fun releaseAmbienceUsesCompactSafeFallbackBeforeLayoutMeasurement() {
        assertEquals(
            244f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = null,
                scrollOffsetPx = 0,
                fallbackHeightPx = 280f,
                bottomInsetPx = 36f,
            ),
            0.001f,
        )
        assertEquals(
            244f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = Float.NaN,
                scrollOffsetPx = 0,
                fallbackHeightPx = 280f,
                bottomInsetPx = 36f,
            ),
            0.001f,
        )
    }

    @Test
    fun horizontalArtworkWashUsesSmootherDarkAndLightThemeStops() {
        val dark = collectionAmbienceHorizontalAlphaStops(isDark = true)
        val light = collectionAmbienceHorizontalAlphaStops(isDark = false)

        val expectedPositions = listOf(0f, 0.14f, 0.32f, 0.50f, 0.68f, 0.86f, 1f)
        assertEquals(expectedPositions, dark.map { it.first })
        assertEquals(expectedPositions, light.map { it.first })
        assertEquals(0.35f, dark[3].second, 0.001f)
        assertEquals(0.22f, light[3].second, 0.001f)
        assertTrue(dark[3].second > dark.first().second)
        assertTrue(dark[3].second > dark.last().second)
        assertTrue(light[3].second > light.first().second)
        assertTrue(light[3].second > light.last().second)
        assertTrue(dark.all { (_, alpha) -> alpha in 0f..1f })
        assertTrue(light.all { (_, alpha) -> alpha in 0f..1f })
    }
}
