package com.music.bitchord.desktop

import java.lang.management.ManagementFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** Per-track startup timings are on by default; opt out with -Dbitchord.playback.diagnostics.disabled=true. */
internal object DesktopPlaybackDiagnostics {
    val enabled = !java.lang.Boolean.getBoolean("bitchord.playback.diagnostics.disabled")
    private val sequence = AtomicLong()
    private val logger by lazy {
        java.util.concurrent.ThreadPoolExecutor(1, 1, 30, java.util.concurrent.TimeUnit.SECONDS,
            java.util.concurrent.ArrayBlockingQueue<Runnable>(32),
            { task -> Thread(task, "BitChord-PlaybackTiming").apply { isDaemon = true } },
            java.util.concurrent.ThreadPoolExecutor.DiscardOldestPolicy()).apply { allowCoreThreadTimeOut(true) }
    }

    private data class ActiveRange(val description: String, val startedAtNanos: Long)
    private val rangeIds = AtomicLong()
    private val activeRanges = ConcurrentHashMap<Long, ActiveRange>()
    private val watchdogStarted = AtomicBoolean()
    private val incidentIds = AtomicLong()
    private val stateLock = Any()

    @Volatile private var expectedPlaying = false
    @Volatile private var firstOutputAtNanos = 0L
    @Volatile private var lastOutputAtNanos = 0L
    @Volatile private var audioThread: Thread? = null
    @Volatile private var decoderWorker: Thread? = null
    @Volatile private var phase = "idle"
    @Volatile private var phaseSinceNanos = System.nanoTime()
    @Volatile private var positionMs = 0L
    @Volatile private var framesWritten = 0L
    @Volatile private var framesPlayed = 0L
    @Volatile private var deviceFramesPlayed = 0L
    @Volatile private var lastDeviceProgressAtNanos = 0L
    @Volatile private var sinkBufferBytes = 0
    @Volatile private var sampleRate = 0
    @Volatile private var channels = 0
    @Volatile private var decoderState = "unavailable"
    @Volatile private var decoderFailureType: String? = null
    @Volatile private var decoderFailureSummary: String? = null
    @Volatile private var decodeQueueMs = 0L
    @Volatile private var decodeUnderrunMs = 0L
    @Volatile private var incidentStartedAtNanos = 0L
    @Volatile private var incidentId = 0L
    @Volatile private var nextIncidentSnapshotNanos = 0L

    fun report(task: () -> Unit) {
        logger.execute {
            try {
                task()
            } catch (failure: VirtualMachineError) {
                throw failure
            } catch (failure: ThreadDeath) {
                throw failure
            } catch (failure: Throwable) {
                // Playback diagnostics are observational only. A missing optional JDK module or
                // a logging failure must never kill this worker or affect the audio engine.
                runCatching {
                    DesktopTrackLog.log(
                        "playback diagnostic task failed: ${failure.javaClass.simpleName}: " +
                            (failure.message?.take(240) ?: "no detail"),
                    )
                }
            }
        }
    }
    fun begin(clickedAt: Long): DesktopPlaybackTrace? =
        if (enabled) DesktopPlaybackTrace(sequence.incrementAndGet(), clickedAt) else null

    /** Called on the audio thread when a new deck becomes the audible deck. */
    fun playbackStarted(
        thread: Thread,
        shouldPlay: Boolean,
        positionMs: Long,
        framesWritten: Long,
        framesPlayed: Long,
        sinkBufferBytes: Int,
        sampleRate: Int,
        channels: Int,
    ) {
        synchronized(stateLock) {
            endIncidentLocked("track-changed")
            audioThread = thread
            expectedPlaying = shouldPlay
            firstOutputAtNanos = 0L
            lastOutputAtNanos = 0L
            phase = "audio-loop"
            phaseSinceNanos = System.nanoTime()
            this.positionMs = positionMs
            this.framesWritten = framesWritten
            this.framesPlayed = framesPlayed
            deviceFramesPlayed = framesPlayed
            lastDeviceProgressAtNanos = System.nanoTime()
            this.sinkBufferBytes = sinkBufferBytes
            this.sampleRate = sampleRate
            this.channels = channels
            decoderState = "starting"
            decoderFailureType = null
            decoderFailureSummary = null
            decodeQueueMs = 0L
            decodeUnderrunMs = 0L
        }
        ensureWatchdog()
        DesktopTrackLog.log(
            "playback diagnostics session started expectedPlaying=$shouldPlay " +
                "sampleRate=$sampleRate channels=$channels sinkBufferBytes=$sinkBufferBytes",
        )
    }

