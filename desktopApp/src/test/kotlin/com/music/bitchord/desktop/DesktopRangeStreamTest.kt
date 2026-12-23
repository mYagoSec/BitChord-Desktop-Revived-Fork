package com.music.bitchord.desktop

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The reader exists because Google's media servers will not hand over a whole file, so the server
 * here behaves the way theirs does.
 */
class DesktopRangeStreamTest {

    private val body = ByteArray(300_000) { (it % 251).toByte() }

    /** The largest span this server will serve at once, as googlevideo has one. */
    private val allowance = 64 * 1024

    private fun serve(
        block: (url: String, requested: MutableList<String>) -> Unit,
    ) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val requested = CopyOnWriteArrayList<String>()
        server.createContext("/media") { exchange ->
            val range = exchange.requestHeaders.getFirst("Range")
            requested += range ?: "(none)"
            val match = Regex("bytes=(\\d+)-(\\d+)").find(range.orEmpty())
            if (match == null) {
                // No range at all: the whole file, which is what is refused.
                exchange.sendResponseHeaders(403, -1)
                exchange.close()
                return@createContext
            }
            val from = match.groupValues[1].toInt()
            val to = minOf(match.groupValues[2].toInt(), body.size - 1)
            if (to - from + 1 > allowance || from >= body.size) {
                exchange.sendResponseHeaders(403, -1)
                exchange.close()
                return@createContext
            }
            val slice = body.copyOfRange(from, to + 1)
            exchange.responseHeaders.add("Cache-Control", "public, max-age=3600")
            exchange.responseHeaders.add("Content-Range", "bytes $from-$to/${body.size}")
            exchange.sendResponseHeaders(206, slice.size.toLong())
            exchange.responseBody.use { it.write(slice) }
        }
        server.start()
        try {
            block("http://127.0.0.1:${server.address.port}/media", requested)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `range cache counters belong to the trace that used each stream`() = serve { url, requested ->
        val directory = Files.createTempDirectory("bitchord-range-diagnostics")
        val cache = DesktopAudioCache(directory)
        val initialTrace = DesktopPlaybackTrace(1, System.nanoTime())
        val cachedTrace = DesktopPlaybackTrace(2, System.nanoTime())
        try {
            val first = DesktopRangeStream(
                url,
                windowBytes = 32 * 1024,
                cacheIdentity = "diagnostic-isolation",
                cache = cache,
                diagnosticsBinding = DesktopPlaybackDiagnosticsBinding(initialTrace),
            )
            assertEquals(16, first.read(ByteArray(16), 16))
            first.close()

            val cached = DesktopRangeStream(
                url,
                windowBytes = 32 * 1024,
                cacheIdentity = "diagnostic-isolation",
                cache = cache,
                diagnosticsBinding = DesktopPlaybackDiagnosticsBinding(cachedTrace),
            )
            assertEquals(16, cached.read(ByteArray(16), 16))
            cached.close()

            assertEquals(0L, initialTrace.snapshotCounts().rangeCacheHits)
            assertEquals(1L, initialTrace.snapshotCounts().rangeCacheMisses)
            assertEquals(1L, cachedTrace.snapshotCounts().rangeCacheHits)
            assertEquals(0L, cachedTrace.snapshotCounts().rangeCacheMisses)
            assertEquals(1, requested.size, "the second playback should read the cached range")
        } finally {
            cache.clear()
            Files.deleteIfExists(directory)
        }
    }

    @Test
    fun `prefetched cache activity transfers when the deck is promoted`() = serve { url, requested ->
        val directory = Files.createTempDirectory("bitchord-prefetched-diagnostics")
        val cache = DesktopAudioCache(directory)
        val binding = DesktopPlaybackDiagnosticsBinding()
        try {
            val prepared = DesktopRangeStream(
                url,
                windowBytes = 32 * 1024,
                cacheIdentity = "prefetch-transfer",
                cache = cache,
                diagnosticsBinding = binding,
            )
            assertEquals(16, prepared.read(ByteArray(16), 16))
            prepared.close()

            // No click trace exists while the deck is being prepared.
            val trace = DesktopPlaybackTrace(3, System.nanoTime())
            binding.attach(trace)
            assertEquals(0L, trace.snapshotCounts().rangeCacheHits)
            assertEquals(1L, trace.snapshotCounts().rangeCacheMisses)

            // The same deck binding continues to attribute its future disk-cache hits.
            val promoted = DesktopRangeStream(
                url,
                windowBytes = 32 * 1024,
                cacheIdentity = "prefetch-transfer",
                cache = cache,
                diagnosticsBinding = binding,
            )
            assertEquals(16, promoted.read(ByteArray(16), 16))
            promoted.close()
            assertEquals(1L, trace.snapshotCounts().rangeCacheHits)
            assertEquals(1L, trace.snapshotCounts().rangeCacheMisses)
            assertEquals(0L, trace.snapshotCounts().rangeCacheBypasses)
            assertEquals(1, requested.size)
        } finally {
            cache.clear()
            Files.deleteIfExists(directory)
        }
    }

    @Test
    fun `stalled response body retries the same range`() {
        val requests = AtomicInteger()
        val executor = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { this.executor = executor }
        server.createContext("/audio") { exchange ->
            try {
                val attempt = requests.incrementAndGet()
                val slice = body.copyOfRange(0, 4096)
                exchange.responseHeaders.add("Content-Range", "bytes 0-4095/${body.size}")
                exchange.sendResponseHeaders(206, slice.size.toLong())
                if (attempt == 1) {
                    exchange.responseBody.write(slice, 0, 1)
                    exchange.responseBody.flush()
                    Thread.sleep(3_000)
                } else exchange.responseBody.use { it.write(slice) }
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } finally {
                exchange.close()
            }
        }
        server.start()
        try {
            val stream = DesktopRangeStream("http://127.0.0.1:${server.address.port}/audio",
                windowBytes = 4096, requestTimeoutMs = 800)
            val buffer = ByteArray(16)
            assertEquals(buffer.size, stream.read(buffer, buffer.size))
            assertContentEquals(body.copyOf(16), buffer)
            assertEquals(2, requests.get())
            assertNull(stream.failure)
        } finally {
            server.stop(0)
            executor.shutdownNow()
        }
    }

    @Test
    fun `persistent gateway errors are retained as read failures`() {
        val requests = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/audio") { exchange ->
            requests.incrementAndGet()
            exchange.sendResponseHeaders(503, -1)
            exchange.close()
        }
        server.start()
        try {
            val stream = DesktopRangeStream("http://127.0.0.1:${server.address.port}/audio")
            assertEquals(-1, stream.read(ByteArray(16), 16))
            assertEquals(2, requests.get())
            assertEquals("Audio range request returned HTTP 503", stream.failure?.message)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `a CDN refusal at the next megabyte is reported and retained as a read failure`() {
        val requested = CopyOnWriteArrayList<String>()
        val refused = CopyOnWriteArrayList<Pair<String, Int>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/audio") { exchange ->
            requested += exchange.requestHeaders.getFirst("Range").orEmpty()
            exchange.sendResponseHeaders(403, -1)
            exchange.close()
        }
        server.start()
        val url = "http://127.0.0.1:${server.address.port}/audio"
        try {
            val stream = DesktopRangeStream(
                url,
                windowBytes = 64 * 1024,
                cache = null,
                onPlaybackRefused = { refusedUrl, status -> refused += refusedUrl to status },
            )
            stream.seek(1_048_576L)

            assertEquals(-1, stream.read(ByteArray(16), 16))
            assertEquals(listOf(url to 403), refused)
            assertEquals("Audio range request returned HTTP 403", stream.failure?.message)
            val rangeFailure = stream.failure as DesktopRangeRequestFailure
            assertEquals(403, rangeFailure.statusCode)
            assertEquals(1_048_576L, rangeFailure.offset)
            assertEquals(DesktopRangeRequestSource.ON_DEMAND, rangeFailure.requestSource)
            assertEquals(1, rangeFailure.attempt)
            assertEquals(
                "range-http-403-source-on-demand-offset-1048576-attempt-1",
                desktopDecoderFailureSummary(rangeFailure),
            )
            assertEquals(listOf("bytes=1048576-1114111"), requested)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `a prefetched CDN refusal is reused and reported once`() {
        val requested = CopyOnWriteArrayList<String>()
        val refused = CopyOnWriteArrayList<Pair<String, Int>>()
        val windowBytes = 64 * 1024
        val totalBytes = windowBytes * 4
        val firstWindow = ByteArray(windowBytes) { (it % 251).toByte() }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/audio") { exchange ->
            val range = exchange.requestHeaders.getFirst("Range").orEmpty()
            requested += range
            val start = Regex("bytes=(\\d+)-(\\d+)").find(range)?.groupValues?.get(1)?.toIntOrNull()
            if (start == 0) {
                exchange.responseHeaders.add("Content-Range", "bytes 0-${windowBytes - 1}/$totalBytes")
                exchange.sendResponseHeaders(206, firstWindow.size.toLong())
                exchange.responseBody.use { it.write(firstWindow) }
            } else {
                exchange.sendResponseHeaders(403, -1)
                exchange.close()
            }
        }
        server.start()
        val url = "http://127.0.0.1:${server.address.port}/audio"
        val stream = DesktopRangeStream(
            url,
            windowBytes = windowBytes,
            cache = null,
            prefetchNext = true,
            onPlaybackRefused = { refusedUrl, status -> refused += refusedUrl to status },
        )
        try {
            val buffer = ByteArray(16)
            assertEquals(buffer.size, stream.read(buffer, buffer.size))

            // Wait until the prefetch request is visible. Its future must already be published,
            // so the following seek consumes that response instead of requesting the range again.
            val nextRange = "bytes=$windowBytes-${windowBytes * 2 - 1}"
            val deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(2)
            while (nextRange !in requested && System.nanoTime() < deadline) Thread.sleep(5)
            assertTrue(nextRange in requested, "expected the next range to prefetch")
            while (refused.isEmpty() && System.nanoTime() < deadline) Thread.sleep(5)
            assertEquals(
                listOf(url to 403),
                refused.toList(),
                "the failed future range must be reported while the current window is still readable",
            )

            stream.seek(windowBytes.toLong())
            assertEquals(-1, stream.read(buffer, buffer.size))
            assertEquals(
                listOf("bytes=0-${windowBytes - 1}", nextRange),
                requested.toList(),
                "the prefetched 403 must be reused rather than issuing the same range twice",
            )
            assertEquals(listOf(url to 403), refused.toList())
            assertEquals("Audio range request returned HTTP 403", stream.failure?.message)
            val rangeFailure = stream.failure as DesktopRangeRequestFailure
            assertEquals(403, rangeFailure.statusCode)
            assertEquals(windowBytes.toLong(), rangeFailure.offset)
            assertEquals(DesktopRangeRequestSource.PREFETCH, rangeFailure.requestSource)
            assertEquals(1, rangeFailure.attempt)
            assertEquals(
                "range-http-403-source-prefetch-offset-${windowBytes}-attempt-1",
                desktopDecoderFailureSummary(rangeFailure),
            )
        } finally {
            stream.close()
            server.stop(0)
        }
    }

    @Test
    fun timedOutPrefetchedRangeIsRetriedBeforeTheCurrentWindowIsConsumed() {
        val windowBytes = 64 * 1024
        val totalBytes = windowBytes * 4
        val audioBody = ByteArray(totalBytes) { (it % 251).toByte() }
        val requests = CopyOnWriteArrayList<String>()
        val nextAttempts = AtomicInteger()
        val executor = java.util.concurrent.Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            this.executor = executor
        }
        server.createContext("/audio") { exchange ->
            try {
                val range = exchange.requestHeaders.getFirst("Range").orEmpty()
                requests += range
                val match = Regex("""bytes=(\d+)-(\d+)""").find(range)
                if (match == null) {
                    exchange.sendResponseHeaders(403, -1)
                    exchange.close()
                    return@createContext
                }
                val from = match.groupValues[1].toInt()
                val requestedEnd = match.groupValues[2].toInt()
                val end = minOf(requestedEnd, audioBody.lastIndex)
                val slice = audioBody.copyOfRange(from, end + 1)
                exchange.responseHeaders.set("Content-Range", "bytes $from-$end/$totalBytes")
                exchange.responseHeaders.set("Accept-Ranges", "bytes")
                exchange.sendResponseHeaders(206, slice.size.toLong())
                val attempt = if (from == windowBytes) nextAttempts.incrementAndGet() else 0
                if (attempt == 1) {
                    exchange.responseBody.write(slice, 0, 1)
                    exchange.responseBody.flush()
                    Thread.sleep(1_200)
                    runCatching { exchange.responseBody.write(slice, 1, slice.size - 1) }
                } else {
                    exchange.responseBody.use { it.write(slice) }
                }
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } finally {
                exchange.close()
            }
        }
        server.start()
        val url = "http://127.0.0.1:" + server.address.port + "/audio"
        val stream = DesktopRangeStream(
            url,
            windowBytes = windowBytes,
            cache = null,
            requestTimeoutMs = 350,
            prefetchNext = true,
        )
        try {
            val buffer = ByteArray(16)
            assertEquals(16, stream.read(buffer, buffer.size))
            assertContentEquals(audioBody.copyOf(16), buffer)
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3)
            while (nextAttempts.get() < 2 && System.nanoTime() < deadline) Thread.sleep(5)
            assertEquals(2, nextAttempts.get(), "the timed-out speculative request should be retried")
            assertEquals(2, requests.count { it.startsWith("bytes=" + windowBytes + "-") })

            stream.seek(windowBytes.toLong())
            val started = System.nanoTime()
            assertEquals(16, stream.read(buffer, buffer.size))
            val waitMs = (System.nanoTime() - started) / 1_000_000L
            assertTrue(waitMs < 500L, "the retried prefetch should be ready; waited " + waitMs + "ms")
            assertContentEquals(audioBody.copyOfRange(windowBytes, windowBytes + 16), buffer)
            assertEquals(2, requests.count { it.startsWith("bytes=" + windowBytes + "-") })
            assertNull(stream.failure)
        } finally {
            stream.close()
            server.stop(0)
            executor.shutdownNow()
        }
    }

