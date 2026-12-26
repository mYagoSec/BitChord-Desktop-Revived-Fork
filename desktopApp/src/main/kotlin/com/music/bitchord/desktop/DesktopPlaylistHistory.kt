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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    ADD,
    REMOVE,
    MOVE,
    REPLACE,
}

@Serializable
internal data class DesktopPlaylistHistoryTrack(
    val entryId: String,
    val videoId: String,
    val title: String = "",
    val artist: String = "",
)

@Serializable
internal enum class DesktopPlaylistHistoryEndpointKind {
    ACCOUNT,
    LOCAL,
}

@Serializable
internal data class DesktopPlaylistHistoryMove(
    val sourceKind: DesktopPlaylistHistoryEndpointKind,
    val sourcePlaylistId: String,
    val sourcePlaylistTitle: String,
    val destinationKind: DesktopPlaylistHistoryEndpointKind,
    val destinationPlaylistId: String,
    val destinationPlaylistTitle: String,
    val sourceBeforeOrder: List<String> = emptyList(),
    val sourceAfterOrder: List<String> = emptyList(),
    val sourceTracks: List<DesktopPlaylistHistoryTrack> = emptyList(),
    val sourceBeforeSnapshot: String? = null,
    val sourceAfterSnapshot: String? = null,
    val destinationBeforeOrder: List<String> = emptyList(),
    val destinationAfterOrder: List<String> = emptyList(),
    val destinationTracks: List<DesktopPlaylistHistoryTrack> = emptyList(),
    val destinationBeforeSnapshot: String? = null,
    val destinationAfterSnapshot: String? = null,
)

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
    val tracks: List<DesktopPlaylistHistoryTrack> = emptyList(),
    val move: DesktopPlaylistHistoryMove? = null,
    val replacementTrack: DesktopPlaylistHistoryTrack? = null,
    val undoneAtEpochMs: Long? = null,
)

internal const val PLAYLIST_UNDO_NOTICE_DURATION_MS = 8_000L

internal fun DesktopPlaylistHistoryEntry.undoNoticeMessage(): String {
    val playlist = playlistTitle.trim().takeIf(String::isNotBlank)?.let { " “$it”" }.orEmpty()
    fun trackCount(): String = if (tracks.size == 1) "1 track" else "${tracks.size} tracks"
    return when (action) {
        DesktopPlaylistHistoryAction.RENAME -> "Renamed$playlist"
        DesktopPlaylistHistoryAction.REORDER -> "Reordered ${afterOrder.size} tracks in$playlist"
        DesktopPlaylistHistoryAction.ADD -> "Added ${trackCount()} to$playlist"
        DesktopPlaylistHistoryAction.REMOVE -> "Removed ${trackCount()} from$playlist"
        DesktopPlaylistHistoryAction.MOVE -> {
            val move = move ?: return "Moved ${trackCount()}"
            "Moved ${tracks.size} ${if (tracks.size == 1) "track" else "tracks"} from “${move.sourcePlaylistTitle}” to “${move.destinationPlaylistTitle}”"
        }
        DesktopPlaylistHistoryAction.REPLACE -> {
            val before = tracks.singleOrNull()
            val after = replacementTrack
            if (before == null || after == null) {
                "Replaced " + trackCount() + " in" + playlist
            } else {
                "Replaced “" + before.title + "” with “" + after.title + "” in" + playlist
            }
        }
    }
}

internal fun canUndoPlaylistHistoryOrder(
    currentOrder: List<String>,
    expectedAfterOrder: List<String>,
): Boolean = currentOrder.isNotEmpty() &&
    currentOrder.size == currentOrder.distinct().size &&
    currentOrder == expectedAfterOrder

/**
 * Builds the original order after a removal has been re-added. YouTube mints new
 * set-video IDs, so each restored occurrence is paired by video ID and mapped
 * back into its old slot. Repeated songs remain separate entries.
 */
