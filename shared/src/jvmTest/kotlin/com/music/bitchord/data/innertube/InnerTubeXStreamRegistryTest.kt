package com.music.bitchord.data.innertube

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InnerTubeXStreamRegistryTest {

    private fun extracted(
        videoId: String,
        url: String,
        profileId: String,
        headers: Map<String, String> = mapOf("User-Agent" to "test-agent"),
    ) = InnerTubeXResolver.Extracted(
        videoId = videoId,
        url = url,
        kbps = 128,
        mimeType = "audio/webm",
        loudnessDb = null,
        clientName = profileId,
        profileId = profileId,
        headers = headers,
    )

    @Test
    fun `a refused minted URL excludes only its own video and client profile`() {
        val registry = InnerTubeXStreamRegistry()
        val iosUrl = "https://rr1.googlevideo.com/videoplayback?id=video-a&c=IOS"
        val webUrl = "https://rr2.googlevideo.com/videoplayback?id=video-a&c=WEB"
        registry.remember(extracted("video-a", iosUrl, profileId = "IOS", headers = mapOf("User-Agent" to "ios")))
        registry.remember(extracted("video-a", webUrl, profileId = "WEB", headers = mapOf("User-Agent" to "web")))
        registry.remember(extracted("video-b", "https://rr3.googlevideo.com/videoplayback?id=video-b", "IOS"))

        assertEquals(mapOf("User-Agent" to "ios"), registry.headersFor(iosUrl))
        assertEquals(
            InnerTubeXRefusedStream(videoId = "video-a", profileId = "IOS"),
            registry.onRefused(iosUrl),
        )
        assertNull(registry.headersFor(iosUrl))
        assertNull(registry.onRefused(iosUrl))
        assertEquals(setOf("IOS"), registry.excludedFor("video-a"))
        assertTrue("WEB" !in registry.excludedFor("video-a"))
        assertTrue(registry.excludedFor("video-b").isEmpty())
        assertEquals(mapOf("User-Agent" to "web"), registry.headersFor(webUrl))
    }


    @Test
    fun `an untracked NewPipe VISIONOS URL still identifies the profile to exclude`() {
        assertEquals(
            VisionOsClient.PROFILE_ID,
            InnerTubeXResolver.fallbackProfileIdForUntrackedUrl(
                "https://rr1.googlevideo.com/videoplayback?id=video-1&c=VISIONOS",
            ),
        )
    }

    @Test
    fun `untracked non VisionOS URLs do not guess an InnerTubeX profile`() {
        assertNull(
            InnerTubeXResolver.fallbackProfileIdForUntrackedUrl(
                "https://rr1.googlevideo.com/videoplayback?id=video-1&c=IOS",
            ),
        )
        assertNull(
            InnerTubeXResolver.fallbackProfileIdForUntrackedUrl(
                "https://cdn.example.com/audio?c=VISIONOS",
            ),
        )
    }

    @Test
    fun `the bounded URL registry evicts only the least recently used stream`() {
        val registry = InnerTubeXStreamRegistry(maxRemembered = 2)
        val firstUrl = "https://rr1.googlevideo.com/videoplayback?id=video-first"
        val secondUrl = "https://rr2.googlevideo.com/videoplayback?id=video-second"
        val thirdUrl = "https://rr3.googlevideo.com/videoplayback?id=video-third"

        registry.remember(extracted("video-first", firstUrl, "IOS", mapOf("User-Agent" to "first")))
        registry.remember(extracted("video-second", secondUrl, "WEB", mapOf("User-Agent" to "second")))

        // Refreshing an existing identity must update it without clearing its peers.
        registry.remember(extracted("video-first", firstUrl, "IOS", mapOf("User-Agent" to "first-updated")))
        assertEquals(mapOf("User-Agent" to "second"), registry.headersFor(secondUrl))
        assertEquals(mapOf("User-Agent" to "first-updated"), registry.headersFor(firstUrl))

        // The most recently used URL stays; only the older unneeded identity is evicted.
        registry.remember(extracted("video-third", thirdUrl, "ANDROID", mapOf("User-Agent" to "third")))
        assertNull(registry.headersFor(secondUrl))
        assertEquals(mapOf("User-Agent" to "first-updated"), registry.headersFor(firstUrl))
        assertEquals(mapOf("User-Agent" to "third"), registry.headersFor(thirdUrl))
        assertNull(registry.onRefused(secondUrl))
        assertEquals("video-first", registry.onRefused(firstUrl)?.videoId)
        assertEquals(setOf("IOS"), registry.excludedFor("video-first"))
        assertEquals("video-third", registry.onRefused(thirdUrl)?.videoId)
    }

    @Test
    fun `a refused profile exclusion expires after its cooldown`() {
        var now = 1_000L
        val registry = InnerTubeXStreamRegistry(
            nowMs = { now },
            exclusionMs = 600L,
        )
        val url = "https://rr1.googlevideo.com/videoplayback?id=video-expiring&c=IOS"
        registry.remember(extracted("video-expiring", url, "IOS"))

        assertEquals("video-expiring", registry.onRefused(url)?.videoId)
        assertEquals(setOf("IOS"), registry.excludedFor("video-expiring"))

        now += 599L
        assertEquals(setOf("IOS"), registry.excludedFor("video-expiring"))
        now += 1L
        assertTrue(registry.excludedFor("video-expiring").isEmpty())
    }

    @Test
    fun `a session change clears both minted URL identity and exclusions`() {
        val registry = InnerTubeXStreamRegistry()
        val url = "https://rr1.googlevideo.com/videoplayback?id=video-session&c=IOS"
        registry.remember(extracted("video-session", url, "IOS"))
        registry.onRefused(url)
        registry.remember(extracted("video-session", "https://rr2.googlevideo.com/videoplayback?id=video-session&c=WEB", "WEB"))

        registry.clear()

        assertNull(registry.headersFor(url))
        assertTrue(registry.excludedFor("video-session").isEmpty())
    }
}
