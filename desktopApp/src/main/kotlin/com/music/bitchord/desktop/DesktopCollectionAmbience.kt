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
 * Selects a visible swatch from the release artwork. Warm orange/terracotta gets a small
 * preference when it is present, but cool artwork colours remain eligible and can win.
 */
internal fun collectionReleaseAmbienceColor(
    artworkColors: List<Color>,
    fallback: Color,
    background: Color,
): Color {
    val candidates = artworkColors.filter { color ->
        colorChroma(color) >= MIN_AMBIENCE_CHROMA &&
            collectionAmbienceContrastRatio(color, background) >= MIN_RELEASE_AMBIENCE_CONTRAST
    }
    val warmCandidates = candidates.filter { color ->
        warmOrangeAffinity(color) >= MIN_WARM_ORANGE_AFFINITY
    }
    // Keep the familiar warm release treatment when the artwork actually contains it.
    // Cool/non-orange covers still select from their own visible palette instead of falling back.
    val preferredCandidates = warmCandidates.ifEmpty { candidates }
    return preferredCandidates.maxByOrNull { color ->
        collectionAmbienceContrastRatio(color, background) *
            (0.8f + colorChroma(color)) *
            if (warmCandidates.isNotEmpty()) warmOrangeAffinity(color) else 1f
    } ?: fallback
}

/**
 * A longer, gentler fade that blends the artwork wash into the page surface near the
 * lower edge of the release header, without extending the wash into the track list.
 */
internal fun collectionAmbienceFadeStops(background: Color): Array<Pair<Float, Color>> = arrayOf(
    0f to Color.Transparent,
    0.68f to Color.Transparent,
    0.86f to background.copy(alpha = 0.40f),
    0.95f to background.copy(alpha = 0.78f),
    1f to background,
)

internal fun collectionAmbienceContrastRatio(foreground: Color, background: Color): Float {
    val first = foreground.luminance()
    val second = background.luminance()
    return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
}

/**
 * Keeps the overlay slightly inside the measured collection-header boundary. The overlay follows
 * the LazyColumn while scrolling, so restore only the current scroll offset — never add track spill.
 */
internal fun collectionAmbienceExtentPx(
    headerBottomInPagePx: Float?,
    scrollOffsetPx: Int,
    fallbackHeightPx: Float,
    bottomInsetPx: Float = 0f,
): Float {
    val safeInset = bottomInsetPx.takeIf { it.isFinite() }?.coerceAtLeast(0f) ?: 0f
    val safeFallback = (fallbackHeightPx.takeIf { it.isFinite() } ?: 1f).coerceAtLeast(1f)
    if (headerBottomInPagePx == null || !headerBottomInPagePx.isFinite()) {
        return (safeFallback - safeInset).coerceAtLeast(1f)
    }
    val measuredExtent = headerBottomInPagePx + scrollOffsetPx - safeInset
    return measuredExtent.takeIf { it.isFinite() }?.coerceAtLeast(1f)
        ?: (safeFallback - safeInset).coerceAtLeast(1f)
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
