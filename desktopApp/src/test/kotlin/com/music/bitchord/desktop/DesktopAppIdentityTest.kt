package com.music.bitchord.desktop

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DesktopAppIdentityTest {
    @Test
    fun customNamespacesDoNotReuseUpstreamPreferences() {
        assertNotEquals("com.music.bitchord.desktop", DesktopAppIdentity.PREFERENCES_NODE)
        assertNotEquals("com.music.bitchord.desktop.stats", DesktopAppIdentity.STATS_PREFERENCES_NODE)
        assertNotEquals("com.music.bitchord.desktop/pip-v2", DesktopAppIdentity.PIP_PREFERENCES_NODE)
        assertNotEquals("com.music.bitchord.desktop/window", DesktopAppIdentity.WINDOW_PREFERENCES_NODE)

        assertEquals(DesktopAppIdentity.PREFERENCES_NODE, DesktopSettingsBackup.MAIN_NODE)
        assertEquals(DesktopAppIdentity.PIP_PREFERENCES_NODE, DesktopSettingsBackup.PIP_NODE)
        assertEquals(DesktopAppIdentity.WINDOW_PREFERENCES_NODE, DesktopSettingsBackup.WINDOW_NODE)
        assertEquals(DesktopAppIdentity.STATS_PREFERENCES_NODE, DesktopSettingsReset.STATS_PREFERENCES_NODE)
    }

    @Test
    fun fileStorageUsesDedicatedCustomDirectories() {
        // Derive absolute paths with the host filesystem provider so this test is portable to
        // both Windows drive-letter paths and POSIX paths.
        val home = Path.of(System.getProperty("user.home"), "bitchord-identity-test").toAbsolutePath()
        val localAppData = home.resolve("LocalAppData")
        val cache = home.resolve("cache")
        val state = home.resolve("state")

        assertEquals(
            localAppData.resolve(DesktopAppIdentity.CACHE_DIRECTORY),
            DesktopAppIdentity.cacheDirectory(
                environment = mapOf("LOCALAPPDATA" to localAppData.toString()),
                home = home.toString(),
                windows = true,
            ),
        )
        assertEquals(
            cache.resolve(DesktopAppIdentity.CACHE_DIRECTORY),
            DesktopAppIdentity.cacheDirectory(
                environment = mapOf("XDG_CACHE_HOME" to cache.toString()),
                home = home.toString(),
                windows = false,
            ),
        )
        assertEquals(
            state.resolve(DesktopAppIdentity.STATE_DIRECTORY),
            DesktopAppIdentity.stateDirectory(
                environment = mapOf("XDG_STATE_HOME" to state.toString()),
                home = home.toString(),
                windows = false,
            ),
        )
        assertEquals(Path.of(home.toString(), "Music", "BitChord Custom"), DesktopAppIdentity.downloadsDirectory(home.toString()))
        assertEquals(
            Path.of(home.toString(), ".bitchord-custom", "connect-secrets"),
            DesktopAppIdentity.connectSecretsDirectory(home.toString()),
        )
    }

    @Test
    fun updaterIsPinnedToTheForkRatherThanTheOriginalProject() {
        assertEquals("mYagoSec/BitChord-Desktop-Revived-Fork", DesktopUpdateChecker.REPOSITORY)
        assertEquals(DesktopAppIdentity.UPDATE_REPOSITORY, DesktopUpdateChecker.REPOSITORY)
    }

    @Test
    fun youtubeDataOAuthUsesIndependentCredentialNamespaces() {
        assertNotEquals(
            DesktopAppIdentity.DRIVE_PREFERENCES_NODE,
            DesktopAppIdentity.YOUTUBE_DATA_PREFERENCES_NODE,
        )
        assertNotEquals(
            DesktopAppIdentity.DRIVE_SECRET_SERVICE,
            DesktopAppIdentity.YOUTUBE_DATA_SECRET_SERVICE,
        )
        assertTrue(DesktopAppIdentity.YOUTUBE_DATA_PREFERENCES_NODE.endsWith("youtube-data-auth"))
    }
}
