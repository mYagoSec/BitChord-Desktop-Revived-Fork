package com.music.bitchord.desktop

import java.util.concurrent.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class DesktopPlaylistAccountContextTest {
    private val expected = DesktopPlaylistAccountContext(
        accountId = "account-a",
        profileId = "profile-a",
        signedIn = true,
    )

    @Test
    fun `same account profile and sign-in state matches`() {
        assertEquals(true, desktopPlaylistAccountContextMatches(expected, expected.copy()))
    }

    @Test
    fun `account changes invalidate an in-flight playlist refresh`() {
        assertEquals(false, desktopPlaylistAccountContextMatches(expected, expected.copy(accountId = "account-b")))
    }

    @Test
    fun `profile changes invalidate an in-flight playlist refresh`() {
        assertEquals(false, desktopPlaylistAccountContextMatches(expected, expected.copy(profileId = "profile-b")))
    }

    @Test
    fun `sign-in state changes invalidate an in-flight playlist refresh`() {
        assertEquals(false, desktopPlaylistAccountContextMatches(expected, expected.copy(signedIn = false)))
    }

    @Test
    fun `a deferred playlist snapshot is rejected if the account changes before library restore`() {
        var restored = false
        var current = expected
        var commits = 0
        var rejections = 0
        val pending = mutableListOf<() -> Unit>()
        val defer: (() -> Unit) -> Boolean = { action ->
            if (restored) false else {
                pending += action
                true
            }
        }

        commitPlaylistDownloadWhenReady(
            deferUntilLibraryRestored = defer,
            verifyContext = {
                check(desktopPlaylistAccountContextMatches(expected, current)) { "account context changed" }
            },
            onContextRejected = { rejections++ },
            commit = { commits++ },
        )

        assertEquals(1, pending.size)
        current = expected.copy(accountId = "account-b")
        restored = true
        pending.single().invoke()

        assertEquals(0, commits)
        assertEquals(1, rejections)
    }

    @Test
    fun `a deferred playlist snapshot commits once when its account remains selected`() {
        var restored = false
        var current = expected
        var commits = 0
        var rejections = 0
        val pending = mutableListOf<() -> Unit>()
        val defer: (() -> Unit) -> Boolean = { action ->
            if (restored) false else {
                pending += action
                true
            }
        }

        commitPlaylistDownloadWhenReady(
            deferUntilLibraryRestored = defer,
            verifyContext = {
                check(desktopPlaylistAccountContextMatches(expected, current)) { "account context changed" }
            },
            onContextRejected = { rejections++ },
            commit = { commits++ },
        )

        restored = true
        pending.single().invoke()

        assertEquals(1, commits)
        assertEquals(0, rejections)
        assertEquals(current, expected)
    }

    @Test
    fun `cancellation is not reported as an account-context rejection`() {
        val cancelled = CancellationException("cancelled")
        var rejected = 0
        val thrown = try {
            commitPlaylistDownloadWhenReady(
                deferUntilLibraryRestored = { false },
                verifyContext = { throw cancelled },
                onContextRejected = { rejected++ },
                commit = { error("must not commit") },
            )
            null
        } catch (failure: CancellationException) {
            failure
        }

        assertSame(cancelled, thrown)
        assertEquals(0, rejected)
    }
}
