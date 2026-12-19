package com.music.bitchord.desktop

import java.lang.management.ManagementFactory
import java.util.concurrent.atomic.AtomicLong

/** Opt in with -Dbitchord.playback.diagnostics=true. No URL/song/account content is logged. */
internal object DesktopPlaybackDiagnostics {
    val enabled = java.lang.Boolean.getBoolean("bitchord.playback.diagnostics")
    private val sequence = AtomicLong()
    private val logger by lazy {
        java.util.concurrent.ThreadPoolExecutor(1, 1, 30, java.util.concurrent.TimeUnit.SECONDS,
            java.util.concurrent.ArrayBlockingQueue<Runnable>(32),
            { task -> Thread(task, "BitChord-PlaybackTiming").apply { isDaemon = true } },
            java.util.concurrent.ThreadPoolExecutor.DiscardOldestPolicy()).apply { allowCoreThreadTimeOut(true) }
    }
    fun report(task: () -> Unit) { logger.execute(task) }
    fun begin(clickedAt: Long): DesktopPlaybackTrace? = if (enabled) DesktopPlaybackTrace(sequence.incrementAndGet(), clickedAt) else null
}

internal data class DesktopPlaybackCounts(
    val rangeCacheHits: Long,
    val rangeCacheMisses: Long,
    val decodeUnderruns: Long,
)

internal class DesktopPlaybackTrace(private val id: Long, private val click: Long) {
    private val points = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val reported = java.util.concurrent.atomic.AtomicBoolean()
    private val rangeCacheHits = AtomicLong()
    private val rangeCacheMisses = AtomicLong()
    private val decodeUnderruns = AtomicLong()

    fun mark(stage: String) { points.putIfAbsent(stage, System.nanoTime()) }
    internal fun recordRangeCacheHit() { rangeCacheHits.incrementAndGet() }
    internal fun recordRangeCacheMiss() { rangeCacheMisses.incrementAndGet() }
    internal fun recordDecodeUnderrun() { decodeUnderruns.incrementAndGet() }
    internal fun snapshotCounts() = DesktopPlaybackCounts(
        rangeCacheHits = rangeCacheHits.get(),
        rangeCacheMisses = rangeCacheMisses.get(),
        decodeUnderruns = decodeUnderruns.get(),
    )
    fun submitted(queuedUs: Long) {
        if (!reported.compareAndSet(false, true)) return
        mark("output")
        // Snapshot a handful of timestamps on the audio thread; format and log on a daemon.
        val snapshot = points.toMap()
        // These are counters from this decoder/track only, captured at first output.
        val counts = snapshotCounts()
        DesktopPlaybackDiagnostics.report {
            fun delta(from: String?, to: String): String {
                val end = snapshot[to] ?: return "unavailable"
                val start = if (from == null) click else snapshot[from] ?: return "unavailable"
                return "%.3f".format(java.util.Locale.ROOT, (end - start) / 1e6)
            }
            val os = ManagementFactory.getOperatingSystemMXBean() as? com.sun.management.OperatingSystemMXBean
            DesktopTrackLog.log("playback timing id=$id clickEngineMs=${delta(null, "engine")} engineSourceMs=${delta("engine", "source")} " +
                "sourceInputMs=${delta("source", "input")} inputProbeMs=${delta("input", "probe")} probeCodecMs=${delta("probe", "open")} sourceOpenMs=${delta("source", "open")} openPcmMs=${delta("open", "pcm")} pcmOutputMs=${delta("pcm", "output")} " +
                "submissionProxyMs=${delta(null, "output")} queuedOutputUs=$queuedUs " +
                "rangeCacheHitsBeforeFirstOutput=${counts.rangeCacheHits} rangeCacheMissesBeforeFirstOutput=${counts.rangeCacheMisses} " +
                "decodeUnderrunsBeforeFirstOutput=${counts.decodeUnderruns} heapUsedBytes=${Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory()} " +
                "processCpuLoad=${os?.processCpuLoad} processCpuTimeNs=${os?.processCpuTime} (submission is not acoustic TTFAA)")
        }
    }
}
