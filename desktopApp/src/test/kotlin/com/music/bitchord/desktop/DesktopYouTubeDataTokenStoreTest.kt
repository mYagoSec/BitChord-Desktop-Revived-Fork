package com.music.bitchord.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.Locale
import java.util.UUID
import java.util.prefs.Preferences

class DesktopYouTubeDataTokenStoreTest {
    private class FakeBackend : DesktopYouTubeDataTokenStore.Backend {
        val stored = mutableMapOf<String, String>()
        var available = true

        override fun put(key: String, token: String): Boolean {
            if (!available) return false
            stored[key] = token
            return true
        }

        override fun get(key: String): String? = stored[key]

        override fun remove(key: String): Boolean {
            if (!available) return false
            stored.remove(key)
            return true
        }
    }

    @Test
    fun missingSecureStorageKeepsRefreshTokenInMemoryOnly() {
        val store = DesktopYouTubeDataTokenStore(null)
        assertFalse(store.put("youtube-client", "oidc-subject-1", "refresh-token"))
        assertEquals("refresh-token", store.get("youtube-client", "oidc-subject-1"))
        assertTrue(store.isSessionOnly("youtube-client", "oidc-subject-1"))
        assertNull(DesktopYouTubeDataTokenStore(null).get("youtube-client", "oidc-subject-1"))

        store.remove("youtube-client", "oidc-subject-1")
        assertNull(store.get("youtube-client", "oidc-subject-1"))
        assertFalse(store.isSessionOnly("youtube-client", "oidc-subject-1"))
    }

    @Test
    fun secureBackendPersistsTokensAcrossStoreInstancesAndSupportsDeletion() {
        val backend = FakeBackend()
        val first = DesktopYouTubeDataTokenStore(backend)
        assertTrue(first.put("youtube-client", "oidc-subject-1", "refresh-token"))
        assertFalse(first.isSessionOnly("youtube-client", "oidc-subject-1"))
        assertEquals(
            "refresh-token",
            DesktopYouTubeDataTokenStore(backend).get("youtube-client", "oidc-subject-1"),
        )

        first.remove("youtube-client", "oidc-subject-1")
        assertNull(DesktopYouTubeDataTokenStore(backend).get("youtube-client", "oidc-subject-1"))
    }

    @Test
    fun failedReplacementOrDeletionCannotResurrectAnOldPersistentToken() {
        val backend = FakeBackend()
        val store = DesktopYouTubeDataTokenStore(backend)
        assertTrue(store.put("youtube-client", "oidc-subject-1", "old-token"))

        backend.available = false
        assertFalse(store.put("youtube-client", "oidc-subject-1", "new-token"))
        assertTrue(store.isSessionOnly("youtube-client", "oidc-subject-1"))
        assertEquals("new-token", store.get("youtube-client", "oidc-subject-1"))

        store.remove("youtube-client", "oidc-subject-1")
        assertNull(store.get("youtube-client", "oidc-subject-1"))
        backend.available = true
        assertNull(store.get("youtube-client", "oidc-subject-1"))

        assertTrue(store.put("youtube-client", "oidc-subject-1", "replacement-token"))
        assertEquals("replacement-token", store.get("youtube-client", "oidc-subject-1"))
    }

    @Test
    fun persistentKeyUsesClientAndOpaqueSubjectWithoutEmailNormalization() {
        val subjectKey = DesktopYouTubeDataTokenStore.key("client-a", "GoogleOpaqueSubject")
        assertEquals(64, subjectKey.length)
        assertFalse(subjectKey.contains("GoogleOpaqueSubject"))
        assertEquals(
            subjectKey,
            DesktopYouTubeDataTokenStore.key("client-a", "GoogleOpaqueSubject"),
        )
        assertNotEquals(
            subjectKey,
            DesktopYouTubeDataTokenStore.key("client-a", "googleopaquesubject"),
        )
        assertNotEquals(
            subjectKey,
            DesktopYouTubeDataTokenStore.key("client-b", "GoogleOpaqueSubject"),
        )
    }

    @Test
    fun youtubeStorageNamespaceIsIndependentFromDrive() {
        assertNotEquals(
            DesktopAppIdentity.DRIVE_PREFERENCES_NODE,
            DesktopAppIdentity.YOUTUBE_DATA_PREFERENCES_NODE,
        )
        assertNotEquals(
            DesktopAppIdentity.DRIVE_SECRET_SERVICE,
            DesktopAppIdentity.YOUTUBE_DATA_SECRET_SERVICE,
        )
    }

    @Test
    fun windowsDpapiWritesCiphertextAndSupportsSubjectBoundRoundTrip() {
        assumeTrue(System.getProperty("os.name").lowercase(Locale.ROOT).startsWith("windows"))
        val prefs = Preferences.userRoot().node("bitchord-youtube-data-test/" + UUID.randomUUID())
        try {
            val key = DesktopYouTubeDataTokenStore.key("client", "oidc-subject")
            val other = DesktopYouTubeDataTokenStore.key("client", "other-subject")
            val token = "fake-youtube-refresh-token"
            val backend = WindowsYouTubeDataDpapiBackend(prefs)

            assertTrue(backend.put(key, token))
            val encrypted = prefs.getByteArray(key, null)
            assertTrue(encrypted != null)
            assertFalse(encrypted!!.contentEquals(token.toByteArray()))
            assertFalse(encrypted.toString(Charsets.UTF_8).contains(token))
            assertEquals(token, WindowsYouTubeDataDpapiBackend(prefs).get(key))

            prefs.putByteArray(other, encrypted)
            assertTrue(runCatching { backend.get(other) }.isFailure)
            assertTrue(backend.remove(key))
            assertNull(backend.get(key))
        } finally {
            prefs.removeNode()
        }
    }
}
