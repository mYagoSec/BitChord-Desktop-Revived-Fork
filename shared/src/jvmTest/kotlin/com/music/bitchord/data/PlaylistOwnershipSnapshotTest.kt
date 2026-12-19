package com.music.bitchord.data

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaylistOwnershipSnapshotTest {

    @Test
    fun `keeps unknown ownership separate from saved playlists`() {
        val result = classifyPlaylistOwnership(
            listOf(
                "VLowned" to true,
                "VLsaved" to false,
                "VLunknown" to null,
                "VLowned" to true,
            ),
        )

        assertEquals(setOf("VLowned"), result.owned)
        assertEquals(setOf("VLsaved"), result.saved)
        assertEquals(setOf("VLunknown"), result.unknown)
    }

    @Test
    fun `empty and duplicate classifications stay deterministic`() {
        val result = classifyPlaylistOwnership(
            listOf("VLsaved" to false, "VLsaved" to null),
        )

        assertEquals(emptySet(), result.owned)
        assertEquals(setOf("VLsaved"), result.saved)
        assertEquals(emptySet(), result.unknown)
    }
}
