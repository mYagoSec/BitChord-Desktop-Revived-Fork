package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopExploreArtworkPolicyTest {
    @Test
    fun exploreRouteOwnsCategoryArtworkEnrichment() {
        assertTrue(shouldResolveExploreArtwork(DesktopDestination.EXPLORE, searchCommitted = false))
        assertTrue(shouldResolveExploreArtwork(DesktopDestination.EXPLORE, searchCommitted = true))
    }

    @Test
    fun onlyUncommittedSearchLandingUsesExploreArtwork() {
        assertTrue(shouldResolveExploreArtwork(DesktopDestination.SEARCH, searchCommitted = false))
        assertFalse(shouldResolveExploreArtwork(DesktopDestination.SEARCH, searchCommitted = true))
    }

    @Test
    fun unrelatedDestinationsNeverKeepExploreEnrichmentRunning() {
        listOf(
            DesktopDestination.LISTEN_NOW,
            DesktopDestination.NEW,
            DesktopDestination.LIBRARY,
            DesktopDestination.SPOTIFY,
            DesktopDestination.RADIO,
            DesktopDestination.HISTORY,
            DesktopDestination.DOWNLOADS,
            DesktopDestination.LOCAL_MUSIC,
            DesktopDestination.SETTINGS,
        ).forEach { destination ->
            assertFalse(shouldResolveExploreArtwork(destination, searchCommitted = false))
        }
    }
}
