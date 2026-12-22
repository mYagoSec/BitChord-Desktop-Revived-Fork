package com.music.bitchord.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.composed
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropSourceModifierNode
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferable
import androidx.compose.ui.draganddrop.DragAndDropTransferAction
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.onClick as semanticsOnClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.Song
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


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

/** Native drag payloads may be registered only after the source has a real layout size. */
internal fun desktopDragSourceCanStart(size: IntSize): Boolean =
    size.width > 0 && size.height > 0

internal fun desktopSongDragDecorationOffset(
    offset: Offset,
    sourceSize: IntSize,
    decorationSize: Size,
): Offset {
    if (
        sourceSize.width <= 0 ||
        sourceSize.height <= 0 ||
        decorationSize.width <= 0f ||
        decorationSize.height <= 0f ||
        !decorationSize.width.isFinite() ||
        !decorationSize.height.isFinite() ||
        !offset.x.isFinite() ||
        !offset.y.isFinite()
    ) {
        return Offset.Zero
    }

    return Offset(
        (offset.x / sourceSize.width.toFloat()).coerceIn(0f, 1f) * decorationSize.width,
        (offset.y / sourceSize.height.toFloat()).coerceIn(0f, 1f) * decorationSize.height,
    )
}

/**
 * A song row/handle remains the small interactive drag target, but its OS drag shadow is a
 * proper song card. This avoids turning the entire row into a draggable hit target just to get
 * enough pixels for artwork, title and artist.
 */
