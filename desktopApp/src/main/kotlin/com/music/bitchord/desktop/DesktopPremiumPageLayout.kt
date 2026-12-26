package com.music.bitchord.desktop

/**
 * Responsive measures for the release header. Larger windows can carry a more generous cover and
 * title without forcing the same scale into narrower layouts; the intentionally stacked layout
 * stays compact regardless of the screen the window happens to sit on.
 */
internal data class DesktopReleaseHeaderMetrics(
    val artworkSizeDp: Float,
    val titleFontSizeSp: Float,
    val titleLineHeightSp: Float,
    val actionSizeDp: Float,
)

internal fun desktopReleaseHeaderMetrics(
    maxWidthDp: Float,
    stacked: Boolean,
): DesktopReleaseHeaderMetrics {
    if (stacked) {
        return DesktopReleaseHeaderMetrics(
            artworkSizeDp = 132f,
            titleFontSizeSp = 22f,
            titleLineHeightSp = 28f,
            actionSizeDp = 32f,
        )
    }

    return when {
        maxWidthDp >= 1440f -> DesktopReleaseHeaderMetrics(
            artworkSizeDp = 300f,
            titleFontSizeSp = 32f,
            titleLineHeightSp = 38f,
            actionSizeDp = 42f,
        )
        maxWidthDp >= 1024f -> DesktopReleaseHeaderMetrics(
            artworkSizeDp = 280f,
            titleFontSizeSp = 30f,
            titleLineHeightSp = 36f,
            actionSizeDp = 40f,
        )
        else -> DesktopReleaseHeaderMetrics(
            artworkSizeDp = 246f,
            titleFontSizeSp = 26f,
            titleLineHeightSp = 32f,
            actionSizeDp = 36f,
        )
    }
}

/**
 * Latest Release plus three visible 210dp Top Songs columns need about 1,040dp once their column
 * spacing and page gutters are accounted for. Below that, stack the sections instead of
 * presenting a cramped three-column composition.
 */
internal fun desktopArtistHighlightsSideBySide(
    maxWidthDp: Float,
    hasLatestRelease: Boolean,
    hasTopSongs: Boolean,
): Boolean = maxWidthDp >= 1_080f && hasLatestRelease && hasTopSongs
