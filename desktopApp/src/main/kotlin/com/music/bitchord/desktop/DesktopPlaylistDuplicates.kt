package com.music.bitchord.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.Song
import com.music.bitchord.desktop.icons.DesktopIcons

internal data class DesktopPlaylistDuplicateEntry(
    val position: Int,
    val song: Song,
    /** Null means the service did not provide an unambiguous entry identifier for removal. */
    val entryId: String?,
)

internal data class DesktopPlaylistDuplicateGroup(
    val videoId: String,
    val title: String,
    val artist: String,
    val entries: List<DesktopPlaylistDuplicateEntry>,
)

/**
 * Finds exact repeated track IDs in playlist order. Every playlist occurrence remains separate:
 * removal is keyed by its unique setVideoId, never by videoId alone.
 */
internal fun findPlaylistDuplicateGroups(songs: List<Song>): List<DesktopPlaylistDuplicateGroup> {
    val entryIdCounts = songs.mapNotNull { song ->
        song.setVideoId?.takeIf(String::isNotBlank)
    }.groupingBy { it }.eachCount()

    return songs.withIndex()
        .filter { (_, song) -> song.videoId.isNotBlank() }
        .groupBy { (_, song) -> song.videoId }
        .values
        .filter { entries -> entries.size > 1 }
        .map { indexedEntries ->
            val first = indexedEntries.first().value
            DesktopPlaylistDuplicateGroup(
                videoId = first.videoId,
                title = first.title,
                artist = first.artist,
                entries = indexedEntries.map { (index, song) ->
                    val entryId = song.setVideoId?.takeIf(String::isNotBlank)
                        ?.takeIf { entryIdCounts[it] == 1 }
                    DesktopPlaylistDuplicateEntry(
                        position = index + 1,
                        song = song,
                        entryId = entryId,
                    )
                },
            )
        }
}

/**
 * Review exact duplicate occurrences and explicitly choose which playlist entries to remove.
 * Nothing is selected by default and the dialog never removes entries automatically.
 */
@Composable
internal fun DesktopPlaylistDuplicatesDialog(
    groups: List<DesktopPlaylistDuplicateGroup>,
    canRemove: Boolean,
    onDismiss: () -> Unit,
    onRemove: (List<Song>) -> Unit,
) {
    var selectedEntryIds by remember(groups) { mutableStateOf(emptySet<String>()) }
    val selectedSongs = remember(groups, selectedEntryIds) {
        groups.flatMap { group ->
            group.entries.filter { entry -> entry.entryId?.let { selectedEntryIds.contains(it) } == true }.map { it.song }
        }
    }
    val extraCopies = groups.sumOf { (it.entries.size - 1).coerceAtLeast(0) }
    val removableOccurrences = groups.sumOf { group -> group.entries.count { it.entryId != null } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 460.dp, max = 680.dp).heightIn(max = 760.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = DesktopIcons.Actions.Copy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Duplicate tracks",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            when {
                                groups.isEmpty() -> "No repeated track IDs were found."
                                else -> "${groups.size} groups · ${extraCopies} extra copies"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (groups.isEmpty()) {
                    Text(
                        "This playlist does not contain exact repeated tracks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 28.dp),
                    )
                } else {
                    Text(
                        if (canRemove) {
                            "Choose the individual occurrences you want to remove. Nothing changes until you confirm."
                        } else {
                            "Repeated tracks are listed below. This playlist cannot be edited from this account."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f).heightIn(max = 500.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(groups, key = { it.videoId }) { group ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    group.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    "${group.artist} · ${group.entries.size} occurrences",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                group.entries.forEachIndexed { occurrence, entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = entry.entryId != null && entry.entryId in selectedEntryIds,
                                            onCheckedChange = { checked ->
                                                entry.entryId?.let { id ->
                                                    selectedEntryIds = if (checked) selectedEntryIds + id else selectedEntryIds - id
                                                }
                                            },
                                            enabled = canRemove && entry.entryId != null,
                                        )
                                        Text(
                                            "Track #${entry.position}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            when {
                                                entry.entryId == null -> "Cannot identify safely"
                                                occurrence == 0 -> "First occurrence"
                                                else -> "Repeated occurrence"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (canRemove && removableOccurrences < groups.sumOf { it.entries.size }) {
                        Text(
                            "Some entries do not have a unique removal ID and are locked.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "${selectedSongs.size} selected for removal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    if (groups.isNotEmpty() && canRemove) {
                        TextButton(
                            enabled = selectedSongs.isNotEmpty(),
                            onClick = { onRemove(selectedSongs) },
                        ) {
                            Text("Remove selected")
                        }
                    }
                }
            }
        }
    }
}
