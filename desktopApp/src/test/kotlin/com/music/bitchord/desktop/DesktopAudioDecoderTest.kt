package com.music.bitchord.desktop

import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.zip.GZIPInputStream
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The decoder against real files, because the whole reason for owning the decode is to be able to
 * look at the samples — so the tests look at them.
 */
class DesktopAudioDecoderTest {

    private val scratch = mutableListOf<File>()

    @AfterTest
    fun cleanUp() = scratch.forEach { it.delete() }

    @Test
    fun `a tone decodes back to the samples it was written from`() {
        val file = tone(seconds = 1.0, rate = 44_100, hz = 440.0)
        val decoder = DesktopAudioDecoder()

        decoder.open(file.absolutePath, requested = DesktopPcmFormat(44_100, 2, 2)).getOrThrow()
        try {
            assertEquals(44_100, decoder.outputFormat.sampleRate)
            assertEquals(2, decoder.outputFormat.channels)

            val pcm = decoder.readAll()

            // One second of 44.1k stereo 16-bit, give or take the codec's own framing at the tail.
            val expected = 44_100 * 4
            assertTrue(abs(pcm.size - expected) < 4 * 1_024, "decoded ${pcm.size} bytes, wanted about $expected")

            // The tone itself: peaks near full scale, and not a flat line.
            val peak = (0 until pcm.size / 2).maxOf { abs(sampleAt(pcm, it)) }
            assertTrue(peak > 20_000, "peak $peak looks like silence, not a tone")

            // Both channels carry it — a mono downmix or a dropped channel would leave one side
            // empty.
            val left = (0 until pcm.size / 4).maxOf { abs(sampleAt(pcm, it * 2)) }
            val right = (0 until pcm.size / 4).maxOf { abs(sampleAt(pcm, it * 2 + 1)) }
            assertTrue(left > 20_000 && right > 20_000, "left $left right $right")
        } finally {
            decoder.close()
        }
    }

    @Test
    fun `trace-only open argument records decoder stages and first PCM`() {
        val file = tone(seconds = 0.5, rate = 44_100, hz = 440.0)
        val trace = DesktopPlaybackTrace(77, System.nanoTime())
        val decoder = DesktopAudioDecoder()

        decoder.open(
            file.absolutePath,
            requested = DesktopPcmFormat(44_100, 2, bytesPerSample = 4, isFloat = true),
            trace = trace,
        ).getOrThrow()
        try {
            assertTrue(trace.snapshotStages().containsAll(setOf("input", "probe", "open")))
            assertNotNull(decoder.readSamples())
            assertTrue(decoder.sampleCount > 0, "decoder should return actual PCM samples")
            assertTrue("pcm" in trace.snapshotStages())
        } finally {
            decoder.close()
        }
    }

    @Test
    fun `duration is read from the container`() {
        val file = tone(seconds = 2.0, rate = 48_000, hz = 220.0)
        val decoder = DesktopAudioDecoder()

        decoder.open(file.absolutePath, requested = DesktopPcmFormat(48_000, 2, 2)).getOrThrow()
        try {
            val duration = assertNotNull(decoder.durationUs)
            assertTrue(abs(duration - 2_000_000) < 50_000, "duration $duration")
            // And the source's own rate is kept rather than resampled away.
            assertEquals(48_000, decoder.outputFormat.sampleRate)
        } finally {
            decoder.close()
        }
    }

    @Test
    fun `seeking lands where it was asked to`() {
        val file = tone(seconds = 4.0, rate = 44_100, hz = 440.0)
        val decoder = DesktopAudioDecoder()

        decoder.open(file.absolutePath, requested = DesktopPcmFormat(44_100, 2, 2)).getOrThrow()
        try {
            assertTrue(decoder.seek(2_000_000))
            assertNotNull(decoder.read())
            assertTrue(abs(decoder.positionUs - 2_000_000) < 200_000, "landed at ${decoder.positionUs}")

            // And what is left is the rest of the file, not the whole of it.
            val remaining = decoder.readAll().size + 0
            val whole = 44_100 * 4 * 4
            assertTrue(remaining < whole / 2 + 4 * 1_024, "read $remaining of $whole after seeking to halfway")
        } finally {
            decoder.close()
        }
    }

