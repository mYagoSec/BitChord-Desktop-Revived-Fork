package com.music.bitchord.desktop

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopYouTubeDataAccountTest {
    @Test
    fun legacyAccountWithoutDataApiSubjectStillDeserializes() {
        val account = Json { ignoreUnknownKeys = true }.decodeFromString<DesktopGoogleAccount>(
            """{"accountId":"music-account","name":"Alice","email":"alice@example.com"}""",
        )

        assertNull(account.youtubeDataOidcSubject)
    }

    @Test
    fun verifiedIdentityBindsToCapturedAccountWithoutChangingMusicProfiles() {
        val profile = DesktopYouTubeProfile(
            profileId = "music-profile",
            name = "Alice's channel",
            pageId = "UC-music-page-id",
            dataSyncId = "music-data-sync-id",
        )
        val account = DesktopGoogleAccount(
            accountId = "captured-account",
            name = "Alice",
            email = "Alice@Example.com",
            profiles = listOf(profile),
            activeProfileId = profile.profileId,
        )
        val other = DesktopGoogleAccount(accountId = "other-account", email = "bob@example.com")
        val identity = identity()

        val updated = accountsWithYouTubeDataIdentity(
            savedAccounts = listOf(other, account),
            targetAccountId = account.accountId,
            expectedEmail = "alice@example.com",
            identity = identity,
        ) ?: error("Verified identity should be bound")

        assertNull(updated[0].youtubeDataOidcSubject)
        assertEquals("google-opaque-subject", updated[1].youtubeDataOidcSubject)
        assertEquals(profile, updated[1].profiles.single())
        assertEquals(profile.profileId, updated[1].activeProfileId)
        assertEquals("Alice@Example.com", updated[1].email)
    }

    @Test
    fun changedOrMissingTargetAccountCannotReceiveTheOAuthIdentity() {
        val target = DesktopGoogleAccount(
            accountId = "captured-account",
            email = "alice-new@example.com",
        )
        val identity = identity()

        assertNull(
            accountsWithYouTubeDataIdentity(
                listOf(target), target.accountId, "alice@example.com", identity,
            ),
        )
        assertNull(
            accountsWithYouTubeDataIdentity(
                emptyList(), "captured-account", "alice@example.com", identity,
            ),
        )
    }

    @Test
    fun unverifiedOrDifferentGoogleEmailCannotBeBound() {
        val target = DesktopGoogleAccount(accountId = "captured-account", email = "alice@example.com")

        assertNull(target.withVerifiedYouTubeDataIdentity("alice@example.com", identity(emailVerified = false)))
        assertNull(target.withVerifiedYouTubeDataIdentity("alice@example.com", identity(email = "bob@example.com")))
        assertNull(target.withVerifiedYouTubeDataIdentity("bob@example.com", identity()))
        assertNull(target.withVerifiedYouTubeDataIdentity("alice@example.com", identity(subject = " ")))
    }

    @Test
    fun existingDifferentOidcSubjectCannotBeSilentlyReplaced() {
        val target = DesktopGoogleAccount(
            accountId = "captured-account",
            email = "alice@example.com",
            youtubeDataOidcSubject = "previous-google-subject",
        )

        assertNull(target.withVerifiedYouTubeDataIdentity("alice@example.com", identity()))
        assertEquals(
            "previous-google-subject",
            target.withVerifiedYouTubeDataIdentity(
                "alice@example.com",
                identity(subject = "previous-google-subject"),
            )?.youtubeDataOidcSubject,
        )
    }

    @Test
    fun accountWithoutStoredEmailCannotBeBoundByGuessing() {
        val target = DesktopGoogleAccount(accountId = "captured-account")
        assertNull(target.withVerifiedYouTubeDataIdentity("alice@example.com", identity()))
        assertFalse(target.email.isNotBlank())
    }

    private fun identity(
        subject: String = "google-opaque-subject",
        email: String = "alice@example.com",
        emailVerified: Boolean = true,
    ) = DesktopYouTubeDataAuth.Identity(
        subject = subject,
        email = email,
        name = "Alice",
        picture = null,
        emailVerified = emailVerified,
    )
}
