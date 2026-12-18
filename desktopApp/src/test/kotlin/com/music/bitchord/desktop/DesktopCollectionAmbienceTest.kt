package com.music.bitchord.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopCollectionAmbienceTest {
    @Test
    fun `visible saturated artwork colour is preferred`() {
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
    fun `near background artwork swatches fall back to a lifted accent`() {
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
    fun `monochrome artwork does not produce an arbitrary neutral wash`() {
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
    fun `ambience arch is symmetric and rises gently in the centre`() {
        val left = collectionAmbienceArcEdgeY(0f)
        val centre = collectionAmbienceArcEdgeY(0.5f)
        val right = collectionAmbienceArcEdgeY(1f)
        assertEquals(left, right, 0.0001f)
        assertTrue(centre < left)
        assertEquals(0.885f, centre, 0.0001f)
    }

    @Test
    fun `mask ends above the description at its measured position while scrolling`() {
        assertEquals(
            194f,
            collectionAmbienceMaskHeightPx(
                descriptionTopInPagePx = 130f,
                scrollOffsetPx = 80,
                gapPx = 16f,
                fallbackHeightPx = 200f,
            ),
            0.001f,
        )
        assertEquals(
            200f,
            collectionAmbienceMaskHeightPx(
                descriptionTopInPagePx = null,
                scrollOffsetPx = 0,
                gapPx = 16f,
                fallbackHeightPx = 200f,
            ),
            0.001f,
        )
    }
}
