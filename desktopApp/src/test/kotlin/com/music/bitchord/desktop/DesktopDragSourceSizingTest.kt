package com.music.bitchord.desktop

import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopDragSourceSizingTest {
    @Test
    fun `zero or incomplete layout dimensions never start a native drag`() {
        assertFalse(desktopDragSourceCanStart(IntSize.Zero))
        assertFalse(desktopDragSourceCanStart(IntSize(width = 100, height = 0)))
        assertFalse(desktopDragSourceCanStart(IntSize(width = 0, height = 40)))
    }

    @Test
    fun `a measured source row can start a native drag`() {
        assertTrue(desktopDragSourceCanStart(IntSize(width = 1, height = 1)))
        assertTrue(desktopDragSourceCanStart(IntSize(width = 140, height = 36)))
    }
}
