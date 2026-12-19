package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song

/** The user's explicit choice when a destination already contains one or more selected tracks. */
internal enum class DesktopPlaylistDuplicateChoice {
    ADD_ALL,
    ADD_ONLY_NEW,
}

/** Match by YouTube's track id, never by title or setVideoId (which identifies a single occurrence). */
internal fun findAlreadyPresentPlaylistVideoIds(
    selectedSongs: List<Song>,
    existingVideoIds: Set<String>,
): Set<String> = selectedSongs.asSequence()
    .map(Song::videoId)
    .filter { it.isNotBlank() && it in existingVideoIds }
    .toSet()

/** Add-all preserves deliberate duplicates; add-only-new removes only tracks already in the destination. */
internal fun songsForPlaylistAdd(
    selectedSongs: List<Song>,
    existingVideoIds: Set<String>,
    choice: DesktopPlaylistDuplicateChoice,
): List<Song> = when (choice) {
    DesktopPlaylistDuplicateChoice.ADD_ALL -> selectedSongs
    DesktopPlaylistDuplicateChoice.ADD_ONLY_NEW -> selectedSongs.filterNot { it.videoId in existingVideoIds }
}


/** The one account-playlist snapshot used for duplicate checks and add-history verification. */
internal data class DesktopPlaylistMembershipSnapshot(
    val entries: List<Song>,
    val existingVideoIds: Set<String>,
    val alreadyPresentVideoIds: Set<String>,
)

internal fun playlistMembershipForAdd(
    selectedSongs: List<Song>,
    existingEntries: List<Song>,
): DesktopPlaylistMembershipSnapshot {
    val existingVideoIds = existingEntries.mapTo(HashSet(), Song::videoId)
    return DesktopPlaylistMembershipSnapshot(
        entries = existingEntries,
        existingVideoIds = existingVideoIds,
        alreadyPresentVideoIds = findAlreadyPresentPlaylistVideoIds(selectedSongs, existingVideoIds),
    )
}

/** Fetches only the destination explicitly chosen by the listener. */
internal suspend fun lookupPlaylistMembershipForAdd(
    browseId: String,
    selectedSongs: List<Song>,
    fetchEntries: suspend (String) -> Result<List<Song>>,
): Result<DesktopPlaylistMembershipSnapshot> =
    fetchEntries(browseId).map { entries -> playlistMembershipForAdd(selectedSongs, entries) }