    fun playbackResumed() {
        synchronized(stateLock) {
            if (!expectedPlaying && firstOutputAtNanos != 0L) {
                lastOutputAtNanos = System.nanoTime()
                lastDeviceProgressAtNanos = lastOutputAtNanos
            }
            expectedPlaying = true
            if (phase == "idle") {
                phase = "audio-loop"
                phaseSinceNanos = System.nanoTime()
            }
        }
        ensureWatchdog()
    }

    fun playbackPaused() {
        synchronized(stateLock) {
            expectedPlaying = false
            endIncidentLocked("paused-by-user")
            phase = "paused"
            phaseSinceNanos = System.nanoTime()
        }
    }

    fun playbackStopped() {
        synchronized(stateLock) {
            expectedPlaying = false
            endIncidentLocked("playback-stopped")
            phase = "stopped"
            phaseSinceNanos = System.nanoTime()
        }
    }

    fun updateAudioThread(thread: Thread) {
        audioThread = thread
    }

    /** The current audio-thread operation, set before any potentially blocking native or I/O call. */
    fun setPhase(value: String) {
        if (phase != value) {
            phase = value
            phaseSinceNanos = System.nanoTime()
        }
    }

    fun updateDecoderSnapshot(
        state: String,
        queuedPcmMs: Long,
        underrunMs: Long,
        worker: Thread?,
        failureType: String?,
        failureSummary: String?,
    ) {
        decoderState = state
        decodeQueueMs = queuedPcmMs.coerceAtLeast(0L)
        decodeUnderrunMs = underrunMs.coerceAtLeast(0L)
        decoderWorker = worker
        decoderFailureType = failureType
        decoderFailureSummary = failureSummary
    }

    fun updatePlaybackSnapshot(
        positionMs: Long,
        framesWritten: Long,
        framesPlayed: Long,
        sinkBufferBytes: Int,
        sampleRate: Int,
        channels: Int,
    ) {
        this.positionMs = positionMs.coerceAtLeast(0L)
        this.framesWritten = framesWritten
        this.framesPlayed = framesPlayed
        this.sinkBufferBytes = sinkBufferBytes.coerceAtLeast(0)
        this.sampleRate = sampleRate.coerceAtLeast(0)
        this.channels = channels.coerceAtLeast(0)
    }

    /** Called only after the sink accepted the block; it is the playback-progress heartbeat. */
    fun outputProgress(
        positionMs: Long,
        framesWritten: Long,
        framesPlayed: Long,
        sinkBufferBytes: Int,
        sampleRate: Int,
        channels: Int,
    ) {
        val now = System.nanoTime()
        var recovered: Pair<Long, Long>? = null
        synchronized(stateLock) {
            this.positionMs = positionMs.coerceAtLeast(0L)
            this.framesWritten = framesWritten
            this.framesPlayed = framesPlayed
            this.sinkBufferBytes = sinkBufferBytes.coerceAtLeast(0)
            this.sampleRate = sampleRate.coerceAtLeast(0)
            this.channels = channels.coerceAtLeast(0)
            if (firstOutputAtNanos == 0L) {
                firstOutputAtNanos = now
                // The first accepted block establishes a fresh device-clock baseline.
                deviceFramesPlayed = framesPlayed
                lastDeviceProgressAtNanos = now
            } else if (framesPlayed < deviceFramesPlayed) {
                // The native output may reset its frame counter when the sink is reopened.
                deviceFramesPlayed = framesPlayed
                lastDeviceProgressAtNanos = now
            } else if (framesPlayed > deviceFramesPlayed) {
                deviceFramesPlayed = framesPlayed
                lastDeviceProgressAtNanos = now
            }
            lastOutputAtNanos = now
            if (incidentStartedAtNanos != 0L) {
                recovered = incidentId to ((now - incidentStartedAtNanos).coerceAtLeast(0L) / 1_000_000L)
                incidentStartedAtNanos = 0L
                nextIncidentSnapshotNanos = 0L
            }
        }
        recovered?.let { (id, durationMs) ->
            DesktopTrackLog.log("PLAYBACK_STALL_RECOVERED incident=$id durationMs=$durationMs positionMs=$positionMs")
        }
    }

