package com.music.bitchord.desktop

import com.music.bitchord.playback.PlaybackPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull

/**
 * Emits local engine samples only while the phone is not the active audio output.
 *
 * When remote playback takes ownership, local clock samples stop immediately. When ownership
 * returns to this desktop, combine emits the newest local engine snapshot without waiting for
 * another decoder tick.
 */
internal fun localPlaybackPositionUpdates(
    localPlayback: Flow<DesktopPlaybackState>,
    remotePlaybackActive: Flow<Boolean>,
): Flow<DesktopPlaybackState> =
    combine(localPlayback, remotePlaybackActive) { localState, remoteActive ->
        localState.takeUnless { remoteActive }
    }.filterNotNull()

/** Publishes an audio-thread sample into the stable clock object without moving clock reads up the UI tree. */
internal fun DesktopPlaybackState.reportTo(position: PlaybackPosition) {
    position.report(
        positionMs = positionMs,
        sampledAtNanos = positionSampledAtNanos,
        isPlaying = isPlaying,
        seekIdentity = seeks,
        advancing = isPlaying && !isLoading && !awaitingAudio,
    )
}
