package com.music.bitchord.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.durationMillis
import java.util.Locale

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

@Composable
internal fun DesktopPlaylistStatisticsPanel(
    playlistTitle: String,
    songs: List<Song>,
    isComplete: Boolean,
    modifier: Modifier = Modifier,
) {
    val statistics = remember(songs) {
        val seconds = songs.sumOf { it.durationMillis() / 1_000L }
        buildDesktopPlaylistStatistics(songs, seconds)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            playlistTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
        )
        if (!isComplete) {
            Text(
                "Showing loaded tracks only. More entries are still being loaded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlaylistStatTile(
                label = if (isComplete) "Tracks" else "Loaded tracks",
                value = statistics.trackCount.toString(),
                modifier = Modifier.weight(1f),
            )
            PlaylistStatTile(
                label = "Duration",
                value = formatPlaylistDuration(statistics.totalDurationSeconds),
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlaylistStatTile(
                label = "Unique tracks",
                value = statistics.uniqueTrackCount.toString(),
                modifier = Modifier.weight(1f),
            )
            PlaylistStatTile(
                label = "Artists",
                value = statistics.artistCount.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlaylistStatTile(
                label = "Albums",
                value = statistics.albumCount.toString(),
                modifier = Modifier.weight(1f),
            )
            PlaylistStatTile(
                label = "Duplicate groups",
                value = statistics.duplicateGroups.toString(),
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                "Extra copies",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                statistics.extraCopies.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Repeated entries beyond the first copy of each track.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlaylistStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

private fun formatPlaylistDuration(totalSeconds: Long): String = when {
    totalSeconds <= 0L -> "Unknown"
    totalSeconds >= 3_600L -> "${totalSeconds / 3_600L}h ${(totalSeconds % 3_600L) / 60L}m"
    totalSeconds >= 60L -> "${totalSeconds / 60L}m ${totalSeconds % 60L}s"
    else -> "${totalSeconds}s"
}