internal fun restoredOrderAfterReadding(
    entry: DesktopPlaylistHistoryEntry,
    currentEntries: List<DesktopPlaylistHistoryTrack>,
): List<String>? {
    if (entry.action != DesktopPlaylistHistoryAction.REMOVE || entry.tracks.isEmpty()) return null
    val currentIds = currentEntries.map(DesktopPlaylistHistoryTrack::entryId)
    if (currentIds.any(String::isBlank) || currentIds.size != currentIds.distinct().size) return null

    val retainedIds = entry.afterOrder.toSet()
    if (currentEntries.filter { it.entryId in retainedIds }.map { it.entryId } != entry.afterOrder) return null
    val newlyAdded = currentEntries.filterNot { it.entryId in retainedIds }
    if (newlyAdded.size != entry.tracks.size) return null

    val candidates = newlyAdded.groupBy(DesktopPlaylistHistoryTrack::videoId)
        .mapValues { (_, values) -> values.map(DesktopPlaylistHistoryTrack::entryId).toMutableList() }
    val replacements = HashMap<String, String>()
    for (removed in entry.tracks) {
        val next = candidates[removed.videoId]?.removeFirstOrNull() ?: return null
        replacements[removed.entryId] = next
    }
    if (candidates.values.any { it.isNotEmpty() }) return null

    val restored = entry.beforeOrder.map { oldId -> replacements[oldId] ?: oldId }
    return restored.takeIf { it.size == currentIds.size && it.size == it.distinct().size && it.toSet() == currentIds.toSet() }
}

/** Local, bounded history for changes made by this desktop fork. */
internal class DesktopPlaylistHistoryStore(private val file: Path) {
    private val lock = Any()
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun entries(playlistId: String): List<DesktopPlaylistHistoryEntry> = synchronized(lock) {
        runCatching {
            readAll().filter { entry ->
                entry.playlistId == playlistId ||
                    entry.move?.sourcePlaylistId == playlistId ||
                    entry.move?.destinationPlaylistId == playlistId
            }.sortedByDescending(DesktopPlaylistHistoryEntry::createdAtEpochMs)
        }.onFailure {
            DesktopTrackLog.log("playlist history could not be read: ${it.message}")
        }.getOrDefault(emptyList())
    }

