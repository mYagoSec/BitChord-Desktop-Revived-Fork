package com.music.bitchord.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class DesktopPlaylistReplacementPlan(
    val oldEntryId: String,
    val oldVideoId: String,
    val replacementEntryId: String,
    val replacementVideoId: String,
    val orderWithBothEntries: List<String>,
    val finalOrder: List<String>,
    val oldTrack: DesktopPlaylistHistoryTrack,
    val replacementTrack: DesktopPlaylistHistoryTrack,
)

internal fun planUnavailableTrackReplacement(
    beforeRows: List<Song>,
    afterAddRows: List<Song>,
    unavailableTrack: Song,
    replacement: Song,
    addedEntryId: String,
): DesktopPlaylistReplacementPlan? {
    if (unavailableTrack.isAvailable || !replacement.isAvailable ||
        replacement.isVideo || unavailableTrack.videoId == replacement.videoId ||
        addedEntryId.isBlank()
    ) return null

    val oldEntryId = unavailableTrack.setVideoId?.takeIf(String::isNotBlank) ?: return null
    val beforeIds = beforeRows.map { it.setVideoId?.takeIf(String::isNotBlank) ?: return null }
    val afterIds = afterAddRows.map { it.setVideoId?.takeIf(String::isNotBlank) ?: return null }
    if (beforeIds.isEmpty() || beforeIds.size != beforeIds.distinct().size ||
        afterIds.size != afterIds.distinct().size ||
        oldEntryId !in beforeIds
    ) return null

    val oldPositions = beforeRows.indices.filter { index ->
        beforeRows[index].setVideoId == oldEntryId &&
            beforeRows[index].videoId == unavailableTrack.videoId &&
            !beforeRows[index].isAvailable
    }
    if (oldPositions.size != 1) return null
    val oldIndex = oldPositions.single()

    val addedRows = afterAddRows.filterNot { it.setVideoId in beforeIds.toSet() }
    if (addedRows.size != 1) return null
    val added = addedRows.single()
    if (added.setVideoId != addedEntryId || added.videoId != replacement.videoId || !added.isAvailable) return null
    if (afterIds.filterNot { it == addedEntryId } != beforeIds) return null

    val orderWithBoth = beforeIds.toMutableList().apply { add(oldIndex, addedEntryId) }
    val finalOrder = beforeIds.map { id -> if (id == oldEntryId) addedEntryId else id }
    if (orderWithBoth.filterNot { it == oldEntryId } != finalOrder) return null

    val old = beforeRows[oldIndex]
    return DesktopPlaylistReplacementPlan(
        oldEntryId = oldEntryId,
        oldVideoId = old.videoId,
        replacementEntryId = addedEntryId,
        replacementVideoId = added.videoId,
        orderWithBothEntries = orderWithBoth,
        finalOrder = finalOrder,
        oldTrack = DesktopPlaylistHistoryTrack(oldEntryId, old.videoId, old.title, old.artist),
        replacementTrack = DesktopPlaylistHistoryTrack(addedEntryId, added.videoId, added.title, added.artist),
    )
}

internal enum class DesktopPlaylistReplacementUndoPhase {
    ADD_ORIGINAL,
    REORDER_BOTH,
    REMOVE_REPLACEMENT,
    ALREADY_RESTORED,
}

internal data class DesktopPlaylistReplacementUndoPlan(
    val phase: DesktopPlaylistReplacementUndoPhase,
    val replacementEntryId: String,
    val replacementVideoId: String,
    val restoredOriginalEntryId: String? = null,
    val orderWithBothEntries: List<String> = emptyList(),
)

