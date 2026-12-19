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
    val rangeCacheBypasses: Long,
    val decodeUnderruns: Long,
)

internal class DesktopPlaybackDiagnosticsBinding(initialTrace: DesktopPlaybackTrace? = null) {
    private var trace: DesktopPlaybackTrace? = initialTrace
    private var pendingHits = 0L
    private var pendingMisses = 0L
    private var pendingBypasses = 0L
    private var pendingUnderruns = 0L
    /** Timestamp of the first PCM prepared before this deck was selected. */
    private var pendingPcmAtNanos: Long? = null

    @Synchronized fun mark(stage: String) {
        val current = trace
        if (current != null) {
            current.mark(stage)
        } else if (stage == "pcm" && pendingPcmAtNanos == null) {
            // Preserve the readiness fact without inserting a pre-click timestamp into the trace.
            pendingPcmAtNanos = System.nanoTime()
        }
    }

    @Synchronized fun attach(trace: DesktopPlaybackTrace) {
        if (this.trace === trace) return
        check(this.trace == null) { "playback diagnostics binding is already attached to another trace" }
        trace.recordRangeCacheHit(pendingHits)
        trace.recordRangeCacheMiss(pendingMisses)
        trace.recordRangeCacheBypass(pendingBypasses)
        trace.recordDecodeUnderrun(pendingUnderruns)
        pendingPcmAtNanos?.let(trace::markPrefetchedPcmReady)
        pendingHits = 0L; pendingMisses = 0L; pendingBypasses = 0L; pendingUnderruns = 0L
        pendingPcmAtNanos = null
        this.trace = trace
    }

    @Synchronized fun recordRangeCacheHit() {
        val current = trace
        if (current == null) pendingHits++ else current.recordRangeCacheHit()
    }
    @Synchronized fun recordRangeCacheMiss() {
        val current = trace
        if (current == null) pendingMisses++ else current.recordRangeCacheMiss()
    }
    @Synchronized fun recordRangeCacheBypass() {
        val current = trace
        if (current == null) pendingBypasses++ else current.recordRangeCacheBypass()
    }
    @Synchronized fun recordDecodeUnderrun() {
        val current = trace
        if (current == null) pendingUnderruns++ else current.recordDecodeUnderrun()
    }
}

internal class DesktopPlaybackTrace(private val id: Long, private val click: Long) {
    private val points = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val reported = java.util.concurrent.atomic.AtomicBoolean()
    private val rangeCacheHits = AtomicLong()
    private val rangeCacheMisses = AtomicLong()
    private val rangeCacheBypasses = AtomicLong()
    private val decodeUnderruns = AtomicLong()
    @Volatile private var prefetchedDecoderAgeMs: Long? = null
    @Volatile private var prefetchedPcmAgeAtPromotionMs: Long? = null

    fun mark(stage: String) { points.putIfAbsent(stage, System.nanoTime()) }
    internal fun snapshotStages(): Set<String> = points.keys.toSet()
    internal fun snapshotPrefetchedPcmAgeAtPromotionMs(): Long? = prefetchedPcmAgeAtPromotionMs
    internal fun markPrefetchedPcmReady(readyAtNanos: Long) {
        prefetchedPcmAgeAtPromotionMs = ((System.nanoTime() - readyAtNanos).coerceAtLeast(0L) / 1_000_000L)
    }
    internal fun markPrefetchedReuse(openedAtNanos: Long) {
        prefetchedDecoderAgeMs = ((System.nanoTime() - openedAtNanos).coerceAtLeast(0L) / 1_000_000L)
        mark("source")
    }
    internal fun recordRangeCacheHit(count: Long = 1L) { if (count > 0L) rangeCacheHits.addAndGet(count) }
    internal fun recordRangeCacheMiss(count: Long = 1L) { if (count > 0L) rangeCacheMisses.addAndGet(count) }
    internal fun recordRangeCacheBypass(count: Long = 1L) { if (count > 0L) rangeCacheBypasses.addAndGet(count) }
    internal fun recordDecodeUnderrun(count: Long = 1L) { if (count > 0L) decodeUnderruns.addAndGet(count) }
    internal fun snapshotCounts() = DesktopPlaybackCounts(
        rangeCacheHits = rangeCacheHits.get(),
        rangeCacheMisses = rangeCacheMisses.get(),
        rangeCacheBypasses = rangeCacheBypasses.get(),
        decodeUnderruns = decodeUnderruns.get(),
    )
    fun submitted(queuedUs: Long) {
        if (!reported.compareAndSet(false, true)) return
        mark("output")
        // Snapshot a handful of timestamps on the audio thread; format and log on a daemon.
        val snapshot = points.toMap()
        // These are counters from this decoder/track only, captured at first output.
        val counts = snapshotCounts()
        val prefetchedAgeMs = prefetchedDecoderAgeMs
        val prefetchedPcmAge = prefetchedPcmAgeAtPromotionMs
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
                "prefetchedDeckReused=${prefetchedAgeMs != null} prefetchedDecoderAgeMs=${prefetchedAgeMs ?: "unavailable"} " +
                "prefetchedPcmReadyBeforePromotion=${prefetchedPcmAge != null} prefetchedPcmAgeAtPromotionMs=${prefetchedPcmAge ?: "unavailable"} " +
                "rangeCacheHitsBeforeFirstOutput=${counts.rangeCacheHits} rangeCacheMissesBeforeFirstOutput=${counts.rangeCacheMisses} " +
                "rangeCacheBypassesBeforeFirstOutput=${counts.rangeCacheBypasses} decodeUnderrunsBeforeFirstOutput=${counts.decodeUnderruns} heapUsedBytes=${Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory()} " +
                "processCpuLoad=${os?.processCpuLoad} processCpuTimeNs=${os?.processCpuTime} (submission is not acoustic TTFAA)")
        }
    }
}
