package com.music.bitchord.desktop

import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.isSameTrackAs
import com.music.bitchord.playback.PlaybackPosition

/**
 * Clock-free playback identity plus the sink's stable advancement signal.
 *
 * The PlaybackPosition object is intentionally passed by reference: only a row that reads
 * isActivelyAdvancing observes its state changes. The root composition must not read the
 * playhead or recompose on every position sample.
 */
internal data class DesktopNowPlayingState(
    val song: Song? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val position: PlaybackPosition = PlaybackPosition(),
) {
    val isActivelyAdvancing: Boolean
        get() = song != null && isPlaying && !isBuffering && position.advancing
}

internal data class PlayableSongSelection(
    val songs: List<Song>,
    val selectedIndex: Int,
)

/**
 * Filters unavailable placeholders without resolving the selected song by videoId.
 * Duplicate playlist entries share a videoId but are different selectable rows.
 */
internal fun selectPlayableSongs(
    songs: List<Song>,
    requestedIndex: Int,
    isPlayable: (Song) -> Boolean,
): PlayableSongSelection? {
    if (songs.isEmpty()) return null
    val selectedOriginalIndex = requestedIndex.coerceIn(songs.indices)
    val playableWithIndices = songs.mapIndexedNotNull { originalIndex, song ->
        if (isPlayable(song)) originalIndex to song else null
    }
    if (playableWithIndices.isEmpty()) return null

    val selectedPlayableIndex = playableWithIndices.indexOfFirst { it.first == selectedOriginalIndex }
        .takeIf { it >= 0 } ?: 0
    return PlayableSongSelection(
        songs = playableWithIndices.map { it.second },
        selectedIndex = selectedPlayableIndex,
    )
}

/** Carries the playlist row identity into a different media rendition of the same queue entry. */
internal fun Song.withPlaylistEntryIdentityFrom(original: Song): Song =
    copy(setVideoId = original.setVideoId)

/**
 * Uses the playlist's setVideoId when both sides know the exact entry. If duplicate rows are
 * visible and playback has no entry id, do not guess and highlight every matching copy.
 */
internal fun Song.matchesPlaylistNowPlayingEntry(
    current: Song?,
    ambiguousVideoId: Boolean,
): Boolean {
    current ?: return false
    val rowEntryId = setVideoId?.takeIf { it.isNotBlank() }
    val currentEntryId = current.setVideoId?.takeIf { it.isNotBlank() }
    if (rowEntryId != null && currentEntryId != null) {
        return rowEntryId == currentEntryId
    }
    if (ambiguousVideoId) return false
    return isSameTrackAs(current)
}


/** Convert remote playlist identities into the browse id used to open their page. */
internal fun desktopPlaylistBrowseIdForPlayback(sourceId: String?): String? = when {
    sourceId.isNullOrBlank() -> null
    sourceId.startsWith("VL") -> sourceId
    sourceId.startsWith("PL") -> "VL$sourceId"
    sourceId.startsWith("spotify:playlist:") -> sourceId
    else -> null
}

/** True only for a playlist origin, not an album, artist, history, or queue source. */
internal fun isDesktopPlaylistPlaybackOrigin(
    sourceType: PlaybackSourceType?,
    sourceId: String?,
    localPlaylistIds: Set<String>,
): Boolean {
    if (sourceType != PlaybackSourceType.BROWSE || sourceId.isNullOrBlank()) return false
    return desktopPlaylistBrowseIdForPlayback(sourceId) != null || sourceId in localPlaylistIds
}

/** Match a playing playlist to the actual remote/local row currently visible in the sidebar. */
internal fun desktopSidebarPlaylistIsNowPlaying(
    identity: DesktopPlaylistOrganizationIdentity,
    sourceType: PlaybackSourceType?,
    sourceId: String?,
    activeAccountId: String?,
): Boolean {
    if (sourceType != PlaybackSourceType.BROWSE || sourceId.isNullOrBlank()) return false
    return when (identity) {
        is DesktopPlaylistOrganizationIdentity.Remote ->
            identity.browseId == sourceId &&
                !activeAccountId.isNullOrBlank() &&
                identity.accountId == activeAccountId
        is DesktopPlaylistOrganizationIdentity.Local ->
            identity.localPlaylistId == sourceId
    }
}