    @Test
    fun `reads a whole file a window at a time`() = serve { url, requested ->
        val stream = DesktopRangeStream(url, windowBytes = 32 * 1024)
        val collected = ArrayList<Byte>(body.size)
        val buffer = ByteArray(8192)
        while (true) {
            val taken = stream.read(buffer, buffer.size)
            if (taken <= 0) break
            repeat(taken) { collected += buffer[it] }
        }
        assertContentEquals(body, collected.toByteArray())
        assertEquals(body.size.toLong(), stream.length)
        // Every request was bounded: this server, like Google's, refuses anything else, and a
        // reader that asked for the file in one go would have collected nothing at all.
        assertTrue(requested.all { it.startsWith("bytes=") })
    }

    @Test
    fun `a seek forward fetches the window it lands in`() = serve { url, requested ->
        val stream = DesktopRangeStream(url, windowBytes = 32 * 1024)
        val buffer = ByteArray(16)
        stream.read(buffer, buffer.size)
        requested.clear()

        stream.seek(200_000)
        val taken = stream.read(buffer, buffer.size)
        assertEquals(16, taken)
        assertContentEquals(body.copyOfRange(200_000, 200_016), buffer)
        // One request, for the window containing the target rather than for everything between here
        // and there.
        assertEquals(1, requested.size)
    }

