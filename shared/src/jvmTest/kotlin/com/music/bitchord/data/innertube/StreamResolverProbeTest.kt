package com.music.bitchord.data.innertube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class StreamResolverProbeTest {


    @Test
    fun `desktop NewPipe fallback keeps one retry while shared playback keeps its existing policy`() {
        assertEquals(
            StreamResolver.ExtractionRetryPolicy(maxAttempts = 2, retryDelayMs = 250L),
            StreamResolver.extractionRetryPolicy(desktopPlayback = true),
        )
        assertEquals(
            StreamResolver.ExtractionRetryPolicy(maxAttempts = 3, retryDelayMs = 1_000L),
            StreamResolver.extractionRetryPolicy(desktopPlayback = false),
        )
    }

    @Test
    fun `VISIONOS fast path remains Android-only and desktop preflights every client`() {
        assertFalse(StreamResolver.shouldPreflightProbe(VisionOsClient.CLIENT_NAME))
        assertTrue(StreamResolver.shouldPreflightProbe(VisionOsClient.CLIENT_NAME, desktopPlayback = true))
        assertTrue(StreamResolver.shouldPreflightProbe("IOS"))
        assertTrue(StreamResolver.shouldPreflightProbe("IOS", desktopPlayback = true))
    }


    @Test
    fun `probe rejects a CDN refusal beyond the first megabyte`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(403).setBody("forbidden"))
        server.start()
        try {
            val verdict = StreamResolver.probe(
                url = mediaUrl(server, contentLength = 4L * 1024 * 1024),
                client = localClient(),
            )

            assertEquals(StreamResolver.Probe.REFUSED, verdict)
            assertEquals("bytes=1048576-2097151", server.takeRequest().getHeader("Range"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `probe accepts audio bytes beyond the first megabyte`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Type", "audio/webm")
                .setBody("a".repeat(16 * 1024)),
        )
        server.start()
        try {
            val verdict = StreamResolver.probe(
                url = mediaUrl(server, contentLength = 4L * 1024 * 1024),
                client = localClient(),
            )

            assertEquals(StreamResolver.Probe.OK, verdict)
            assertEquals("bytes=1048576-2097151", server.takeRequest().getHeader("Range"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `cancelling a stalled probe aborts the HTTP request promptly`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Type", "audio/webm")
                .setBody("a".repeat(16 * 1024))
                .setBodyDelay(10, TimeUnit.SECONDS),
        )
        server.start()
        val client = localClient().newBuilder()
            .callTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        val pending = async(Dispatchers.IO) {
            StreamResolver.probe(
                url = mediaUrl(server, contentLength = 4L * 1024 * 1024),
                client = client,
            )
        }
        try {
            assertNotNull(server.takeRequest(2, TimeUnit.SECONDS))
            delay(100)
            val startedAt = System.nanoTime()
            pending.cancelAndJoin()
            val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L
            assertTrue(elapsedMs < 3_000L, "probe cancellation took ${elapsedMs}ms")
        } finally {
            pending.cancelAndJoin()
            server.shutdown()
        }
    }

    @Test
    fun `probe starts at the beginning when the media is shorter than the boundary`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Type", "audio/webm")
                .setBody("a".repeat(16 * 1024)),
        )
        server.start()
        try {
            val verdict = StreamResolver.probe(
                url = mediaUrl(server, contentLength = 512L * 1024),
                client = localClient(),
            )

            assertEquals(StreamResolver.Probe.OK, verdict)
            assertEquals("bytes=0-524287", server.takeRequest().getHeader("Range"))
        } finally {
            server.shutdown()
        }
    }


    @Test
    fun `desktop probe samples all five observed offsets with full playback windows`() = runBlocking {
        val server = rangeServer(contentLength = 5L * 1024 * 1024)
        server.start()
        try {
            assertEquals(
                StreamResolver.Probe.OK,
                StreamResolver.probeDesktop(mediaUrl(server, 5L * 1024 * 1024), localClient()),
            )
            val actual = (0 until 5).map {
                server.takeRequest(2, TimeUnit.SECONDS)?.getHeader("Range")
            }
            val expected = setOf(0L, 512L * 1024, 1024L * 1024, 3584L * 1024, 4096L * 1024)
                .map { start -> "bytes=$start-${start + 512L * 1024 - 1}" }.toSet()
            assertEquals(expected, actual.toSet())
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `desktop probe rejects a definitive refusal at the second observed offset`() = runBlocking {
        val server = rangeServer(
            contentLength = 4L * 1024 * 1024,
            refusedOffsets = setOf(512L * 1024),
        )
        server.start()
        try {
            assertEquals(
                StreamResolver.Probe.REFUSED,
                StreamResolver.probeDesktop(mediaUrl(server, 4L * 1024 * 1024), localClient()),
            )
            // A 4 MiB fixture has the initial sample plus three in-range later offsets.
            // Those later samples run concurrently, so consume every request before asserting.
            val ranges = (0 until 4).map { server.takeRequest(2, TimeUnit.SECONDS)?.getHeader("Range") }
            assertTrue("bytes=0-524287" in ranges)
            assertTrue("bytes=524288-1048575" in ranges)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `desktop probe rejects a definitive refusal at the observed 3 point 5 MiB offset`() = runBlocking {
        val server = rangeServer(
            contentLength = 5L * 1024 * 1024,
            refusedOffsets = setOf(3584L * 1024),
        )
        server.start()
        try {
            assertEquals(
                StreamResolver.Probe.REFUSED,
                StreamResolver.probeDesktop(mediaUrl(server, 5L * 1024 * 1024), localClient()),
            )
            // Initial sample plus all four independent later offsets may complete in any order.
            val ranges = (0 until 5).map { server.takeRequest(2, TimeUnit.SECONDS)?.getHeader("Range") }
                .filterNotNull()
            assertTrue("bytes=3670016-4194303" in ranges)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `slow later range samples do not hold up a playable initial stream`() = runBlocking {
        val server = rangeServer(
            contentLength = 5L * 1024 * 1024,
            delayedOffsets = setOf(512L * 1024, 1024L * 1024, 3584L * 1024, 4096L * 1024),
        )
        server.start()
        try {
            val started = System.nanoTime()
            assertEquals(
                StreamResolver.Probe.OK,
                StreamResolver.probeDesktop(mediaUrl(server, 5L * 1024 * 1024), localClient()),
            )
            val elapsedMs = (System.nanoTime() - started) / 1_000_000L
            assertTrue(elapsedMs < 2_500L, "preflight blocked for ${elapsedMs}ms")
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `desktop probe rejects a truncated sample body even when headers are valid`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Type", "audio/webm")
                .setHeader("Content-Range", "bytes 0-524287/4194304")
                .setChunkedBody("a".repeat(8 * 1024), 1024),
        )
        server.start()
        try {
            assertEquals(
                StreamResolver.Probe.UNREACHABLE,
                StreamResolver.probeDesktop(mediaUrl(server, 4L * 1024 * 1024), localClient()),
            )
            assertEquals("bytes=0-524287", server.takeRequest().getHeader("Range"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `desktop probe only samples offsets that exist for a short track`() = runBlocking {
        val server = rangeServer(contentLength = 400_000L)
        server.start()
        try {
            assertEquals(
                StreamResolver.Probe.OK,
                StreamResolver.probeDesktop(mediaUrl(server, 400_000L), localClient()),
            )
            assertEquals("bytes=0-399999", server.takeRequest().getHeader("Range"))
            assertEquals(null, server.takeRequest(100, TimeUnit.MILLISECONDS))
        } finally {
            server.shutdown()
        }
    }

    private fun rangeServer(
        contentLength: Long,
        refusedOffsets: Set<Long> = emptySet(),
        delayedOffsets: Set<Long> = emptySet(),
    ): MockWebServer = MockWebServer().apply {
        dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                val start = request.getHeader("Range")
                    ?.substringAfter("bytes=")
                    ?.substringBefore('-')
                    ?.toLongOrNull()
                    ?: return MockResponse().setResponseCode(400)
                if (start in refusedOffsets) return MockResponse().setResponseCode(403).setBody("forbidden")
                val requestedEnd = request.getHeader("Range")
                    ?.substringAfter('-')
                    ?.toLongOrNull()
                    ?: return MockResponse().setResponseCode(400)
                val end = minOf(requestedEnd, contentLength - 1)
                val response = MockResponse()
                    .setResponseCode(206)
                    .setHeader("Content-Type", "audio/webm")
                    .setHeader("Content-Range", "bytes $start-$end/$contentLength")
                    .setBody("a".repeat((end - start + 1).toInt()))
                if (start in delayedOffsets) response.setBodyDelay(5, TimeUnit.SECONDS)
                return response
            }
        }
    }

    private fun mediaUrl(server: MockWebServer, contentLength: Long): String =
        "http://rr1.googlevideo.com:${server.port}/videoplayback?clen=$contentLength&c=IOS"

    private fun localClient(): OkHttpClient = OkHttpClient.Builder()
        .dns { listOf(InetAddress.getByName("127.0.0.1")) }
        .build()
}
