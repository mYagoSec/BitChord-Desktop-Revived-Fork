package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopPlaylistJsonRestoreTest {
    private fun row(videoId: String, entryId: String) = Song(
        videoId = videoId,
        title = videoId,
        artist = "Artist",
        thumbnailUrl = null,
        setVideoId = entryId,
    )

    @Test
    fun remoteRestorePreservesBackupOrderAndRepeatedOccurrences() {
        val actualRows = listOf(
            row("video-a", "entry-a-first"),
            row("video-b", "entry-b"),
            row("video-a", "entry-a-second"),
        )

        assertEquals(
            listOf("entry-a-first", "entry-b", "entry-a-second"),
            remotePlaylistRestoreOrder(
                expectedVideoIds = listOf("video-a", "video-b", "video-a"),
                actualRows = actualRows,
            ),
        )
    }

    @Test
    fun remoteRestoreRejectsMissingExtraOrUnexpectedOccurrences() {
        assertNull(
            remotePlaylistRestoreOrder(
                listOf("video-a", "video-b"),
                listOf(row("video-a", "entry-a")),
            ),
        )
        assertNull(
            remotePlaylistRestoreOrder(
                listOf("video-a"),
                listOf(row("video-a", "entry-a"), row("video-extra", "entry-extra")),
            ),
        )
        assertNull(
            remotePlaylistRestoreOrder(
                listOf("video-a", "video-b"),
                listOf(row("video-a", "entry-a"), row("video-c", "entry-c")),
            ),
        )
    }

    @Test
    fun remoteRestoreRejectsMissingOrDuplicateStableEntryIds() {
        assertNull(
            remotePlaylistRestoreOrder(
                listOf("video-a"),
                listOf(row("video-a", "")),
            ),
        )
        assertNull(
            remotePlaylistRestoreOrder(
                listOf("video-a", "video-b"),
                listOf(row("video-a", "same-entry"), row("video-b", "same-entry")),
            ),
        )
    }

    @Test
    fun remoteRestoreAcceptsAnEmptyBackupOnlyWhenTheRemotePlaylistIsEmpty() {
        assertEquals(emptyList(), remotePlaylistRestoreOrder(emptyList(), emptyList()))
        assertNull(remotePlaylistRestoreOrder(emptyList(), listOf(row("video-a", "entry-a"))))
    }
}
