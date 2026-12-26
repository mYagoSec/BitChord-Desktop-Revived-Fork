package com.music.bitchord.desktop

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopArtworkDiskCacheTest {

    private fun withDirectory(block: (java.nio.file.Path) -> Unit) {
        val directory = Files.createTempDirectory("bitchord-artwork-cache-test")
        try {
            block(directory)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun compressedArtSurvivesCacheRecreation() = withDirectory { directory ->
        val original = byteArrayOf(1, 2, 3, 4, 5)
        assertTrue(DesktopArtworkDiskCache(directory, 32).write("https://img/cover", original))

        // A fresh instance represents another screen visit or application launch.
        val reopened = DesktopArtworkDiskCache(directory, 32)
        assertContentEquals(original, reopened.read("https://img/cover"))
    }

    @Test
    fun evictsLeastRecentlyUsedFilesToRespectTheDiskBudget() = withDirectory { directory ->
        var now = 1L
        val cache = DesktopArtworkDiskCache(directory, budgetBytes = 6) { now }
        assertTrue(cache.write("a", byteArrayOf(1, 2, 3)))
        now++
        assertTrue(cache.write("b", byteArrayOf(4, 5)))
        now++
        assertContentEquals(byteArrayOf(1, 2, 3), cache.read("a"))
        now++
        assertTrue(cache.write("c", byteArrayOf(6, 7, 8)))

        assertNull(cache.read("b"))
        assertContentEquals(byteArrayOf(1, 2, 3), cache.read("a"))
        assertContentEquals(byteArrayOf(6, 7, 8), cache.read("c"))
        val diskBytes = Files.list(directory).use { stream ->
            stream.filter { it.fileName.toString().endsWith(".img") }
                .mapToLong { Files.size(it) }
                .sum()
        }
        assertTrue(diskBytes <= 6L, "disk cache exceeded its 6-byte budget: $diskBytes")
    }

    @Test
    fun sizeBytesCountsPersistedArtworkAndIgnoresTemporaryFiles() = withDirectory { directory ->
        val cache = DesktopArtworkDiskCache(directory, budgetBytes = 32)
        assertTrue(cache.write("first", byteArrayOf(1, 2, 3)))
        assertTrue(cache.write("second", byteArrayOf(4, 5)))
        Files.write(directory.resolve("interrupted.tmp"), byteArrayOf(6, 7, 8, 9))

        assertEquals(5L, cache.sizeBytes())
    }

    @Test
    fun replacingAndRemovingEntriesKeepsTheIndexedSizeAccurate() = withDirectory { directory ->
        val cache = DesktopArtworkDiskCache(directory, budgetBytes = 16)
        assertTrue(cache.write("cover-a", byteArrayOf(1, 2, 3)))
        assertTrue(cache.write("cover-b", byteArrayOf(4, 5)))
        assertEquals(5L, cache.sizeBytes())

        assertTrue(cache.write("cover-a", byteArrayOf(6, 7, 8, 9)))
        assertEquals(6L, cache.sizeBytes())
        cache.remove("cover-b")
        assertEquals(4L, cache.sizeBytes())

        assertTrue(cache.write("cover-c", byteArrayOf(10, 11)))
        assertEquals(6L, cache.sizeBytes())
        assertContentEquals(byteArrayOf(6, 7, 8, 9), cache.read("cover-a"))
        assertContentEquals(byteArrayOf(10, 11), cache.read("cover-c"))
        assertNull(cache.read("cover-b"))
    }

    @Test
    fun clearingResetsTheIndexedSizeForLaterWrites() = withDirectory { directory ->
        val cache = DesktopArtworkDiskCache(directory, budgetBytes = 16)
        assertTrue(cache.write("cover-a", byteArrayOf(1, 2, 3)))
        assertEquals(3L, cache.clear())
        assertEquals(0L, cache.sizeBytes())
        assertTrue(cache.write("cover-b", byteArrayOf(4, 5)))
        assertEquals(2L, cache.sizeBytes())
    }

    @Test
    fun rejectsAnEntryLargerThanItsBudget() = withDirectory { directory ->
        val cache = DesktopArtworkDiskCache(directory, budgetBytes = 4)
        assertFalse(cache.write("large", byteArrayOf(1, 2, 3, 4, 5)))
        assertNull(cache.read("large"))
        assertEquals(0L, Files.list(directory).use { it.count() })
    }

    @Test
    fun clearRemovesPersistedArtworkAndReturnsFreedBytes() = withDirectory { directory ->
        val cache = DesktopArtworkDiskCache(directory, budgetBytes = 32)
        assertTrue(cache.write("first", byteArrayOf(1, 2, 3)))
        assertTrue(cache.write("second", byteArrayOf(4, 5)))
        assertEquals(5L, cache.clear())
        assertNull(cache.read("first"))
        assertNull(cache.read("second"))
    }
}