    fun rangeRequestStarted(description: String): Long {
        val id = rangeIds.incrementAndGet()
        activeRanges[id] = ActiveRange(description, System.nanoTime())
        return id
    }

    fun rangeRequestFinished(id: Long) {
        activeRanges.remove(id)
    }

    private fun ensureWatchdog() {
        if (!watchdogStarted.compareAndSet(false, true)) return
        Thread(::watchdogLoop, "BitChord-PlaybackWatchdog").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    private fun watchdogLoop() {
        while (true) {
            try {
                Thread.sleep(WATCHDOG_INTERVAL_MS)
                inspectPlaybackProgress()
            } catch (_: InterruptedException) {
                // The watchdog is process-scoped and intentionally survives individual track changes.
            } catch (failure: Throwable) {
                runCatching { DesktopTrackLog.log("playback watchdog observer failed: ${failure.javaClass.simpleName}") }
            }
        }
    }

    private fun inspectPlaybackProgress() {
        val now = System.nanoTime()
        val snapshot: StallSnapshot
        synchronized(stateLock) {
            if (!expectedPlaying || firstOutputAtNanos == 0L || lastOutputAtNanos == 0L) return
            val submitGapMs = (now - lastOutputAtNanos).coerceAtLeast(0L) / 1_000_000L
            val deviceGapMs = if (lastDeviceProgressAtNanos == 0L) 0L
                else (now - lastDeviceProgressAtNanos).coerceAtLeast(0L) / 1_000_000L
            val gapMs = maxOf(submitGapMs, deviceGapMs)
            if (gapMs < STALL_THRESHOLD_MS) return
            if (incidentStartedAtNanos == 0L) {
                incidentStartedAtNanos = lastOutputAtNanos
                incidentId = incidentIds.incrementAndGet()
                nextIncidentSnapshotNanos = now + SNAPSHOT_INTERVAL_MS * 1_000_000L
                snapshot = snapshotLocked(now, gapMs, first = true)
            } else {
                if (now < nextIncidentSnapshotNanos) return
                nextIncidentSnapshotNanos = now + SNAPSHOT_INTERVAL_MS * 1_000_000L
                snapshot = snapshotLocked(now, gapMs, first = false)
            }
        }
        writeStallSnapshot(snapshot)
    }

    private fun snapshotLocked(now: Long, gapMs: Long, first: Boolean) = StallSnapshot(
        id = incidentId,
        first = first,
        gapMs = gapMs,
        positionMs = positionMs,
        framesWritten = framesWritten,
        framesPlayed = framesPlayed,
        deviceNoProgressMs = if (lastDeviceProgressAtNanos == 0L) 0L
            else (now - lastDeviceProgressAtNanos).coerceAtLeast(0L) / 1_000_000L,
        sinkBufferBytes = sinkBufferBytes,
        sampleRate = sampleRate,
        channels = channels,
        phase = phase,
        phaseAgeMs = (now - phaseSinceNanos).coerceAtLeast(0L) / 1_000_000L,
        decoderState = decoderState,
        decoderFailureType = decoderFailureType,
        decoderFailureSummary = decoderFailureSummary,
        decodeQueueMs = decodeQueueMs,
        decodeUnderrunMs = decodeUnderrunMs,
        audioThread = audioThread,
        decoderWorker = decoderWorker,
        ranges = activeRanges.values.map {
            it.description + " elapsedMs=" + ((now - it.startedAtNanos).coerceAtLeast(0L) / 1_000_000L)
        }.take(8),
        heapUsedBytes = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory(),
        threadCount = Thread.activeCount(),
    )

    private data class StallSnapshot(
        val id: Long,
        val first: Boolean,
        val gapMs: Long,
        val positionMs: Long,
        val framesWritten: Long,
        val framesPlayed: Long,
        val deviceNoProgressMs: Long,
        val sinkBufferBytes: Int,
        val sampleRate: Int,
        val channels: Int,
        val phase: String,
        val phaseAgeMs: Long,
        val decoderState: String,
        val decoderFailureType: String?,
        val decoderFailureSummary: String?,
        val decodeQueueMs: Long,
        val decodeUnderrunMs: Long,
        val audioThread: Thread?,
        val decoderWorker: Thread?,
        val ranges: List<String>,
        val heapUsedBytes: Long,
        val threadCount: Int,
    )

    private fun writeStallSnapshot(snapshot: StallSnapshot) {
        val reason = classifyPlaybackStall(
            phase = snapshot.phase,
            activeRangeRequests = snapshot.ranges.size,
            decodeUnderrunMs = snapshot.decodeUnderrunMs,
            decoderState = snapshot.decoderState,
            deviceNoProgressMs = snapshot.deviceNoProgressMs,
            decoderStack = snapshot.decoderWorker?.stackTrace.orEmpty().map { it.className + "." + it.methodName },
        )
        val kind = if (snapshot.first) "PLAYBACK_STALL_SUSPECTED" else "PLAYBACK_STALL_SNAPSHOT"
        DesktopTrackLog.log(
            "$kind incident=${snapshot.id} gapMs=${snapshot.gapMs} suspectedCause=$reason " +
                "positionMs=${snapshot.positionMs} phase=${snapshot.phase} phaseAgeMs=${snapshot.phaseAgeMs} " +
                "decoderState=${snapshot.decoderState} decoderFailureType=${snapshot.decoderFailureType ?: "none"} " +
                "decoderFailureSummary=${snapshot.decoderFailureSummary ?: "none"} " +
                "decodeQueueMs=${snapshot.decodeQueueMs} decodeUnderrunMs=${snapshot.decodeUnderrunMs} " +
                "framesWritten=${snapshot.framesWritten} framesPlayed=${snapshot.framesPlayed} " +
                "deviceNoProgressMs=${snapshot.deviceNoProgressMs} " +
                "sinkBufferBytes=${snapshot.sinkBufferBytes} format=${snapshot.sampleRate}Hz/${snapshot.channels}ch " +
                "heapUsedBytes=${snapshot.heapUsedBytes} activeThreads=${snapshot.threadCount} " +
                "activeRanges=${snapshot.ranges.joinToString(separator = " | ").ifBlank { "none" }}",
        )
        logThreadSnapshot("audio", snapshot.audioThread, snapshot.id)
        logThreadSnapshot("decoder", snapshot.decoderWorker, snapshot.id)
    }

    private fun logThreadSnapshot(label: String, thread: Thread?, id: Long) {
        if (thread == null) {
            DesktopTrackLog.log("PLAYBACK_STALL_THREAD incident=$id name=$label unavailable")
            return
        }
        DesktopTrackLog.log(
            "PLAYBACK_STALL_THREAD incident=$id name=$label threadName=${thread.name} " +
                "state=${thread.state} stack=${thread.stackTrace.take(MAX_STACK_FRAMES).joinToString(" <- ")}",
        )
    }

    private fun endIncidentLocked(reason: String) {
        if (incidentStartedAtNanos == 0L) return
        val durationMs = (System.nanoTime() - incidentStartedAtNanos).coerceAtLeast(0L) / 1_000_000L
        DesktopTrackLog.log("PLAYBACK_STALL_INTERRUPTED incident=$incidentId durationMs=$durationMs reason=$reason")
        incidentStartedAtNanos = 0L
        nextIncidentSnapshotNanos = 0L
    }

    private const val WATCHDOG_INTERVAL_MS = 400L
    private const val STALL_THRESHOLD_MS = 1_500L
    private const val SNAPSHOT_INTERVAL_MS = 2_500L
    private const val MAX_STACK_FRAMES = 18
}

internal fun classifyPlaybackStall(
    phase: String,
    activeRangeRequests: Int,
    decodeUnderrunMs: Long,
    decoderState: String,
    deviceNoProgressMs: Long,
    decoderStack: List<String>,
): String = when {
    phase == "sink-write" -> "audio-output-write-blocked"
    activeRangeRequests > 0 -> "network-range-request-pending"
    decoderState == "FAILED" -> "decoder-worker-failed"
    decodeUnderrunMs >= 500L && decoderStack.any {
        it.contains("DesktopRangeStream") || it.contains("okhttp", ignoreCase = true)
    } -> "decoder-waiting-on-network-range"
    decodeUnderrunMs >= 500L -> "decoder-pcm-starvation"
    deviceNoProgressMs >= 1_500L -> "audio-device-clock-not-advancing"
    phase == "decoder-read" -> "decoder-read-not-progressing"
    else -> "audio-output-progress-gap-unclassified"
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
