package com.music.bitchord.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

@Serializable
internal enum class DesktopPlaylistHistoryAction {
    RENAME,
    REORDER,
}

@Serializable
internal data class DesktopPlaylistHistoryEntry(
    val id: String,
    val playlistId: String,
    val playlistTitle: String,
    val action: DesktopPlaylistHistoryAction,
    val createdAtEpochMs: Long,
    val beforeTitle: String? = null,
    val afterTitle: String? = null,
    val beforeOrder: List<String> = emptyList(),
    val afterOrder: List<String> = emptyList(),
    val undoneAtEpochMs: Long? = null,
)

internal fun canUndoPlaylistHistoryOrder(
    currentOrder: List<String>,
    expectedAfterOrder: List<String>,
): Boolean = currentOrder.isNotEmpty() &&
    currentOrder.size == currentOrder.distinct().size &&
    currentOrder == expectedAfterOrder

/** Local, bounded history for changes made by this desktop fork. */
internal class DesktopPlaylistHistoryStore(private val file: Path) {
    private val lock = Any()
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun entries(playlistId: String): List<DesktopPlaylistHistoryEntry> = synchronized(lock) {
        runCatching {
            readAll().filter { it.playlistId == playlistId }
                .sortedByDescending(DesktopPlaylistHistoryEntry::createdAtEpochMs)
        }.onFailure {
            DesktopTrackLog.log("playlist history could not be read: ${it.message}")
        }.getOrDefault(emptyList())
    }

