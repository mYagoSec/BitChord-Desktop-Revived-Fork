package com.music.bitchord.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun DesktopPlaylistJsonImportDialog(
    backup: DesktopPlaylistExport.ImportedPlaylist,
    signedIn: Boolean,
    busy: Boolean,
    progress: String?,
    error: String?,
    onRestoreLocal: () -> Unit,
    onRestoreAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    val remoteSongs = remember(backup.songs) {
        backup.songs.filter { song ->
            song.isAvailable && DesktopSearchClient.isVideoId(song.videoId)
        }
    }
    val omittedCount = backup.songs.size - remoteSongs.size

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Restore playlist backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    backup.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "\${backup.songs.size} tracks in this backup. The original backup stays unchanged.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "On device",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "Restores all entries and metadata locally, including unavailable tracks and local-file references.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "YouTube Music · Private playlist",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "\${remoteSongs.size} tracks can be recreated remotely; $omittedCount will be skipped because they are local or unavailable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "A new private playlist will be created. The import keeps repeated songs and restores the backup's order.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!signedIn) {
                    Text(
                        "Sign in to YouTube Music to restore to your account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (busy && !progress.isNullOrBlank()) {
                    Text(progress, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }
                if (!error.isNullOrBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    enabled = !busy,
                    onClick = onRestoreLocal,
                ) {
                    Text("On device")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = !busy && signedIn && remoteSongs.isNotEmpty(),
                    onClick = onRestoreAccount,
                ) {
                    Text("Create private playlist")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") }
        },
    )
}
