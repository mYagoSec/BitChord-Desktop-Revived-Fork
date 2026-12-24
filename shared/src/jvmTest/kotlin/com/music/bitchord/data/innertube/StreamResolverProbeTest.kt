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
    fun `desktop probe samples the five range windows seen in the Windows log`() = runBlocking {
        val server = MockWebServer()
        val total = 5L * 1024 * 1024
        val offsets = listOf(0L, 512L * 1024, 1024L * 1024, 3584L * 1024, 4096L * 1024)
        offsets.forEach { start ->
            val end = start + 512L * 1024 - 1
            server.enqueue(
                MockResponse()
                    .setResponseCode(206)
                    .setHeader("Content-Type", "audio/webm")
                    .setHeader("Content-Range", "bytes $start-$end/$total")
                    .setBody("a".repeat(512 * 1024)),
            )
        }
        server.start()
        try {
            assertEquals(
                StreamResolver.Probe.OK,
                StreamResolver.probeDesktop(mediaUrl(server, total), localClient()),
            )
            val expectedRanges = offsets.map { start ->
                "bytes=$start-$${start + 512L * 1024 - 1}"
            }
            val actualRanges = offsets.map { server.takeRequest().getHeader("Range") }
            assertEquals(expectedRanges, actualRanges)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `desktop probe rejects a refusal in the second real playback window`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Type", "audio/webm")
                .setHeader("Content-Range", "bytes 0-524287/4194304")
                .setBody("a".repeat(512 * 1024)),
        )
        server.enqueue(MockResponse().setResponseCode(403).setBody("forbidden"))
        server.start()
        try {
            assertEquals(
                StreamResolver.Probe.REFUSED,
                StreamResolver.probeDesktop(mediaUrl(server, 4L * 1024 * 1024), localClient()),
            )
            assertEquals("bytes=0-524287", server.takeRequest().getHeader("Range"))
            assertEquals("bytes=524288-1048575", server.takeRequest().getHeader("Range"))
        } finally {
            server.shutdown()
        }
    }


    @Test
    fun `desktop probe rejects a refusal at the observed 3 point 5 MiB offset`() = runBlocking {
        val server = MockWebServer()
        val total = 5L * 1024 * 1024
        val successfulOffsets = listOf(0L, 512L * 1024, 1024L * 1024)
        successfulOffsets.forEach { start ->
            val end = start + 512L * 1024 - 1
            server.enqueue(
                MockResponse()
                    .setResponseCode(206)
                    .setHeader("Content-Type", "audio/webm")
                    .setHeader("Content-Range", "bytes $start-$end/$total")
                    .setBody("a".repeat(512 * 1024)),
            )
        }
        server.enqueue(MockResponse().setResponseCode(403).setBody("forbidden"))
        server.start()
        try {
            assertEquals(
                StreamResolver.Probe.REFUSED,
                StreamResolver.probeDesktop(mediaUrl(server, total), localClient()),
            )
            val expectedRanges = listOf(0L, 512L * 1024, 1024L * 1024, 3584L * 1024).map { start ->
                "bytes=$start-${start + 512L * 1024 - 1}"
            }
            val actualRanges = expectedRanges.indices.map { server.takeRequest().getHeader("Range") }
            assertEquals(expectedRanges, actualRanges)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `desktop probe rejects a truncated range body even when it has the right headers`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Type", "audio/webm")
                .setHeader("Content-Range", "bytes 0-524287/4194304")
                .setChunkedBody("a".repeat(16 * 1024), 1024),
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
    fun `desktop probe limits itself to the windows that exist in a short track`() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Type", "audio/webm")
                .setHeader("Content-Range", "bytes 0-399999/400000")
                .setBody("a".repeat(400_000)),
        )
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

    private fun mediaUrl(server: MockWebServer, contentLength: Long): String =
        "http://rr1.googlevideo.com:${server.port}/videoplayback?clen=$contentLength&c=IOS"

    private fun localClient(): OkHttpClient = OkHttpClient.Builder()
        .dns { listOf(InetAddress.getByName("127.0.0.1")) }
        .build()
}
