package com.music.bitchord.desktop

import com.music.bitchord.data.model.BrowseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopPlaylistAuthorPresentationTest {
    private fun playlist(
        owned: Boolean? = true,
        authorName: String? = "Creator",
        authorBrowseId: String? = null,
        authorThumbnailUrl: String? = null,
        collaborative: Boolean = false,
        type: BrowseType = BrowseType.PLAYLIST,
    ) = DesktopCollection(
        browseId = if (owned == true) "VLplaylist" else "PLplaylist",
        title = "Playlist",
        subtitle = "Playlist",
        thumbnailUrl = null,
        type = type,
        songs = emptyList(),
        owned = owned,
        authorName = authorName,
        authorBrowseId = authorBrowseId,
        authorThumbnailUrl = authorThumbnailUrl,
        collaborative = collaborative,
    )

    @Test
    fun ownedPlaylistUsesTheCurrentlySelectedMusicProfile() {
        val profile = DesktopYouTubeProfile(
            profileId = "brand-profile",
            name = "Brand channel",
            handle = "@brand",
            avatar = "https://example.com/brand.png",
            pageId = "UC-brand",
            isBrandAccount = true,
        )

        val result = desktopPlaylistAuthorPresentation(
            playlist(
                authorName = "Old personal name",
                authorBrowseId = "UC-old",
                authorThumbnailUrl = "https://example.com/old.png",
            ),
            profile,
        )

        assertEquals(
            DesktopPlaylistAuthorPresentation(
                name = "Brand channel",
                avatarUrl = "https://example.com/brand.png",
                browseId = "UC-brand",
                handle = "@brand",
            ),
            result,
        )
    }

    @Test
    fun ownedPlaylistFallsBackToProviderAvatarAndBrowseIdOnlyWhenAuthorMatchesProfile() {
        val profile = DesktopYouTubeProfile(
            profileId = "personal-profile",
            name = "Creator",
            handle = "@creator",
        )

        val result = desktopPlaylistAuthorPresentation(
            playlist(
                authorName = "creator",
                authorBrowseId = "UC-creator",
                authorThumbnailUrl = "https://example.com/creator.png",
            ),
            profile,
        )

        assertEquals(
            DesktopPlaylistAuthorPresentation(
                name = "Creator",
                avatarUrl = "https://example.com/creator.png",
                browseId = "UC-creator",
                handle = "@creator",
            ),
            result,
        )
    }

    @Test
    fun mismatchedOwnedPlaylistMetadataCannotSupplyAnotherCreatorsAvatarOrBrowseId() {
        val profile = DesktopYouTubeProfile(
            profileId = "personal-profile",
            name = "Selected profile",
            handle = "@selected",
        )

        val result = desktopPlaylistAuthorPresentation(
            playlist(
                authorName = "Different creator",
                authorBrowseId = "UC-other",
                authorThumbnailUrl = "https://example.com/other.png",
            ),
            profile,
        )

        assertEquals(
            DesktopPlaylistAuthorPresentation(
                name = "Selected profile",
                avatarUrl = null,
                browseId = null,
                handle = "@selected",
            ),
            result,
        )
    }

    @Test
    fun thirdPartyPlaylistUsesItsOwnPublicMetadataWithoutActiveProfileFallback() {
        val profile = DesktopYouTubeProfile(
            profileId = "my-profile",
            name = "My channel",
            handle = "@mine",
            avatar = "https://example.com/mine.png",
            pageId = "UC-mine",
        )

        val result = desktopPlaylistAuthorPresentation(
            playlist(
                owned = false,
                authorName = "Public creator",
                authorBrowseId = "UC-public",
                authorThumbnailUrl = "https://example.com/public.png",
            ),
            profile,
        )

        assertEquals(
            DesktopPlaylistAuthorPresentation(
                name = "Public creator",
                avatarUrl = "https://example.com/public.png",
                browseId = "UC-public",
                handle = null,
            ),
            result,
        )
    }

    @Test
    fun collaborativeAndNonPlaylistCollectionsDoNotExposeASingleAuthor() {
        val profile = DesktopYouTubeProfile(
            profileId = "profile",
            name = "Creator",
            handle = "@creator",
            pageId = "UC-creator",
        )

        assertNull(
            desktopPlaylistAuthorPresentation(
                playlist(collaborative = true),
                profile,
            ),
        )
        assertNull(
            desktopPlaylistAuthorPresentation(
                playlist(type = BrowseType.ALBUM),
                profile,
            ),
        )
    }

    @Test
    fun onlyWellFormedPublicHandlesAreEligibleForResolution() {
        assertEquals(true, isPublicYouTubeHandle(" @valid.handle-1 "))
        assertEquals(false, isPublicYouTubeHandle("creator@example.com"))
        assertEquals(false, isPublicYouTubeHandle("@"))
        assertEquals(false, isPublicYouTubeHandle("@two words"))
        assertEquals(false, isPublicYouTubeHandle("@creator/channel"))
        assertEquals(false, isPublicYouTubeHandle(null))
    }
}