@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.desktopSongDragSource(
    songs: List<Song>,
    source: DesktopPlaylistDragSource? = null,
): Modifier = composed {
    val currentSongs by rememberUpdatedState(songs)
    val currentSource by rememberUpdatedState(source)
    val previewSong = songs.firstOrNull()
    var previewArtwork by remember(previewSong?.thumbnailUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(previewSong?.thumbnailUrl) {
        previewArtwork = withContext(Dispatchers.IO) {
            DesktopArtworkCache.load(previewSong?.thumbnailUrl)
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val selectedCount = songs.size
    val previewTitle = if (selectedCount > 1) "$selectedCount songs selected" else previewSong?.title.orEmpty()
    val previewArtist = if (selectedCount > 1) {
        previewSong?.let { "${it.title} · ${it.artist}" }.orEmpty()
    } else {
        previewSong?.artist.orEmpty()
    }
    val titleLayout = remember(previewTitle, density) {
        textMeasurer.measure(
            text = previewTitle,
            style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = with(density) { 168.dp.roundToPx() }),
        )
    }
    val artistLayout = remember(previewArtist, density) {
        textMeasurer.measure(
            text = previewArtist,
            style = TextStyle(color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = with(density) { 168.dp.roundToPx() }),
        )
    }
    val countLayout = remember(selectedCount, density) {
        textMeasurer.measure(
            text = selectedCount.toString(),
            style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
    val decorationSize = with(density) { Size(252.dp.toPx(), 68.dp.toPx()) }

    val drawDecoration: DrawScope.() -> Unit = {
        val radius = 11.dp.toPx()
        drawRoundRect(
            color = Color(0xF21C1D26),
            size = size,
            cornerRadius = CornerRadius(radius, radius),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.12f),
            size = size,
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 1.dp.toPx()),
        )
        val imageLeft = 9.dp.toPx()
        val imageTop = 9.dp.toPx()
        val imageSize = 50.dp.toPx()
        val bitmap = previewArtwork
        if (bitmap != null) {
            drawImage(
                image = bitmap,
                dstOffset = IntOffset(imageLeft.roundToInt(), imageTop.roundToInt()),
                dstSize = IntSize(imageSize.roundToInt(), imageSize.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        } else {
            drawRoundRect(
                color = DesktopAccent.copy(alpha = 0.82f),
                topLeft = Offset(imageLeft, imageTop),
                size = Size(imageSize, imageSize),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            )
        }
        val textLeft = 70.dp.toPx()
        drawText(titleLayout, topLeft = Offset(textLeft, 18.dp.toPx()))
        drawText(artistLayout, topLeft = Offset(textLeft, 39.dp.toPx()))
        if (selectedCount > 1) {
            drawRoundRect(
                color = DesktopAccent,
                topLeft = Offset(size.width - 35.dp.toPx(), 8.dp.toPx()),
                size = Size(26.dp.toPx(), 18.dp.toPx()),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
            )
            drawText(
                countLayout,
                topLeft = Offset(size.width - 28.5.dp.toPx(), 9.dp.toPx()),
            )
        }
    }

    this.then(
        DesktopSongDragSourceElement(
            decorationSize = decorationSize,
            drawDragDecoration = drawDecoration,
            transferData = { offset, sourceSize ->
                DesktopSongDragRegistry.setDragInProgress(true)
                val payload = DesktopSongDragRegistry.register(currentSongs, currentSource)
                DragAndDropTransferData(
                    transferable = DragAndDropTransferable(StringSelection(payload)),
                    supportedActions = if (currentSource != null) {
                        listOf(DragAndDropTransferAction.Move, DragAndDropTransferAction.Copy)
                    } else {
                        listOf(DragAndDropTransferAction.Copy)
                    },
                    dragDecorationOffset = desktopSongDragDecorationOffset(offset, sourceSize, decorationSize),
                    onTransferCompleted = {
                        DesktopSongDragRegistry.discard(payload)
                        DesktopSongDragRegistry.setDragInProgress(false)
                    },
                )
            },
        ),
    )
}

@OptIn(ExperimentalComposeUiApi::class)
private data class DesktopSongDragSourceElement(
    val decorationSize: Size,
    val drawDragDecoration: DrawScope.() -> Unit,
    val transferData: (Offset, IntSize) -> DragAndDropTransferData?,
) : ModifierNodeElement<DesktopSongDragSourceNode>() {
    override fun create() = DesktopSongDragSourceNode(decorationSize, drawDragDecoration, transferData)

    override fun update(node: DesktopSongDragSourceNode) {
        node.update(decorationSize, drawDragDecoration, transferData)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "desktopSongDragSource"
    }
}

@OptIn(ExperimentalComposeUiApi::class)
private class DesktopSongDragSourceNode(
    private var decorationSize: Size,
    private var drawDragDecoration: DrawScope.() -> Unit,
    private var transferData: (Offset, IntSize) -> DragAndDropTransferData?,
) : DelegatingNode(), LayoutAwareModifierNode {
    private val sourceNode = delegate(
        DragAndDropSourceModifierNode { offset ->
            val measured = sourceSize
            if (desktopDragSourceCanStart(measured)) {
                val data = transferData(offset, measured)
                if (data != null) {
                    startDragAndDropTransfer(
                        transferData = data,
                        decorationSize = decorationSize,
                        drawDragDecoration = drawDragDecoration,
                    )
                }
            }
        },
    )
    private var sourceSize: IntSize = IntSize.Zero
    private var pointerNode: SuspendingPointerInputModifierNode? = null

    fun update(
        decorationSize: Size,
        drawDragDecoration: DrawScope.() -> Unit,
        transferData: (Offset, IntSize) -> DragAndDropTransferData?,
    ) {
        this.decorationSize = decorationSize
        this.drawDragDecoration = drawDragDecoration
        this.transferData = transferData
    }

    override fun onAttach() {
        if (sourceNode.isRequestDragAndDropTransferRequired) {
            pointerNode = delegate(
                SuspendingPointerInputModifierNode {
                    detectDragGestures(
                        onDragStart = { offset -> sourceNode.requestDragAndDropTransfer(offset) },
                        onDrag = { change, _ -> change.consume() },
                    )
                },
            )
        }
    }

    override fun onDetach() {
        pointerNode?.let(::undelegate)
        pointerNode = null
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        sourceNode.onPlaced(coordinates)
    }

    override fun onRemeasured(size: IntSize) {
        sourceSize = size
        sourceNode.onRemeasured(size)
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


 
/**
 * The sidebar's drag auto-scroll belongs to both native drag payload families. Keep the
 * acceptance logic shared between wheel scrolling and the invisible top/bottom edge targets.
 */
internal fun desktopSidebarAcceptsDragForAutoScroll(transferable: Transferable): Boolean =
    DesktopSongDragRegistry.accepts(transferable) ||
        DesktopPlaylistOrganizationDragRegistry.accepts(transferable)

/** Auto-scroll edge target shared by song drags and playlist/folder organization drags. */
@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.desktopSidebarDragScrollEdgeTarget(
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
        shouldStartDragAndDrop = { event -> desktopSidebarAcceptsDragForAutoScroll(event.awtTransferable) },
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
