package com.music.bitchord.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopArtworkNetworkTest {

    @Test
    fun cancellingAnOffscreenArtworkLoadAbortsTheHttpRequestPromptly() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setBody("thumbnail-bytes")
                .setBodyDelay(10, TimeUnit.SECONDS),
        )
        server.start()
        val client = OkHttpClient.Builder()
            .callTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        val pending = async(Dispatchers.IO) {
            fetchEncodedArtwork(client, server.url("/cover").toString())
        }
        try {
            assertNotNull(server.takeRequest(2, TimeUnit.SECONDS))
            delay(100)
            val startedAt = System.nanoTime()
            pending.cancelAndJoin()
            val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L
            assertTrue(
                elapsedMs < 3_000L,
                "offscreen artwork cancellation took ${elapsedMs}ms",
            )
        } finally {
            pending.cancelAndJoin()
            server.shutdown()
        }
    }
}
