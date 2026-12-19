package com.music.bitchord.data.innertube

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackRefusalWarmupTest {

    @Test
    fun `refusal bursts share one in-flight recovery resolve`() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val attempts = AtomicInteger()
        val warmup = PlaybackRefusalWarmup(
            scope = this,
            resolve = { videoId, timeoutMs ->
                assertEquals("track-id", videoId)
                assertEquals(12_000L, timeoutMs)
                attempts.incrementAndGet()
                started.complete(Unit)
                release.await()
            },
        )

        try {
            warmup.schedule("track-id", 12_000L)
            withTimeout(2_000L) { started.await() }
            warmup.schedule("track-id", 12_000L)
            assertEquals(1, attempts.get(), "a second refusal must share the current warm-up")
        } finally {
            release.complete(Unit)
            warmup.cancelAll()
        }
    }

    @Test
    fun `session change cancels pending recovery resolution`() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val warmup = PlaybackRefusalWarmup(
            scope = this,
            resolve = { _, _ ->
                started.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    cancelled.complete(Unit)
                }
            },
        )

        try {
            warmup.schedule("track-id", 12_000L)
            withTimeout(2_000L) { started.await() }
            warmup.cancelAll()
            withTimeout(2_000L) { cancelled.await() }
        } finally {
            warmup.cancelAll()
        }
    }
}
