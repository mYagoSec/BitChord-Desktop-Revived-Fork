package com.music.bitchord.desktop

import androidx.compose.ui.graphics.Color

/** Shared red token for the primary Play control and Apple Music Red collection highlights. */
internal val DESKTOP_APPLE_MUSIC_RED = Color(0xFFFA243C)

/** Accent choice for the primary Play control; the app-wide theme palette remains independent. */
internal enum class DesktopAccentMode(val label: String) {
    CURRENT("Current"),
    APPLE_MUSIC_RED("Apple Music Red");

    companion object {
        fun fromStored(value: String): DesktopAccentMode =
            entries.firstOrNull { it.name == value } ?: CURRENT
    }
}

internal data class DesktopPlayPillColors(
    val background: Color,
    val content: Color,
)

/** Keep the existing theme colours by default; Apple Music Red is stable across light and dark. */
internal fun desktopCollectionActionIconTint(
    mode: DesktopAccentMode,
    currentTint: Color,
): Color = when (mode) {
    DesktopAccentMode.CURRENT -> currentTint
    DesktopAccentMode.APPLE_MUSIC_RED -> DESKTOP_APPLE_MUSIC_RED
}

internal fun desktopPlayPillColors(
    mode: DesktopAccentMode,
    currentBackground: Color,
    currentContent: Color,
): DesktopPlayPillColors = when (mode) {
    DesktopAccentMode.CURRENT -> DesktopPlayPillColors(currentBackground, currentContent)
    DesktopAccentMode.APPLE_MUSIC_RED -> DesktopPlayPillColors(
        background = DESKTOP_APPLE_MUSIC_RED,
        content = Color.White,
    )
}
