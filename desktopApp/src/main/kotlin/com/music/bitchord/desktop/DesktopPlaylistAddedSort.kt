package com.music.bitchord.desktop

import com.music.bitchord.data.model.PlaylistVideoOrder

/**
 * Cycles the playlist Added-in header through the provider's two supported date orders,
 * then returns to the saved/manual arrangement.
 *
 * YouTube Music does not include a per-row added timestamp in the InnerTube playlist
 * response used here, so the provider's ordering is authoritative.
 */
internal fun nextDesktopPlaylistAddedSort(current: PlaylistVideoOrder?): PlaylistVideoOrder =
    when (current) {
        PlaylistVideoOrder.NEWEST_LAST -> PlaylistVideoOrder.NEWEST_FIRST
        PlaylistVideoOrder.NEWEST_FIRST -> PlaylistVideoOrder.MANUAL_NEWEST_FIRST
        else -> PlaylistVideoOrder.NEWEST_LAST
    }

internal fun desktopPlaylistAddedSortIndicator(current: PlaylistVideoOrder?): String? =
    when (current) {
        PlaylistVideoOrder.NEWEST_LAST -> "↑"
        PlaylistVideoOrder.NEWEST_FIRST -> "↓"
        else -> null
    }

/**
 * The provider's default arrangement is Manual. Restore only explicit date orders,
 * once per live session, instead of reapplying Manual and fetching the same first page again.
 */
internal fun shouldReapplyDesktopPlaylistServerSort(
    order: PlaylistVideoOrder?,
    alreadyAppliedInSession: Boolean,
): Boolean = order != null && !order.isManual && !alreadyAppliedInSession
