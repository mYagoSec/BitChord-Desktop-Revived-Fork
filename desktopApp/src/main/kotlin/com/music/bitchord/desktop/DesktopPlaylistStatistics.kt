package com.music.bitchord.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.durationMillis
import java.util.Locale

internal const val DESKTOP_PLAYLIST_STATS_MIN_WIDTH_DP = 1_280f

internal fun shouldShowDesktopPlaylistStatistics(widthDp: Float): Boolean =
    widthDp >= DESKTOP_PLAYLIST_STATS_MIN_WIDTH_DP

internal data class DesktopPlaylistStatistics(
    val trackCount: Int,
    val uniqueTrackCount: Int,
    val artistCount: Int,
    val albumCount: Int,
    val duplicateGroups: Int,
    val extraCopies: Int,
    val totalDurationSeconds: Long,
)

internal fun buildDesktopPlaylistStatistics(
    songs: List<Song>,
    totalDurationSeconds: Long,
): DesktopPlaylistStatistics {
    val groups = findPlaylistDuplicateGroups(songs)
    val artists = songs.flatMap { song ->
        val linkedArtists = song.artists.map(ArtistRef::name).filter(String::isNotBlank)
        if (linkedArtists.isEmpty()) listOf(song.artist) else linkedArtists
    }.map(String::trim)
        .filter(String::isNotBlank)
        .distinctBy { it.lowercase(Locale.ROOT) }
    val albums = songs.mapNotNull { song ->
        val id = song.albumId?.trim()?.takeIf(String::isNotBlank)
        val name = song.albumName?.trim()?.takeIf(String::isNotBlank)
        when {
            id != null -> "id:${id.lowercase(Locale.ROOT)}"
            name != null -> "name:${name.lowercase(Locale.ROOT)}|${song.artist.trim().lowercase(Locale.ROOT)}"
            else -> null
        }
    }.distinct()

    return DesktopPlaylistStatistics(
        trackCount = songs.size,
        uniqueTrackCount = songs.map { it.videoId.trim() }
            .filter(String::isNotBlank)
            .distinct()
            .size,
        artistCount = artists.size,
        albumCount = albums.size,
        duplicateGroups = groups.size,
        extraCopies = groups.sumOf { (it.entries.size - 1).coerceAtLeast(0) },
        totalDurationSeconds = totalDurationSeconds.coerceAtLeast(0L),
    )
}

/** Lightweight header metrics. Deliberately avoids the duplicate scan, which has its own command. */
internal data class DesktopPlaylistHeaderStatistics(
    val trackCount: Int,
    val artistCount: Int,
    val totalDurationSeconds: Long,
)

internal fun buildDesktopPlaylistHeaderStatistics(songs: List<Song>): DesktopPlaylistHeaderStatistics {
    val artists = HashSet<String>()
    songs.forEach { song ->
        val credited = song.artists.asSequence()
            .map(ArtistRef::name)
            .filter(String::isNotBlank)
            .toList()
        (credited.ifEmpty { listOf(song.artist) }).forEach { name ->
            name.trim().takeIf(String::isNotBlank)?.let { artists += it.lowercase(Locale.ROOT) }
        }
    }
    return DesktopPlaylistHeaderStatistics(
        trackCount = songs.size,
        artistCount = artists.size,
        totalDurationSeconds = songs.sumOf { it.durationMillis() / 1_000L }.coerceAtLeast(0L),
    )
}

/**
 * Compact playlist metrics placed in the open right-hand space of the playlist header.
 * The caller must hide this block when the remaining header width is insufficient.
 */
@Composable
internal fun DesktopPlaylistStatisticsSummary(
    songs: List<Song>,
    isComplete: Boolean,
    modifier: Modifier = Modifier,
) {
    val statistics = remember(songs) { buildDesktopPlaylistHeaderStatistics(songs) }
    val panelShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "PLAYLIST STATS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 320.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlaylistHeaderStatTile(
                        label = if (isComplete) "Tracks" else "Loaded",
                        value = statistics.trackCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    PlaylistHeaderStatTile(
                        label = "Duration",
                        value = formatPlaylistDuration(statistics.totalDurationSeconds),
                        modifier = Modifier.weight(1f),
                    )
                    PlaylistHeaderStatTile(
                        label = "Artists",
                        value = statistics.artistCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    PlaylistHeaderStatLine(
                        label = if (isComplete) "Tracks" else "Loaded tracks",
                        value = statistics.trackCount.toString(),
                    )
                    PlaylistHeaderStatLine(
                        label = "Duration",
                        value = formatPlaylistDuration(statistics.totalDurationSeconds),
                    )
                    PlaylistHeaderStatLine(
                        label = "Artists",
                        value = statistics.artistCount.toString(),
                    )
                }
            }
        }
        if (!isComplete) {
            Text(
                "Figures update as the remaining tracks load.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlaylistHeaderStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .desktopHoverLift(shape = shape, scale = 1.018f, elevation = 6.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlaylistHeaderStatLine(
    label: String,
    value: String,
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .desktopHoverLift(shape = shape, scale = 1.014f, elevation = 5.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatPlaylistDuration(totalSeconds: Long): String = when {
    totalSeconds <= 0L -> "Unknown"
    totalSeconds >= 3_600L -> "${totalSeconds / 3_600L}h ${(totalSeconds % 3_600L) / 60L}m"
    totalSeconds >= 60L -> "${totalSeconds / 60L}m ${totalSeconds % 60L}s"
    else -> "${totalSeconds}s"
}
