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
        val chroma = colorChroma(color)
        chroma >= MIN_AMBIENCE_CHROMA &&
            collectionAmbienceContrastRatio(color, background) >= MIN_AMBIENCE_CONTRAST
    }
    val selected = candidates.maxByOrNull { color ->
        collectionAmbienceContrastRatio(color, background) * (0.8f + colorChroma(color))
    }
    if (selected != null) return selected

    val opposite = if (background.luminance() < 0.5f) Color.White else Color.Black
    return lerp(fallback, opposite, FALLBACK_LIFT_FRACTION)
}

/**
 * A release-only colour picker. Prefer the artwork's warm orange/terracotta swatches;
 * cool, neutral or low-contrast covers use the supplied warm fallback.
 */
internal fun collectionReleaseAmbienceColor(
    artworkColors: List<Color>,
    fallback: Color,
    background: Color,
): Color {
    val candidates = artworkColors.filter { color ->
        colorChroma(color) >= MIN_AMBIENCE_CHROMA &&
            warmOrangeAffinity(color) >= MIN_WARM_ORANGE_AFFINITY &&
            collectionAmbienceContrastRatio(color, background) >= MIN_RELEASE_AMBIENCE_CONTRAST
    }
    return candidates.maxByOrNull { color ->
        collectionAmbienceContrastRatio(color, background) *
            warmOrangeAffinity(color) *
            (0.8f + colorChroma(color))
    } ?: fallback
}

internal fun collectionAmbienceContrastRatio(foreground: Color, background: Color): Float {
    val first = foreground.luminance()
    val second = background.luminance()
    return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
}

/**
 * Gives the glow a stable extent through the full collection header and a soft overlap into
 * the first tracks. The overlay moves with the LazyColumn, so restore the current scroll offset.
 */
internal fun collectionAmbienceExtentPx(
    headerBottomInPagePx: Float?,
    scrollOffsetPx: Int,
    fadeExtensionPx: Float,
    fallbackHeightPx: Float,
): Float {
    if (headerBottomInPagePx == null || !headerBottomInPagePx.isFinite()) {
        return fallbackHeightPx.coerceAtLeast(1f)
    }
    return (headerBottomInPagePx + scrollOffsetPx + fadeExtensionPx).coerceAtLeast(1f)
}

private fun warmOrangeAffinity(color: Color): Float {
    val warmth = (color.red - color.blue).coerceIn(0f, 1f)
    val expectedGreen = color.red * ORANGE_GREEN_RATIO
    val orangeHueAffinity = (1f - kotlin.math.abs(color.green - expectedGreen)).coerceIn(0f, 1f)
    return warmth * orangeHueAffinity
}

private fun colorChroma(color: Color): Float =
    maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue)

private const val MIN_AMBIENCE_CHROMA = 0.12f
private const val MIN_AMBIENCE_CONTRAST = 1.30f
private const val MIN_RELEASE_AMBIENCE_CONTRAST = 1.18f
private const val FALLBACK_LIFT_FRACTION = 0.28f
private const val MIN_WARM_ORANGE_AFFINITY = 0.46f
private const val ORANGE_GREEN_RATIO = 0.42f
