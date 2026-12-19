package com.music.bitchord.desktop

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopCollectionAmbienceTest {
    @Test
    fun warmArtworkSwatchesArePreferredForCollectionGlow() {
        val background = Color(0xFF101014)
        val terracotta = Color(0xFFFF8055)
        val selected = collectionAmbienceColor(
            artworkColors = listOf(Color(0xFF00B8F0), terracotta, Color(0xFF7141A5)),
            fallback = Color(0xFFC45F3F),
            background = background,
        )
        assertEquals(terracotta, selected)
    }

    @Test
    fun coolSaturatedArtworkFallsBackToWarmTerracottaAccent() {
        val fallback = Color(0xFFC45F3F)
        assertEquals(
            fallback,
            collectionAmbienceColor(
                artworkColors = listOf(Color(0xFF00B8F0), Color(0xFF5636B9), Color(0xFF28A8C8)),
                fallback = fallback,
                background = Color(0xFF101014),
            ),
        )
    }

    @Test
    fun nearBackgroundAndMonochromeArtworkDoNotProduceInvisibleOrNeutralWash() {
        val fallback = Color(0xFFC45F3F)
        val background = Color(0xFF15151B)
        val selected = collectionAmbienceColor(
            artworkColors = listOf(
                Color(0xFF191720),
                Color(0xFF17151B),
                Color.DarkGray,
                Color.LightGray,
                Color.Black,
                Color.White,
            ),
            fallback = fallback,
            background = background,
        )
        assertEquals(fallback, selected)
        assertTrue(collectionAmbienceContrastRatio(selected, background) >= 2f)
    }

    @Test
    fun ambienceSpansFullHeaderPlusSoftFadeAndFollowsScrolling() {
        assertEquals(
            650f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = 430f,
                scrollOffsetPx = 100,
                fadeExtensionPx = 120f,
                fallbackHeightPx = 420f,
            ),
            0.001f,
        )
    }

    @Test
    fun ambienceUsesSafeFullHeaderFallbackBeforeLayoutMeasurement() {
        assertEquals(
            420f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = null,
                scrollOffsetPx = 0,
                fadeExtensionPx = 120f,
                fallbackHeightPx = 420f,
            ),
            0.001f,
        )
        assertEquals(
            420f,
            collectionAmbienceExtentPx(
                headerBottomInPagePx = Float.NaN,
                scrollOffsetPx = 0,
                fadeExtensionPx = 120f,
                fallbackHeightPx = 420f,
            ),
            0.001f,
        )
    }
}