    fun recordRename(
        playlistId: String,
        playlistTitle: String,
        beforeTitle: String,
        afterTitle: String,
    ): Result<Unit> {
        if (beforeTitle == afterTitle) return Result.success(Unit)
        if (playlistId.isBlank() || beforeTitle.isBlank() || afterTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("A playlist rename history entry is incomplete."))
        }
        return append(
            DesktopPlaylistHistoryEntry(
                id = UUID.randomUUID().toString(),
                playlistId = playlistId,
                playlistTitle = playlistTitle,
                action = DesktopPlaylistHistoryAction.RENAME,
                createdAtEpochMs = System.currentTimeMillis(),
                beforeTitle = beforeTitle,
                afterTitle = afterTitle,
            ),
        )
    }

    fun recordReorder(
        playlistId: String,
        playlistTitle: String,
        beforeOrder: List<String>,
        afterOrder: List<String>,
    ): Result<Unit> {
        if (beforeOrder == afterOrder) return Result.success(Unit)
        val valid = playlistId.isNotBlank() &&
            beforeOrder.isNotEmpty() &&
            beforeOrder.all(String::isNotBlank) &&
            beforeOrder.size == beforeOrder.distinct().size &&
            afterOrder.size == beforeOrder.size &&
            afterOrder.all(String::isNotBlank) &&
            afterOrder.size == afterOrder.distinct().size &&
            beforeOrder.toSet() == afterOrder.toSet()
        if (!valid) {
            return Result.failure(IllegalArgumentException("The playlist order does not contain the same unique entry IDs."))
        }
        return append(
            DesktopPlaylistHistoryEntry(
                id = UUID.randomUUID().toString(),
                playlistId = playlistId,
                playlistTitle = playlistTitle,
                action = DesktopPlaylistHistoryAction.REORDER,
                createdAtEpochMs = System.currentTimeMillis(),
                beforeOrder = beforeOrder.toList(),
                afterOrder = afterOrder.toList(),
            ),
        )
    }

    fun remove(playlistId: String, entryId: String): Result<Unit> = update { current ->
        val next = current.filterNot { it.playlistId == playlistId && it.id == entryId }
        check(next.size != current.size) { "That history entry no longer exists." }
        next
    }

    fun markUndone(playlistId: String, entryId: String): Result<Unit> = update { current ->
        var found = false
        current.map { entry ->
            if (entry.playlistId == playlistId && entry.id == entryId) {
                found = true
                entry.copy(undoneAtEpochMs = System.currentTimeMillis())
            } else entry
        }.also { check(found) { "That history entry no longer exists." } }
    }

    private fun append(entry: DesktopPlaylistHistoryEntry): Result<Unit> = update { current ->
        (current + entry)
            .groupBy(DesktopPlaylistHistoryEntry::playlistId)
            .values
            .flatMap { records ->
                records.sortedBy(DesktopPlaylistHistoryEntry::createdAtEpochMs).takeLast(MAX_PER_PLAYLIST)
            }
            .sortedBy(DesktopPlaylistHistoryEntry::createdAtEpochMs)
            .takeLast(MAX_TOTAL)
    }

    private inline fun update(
        transform: (List<DesktopPlaylistHistoryEntry>) -> List<DesktopPlaylistHistoryEntry>,
    ): Result<Unit> = runCatching {
        synchronized(lock) {
            writeAll(transform(readAll()))
        }
    }

    private fun readAll(): List<DesktopPlaylistHistoryEntry> {
        if (!Files.exists(file)) return emptyList()
        val raw = Files.readString(file)
        if (raw.isBlank()) return emptyList()
        return json.decodeFromString(raw)
    }

    private fun writeAll(entries: List<DesktopPlaylistHistoryEntry>) {
        val target = file.toAbsolutePath()
        val parent = target.parent ?: error("The playlist history folder is unavailable.")
        Files.createDirectories(parent)
        val temporary = parent.resolve("${target.fileName}.tmp")
        Files.writeString(temporary, json.encodeToString(entries))
        try {
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private companion object {
        const val MAX_PER_PLAYLIST = 25
        const val MAX_TOTAL = 500
    }
}

internal object DesktopPlaylistHistory {
    private val store by lazy {
        DesktopPlaylistHistoryStore(DesktopAppIdentity.stateDirectory().resolve("playlist-history.json"))
    }

    fun entries(playlistId: String) = store.entries(playlistId)

    fun recordRename(playlistId: String, playlistTitle: String, beforeTitle: String, afterTitle: String) =
        store.recordRename(playlistId, playlistTitle, beforeTitle, afterTitle)

    fun recordReorder(
        playlistId: String,
        playlistTitle: String,
        beforeOrder: List<String>,
        afterOrder: List<String>,
    ) = store.recordReorder(playlistId, playlistTitle, beforeOrder, afterOrder)

    fun remove(playlistId: String, entryId: String) = store.remove(playlistId, entryId)

    fun markUndone(playlistId: String, entryId: String) = store.markUndone(playlistId, entryId)
}

@Composable
internal fun DesktopPlaylistHistoryDialog(
    playlistTitle: String,
    entries: List<DesktopPlaylistHistoryEntry>,
    busyEntryId: String?,
    error: String?,
    onUndo: (DesktopPlaylistHistoryEntry) -> Unit,
    onDelete: (DesktopPlaylistHistoryEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 480.dp, max = 720.dp).heightIn(max = 780.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Playlist history", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    playlistTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
                if (error != null) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (entries.isEmpty()) {
                    Text(
                        "Changes made in BitChord will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(entries, key = DesktopPlaylistHistoryEntry::id) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        when (entry.action) {
                                            DesktopPlaylistHistoryAction.RENAME -> "Playlist renamed"
                                            DesktopPlaylistHistoryAction.REORDER -> "Track order changed"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        when (entry.action) {
                                            DesktopPlaylistHistoryAction.RENAME ->
                                                "“${entry.beforeTitle.orEmpty()}” → “${entry.afterTitle.orEmpty()}”"
                                            DesktopPlaylistHistoryAction.REORDER -> "${entry.afterOrder.size} tracks reordered"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        formatPlaylistHistoryDate(entry.createdAtEpochMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (entry.undoneAtEpochMs != null) {
                                        Text("Restored", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (entry.undoneAtEpochMs == null) {
                                    TextButton(enabled = busyEntryId == null, onClick = { onUndo(entry) }) {
                                        Text(if (busyEntryId == entry.id) "Restoring…" else "Undo")
                                    }
                                }
                                TextButton(enabled = busyEntryId == null, onClick = { onDelete(entry) }) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}

private fun formatPlaylistHistoryDate(epochMs: Long): String = runCatching {
    DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm", Locale.getDefault())
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(epochMs))
}.getOrDefault("")
