package com.music.bitchord.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
    fun `Current mode preserves collection action icon tint`() {
        listOf(DARK_PALETTE.foreground, LIGHT_PALETTE.foreground).forEach { foreground ->
            assertEquals(foreground, desktopCollectionActionIconTint(DesktopAccentMode.CURRENT, foreground))
        }
    }

    @Test
    fun `Apple Music Red uses shared collection action icon token`() {
        listOf(DARK_PALETTE.foreground, LIGHT_PALETTE.foreground).forEach { foreground ->
            assertEquals(
                DESKTOP_APPLE_MUSIC_RED,
                desktopCollectionActionIconTint(DesktopAccentMode.APPLE_MUSIC_RED, foreground),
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
    @Test
    fun `circle action glyph scales up without changing its button dimensions`() {
        assertEquals(16.64f, desktopCircleButtonGlyphSize(32.dp).value, 0.001f)
        assertEquals(18.72f, desktopCircleButtonGlyphSize(36.dp).value, 0.001f)
        assertEquals(26f, desktopCircleButtonGlyphSize(50.dp).value, 0.001f)
    }

    @Test
    fun `play pill uses clearer compact and regular glyph sizes`() {
        assertEquals(17f, desktopPlayPillGlyphSize(32.dp, iconOnly = false, compact = true).value, 0.001f)
        assertEquals(17f, desktopPlayPillGlyphSize(36.dp, iconOnly = false, compact = true).value, 0.001f)
        assertEquals(20f, desktopPlayPillGlyphSize(50.dp, iconOnly = false, compact = false).value, 0.001f)
        assertEquals(26f, desktopPlayPillGlyphSize(50.dp, iconOnly = true, compact = false).value, 0.001f)
    }

}
