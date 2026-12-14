package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song

internal enum class DesktopPlaylistDragSourceKind {
    ACCOUNT,
    LOCAL,
}

internal data class DesktopPlaylistDragEntry(
    val song: Song,
    val accountEntryId: String? = null,
    val localIndex: Int? = null,
)

internal data class DesktopPlaylistDragSource(
    val kind: DesktopPlaylistDragSourceKind,
    val playlistId: String,
    val playlistTitle: String,
    val entries: List<DesktopPlaylistDragEntry>,
)

internal data class DesktopSongDragPayload(
    val songs: List<Song>,
    val source: DesktopPlaylistDragSource? = null,
)

internal data class DesktopPlaylistMoveEndpointSnapshot(
    val kind: DesktopPlaylistHistoryEndpointKind,
    val playlistId: String,
    val playlistTitle: String,
    val beforeOrder: List<String> = emptyList(),
    val afterOrder: List<String> = emptyList(),
    val tracks: List<DesktopPlaylistHistoryTrack> = emptyList(),
    val beforeLocalSnapshot: String? = null,
    val afterLocalSnapshot: String? = null,
)

/**
 * Maps every dragged Song back to the exact playlist occurrence that supplied it.
 * Account playlists use YouTube's stable set-video IDs; local playlists use their
 * saved list positions plus a Song snapshot. An incomplete mapping disables
 * moving and leaves the drag as a normal copy.
 */
internal fun createDesktopPlaylistDragSource(
    kind: DesktopPlaylistDragSourceKind,
    playlistId: String,
    playlistTitle: String,
    sourceSongs: List<Song>,
    draggedSongs: List<Song>,
    anchorSong: Song,
    anchorIndex: Int,
): DesktopPlaylistDragSource? {
    if (playlistId.isBlank() || draggedSongs.isEmpty()) return null
    val used = HashSet<Int>()
    val entries = ArrayList<DesktopPlaylistDragEntry>(draggedSongs.size)

    for (draggedSong in draggedSongs) {
        val anchoredIndex = anchorIndex.takeIf {
            it !in used && sourceSongs.getOrNull(it) == anchorSong && draggedSong == anchorSong
        }
        val sourceIndex = anchoredIndex ?: sourceSongs.indices.firstOrNull { index ->
            if (index in used) return@firstOrNull false
            val candidate = sourceSongs[index]
            when (kind) {
                DesktopPlaylistDragSourceKind.ACCOUNT ->
                    !draggedSong.setVideoId.isNullOrBlank() &&
                        candidate.setVideoId == draggedSong.setVideoId &&
                        candidate.videoId == draggedSong.videoId
                DesktopPlaylistDragSourceKind.LOCAL -> candidate == draggedSong
            }
        } ?: return null

        val sourceSong = sourceSongs[sourceIndex]
        used += sourceIndex
        when (kind) {
            DesktopPlaylistDragSourceKind.ACCOUNT -> {
                val entryId = sourceSong.setVideoId?.takeIf(String::isNotBlank) ?: return null
                entries += DesktopPlaylistDragEntry(song = sourceSong, accountEntryId = entryId)
            }
            DesktopPlaylistDragSourceKind.LOCAL -> {
                entries += DesktopPlaylistDragEntry(song = sourceSong, localIndex = sourceIndex)
            }
        }
    }

    if (entries.map(DesktopPlaylistDragEntry::song) != draggedSongs) return null
    if (kind == DesktopPlaylistDragSourceKind.ACCOUNT) {
        val ids = entries.mapNotNull(DesktopPlaylistDragEntry::accountEntryId)
        if (ids.size != entries.size || ids.size != ids.distinct().size) return null
    } else {
        val indexes = entries.mapNotNull(DesktopPlaylistDragEntry::localIndex)
        if (indexes.size != entries.size || indexes.size != indexes.distinct().size) return null
    }
    return DesktopPlaylistDragSource(kind, playlistId, playlistTitle, entries)
}

/** Resolve exact current account rows. Missing, duplicate or mismatched IDs cancel removal. */
internal fun resolveAccountPlaylistMoveEntries(
    source: DesktopPlaylistDragSource,
    currentSongs: List<Song>,
): List<Pair<String, String>>? {
    if (source.kind != DesktopPlaylistDragSourceKind.ACCOUNT || source.entries.isEmpty()) return null
    val currentIds = currentSongs.map { it.setVideoId?.takeIf(String::isNotBlank) ?: return null }
    if (currentIds.size != currentIds.distinct().size) return null
    val byId = currentSongs.associateBy { it.setVideoId }
    val sourceIds = source.entries.map { it.accountEntryId?.takeIf(String::isNotBlank) ?: return null }
    if (sourceIds.size != sourceIds.distinct().size) return null
    return source.entries.map { entry ->
        val id = entry.accountEntryId ?: return null
        val current = byId[id] ?: return null
        if (current.videoId != entry.song.videoId) return null
        id to current.videoId
    }
}

/** Remove only local occurrences captured when the drag began. */
internal fun removeLocalPlaylistDragEntries(
    playlists: List<DesktopPlaylist>,
    source: DesktopPlaylistDragSource,
): List<DesktopPlaylist>? {
    if (source.kind != DesktopPlaylistDragSourceKind.LOCAL || source.entries.isEmpty()) return null
    val indexes = source.entries.map { it.localIndex ?: return null }
    if (indexes.size != indexes.distinct().size) return null
    val sourceIndex = playlists.indexOfFirst { it.id == source.playlistId }
    if (sourceIndex < 0) return null
    val original = playlists[sourceIndex]
    if (indexes.any { index ->
            index !in original.songs.indices ||
                original.songs[index] != source.entries.firstOrNull { it.localIndex == index }?.song
        }
    ) return null
    val remove = indexes.toSet()
    return playlists.toMutableList().also { next ->
        next[sourceIndex] = original.copy(songs = original.songs.filterIndexed { index, _ -> index !in remove })
    }
}

/** Local-to-local move is represented as one updated playlist list. */
internal fun moveLocalPlaylistDragEntries(
    playlists: List<DesktopPlaylist>,
    source: DesktopPlaylistDragSource,
    destinationPlaylistId: String,
    droppedSongs: List<Song>,
): List<DesktopPlaylist>? {
    if (source.kind != DesktopPlaylistDragSourceKind.LOCAL ||
        source.playlistId == destinationPlaylistId ||
        source.entries.map(DesktopPlaylistDragEntry::song) != droppedSongs
    ) return null
    val sourceRemoved = removeLocalPlaylistDragEntries(playlists, source) ?: return null
    val destinationIndex = sourceRemoved.indexOfFirst { it.id == destinationPlaylistId }
    if (destinationIndex < 0) return null
    return sourceRemoved.toMutableList().also { next ->
        val destination = next[destinationIndex]
        next[destinationIndex] = destination.copy(songs = destination.songs + droppedSongs)
    }
}
