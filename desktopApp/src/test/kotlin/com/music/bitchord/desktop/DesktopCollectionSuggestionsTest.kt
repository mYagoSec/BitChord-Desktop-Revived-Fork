package com.music.bitchord.desktop

import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.Song
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopCollectionSuggestionsTest {

    private fun song(id: String, video: Boolean = false) =
        Song(videoId = id, title = id, artist = "Test artist", thumbnailUrl = null, isVideo = video)

    private fun collection(
        owned: Boolean = true,
        type: BrowseType = BrowseType.PLAYLIST,
        browseId: String = "VLplaylist",
        songs: List<Song> = emptyList(),
        suggestions: List<Song>,
    ) = DesktopCollection(
        browseId = browseId,
        title = "Test playlist",
        subtitle = "",
        thumbnailUrl = null,
        type = type,
        songs = songs,
        owned = owned,
        suggestedSongs = suggestions,
    )

    @Test
    fun suggestionsExcludeExistingTracksAndDuplicateSuggestions() {
        val existing = song("AAAAAAAAAAA")
        val first = song("BBBBBBBBBBB")
        val duplicate = song("BBBBBBBBBBB")
        val second = song("CCCCCCCCCCC")

        val result = desktopPlaylistSuggestions(
            collection(
                songs = listOf(existing),
                suggestions = listOf(existing, first, duplicate, second),
            ),
        )

        assertEquals(listOf(first, second), result)
    }

    @Test
    fun suggestionsAreAvailableOnlyForOwnedYoutubePlaylists() {
        val suggestion = song("BBBBBBBBBBB")

        assertTrue(desktopPlaylistSuggestions(
            collection(owned = false, suggestions = listOf(suggestion)),
        ).isEmpty())
        assertTrue(desktopPlaylistSuggestions(
            collection(type = BrowseType.ALBUM, browseId = "MPREb_album", suggestions = listOf(suggestion)),
        ).isEmpty())
        assertTrue(desktopPlaylistSuggestions(
            collection(browseId = "spotify:playlist:123", suggestions = listOf(suggestion)),
        ).isEmpty())
    }

    @Test
    fun videosAndInvalidIdsAreNotOfferedAsSongSuggestions() {
        val video = song("BBBBBBBBBBB", video = true)
        val invalid = song("not-a-valid-id")
        val audio = song("CCCCCCCCCCC")

        assertEquals(
            listOf(audio),
            desktopPlaylistSuggestions(collection(suggestions = listOf(video, invalid, audio))),
        )
    }
}
