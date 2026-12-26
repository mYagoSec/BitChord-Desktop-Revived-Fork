package com.music.bitchord.data

import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeRecentlyPlayedShelfTest {
    private fun song(id: String, title: String = id) = Song(
        videoId = id,
        title = title,
        artist = "Artist",
        thumbnailUrl = "https://example.test/$id.jpg",
    )

    @Test
    fun keepsTheNewestFirstOrderAndDeduplicatesTracks() {
        val items = homeRecentlyPlayedShelfItems(
            listOf(
                song("latest", "Latest play"),
                song("previous", "Previous play"),
                song("latest", "Older repeat of latest"),
                song("oldest", "Oldest play"),
            ),
        )

        assertEquals(listOf("latest", "previous", "oldest"), items.map { it.videoId })
        assertEquals("Latest play", items.first().title)
        assertEquals("https://example.test/previous.jpg", items[1].thumbnailUrl)
    }

    @Test
    fun homeRecapShowsUpToSeventyTwoUniqueTracks() {
        val items = homeRecentlyPlayedShelfItems(
            (0 until 90).map { song("track-$it") },
        )

        assertEquals(72, items.size)
        assertEquals("track-0", items.first().videoId)
        assertEquals("track-71", items.last().videoId)
        assertTrue(items.all { it.browseId == null })
    }

    @Test
    fun emptyHistoryProducesNoRecapItems() {
        assertTrue(homeRecentlyPlayedShelfItems(emptyList()).isEmpty())
    }
}
