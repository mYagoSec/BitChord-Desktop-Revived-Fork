package com.music.bitchord.desktop

import com.music.bitchord.ui.LocalDesktopPresentationVisible

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Locale

private const val RESOURCE_SAMPLE_INTERVAL_MS = 3_000L
private const val DISK_CACHE_REFRESH_INTERVAL_NANOS = 30_000_000_000L

internal data class DesktopResourceSample(
    val sampledAtNanos: Long,
    val processCpuNanos: Long?,
    val processRssBytes: Long?,
    val jvmHeapUsedBytes: Long,
    val jvmHeapMaxBytes: Long,
    val artworkCacheUsedBytes: Long,
    val artworkCacheBudgetBytes: Long,
    val coilArtworkCacheUsedBytes: Long?,
    val coilArtworkCacheBudgetBytes: Long,
    val artworkLoadsPending: Int,
    val artworkDecodeConcurrencyLimit: Int,
    val artworkDiskCacheUsedBytes: Long?,
    val artworkDiskCacheBudgetBytes: Long,
    val motionCacheUsedBytes: Long?,
    val motionCacheLimitBytes: Long,
    val processCpuPercent: Double?,
)

internal fun desktopProcessCpuPercent(
    previousCpuNanos: Long?,
    currentCpuNanos: Long?,
    elapsedNanos: Long,
    logicalProcessorCount: Int,
): Double? {
    val before = previousCpuNanos ?: return null
    val after = currentCpuNanos ?: return null
    if (elapsedNanos <= 0L || after < before) return null

    val processorCount = logicalProcessorCount.coerceAtLeast(1)
    val cpuNanos = after - before
    return (cpuNanos.toDouble() / elapsedNanos.toDouble() / processorCount * 100.0)
        .coerceIn(0.0, 100.0)
}

internal fun formatDesktopResourceBytes(bytes: Long?): String {
    if (bytes == null) return "Unavailable"
    val safeBytes = bytes.coerceAtLeast(0L)
    val mebibytes = safeBytes / (1024.0 * 1024.0)
    return if (mebibytes >= 1024.0) {
        "%.1f GB".format(Locale.ROOT, mebibytes / 1024.0)
    } else {
        "%.1f MB".format(Locale.ROOT, mebibytes)
    }
}

private fun readDesktopResourceSample(
    previousCpuNanos: Long?,
    previousSampleNanos: Long,
    previousMotionCacheBytes: Long?,
    previousArtworkDiskCacheBytes: Long?,
    refreshMotionCache: Boolean,
): DesktopResourceSample {
    val runtime = Runtime.getRuntime()
    val processCpuNanos = runCatching {
        ProcessHandle.current().info().totalCpuDuration().orElse(null)?.toNanos()
    }.getOrNull()
    val sampledAtNanos = System.nanoTime()
    val cpuPercent = desktopProcessCpuPercent(
        previousCpuNanos = previousCpuNanos,
        currentCpuNanos = processCpuNanos,
        elapsedNanos = if (previousSampleNanos == 0L) 0L else sampledAtNanos - previousSampleNanos,
        logicalProcessorCount = Runtime.getRuntime().availableProcessors(),
    )

    return DesktopResourceSample(
        sampledAtNanos = sampledAtNanos,
        processCpuNanos = processCpuNanos,
        processRssBytes = DesktopPageMemoryPolicy.processResidentBytes(),
        jvmHeapUsedBytes = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L),
        jvmHeapMaxBytes = runtime.maxMemory().coerceAtLeast(0L),
        artworkCacheUsedBytes = DesktopArtworkCache.heldBytes.coerceAtLeast(0L),
        artworkCacheBudgetBytes = DesktopArtworkCache.budgetBytes.coerceAtLeast(0L),
        coilArtworkCacheUsedBytes = DesktopImageLoader.memoryCacheUsedBytes(),
        coilArtworkCacheBudgetBytes = DesktopImageLoader.MAX_MEMORY_CACHE_BYTES,
        artworkLoadsPending = DesktopArtworkCache.pendingLoads,
        artworkDecodeConcurrencyLimit = DesktopArtworkCache.decodeConcurrencyLimit,
        artworkDiskCacheUsedBytes = if (refreshMotionCache) {
            DesktopArtworkCache.diskHeldBytes
        } else {
            previousArtworkDiskCacheBytes
        },
        artworkDiskCacheBudgetBytes = DesktopArtworkCache.diskBudgetBytes.coerceAtLeast(0L),
        motionCacheUsedBytes = if (refreshMotionCache) {
            runCatching { DesktopMediaCache.sizeBytes() }.getOrNull()
        } else {
            previousMotionCacheBytes
        },
        motionCacheLimitBytes = DesktopMediaCache.limitBytes().coerceAtLeast(0L),
        processCpuPercent = cpuPercent,
    )
}

