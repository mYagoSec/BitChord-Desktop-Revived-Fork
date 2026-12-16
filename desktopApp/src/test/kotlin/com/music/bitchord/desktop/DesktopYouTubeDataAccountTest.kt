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
        assertNull(account.youtubeDataChannelId)
    }

    @Test
    fun currentlySelectedMusicProfileTakesPrecedenceOverAccountsSavedDefault() {
        val personal = DesktopYouTubeProfile(
            profileId = "personal",
            name = "Personal channel",
            handle = "@personal",
        )
        val brand = DesktopYouTubeProfile(
            profileId = "brand",
            name = "Brand channel",
            handle = "@brand",
            pageId = "UC-brand",
            isBrandAccount = true,
        )
        val account = DesktopGoogleAccount(
            accountId = "account",
            profiles = listOf(personal, brand),
            activeProfileId = personal.profileId,
        )

        assertEquals(brand, desktopYouTubeProfileForSelection(account, brand.profileId))
    }

    @Test
    fun selectedMusicProfileFallsBackToSavedDefaultThenFirstProfileOnlyWhenMissing() {
        val personal = DesktopYouTubeProfile(profileId = "personal", name = "Personal")
        val brand = DesktopYouTubeProfile(profileId = "brand", name = "Brand", pageId = "UC-brand")
        val account = DesktopGoogleAccount(
            accountId = "account",
            profiles = listOf(personal, brand),
            activeProfileId = brand.profileId,
        )

        assertEquals(brand, desktopYouTubeProfileForSelection(account, "stale-selection"))
        assertEquals(personal, desktopYouTubeProfileForSelection(account.copy(activeProfileId = null), "stale-selection"))
        assertNull(desktopYouTubeProfileForSelection(account.copy(profiles = emptyList()), "brand"))
    }

    @Test
    fun accountSwitcherPreservesChannelHandlesForProfileResolution() {
        val channels = DesktopAccountParser.channels(
            Json.parseToJsonElement(
                """{
                    "contents":[
                        {"accountItem":{
                            "accountName":{"simpleText":"Personal channel"},
                            "channelHandle":{"simpleText":"@personal"},
                            "pageId":"UC-personal"
                        }},
                        {"accountItem":{
                            "accountName":{"simpleText":"Brand channel"},
                            "accountByline":{"simpleText":"@brand"},
                            "datasyncIdToken":"brand-sync||session"
                        }}
                    ]
                }""",
            ),
        )

        assertEquals(2, channels.size)
        assertEquals("@personal", channels[0].subtitle)
        assertEquals("UC-personal", channels[0].pageId)
        assertEquals("@brand", channels[1].subtitle)
        assertEquals("brand-sync", channels[1].dataSyncId)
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

    @Test
    fun recaptureWithMissingAccountDetailsPreservesSavedGoogleIdentityAndPresentation() {
        val previous = DesktopGoogleAccount(
            accountId = "same-account",
            name = "Alice",
            email = "alice@example.com",
            avatar = "https://example.com/alice.png",
            sourceProfile = "browser-profile",
            youtubeDataOidcSubject = "google-opaque-subject",
            youtubeDataChannelId = "UC-saved-channel",
        )
        val profile = DesktopYouTubeProfile(profileId = "music-profile", name = "Alice")

        val updated = recapturedDesktopGoogleAccount(
            accountId = previous.accountId,
            details = null,
            profiles = listOf(profile),
            activeProfileId = profile.profileId,
            sourceProfile = null,
            previous = previous,
        )

        assertEquals("Alice", updated.name)
        assertEquals("alice@example.com", updated.email)
        assertEquals("https://example.com/alice.png", updated.avatar)
        assertEquals("browser-profile", updated.sourceProfile)
        assertEquals("google-opaque-subject", updated.youtubeDataOidcSubject)
        assertEquals("UC-saved-channel", updated.youtubeDataChannelId)
        assertEquals(listOf(profile), updated.profiles)
    }

    @Test
    fun recaptureWithSameEmailRetainsOAuthLinkButChangedEmailClearsIt() {
        val previous = DesktopGoogleAccount(
            accountId = "same-account",
            name = "Alice",
            email = "alice@example.com",
            avatar = "https://example.com/old.png",
            youtubeDataOidcSubject = "google-opaque-subject",
            youtubeDataChannelId = "UC-saved-channel",
        )
        val profiles = listOf(DesktopYouTubeProfile(profileId = "music-profile", name = "Alice"))

        val sameAccount = recapturedDesktopGoogleAccount(
            accountId = previous.accountId,
            details = com.music.bitchord.data.model.Account(
                name = "Alice Cooper",
                email = "ALICE@example.com",
                thumbnailUrl = null,
            ),
            profiles = profiles,
            activeProfileId = "music-profile",
            sourceProfile = null,
            previous = previous,
        )
        assertEquals("Alice Cooper", sameAccount.name)
        assertEquals("ALICE@example.com", sameAccount.email)
        assertEquals("https://example.com/old.png", sameAccount.avatar)
        assertEquals("google-opaque-subject", sameAccount.youtubeDataOidcSubject)
        assertEquals("UC-saved-channel", sameAccount.youtubeDataChannelId)

        val changedAccount = recapturedDesktopGoogleAccount(
            accountId = previous.accountId,
            details = com.music.bitchord.data.model.Account(
                name = "Alice",
                email = "different@example.com",
                thumbnailUrl = null,
            ),
            profiles = profiles,
            activeProfileId = "music-profile",
            sourceProfile = null,
            previous = previous,
        )
        assertEquals("different@example.com", changedAccount.email)
        assertNull(changedAccount.youtubeDataOidcSubject)
        assertNull(changedAccount.youtubeDataChannelId)
        assertNull(changedAccount.avatar)

        val changedWithMissingPresentation = recapturedDesktopGoogleAccount(
            accountId = previous.accountId,
            details = com.music.bitchord.data.model.Account(
                name = "",
                email = "different@example.com",
                thumbnailUrl = null,
            ),
            profiles = profiles,
            activeProfileId = "music-profile",
            sourceProfile = null,
            previous = previous,
        )
        assertEquals("", changedWithMissingPresentation.name)
        assertEquals("different@example.com", changedWithMissingPresentation.email)
        assertNull(changedWithMissingPresentation.avatar)
        assertNull(changedWithMissingPresentation.youtubeDataOidcSubject)
        assertNull(changedWithMissingPresentation.youtubeDataChannelId)
    }

    @Test
    fun recaptureWithBlankEmailDoesNotErasePreviouslySavedEmailOrSubject() {
        val previous = DesktopGoogleAccount(
            accountId = "same-account",
            name = "Alice",
            email = "alice@example.com",
            youtubeDataOidcSubject = "google-opaque-subject",
        )

        val updated = recapturedDesktopGoogleAccount(
            accountId = previous.accountId,
            details = com.music.bitchord.data.model.Account(
                name = "Alice Updated",
                email = "",
                thumbnailUrl = null,
            ),
            profiles = emptyList(),
            activeProfileId = null,
            sourceProfile = null,
            previous = previous,
        )

        assertEquals("Alice Updated", updated.name)
        assertEquals("alice@example.com", updated.email)
        assertEquals("google-opaque-subject", updated.youtubeDataOidcSubject)
    }


    @Test
    fun selectedDataApiChannelIsBoundToCapturedAccountAndDoesNotChangeMusicProfile() {
        val profile = DesktopYouTubeProfile(
            profileId = "music-profile",
            name = "Alice's Music channel",
            pageId = "music-page-id",
            dataSyncId = "music-data-sync-id",
        )
        val target = DesktopGoogleAccount(
            accountId = "captured-account",
            email = "alice@example.com",
            profiles = listOf(profile),
            activeProfileId = profile.profileId,
            youtubeDataOidcSubject = "alice-google-sub",
        )
        val other = DesktopGoogleAccount(
            accountId = "other-account",
            email = "bob@example.com",
            youtubeDataOidcSubject = "bob-google-sub",
        )
        val channel = DesktopYouTubeDataApi.OwnedChannel(
            id = "UC-selected-channel",
            title = "Alice's YouTube channel",
            customUrl = "@alice",
            description = null,
            thumbnailUrl = null,
        )

        val updated = accountsWithSelectedYouTubeDataChannel(
            savedAccounts = listOf(other, target),
            targetAccountId = target.accountId,
            expectedSubject = "alice-google-sub",
            channel = channel,
        ) ?: error("The channel returned by the matching OAuth identity should be selectable")

        assertNull(updated[0].youtubeDataChannelId)
        assertEquals("UC-selected-channel", updated[1].youtubeDataChannelId)
        assertEquals(listOf(profile), updated[1].profiles)
        assertEquals(profile.profileId, updated[1].activeProfileId)
        assertEquals("music-page-id", updated[1].profiles.single().pageId)
        assertEquals("music-data-sync-id", updated[1].profiles.single().dataSyncId)
    }

    @Test
    fun channelSelectionRejectsDifferentSubjectMissingAccountAndBlankChannelId() {
        val account = DesktopGoogleAccount(
            accountId = "captured-account",
            email = "alice@example.com",
            youtubeDataOidcSubject = "alice-google-sub",
        )
        val channel = DesktopYouTubeDataApi.OwnedChannel(
            id = "UC-selected-channel",
            title = "Alice",
            customUrl = null,
            description = null,
            thumbnailUrl = null,
        )
        val blankIdChannel = channel.copy(id = " ")

        assertNull(account.withSelectedYouTubeDataChannel("different-google-sub", channel))
        assertNull(account.withSelectedYouTubeDataChannel("alice-google-sub", blankIdChannel))
        assertNull(
            accountsWithSelectedYouTubeDataChannel(
                savedAccounts = listOf(account),
                targetAccountId = "missing-account",
                expectedSubject = "alice-google-sub",
                channel = channel,
            ),
        )
        assertNull(account.withSelectedYouTubeDataChannel(" ", channel))
    }

    @Test
    fun freshOwnedChannelListClearsUnavailableSelectionWithoutChoosingAnotherChannel() {
        val account = DesktopGoogleAccount(
            accountId = "captured-account",
            email = "alice@example.com",
            youtubeDataOidcSubject = "alice-google-sub",
            youtubeDataChannelId = "UC-previous-selection",
        )
        val available = DesktopYouTubeDataApi.OwnedChannel(
            id = "UC-another-owned-channel",
            title = "Another channel",
            customUrl = null,
            description = null,
            thumbnailUrl = null,
        )

        val reconciled = account.withAvailableYouTubeDataChannel(
            expectedSubject = "alice-google-sub",
            ownedChannels = listOf(available),
        ) ?: error("Matching OAuth identity should allow reconciliation")

        assertNull(reconciled.youtubeDataChannelId)
        assertEquals("UC-previous-selection", account.youtubeDataChannelId)
        assertNull(account.withAvailableYouTubeDataChannel("different-google-sub", listOf(available)))
    }


    @Test
    fun unlinkingDataApiIdentityClearsOnlyTheMatchingGrantAndChannelSelection() {
        val musicProfile = DesktopYouTubeProfile(
            profileId = "music-profile",
            name = "Alice",
            pageId = "music-page-id",
            dataSyncId = "music-data-sync-id",
        )
        val account = DesktopGoogleAccount(
            accountId = "captured-account",
            email = "alice@example.com",
            profiles = listOf(musicProfile),
            activeProfileId = musicProfile.profileId,
            youtubeDataOidcSubject = "alice-google-sub",
            youtubeDataChannelId = "UC-selected-channel",
        )
        val other = DesktopGoogleAccount(
            accountId = "other-account",
            email = "bob@example.com",
            youtubeDataOidcSubject = "bob-google-sub",
            youtubeDataChannelId = "UC-bob-channel",
        )

        val updated = accountsWithoutYouTubeDataIdentity(
            savedAccounts = listOf(account, other),
            targetAccountId = account.accountId,
            expectedSubject = "alice-google-sub",
        ) ?: error("The matching linked account should be unlinked")

        assertNull(updated[0].youtubeDataOidcSubject)
        assertNull(updated[0].youtubeDataChannelId)
        assertEquals(listOf(musicProfile), updated[0].profiles)
        assertEquals(musicProfile.profileId, updated[0].activeProfileId)
        assertEquals("music-page-id", updated[0].profiles.single().pageId)
        assertEquals("music-data-sync-id", updated[0].profiles.single().dataSyncId)
        assertEquals("bob-google-sub", updated[1].youtubeDataOidcSubject)
        assertEquals("UC-bob-channel", updated[1].youtubeDataChannelId)
    }

    @Test
    fun unlinkingRejectsMissingAccountOrChangedSubject() {
        val account = DesktopGoogleAccount(
            accountId = "captured-account",
            email = "alice@example.com",
            youtubeDataOidcSubject = "alice-google-sub",
            youtubeDataChannelId = "UC-selected-channel",
        )

        assertNull(account.withoutYouTubeDataIdentity("different-google-sub"))
        assertNull(account.withoutYouTubeDataIdentity(" "))
        assertNull(
            accountsWithoutYouTubeDataIdentity(
                savedAccounts = listOf(account),
                targetAccountId = "missing-account",
                expectedSubject = "alice-google-sub",
            ),
        )
        assertNull(
            accountsWithoutYouTubeDataIdentity(
                savedAccounts = listOf(account),
                targetAccountId = account.accountId,
                expectedSubject = "different-google-sub",
            ),
        )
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
