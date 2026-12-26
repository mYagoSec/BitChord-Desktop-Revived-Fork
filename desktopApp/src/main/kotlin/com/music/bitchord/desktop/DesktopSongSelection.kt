package com.music.bitchord.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.music.bitchord.data.model.Song

/** Selection follows playlist-entry identity, so duplicate tracks stay independent. */
internal class DesktopSongSelectionState {
    var selectedSongs: List<Song> by mutableStateOf(emptyList())
        private set
    private var selectedKeys: Set<String> by mutableStateOf(emptySet())
    private var anchorKey: String? = null
    private var selectingAllPages by mutableStateOf(false)

    val hasSelection: Boolean get() = selectedSongs.isNotEmpty()
    fun isSelected(song: Song): Boolean = key(song) in selectedKeys

    fun select(song: Song, candidates: List<Song>, control: Boolean, shift: Boolean) {
        // A deliberate manual change cancels the pending "select every future page" mode.
        selectingAllPages = false
        val target = key(song)
        val anchor = anchorKey
        if (shift && anchor != null) {
            val keys = candidates.map(::key)
            val a = keys.indexOf(anchor)
            val b = keys.indexOf(target)
            if (a >= 0 && b >= 0) {
                val range = keys.subList(minOf(a, b), maxOf(a, b) + 1).toSet()
                update(candidates, if (control) selectedKeys + range else range)
                return
            }
        }
        if (control) {
            val next = selectedKeys.toMutableSet()
            if (!next.add(target)) next.remove(target)
            update(candidates + song, next)
            anchorKey = target
        } else {
            update(candidates + song, setOf(target))
            anchorKey = target
        }
    }

    fun selectAll(candidates: List<Song>, hasMorePages: Boolean) {
        update(candidates, candidates.mapTo(LinkedHashSet(), ::key))
        anchorKey = null
        selectingAllPages = hasMorePages
    }

    /** Follows auto-loaded pages after Ctrl+A until the playlist is complete. */
    fun includeLoadedPage(candidates: List<Song>, hasMorePages: Boolean) {
        if (!selectingAllPages) return
        update(candidates, candidates.mapTo(LinkedHashSet(), ::key))
        if (!hasMorePages) selectingAllPages = false
    }

    fun clear() {
        selectedSongs = emptyList()
        selectedKeys = emptySet()
        anchorKey = null
        selectingAllPages = false
    }

    private fun update(candidates: List<Song>, keys: Set<String>) {
        val ordered = LinkedHashMap<String, Song>()
        (candidates + selectedSongs).forEach { song ->
            val id = key(song)
            if (id in keys) ordered.putIfAbsent(id, song)
        }
        selectedSongs = ordered.values.toList()
        selectedKeys = ordered.keys
    }

    private fun key(song: Song): String = when {
        !song.setVideoId.isNullOrBlank() -> "entry:${song.setVideoId}"
        !song.queueEntryId.isNullOrBlank() -> "queue:${song.queueEntryId}"
        else -> "video:${song.videoId}"
    }
}

/** Shared between desktop rows, bulk actions and native drag sources. */
internal object DesktopSongSelection {
    private val state = DesktopSongSelectionState()
    val selectedSongs: List<Song> get() = state.selectedSongs
    val hasSelection: Boolean get() = state.hasSelection
    fun isSelected(song: Song) = state.isSelected(song)
    fun select(song: Song, candidates: List<Song>, control: Boolean, shift: Boolean) =
        state.select(song, candidates, control, shift)
    fun selectAll(candidates: List<Song>, hasMorePages: Boolean) =
        state.selectAll(candidates, hasMorePages)
    fun includeLoadedPage(candidates: List<Song>, hasMorePages: Boolean) =
        state.includeLoadedPage(candidates, hasMorePages)
    fun clear() = state.clear()
}
