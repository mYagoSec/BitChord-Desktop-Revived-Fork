package com.music.bitchord.desktop

import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.FileTime
import java.security.MessageDigest

/**
 * Bounded, persistent cache for compressed artwork bytes.
 *
 * It complements DesktopArtworkCache's small decoded-bitmap LRU: when a Lazy list disposes an
 * off-screen image and its bitmap is evicted, revisiting the row can decode from disk without
 * downloading the same cover again. Files are content-addressed by URL and written atomically.
 */
internal class DesktopArtworkDiskCache(
    private val directory: Path,
    private val budgetBytes: Long = DEFAULT_BUDGET_BYTES,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val lock = Any()
    private var indexedEntryBytes: Long? = null

    init {
        require(budgetBytes >= 0L) { "Artwork disk-cache budget must be non-negative" }
    }

    fun read(key: String): ByteArray? = synchronized(lock) {
        val path = pathFor(key)
        if (!Files.isRegularFile(path)) return@synchronized null

        try {
            val size = Files.size(path)
            if (size <= 0L || size > MAX_ENTRY_BYTES || size > budgetBytes) {
                deleteEntryLocked(path, size)
                return@synchronized null
            }
            val bytes = Files.readAllBytes(path)
            runCatching { Files.setLastModifiedTime(path, FileTime.fromMillis(nowMillis())) }
            bytes
        } catch (_: Exception) {
            deleteEntryLocked(path)
            null
        }
    }

    /** Returns false when the entry is empty, oversized, or cannot be persisted. */
    fun write(key: String, bytes: ByteArray): Boolean = synchronized(lock) {
        val size = bytes.size.toLong()
        if (size == 0L || size > MAX_ENTRY_BYTES || size > budgetBytes) {
            return@synchronized false
        }

        val target = pathFor(key)
        val totalBeforeWrite = currentEntryBytesLocked()
        val previousTargetBytes = runCatching {
            if (Files.isRegularFile(target)) Files.size(target) else 0L
        }.getOrNull()
        var temporary: Path? = null
        try {
            Files.createDirectories(directory)
            temporary = Files.createTempFile(directory, ".artwork-", ".tmp")
            Files.write(temporary, bytes)
            try {
                Files.move(
                    temporary,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
            }
            temporary = null
            indexedEntryBytes = previousTargetBytes?.let { oldBytes ->
                (totalBeforeWrite - oldBytes + size).coerceAtLeast(0L)
            }
            runCatching { Files.setLastModifiedTime(target, FileTime.fromMillis(nowMillis())) }
            trimLocked()
            true
        } catch (_: Exception) {
            false
        } finally {
            temporary?.let { runCatching { Files.deleteIfExists(it) } }
        }
    }

    fun remove(key: String) = synchronized(lock) {
        deleteEntryLocked(pathFor(key))
    }

    /** Clears persistent entries as well as any stale temporary files, returning bytes freed. */
    fun clear(): Long = synchronized(lock) {
        val entries = filesLocked(includeTemporary = true)
        val freed = entries.sumOf { path -> runCatching { Files.size(path) }.getOrDefault(0L) }
        var persistedDeleteFailed = false
        entries.forEach { path ->
            val deleted = runCatching { Files.deleteIfExists(path) }.getOrDefault(false)
            if (path.fileName.toString().endsWith(ENTRY_SUFFIX) && !deleted && Files.exists(path)) {
                persistedDeleteFailed = true
            }
        }
        indexedEntryBytes = if (persistedDeleteFailed) null else 0L
        freed
    }

    /** Current size of persisted artwork entries; temporary files are excluded. */
    fun sizeBytes(): Long = synchronized(lock) { currentEntryBytesLocked() }

    private fun currentEntryBytesLocked(): Long = indexedEntryBytes ?: filesLocked()
        .sumOf { path -> runCatching { Files.size(path) }.getOrDefault(0L) }
        .also { indexedEntryBytes = it }

    private fun deleteEntryLocked(path: Path, knownSize: Long? = null): Boolean {
        val size = knownSize ?: runCatching {
            if (Files.isRegularFile(path)) Files.size(path) else 0L
        }.getOrNull()
        val deleted = runCatching { Files.deleteIfExists(path) }.getOrDefault(false)
        if (deleted && path.fileName.toString().endsWith(ENTRY_SUFFIX)) {
            indexedEntryBytes = indexedEntryBytes?.let { current ->
                size?.let { (current - it).coerceAtLeast(0L) }
            }
        }
        return deleted
    }

    private fun trimLocked() {
        var total = currentEntryBytesLocked()
        if (total <= budgetBytes) return

        val oldestFirst = filesLocked().sortedBy { path ->
            runCatching { Files.getLastModifiedTime(path).toMillis() }.getOrDefault(0L)
        }
        for (path in oldestFirst) {
            if (total <= budgetBytes) break
            val size = runCatching { Files.size(path) }.getOrNull() ?: continue
            if (deleteEntryLocked(path, size)) {
                total = (total - size).coerceAtLeast(0L)
                indexedEntryBytes = total
            }
        }
    }

    private fun filesLocked(includeTemporary: Boolean = false): List<Path> = runCatching {
        if (!Files.isDirectory(directory)) return@runCatching emptyList()
        Files.list(directory).use { stream ->
            stream.filter { path ->
                Files.isRegularFile(path) &&
                    (includeTemporary || path.fileName.toString().endsWith(ENTRY_SUFFIX))
            }.toList()
        }
    }.getOrDefault(emptyList())

    private fun pathFor(key: String): Path = directory.resolve(
        MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xFF) } + ENTRY_SUFFIX,
    )

    companion object {
        const val DEFAULT_BUDGET_BYTES = 128L * 1024 * 1024
        const val MAX_ENTRY_BYTES = 12L * 1024 * 1024
        private const val ENTRY_SUFFIX = ".img"
    }
}
