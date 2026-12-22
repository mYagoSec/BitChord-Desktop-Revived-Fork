package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPlaylistAccountContextTest {
    private val expected = DesktopPlaylistAccountContext(
        accountId = "account-a",
        profileId = "profile-a",
        signedIn = true,
    )

    @Test
    fun `same account profile and sign-in state matches`() {
        assertTrue(desktopPlaylistAccountContextMatches(expected, expected.copy()))
    }

    @Test
    fun `account changes invalidate an in-flight playlist refresh`() {
        assertFalse(
            desktopPlaylistAccountContextMatches(expected, expected.copy(accountId = "account-b")),
        )
    }

    @Test
    fun `profile changes invalidate an in-flight playlist refresh`() {
        assertFalse(
            desktopPlaylistAccountContextMatches(expected, expected.copy(profileId = "profile-b")),
        )
    }

    @Test
    fun `sign-in state changes invalidate an in-flight playlist refresh`() {
        assertFalse(
            desktopPlaylistAccountContextMatches(expected, expected.copy(signedIn = false)),
        )
    }
}
