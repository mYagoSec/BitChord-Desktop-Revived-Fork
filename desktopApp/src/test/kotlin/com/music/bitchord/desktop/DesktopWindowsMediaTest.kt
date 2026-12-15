package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Which native media-key callback reaches which player action.
 *
 * These tests exercise the callback routing only. They deliberately do not start the
 * WinRT message pump: that is a desktop integration concern and requires an interactive
 * Windows session, not a JVM unit-test process.
 */
class DesktopWindowsMediaTest {

    private val pressed = mutableListOf<String>()
    private val seekPositions = mutableListOf<Long>()

    private fun controller() = DesktopWindowsMedia.Controller(
        onPlay = { pressed += "play" },
        onPause = { pressed += "pause" },
        onNext = { pressed += "next" },
        onPrevious = { pressed += "previous" },
        onStop = { pressed += "stop" },
        onSeek = { seekPositions += it },
    )

    @Test
    fun everyButtonReachesItsOwnControl() {
        val target = controller()
        (0..4).forEach { DesktopWindowsMedia.dispatchButton(target, it) }
        assertEquals(listOf("play", "pause", "next", "previous", "stop"), pressed)
    }

    @Test
    fun seekRequestPassesTheAbsolutePositionToThePlayer() {
        val target = controller()
        DesktopWindowsMedia.dispatchSeek(target, 42_500L)
        DesktopWindowsMedia.dispatchSeek(target, -10L)
        assertEquals(listOf(42_500L, 0L), seekPositions)
    }

    @Test
    fun anUnknownButtonIsIgnoredRatherThanGuessed() {
        val target = controller()
        DesktopWindowsMedia.dispatchButton(target, 99)
        DesktopWindowsMedia.dispatchButton(target, -1)
        assertEquals(emptyList(), pressed)
    }
}
