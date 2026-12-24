package com.music.bitchord.desktop

import com.music.bitchord.data.model.LibraryState

/**
 * A loaded active-account/profile Playlists shelf is the source of truth for public
 * playlist membership. While that shelf is loading, retain an explicit page state;
 * when both are absent, keep the public Add action discoverable.
 */
internal fun resolveDesktopPlaylistLibraryState(
    signedIn: Boolean,
    pageState: LibraryState?,
    playlistId: String,
    publicPlaylist: Boolean,
    accountLibraryContainsPlaylist: Boolean?,
): LibraryState? {
    if (!signedIn || playlistId.isBlank()) return null
    if (!publicPlaylist) return pageState
    accountLibraryContainsPlaylist?.let { inLibrary ->
        return LibraryState(
            playlistId = playlistId,
            saved = inLibrary,
        )
    }
    return pageState ?: LibraryState(
        playlistId = playlistId,
        saved = false,
    )
}
