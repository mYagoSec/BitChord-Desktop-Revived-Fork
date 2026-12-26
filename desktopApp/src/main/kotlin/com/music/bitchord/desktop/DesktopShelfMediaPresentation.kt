package com.music.bitchord.desktop

import androidx.compose.ui.layout.ContentScale
import com.music.bitchord.data.model.ShelfItem

internal data class DesktopShelfMediaPresentation(
    val aspectRatio: Float,
    val contentScale: ContentScale,
    val isWidescreen: Boolean,
    /** Wide video cells span two regular square-card columns in profile "View all" grids. */
    val gridSpan: Int,
)

internal fun desktopShelfMediaPresentation(
    item: ShelfItem,
    squareVideos: Boolean,
): DesktopShelfMediaPresentation {
    val widescreen = item.isVideo && !squareVideos
    return DesktopShelfMediaPresentation(
        aspectRatio = if (widescreen) 16f / 9f else 1f,
        contentScale = if (widescreen) ContentScale.Fit else ContentScale.Crop,
        isWidescreen = widescreen,
        gridSpan = if (widescreen) 2 else 1,
    )
}
