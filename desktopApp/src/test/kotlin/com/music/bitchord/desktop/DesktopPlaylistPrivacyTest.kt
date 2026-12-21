package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPlaylistPrivacyTest {

    private val connectedAccount = DesktopGoogleAccount(
        accountId = "music-account",
        email = "listener@example.com",
        youtubeDataOidcSubject = "verified-oidc-subject",
    )

    @Test
    fun `labels only the three privacy values returned by the Data API`() {
        assertEquals(
            "Private",
            desktopPlaylistPrivacyLabel(DesktopYouTubeDataApi.PlaylistPrivacyStatus.PRIVATE),
        )
        assertEquals(
            "Unlisted",
            desktopPlaylistPrivacyLabel(DesktopYouTubeDataApi.PlaylistPrivacyStatus.UNLISTED),
        )
        assertEquals(
            "Public",
            desktopPlaylistPrivacyLabel(DesktopYouTubeDataApi.PlaylistPrivacyStatus.PUBLIC),
        )
        assertEquals(null, desktopPlaylistPrivacyLabel(null))
    }

    @Test
    fun `privacy lookup requires a YouTube playlist and a configured verified active account`() {
        assertTrue(
            shouldLookupDesktopPlaylistPrivacy(
                playlistId = "PL123",
                isYouTubePlaylist = true,
                activeAccount = connectedAccount,
                oauthConfigured = true,
            ),
        )
        assertFalse(
            shouldLookupDesktopPlaylistPrivacy(
                playlistId = "PL123",
                isYouTubePlaylist = false,
                activeAccount = connectedAccount,
                oauthConfigured = true,
            ),
        )
        assertFalse(
            shouldLookupDesktopPlaylistPrivacy(
                playlistId = " ",
                isYouTubePlaylist = true,
                activeAccount = connectedAccount,
                oauthConfigured = true,
            ),
        )
        assertFalse(
            shouldLookupDesktopPlaylistPrivacy(
                playlistId = "PL123",
                isYouTubePlaylist = true,
                activeAccount = null,
                oauthConfigured = true,
            ),
        )
        assertFalse(
            shouldLookupDesktopPlaylistPrivacy(
                playlistId = "PL123",
                isYouTubePlaylist = true,
                activeAccount = connectedAccount.copy(youtubeDataOidcSubject = null),
                oauthConfigured = true,
            ),
        )
        assertFalse(
            shouldLookupDesktopPlaylistPrivacy(
                playlistId = "PL123",
                isYouTubePlaylist = true,
                activeAccount = connectedAccount.copy(youtubeDataOidcSubject = "  "),
                oauthConfigured = true,
            ),
        )
        assertFalse(
            shouldLookupDesktopPlaylistPrivacy(
                playlistId = "PL123",
                isYouTubePlaylist = true,
                activeAccount = connectedAccount.copy(accountId = "  "),
                oauthConfigured = true,
            ),
        )
        assertFalse(
            shouldLookupDesktopPlaylistPrivacy(
                playlistId = "PL123",
                isYouTubePlaylist = true,
                activeAccount = connectedAccount,
                oauthConfigured = false,
            ),
        )
    }
}