    @Test
    fun `a read inside the window already held costs no request`() = serve { url, requested ->
        val stream = DesktopRangeStream(url, windowBytes = 32 * 1024)
        val buffer = ByteArray(1024)
        stream.read(buffer, buffer.size)
        val after = requested.size
        repeat(8) { stream.read(buffer, buffer.size) }
        assertEquals(after, requested.size)
    }

    @Test
    fun `the end of the file is the end of the stream`() = serve { url, _ ->
        val stream = DesktopRangeStream(url, windowBytes = 32 * 1024)
        stream.seek(body.size.toLong())
        assertEquals(-1, stream.read(ByteArray(16), 16))
    }

    @Test
    fun `reopening and seeking reuse only requested cached spans`() = serve { url, requested ->
        val first = DesktopRangeStream(url, windowBytes = 32 * 1024)
        val buffer = ByteArray(16)
        first.read(buffer, buffer.size)
        first.seek(200_000); first.read(buffer, buffer.size)
        val count = requested.size
        val replay = DesktopRangeStream(url, windowBytes = 32 * 1024)
        replay.read(buffer, buffer.size)
        replay.seek(200_000); replay.read(buffer, buffer.size)
        assertContentEquals(body.copyOfRange(200_000, 200_016), buffer)
        assertEquals(count, requested.size)
        replay.seek(100_000); replay.read(buffer, buffer.size)
        assertEquals(count + 1, requested.size)
    }

