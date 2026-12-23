package com.music.bitchord.desktop

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Non-blocking local diagnostic log. Playback/network threads only enqueue lines; a daemon writer
 * batches disk I/O and rotates the log so diagnostics cannot grow without bound or block audio.
 */
internal object DesktopTrackLog {
    private val clock = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
    private val queue = ArrayBlockingQueue<String>(8_192)
    private val droppedLines = AtomicLong()
    private val writerStarted = AtomicBoolean()

    private val file: Path? by lazy {
        runCatching {
            DesktopAppIdentity.stateDirectory().also { Files.createDirectories(it) }.resolve("desktop.log")
        }.getOrNull()
    }

    fun pathForDiagnostics(): String? = file?.toAbsolutePath()?.toString()

    fun log(line: String) {
        ensureWriter()
        val stamped = "${LocalDateTime.now().format(clock)}  $line"
        if (!queue.offer(stamped)) droppedLines.incrementAndGet()
    }

    private fun ensureWriter() {
        if (!writerStarted.compareAndSet(false, true)) return
        Thread(::writeLoop, "BitChord-DiagnosticLogWriter").apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY
            start()
        }
    }

    private fun writeLoop() {
        pathForDiagnostics()?.let { logPath ->
            queue.offer("${LocalDateTime.now().format(clock)}  diagnostic log writer ready path=$logPath")
        }
        while (true) {
            try {
                val first = queue.poll(500, TimeUnit.MILLISECONDS) ?: continue
                val batch = StringBuilder(first).append(System.lineSeparator())
                var count = 1
                while (count < MAX_BATCH_LINES) {
                    val next = queue.poll() ?: break
                    batch.append(next).append(System.lineSeparator())
                    count++
                }
                val dropped = droppedLines.getAndSet(0L)
                if (dropped > 0L) {
                    batch.append("dropped $dropped diagnostic log lines because the bounded queue was full")
                        .append(System.lineSeparator())
                }
                appendBatch(batch.toString())
            } catch (_: InterruptedException) {
                // The writer is process-scoped; no playback call waits for it.
            } catch (_: Throwable) {
                // Diagnostics must never propagate a disk failure into playback.
            }
        }
    }

    private fun appendBatch(batch: String) {
        val target = file ?: return
        runCatching {
            val bytes = batch.toByteArray(Charsets.UTF_8)
            val existing = if (Files.exists(target)) Files.size(target) else 0L
            if (existing + bytes.size > MAX_FILE_BYTES) rotate(target)
            Files.write(
                target,
                bytes,
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE,
                StandardOpenOption.APPEND,
            )
        }
    }

    private fun rotate(target: Path) {
        for (index in MAX_BACKUPS downTo 1) {
            val source = if (index == 1) target else target.resolveSibling("desktop.log.${index - 1}")
            val destination = target.resolveSibling("desktop.log.$index")
            if (Files.exists(source)) {
                if (index == MAX_BACKUPS) Files.deleteIfExists(destination)
                Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }

    private const val MAX_BATCH_LINES = 256
    private const val MAX_FILE_BYTES = 4L * 1024L * 1024L
    private const val MAX_BACKUPS = 3
}
