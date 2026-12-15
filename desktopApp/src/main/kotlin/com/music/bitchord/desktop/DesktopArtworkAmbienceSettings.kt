package com.music.bitchord.desktop

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** User-facing switches for artwork-derived ambience; both settings are independent of the theme. */
internal object DesktopArtworkAmbienceSettings {
    private const val KEY_APP_WIDE = "artwork_ambience_app_wide"
    private const val KEY_PLAYLIST_HEADER = "artwork_ambience_playlist_header"

    private val persistence = DesktopPersistence()
    private val _appWideEnabled = MutableStateFlow(persistence.boolean(KEY_APP_WIDE, false))
    private val _playlistHeaderEnabled = MutableStateFlow(persistence.boolean(KEY_PLAYLIST_HEADER, true))

    /** Uses the currently playing cover as a restrained tint across the window backdrop. */
    val appWideEnabled: StateFlow<Boolean> = _appWideEnabled

    /** The existing cover glow/blur behind playlist covers; enabled by default to preserve current appearance. */
    val playlistHeaderEnabled: StateFlow<Boolean> = _playlistHeaderEnabled

    fun setAppWideEnabled(enabled: Boolean) {
        persistence.saveBoolean(KEY_APP_WIDE, enabled)
        _appWideEnabled.value = enabled
    }

    fun setPlaylistHeaderEnabled(enabled: Boolean) {
        persistence.saveBoolean(KEY_PLAYLIST_HEADER, enabled)
        _playlistHeaderEnabled.value = enabled
    }
}