    @Test
    fun `authenticated requests and expired signed URLs count as cache bypasses`() = serve { url, requested ->
        val authTrace = DesktopPlaybackTrace(4, System.nanoTime())
        val authBinding = DesktopPlaybackDiagnosticsBinding(authTrace)
        repeat(2) {
            DesktopRangeStream(
                url,
                headers = mapOf("Authorization" to "Bearer test-only"),
                windowBytes = 32 * 1024,
                diagnosticsBinding = authBinding,
            ).read(ByteArray(16), 16)
        }
        assertEquals(2, requested.size)
        assertEquals(2L, authTrace.snapshotCounts().rangeCacheBypasses)
        assertEquals(0L, authTrace.snapshotCounts().rangeCacheMisses)

        val expiredTrace = DesktopPlaybackTrace(5, System.nanoTime())
        val expiredBinding = DesktopPlaybackDiagnosticsBinding(expiredTrace)
        repeat(2) {
            DesktopRangeStream("$url?expire=1", windowBytes = 32 * 1024, diagnosticsBinding = expiredBinding)
                .read(ByteArray(16), 16)
        }
        assertEquals(4, requested.size)
        assertEquals(2L, expiredTrace.snapshotCounts().rangeCacheBypasses)
        assertEquals(0L, expiredTrace.snapshotCounts().rangeCacheMisses)
    }