/**
 * A read-only snapshot of the process, both decoded artwork caches, and persistent artwork storage.
 *
 * Sampling (including the disk-cache size walk and native RSS query) runs on IO and
 * only while this Performance settings section is composed and the desktop presentation is visible.
 */
@Composable
internal fun DesktopResourceDiagnosticsPanel() {
    var sample by remember { mutableStateOf<DesktopResourceSample?>(null) }
    val presentationVisible = LocalDesktopPresentationVisible.current

    LaunchedEffect(presentationVisible) {
        if (!presentationVisible) {
            sample = null
            return@LaunchedEffect
        }

        var previousCpuNanos: Long? = null
        var previousSampleNanos = 0L
        var previousMotionCacheBytes: Long? = null
        var previousArtworkDiskCacheBytes: Long? = null
        var nextDiskCacheRefreshAtNanos = 0L
        while (isActive) {
            val refreshMotionCache = System.nanoTime() >= nextDiskCacheRefreshAtNanos
            val next = withContext(Dispatchers.IO) {
                readDesktopResourceSample(
                    previousCpuNanos = previousCpuNanos,
                    previousSampleNanos = previousSampleNanos,
                    previousMotionCacheBytes = previousMotionCacheBytes,
                    previousArtworkDiskCacheBytes = previousArtworkDiskCacheBytes,
                    refreshMotionCache = refreshMotionCache,
                )
            }
            sample = next
            previousCpuNanos = next.processCpuNanos
            previousSampleNanos = next.sampledAtNanos
            previousMotionCacheBytes = next.motionCacheUsedBytes
            previousArtworkDiskCacheBytes = next.artworkDiskCacheUsedBytes
            if (refreshMotionCache) {
                nextDiskCacheRefreshAtNanos = next.sampledAtNanos + DISK_CACHE_REFRESH_INTERVAL_NANOS
            }
            delay(RESOURCE_SAMPLE_INTERVAL_MS)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val current = sample
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ResourceMetric(
                    modifier = Modifier.weight(1f),
                    label = "Process CPU",
                    value = when {
                        current == null -> "Measuring…"
                        current.processCpuPercent != null -> "%.1f%%".format(Locale.ROOT, current.processCpuPercent)
                        current.processCpuNanos == null -> "Unavailable"
                        else -> "Measuring…"
                    },
                )
                ResourceMetric(
                    modifier = Modifier.weight(1f),
                    label = "Process RAM",
                    value = formatDesktopResourceBytes(current?.processRssBytes),
                )
                ResourceMetric(
                    modifier = Modifier.weight(1f),
                    label = "JVM heap",
                    value = if (current == null) "Measuring…" else {
                        "${formatDesktopResourceBytes(current.jvmHeapUsedBytes)} / ${formatDesktopResourceBytes(current.jvmHeapMaxBytes)}"
                    },
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ResourceCacheRow(
                label = "Decoded artwork cache (BitChord)",
                used = current?.artworkCacheUsedBytes,
                limit = current?.artworkCacheBudgetBytes,
            )
            ResourceCacheRow(
                label = "Decoded artwork cache (Coil)",
                used = current?.coilArtworkCacheUsedBytes,
                limit = current?.coilArtworkCacheBudgetBytes,
            )
            ResourceCacheRow(
                label = "Album artwork disk cache",
                used = current?.artworkDiskCacheUsedBytes,
                limit = current?.artworkDiskCacheBudgetBytes,
            )
            ResourceCacheRow(
                label = "Motion artwork disk cache",
                used = current?.motionCacheUsedBytes,
                limit = current?.motionCacheLimitBytes,
            )
            ResourceStatusRow(
                label = "Artwork requests queued / in flight",
                value = current?.let { "${it.artworkLoadsPending} · ${it.artworkDecodeConcurrencyLimit} max concurrent" } ?: "Measuring…",
            )
            Text(
                "CPU, RAM, heap, both decoded-artwork caches and pending cover requests update every 3 seconds; disk-cache sizes update every 30 seconds. CPU is BitChord's share of total logical-processor capacity.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Text(
                "Application diagnostic log",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                DesktopTrackLog.pathForDiagnostics() ?: "Log path unavailable",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = {
                        DesktopTrackLog.openLogDirectory().onFailure { failure ->
                            DesktopPlayerHost.showMessage(
                                "Could not open log folder: ${failure.message ?: "Unknown error"}",
                            )
                        }
                    },
                ) {
                    Text("Open log folder")
                }
                Text(
                    "Includes playback timings and crash reports",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ResourceMetric(
    modifier: Modifier,
    label: String,
    value: String,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ResourceStatusRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ResourceCacheRow(
    label: String,
    used: Long?,
    limit: Long?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            when {
                limit == null -> "Measuring…"
                used == null -> "Unavailable"
                else -> "${formatDesktopResourceBytes(used)} / ${formatDesktopResourceBytes(limit)}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
