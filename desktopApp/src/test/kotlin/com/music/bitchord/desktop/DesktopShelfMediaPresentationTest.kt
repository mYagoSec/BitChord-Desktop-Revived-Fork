package com.music.bitchord.desktop

import androidx.compose.ui.layout.ContentScale
import com.music.bitchord.data.model.ShelfItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopShelfMediaPresentationTest {
    private fun item(
        videoId: String? = null,
        browseId: String? = null,
        isVideo: Boolean = false,
    ) = ShelfItem(
        title = "Example",
        subtitle = "Artist",
        thumbnailUrl = null,
        videoId = videoId,
        browseId = browseId,
        isVideo = isVideo,
    )

    @Test
    fun musicVideoKeepsItsFullWidescreenFrame() {
        val presentation = desktopShelfMediaPresentation(
            item(videoId = "music-video", isVideo = true),
            squareVideos = false,
        )

        assertEquals(16f / 9f, presentation.aspectRatio, 0.001f)
        assertEquals(ContentScale.Fit, presentation.contentScale)
        assertEquals(2, presentation.gridSpan)
        assertTrue(presentation.isWidescreen)
    }

    @Test
    fun audioTrackWithVideoIdRemainsASquareAudioCard() {
        val presentation = desktopShelfMediaPresentation(
            item(videoId = "audio-track", isVideo = false),
            squareVideos = false,
        )

        assertEquals(1f, presentation.aspectRatio, 0.001f)
        assertEquals(ContentScale.Crop, presentation.contentScale)
        assertEquals(1, presentation.gridSpan)
        assertFalse(presentation.isWidescreen)
    }

    @Test
    fun squareVideoPreferenceKeepsSquareCropPresentation() {
        val presentation = desktopShelfMediaPresentation(
            item(videoId = "music-video", isVideo = true),
            squareVideos = true,
        )

        assertEquals(1f, presentation.aspectRatio, 0.001f)
        assertEquals(ContentScale.Crop, presentation.contentScale)
        assertFalse(presentation.isWidescreen)
    }

    @Test
    fun browsableReleaseWithNoVideoIdRemainsSquare() {
        val presentation = desktopShelfMediaPresentation(
            item(browseId = "album-release"),
            squareVideos = false,
        )

        assertEquals(1f, presentation.aspectRatio, 0.001f)
        assertEquals(ContentScale.Crop, presentation.contentScale)
    }
}
