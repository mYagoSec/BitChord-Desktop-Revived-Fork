package com.music.bitchord.desktop

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Windows' System Media Transport Controls — the volume flyout's media card,
 * the lock screen, and the media keys.
 *
 * The Windows counterpart of [DesktopMprisController], and the same contract:
 * the player hands it state, it hands back button presses. What it talks to is
 * WinRT, which the JVM cannot reach, so the work happens in `bitchord_smtc.dll`
 * beside the analyser.
 *
 * Absent, everything here is a no-op. The library is only built by MSVC, so a
 * Linux cross-build of the Windows archive has no SMTC in it — the installers,
 * which CI builds on Windows, do.
 */
internal object DesktopWindowsMedia {

    private val started = AtomicBoolean(false)

    private val shutdownHookAdded = AtomicBoolean(false)

    @Volatile
    private var controller: Controller? = null

    /** What a media key does, filled in by the player. */
    internal class Controller(
        val onPlay: () -> Unit,
        val onPause: () -> Unit,
        val onNext: () -> Unit,
        val onPrevious: () -> Unit,
        val onStop: () -> Unit,
        val onSeek: (Long) -> Unit,
    )

    private val available: Boolean by lazy {
        if (!DesktopPlatform.isWindows) return@lazy false
        runCatching { DesktopAnalysisRuntime.loadNative(LIBRARY) }
            .onFailure { DesktopTrackLog.log("Windows media controls unavailable: ${it.message}") }
            .isSuccess
    }

    fun start(controller: Controller) {
        // Held whether or not the library is there, so what a button does is
        // decided in one place and can be checked without Windows.
        this.controller = controller
        if (!available || !started.compareAndSet(false, true)) return
        if (!nativeStart()) {
            started.set(false)
            DesktopTrackLog.log("Windows media controls could not be created")
            return
        }
        // Quitting from the tray is exitProcess, which never reaches the window's onDispose. The
        // library's pump thread was then still running when the DLL unloaded, and destroying a
        // joinable std::thread aborts the process — every quit ended in a native crash.
        if (shutdownHookAdded.compareAndSet(false, true)) {
            Runtime.getRuntime().addShutdownHook(Thread(::stop, "bitchord-smtc-stop"))
        }
    }

    fun stop() {
        if (!started.compareAndSet(true, false)) return
        controller = null
        runCatching { nativeStop() }
    }

    /** Publishes the current track. Called on every change the shell would show. */
    fun publish(state: DesktopPlaybackState) {
        if (!started.get()) return
        val song = state.song
        runCatching {
            nativeUpdate(
                song?.title.orEmpty(),
                song?.artist.orEmpty(),
                song?.albumName.orEmpty(),
                song?.thumbnailUrl.orEmpty(),
                state.isPlaying,
                state.positionMs,
                state.durationMs,
            )
        }
    }

    /**
     * Publishes just the timeline. Position changes often, while title/artwork do not; keeping
     * this separate avoids reloading the thumbnail every time the playhead advances.
     */
    fun publishPosition(state: DesktopPlaybackState) {
        if (!started.get()) return
        runCatching {
            nativeUpdatePosition(
                state.positionMs.coerceAtLeast(0L),
                state.durationMs.coerceAtLeast(0L),
            )
        }
    }

    /** Called from the native side when a media key or the shell's card is used. */
    @JvmStatic
    fun onButton(button: Int) {
        dispatchButton(controller, button)
    }

    /** Pure callback routing, separated so unit tests never have to start the WinRT message pump. */
    internal fun dispatchButton(target: Controller?, button: Int) {
        val callbackTarget = target ?: return
        when (button) {
            BUTTON_PLAY -> callbackTarget.onPlay()
            BUTTON_PAUSE -> callbackTarget.onPause()
            BUTTON_NEXT -> callbackTarget.onNext()
            BUTTON_PREVIOUS -> callbackTarget.onPrevious()
            BUTTON_STOP -> callbackTarget.onStop()
        }
    }

    /** The shell's seek bar sends an absolute position in milliseconds. */
    @JvmStatic
    fun onSeek(positionMs: Long) {
        dispatchSeek(controller, positionMs)
    }

    /** Pure seek routing, shared by the native callback and the desktop unit tests. */
    internal fun dispatchSeek(target: Controller?, positionMs: Long) {
        target?.onSeek?.invoke(positionMs.coerceAtLeast(0L))
    }

    private external fun nativeStart(): Boolean
    private external fun nativeStop()
    private external fun nativeUpdate(
        title: String,
        artist: String,
        album: String,
        artUrl: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
    )

    private external fun nativeUpdatePosition(positionMs: Long, durationMs: Long)

    private const val LIBRARY = "bitchord_smtc"

    private const val BUTTON_PLAY = 0
    private const val BUTTON_PAUSE = 1
    private const val BUTTON_NEXT = 2
    private const val BUTTON_PREVIOUS = 3
    private const val BUTTON_STOP = 4
}
