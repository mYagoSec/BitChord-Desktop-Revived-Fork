package com.music.bitchord.desktop

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Visual treatment for release-cover depth, separate from the broad collection-header wash. */
internal data class DesktopReleaseCoverDepthStyle(
    val enabled: Boolean,
    val elevationDp: Float,
    val ambientAlpha: Float,
    val spotAlpha: Float,
)

internal fun desktopReleaseCoverDepthStyle(
    enabled: Boolean,
    isDark: Boolean,
): DesktopReleaseCoverDepthStyle = when {
    !enabled -> DesktopReleaseCoverDepthStyle(
        enabled = false,
        elevationDp = 0f,
        ambientAlpha = 0f,
        spotAlpha = 0f,
    )
    isDark -> DesktopReleaseCoverDepthStyle(
        enabled = true,
        elevationDp = 10f,
        ambientAlpha = 0.18f,
        spotAlpha = 0.26f,
    )
    else -> DesktopReleaseCoverDepthStyle(
        enabled = true,
        elevationDp = 10f,
        ambientAlpha = 0.10f,
        spotAlpha = 0.16f,
    )
}

/** User-facing switches for artwork-derived ambience; all settings are independent of the theme. */
internal object DesktopArtworkAmbienceSettings {
    private const val KEY_APP_WIDE = "artwork_ambience_app_wide"
    private const val KEY_PLAYLIST_HEADER = "artwork_ambience_playlist_header"
    private const val KEY_RELEASE_COVER_DEPTH = "artwork_release_cover_depth"

    private val persistence = DesktopPersistence()
    private val _appWideEnabled = MutableStateFlow(persistence.boolean(KEY_APP_WIDE, false))
    private val _playlistHeaderEnabled = MutableStateFlow(persistence.boolean(KEY_PLAYLIST_HEADER, true))
    private val _releaseCoverDepthEnabled = MutableStateFlow(persistence.boolean(KEY_RELEASE_COVER_DEPTH, true))

    /** Uses the currently playing cover as a restrained tint across the window backdrop. */
    val appWideEnabled: StateFlow<Boolean> = _appWideEnabled

    /** Broad, cover-derived colour wash behind album and playlist headers; enabled by default. */
    val playlistHeaderEnabled: StateFlow<Boolean> = _playlistHeaderEnabled

    /** Subtle shadow beneath album and playlist artwork; independent of the header wash. */
    val releaseCoverDepthEnabled: StateFlow<Boolean> = _releaseCoverDepthEnabled

    fun setAppWideEnabled(enabled: Boolean) {
        persistence.saveBoolean(KEY_APP_WIDE, enabled)
        _appWideEnabled.value = enabled
    }

    fun setPlaylistHeaderEnabled(enabled: Boolean) {
        persistence.saveBoolean(KEY_PLAYLIST_HEADER, enabled)
        _playlistHeaderEnabled.value = enabled
    }

    fun setReleaseCoverDepthEnabled(enabled: Boolean) {
        persistence.saveBoolean(KEY_RELEASE_COVER_DEPTH, enabled)
        _releaseCoverDepthEnabled.value = enabled
    }
}