    @Test
    fun `float output is four bytes a sample and stays in range`() {
        val file = tone(seconds = 0.5, rate = 44_100, hz = 440.0)
        val decoder = DesktopAudioDecoder()

        decoder.open(
            file.absolutePath,
            requested = DesktopPcmFormat(44_100, 2, bytesPerSample = 4, isFloat = true),
        ).getOrThrow()
        try {
            val pcm = decoder.readAll()
            val expected = (44_100 * 0.5).toInt() * 2 * 4
            assertTrue(abs(pcm.size - expected) < 8 * 1_024, "decoded ${pcm.size} bytes, wanted about $expected")

            // Float PCM is normalised to -1..1; anything outside means the sample format was
            // mislabelled somewhere.
            var peak = 0f
            for (at in 0 until pcm.size - 3 step 4) {
                val bits = (pcm[at].toInt() and 0xFF) or
                    ((pcm[at + 1].toInt() and 0xFF) shl 8) or
                    ((pcm[at + 2].toInt() and 0xFF) shl 16) or
                    (pcm[at + 3].toInt() shl 24)
                val value = Float.fromBits(bits)
                assertTrue(value in -1.001f..1.001f, "sample $value out of range")
                peak = maxOf(peak, abs(value))
            }
            assertTrue(peak > 0.5f, "peak $peak looks like silence")
        } finally {
            decoder.close()
        }
    }

    @Test
    fun `a file that is not audio fails to open rather than throwing later`() {
        val junk = File.createTempFile("bitchord-not-audio", ".bin").also {
            scratch += it
            it.writeText("this is not a media file")
        }
        val decoder = DesktopAudioDecoder()

        assertTrue(decoder.open(junk.absolutePath, requested = DesktopPcmFormat(44_100, 2, 2)).isFailure)
        // And a decoder that never opened reads nothing rather than crashing.
        assertNull(decoder.read())
        decoder.close()
    }

    @Test
    fun `repeated open read and close cycles clean up native resources cleanly`() {
        val file = tone(seconds = 0.2, rate = 44_100, hz = 440.0)
        repeat(15) {
            val decoder = DesktopAudioDecoder()
            decoder.open(
                file.absolutePath,
                requested = DesktopPcmFormat(44_100, 2, bytesPerSample = 4, isFloat = true),
            ).getOrThrow()
            try {
                assertNotNull(decoder.readSamples())
            } finally {
                decoder.close()
            }
            // Calling close() twice must remain idempotent.
            decoder.close()
        }
    }


    @Test
    fun `range backed WebM Opus seek trims audio before the requested timestamp`() {
        val fixture = requireNotNull(
            javaClass.getResourceAsStream("/com/music/bitchord/desktop/webm-opus-seek-fixture.webm.gz"),
        )
        val media = GZIPInputStream(fixture).use { it.readBytes() }
        val windowBytes = 4 * 1024
        val requestedRanges = CopyOnWriteArrayList<Long>()
        val executor = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            this.executor = executor
        }
        server.createContext("/audio") { exchange ->
            try {
                val range = exchange.requestHeaders.getFirst("Range").orEmpty()
                val match = Regex("""bytes=(\d+)-(\d+)""").find(range)
                if (match == null) {
                    exchange.sendResponseHeaders(400, -1)
                    return@createContext
                }
                val from = match.groupValues[1].toLong()
                val requestedEnd = match.groupValues[2].toLong()
                requestedRanges += from
                if (from >= media.size) {
                    exchange.responseHeaders.set("Content-Range", "bytes */${media.size}")
                    exchange.sendResponseHeaders(416, -1)
                    return@createContext
                }
                val end = minOf(requestedEnd, media.lastIndex.toLong())
                val slice = media.copyOfRange(from.toInt(), end.toInt() + 1)
                exchange.responseHeaders.set("Accept-Ranges", "bytes")
                exchange.responseHeaders.set("Cache-Control", "no-store")
                exchange.responseHeaders.set("Content-Type", "audio/webm")
                exchange.responseHeaders.set("Content-Range", "bytes ${from}-${end}/${media.size}")
                exchange.sendResponseHeaders(206, slice.size.toLong())
                exchange.responseBody.use { it.write(slice) }
            } catch (_: IOException) {
                // FFmpeg can close a range request as soon as its seek supersedes the old read.
            } finally {
                exchange.close()
            }
        }
        server.start()

