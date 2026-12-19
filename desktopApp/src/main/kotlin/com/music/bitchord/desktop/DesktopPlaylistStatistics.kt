package com.music.bitchord.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.desktop.icons.DesktopIcons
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

/** Fast header figures for the hover summary; duplicate detection stays in its own command. */
internal data class DesktopPlaylistHeaderStatistics(
    val trackCount: Int,
    val uniqueTrackCount: Int,
    val artistCount: Int,
    val albumCount: Int,
    val totalDurationSeconds: Long,
)

internal fun buildDesktopPlaylistHeaderStatistics(songs: List<Song>): DesktopPlaylistHeaderStatistics {
    val artists = HashSet<String>()
    val albums = HashSet<String>()
    val uniqueTracks = songs.asSequence()
        .map { it.videoId.trim() }
        .filter(String::isNotBlank)
        .toSet()
    songs.forEach { song ->
        val credited = song.artists.asSequence()
            .map(ArtistRef::name)
            .filter(String::isNotBlank)
            .toList()
        (credited.ifEmpty { listOf(song.artist) }).forEach { name ->
            name.trim().takeIf(String::isNotBlank)?.let { artists += it.lowercase(Locale.ROOT) }
        }
        val albumId = song.albumId?.trim()?.takeIf(String::isNotBlank)
        val albumName = song.albumName?.trim()?.takeIf(String::isNotBlank)
        when {
            albumId != null -> albums += "id:${albumId.lowercase(Locale.ROOT)}"
            albumName != null -> albums += "name:${albumName.lowercase(Locale.ROOT)}|${song.artist.trim().lowercase(Locale.ROOT)}"
        }
    }
    return DesktopPlaylistHeaderStatistics(
        trackCount = songs.size,
        uniqueTrackCount = uniqueTracks.size,
        artistCount = artists.size,
        albumCount = albums.size,
        totalDurationSeconds = songs.sumOf { it.durationMillis() / 1_000L }.coerceAtLeast(0L),
    )
}

/**
 * A compact metric pill on the playlist action row. Hovering it reveals the full lightweight
 * summary without consuming the artwork/title area or displacing existing search/overflow controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DesktopPlaylistStatisticsPill(
    songs: List<Song>,
    isComplete: Boolean,
    modifier: Modifier = Modifier,
) {
    val statistics = remember(songs) { buildDesktopPlaylistHeaderStatistics(songs) }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        "PLAYLIST STATS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                    PlaylistStatisticTooltipRow(
                        "Tracks",
                        if (isComplete) statistics.trackCount.toString() else "${statistics.trackCount} loaded",
                    )
                    PlaylistStatisticTooltipRow("Unique tracks", statistics.uniqueTrackCount.toString())
                    PlaylistStatisticTooltipRow("Artists", statistics.artistCount.toString())
                    PlaylistStatisticTooltipRow("Albums", statistics.albumCount.toString())
                    PlaylistStatisticTooltipRow("Duration", formatPlaylistDuration(statistics.totalDurationSeconds))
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
        },
        state = rememberTooltipState(),
    ) {
        Row(
            modifier = modifier
                .height(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f))
                .desktopHoverFill(corner = 17.dp, alpha = 0.075f)
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.075f), CircleShape)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                DesktopIcons.Settings.BarChart,
                contentDescription = "Playlist statistics",
                tint = DesktopAccent,
                modifier = Modifier.size(15.dp),
            )
            Text(
                if (isComplete) "${statistics.trackCount} tracks" else "${statistics.trackCount} loaded",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(
                Modifier
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)),
            )
            Text(
                formatPlaylistDuration(statistics.totalDurationSeconds),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlaylistStatisticTooltipRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun formatPlaylistDuration(totalSeconds: Long): String = when {
    totalSeconds <= 0L -> "Unknown"
    totalSeconds >= 3_600L -> "${totalSeconds / 3_600L}h ${(totalSeconds % 3_600L) / 60L}m"
    totalSeconds >= 60L -> "${totalSeconds / 60L}m ${totalSeconds % 60L}s"
    else -> "${totalSeconds}s"
}