    fun recordRename(
        playlistId: String,
        playlistTitle: String,
        beforeTitle: String,
        afterTitle: String,
    ): Result<DesktopPlaylistHistoryEntry?> {
        if (beforeTitle == afterTitle) return Result.success(null)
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
    ): Result<DesktopPlaylistHistoryEntry?> {
        if (beforeOrder == afterOrder) return Result.success(null)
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

    fun recordAdded(
        playlistId: String,
        playlistTitle: String,
        tracks: List<DesktopPlaylistHistoryTrack>,
        beforeOrder: List<String>,
        afterOrder: List<String>,
    ): Result<DesktopPlaylistHistoryEntry?> {
        if (playlistId.isBlank() || !validTrackSnapshots(tracks) ||
            !validOrder(beforeOrder, allowEmpty = true) || !validOrder(afterOrder)
        ) {
            return Result.failure(IllegalArgumentException("The added playlist entries could not be identified safely."))
        }
        val addedIds = tracks.mapTo(HashSet()) { it.entryId }
        if (addedIds.any { it in beforeOrder.toSet() } ||
            afterOrder.toSet() != beforeOrder.toSet() + addedIds ||
            afterOrder.filterNot { it in addedIds } != beforeOrder
        ) {
            return Result.failure(IllegalArgumentException("The playlist changed while the added entries were being recorded."))
        }
        return append(
            DesktopPlaylistHistoryEntry(
                id = UUID.randomUUID().toString(),
                playlistId = playlistId,
                playlistTitle = playlistTitle,
                action = DesktopPlaylistHistoryAction.ADD,
                createdAtEpochMs = System.currentTimeMillis(),
                beforeOrder = beforeOrder.toList(),
                afterOrder = afterOrder.toList(),
                tracks = tracks.toList(),
            ),
        )
    }

    fun recordRemoved(
        playlistId: String,
        playlistTitle: String,
        tracks: List<DesktopPlaylistHistoryTrack>,
        beforeOrder: List<String>,
        afterOrder: List<String>,
    ): Result<DesktopPlaylistHistoryEntry?> {
        if (playlistId.isBlank() || !validTrackSnapshots(tracks) ||
            !validOrder(beforeOrder) || !validOrder(afterOrder, allowEmpty = true)
        ) {
            return Result.failure(IllegalArgumentException("The removed playlist entries could not be identified safely."))
        }
        val removedIds = tracks.mapTo(HashSet()) { it.entryId }
        if (!beforeOrder.containsAll(removedIds) ||
            afterOrder != beforeOrder.filterNot { it in removedIds }
        ) {
            return Result.failure(IllegalArgumentException("The playlist changed while the removed entries were being recorded."))
        }
        return append(
            DesktopPlaylistHistoryEntry(
                id = UUID.randomUUID().toString(),
                playlistId = playlistId,
                playlistTitle = playlistTitle,
                action = DesktopPlaylistHistoryAction.REMOVE,
                createdAtEpochMs = System.currentTimeMillis(),
                beforeOrder = beforeOrder.toList(),
                afterOrder = afterOrder.toList(),
                tracks = tracks.toList(),
            ),
        )
    }

    fun recordReplaced(
        playlistId: String,
        playlistTitle: String,
        beforeOrder: List<String>,
        afterOrder: List<String>,
        replacedTrack: DesktopPlaylistHistoryTrack,
        replacementTrack: DesktopPlaylistHistoryTrack,
    ): Result<DesktopPlaylistHistoryEntry?> {
        val valid = playlistId.isNotBlank() &&
            validOrder(beforeOrder) &&
            validOrder(afterOrder) &&
            beforeOrder.size == afterOrder.size &&
            replacedTrack.entryId.isNotBlank() &&
            replacedTrack.videoId.isNotBlank() &&
            replacementTrack.entryId.isNotBlank() &&
            replacementTrack.videoId.isNotBlank() &&
            replacedTrack.entryId in beforeOrder &&
            replacedTrack.entryId !in afterOrder &&
            replacementTrack.entryId !in beforeOrder &&
            afterOrder == beforeOrder.map { id ->
                if (id == replacedTrack.entryId) replacementTrack.entryId else id
            }
        if (!valid) {
            return Result.failure(IllegalArgumentException("The replacement history does not describe one confirmed playlist entry change."))
        }
        return append(
            DesktopPlaylistHistoryEntry(
                id = UUID.randomUUID().toString(),
                playlistId = playlistId,
                playlistTitle = playlistTitle,
                action = DesktopPlaylistHistoryAction.REPLACE,
                createdAtEpochMs = System.currentTimeMillis(),
                beforeOrder = beforeOrder.toList(),
                afterOrder = afterOrder.toList(),
                tracks = listOf(replacedTrack),
                replacementTrack = replacementTrack,
            ),
        )
    }

    fun recordMove(
        source: DesktopPlaylistHistoryMove,
        tracks: List<DesktopPlaylistHistoryTrack>,
    ): Result<DesktopPlaylistHistoryEntry?> {
        if (source.sourcePlaylistId.isBlank() || source.destinationPlaylistId.isBlank() ||
            source.sourcePlaylistId == source.destinationPlaylistId ||
            tracks.isEmpty() || tracks.any { it.videoId.isBlank() }
        ) {
            return Result.failure(IllegalArgumentException("The playlist move history is incomplete."))
        }
        val valid = when (source.sourceKind) {
            DesktopPlaylistHistoryEndpointKind.ACCOUNT ->
                validOrder(source.sourceBeforeOrder) &&
                    validOrder(source.sourceAfterOrder, allowEmpty = true) &&
                    validTrackSnapshots(source.sourceTracks) &&
                    source.sourceBeforeOrder.containsAll(source.sourceTracks.map { it.entryId }) &&
                    source.sourceAfterOrder == source.sourceBeforeOrder.filterNot { id ->
                        source.sourceTracks.any { it.entryId == id }
                    }
            DesktopPlaylistHistoryEndpointKind.LOCAL ->
                !source.sourceBeforeSnapshot.isNullOrBlank() &&
                    !source.sourceAfterSnapshot.isNullOrBlank()
        } && when (source.destinationKind) {
            DesktopPlaylistHistoryEndpointKind.ACCOUNT -> {
                val added = source.destinationTracks.map(DesktopPlaylistHistoryTrack::entryId)
                validOrder(source.destinationBeforeOrder, allowEmpty = true) &&
                    validOrder(source.destinationAfterOrder) &&
                    validTrackSnapshots(source.destinationTracks) &&
                    added.none { it in source.destinationBeforeOrder } &&
                    added.all { it in source.destinationAfterOrder } &&
                    source.destinationAfterOrder.toSet() == source.destinationBeforeOrder.toSet() + added.toSet() &&
                    source.destinationAfterOrder.filterNot { it in added.toSet() } == source.destinationBeforeOrder
            }
            DesktopPlaylistHistoryEndpointKind.LOCAL ->
                !source.destinationBeforeSnapshot.isNullOrBlank() &&
                    !source.destinationAfterSnapshot.isNullOrBlank()
        }
        if (!valid) {
            return Result.failure(IllegalArgumentException("The source or destination snapshot does not match the completed move."))
        }
        return append(
            DesktopPlaylistHistoryEntry(
                id = UUID.randomUUID().toString(),
                playlistId = source.sourcePlaylistId,
                playlistTitle = source.sourcePlaylistTitle,
                action = DesktopPlaylistHistoryAction.MOVE,
                createdAtEpochMs = System.currentTimeMillis(),
                tracks = tracks.toList(),
                move = source,
            ),
        )
    }

    private fun validOrder(order: List<String>, allowEmpty: Boolean = false): Boolean =
        (allowEmpty || order.isNotEmpty()) &&
            order.all(String::isNotBlank) &&
            order.size == order.distinct().size

    private fun validTrackSnapshots(tracks: List<DesktopPlaylistHistoryTrack>): Boolean =
        tracks.isNotEmpty() &&
            tracks.all { it.entryId.isNotBlank() && it.videoId.isNotBlank() } &&
            tracks.map { it.entryId }.distinct().size == tracks.size

    fun remove(playlistId: String, entryId: String): Result<Unit> = update { current ->
        val next = current.filterNot { entry ->
            entry.id == entryId && (
                entry.playlistId == playlistId ||
                    entry.move?.sourcePlaylistId == playlistId ||
                    entry.move?.destinationPlaylistId == playlistId
                )
        }
        check(next.size != current.size) { "That history entry no longer exists." }
        next
    }

    fun markUndone(playlistId: String, entryId: String): Result<Unit> = update { current ->
        var found = false
        current.map { entry ->
            if (entry.id == entryId && (
                    entry.playlistId == playlistId ||
                        entry.move?.sourcePlaylistId == playlistId ||
                        entry.move?.destinationPlaylistId == playlistId
                )
            ) {
                found = true
                entry.copy(undoneAtEpochMs = System.currentTimeMillis())
            } else entry
        }.also { check(found) { "That history entry no longer exists." } }
    }

    private fun append(entry: DesktopPlaylistHistoryEntry): Result<DesktopPlaylistHistoryEntry?> = runCatching {
        synchronized(lock) {
            val next = (readAll() + entry)
                .groupBy(DesktopPlaylistHistoryEntry::playlistId)
                .values
                .flatMap { records ->
                    records.sortedBy(DesktopPlaylistHistoryEntry::createdAtEpochMs).takeLast(MAX_PER_PLAYLIST)
                }
                .sortedBy(DesktopPlaylistHistoryEntry::createdAtEpochMs)
                .takeLast(MAX_TOTAL)
            writeAll(next)
            entry
        }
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
    private val _latestUndoNotice = MutableStateFlow<DesktopPlaylistHistoryEntry?>(null)
    val latestUndoNotice: StateFlow<DesktopPlaylistHistoryEntry?> = _latestUndoNotice.asStateFlow()

    private fun publish(result: Result<DesktopPlaylistHistoryEntry?>): Result<Unit> =
        result.map { entry -> if (entry != null) _latestUndoNotice.value = entry }

    fun dismissNotice(entryId: String) {
        if (_latestUndoNotice.value?.id == entryId) _latestUndoNotice.value = null
    }

    fun entries(playlistId: String) = store.entries(playlistId)

    fun recordRename(playlistId: String, playlistTitle: String, beforeTitle: String, afterTitle: String) =
        publish(store.recordRename(playlistId, playlistTitle, beforeTitle, afterTitle))

    fun recordReorder(
        playlistId: String,
        playlistTitle: String,
        beforeOrder: List<String>,
        afterOrder: List<String>,
    ) = publish(store.recordReorder(playlistId, playlistTitle, beforeOrder, afterOrder))

    fun recordAdded(
        playlistId: String,
        playlistTitle: String,
        tracks: List<DesktopPlaylistHistoryTrack>,
        beforeOrder: List<String>,
        afterOrder: List<String>,
    ) = publish(store.recordAdded(playlistId, playlistTitle, tracks, beforeOrder, afterOrder))

    fun recordRemoved(
        playlistId: String,
        playlistTitle: String,
        tracks: List<DesktopPlaylistHistoryTrack>,
        beforeOrder: List<String>,
        afterOrder: List<String>,
    ) = publish(store.recordRemoved(playlistId, playlistTitle, tracks, beforeOrder, afterOrder))

    fun recordReplaced(
        playlistId: String,
        playlistTitle: String,
        beforeOrder: List<String>,
        afterOrder: List<String>,
        replacedTrack: DesktopPlaylistHistoryTrack,
        replacementTrack: DesktopPlaylistHistoryTrack,
    ) = publish(
        store.recordReplaced(
            playlistId,
            playlistTitle,
            beforeOrder,
            afterOrder,
            replacedTrack,
            replacementTrack,
        ),
    )

    fun recordMove(
        move: DesktopPlaylistHistoryMove,
        tracks: List<DesktopPlaylistHistoryTrack>,
    ) = publish(store.recordMove(move, tracks))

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
                                            DesktopPlaylistHistoryAction.ADD -> "Tracks added"
                                            DesktopPlaylistHistoryAction.REMOVE -> "Tracks removed"
                                            DesktopPlaylistHistoryAction.MOVE -> "Tracks moved"
                                            DesktopPlaylistHistoryAction.REPLACE -> "Track replaced"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        when (entry.action) {
                                            DesktopPlaylistHistoryAction.RENAME ->
                                                "“${entry.beforeTitle.orEmpty()}” → “${entry.afterTitle.orEmpty()}”"
                                            DesktopPlaylistHistoryAction.REORDER -> "${entry.afterOrder.size} tracks reordered"
                                            DesktopPlaylistHistoryAction.ADD -> "Added ${entry.tracks.size} tracks"
                                            DesktopPlaylistHistoryAction.REMOVE -> "Removed ${entry.tracks.size} tracks"
                                            DesktopPlaylistHistoryAction.MOVE -> entry.move?.let { move ->
                                                "${move.sourcePlaylistTitle} → ${move.destinationPlaylistTitle}"
                                            } ?: "Moved ${entry.tracks.size} tracks"
                                            DesktopPlaylistHistoryAction.REPLACE ->
                                                "“" + entry.tracks.singleOrNull()?.title.orEmpty() +
                                                    "” → “" + entry.replacementTrack?.title.orEmpty() + "”"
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
