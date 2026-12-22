package com.music.bitchord.desktop

import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertFailsWith

class DesktopSpotifyPlaylistSnapshotTest {
    private fun song(id: String) = Song(
        videoId = id,
        title = "Track $id",
        artist = "Spotify artist",
        thumbnailUrl = null,
    )

    private fun initial() = DesktopCollection(
        browseId = "spotify:playlist:test-playlist",
        title = "Spotify test playlist",
        subtitle = "Spotify",
        thumbnailUrl = null,
        type = BrowseType.PLAYLIST,
        songs = emptyList(),
    )

    @Test
    fun `collects incremental pages and concurrent per-track match updates without losing rows`() = runBlocking {
        val loaded = loadSpotifyPlaylistSnapshot(initial()) { applyUpdate ->
            applyUpdate { it.copy(songs = listOf(song("pending-a"), song("pending-b")), loading = false) }
            applyUpdate { it.copy(songs = listOf(song("pending-a"), song("pending-b"), song("pending-c"))) }
            coroutineScope {
                val first = async(Dispatchers.Default) {
                    applyUpdate { page ->
                        page.copy(songs = page.songs.toMutableList().also { it[0] = song("matched-a") })
                    }
                }
                val second = async(Dispatchers.Default) {
                    applyUpdate { page ->
                        page.copy(songs = page.songs.toMutableList().also { it[1] = song("matched-b") })
                    }
                }
                val third = async(Dispatchers.Default) {
                    applyUpdate { page ->
                        page.copy(songs = page.songs.toMutableList().also { it[2] = song("matched-c") })
                    }
                }
                first.await()
                second.await()
                third.await()
            }
        }

        assertEquals(listOf("matched-a", "matched-b", "matched-c"), loaded.songs.map(Song::videoId))
        assertEquals("Spotify test playlist", loaded.title)
        assertEquals(false, loaded.loading)
    }

    @Test
    fun `Spotify matching uses a fixed worker pool and preserves original row order`() = runBlocking {
        val items = (0 until 80).toList()
        val parallelism = 4
        val active = AtomicInteger()
        val peak = AtomicInteger()
        val allWorkersStarted = CompletableDeferred<Unit>()
        val results = arrayOfNulls<Int>(items.size)

        forEachIndexedBounded(items, parallelism) { index, item ->
            val activeNow = active.incrementAndGet()
            peak.updateAndGet { previous -> maxOf(previous, activeNow) }
            if (activeNow == parallelism) allWorkersStarted.complete(Unit)
            try {
                withTimeout(5_000) { allWorkersStarted.await() }
                delay((items.size - index).toLong() % 7L)
                results[index] = item * 10
            } finally {
                active.decrementAndGet()
            }
        }

        assertEquals(parallelism, peak.get())
        assertEquals(items.map { it * 10 }, results.toList())
        assertEquals(0, active.get())
    }

    @Test
    fun `cancelling Spotify matching stops workers before they claim queued tracks`() = runBlocking {
        val items = (0 until 100).toList()
        val parallelism = 4
        val started = AtomicInteger()
        val allWorkersStarted = CompletableDeferred<Unit>()
        val matching = launch {
            forEachIndexedBounded(items, parallelism) { _, _ ->
                if (started.incrementAndGet() == parallelism) allWorkersStarted.complete(Unit)
                awaitCancellation()
            }
        }

        withTimeout(5_000) { allWorkersStarted.await() }
        matching.cancelAndJoin()

        assertEquals(parallelism, started.get())
    }

    @Test
    fun `Spotify playlist batches preserve order and report completed progress`() = runBlocking {
        val written = mutableListOf<List<Int>>()
        val progress = mutableListOf<Int>()
        val completed = writeSpotifyPlaylistBatches(
            items = listOf(1, 2, 3, 4, 5),
            batchSize = 2,
            writeBatch = { written += it },
            onProgress = { progress += it },
        )

        assertEquals(listOf(listOf(1, 2), listOf(3, 4), listOf(5)), written)
        assertEquals(listOf(2, 4, 5), progress)
        assertEquals(5, completed)
    }

