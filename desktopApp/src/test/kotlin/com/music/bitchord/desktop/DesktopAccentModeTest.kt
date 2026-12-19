package com.music.bitchord.desktop

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopAccentModeTest {
    @Test
    fun `missing and unknown preferences keep the current accent`() {
        assertEquals(DesktopAccentMode.CURRENT, DesktopAccentMode.fromStored(""))
        assertEquals(DesktopAccentMode.CURRENT, DesktopAccentMode.fromStored("unknown"))
    }

    @Test
    fun `known preference names restore both accent modes`() {
        DesktopAccentMode.entries.forEach { mode ->
            assertEquals(mode, DesktopAccentMode.fromStored(mode.name))
        }
    }

    @Test
    fun `current mode preserves the active light or dark theme colours`() {
        listOf(DARK_PALETTE, LIGHT_PALETTE).forEach { palette ->
            assertEquals(
                DesktopPlayPillColors(palette.accent, palette.onAccent),
                desktopPlayPillColors(DesktopAccentMode.CURRENT, palette.accent, palette.onAccent),
            )
        }
    }

    @Test
    fun `Apple Music Red is consistent across light and dark themes`() {
        val expected = DesktopPlayPillColors(Color(0xFFFA243C), Color.White)
        listOf(DARK_PALETTE, LIGHT_PALETTE).forEach { palette ->
            assertEquals(
                expected,
                desktopPlayPillColors(DesktopAccentMode.APPLE_MUSIC_RED, palette.accent, palette.onAccent),
            )
        }
    }
}
