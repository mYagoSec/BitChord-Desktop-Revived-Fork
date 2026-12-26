package com.music.bitchord.desktop

/**
 * How much duration metadata can differ from the audible end (codec padding, container rounding,
 * and similar harmless discrepancies) before EOF is treated as premature.
 */
internal const val DESKTOP_PREMATURE_EOF_TOLERANCE_US = 3_000_000L

/**
 * Returns the missing duration when a decoder reaches EOF too early, or null when EOF is safe.
 *
 * The position must be the heard playhead, not the decoder's read-ahead position: decoded frames
 * can be several seconds ahead of what the listener has actually received.
 */
internal fun desktopPrematureEofRemainingUs(
    durationUs: Long?,
    heardPositionUs: Long,
    isLiveOrUnbounded: Boolean,
): Long? {
    if (isLiveOrUnbounded) return null
    val duration = durationUs?.takeIf { it > 0L } ?: return null
    val remaining = duration - heardPositionUs.coerceAtLeast(0L)
    return remaining.takeIf { it > DESKTOP_PREMATURE_EOF_TOLERANCE_US }
}

/**
 * HLS live playlists describe a moving window rather than a fixed track duration. The resolver
 * also exposes live YouTube URLs through explicit query markers before the HLS playlist is chosen.
 */
internal fun desktopStreamUsesLiveWindow(url: String, transport: String?): Boolean {
    if (transport.equals("hls", ignoreCase = true)) return true
    val path = url.substringBefore('#').substringBefore('?')
    if (path.endsWith(".m3u8", ignoreCase = true)) return true
    return LIVE_QUERY_MARKER.containsMatchIn(url)
}

private val LIVE_QUERY_MARKER =
    Regex("""[?&](?:live=1|source=yt_live_broadcast)(?:&|$)""", RegexOption.IGNORE_CASE)
