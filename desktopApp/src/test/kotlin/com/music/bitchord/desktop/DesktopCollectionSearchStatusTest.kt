package com.music.bitchord.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopCollectionSearchStatusTest {
    @Test
    fun blankQueryDoesNotShowSearchStatus() {
        assertNull(
            playlistCollectionSearchStatus(
                query = "   ",
                matchCount = 0,
                loadedTrackCount = 100,
                hasMorePages = true,
                loadingMore = true,
            ),
        )
    }

    @Test
    fun loadingPagesMakesPartialMatchesExplicit() {
        assertEquals(
            "3 matches among 100 loaded tracks. More tracks are loading; results may change.",
            playlistCollectionSearchStatus(
                query = "live",
                matchCount = 3,
                loadedTrackCount = 100,
                hasMorePages = true,
                loadingMore = true,
            ),
        )
    }

    @Test
    fun failedContinuationExplainsThatResultsArePartialAndCanBeRetried() {
        assertEquals(
            "1 match among 250 loaded tracks. Results are partial. Use Retry loading tracks below to search the rest.",
            playlistCollectionSearchStatus(
                query = "acoustic",
                matchCount = 1,
                loadedTrackCount = 250,
                hasMorePages = true,
                loadingMore = false,
            ),
        )
    }

    @Test
    fun completedSearchReportsWholePlaylistScopeIncludingZeroMatches() {
        assertEquals(
            "0 matches across all 420 tracks.",
            playlistCollectionSearchStatus(
                query = "not present",
                matchCount = 0,
                loadedTrackCount = 420,
                hasMorePages = false,
                loadingMore = false,
            ),
        )
    }
}
