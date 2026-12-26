package com.music.bitchord.desktop

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPlaylistNowPlayingIndicatorTest {
    private val currentTitle = Color(0xFFEFEFEF)
    private val inactiveTitle = Color(0xFF777777)

    private fun visual(
        isPlaylist: Boolean = true,
        isCurrentEntry: Boolean = true,
        accentMode: DesktopAccentMode = DesktopAccentMode.APPLE_MUSIC_RED,
        reduceAnimation: Boolean = false,
        isActivelyAdvancing: Boolean = true,
    ) = desktopPlaylistNowPlayingVisual(
        isPlaylist = isPlaylist,
        isCurrentEntry = isCurrentEntry,
        accentMode = accentMode,
        reduceAnimation = reduceAnimation,
        isActivelyAdvancing = isActivelyAdvancing,
        currentTitleColor = currentTitle,
        inactiveTitleColor = inactiveTitle,
    )

    @Test
    fun `Apple Music Red current playlist entry uses red title and equalizer in place of its number`() {
        val result = visual()

        assertTrue(result.showEqualizer)
        assertEquals(DESKTOP_APPLE_MUSIC_RED, result.titleColor)
        assertEquals(DESKTOP_APPLE_MUSIC_RED, result.indicatorColor)
        assertTrue(result.animateIndicator)
    }

    @Test
    fun `only an exact current playlist entry receives the equalizer`() {
        val otherPlaylistRow = visual(isCurrentEntry = false)
        val albumRow = visual(isPlaylist = false)

        assertFalse(otherPlaylistRow.showEqualizer)
        assertEquals(inactiveTitle, otherPlaylistRow.titleColor)
        assertFalse(albumRow.showEqualizer)
        assertEquals(currentTitle, albumRow.titleColor)
    }

    @Test
    fun `Current accent mode still shows the current playlist row indicator`() {
        val result = visual(accentMode = DesktopAccentMode.CURRENT)

        assertTrue(result.showEqualizer)
        assertEquals(currentTitle, result.titleColor)
        assertEquals(currentTitle, result.indicatorColor)
        assertTrue(result.animateIndicator)
    }

    @Test
    fun `accessibility label retains the replaced track number`() {
        assertTrue(desktopPlaylistNowPlayingAccessibilityLabel(7).contains("7"))
    }

    @Test
    fun `paused buffering and reduced motion keep a visible static indicator`() {
        val paused = visual(isActivelyAdvancing = false)
        val buffering = visual(isActivelyAdvancing = false)
        val reduced = visual(reduceAnimation = true, isActivelyAdvancing = true)

        listOf(paused, buffering, reduced).forEach { result ->
            assertTrue(result.showEqualizer)
            assertFalse(result.animateIndicator)
        }
    }
}
