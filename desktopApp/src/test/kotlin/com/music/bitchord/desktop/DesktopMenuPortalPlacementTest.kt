package com.music.bitchord.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopMenuPortalPlacementTest {
    @Test
    fun `pointer press anchor is converted from container-local to root coordinates`() {
        val state = DesktopMenuPortalState()
        state.originInRoot = Offset(32f, 48f)

        state.recordPress(Offset(10f, 20f))

        assertEquals(Rect(42f, 68f, 42f, 68f), state.recentPress())
    }

    @Test
    fun `adjacent mode uses the larger available side when it meets the minimum`() {
        val height = desktopMenuPortalMaxHeight(
            anchor = Rect(40f, 40f, 60f, 60f),
            viewportHeight = 300,
            margin = 12,
            minAdjacentHeight = 96,
            keepAdjacent = true,
        )

        assertEquals(216, height)
    }

    @Test
    fun `adjacent mode falls back to the full window when neither side is tall enough`() {
        val height = desktopMenuPortalMaxHeight(
            anchor = Rect(40f, 90f, 60f, 110f),
            viewportHeight = 200,
            margin = 12,
            minAdjacentHeight = 96,
            keepAdjacent = true,
        )

        assertEquals(176, height)
    }

    @Test
    fun `ordinary menus can use the full available window height`() {
        val height = desktopMenuPortalMaxHeight(
            anchor = Rect(40f, 90f, 60f, 110f),
            viewportHeight = 200,
            margin = 12,
            minAdjacentHeight = 96,
            keepAdjacent = false,
        )

        assertEquals(176, height)
    }

    @Test
    fun `menu flips above a bottom anchor and clamps to the right viewport edge`() {
        val offset = desktopMenuPortalOffset(
            anchor = Rect(350f, 260f, 370f, 280f),
            childSize = IntSize(220, 120),
            viewportSize = IntSize(400, 300),
            margin = 12,
        )

        assertEquals(IntOffset(168, 128), offset)
        assertTrue(offset.x >= 12)
        assertTrue(offset.x + 220 <= 388)
        assertTrue(offset.y >= 12)
        assertTrue(offset.y + 120 <= 288)
    }

    @Test
    fun `menu stays below a top anchor and honors the horizontal placement bias`() {
        val offset = desktopMenuPortalOffset(
            anchor = Rect(100f, 50f, 120f, 70f),
            childSize = IntSize(150, 100),
            viewportSize = IntSize(400, 300),
            margin = 12,
            horizontalBiasPx = 20,
        )

        assertEquals(IntOffset(120, 82), offset)
    }

    @Test
    fun `menu clamps an oversized measured child inside the viewport margins`() {
        val offset = desktopMenuPortalOffset(
            anchor = Rect(20f, 5f, 40f, 20f),
            childSize = IntSize(376, 276),
            viewportSize = IntSize(400, 300),
            margin = 12,
        )

        assertEquals(IntOffset(12, 12), offset)
        assertTrue(offset.x + 376 <= 388)
        assertTrue(offset.y + 276 <= 288)
    }
}
