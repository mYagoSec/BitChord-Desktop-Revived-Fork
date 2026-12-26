package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPlaylistDownloadFreshnessTest {
    private fun song(id: String) = Song(
        videoId = id,
        title = "Track $id",
        artist = "Test Artist",
        thumbnailUrl = null,
    )

    @Test
    fun `a snapshot matching the live listing is current`() {
        assertTrue(
            playlistDownloadMatchesLiveListing(
                liveSongIds = listOf("a", "b", "c"),
                snapshot = listOf(song("a"), song("b"), song("c")),
            ),
        )
    }

    @Test
    fun `preserved removed tracks after the live prefix do not keep the download stale`() {
        assertTrue(
            playlistDownloadMatchesLiveListing(
                liveSongIds = listOf("a", "c"),
                snapshot = listOf(song("a"), song("c"), song("removed-b"), song("removed-d")),
            ),
        )
    }

    @Test
    fun `a newly added live track missing from the snapshot remains stale`() {
        assertFalse(
            playlistDownloadMatchesLiveListing(
                liveSongIds = listOf("a", "b", "new-c"),
                snapshot = listOf(song("a"), song("b"), song("old-c")),
            ),
        )
    }

    @Test
    fun `a changed live order remains stale even when every track exists offline`() {
        assertFalse(
            playlistDownloadMatchesLiveListing(
                liveSongIds = listOf("b", "a", "c"),
                snapshot = listOf(song("a"), song("b"), song("c"), song("removed-d")),
            ),
        )
    }
}
