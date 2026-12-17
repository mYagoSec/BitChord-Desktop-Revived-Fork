package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopPrematureEofPolicyTest {

    @Test
    fun detectsAnEarlyEofUsingTheHeardPlayhead() {
        assertEquals(
            12_000_000L,
            desktopPrematureEofRemainingUs(
                durationUs = 180_000_000L,
                heardPositionUs = 168_000_000L,
                isLiveOrUnbounded = false,
            ),
        )
    }

    @Test
    fun toleratesTheFinalThreeSecondsAndPositionPastTheAdvertisedEnd() {
        assertNull(
            desktopPrematureEofRemainingUs(
                durationUs = 180_000_000L,
                heardPositionUs = 177_000_000L,
                isLiveOrUnbounded = false,
            ),
        )
        assertNull(
            desktopPrematureEofRemainingUs(
                durationUs = 180_000_000L,
                heardPositionUs = 181_000_000L,
                isLiveOrUnbounded = false,
            ),
        )
    }

    @Test
    fun unknownOrInvalidDurationNeverTriggersRecovery() {
        assertNull(desktopPrematureEofRemainingUs(null, 0L, false))
        assertNull(desktopPrematureEofRemainingUs(0L, 0L, false))
        assertNull(desktopPrematureEofRemainingUs(-1L, 0L, false))
    }

    @Test
    fun liveOrUnboundedStreamsAreNotComparedAgainstAWindowDuration() {
        assertNull(desktopPrematureEofRemainingUs(180_000_000L, 60_000_000L, true))
        assertTrue(desktopStreamUsesLiveWindow("https://audio.example/live.m3u8", null))
        assertTrue(desktopStreamUsesLiveWindow("https://audio.example/manifest", "hls"))
        assertTrue(desktopStreamUsesLiveWindow("https://audio.example/audio?live=1", null))
        assertTrue(desktopStreamUsesLiveWindow("https://audio.example/audio?source=yt_live_broadcast", null))
        assertFalse(desktopStreamUsesLiveWindow("https://audio.example/audio?expire=1234", null))
    }
}
