package com.music.bitchord.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Chooses a visible artwork-derived ambience colour. Neutral or background-like swatches are
 * rejected rather than allowing a playlist/album wash to disappear into the page.
 */
internal fun collectionAmbienceColor(
    artworkColors: List<Color>,
    fallback: Color,
    background: Color,
): Color {
    val candidates = artworkColors.filter { color ->
        val chroma = maxOf(color.red, color.green, color.blue) -
            minOf(color.red, color.green, color.blue)
        chroma >= MIN_AMBIENCE_CHROMA &&
            collectionAmbienceContrastRatio(color, background) >= MIN_AMBIENCE_CONTRAST
    }
    val selected = candidates.maxByOrNull { color ->
        collectionAmbienceContrastRatio(color, background) *
            (0.8f + colorChroma(color))
    }
    if (selected != null) return selected

    val opposite = if (background.luminance() < 0.5f) Color.White else Color.Black
    return lerp(fallback, opposite, FALLBACK_LIFT_FRACTION)
}

internal fun collectionAmbienceContrastRatio(foreground: Color, background: Color): Float {
    val first = foreground.luminance()
    val second = background.luminance()
    return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
}

/** The curved edge is a shallow arch, slightly higher at the centre than at its sides. */
internal fun collectionAmbienceArcEdgeY(xFraction: Float): Float {
    val x = xFraction.coerceIn(0f, 1f)
    val arch = 4f * x * (1f - x)
    return AMBIENCE_EDGE_Y - AMBIENCE_ARCH_RISE * arch
}

/**
 * Converts the live on-screen description position into a stable header-local mask height.
 * The overlay itself moves upward by the list scroll offset, so that offset is added back here.
 */
internal fun collectionAmbienceMaskHeightPx(
    descriptionTopInPagePx: Float?,
    scrollOffsetPx: Int,
    gapPx: Float,
    fallbackHeightPx: Float,
): Float {
    if (descriptionTopInPagePx == null || !descriptionTopInPagePx.isFinite()) {
        return fallbackHeightPx.coerceAtLeast(1f)
    }
    return (descriptionTopInPagePx + scrollOffsetPx - gapPx).coerceAtLeast(1f)
}

private fun colorChroma(color: Color): Float =
    maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue)

private const val MIN_AMBIENCE_CHROMA = 0.12f
private const val MIN_AMBIENCE_CONTRAST = 1.30f
private const val FALLBACK_LIFT_FRACTION = 0.28f
private const val AMBIENCE_EDGE_Y = 0.95f
private const val AMBIENCE_ARCH_RISE = 0.065f
