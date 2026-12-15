package com.music.bitchord.desktop

import java.nio.file.Path

/**
 * Namespaces owned by the customized desktop fork.
 *
 * Keep these distinct from the upstream BitChord identifiers so a portable test build can
 * coexist with an existing upstream installation without sharing settings, credentials or files.
 */
internal object DesktopAppIdentity {
    const val DISPLAY_NAME = "BitChord Custom"
    const val PREFERENCES_NODE = "com.music.bitchord.custom"
    const val STATS_PREFERENCES_NODE = "$PREFERENCES_NODE/stats"
    const val PIP_PREFERENCES_NODE = "$PREFERENCES_NODE/pip-v2"
    const val WINDOW_PREFERENCES_NODE = "$PREFERENCES_NODE/window"
    const val DRIVE_PREFERENCES_NODE = "$PREFERENCES_NODE/drive-auth"

    const val DRIVE_SECRET_SERVICE = "bitchord-custom-drive-v1"
    const val YOUTUBE_DATA_PREFERENCES_NODE = "$PREFERENCES_NODE/youtube-data-auth"
    const val YOUTUBE_DATA_SECRET_SERVICE = "bitchord-custom-youtube-data-v1"
    const val CACHE_DIRECTORY = "bitchord-custom"
    const val STATE_DIRECTORY = "bitchord-custom"
    const val DOWNLOAD_DIRECTORY = "BitChord Custom"
    const val BACKUP_APP_TAG = "bitchord-custom"
    const val UPDATE_REPOSITORY = "mYagoSec/BitChord-Desktop-Revived-Fork"

    fun cacheDirectory(
        environment: Map<String, String> = System.getenv(),
        home: String = System.getProperty("user.home"),
        windows: Boolean = DesktopPlatform.isWindows,
    ): Path {
        val configured = environment[if (windows) "LOCALAPPDATA" else "XDG_CACHE_HOME"]
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { Path.of(it) }.getOrNull() }
            ?.takeIf { it.isAbsolute }
        val base = configured ?: if (windows) Path.of(home, "AppData", "Local") else Path.of(home, ".cache")
        return base.resolve(CACHE_DIRECTORY)
    }

    fun stateDirectory(
        environment: Map<String, String> = System.getenv(),
        home: String = System.getProperty("user.home"),
        windows: Boolean = DesktopPlatform.isWindows,
    ): Path {
        val configured = environment[if (windows) "LOCALAPPDATA" else "XDG_STATE_HOME"]
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { Path.of(it) }.getOrNull() }
            ?.takeIf { it.isAbsolute }
        val base = configured ?: if (windows) Path.of(home, "AppData", "Local") else Path.of(home, ".local", "state")
        return base.resolve(STATE_DIRECTORY)
    }

    fun downloadsDirectory(home: String = System.getProperty("user.home")): Path =
        Path.of(home, "Music", DOWNLOAD_DIRECTORY)

    fun connectSecretsDirectory(home: String = System.getProperty("user.home")): Path =
        Path.of(home, ".bitchord-custom", "connect-secrets")
}