    @Test
    fun `rendition namespace changes never reuse older bytes`() = serve { url, requested ->
        DesktopRangeStream(url, windowBytes = 32 * 1024, cacheIdentity = "song|opus").read(ByteArray(16), 16)
        DesktopRangeStream(url, windowBytes = 32 * 1024, cacheIdentity = "song|flac").read(ByteArray(16), 16)
        assertEquals(2, requested.size)
    }

    @Test
    fun `a server that ignores ranges is still read`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val whole = ByteArray(4_096) { (it % 97).toByte() }
        server.createContext("/media") { exchange ->
            // No Content-Range, the whole body: an ordinary source that does not do partial
            // responses.
            exchange.sendResponseHeaders(200, whole.size.toLong())
            exchange.responseBody.use { it.write(whole) }
        }
        server.start()
        val seen = AtomicReference<ByteArray>()
        try {
            val stream = DesktopRangeStream("http://127.0.0.1:${server.address.port}/media")
            val buffer = ByteArray(whole.size)
            val taken = stream.read(buffer, buffer.size)
            seen.set(buffer.copyOf(taken))
        } finally {
            server.stop(0)
        }
        assertContentEquals(whole, seen.get())
    }

    @Test
    fun `null cache streams are counted as bypasses, not misses`() = serve { url, requested ->
        val trace = DesktopPlaybackTrace(6, System.nanoTime())
        val binding = DesktopPlaybackDiagnosticsBinding(trace)
        val first = DesktopRangeStream(url, windowBytes = 32 * 1024, cache = null, diagnosticsBinding = binding)
        val buffer = ByteArray(16)
        assertEquals(16, first.read(buffer, buffer.size))
        assertContentEquals(body.copyOf(16), buffer)

        val second = DesktopRangeStream(url, windowBytes = 32 * 1024, cache = null, diagnosticsBinding = binding)
        assertEquals(16, second.read(buffer, buffer.size))
        assertEquals(2, requested.size)
        assertTrue(requested.all { it.startsWith("bytes=") })
        assertEquals(2L, trace.snapshotCounts().rangeCacheBypasses)
        assertEquals(0L, trace.snapshotCounts().rangeCacheMisses)
    }

    @Test
    fun `prefetchNext reads across multiple windows cleanly`() = serve { url, requested ->
        val stream = DesktopRangeStream(url, windowBytes = 32 * 1024, cache = null, prefetchNext = true)
        try {
            val collected = ArrayList<Byte>(body.size)
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val taken = stream.read(buffer, buffer.size)
                if (taken <= 0) break
                repeat(taken) { collected += buffer[it] }
            }
            assertContentEquals(body, collected.toByteArray())
            assertTrue(requested.isNotEmpty())
        } finally {
            stream.close()
        }
    }

    @Test
    fun `prefetch starts the next audio range before the current window is consumed`() = serve { url, requested ->
        val windowBytes = 64 * 1024
        val stream = DesktopRangeStream(
            url,
            windowBytes = windowBytes,
            cache = null,
            prefetchNext = true,
        )
        try {
            val buffer = ByteArray(16)
            assertEquals(buffer.size, stream.read(buffer, buffer.size))
            assertContentEquals(body.copyOf(buffer.size), buffer)

            // The listener is still at byte 16, but the next range must already be in flight.
            val nextRange = "bytes=${windowBytes}-${windowBytes * 2 - 1}"
            val deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(2)
            while (nextRange !in requested && System.nanoTime() < deadline) Thread.sleep(5)
            assertTrue(nextRange in requested, "expected the next range to prefetch while the first was still active")
            assertEquals(buffer.size.toLong(), stream.position())

            stream.seek(windowBytes.toLong())
            assertEquals(buffer.size, stream.read(buffer, buffer.size))
            assertContentEquals(body.copyOfRange(windowBytes, windowBytes + buffer.size), buffer)
            assertEquals(2, requested.size, "the prefetched range should be reused, not requested again")
        } finally {
            stream.close()
        }
    }

    @Test
    fun `null cache accepts 1 MiB video window`() {
        val stream = DesktopRangeStream(
            "http://127.0.0.1:1/video",
            windowBytes = DesktopWindowedAvio.VIDEO_WINDOW_BYTES,
            cache = null,
            prefetchNext = true,
        )
        stream.close()
    }
}
