package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertSame
import java.util.concurrent.CancellationException
import kotlinx.coroutines.runBlocking

class DesktopListenTogetherTest {

    @Test
    fun `server address is canonicalized before it is persisted`() {
        assertEquals(
            "https://party.example.com/base",
            DesktopListenTogether.normalizeServerUrl(" PARTY.Example.com/base/ ").getOrThrow(),
        )
        assertEquals("", DesktopListenTogether.normalizeServerUrl("  ").getOrThrow())
    }

    @Test
    fun `unsafe or ambiguous server addresses are rejected`() {
        listOf(
            "ftp://party.example.com",
            "https://user:pass@party.example.com",
            "https://party.example.com?secret=yes",
            "https://party.example.com/#fragment",
            "https://party.example.com/a/../b",
            "party example.com",
            "https://party.example.com:99999",
        ).forEach { address ->
            assertTrue(
                DesktopListenTogether.normalizeServerUrl(address).isFailure,
                "$address should not be accepted",
            )
        }
    }
    @Test
    fun `suspending result wrapper returns successful values`() = runBlocking {
        assertEquals("completed", runCatchingPreservingCancellation { "completed" }.getOrThrow())
    }

    @Test
    fun `suspending result wrapper preserves ordinary failures as results`() = runBlocking {
        val expected = IllegalStateException("request failed")
        val result = runCatchingPreservingCancellation<String> { throw expected }
        assertSame(expected, result.exceptionOrNull())
    }

    @Test
    fun `suspending result wrapper rethrows the original cancellation`() = runBlocking {
        val expected = CancellationException("request cancelled")
        var observed: CancellationException? = null

        try {
            runCatchingPreservingCancellation<String> { throw expected }
        } catch (cancelled: CancellationException) {
            observed = cancelled
        }

        assertSame(expected, observed)
    }
}