internal fun planUnavailableTrackReplacementUndo(
    entry: DesktopPlaylistHistoryEntry,
    currentRows: List<Song>,
): DesktopPlaylistReplacementUndoPlan? {
    if (entry.action != DesktopPlaylistHistoryAction.REPLACE) return null
    val old = entry.tracks.singleOrNull() ?: return null
    val replacement = entry.replacementTrack ?: return null
    val before = entry.beforeOrder
    val after = entry.afterOrder
    val oldIndex = before.indexOf(old.entryId)
    if (oldIndex < 0 || before.isEmpty() || before.size != before.distinct().size ||
        after.size != before.size || after.size != after.distinct().size ||
        after != before.map { id -> if (id == old.entryId) replacement.entryId else id } ||
        old.videoId.isBlank() || replacement.videoId.isBlank() ||
        replacement.entryId !in after || old.entryId in after
    ) return null

    val currentIds = currentRows.map { it.setVideoId?.takeIf(String::isNotBlank) ?: return null }
    if (currentIds.size != currentIds.distinct().size) return null
    val afterSet = after.toSet()

    if (currentIds == after &&
        currentRows.getOrNull(oldIndex)?.setVideoId == replacement.entryId &&
        currentRows.getOrNull(oldIndex)?.videoId == replacement.videoId
    ) {
        return DesktopPlaylistReplacementUndoPlan(
            phase = DesktopPlaylistReplacementUndoPhase.ADD_ORIGINAL,
            replacementEntryId = replacement.entryId,
            replacementVideoId = replacement.videoId,
        )
    }

    val extras = currentRows.filterNot { it.setVideoId in afterSet }
    if (extras.size == 1 && extras.single().videoId == old.videoId &&
        currentIds.filter { it in afterSet } == after
    ) {
        val restoredId = extras.single().setVideoId?.takeIf(String::isNotBlank) ?: return null
        val bothOrder = after.toMutableList().apply { add(oldIndex, restoredId) }
        val replacementAtOriginalPosition =
            currentRows.getOrNull(oldIndex)?.setVideoId == replacement.entryId &&
                currentRows.getOrNull(oldIndex)?.videoId == replacement.videoId
        if (currentIds == after + restoredId && replacementAtOriginalPosition) {
            return DesktopPlaylistReplacementUndoPlan(
                phase = DesktopPlaylistReplacementUndoPhase.REORDER_BOTH,
                replacementEntryId = replacement.entryId,
                replacementVideoId = replacement.videoId,
                restoredOriginalEntryId = restoredId,
                orderWithBothEntries = bothOrder,
            )
        }
        val originalAtPosition =
            currentRows.getOrNull(oldIndex)?.setVideoId == restoredId &&
                currentRows.getOrNull(oldIndex)?.videoId == old.videoId
        val replacementImmediatelyAfter =
            currentRows.getOrNull(oldIndex + 1)?.setVideoId == replacement.entryId &&
                currentRows.getOrNull(oldIndex + 1)?.videoId == replacement.videoId
        if (currentIds == bothOrder && originalAtPosition && replacementImmediatelyAfter) {
            return DesktopPlaylistReplacementUndoPlan(
                phase = DesktopPlaylistReplacementUndoPhase.REMOVE_REPLACEMENT,
                replacementEntryId = replacement.entryId,
                replacementVideoId = replacement.videoId,
                restoredOriginalEntryId = restoredId,
                orderWithBothEntries = bothOrder,
            )
        }
    }

    val expectedRestoredOrder = before.mapIndexed { index, id ->
        if (index == oldIndex) currentIds.getOrNull(index).orEmpty() else id
    }
    if (currentIds.size == before.size &&
        currentRows.getOrNull(oldIndex)?.videoId == old.videoId &&
        currentIds.filterIndexed { index, _ -> index != oldIndex } ==
            before.filterIndexed { index, _ -> index != oldIndex }
    ) {
        return DesktopPlaylistReplacementUndoPlan(
            phase = DesktopPlaylistReplacementUndoPhase.ALREADY_RESTORED,
            replacementEntryId = replacement.entryId,
            replacementVideoId = replacement.videoId,
            restoredOriginalEntryId = expectedRestoredOrder[oldIndex],
        )
    }
    return null
}

