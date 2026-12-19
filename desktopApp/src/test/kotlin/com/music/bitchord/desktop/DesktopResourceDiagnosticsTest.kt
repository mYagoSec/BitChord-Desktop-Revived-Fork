package com.music.bitchord.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopResourceDiagnosticsTest {
    @Test
    fun processCpuIsNormalizedByLogicalProcessorCount() {
        assertEquals(
            25.0,
            desktopProcessCpuPercent(
                previousCpuNanos = 1_000_000_000L,
                currentCpuNanos = 2_000_000_000L,
                elapsedNanos = 1_000_000_000L,
                logicalProcessorCount = 4,
            )!!,
            0.0001,
        )
    }

    @Test
    fun processCpuNeverExceedsTotalMachineCapacity() {
        assertEquals(
            100.0,
            desktopProcessCpuPercent(
                previousCpuNanos = 0L,
                currentCpuNanos = 8_000_000_000L,
                elapsedNanos = 1_000_000_000L,
                logicalProcessorCount = 4,
            )!!,
            0.0001,
        )
    }

    @Test
    fun processCpuNeedsTwoMonotonicSamples() {
        assertNull(desktopProcessCpuPercent(null, 1_000_000_000L, 1_000_000_000L, 4))
        assertNull(desktopProcessCpuPercent(2_000_000_000L, 1_000_000_000L, 1_000_000_000L, 4))
        assertNull(desktopProcessCpuPercent(1_000_000_000L, 2_000_000_000L, 0L, 4))
    }

    @Test
    fun resourceByteFormattingHandlesMissingAndLargeValues() {
        assertEquals("Unavailable", formatDesktopResourceBytes(null))
        assertEquals("1.0 MB", formatDesktopResourceBytes(1024L * 1024L))
        assertEquals("1.0 GB", formatDesktopResourceBytes(1024L * 1024L * 1024L))
    }
}
