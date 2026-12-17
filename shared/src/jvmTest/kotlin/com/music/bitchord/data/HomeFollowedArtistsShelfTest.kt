package com.music.bitchord.data

import com.music.bitchord.data.model.ShelfItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeFollowedArtistsShelfTest {
    private fun artist(id: String, title: String = id) = ShelfItem(
        title = title,
        subtitle = "Artist channel",
        thumbnailUrl = "https://example.test/$id.jpg",
        videoId = null,
        browseId = id,
    )

    @Test
    fun keepsOnlyUniqueArtistChannelsInProviderOrder() {
        val items = listOf(
            artist("UC-first", "First artist"),
            artist("MPREb-album", "An album"),
            artist("UC-second", "Second artist"),
            artist("UC-first", "Duplicate first artist"),
            ShelfItem(
                title = "Video",
                subtitle = "Artist",
                thumbnailUrl = null,
                videoId = "video-id",
                browseId = "UC-video",
                isVideo = true,
            ),
            artist("VL-playlist", "A playlist"),
            artist("UC-third", "Third artist"),
        )

        val actual = homeFollowedArtistShelfItems(items)

        assertEquals(
            listOf("UC-first", "UC-second", "UC-third"),
            actual.map { it.browseId },
        )
        assertEquals("First artist", actual.first().title)
        assertEquals("https://example.test/UC-second.jpg", actual[1].thumbnailUrl)
    }

    @Test
    fun capsTheShelfWithoutReorderingProviderResults() {
        val actual = homeFollowedArtistShelfItems(
            (0 until 30).map { artist("UC-artist-$it") },
        )

        assertEquals(NEW_FOLLOWED_ARTISTS_SHELF_LIMIT, actual.size)
        assertEquals("UC-artist-0", actual.first().browseId)
        assertEquals("UC-artist-17", actual.last().browseId)
    }

    @Test
    fun emptyOrNonArtistFeedsProduceNoItems() {
        assertTrue(homeFollowedArtistShelfItems(emptyList()).isEmpty())
        assertTrue(
            homeFollowedArtistShelfItems(
                listOf(artist("MPREb-album"), artist("VL-playlist")),
            ).isEmpty(),
        )
    }
}
