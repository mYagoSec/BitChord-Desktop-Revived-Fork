package com.music.bitchord.desktop

import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlaybackPosition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopPlaylistNowPlayingTest {
    private fun liveState(
        song: Song? = song("current"),
        isPlaying: Boolean = true,
        isBuffering: Boolean = false,
        advancing: Boolean = true,
    ): DesktopNowPlayingState {
        val position = PlaybackPosition()
        position.report(positionMs = 1_000L, isPlaying = isPlaying, advancing = advancing)
        return DesktopNowPlayingState(
            song = song,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            position = position,
        )
    }

    private fun song(
        videoId: String,
        setVideoId: String? = null,
        title: String = "Repeated track",
        artist: String = "Artist",
    ) = Song(
        videoId = videoId,
        title = title,
        artist = artist,
        thumbnailUrl = null,
        setVideoId = setVideoId,
    )

    @Test
    fun `active playback requires a current song playing without buffering and an advancing sink`() {
        assertTrue(liveState().isActivelyAdvancing)
        assertFalse(liveState(isPlaying = false).isActivelyAdvancing)
        assertFalse(liveState(isBuffering = true).isActivelyAdvancing)
        assertFalse(liveState(advancing = false).isActivelyAdvancing)
        assertFalse(liveState(song = null).isActivelyAdvancing)
    }

    @Test
    fun `active playback follows the sink advancing signal without replacing the snapshot`() {
        val state = liveState()
        assertTrue(state.isActivelyAdvancing)

        state.position.report(positionMs = 1_250L, isPlaying = true, advancing = false)

        assertFalse(state.isActivelyAdvancing)
    }

    @Test
    fun `filtering placeholders keeps the exact selected duplicate entry`() {
        val first = song("same-video", setVideoId = "entry-one")
        val placeholder = song("pending-placeholder")
        val second = song("same-video", setVideoId = "entry-two")

        val selection = selectPlayableSongs(listOf(first, placeholder, second), requestedIndex = 2) {
            it.videoId != "pending-placeholder"
        } ?: error("Expected the selected duplicate to remain playable")

        assertEquals(listOf("entry-one", "entry-two"), selection.songs.map { it.setVideoId })
        assertEquals(1, selection.selectedIndex)
        assertEquals("entry-two", selection.songs[selection.selectedIndex].setVideoId)
    }

    @Test
    fun `playable selection clamps the requested index and rejects empty results`() {
        val selection = selectPlayableSongs(
            listOf(song("one"), song("two")),
            requestedIndex = 99,
            isPlayable = { true },
        )

        assertEquals(1, selection?.selectedIndex)
        assertNull(selectPlayableSongs(emptyList(), 0) { true })
        assertNull(selectPlayableSongs(listOf(song("pending")), 0) { false })
    }

    @Test
    fun `matching playlist entry id wins even when media rendition video id changes`() {
        val row = song("music-video", setVideoId = "entry-two")
        val current = song("audio-version", setVideoId = "entry-two")

        assertTrue(row.matchesPlaylistNowPlayingEntry(current, ambiguousVideoId = true))
    }

    @Test
    fun `different duplicate playlist entries do not both claim now playing`() {
        val first = song("same-video", setVideoId = "entry-one")
        val second = song("same-video", setVideoId = "entry-two")
        val current = song("same-video", setVideoId = "entry-two")

        assertFalse(first.matchesPlaylistNowPlayingEntry(current, ambiguousVideoId = true))
        assertTrue(second.matchesPlaylistNowPlayingEntry(current, ambiguousVideoId = true))
    }

    @Test
    fun `ambiguous rows without a current entry id are not guessed`() {
        val row = song("same-video", setVideoId = "entry-one")
        val currentWithoutEntryId = song("same-video")

        assertFalse(row.matchesPlaylistNowPlayingEntry(currentWithoutEntryId, ambiguousVideoId = true))
    }

    @Test
    fun `non-ambiguous legacy rows retain title and artist matching`() {
        val row = song("playlist-video", setVideoId = "entry-one")
        val currentWithoutEntryId = song("search-video")

        assertTrue(row.matchesPlaylistNowPlayingEntry(currentWithoutEntryId, ambiguousVideoId = false))
        assertFalse(row.matchesPlaylistNowPlayingEntry(null, ambiguousVideoId = false))
    }

    @Test
    fun `playlist origin is distinguished from album artist and queue origins`() {
        val localIds = setOf("local-playlist-1")
        assertTrue(isDesktopPlaylistPlaybackOrigin(PlaybackSourceType.BROWSE, "VLremote123", localIds))
        assertTrue(isDesktopPlaylistPlaybackOrigin(PlaybackSourceType.BROWSE, "PLcommunity123", localIds))
        assertTrue(isDesktopPlaylistPlaybackOrigin(PlaybackSourceType.BROWSE, "spotify:playlist:abc", localIds))
        assertEquals("VLPLcommunity123", desktopPlaylistBrowseIdForPlayback("PLcommunity123"))
        assertEquals("VLremote123", desktopPlaylistBrowseIdForPlayback("VLremote123"))
        assertEquals("spotify:playlist:abc", desktopPlaylistBrowseIdForPlayback("spotify:playlist:abc"))
        assertNull(desktopPlaylistBrowseIdForPlayback("MPREb-album"))
        assertTrue(isDesktopPlaylistPlaybackOrigin(PlaybackSourceType.BROWSE, "local-playlist-1", localIds))
        assertFalse(isDesktopPlaylistPlaybackOrigin(PlaybackSourceType.BROWSE, "MPREb-album", localIds))
        assertFalse(isDesktopPlaylistPlaybackOrigin(PlaybackSourceType.BROWSE, "UCartist", localIds))
        assertFalse(isDesktopPlaylistPlaybackOrigin(PlaybackSourceType.QUEUE, "VLremote123", localIds))
        assertFalse(isDesktopPlaylistPlaybackOrigin(PlaybackSourceType.BROWSE, null, localIds))
    }

    @Test
    fun `sidebar playing marker matches only the current account remote playlist or local playlist`() {
        val remote = DesktopPlaylistOrganizationIdentity.Remote("account-one", "VLplaylist")
        val local = DesktopPlaylistOrganizationIdentity.Local("local-playlist")

        assertTrue(
            desktopSidebarPlaylistIsNowPlaying(
                remote, PlaybackSourceType.BROWSE, "VLplaylist", "account-one",
            ),
        )
        assertFalse(
            desktopSidebarPlaylistIsNowPlaying(
                remote, PlaybackSourceType.BROWSE, "VLplaylist", "account-two",
            ),
        )
        assertFalse(
            desktopSidebarPlaylistIsNowPlaying(
                remote, PlaybackSourceType.BROWSE, "VLother", "account-one",
            ),
        )
        assertTrue(
            desktopSidebarPlaylistIsNowPlaying(
                local, PlaybackSourceType.BROWSE, "local-playlist", "account-one",
            ),
        )
        assertFalse(
            desktopSidebarPlaylistIsNowPlaying(
                local, PlaybackSourceType.QUEUE, "local-playlist", "account-one",
            ),
        )
    }

}