        val decoder = DesktopAudioDecoder()
        try {
            val url = "http://127.0.0.1:${server.address.port}/audio"
            decoder.open(
                url = url,
                requested = DesktopPcmFormat(48_000, 1, bytesPerSample = 4, isFloat = true),
                windowed = true,
                cacheIdentity = "webm-opus-seek-${System.nanoTime()}",
                windowBytes = windowBytes,
                probeSizeBytes = 8 * 1024L,
                prefetchNext = false,
            ).getOrThrow()
            assertEquals("opus", decoder.measuredFormat?.codec?.lowercase())
            val rangesBeforeSeek = requestedRanges.size
            assertTrue(rangesBeforeSeek > 0, "opening WebM must use bounded HTTP Range requests")

            // The marker begins at 5.2 s. Opus transform windows overlap a hard tone boundary,
            // so a seek exactly on that edge can return a short mixed transition block. Start
            // 100 ms into the stable marker to test cue trimming, not codec transition smear.
            val targetUs = 5_300_000L
            assertTrue(decoder.seek(targetUs), "FFmpeg should seek within the WebM/Opus stream")
            val firstPcm = requireNotNull(decoder.readSamples()) { "the seek produced no PCM" }
            val validSamples = decoder.sampleCount
            assertTrue(validSamples > 0, "the decoder returned an empty PCM block")
            val crossings = zeroCrossings(firstPcm, validSamples)
            // Opus may return a 10 ms frame (480 samples), which has only about 26
            // zero crossings at 1,320 Hz. Estimate frequency from the actual sample count
            // instead of applying a block-size-dependent raw crossing threshold.
            val estimatedHz = crossings * 48_000.0 / (2.0 * validSamples)
            println(
                "WEBM_OPUS_SEEK target_us=$targetUs samples=$validSamples crossings=$crossings " +
                    "estimated_hz=$estimatedHz decoder_position_us=${decoder.positionUs} ranges=$requestedRanges",
            )
            assertTrue(
                estimatedHz in 1_100.0..1_540.0,
                "the first post-seek PCM should be the 1,320 Hz target marker, not the 440 Hz cue audio; " +
                    "estimated ${estimatedHz} Hz from $crossings zero crossings over $validSamples samples",
            )

            val afterSeekRanges = requestedRanges.drop(rangesBeforeSeek)
            assertTrue(
                afterSeekRanges.any { it >= 12 * 1024L },
                "the seek should fetch a later WebM byte range; opened ranges=$requestedRanges",
            )
        } finally {
            decoder.close()
            server.stop(0)
            executor.shutdownNow()
        }
    }

    private fun DesktopAudioDecoder.readAll(): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        while (true) {
            val block = read() ?: break
            out.write(block)
        }
        return out.toByteArray()
    }

    private fun zeroCrossings(samples: FloatArray, count: Int): Int {
        if (count < 4) return 0
        var previous = samples[0]
        var crossings = 0
        for (index in 1 until count) {
            val current = samples[index]
            if ((previous < 0f && current >= 0f) || (previous >= 0f && current < 0f)) crossings++
            previous = current
        }
        return crossings
    }

    private fun sampleAt(pcm: ByteArray, index: Int): Int {
        val at = index * 2
        return ((pcm[at].toInt() and 0xFF) or (pcm[at + 1].toInt() shl 8)).toShort().toInt()
    }

    /** A stereo sine, written as a WAV that FFmpeg will read back exactly. */
    private fun tone(seconds: Double, rate: Int, hz: Double): File {
        val frames = (rate * seconds).toInt()
        val bytes = ByteArray(frames * 4)
        for (frame in 0 until frames) {
            val value = (sin(2.0 * PI * hz * frame / rate) * 30_000).toInt().toShort()
            val at = frame * 4
            bytes[at] = value.toInt().toByte()
            bytes[at + 1] = (value.toInt() shr 8).toByte()
            bytes[at + 2] = bytes[at]
            bytes[at + 3] = bytes[at + 1]
        }
        val format = AudioFormat(rate.toFloat(), 16, 2, true, false)
        val file = File.createTempFile("bitchord-tone", ".wav").also { scratch += it }
        AudioInputStream(ByteArrayInputStream(bytes), format, frames.toLong()).use {
            AudioSystem.write(it, AudioFileFormat.Type.WAVE, file)
        }
        return file
    }
}
