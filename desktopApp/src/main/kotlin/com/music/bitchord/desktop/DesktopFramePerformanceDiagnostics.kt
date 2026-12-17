package com.music.bitchord.desktop

private const val FRAME_SAMPLE_WINDOW_NANOS = 5_000_000_000L
private const val SLOW_FRAME_NANOS = 33_333_333L
private const val SEVERE_FRAME_NANOS = 50_000_000L
// The app can legitimately stop drawing while idle. Do not treat the first draw after
// a long idle/minimized interval as a single enormous frame.
private const val MAX_CONTIGUOUS_DRAW_GAP_NANOS = 1_000_000_000L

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
 * Passive draw-interval sampler. It observes existing root-window draws rather than awaiting
 * frame-clock ticks, so diagnostics do not schedule continuous frames or animate the UI.
 */
internal object DesktopFramePerformanceDiagnostics {
    private val lock = Any()
    private val intervals = ArrayList<Long>(360)
    private var previousDrawNanos = 0L
    private var windowStartNanos = 0L

    fun onFrameDrawn(nowNanos: Long = System.nanoTime()) {
        if (!DesktopStartupDiagnostics.isEnabled) return

        val summary = synchronized(lock) {
            val previous = previousDrawNanos
            previousDrawNanos = nowNanos
            if (previous == 0L || nowNanos <= previous) {
                intervals.clear()
                windowStartNanos = nowNanos
                return@synchronized null
            }

            val delta = nowNanos - previous
            if (delta > MAX_CONTIGUOUS_DRAW_GAP_NANOS) {
                // No redraws for a long interval usually means idle/minimized, not a slow frame.
                intervals.clear()
                windowStartNanos = nowNanos
                return@synchronized null
            }

            intervals += delta
            if (windowStartNanos == 0L) windowStartNanos = previous
            if (nowNanos - windowStartNanos < FRAME_SAMPLE_WINDOW_NANOS) {
                null
            } else {
                summarizeDesktopFrameIntervals(intervals).also {
                    intervals.clear()
                    windowStartNanos = nowNanos
                }
            }
        }

        if (summary != null) {
            DesktopPlaybackDiagnostics.report {
                DesktopTrackLog.log(
                    "[FRAME_DIAGNOSTICS] sampler=actual-draws frames=${summary.frameCount} " +
                        "slow33ms=${summary.slowFrames} severe50ms=${summary.severeFrames} " +
                        "averageFrameMs=${summary.averageFrameNanos?.div(1_000_000.0) ?: "n/a"} " +
                        "worstFrameMs=${summary.worstFrameNanos?.div(1_000_000.0) ?: "n/a"}",
                )
            }
        }
    }

    internal fun resetForTests() = synchronized(lock) {
        intervals.clear()
        previousDrawNanos = 0L
        windowStartNanos = 0L
    }
}
