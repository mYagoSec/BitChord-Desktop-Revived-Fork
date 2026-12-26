package com.music.bitchord.desktop

import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DesktopCollectionPaginationTest {
    private fun song(id: String) = Song(
        videoId = id,
        title = "Track $id",
        artist = "Test Artist",
        thumbnailUrl = null,
    )

    private fun collection(
        songs: List<Song> = listOf(song("a")),
        continuation: String? = "page-2",
    ) = DesktopCollection(
        browseId = "VLtest",
        title = "Test playlist",
        subtitle = "Playlist",
        thumbnailUrl = null,
        type = BrowseType.PLAYLIST,
        songs = songs,
        continuation = continuation,
    )

    @Test
    fun `all continuation pages are loaded in order before the listing is returned`() = runBlocking {
        val requested = mutableListOf<String>()
        val loaded = loadCompleteCollectionListing(collection()) { token, artist ->
            assertEquals("Test Artist", artist)
            requested += token
            when (token) {
                "page-2" -> Result.success(listOf(song("b"), song("c")) to "page-3")
                "page-3" -> Result.success(listOf(song("d"), song("c")) to null)
                else -> error("Unexpected continuation: $token")
            }
        }

        assertEquals(listOf("page-2", "page-3"), requested)
        assertEquals(listOf("a", "b", "c", "d"), loaded.songs.map(Song::videoId))
        assertNull(loaded.continuation)
    }

    @Test
    fun `the same song can appear more than once when playlist entry ids differ`() = runBlocking {
        val firstEntry = song("same-audio").copy(setVideoId = "entry-one")
        val secondEntry = song("same-audio").copy(setVideoId = "entry-two")
        val initial = collection(songs = listOf(firstEntry), continuation = "page-2")

        val loaded = loadCompleteCollectionListing(initial) { token, _ ->
            assertEquals("page-2", token)
            Result.success(listOf(secondEntry) to null)
        }

        assertEquals(
            listOf("entry-one", "entry-two"),
            loaded.songs.map { it.setVideoId },
        )
        assertEquals(listOf("same-audio", "same-audio"), loaded.songs.map(Song::videoId))
    }

    @Test
    fun `a failed continuation aborts instead of returning a partial listing`() {
        val failure = IOException("temporary network failure")
        var requested = 0

        val thrown = assertFailsWith<IOException> {
            runBlocking {
                loadCompleteCollectionListing(collection()) { _, _ ->
                    requested++
                    Result.failure(failure)
                }
            }
        }

        assertSame(failure, thrown)
        assertEquals(1, requested)
    }

    @Test
    fun `a later failed page aborts after earlier pages without returning a partial listing`() {
        val failure = IOException("third-page network failure")
        val requested = mutableListOf<String>()

        val thrown = assertFailsWith<IOException> {
            runBlocking {
                loadCompleteCollectionListing(collection()) { token, _ ->
                    requested += token
                    when (token) {
                        "page-2" -> Result.success(listOf(song("b")) to "page-3")
                        "page-3" -> Result.failure(failure)
                        else -> error("Unexpected continuation: $token")
                    }
                }
            }
        }

        assertSame(failure, thrown)
        assertEquals(listOf("page-2", "page-3"), requested)
    }

    @Test
    fun `a repeated continuation token aborts before fetching it twice`() {
        var requested = 0

        val thrown = assertFailsWith<IllegalStateException> {
            runBlocking {
                loadCompleteCollectionListing(collection()) { token, _ ->
                    requested++
                    assertEquals("page-2", token)
                    Result.success(listOf(song("b")) to "page-2")
                }
            }
        }

        assertTrue(thrown.message.orEmpty().contains("repeated a continuation"))
        assertEquals(1, requested)
    }

    @Test
    fun `an account switch between pages aborts before appending the fetched page`() {
        var sameAccount = true
        var fetches = 0

        val thrown = assertFailsWith<IllegalStateException> {
            runBlocking {
                loadCompleteCollectionListing(
                    initial = collection(),
                    verifyContext = { check(sameAccount) { "account changed" } },
                ) { _, _ ->
                    fetches++
                    sameAccount = false
                    Result.success(listOf(song("b")) to null)
                }
            }
        }

        assertEquals("account changed", thrown.message)
        assertEquals(1, fetches)
    }

    @Test
    fun `a listing with no continuation does not make a page request`() = runBlocking {
        var requested = false
        val initial = collection(continuation = null)

        val loaded = loadCompleteCollectionListing(initial) { _, _ ->
            requested = true
            error("No continuation should be requested")
        }

        assertEquals(initial, loaded)
        assertEquals(false, requested)
    }
}
