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
    // Warm hues get a modest preference, not an eligibility gate: a genuinely stronger
    // cool artwork colour must remain able to represent the cover.
    return candidates.maxByOrNull { color ->
        collectionAmbienceContrastRatio(color, background) *
            (0.8f + colorChroma(color)) *
            (1f + WARM_ORANGE_PREFERENCE * warmOrangeAffinity(color))
    } ?: fallback
}

/**
 * A longer, gentler fade starts higher in the header and resolves to the page surface
 * before the lower boundary, leaving a clean strip above the first playlist rows.
 */
internal fun collectionAmbienceFadeStops(background: Color): Array<Pair<Float, Color>> = arrayOf(
    0f to Color.Transparent,
    0.30f to Color.Transparent,
    0.46f to background.copy(alpha = 0.04f),
    0.60f to background.copy(alpha = 0.13f),
    0.74f to background.copy(alpha = 0.32f),
    0.86f to background.copy(alpha = 0.61f),
    0.94f to background.copy(alpha = 0.88f),
    1f to background,
)

internal const val COLLECTION_AMBIENCE_FADE_END_FRACTION = 0.92f

/**
 * A seven-stop horizontal field softens the colour roll-off while keeping a little more
 * artwork saturation through the middle of the header. All stops stay in vector space.
 */
internal fun collectionAmbienceHorizontalAlphaStops(isDark: Boolean): Array<Pair<Float, Float>> =
    if (isDark) {
        arrayOf(
            0f to 0.10f,
            0.14f to 0.22f,
            0.32f to 0.30f,
            0.50f to 0.35f,
            0.68f to 0.31f,
            0.86f to 0.18f,
            1f to 0.06f,
        )
    } else {
        arrayOf(
            0f to 0.045f,
            0.14f to 0.12f,
            0.32f to 0.18f,
            0.50f to 0.22f,
            0.68f to 0.18f,
            0.86f to 0.095f,
            1f to 0.035f,
        )
    }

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
private const val WARM_ORANGE_PREFERENCE = 0.30f
private const val ORANGE_GREEN_RATIO = 0.42f
