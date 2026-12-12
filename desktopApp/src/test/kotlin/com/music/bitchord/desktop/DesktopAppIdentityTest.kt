package com.music.bitchord.desktop

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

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
        assertEquals(
            Path.of("/test/local-appdata", DesktopAppIdentity.CACHE_DIRECTORY),
            DesktopAppIdentity.cacheDirectory(
                environment = mapOf("LOCALAPPDATA" to "/test/local-appdata"),
                home = "/test/home",
                windows = true,
            ),
        )
        assertEquals(
            Path.of("/test/cache", DesktopAppIdentity.CACHE_DIRECTORY),
            DesktopAppIdentity.cacheDirectory(
                environment = mapOf("XDG_CACHE_HOME" to "/test/cache"),
                home = "/test/home",
                windows = false,
            ),
        )
        assertEquals(
            Path.of("/test/state", DesktopAppIdentity.STATE_DIRECTORY),
            DesktopAppIdentity.stateDirectory(
                environment = mapOf("XDG_STATE_HOME" to "/test/state"),
                home = "/test/home",
                windows = false,
            ),
        )
        assertEquals(Path.of("/test/home", "Music", "BitChord Custom"), DesktopAppIdentity.downloadsDirectory("/test/home"))
        assertEquals(
            Path.of("/test/home", ".bitchord-custom", "connect-secrets"),
            DesktopAppIdentity.connectSecretsDirectory("/test/home"),
        )
    }

    @Test
    fun updaterIsPinnedToTheForkRatherThanTheOriginalProject() {
        assertEquals("mYagoSec/BitChord-Desktop-Revived-Fork", DesktopUpdateChecker.REPOSITORY)
        assertEquals(DesktopAppIdentity.UPDATE_REPOSITORY, DesktopUpdateChecker.REPOSITORY)
    }
}
