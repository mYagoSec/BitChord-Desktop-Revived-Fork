package com.music.bitchord.data

import com.music.bitchord.data.model.HomeShelf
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
    fun appendsOnlyFollowedArtistsNotAlreadyPresentInExplore() {
        val explore = listOf(
            HomeShelf(
                title = "New albums",
                items = listOf(artist("UC-already-there"), artist("MPREb-album")),
            ),
        )
        val followed = HomeShelf(
            title = "Artists you follow",
            items = listOf(
                artist("UC-already-there", "Already in Explore"),
                artist("UC-second", "Second artist"),
                artist("UC-second", "Duplicate second artist"),
                artist("UC-third", "Third artist"),
            ),
        )

        val actual = appendFollowedArtistsShelf(explore, followed)

        assertEquals(2, actual.size)
        assertEquals("New albums", actual.first().title)
        assertEquals("Artists you follow", actual.last().title)
        assertEquals(
            listOf("UC-second", "UC-third"),
            actual.last().items.map { it.browseId },
        )
    }

    @Test
    fun optionalFollowedArtistsShelfCanBeAbsentOrFullyRedundant() {
        val explore = listOf(HomeShelf("Explore", listOf(artist("UC-same"))))

        assertEquals(explore, appendFollowedArtistsShelf(explore, null))
        assertEquals(
            explore,
            appendFollowedArtistsShelf(
                explore,
                HomeShelf("Artists you follow", listOf(artist("UC-same"))),
            ),
        )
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
