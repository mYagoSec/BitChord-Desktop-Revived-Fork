package com.music.bitchord.desktop

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.composed
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferAction
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.DragAndDropTransferable
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.semantics.onClick as semanticsOnClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.music.bitchord.data.model.Song
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.util.UUID

/**
 * Same-process payload registry: the native transfer carries only an opaque token,
 * while the complete Song objects stay in memory. This preserves source-specific
 * metadata (Spotify/local paths, artwork, playlist-entry ids) without serializing
 * implementation details into the OS clipboard.
 */
internal object DesktopSongDragRegistry {
    private const val PREFIX = "BITCHORD_CUSTOM_SONGS:"
    private const val MAX_PENDING = 128
    private val lock = Any()
    private val pending = LinkedHashMap<String, DesktopSongDragPayload>()
    var isDragging by mutableStateOf(false)
        private set

    fun setDragInProgress(active: Boolean) {
        isDragging = active
    }

    fun register(songs: List<Song>, source: DesktopPlaylistDragSource? = null): String {
        val token = UUID.randomUUID().toString()
        val safeSource = source?.takeIf { it.entries.map(DesktopPlaylistDragEntry::song) == songs }
        synchronized(lock) {
            pending[token] = DesktopSongDragPayload(songs.toList(), safeSource)
            while (pending.size > MAX_PENDING) {
                pending.remove(pending.keys.first())
            }
        }
        return PREFIX + token
    }

    fun accepts(transferable: Transferable): Boolean {
        val token = tokenFrom(transferable) ?: return false
        return synchronized(lock) { token in pending }
    }

    fun take(transferable: Transferable): DesktopSongDragPayload? {
        val token = tokenFrom(transferable) ?: return null
        return synchronized(lock) { pending.remove(token) }
    }

    fun discard(payload: String) {
        val token = payload.removePrefix(PREFIX).takeIf { payload.startsWith(PREFIX) } ?: return
        synchronized(lock) { pending.remove(token) }
    }

    private fun tokenFrom(transferable: Transferable): String? = runCatching {
        if (!transferable.isDataFlavorSupported(DataFlavor.stringFlavor)) return null
        val payload = transferable.getTransferData(DataFlavor.stringFlavor) as? String ?: return null
        if (!payload.startsWith(PREFIX)) return null
        payload.removePrefix(PREFIX).takeIf(String::isNotBlank)
    }.getOrNull()
}

@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.desktopSongDragSource(
    songs: List<Song>,
    source: DesktopPlaylistDragSource? = null,
): Modifier = composed {
    val currentSongs by rememberUpdatedState(songs)
    val currentSource by rememberUpdatedState(source)
    this.dragAndDropSource { offset ->
        DesktopSongDragRegistry.setDragInProgress(true)
        val payload = DesktopSongDragRegistry.register(currentSongs, currentSource)
        DragAndDropTransferData(
            transferable = DragAndDropTransferable(StringSelection(payload)),
            supportedActions = if (currentSource != null) {
                listOf(DragAndDropTransferAction.Move, DragAndDropTransferAction.Copy)
            } else {
                listOf(DragAndDropTransferAction.Copy)
            },
            dragDecorationOffset = offset,
            onTransferCompleted = {
                DesktopSongDragRegistry.discard(payload)
                DesktopSongDragRegistry.setDragInProgress(false)
            },
        )
    }
}

/** A playlist sidebar row accepts only BitChord's own in-process song payload. */
@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.desktopSongDropTarget(
    onDrop: (DesktopSongDragPayload) -> Unit,
    onHoverChanged: (Boolean) -> Unit,
    onDragActiveChanged: (Boolean) -> Unit = {},
): Modifier = composed {
    val currentOnDrop by rememberUpdatedState(onDrop)
    val currentOnHoverChanged by rememberUpdatedState(onHoverChanged)
    val currentOnDragActiveChanged by rememberUpdatedState(onDragActiveChanged)
    val target = remember {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                currentOnDragActiveChanged(true)
            }

            override fun onEntered(event: DragAndDropEvent) {
                currentOnHoverChanged(true)
            }

            override fun onExited(event: DragAndDropEvent) {
                currentOnHoverChanged(false)
            }

            override fun onEnded(event: DragAndDropEvent) {
                currentOnHoverChanged(false)
                currentOnDragActiveChanged(false)
                DesktopSongDragRegistry.setDragInProgress(false)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                currentOnHoverChanged(false)
                DesktopSongDragRegistry.setDragInProgress(false)
                val payload = DesktopSongDragRegistry.take(event.awtTransferable) ?: return false
                if (payload.songs.isEmpty()) return false
                currentOnDrop(payload)
                return true
            }
        }
    }
    this.dragAndDropTarget(
        shouldStartDragAndDrop = { event -> DesktopSongDragRegistry.accepts(event.awtTransferable) },
        target = target,
    )
}


 
/** Auto-scroll edge target for the sidebar playlist list during a song drag. */
@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.desktopSongDragScrollEdgeTarget(
    direction: Int,
    onDirectionChanged: (Int) -> Unit,
): Modifier = composed {
    val currentDirectionChanged by rememberUpdatedState(onDirectionChanged)
    val target = remember(direction) {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                currentDirectionChanged(direction)
            }

            override fun onExited(event: DragAndDropEvent) {
                currentDirectionChanged(0)
            }

            override fun onEnded(event: DragAndDropEvent) {
                currentDirectionChanged(0)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                currentDirectionChanged(0)
                return false
            }
        }
    }
    this.dragAndDropTarget(
        shouldStartDragAndDrop = { event -> DesktopSongDragRegistry.accepts(event.awtTransferable) },
        target = target,
    )
}

/** Row clicks select with Ctrl/Shift and play normally without modifiers. */

internal fun Modifier.desktopSongSelectionClick(
    onPlay: () -> Unit,
    onSelect: (control: Boolean, shift: Boolean) -> Unit,
): Modifier = this
    .semantics {
        semanticsOnClick(label = "Play song") {
            onPlay()
            true
        }
    }
    .pointerInput(onSelect) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() } ?: continue
                val keyboard = event.keyboardModifiers
                val control = keyboard.isCtrlPressed
                val shift = keyboard.isShiftPressed
                if (!control && !shift) continue

                // Leave the down event untouched so ordinary drag-and-drop remains available.
                val start = down.position
                while (true) {
                    val update = awaitPointerEvent(PointerEventPass.Initial)
                    val change = update.changes.firstOrNull { it.id == down.id } ?: continue
                    if (!change.pressed) {
                        if ((change.position - start).getDistance() <= viewConfiguration.touchSlop) {
                            change.consume()
                            onSelect(control, shift)
                        }
                        break
                    }
                    if ((change.position - start).getDistance() > viewConfiguration.touchSlop) break
                }
            }
        }
    }
    .clickable(onClick = onPlay)


/** Playlist-card variant: paints a restrained highlight while a song payload is hovering. */
internal fun Modifier.desktopPlaylistCardDropTarget(
    onDrop: (DesktopSongDragPayload) -> Unit,
): Modifier = composed {
    var hovered by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val accent = DesktopTheme.palette.navAccent
    this
        .desktopSongDropTarget(
            onDrop = onDrop,
            onHoverChanged = { hovered = it },
        )
        .background(
            if (hovered) accent.copy(alpha = 0.12f) else Color.Transparent,
            shape,
        )
        .border(
            width = if (hovered) 1.dp else 0.dp,
            color = if (hovered) accent else Color.Transparent,
            shape = shape,
        )
}
