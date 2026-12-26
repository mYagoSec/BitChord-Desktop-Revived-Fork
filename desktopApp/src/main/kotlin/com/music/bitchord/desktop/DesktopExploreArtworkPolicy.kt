package com.music.bitchord.desktop

/** Only the Explore feed and uncommitted Search landing own category-artwork enrichment. */
internal fun shouldResolveExploreArtwork(
    destination: DesktopDestination,
    searchCommitted: Boolean,
): Boolean = destination == DesktopDestination.EXPLORE ||
    (destination == DesktopDestination.SEARCH && !searchCommitted)
