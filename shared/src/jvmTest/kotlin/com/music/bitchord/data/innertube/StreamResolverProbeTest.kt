package com.music.bitchord.data.innertube

import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertEquals

class StreamResolverProbeTest {

    @Test
    fun `probe rejects a CDN refusal beyond the first megabyte`() {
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
    fun `probe accepts audio bytes beyond the first megabyte`() {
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
    fun `probe starts at the beginning when the media is shorter than the boundary`() {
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

    private fun mediaUrl(server: MockWebServer, contentLength: Long): String =
        "http://rr1.googlevideo.com:${server.port}/videoplayback?clen=$contentLength&c=IOS"

    private fun localClient(): OkHttpClient = OkHttpClient.Builder()
        .dns { listOf(InetAddress.getByName("127.0.0.1")) }
        .build()
}
