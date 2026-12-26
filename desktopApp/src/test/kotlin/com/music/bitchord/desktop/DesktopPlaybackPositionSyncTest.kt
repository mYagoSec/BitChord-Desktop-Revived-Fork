package com.music.bitchord.desktop

import com.music.bitchord.playback.PlaybackPosition
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopPlaybackPositionSyncTest {
    @Test
    fun `local sample preserves sink timestamp seek identity and transport state`() {
        val position = PlaybackPosition()
        val sample = DesktopPlaybackState(
            isPlaying = true,
            positionMs = 12_345L,
            positionSampledAtNanos = 987_654_321L,
            seeks = 8,
        )

        sample.reportTo(position)

        assertEquals(12_345L, position.positionMs)
        assertEquals(987_654_321L, position.sampledAtNanos)
        assertEquals(true, position.isPlaying)
        assertEquals(8, position.seeks)
        assertTrue(position.advancing)
    }

    @Test
    fun `paused loading and decoder underrun samples stop the advancing clock`() {
        val position = PlaybackPosition()

        DesktopPlaybackState(
            isPlaying = false,
            positionMs = 1_000L,
            positionSampledAtNanos = 1L,
            seeks = 1,
        ).reportTo(position)
        assertFalse(position.advancing)

        DesktopPlaybackState(
            isPlaying = true,
            isLoading = true,
            positionMs = 2_000L,
            positionSampledAtNanos = 2L,
            seeks = 2,
        ).reportTo(position)
        assertFalse(position.advancing)

        DesktopPlaybackState(
            isPlaying = true,
            awaitingAudio = true,
            positionMs = 3_000L,
            positionSampledAtNanos = 3L,
            seeks = 3,
        ).reportTo(position)
        assertFalse(position.advancing)
        assertEquals(3_000L, position.positionMs)
        assertEquals(3L, position.sampledAtNanos)
        assertEquals(3, position.seeks)

        DesktopPlaybackState(
            isPlaying = true,
            positionMs = 4_000L,
            positionSampledAtNanos = 4L,
            seeks = 4,
        ).reportTo(position)
        assertTrue(position.advancing)
    }

    @Test
    fun `local clock yields to remote ownership and resumes with latest local sample`() = runBlocking {
        val local = MutableStateFlow(
            DesktopPlaybackState(
                isPlaying = true,
                positionMs = 1_000L,
                positionSampledAtNanos = 10L,
                seeks = 2,
            ),
        )
        val remoteActive = MutableStateFlow(false)
        val remoteOwnershipObserved = kotlinx.coroutines.CompletableDeferred<Unit>()
        val position = PlaybackPosition()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            localPlaybackPositionUpdates(
                localPlayback = local,
                remotePlaybackActive = remoteActive.onEach { active ->
                    if (active) remoteOwnershipObserved.complete(Unit)
                },
            ).collect { it.reportTo(position) }
        }

        try {
            withTimeout(1_000L) {
                while (position.positionMs != 1_000L) yield()
            }
            assertEquals(10L, position.sampledAtNanos)
            assertEquals(2, position.seeks)

            remoteActive.value = true
            withTimeout(1_000L) { remoteOwnershipObserved.await() }

            // Simulate the phone's own clock taking ownership while the desktop decoder continues
            // publishing its paused/stashed local timeline in the background.
            position.report(
                positionMs = 7_500L,
                sampledAtNanos = 75L,
                isPlaying = true,
                advancing = true,
            )
            local.value = DesktopPlaybackState(
                isPlaying = false,
                positionMs = 2_000L,
                positionSampledAtNanos = 20L,
                seeks = 3,
            )
            delay(30L)
            assertEquals(7_500L, position.positionMs)
            assertEquals(75L, position.sampledAtNanos)

            remoteActive.value = false
            withTimeout(1_000L) {
                while (position.positionMs != 2_000L) yield()
            }
            assertEquals(20L, position.sampledAtNanos)
            assertEquals(false, position.isPlaying)
            assertEquals(3, position.seeks)
            assertFalse(position.advancing)
        } finally {
            job.cancelAndJoin()
        }
    }

    @Test
    fun `remote active state suppresses every local sample until ownership returns`() = runBlocking {
        val local = MutableStateFlow(DesktopPlaybackState(positionMs = 11L))
        val remoteActive = MutableStateFlow(true)
        val position = PlaybackPosition()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            localPlaybackPositionUpdates(local, remoteActive).collect { it.reportTo(position) }
        }

        try {
            yield()
            assertEquals(0L, position.positionMs)
            local.value = DesktopPlaybackState(positionMs = 22L)
            delay(20L)
            assertEquals(0L, position.positionMs)

            remoteActive.value = false
            withTimeout(1_000L) {
                while (position.positionMs != 22L) yield()
            }
        } finally {
            job.cancelAndJoin()
        }
    }
}
