package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopSongSelectionTest {
    private fun song(id: String, entry: String? = null) = Song(
        videoId = id, title = id, artist = "Artist", thumbnailUrl = null, setVideoId = entry,
    )

    @Test
    fun `control click toggles individual songs`() {
        val state = DesktopSongSelectionState()
        val songs = listOf(song("aaaaaaaaaaa"), song("bbbbbbbbbbb"), song("ccccccccccc"))
        state.select(songs[0], songs, control = false, shift = false)
        state.select(songs[2], songs, control = true, shift = false)
        assertEquals(listOf(songs[0], songs[2]), state.selectedSongs)
        state.select(songs[0], songs, control = true, shift = false)
        assertEquals(listOf(songs[2]), state.selectedSongs)
    }

    @Test
    fun `shift click selects an inclusive range from the anchor`() {
        val state = DesktopSongSelectionState()
        val songs = (0..4).map { song("song000000$it", "entry-$it") }
        state.select(songs[1], songs, control = false, shift = false)
        state.select(songs[4], songs, control = false, shift = true)
        assertEquals(songs.subList(1, 5), state.selectedSongs)
    }

    @Test
    fun `control shift click adds a range without dropping existing selection`() {
        val state = DesktopSongSelectionState()
        val songs = (0..5).map { song("song000000$it", "entry-$it") }
        state.select(songs[0], songs, control = false, shift = false)
        state.select(songs[2], songs, control = true, shift = false)
        state.select(songs[5], songs, control = true, shift = true)
        assertEquals(listOf(songs[0], songs[2], songs[3], songs[4], songs[5]), state.selectedSongs)
    }

    @Test
    fun `select all follows later playlist pages`() {
        val state = DesktopSongSelectionState()
        val pageOne = listOf(song("aaaaaaaaaaa", "entry-a"), song("bbbbbbbbbbb", "entry-b"))
        val all = pageOne + song("ccccccccccc", "entry-c")
        state.selectAll(pageOne, hasMorePages = true)
        state.includeLoadedPage(all, hasMorePages = false)
        assertEquals(all, state.selectedSongs)
        assertTrue(state.isSelected(all.last()))
        assertFalse(state.isSelected(song("ddddddddddd", "entry-d")))
    }

    @Test
    fun `manual deselection cancels pending select all continuation`() {
        val state = DesktopSongSelectionState()
        val first = song("aaaaaaaaaaa", "entry-a")
        val second = song("bbbbbbbbbbb", "entry-b")
        val later = song("ccccccccccc", "entry-c")
        val pageOne = listOf(first, second)
        state.selectAll(pageOne, hasMorePages = true)
        state.select(first, pageOne, control = true, shift = false)
        state.includeLoadedPage(pageOne + later, hasMorePages = false)
        assertEquals(listOf(second), state.selectedSongs)
    }

    @Test
    fun `duplicate tracks remain separately selectable by playlist entry id`() {
        val state = DesktopSongSelectionState()
        val first = song("aaaaaaaaaaa", "entry-first")
        val second = song("aaaaaaaaaaa", "entry-second")
        val songs = listOf(first, second)
        state.select(first, songs, control = false, shift = false)
        state.select(second, songs, control = true, shift = false)
        assertEquals(songs, state.selectedSongs)
        assertTrue(state.isSelected(first))
        assertTrue(state.isSelected(second))
    }

    @Test
    fun `clear resets selected songs and select all continuation`() {
        val state = DesktopSongSelectionState()
        val a = song("aaaaaaaaaaa", "entry-a")
        val b = song("bbbbbbbbbbb", "entry-b")
        state.selectAll(listOf(a), hasMorePages = true)
        state.clear()
        state.includeLoadedPage(listOf(a, b), hasMorePages = false)
        assertTrue(state.selectedSongs.isEmpty())
        assertFalse(state.hasSelection)
    }
}
