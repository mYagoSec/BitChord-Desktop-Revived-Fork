package com.music.bitchord.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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

/** Slightly larger vector glyphs keep the collection action row crisp at compact sizes. */
internal fun desktopCircleButtonGlyphSize(buttonSize: Dp): Dp = buttonSize * COLLECTION_ACTION_GLYPH_SCALE

/** The labelled Play pill has a fixed compact glyph; icon-only Play scales with its circle. */
internal fun desktopPlayPillGlyphSize(
    buttonSize: Dp,
    iconOnly: Boolean,
    compact: Boolean,
): Dp = when {
    iconOnly -> buttonSize * COLLECTION_ACTION_GLYPH_SCALE
    compact -> COMPACT_PLAY_GLYPH_SIZE_DP.dp
    else -> REGULAR_PLAY_GLYPH_SIZE_DP.dp
}

private const val COLLECTION_ACTION_GLYPH_SCALE = 0.52f
private const val COMPACT_PLAY_GLYPH_SIZE_DP = 17f
private const val REGULAR_PLAY_GLYPH_SIZE_DP = 20f
