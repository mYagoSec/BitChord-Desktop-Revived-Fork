package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay
import kotlin.test.*

/** Real FFmpeg and decode worker with a collecting output (not a claim of audible playback). */
class DesktopInstantPlaybackEngineTest {
    private val files = mutableListOf<File>()
    private val engines = mutableListOf<DesktopPlaybackEngine>()
    @AfterTest fun cleanup() {
        engines.forEach { it.shutdown() }
        files.forEach { it.delete() }
        DesktopSleepTimer.cancel()
    }
    private fun song(id: String) = Song(id, id, "test", null)
    private fun tone(seconds: Int = 6, rate: Int = 44100): DesktopStream {
        val pcm = ByteArray(rate * 4 * seconds)
        for (i in pcm.indices step 2) { pcm[i] = 0x40; pcm[i+1] = 0x20 }
        val wav = ByteBuffer.allocate(44 + pcm.size).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + pcm.size); put("WAVEfmt ".toByteArray())
            putInt(16); putShort(1); putShort(2); putInt(rate); putInt(rate * 4)
            putShort(4); putShort(16); put("data".toByteArray()); putInt(pcm.size); put(pcm)
        }.array()
        val file = File.createTempFile("bitchord-engine-", ".wav").also { files += it; it.writeBytes(wav) }
        return DesktopStream(file.absolutePath)
    }
    private class Output(private val acceleration: Int = 1) : DesktopAudioOutput {
        override var format = DesktopPcmFormat(44100, 2, 2)
        @Volatile override var gain = 1f
        @Volatile override var isOpen = false
        override val deviceName = "test collector"
        override val bufferBytes = 0
        val rates = CopyOnWriteArrayList<Int>()
        val writeStartedAtNanos = CopyOnWriteArrayList<Long>()
        @Volatile var writes = 0
        @Volatile var lastSamples: FloatArray = FloatArray(0)
        @Volatile private var frames = 0L
        @Volatile var peak = 0f
        @Volatile var silentFrames = 0L
        override fun isUsingSelection(id: String) = isOpen
        override fun open(requested: DesktopPcmFormat): Result<DesktopPcmFormat> {
            format = requested; isOpen = true; rates += requested.sampleRate
            return Result.success(requested)
        }
        override fun write(samples: FloatArray, count: Int): Int {
            writeStartedAtNanos += System.nanoTime()
            var maximum = peak
            var silentSamples = 0
            for (index in 0 until count) {
                val sample = kotlin.math.abs(samples[index])
                check(sample.isFinite()) { "Invalid PCM at frame $frames" }
                maximum = maxOf(maximum, sample)
                if (sample < 0.00001f) silentSamples++
            }
            peak = maximum
            lastSamples = samples.copyOf(count)
            silentFrames += (silentSamples / format.channels).toLong()
            Thread.sleep((count.toLong() * 1000 / format.channels / format.sampleRate / acceleration).coerceAtLeast(1))
            frames += count / format.channels; writes++
            return count * format.bytesPerSample
        }
        override fun framesPlayed() = frames
        fun playedMs() = frames * 1_000L / format.sampleRate
        override fun pause() {}
        override fun resume() {}
        override fun flush() {}
        override fun drain() {}
        override fun close() { isOpen = false }
    }
    private fun waitFor(description: String, condition: () -> Boolean) {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(12)
        while (System.nanoTime() < end) { if (condition()) return; Thread.sleep(10) }
        error("timed out: $description")
    }
    private fun engine(output: Output, ended: () -> Unit = {}, handoff: (Song) -> Unit = {},
        analysis: ((String) -> com.music.bitchord.playback.smart.TrackAnalysis)? = null,
        resolve: suspend (Song) -> DesktopStream): DesktopPlaybackEngine =
        DesktopPlaybackEngine(ended, handoff, output, analysis) { song, _, _, _ -> Result.success(resolve(song)).map { DesktopLiveResolution(it) } }
            .also { engines += it }

    private fun markedWav(seconds: Int, markersHz: Map<Int, Double>, sampleRate: Int = 44_100): File {
        val frames = sampleRate * seconds
        val wav = ByteBuffer.allocate(44 + frames * 4).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + frames * 4)
            put("WAVEfmt ".toByteArray())
            putInt(16); putShort(1); putShort(2)
            putInt(sampleRate); putInt(sampleRate * 4)
            putShort(4); putShort(16)
            put("data".toByteArray()); putInt(frames * 4)
            for (frame in 0 until frames) {
                val frequency = markersHz[frame / sampleRate] ?: 220.0
                val value = (kotlin.math.sin(2.0 * Math.PI * frequency * frame / sampleRate) * 19_000.0)
                    .toInt().toShort()
                putShort(value); putShort(value)
            }
        }.array()
        return File.createTempFile("bitchord-seek-cancel-", ".wav").also {
            files += it
            it.writeBytes(wav)
        }
    }

    /** A real HTTP Range server whose selected target windows can be held and released by a test. */
    private class RangedMediaServer(
        private val media: ByteArray,
        blockedOffsets: Set<Long>,
    ) : AutoCloseable {
        val requested = CopyOnWriteArrayList<Long>()
        private val releases = blockedOffsets.associateWith { CountDownLatch(1) }
        private val arrived = blockedOffsets.associateWith { CountDownLatch(1) }
        private val completed = blockedOffsets.associateWith { CountDownLatch(1) }
        private val executor = java.util.concurrent.Executors.newCachedThreadPool()
        private val server = com.sun.net.httpserver.HttpServer.create(
            java.net.InetSocketAddress("127.0.0.1", 0), 0,
        ).apply { this.executor = executor }
        val url: String

        init {
            server.createContext("/audio") { exchange ->
                var blockedOffset: Long? = null
                try {
                    val range = exchange.requestHeaders.getFirst("Range").orEmpty()
                    val match = Regex("""bytes=(\d+)-(\d+)""").find(range)
                    if (match == null) {
                        exchange.sendResponseHeaders(400, -1)
                        return@createContext
                    }
                    val from = match.groupValues[1].toLong()
                    val requestedEnd = match.groupValues[2].toLong()
                    requested += from
                    releases[from]?.let { gate ->
                        blockedOffset = from
                        arrived.getValue(from).countDown()
                        if (!gate.await(20, TimeUnit.SECONDS)) {
                            exchange.sendResponseHeaders(503, -1)
                            return@createContext
                        }
                    }
                    if (from >= media.size) {
                        exchange.responseHeaders.set("Content-Range", "bytes */" + media.size)
                        exchange.sendResponseHeaders(416, -1)
                        return@createContext
                    }
                    val end = minOf(requestedEnd, media.lastIndex.toLong())
                    val slice = media.copyOfRange(from.toInt(), end.toInt() + 1)
                    exchange.responseHeaders.set("Accept-Ranges", "bytes")
                    exchange.responseHeaders.set("Content-Type", "audio/wav")
                    exchange.responseHeaders.set("Content-Range", "bytes " + from + "-" + end + "/" + media.size)
                    exchange.sendResponseHeaders(206, slice.size.toLong())
                    exchange.responseBody.use { it.write(slice) }
                } catch (_: java.io.IOException) {
                    // A superseded/cancelled decoder may close its HTTP request before the gate opens.
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                } finally {
                    blockedOffset?.let { completed.getValue(it).countDown() }
                    exchange.close()
                }
            }
            server.start()
            url = "http://127.0.0.1:" + server.address.port + "/audio"
        }

        fun awaitRequest(offset: Long, timeoutSeconds: Long = 6): Boolean =
            arrived[offset]?.await(timeoutSeconds, TimeUnit.SECONDS) ?: false

        fun release(offset: Long) {
            releases[offset]?.countDown()
        }

        fun awaitFinished(offset: Long, timeoutSeconds: Long = 3): Boolean =
            completed[offset]?.await(timeoutSeconds, TimeUnit.SECONDS) ?: true

        override fun close() {
            releases.values.forEach(CountDownLatch::countDown)
            server.stop(0)
            executor.shutdownNow()
        }
    }

    private fun zeroCrossings(samples: FloatArray): Int {
        if (samples.size < 8) return 0
        var previous = samples[0]
        var crossings = 0
        for (index in 2 until samples.size step 2) {
            val current = samples[index]
            if ((previous < 0f && current >= 0f) || (previous >= 0f && current < 0f)) crossings++
            previous = current
        }
        return crossings
    }

    @Test fun `mute keeps the selected volume through play pause track and output changes`() {
        val stream = tone()
        val output = Output()
        val engine = engine(output) { stream }
        engine.setVolume(0.35f)
        engine.load(song("first"))
        waitFor("first PCM") { output.writes > 0 }

        engine.toggleMute()
        assertTrue(engine.muted.value)
        assertEquals(0f, output.gain)
        assertEquals(0.35f, engine.state.value.volume)
        engine.toggleMute()
        assertFalse(engine.muted.value)
        assertEquals(0.35f, output.gain)

        engine.pause()
        waitFor("paused playback") { !engine.state.value.isPlaying }
        engine.toggleMute()
        engine.setVolume(0.62f)
        assertEquals(0.62f, engine.state.value.volume)
        assertEquals(0f, output.gain)

        engine.load(song("second"), playWhenReady = false)
        waitFor("second track loaded") {
            engine.state.value.song?.videoId == "second" && !engine.state.value.isLoading
        }
        engine.play()
        waitFor("resumed playback") { engine.state.value.isPlaying }
        engine.setOutputPrecision("FLOAT_32")
        waitFor("output reopened") { output.format.isFloat }
        assertTrue(engine.muted.value)
        assertEquals(0f, output.gain)
        engine.toggleMute()
        assertFalse(engine.muted.value)
        assertEquals(0.62f, output.gain)
    }

    @Test fun `resolution timeout clears loading and Play retries the failed track`() {
        val output = Output()
        val stream = tone()
        val attempts = AtomicInteger()
        val engine = DesktopPlaybackEngine({}, {}, output, sourceTimeoutMs = 200) { _, _, _, _ ->
            if (attempts.incrementAndGet() == 1) delay(10_000)
            Result.success(DesktopLiveResolution(stream))
        }.also { engines += it }
        engine.load(song("stalled"))
        waitFor("resolution timeout") { engine.state.value.error != null }
        assertFalse(engine.state.value.isLoading)
        assertTrue(engine.state.value.error.orEmpty().contains("Timed out"))
        engine.togglePlayPause()
        waitFor("retried track PCM") { output.writes > 0 }
        assertEquals(2, attempts.get())
        assertEquals("stalled", engine.state.value.song?.videoId)
        assertNull(engine.state.value.error)
    }

    @Test fun `five rapid skips cancel an obsolete resolution and only latest reaches output`() {
        val stream = tone()
        val entered = CountDownLatch(1)
        val resolved = CopyOnWriteArrayList<String>()
        val output = Output()
        val engine = engine(output) { song ->
            if (song.videoId == "slow") { entered.countDown(); delay(10_000) }
            resolved += song.videoId
            stream
        }
        engine.load(song("slow"))
        assertTrue(entered.await(3, TimeUnit.SECONDS))
        repeat(5) { engine.load(song("skip$it")) }
        waitFor("latest PCM") { engine.state.value.song?.videoId == "skip4" && output.writes > 0 }
        assertFalse("slow" in resolved)
        assertEquals("skip4", engine.state.value.song?.videoId)
        assertNull(engine.state.value.error)
    }

    @Test fun `ordinary prefetch is reused on manual next without resolving twice`() {
        val stream = tone()
        val requests = CopyOnWriteArrayList<String>()
        val output = Output()
        val engine = engine(output) { song -> requests += song.videoId; stream }
        engine.load(song("first"))
        waitFor("first PCM") { output.writes > 0 }
        engine.prepareNext(song("second"))
        waitFor("next resolved") { "second" in requests }
        Thread.sleep(300) // Allow the real native decoder to transfer ownership.
        engine.load(song("second"))
        waitFor("prepared selection") { engine.state.value.song?.videoId == "second" && !engine.state.value.isLoading }
        assertEquals(1, requests.count { it == "second" })
        assertNull(engine.state.value.error)
    }

    @Test fun `ordinary automatic handoff negotiates a changed sample rate`() {
        val first = tone(seconds = 3); val next = tone(rate = 48000)
        val output = Output(); val handed = CountDownLatch(1)
        val engine = engine(output, handoff = { handed.countDown() }) { if (it.videoId == "first") first else next }
        engine.load(song("first"))
        waitFor("first PCM") { output.writes > 0 }
        engine.prepareNext(song("second"))
        assertTrue(handed.await(10, TimeUnit.SECONDS))
        waitFor("new sample rate") { 48000 in output.rates }
        assertEquals("second", engine.state.value.song?.videoId)
        assertTrue(engine.state.value.positionMs >= 0)
        assertNull(engine.state.value.error)
    }

    @Test fun `queue change cancels a speculative resolve and does not start it later`() {
        val stream = tone(); val output = Output(); val entered = CountDownLatch(1)
        val resolved = CopyOnWriteArrayList<String>()
        val engine = engine(output) {
            if (it.videoId == "obsolete") { entered.countDown(); delay(10_000) }
            resolved += it.videoId; stream
        }
        engine.load(song("first")); waitFor("first PCM") { output.writes > 0 }
        engine.prepareNext(song("obsolete")); assertTrue(entered.await(4, TimeUnit.SECONDS))
        engine.prepareNext(song("replacement"))
        waitFor("replacement prepared") { "replacement" in resolved }
        assertFalse("obsolete" in resolved)
        assertEquals("first", engine.state.value.song?.videoId)
    }
    @Test fun `seek pause resume speed and output reconfigure still submit valid PCM`() {
        val stream = tone(); val output = Output()
        val engine = engine(output) { stream }
        engine.load(song("first")); waitFor("PCM") { output.writes > 0 }
        engine.pause(); Thread.sleep(150)
        val pausedWrites = output.writes
        Thread.sleep(100); assertEquals(pausedWrites, output.writes)
        engine.seekTo(3000); engine.setPlaybackSpeed(1.25f); engine.play()
        waitFor("seeked output") { output.writes > pausedWrites && engine.state.value.positionMs >= 2800 }
        engine.setOutputPrecision("FLOAT_32")
        waitFor("float route") { output.format.isFloat }
        assertNull(engine.state.value.error)
    }

    @Test
    fun largeForwardSeekKeepsTheCurrentAudioPlayingUntilTargetPcmIsReady() {
        val local = tone(seconds = 45)
        val media = File(local.url).readBytes()
        val windowBytes = DesktopRangeStream.DEFAULT_WINDOW.toLong()
        val targetMs = 15_000L
        val targetByteOffset = 44L + targetMs * 44_100L * 4L / 1_000L
        val targetStart = targetByteOffset - (targetByteOffset % windowBytes)
        val targetRequested = CountDownLatch(1)
        val releaseTarget = CountDownLatch(1)
        val targetRequests = AtomicInteger()
        val executor = java.util.concurrent.Executors.newCachedThreadPool()
        val server = com.sun.net.httpserver.HttpServer.create(
            java.net.InetSocketAddress("127.0.0.1", 0), 0,
        ).apply { this.executor = executor }
        server.createContext("/audio") { exchange ->
            try {
                val range = exchange.requestHeaders.getFirst("Range").orEmpty()
                val match = Regex("""bytes=(\d+)-(\d+)""").find(range)
                if (match == null) {
                    exchange.sendResponseHeaders(403, -1)
                    exchange.close()
                    return@createContext
                }
                val from = match.groupValues[1].toLong()
                val requestedEnd = match.groupValues[2].toLong()
                if (from == targetStart) {
                    targetRequests.incrementAndGet()
                    targetRequested.countDown()
                    if (!releaseTarget.await(5, TimeUnit.SECONDS)) {
                        exchange.sendResponseHeaders(503, -1)
                        exchange.close()
                        return@createContext
                    }
                }
                if (from >= media.size) {
                    exchange.responseHeaders.set("Content-Range", "bytes */" + media.size)
                    exchange.sendResponseHeaders(416, -1)
                    exchange.close()
                    return@createContext
                }
                val end = minOf(requestedEnd, media.lastIndex.toLong())
                val slice = media.copyOfRange(from.toInt(), end.toInt() + 1)
                exchange.responseHeaders.set("Accept-Ranges", "bytes")
                exchange.responseHeaders.set("Content-Type", "audio/wav")
                exchange.responseHeaders.set("Content-Range", "bytes " + from + "-" + end + "/" + media.size)
                exchange.sendResponseHeaders(206, slice.size.toLong())
                exchange.responseBody.use { it.write(slice) }
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } finally {
                exchange.close()
            }
        }
        server.start()
        val url = "http://127.0.0.1:" + server.address.port + "/audio"
        val output = Output(acceleration = 2)
        val player = engine(output) {
            DesktopStream(url, sourceId = "youtube", windowedReads = true)
        }
        try {
            player.load(song("large-seek"))
            waitFor("initial audio") {
                output.writes > 0 &&
                    player.state.value.song?.videoId == "large-seek" &&
                    !player.state.value.awaitingAudio
            }
            val writesBeforeSeek = output.writes
            val writeIndexBeforeSeek = output.writeStartedAtNanos.size
            player.seekTo(targetMs)
            assertTrue(targetRequested.await(6, TimeUnit.SECONDS), "the target byte range was not requested")

            val writesAtTargetRequest = output.writes
            Thread.sleep(900)
            assertTrue(
                output.writes > writesAtTargetRequest + 5,
                "the current deck must keep submitting PCM while the target range is delayed",
            )
            assertTrue(player.state.value.isPlaying, "preparing a target must not pause the current deck")
            assertFalse(player.state.value.awaitingAudio, "the active deck should not be reported as starved during seek preparation")
            assertTrue(output.writes > writesBeforeSeek)

            releaseTarget.countDown()
            waitFor("prepared target deck installed") {
                player.state.value.song?.videoId == "large-seek" &&
                    player.state.value.seeks > 0 &&
                    player.state.value.positionMs >= targetMs &&
                    !player.state.value.awaitingAudio
            }
            assertEquals(1, targetRequests.get(), "the staged seek should request the target window once")
            assertNull(player.state.value.error)
            val laterWrites = output.writeStartedAtNanos.drop(writeIndexBeforeSeek.coerceAtMost(output.writeStartedAtNanos.size))
            val maxGapMs = laterWrites.zipWithNext().maxOfOrNull { (before, after) ->
                (after - before).coerceAtLeast(0L) / 1_000_000L
            } ?: 0L
            assertTrue(maxGapMs < 750L, "PCM submission gap during staged seek was " + maxGapMs + "ms")
        } finally {
            releaseTarget.countDown()
            server.stop(0)
            executor.shutdownNow()
        }
    }

    @Test
    fun largeForwardSeekOutputsTheExactTargetTimeMarkerNearTheRequestedPlayhead() {
        val sampleRate = 44_100
        val seconds = 45
        val targetMs = 35_000L
        val targetSecond = (targetMs / 1_000L).toInt()
        val frames = sampleRate * seconds
        val pcm = ByteBuffer.allocate(44 + frames * 4).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + frames * 4)
            put("WAVEfmt ".toByteArray())
            putInt(16); putShort(1); putShort(2)
            putInt(sampleRate); putInt(sampleRate * 4)
            putShort(4); putShort(16)
            put("data".toByteArray()); putInt(frames * 4)
            for (frame in 0 until frames) {
                // Only the requested second carries the 880 Hz marker. Earlier cue landings
                // and forward overshoots produce different PCM even if the playhead looks right.
                val frequency = when (frame / sampleRate) {
                    in 0 until targetSecond -> 220.0
                    targetSecond -> 880.0
                    else -> 440.0
                }
                val value = (kotlin.math.sin(2.0 * Math.PI * frequency * frame / sampleRate) * 19_000.0)
                    .toInt().toShort()
                putShort(value); putShort(value)
            }
        }.array()
        val file = File.createTempFile("bitchord-seek-marker-", ".wav").also {
            files += it
            it.writeBytes(pcm)
        }
        val media = file.readBytes()
        val windowBytes = DesktopRangeStream.DEFAULT_WINDOW.toLong()
        val targetByteOffset = 44L + targetMs * sampleRate * 4L / 1_000L
        val targetRangeStart = targetByteOffset - (targetByteOffset % windowBytes)
        val requested = CopyOnWriteArrayList<Long>()
        val targetRangeRequested = CountDownLatch(1)
        val executor = java.util.concurrent.Executors.newCachedThreadPool()
        val server = com.sun.net.httpserver.HttpServer.create(
            java.net.InetSocketAddress("127.0.0.1", 0), 0,
        ).apply { this.executor = executor }
        server.createContext("/audio") { exchange ->
            try {
                val range = exchange.requestHeaders.getFirst("Range").orEmpty()
                val match = Regex("""bytes=(\d+)-(\d+)""").find(range)
                if (match == null) {
                    exchange.sendResponseHeaders(400, -1)
                    exchange.close()
                    return@createContext
                }
                val from = match.groupValues[1].toLong()
                val requestedEnd = match.groupValues[2].toLong()
                requested += from
                if (from == targetRangeStart) targetRangeRequested.countDown()
                if (from >= media.size) {
                    exchange.responseHeaders.set("Content-Range", "bytes */" + media.size)
                    exchange.sendResponseHeaders(416, -1)
                    exchange.close()
                    return@createContext
                }
                val end = minOf(requestedEnd, media.lastIndex.toLong())
                val slice = media.copyOfRange(from.toInt(), end.toInt() + 1)
                exchange.responseHeaders.set("Accept-Ranges", "bytes")
                exchange.responseHeaders.set("Content-Type", "audio/wav")
                exchange.responseHeaders.set("Content-Range", "bytes " + from + "-" + end + "/" + media.size)
                exchange.sendResponseHeaders(206, slice.size.toLong())
                exchange.responseBody.use { it.write(slice) }
            } finally {
                exchange.close()
            }
        }
        server.start()
        val url = "http://127.0.0.1:" + server.address.port + "/audio"
        val output = Output(acceleration = 2)
        val player = engine(output) {
            DesktopStream(url, sourceId = "youtube", windowedReads = true)
        }
        fun zeroCrossings(samples: FloatArray): Int {
            if (samples.size < 8) return 0
            var previous = samples[0]
            var crossings = 0
            for (index in 2 until samples.size step 2) {
                val current = samples[index]
                if ((previous < 0f && current >= 0f) || (previous >= 0f && current < 0f)) crossings++
                previous = current
            }
            return crossings
        }
        try {
            player.load(song("seek-marker"))
            waitFor("initial low-frequency PCM") {
                output.writes > 0 &&
                    player.state.value.song?.videoId == "seek-marker" &&
                    !player.state.value.awaitingAudio &&
                    zeroCrossings(output.lastSamples) in 5..45
            }
            val seeksBefore = player.state.value.seeks
            player.seekTo(targetMs)
            assertTrue(
                targetRangeRequested.await(8, TimeUnit.SECONDS),
                "the large target byte window was not requested",
            )
            waitFor("seek reaches the exact target marker near the requested playhead") {
                val state = player.state.value
                state.seeks > seeksBefore &&
                    state.positionMs in targetMs..(targetMs + 250L) &&
                    !state.awaitingAudio
            }
            val targetCrossings = zeroCrossings(output.lastSamples)
            assertTrue(
                targetCrossings > 55,
                "expected the one-second 880 Hz marker at ${player.state.value.positionMs}ms; " +
                    "got $targetCrossings zero crossings",
            )
            assertTrue(
                requested.contains(targetRangeStart),
                "the healthy seek must fetch the target's actual HTTP Range window",
            )
            assertNull(player.state.value.error)
        } finally {
            server.stop(0)
            executor.shutdownNow()
        }
    }

    @Test
    fun stagedSeekFailureFallsBackToCurrentDecoderAndReachesRequestedPosition() {
        val local = tone(seconds = 45)
        val media = File(local.url).readBytes()
        val windowBytes = DesktopRangeStream.DEFAULT_WINDOW.toLong()
        val targetMs = 15_000L
        val targetByteOffset = 44L + targetMs * 44_100L * 4L / 1_000L
        val targetStart = targetByteOffset - (targetByteOffset % windowBytes)
        val targetRequests = AtomicInteger()
        val firstTargetRefusal = CountDownLatch(1)
        val successfulTargetRange = CountDownLatch(1)
        val executor = java.util.concurrent.Executors.newCachedThreadPool()
        val server = com.sun.net.httpserver.HttpServer.create(
            java.net.InetSocketAddress("127.0.0.1", 0), 0,
        ).apply { this.executor = executor }
        server.createContext("/audio") { exchange ->
            try {
                val range = exchange.requestHeaders.getFirst("Range").orEmpty()
                val match = Regex("""bytes=(\d+)-(\d+)""").find(range)
                if (match == null) {
                    exchange.sendResponseHeaders(400, -1)
                    exchange.close()
                    return@createContext
                }
                val from = match.groupValues[1].toLong()
                val requestedEnd = match.groupValues[2].toLong()
                if (from == targetStart) {
                    if (targetRequests.incrementAndGet() == 1) {
                        // The speculative decoder's first target-range read fails once.
                        // The already-playing decoder must then be allowed to retry the seek.
                        firstTargetRefusal.countDown()
                        exchange.sendResponseHeaders(500, -1)
                        exchange.close()
                        return@createContext
                    }
                    successfulTargetRange.countDown()
                }
                if (from >= media.size) {
                    exchange.responseHeaders.set("Content-Range", "bytes */" + media.size)
                    exchange.sendResponseHeaders(416, -1)
                    exchange.close()
                    return@createContext
                }
                val end = minOf(requestedEnd, media.lastIndex.toLong())
                val slice = media.copyOfRange(from.toInt(), end.toInt() + 1)
                exchange.responseHeaders.set("Accept-Ranges", "bytes")
                exchange.responseHeaders.set("Content-Type", "audio/wav")
                exchange.responseHeaders.set("Content-Range", "bytes " + from + "-" + end + "/" + media.size)
                exchange.sendResponseHeaders(206, slice.size.toLong())
                exchange.responseBody.use { it.write(slice) }
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } finally {
                exchange.close()
            }
        }
        server.start()
        val url = "http://127.0.0.1:" + server.address.port + "/audio"
        val output = Output(acceleration = 2)
        val player = engine(output) {
            DesktopStream(url, sourceId = "youtube", windowedReads = true)
        }
        try {
            player.load(song("staged-seek-fallback"))
            waitFor("initial PCM before the seek") {
                output.writes > 0 &&
                    player.state.value.song?.videoId == "staged-seek-fallback" &&
                    !player.state.value.awaitingAudio
            }
            val previousSeekCount = player.state.value.seeks
            player.seekTo(targetMs)
            assertTrue(firstTargetRefusal.await(6, TimeUnit.SECONDS), "the speculative target range was not refused")
            assertTrue(
                successfulTargetRange.await(8, TimeUnit.SECONDS),
                "the active decoder did not retry the refused target range",
            )
            waitFor("active decoder fallback reaches the requested position") {
                val state = player.state.value
                state.song?.videoId == "staged-seek-fallback" &&
                    state.seeks > previousSeekCount &&
                    state.positionMs >= targetMs &&
                    !state.awaitingAudio &&
                    output.writes > 0
            }
            assertTrue(targetRequests.get() >= 2, "the target range should be attempted by both decoder paths")
            assertNull(player.state.value.error)
        } finally {
            server.stop(0)
            executor.shutdownNow()
        }
    }


    @Test
    fun newerLargeSeekSupersedesBlockedTargetAndOnlyInstallsLatestPcm() {
        val firstTargetMs = 15_000L
        val latestTargetMs = 35_000L
        val file = markedWav(45, mapOf(15 to 660.0, 35 to 1_320.0))
        val media = file.readBytes()
        val windowBytes = DesktopRangeStream.DEFAULT_WINDOW.toLong()
        fun rangeStart(targetMs: Long): Long {
            val targetByteOffset = 44L + targetMs * 44_100L * 4L / 1_000L
            return targetByteOffset - (targetByteOffset % windowBytes)
        }
        val firstRange = rangeStart(firstTargetMs)
        val latestRange = rangeStart(latestTargetMs)
        val server = RangedMediaServer(media, setOf(firstRange))
        val output = Output(acceleration = 2)
        val player = engine(output) {
            DesktopStream(server.url, sourceId = "youtube", windowedReads = true)
        }
        try {
            player.load(song("superseded-seek"))
            waitFor("initial PCM before the first staged seek") {
                output.writes > 0 &&
                    player.state.value.song?.videoId == "superseded-seek" &&
                    !player.state.value.awaitingAudio
            }
            val seeksBefore = player.state.value.seeks
            player.seekTo(firstTargetMs)
            assertTrue(
                server.awaitRequest(firstRange),
                "the first target range was not requested",
            )
            assertTrue(player.state.value.isPlaying, "the old deck should remain audible while the first target is blocked")

            player.seekTo(latestTargetMs)
            // Let the superseded target request return so its decoder can release the shared
            // open gate. The generation check must still reject that late target; only then can
            // the newer staged decoder open and fetch its own window.
            server.release(firstRange)
            assertTrue(server.awaitFinished(firstRange), "the superseded first range handler did not finish")
            assertTrue(
                server.awaitRequest(latestRange, 12),
                "the newer target range was not requested; observed ranges: ${server.requested}",
            )
            waitFor("latest seek installs its own target PCM") {
                val state = player.state.value
                state.song?.videoId == "superseded-seek" &&
                    state.seeks == seeksBefore + 1 &&
                    state.positionMs in latestTargetMs..(latestTargetMs + 250L) &&
                    !state.awaitingAudio &&
                    zeroCrossings(output.lastSamples) > 80
            }
            assertTrue(
                zeroCrossings(output.lastSamples) > 80,
                "the latest deck must output the unique 1,320 Hz marker, not the first seek's 660 Hz marker",
            )
            assertTrue(server.requested.contains(latestRange), "the newer target's actual HTTP Range must be fetched")

            // Even after the old response has returned, it must not install a second deck.
            Thread.sleep(180)
            val afterStaleResponse = player.state.value
            assertEquals("superseded-seek", afterStaleResponse.song?.videoId)
            assertEquals(seeksBefore + 1, afterStaleResponse.seeks, "the stale seek must never install a second deck")
            assertTrue(
                afterStaleResponse.positionMs >= latestTargetMs &&
                    afterStaleResponse.positionMs < latestTargetMs + 5_000L,
                "the stale first target changed the latest playhead: ${afterStaleResponse.positionMs}ms",
            )
            assertNull(afterStaleResponse.error)
        } finally {
            server.close()
        }
    }

    @Test
    fun pauseCancelsBlockedLargeSeekAndNeverInstallsItsTarget() {
        val targetMs = 15_000L
        val file = markedWav(45, mapOf(15 to 660.0))
        val media = file.readBytes()
        val windowBytes = DesktopRangeStream.DEFAULT_WINDOW.toLong()
        val targetByteOffset = 44L + targetMs * 44_100L * 4L / 1_000L
        val targetRange = targetByteOffset - (targetByteOffset % windowBytes)
        val server = RangedMediaServer(media, setOf(targetRange))
        val output = Output(acceleration = 2)
        val player = engine(output) {
            DesktopStream(server.url, sourceId = "youtube", windowedReads = true)
        }
        try {
            player.load(song("paused-staged-seek"))
            waitFor("initial PCM before pausing staged seek") {
                output.writes > 0 &&
                    player.state.value.song?.videoId == "paused-staged-seek" &&
                    !player.state.value.awaitingAudio
            }
            val seeksBefore = player.state.value.seeks
            player.seekTo(targetMs)
            assertTrue(
                server.awaitRequest(targetRange),
                "the staged target range was not requested before pause",
            )
            player.pause()
            waitFor("playback pauses while the target remains blocked") { !player.state.value.isPlaying }
            Thread.sleep(180)
            val pausedState = player.state.value
            val pausedPositionMs = pausedState.positionMs
            assertTrue(pausedPositionMs < targetMs - 1_000L, "the blocked target must not move the paused playhead")
            assertEquals(seeksBefore, pausedState.seeks, "the staged seek must not commit before its target PCM exists")

            server.release(targetRange)
            assertTrue(server.awaitFinished(targetRange), "the cancelled target HTTP handler did not finish")
            Thread.sleep(250)
            val afterLateResponse = player.state.value
            assertEquals("paused-staged-seek", afterLateResponse.song?.videoId)
            assertFalse(afterLateResponse.isPlaying, "a late target response must not resume paused playback")
            assertEquals(seeksBefore, afterLateResponse.seeks, "a cancelled seek must not install after pause")
            assertEquals(pausedPositionMs, afterLateResponse.positionMs, "a cancelled seek must not move the paused playhead")
            assertFalse(afterLateResponse.awaitingAudio)
            assertNull(afterLateResponse.error)
        } finally {
            server.close()
        }
    }

    @Test fun `crossfade retains the incoming deck and advances queue once`() {
        val stream = tone(seconds = 3); val output = Output(); val handoffs = CopyOnWriteArrayList<String>()
        val engine = engine(output, handoff = { handoffs += it.videoId }) { stream }
        engine.setCrossfadeSeconds(1)
        engine.load(song("first")); waitFor("PCM") { output.writes > 0 }
        engine.prepareNext(song("second"))
        waitFor("crossfade handoff") { "second" in handoffs }
        Thread.sleep(200)
        assertEquals(1, handoffs.count { it == "second" })
        assertNull(engine.state.value.error)
    }

    @Test fun `sleep after track prevents ordinary prefetch bypassing track end`() {
        val stream = tone(seconds = 2); val output = Output(); val ended = CountDownLatch(1)
        val handoffs = CopyOnWriteArrayList<String>(); val requests = CopyOnWriteArrayList<String>()
        val engine = engine(output, ended = { ended.countDown() }, handoff = { handoffs += it.videoId }) {
            requests += it.videoId; stream
        }
        DesktopSleepTimer.startAfterTrack()
        engine.load(song("first")); waitFor("PCM") { output.writes > 0 }
        engine.prepareNext(song("second"))
        assertTrue(ended.await(6, TimeUnit.SECONDS))
        assertFalse("second" in requests)
        assertTrue(handoffs.isEmpty())
    }

    @Test fun `a canceled native network open releases the foreground gate promptly`() {
        val stream = tone(); val output = Output(); val entered = CountDownLatch(1)
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/stall") { exchange ->
            entered.countDown()
            Thread.sleep(3000)
            runCatching { exchange.sendResponseHeaders(503, -1); exchange.close() }
        }
        server.start()
        try {
            val engine = engine(output) {
                if (it.videoId == "stalled") DesktopStream("http://127.0.0.1:${server.address.port}/stall", windowedReads = true)
                else stream
            }
            engine.load(song("stalled")); assertTrue(entered.await(4, TimeUnit.SECONDS))
            val start = System.nanoTime()
            engine.load(song("latest"))
            waitFor("native open canceled") { output.writes > 0 && engine.state.value.song?.videoId == "latest" }
            val elapsedMs = (System.nanoTime()-start)/1_000_000
            assertTrue(elapsedMs < 2000, "canceled HTTP open held the decoder gate for ${elapsedMs}ms")
            assertNull(engine.state.value.error)
        } finally { server.stop(0) }
    }

    @Test fun `an oversized server ignoring ranges falls back to native streaming`() {
        val stream = tone(); val bytes = File(stream.url).readBytes()
        assertTrue(bytes.size > DesktopRangeStream.DEFAULT_WINDOW)
        val output = Output()
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/tone") { exchange ->
            runCatching {
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
        }
        server.start()
        try {
            val engine = engine(output) { DesktopStream("http://127.0.0.1:${server.address.port}/tone", windowedReads = true) }
            engine.load(song("first"))
            waitFor("native fallback PCM") { output.writes > 0 }
            assertNull(engine.state.value.error)
        } finally { server.stop(0) }
    }

    @Test fun `late CDN refusal reopens an alternate source at the heard position`() {
        val interruptedSource = tone(seconds = 20)
        val alternateSource = tone(seconds = 20)
        val media = File(interruptedSource.url).readBytes()
        val refusalBoundary = 1_048_576L
        assertTrue(media.size > refusalBoundary)

        val requestedStarts = CopyOnWriteArrayList<Long>()
        val refusedStarts = CopyOnWriteArrayList<Long>()
        val refusedRequestSeen = CountDownLatch(1)
        val allowRefusal = CountDownLatch(1)
        val refusalResponseSent = CountDownLatch(1)
        val server = com.sun.net.httpserver.HttpServer.create(
            java.net.InetSocketAddress("127.0.0.1", 0), 0,
        )
        server.createContext("/audio") { exchange ->
            val range = exchange.requestHeaders.getFirst("Range")
            val match = Regex("""bytes=(\d+)-(\d+)""").find(range.orEmpty())
            if (match == null) {
                exchange.sendResponseHeaders(403, -1)
                exchange.close()
                return@createContext
            }

            val from = match.groupValues[1].toLong()
            val requestedEnd = match.groupValues[2].toLong()
            requestedStarts += from
            if (from >= refusalBoundary) {
                refusedStarts += from
                refusedRequestSeen.countDown()
                try {
                    val released = allowRefusal.await(4, TimeUnit.SECONDS)
                    exchange.sendResponseHeaders(if (released) 403 else 503, -1)
                    exchange.close()
                } finally {
                    refusalResponseSent.countDown()
                }
                return@createContext
            }

            val end = minOf(requestedEnd, media.lastIndex.toLong())
            val slice = media.copyOfRange(from.toInt(), end.toInt() + 1)
            exchange.responseHeaders.set("Accept-Ranges", "bytes")
            exchange.responseHeaders.set("Content-Type", "audio/wav")
            exchange.responseHeaders.set("Content-Range", "bytes $from-$end/${media.size}")
            exchange.sendResponseHeaders(206, slice.size.toLong())
            exchange.responseBody.use { it.write(slice) }
        }
        server.start()

        val output = Output(acceleration = 2)
        val resolutions = AtomicInteger()
        val recoveryPositionMs = java.util.concurrent.atomic.AtomicLong(-1L)
        val originalStillPlayingDuringResolution = java.util.concurrent.atomic.AtomicBoolean(false)
        val writesAtRecoveryResolution = AtomicInteger()
        lateinit var player: DesktopPlaybackEngine
        val track = song("late-refusal-${System.nanoTime()}")
        player = DesktopPlaybackEngine({}, {}, output, sourceTimeoutMs = 8_000) { _, _, _, _ ->
            if (resolutions.incrementAndGet() == 1) {
                Result.success(DesktopLiveResolution(
                    DesktopStream(
                        url = "http://127.0.0.1:${server.address.port}/audio",
                        sourceId = "youtube",
                        windowedReads = true,
                    ),
                ))
            } else {
                val writesBeforeResolve = output.writes
                kotlinx.coroutines.delay(250)
                val snapshot = player.state.value
                recoveryPositionMs.set(output.playedMs())
                writesAtRecoveryResolution.set(output.writes)
                originalStillPlayingDuringResolution.set(
                    snapshot.song?.videoId == track.videoId && snapshot.isPlaying &&
                        !snapshot.awaitingAudio && output.writes > writesBeforeResolve,
                )
                Result.success(DesktopLiveResolution(alternateSource))
            }
        }.also { engines += it }

        try {
            player.load(track)
            waitFor("initial source PCM") { output.writes > 0 && player.state.value.song?.videoId == track.videoId }
            val initialSeekCount = player.state.value.seeks
            assertTrue(refusedRequestSeen.await(6, TimeUnit.SECONDS), "the future range was never requested")
            waitFor("original audio advances before the future range is refused") {
                val state = player.state.value
                state.song?.videoId == track.videoId && state.isPlaying &&
                    !state.awaitingAudio && output.playedMs() >= 1_000L
            }
            allowRefusal.countDown()
            assertTrue(refusalResponseSent.await(3, TimeUnit.SECONDS), "the future range refusal was not returned")
            waitFor("late CDN range refusal") { refusedStarts.isNotEmpty() }
            waitFor("alternate resolution while the original audio is still advancing") {
                resolutions.get() >= 2 && originalStillPlayingDuringResolution.get()
            }
            val heardPositionAtRecovery = recoveryPositionMs.get()
            assertTrue(
                heardPositionAtRecovery >= 1_000L,
                "proactive recovery began at ${heardPositionAtRecovery}ms instead of during playback",
            )
            assertTrue(writesAtRecoveryResolution.get() > 0, "the original decoder stopped writing before alternate preparation")
            assertTrue(requestedStarts.any { it >= refusalBoundary }, "the server never saw the refused range")

            waitFor("replacement deck installed") {
                player.state.value.seeks > initialSeekCount && player.state.value.streamSourceId == null
            }
            val positionAtSwap = player.state.value.positionMs
            assertTrue(
                positionAtSwap >= heardPositionAtRecovery - 500L,
                "replacement rewound to ${positionAtSwap}ms after the alternate was prepared at ${heardPositionAtRecovery}ms",
            )

            waitFor("alternate PCM resumes beyond the recovered playhead") {
                player.state.value.isPlaying &&
                    !player.state.value.awaitingAudio &&
                    player.state.value.positionMs >= heardPositionAtRecovery + 1_000L
            }
            assertEquals(2, resolutions.get(), "recovery should resolve one alternate source")
            assertEquals(track.videoId, player.state.value.song?.videoId)
            val maxWriteGapMs = output.writeStartedAtNanos.zipWithNext()
                .maxOfOrNull { (left, right) -> (right - left).coerceAtLeast(0L) / 1_000_000L } ?: 0L
            assertTrue(maxWriteGapMs < 3_000L, "PCM writes paused for ${maxWriteGapMs}ms during proactive recovery")
            assertNull(player.state.value.error)

            val writes = output.writeStartedAtNanos.toList()
            val maximumGapMs = writes.zipWithNext().maxOfOrNull { (before, after) ->
                (after - before) / 1_000_000L
            } ?: 0L
            println("PLAYBACK_RECOVERY_MAX_WRITE_GAP_MS=$maximumGapMs")
            assertTrue(
                maximumGapMs < 3_000L,
                "output stopped for ${maximumGapMs}ms during decoder recovery",
            )
        } finally {
            server.stop(0)
        }
    }

    @Test fun `an expired speculative URL is resolved again on selection`() {
        val local = tone(); val bytes = File(local.url).readBytes(); val requests = CopyOnWriteArrayList<String>()
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/tone") { exchange ->
            runCatching {
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
        }
        server.start()
        try {
            val output = Output()
            val engine = engine(output) {
                requests += it.videoId
                if (it.videoId == "first") local else DesktopStream("http://127.0.0.1:${server.address.port}/tone?expire=1")
            }
            engine.load(song("first")); waitFor("first PCM") { output.writes > 0 }
            engine.prepareNext(song("second")); waitFor("expired prepared source") { "second" in requests }
            Thread.sleep(300)
            engine.load(song("second"))
            waitFor("refreshed selection") { requests.count { it == "second" } == 2 && !engine.state.value.isLoading }
            assertNull(engine.state.value.error)
        } finally { server.stop(0) }
    }


    private fun measured(id: String): com.music.bitchord.playback.smart.TrackAnalysis {
        val beat = if (id == "second") 60.0 / 122 else 0.5
        return com.music.bitchord.playback.smart.TrackAnalysis(
            trackId = id, duration = 55.0, bpm = 60 / beat, beatInterval = beat,
            beatConfidence = 0.95, firstBeat = 0.5, audibleStartTime = 0.5,
            mixInTime = 4.5, contentEndTime = 54.0,
            downbeats = generateSequence(0.5) { it + 4 * beat }.takeWhile { it < 55 }.toList(),
        )
    }

    private fun autoMixPlan(): com.music.bitchord.playback.smart.TransitionPlan {
        val planned = com.music.bitchord.playback.smart.planTransition(
            analysis = measured("first"), nextAnalysis = measured("second"),
            currentTrack = com.music.bitchord.playback.smart.TransitionTrackInfo("first", 55_000),
            nextTrack = com.music.bitchord.playback.smart.TransitionTrackInfo("second", 55_000),
            duration = 55.0, mode = com.music.bitchord.playback.smart.CrossfadeMode.SMART, advanced = true,
        )
        return planned
    }

    private fun autoMixStartMs(): Long = ((autoMixPlan().transitionStart - 1.0) * 1000).toLong()

    @Test fun `analysed AutoMix pauses and a seek before handoff cancels the old overlap`() {
        val stream = tone(seconds = 55)
        val output = Output()
        val engine = engine(output, analysis = ::measured) { stream }
        engine.setAutomixEnabled(true)
        engine.load(song("first")); waitFor("first PCM") { output.writes > 0 }
        engine.prepareNext(song("second"))
        Thread.sleep(300)
        engine.seekTo(autoMixStartMs())
        waitFor("musical overlap") { engine.state.value.mixing }
        engine.pause(); Thread.sleep(150)
        val stopped = output.writes
        Thread.sleep(100); assertEquals(stopped, output.writes)
        engine.seekTo(1000); engine.play()
        waitFor("outgoing seek after cancelled overlap") {
            engine.state.value.song?.videoId == "first" && engine.state.value.positionMs in 900..4000 &&
                !engine.state.value.mixing && output.writes > stopped
        }
        assertNull(engine.state.value.error)
    }

    @Test fun `analysed AutoMix promotes once and continues from the incoming cue`() {
        val stream = tone(seconds = 55)
        val output = Output()
        val handoffs = CopyOnWriteArrayList<String>()
        val engine = engine(output, handoff = { handoffs += it.videoId }, analysis = ::measured) { stream }
        engine.setAutomixEnabled(true)
        engine.load(song("first")); waitFor("first PCM") { output.writes > 0 }
        engine.prepareNext(song("second")); Thread.sleep(300)
        engine.seekTo(autoMixStartMs())
        waitFor("musical overlap") { engine.state.value.mixing }
        val planned = autoMixPlan()
        val completedPosition = ((planned.incomingCueTime + planned.fadeSeconds * planned.incomingPlaybackRate) * 1000).toLong() - 500
        waitFor("completed musical overlap") {
            engine.state.value.song?.videoId == "second" && !engine.state.value.mixing &&
                engine.state.value.positionMs >= completedPosition
        }
        assertEquals(1, handoffs.count { it == "second" })
        assertTrue(engine.state.value.positionMs > 1000)
        val writes = output.writes
        waitFor("incoming PCM continues") { output.writes > writes + 2 }
        assertNull(engine.state.value.error)
    }

    @Test fun `unchanged queue updates preserve the prepared incoming decoder during AutoMix`() {
        val stream = tone(seconds = 55)
        val output = Output(acceleration = 4)
        val requests = CopyOnWriteArrayList<String>()
        val handoffs = CopyOnWriteArrayList<String>()
        val engine = engine(output, handoff = { handoffs += it.videoId }, analysis = ::measured) {
            requests += it.videoId; stream
        }
        engine.setAutomixEnabled(true)
        engine.load(song("first")); waitFor("first PCM") { output.writes > 0 }
        engine.prepareNext(song("second")); waitFor("incoming resolve") { "second" in requests }
        Thread.sleep(150)
        engine.seekTo(autoMixStartMs())
        waitFor("active AutoMix") { engine.state.value.mixing }
        repeat(5) {
            engine.setAutomixEnabled(true)
            engine.setCrossfadeSeconds(0)
            engine.prepareNext(song("second"))
        }
        waitFor("same incoming handoff") { "second" in handoffs }
        assertEquals(1, requests.count { it == "second" }, "unchanged queue updates reopened the incoming deck")
        assertEquals(1, handoffs.count { it == "second" })
        assertNull(engine.state.value.error)
    }

    @Test fun `AutoMix continues through six consecutive tracks and deferred queue handoffs`() {
        val stream = tone(seconds = 55)
        val output = Output(acceleration = 20)
        val order = (0..5).map { "chain-$it" }
        val handoffs = CopyOnWriteArrayList<String>()
        val resolved = CopyOnWriteArrayList<String>()
        lateinit var player: DesktopPlaybackEngine
        player = engine(output, handoff = { selected ->
            handoffs += selected.videoId
            val index = order.indexOf(selected.videoId)
            // Like the real UI, queue preparation occurs at the midpoint while the old
            // outgoing deck is still being retired, so this request must be deferred.
            player.prepareNext(order.getOrNull(index + 1)?.let(::song))
        }, analysis = ::measured) { selected -> resolved += selected.videoId; stream }
        player.setAutomixEnabled(true)
        player.load(song(order.first()))
        waitFor("chain starts") { output.writes > 0 }
        player.prepareNext(song(order[1]))
        for (next in order.drop(1)) {
            waitFor("handoff to $next") { next in handoffs }
            assertNull(player.state.value.error)
        }
        assertEquals(order.drop(1), handoffs.toList())
        order.drop(1).forEach { id -> assertEquals(1, resolved.count { it == id }, "reopened $id") }
        waitFor("sixth track still playing") { player.state.value.song?.videoId == order.last() && player.state.value.positionMs > 1000 }
        assertNull(player.state.value.error)
    }
    @Test fun `AutoMix sustained playback benchmark`() {
        val seconds = System.getenv("BITCHORD_AUTOMIX_SOAK_SECONDS")?.toLongOrNull()
        org.junit.Assume.assumeTrue("Set BITCHORD_AUTOMIX_SOAK_SECONDS to run the soak", seconds != null)
        val requested = requireNotNull(seconds).coerceAtLeast(1)
        val acceleration = System.getenv("BITCHORD_AUTOMIX_SOAK_SPEED")?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val stream = tone(seconds = 55)
        val output = Output(acceleration)
        val handoffs = CopyOnWriteArrayList<String>()
        val ended = java.util.concurrent.atomic.AtomicBoolean()
        lateinit var player: DesktopPlaybackEngine
        fun numbered(index: Int) = song("soak-$index")
        player = engine(output, ended = { ended.set(true) }, handoff = { selected ->
            handoffs += selected.videoId
            val incoming = selected.videoId.substringAfterLast('-').toInt()
            player.prepareNext(numbered(incoming + 1))
        }, analysis = ::measured) { stream }
        player.setAutomixEnabled(true)
        player.load(numbered(0))
        waitFor("first sustained playback block") { output.framesPlayed() > 0 }
        player.prepareNext(numbered(1))

        val startedAt = System.nanoTime()
        val initialFrames = output.framesPlayed()
        var lastFrames = initialFrames
        var lastReport = 0L
        val targetFrames = initialFrames + requested * output.format.sampleRate
        val pid = ProcessHandle.current().pid()
        val processCpu = java.lang.management.ManagementFactory.getOperatingSystemMXBean()
            as com.sun.management.OperatingSystemMXBean
        val startCpu = processCpu.processCpuTime
        fun report() {
            val elapsed = (System.nanoTime() - startedAt) / 1e9
            val status = File("/proc/$pid/status")
            val rss = if (status.isFile) status.readLines().filter {
                it.startsWith("VmRSS:") || it.startsWith("VmHWM:")
            }.joinToString(" ").replace(Regex("""\s+"""), " ") else "RSS unavailable"
            val memory = java.lang.management.ManagementFactory.getMemoryMXBean()
            val heap = memory.heapMemoryUsage.used
            val mediaSeconds = (output.framesPlayed() - initialFrames).toDouble() / output.format.sampleRate
            val cpu = (processCpu.processCpuTime - startCpu) / (elapsed * 1e7)
            println("AUTOMIX_SOAK wall_s=$elapsed media_s=$mediaSeconds handoffs=${handoffs.size} " +
                "heap_bytes=$heap cpu_pct=$cpu peak=${output.peak} silent_frames=${output.silentFrames} $rss")
        }
        while (output.framesPlayed() < targetFrames) {
            Thread.sleep(1000)
            assertFalse(ended.get(), "The queue stopped at ${handoffs.lastOrNull()}")
            assertNull(player.state.value.error)
            val played = output.framesPlayed()
            assertTrue(played > lastFrames, "No PCM was written in the last second")
            lastFrames = played
            val elapsed = (System.nanoTime() - startedAt) / 1_000_000_000
            if (elapsed - lastReport >= 15) {
                report()
                lastReport = elapsed
            }
            assertTrue(elapsed < requested * 3 + 30, "PCM clock failed to advance at the requested pace")
        }
        report()
        assertEquals((1..handoffs.size).map { "soak-$it" }, handoffs.toList())
        assertTrue(handoffs.size >= requested / 55 - 1)
        assertTrue(output.peak in 0.1f..1f)
        assertTrue(output.silentFrames < output.framesPlayed() / 100)
    }

}
