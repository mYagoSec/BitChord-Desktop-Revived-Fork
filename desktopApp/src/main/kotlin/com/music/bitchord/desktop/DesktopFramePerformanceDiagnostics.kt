package com.music.bitchord.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive

private const val FRAME_SAMPLE_WINDOW_NANOS = 5_000_000_000L
private const val SLOW_FRAME_NANOS = 33_333_333L
private const val SEVERE_FRAME_NANOS = 50_000_000L

internal data class DesktopFrameWindowStats(
    val frameCount: Int,
    val slowFrames: Int,
    val severeFrames: Int,
    val averageFrameNanos: Long?,
    val worstFrameNanos: Long?,
)

internal fun summarizeDesktopFrameIntervals(intervals: List<Long>): DesktopFrameWindowStats {
    if (intervals.isEmpty()) {
        return DesktopFrameWindowStats(0, 0, 0, null, null)
    }
    val valid = intervals.filter { it > 0L }
    if (valid.isEmpty()) {
        return DesktopFrameWindowStats(intervals.size, 0, 0, null, null)
    }
    return DesktopFrameWindowStats(
        frameCount = valid.size,
        slowFrames = valid.count { it >= SLOW_FRAME_NANOS },
        severeFrames = valid.count { it >= SEVERE_FRAME_NANOS },
        averageFrameNanos = valid.sum() / valid.size,
        worstFrameNanos = valid.maxOrNull(),
    )
}

/**
 * Opt-in foreground frame-interval sampler. It records one aggregate every five seconds
 * instead of writing on every frame, and fully stops while the native window is hidden.
 */
@Composable
internal fun DesktopFramePerformanceDiagnostics() {
    val enabled = DesktopStartupDiagnostics.isEnabled
    val windowVisible by DesktopWindowVisibility.visible.collectAsState()

    LaunchedEffect(enabled, windowVisible) {
        if (!enabled || !windowVisible) return@LaunchedEffect

        val intervals = ArrayList<Long>(360)
        var firstFrameNanos = 0L
        var previousFrameNanos = 0L

        while (isActive) {
            val frameNanos = withFrameNanos { it }
            if (firstFrameNanos == 0L) firstFrameNanos = frameNanos
            if (previousFrameNanos != 0L && frameNanos > previousFrameNanos) {
                intervals += frameNanos - previousFrameNanos
            }
            previousFrameNanos = frameNanos

            if (frameNanos - firstFrameNanos >= FRAME_SAMPLE_WINDOW_NANOS) {
                val windowMs = (frameNanos - firstFrameNanos) / 1_000_000L
                val summary = summarizeDesktopFrameIntervals(intervals)
                DesktopPlaybackDiagnostics.report {
                    DesktopTrackLog.log(
                        "[FRAME_DIAGNOSTICS] windowMs=$windowMs frames=${summary.frameCount} " +
                            "slow33ms=${summary.slowFrames} severe50ms=${summary.severeFrames} " +
                            "averageFrameMs=${summary.averageFrameNanos?.div(1_000_000.0) ?: "n/a"} " +
                            "worstFrameMs=${summary.worstFrameNanos?.div(1_000_000.0) ?: "n/a"}",
                    )
                }
                intervals.clear()
                firstFrameNanos = frameNanos
            }
        }
    }
}