    @Test
    fun `Spotify playlist batch failure reports only fully completed earlier batches`() = runBlocking {
        val failure = IOException("second batch rejected")
        val written = mutableListOf<List<Int>>()
        val thrown = assertFailsWith<SpotifyPlaylistBatchWriteException> {
            writeSpotifyPlaylistBatches(
                items = listOf(1, 2, 3, 4, 5),
                batchSize = 2,
                writeBatch = { batch ->
                    written += batch
                    if (batch.first() == 3) throw failure
                },
            )
        }

        assertEquals(listOf(listOf(1, 2), listOf(3, 4)), written)
        assertEquals(2, thrown.completedCount)
        assertSame(failure, thrown.cause)
    }

    @Test
    fun `Spotify playlist batch cancellation is rethrown after earlier batches have succeeded`() = runBlocking {
        val cancelled = CancellationException("second batch upload cancelled")
        val attempted = mutableListOf<List<Int>>()
        var calls = 0
        val thrown = assertFailsWith<CancellationException> {
            writeSpotifyPlaylistBatches(
                items = listOf(1, 2, 3, 4, 5),
                batchSize = 2,
                writeBatch = { batch ->
                    attempted += batch
                    calls++
                    if (calls == 2) throw cancelled
                },
            )
        }

        assertEquals(listOf(listOf(1, 2), listOf(3, 4)), attempted)
        assertSame(cancelled, thrown)
    }

    @Test
    fun `Spotify API result wrapper preserves ordinary errors`() = runBlocking {
        val failure = IOException("Spotify API unavailable")
        val result = spotifyResult<String> { throw failure }
        assertSame(failure, result.exceptionOrNull())
    }

    @Test
    fun `Spotify API result wrapper propagates coroutine cancellation`() {
        val cancelled = CancellationException("Spotify request cancelled")
        val thrown = assertFailsWith<CancellationException> {
            runBlocking {
                spotifyResult<String> { throw cancelled }
            }
        }
        assertSame(cancelled, thrown)
    }

    @Test
    fun `an ordinary Spotify match failure remains an unresolved track`() = runBlocking {
        val failure = spotifyValueOrNull<Song> { throw IOException("match unavailable") }
        assertEquals(null, failure)
    }

    @Test
    fun `Spotify lookups propagate coroutine cancellation`() {
        val cancelled = CancellationException("lookup cancelled")
        val thrown = assertFailsWith<CancellationException> {
            runBlocking {
                spotifyValueOrNull<Song> { throw cancelled }
            }
        }
        assertSame(cancelled, thrown)
    }

    @Test
    fun `a session switch during Spotify matching aborts the partial snapshot`() {
        var sameSession = true
        val thrown = assertFailsWith<IllegalStateException> {
            runBlocking {
                loadSpotifyPlaylistSnapshot(
                    initial = initial(),
                    verifyContext = { check(sameSession) { "session changed" } },
                ) { applyUpdate ->
                    applyUpdate { it.copy(songs = listOf(song("pending-a")), loading = false) }
                    sameSession = false
                    applyUpdate { it.copy(songs = listOf(song("matched-a"))) }
                }
            }
        }
        assertEquals("session changed", thrown.message)
    }

    @Test
    fun `failed Spotify resolution never returns a partial collection snapshot`() {
        val failure = IOException("Spotify match service unavailable")
        val thrown = assertFailsWith<IOException> {
            runBlocking {
                loadSpotifyPlaylistSnapshot(initial()) { applyUpdate ->
                    applyUpdate { it.copy(songs = listOf(song("pending-a")), loading = false) }
                    throw failure
                }
            }
        }
        assertSame(failure, thrown)
    }
}