@Composable
internal fun DesktopUnavailableTrackReplacementDialog(
    unavailableTrack: Song,
    onDismissRequest: () -> Unit,
    onReplace: suspend (Song) -> Result<Unit>,
) {
    val scope = rememberCoroutineScope()
    val initialQuery = remember(unavailableTrack.videoId, unavailableTrack.title, unavailableTrack.artist) {
        DesktopTrackMatcher.queries(unavailableTrack).firstOrNull()
            ?: listOf(unavailableTrack.title, unavailableTrack.artist).filter(String::isNotBlank).joinToString(" ")
    }
    var query by remember(unavailableTrack.videoId) { mutableStateOf(initialQuery) }
    var searchRevision by remember(unavailableTrack.videoId) { mutableStateOf(0) }
    var candidates by remember(unavailableTrack.videoId) { mutableStateOf<List<Song>>(emptyList()) }
    var selectedCandidate by remember(unavailableTrack.videoId) { mutableStateOf<Song?>(null) }
    var searching by remember(unavailableTrack.videoId) { mutableStateOf(false) }
    var replacing by remember(unavailableTrack.videoId) { mutableStateOf(false) }
    var error by remember(unavailableTrack.videoId) { mutableStateOf<String?>(null) }

    LaunchedEffect(unavailableTrack.videoId, searchRevision) {
        val requested = query.trim()
        if (requested.isBlank()) {
            candidates = emptyList()
            error = "Enter a title or artist to search for a replacement."
            return@LaunchedEffect
        }
        searching = true
        error = null
        selectedCandidate = null
        try {
            DesktopSearchClient.search(requested, SearchFilter.SONGS).fold(
                onSuccess = { rows ->
                    val matchingRows = rows.mapNotNull { result ->
                        when (result) {
                            is SearchResult.TopTrack -> result.song
                            is SearchResult.Track -> result.song
                            is SearchResult.Browse -> null
                        }
                    }.filter { song ->
                        song.isAvailable &&
                            !song.isVideo &&
                            song.videoId != unavailableTrack.videoId &&
                            DesktopSearchClient.isVideoId(song.videoId)
                    }.distinctBy(Song::videoId)
                    candidates = DesktopTrackMatcher.ranked(matchingRows, unavailableTrack).take(10)
                    if (candidates.isEmpty()) error = "No confident match was found. Try a different search."
                },
                onFailure = { failure ->
                    candidates = emptyList()
                    error = failure.message ?: "Could not search for a replacement."
                },
            )
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            candidates = emptyList()
            error = failure.message ?: "Could not search for a replacement."
        } finally {
            searching = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!replacing) onDismissRequest() },
        title = { Text("Find a replacement") },
        text = {
            Column(
                Modifier.width(560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Unavailable: " + unavailableTrack.title + " — " + unavailableTrack.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("Search song and artist") },
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        enabled = !searching && !replacing && query.isNotBlank(),
                        onClick = { searchRevision++ },
                    ) {
                        Text("Search")
                    }
                }
                if (searching) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.width(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Looking for matching recordings…")
                    }
                } else if (candidates.isEmpty()) {
                    Text(
                        error ?: "No matching replacements were found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 290.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(candidates, key = Song::videoId) { candidate ->
                            val selected = selectedCandidate?.videoId == candidate.videoId
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
                                    )
                                    .clickable(enabled = !replacing) { selectedCandidate = candidate }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        candidate.title,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        listOfNotNull(
                                            candidate.artist.takeIf(String::isNotBlank),
                                            candidate.durationText,
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (selected) Text("Selected", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                if (error != null && candidates.isNotEmpty()) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "The replacement takes the unavailable track’s place. Nothing changes until you confirm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = selectedCandidate != null && !searching && !replacing,
                onClick = {
                    val chosen = selectedCandidate ?: return@TextButton
                    scope.launch {
                        replacing = true
                        error = null
                        val result = onReplace(chosen)
                        result.fold(
                            onSuccess = { onDismissRequest() },
                            onFailure = { failure ->
                                error = failure.message ?: "Could not replace this track."
                                replacing = false
                            },
                        )
                    }
                },
            ) {
                Text(if (replacing) "Replacing…" else "Replace at same position")
            }
        },
        dismissButton = {
            TextButton(enabled = !replacing, onClick = onDismissRequest) { Text("Cancel") }
        },
    )
}
