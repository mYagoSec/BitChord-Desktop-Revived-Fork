package com.music.bitchord.desktop

import com.music.bitchord.desktop.icons.DesktopIcons

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropSourceModifierNode
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferAction
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.DragAndDropTransferable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.util.UUID

internal val DesktopPlaylistFolderColors: List<Long> = listOf(
    0xFFDC4C64L,
    0xFFE28A42L,
    0xFFD3A62BL,
    0xFF65A87BL,
    0xFF239A9AL,
    0xFF5688E8L,
    0xFF8868D8L,
    0xFFB16CA9L,
    0xFF718096L,
)

@Composable
internal fun DesktopPlaylistFolderEditorDialog(
    folder: DesktopPlaylistFolder?,
    onDismiss: () -> Unit,
    onSave: (name: String, colorArgb: Long) -> Unit,
) {
    var name by remember(folder?.id) { mutableStateOf(folder?.name.orEmpty()) }
    var color by remember(folder?.id) {
        mutableStateOf(folder?.colorArgb ?: DesktopPlaylistFolder.DEFAULT_COLOR_ARGB)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (folder == null) "New playlist folder" else "Edit folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Folder name") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Folder colour", style = MaterialTheme.typography.labelMedium, color = DesktopSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesktopPlaylistFolderColors.forEach { option ->
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(option.toInt()))
                                .then(
                                    if (color == option) Modifier.border(2.dp, DesktopForeground, CircleShape)
                                    else Modifier.border(1.dp, DesktopForeground.copy(alpha = 0.18f), CircleShape)
                                )
                                .clickable { color = option },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), color) }, enabled = name.isNotBlank()) {
                Text(if (folder == null) "Create" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

internal enum class DesktopSidebarPlaylistAction {
    SHUFFLE,
    PLAY_NEXT,
    ADD_TO_QUEUE,
    START_MIX,
    DOWNLOAD_ALL,
    SHARE,
    EXPORT_JSON,
    EXPORT_CSV,
}

@Composable
internal fun DesktopPlaylistOrganizationContextMenu(
    expanded: Boolean,
    isPinned: Boolean,
    folders: List<DesktopPlaylistFolder>,
    currentFolderId: String?,
    collectionActions: DesktopCollectionMenuActions? = null,
    onDismiss: () -> Unit,
    onOpenPlaylist: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveToFolder: (String?) -> Unit,
    onCreateFolder: () -> Unit,
) {
    if (!expanded) return
    DesktopMenuSurface(onDismiss = onDismiss) {
        collectionActions?.let { actions ->
            DesktopCollectionContextMenuItems(actions, onDismiss)
            DesktopMenuDivider()
        }
        DesktopMenuRow(DesktopIcons.Player.Play, "Open playlist and actions") {
            onDismiss()
            onOpenPlaylist()
        }
        DesktopMenuDivider()
        DesktopMenuRow(
            icon = DesktopIcons.Actions.Pin,
            label = if (isPinned) "Unpin playlist" else "Pin playlist",
            selected = isPinned,
        ) {
            onDismiss()
            onTogglePin()
        }
        if (folders.isNotEmpty()) {
            DesktopMenuDivider()
            folders.forEach { folder ->
                DesktopMenuRow(
                    icon = DesktopIcons.Settings.Folder,
                    label = "Move to ${folder.name}",
                    selected = currentFolderId == folder.id,
                ) {
                    onDismiss()
                    onMoveToFolder(folder.id)
                }
            }
        }
        if (currentFolderId != null) {
            DesktopMenuRow(DesktopIcons.Actions.RemoveCircle, "Move out of folder") {
                onDismiss()
                onMoveToFolder(null)
            }
        }
        DesktopMenuDivider()
        DesktopMenuRow(DesktopIcons.Settings.Folder, "New folder…") {
            onDismiss()
            onCreateFolder()
        }
    }
}

@Composable
internal fun DesktopPlaylistFolderContextMenu(
    expanded: Boolean,
    folder: DesktopPlaylistFolder,
    pinned: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleCollapsed: () -> Unit,
    onDelete: () -> Unit,
    onCreateFolder: () -> Unit,
) {
    if (!expanded) return
    DesktopMenuSurface(onDismiss = onDismiss) {
        DesktopMenuRow(DesktopIcons.Actions.Edit, "Rename / change colour") {
            onDismiss()
            onEdit()
        }
        DesktopMenuRow(
            icon = DesktopIcons.Actions.Pin,
            label = if (pinned) "Unpin folder" else "Pin folder",
            selected = pinned,
        ) {
            onDismiss()
            onTogglePin()
        }
        DesktopMenuRow(
            icon = if (folder.collapsed) DesktopIcons.Navigation.ChevronRight else DesktopIcons.Window.ExpandMore,
            label = if (folder.collapsed) "Expand folder" else "Collapse folder",
        ) {
            onDismiss()
            onToggleCollapsed()
        }
        DesktopMenuRow(DesktopIcons.Settings.Folder, "New folder…") {
            onDismiss()
            onCreateFolder()
        }
        DesktopMenuDivider()
        DesktopMenuRow(DesktopIcons.Actions.Delete, "Delete folder") {
            onDismiss()
            onDelete()
        }
    }
}


@Composable
internal fun DesktopPlaylistFolderDeleteDialog(
    folder: DesktopPlaylistFolder,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete folder?") },
        text = {
            Text(
                "“${folder.name}” will be removed. The playlists inside it will stay in your library and return to All playlists.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Delete") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

internal data class DesktopPlaylistFolderPageEntry(
    val identity: DesktopPlaylistOrganizationIdentity,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val trackCount: Int? = null,
)

internal data class DesktopPlaylistFolderStatistics(
    val playlistCount: Int,
    val tracksWithKnownCount: Int,
    val playlistsWithKnownCount: Int,
    val largestPlaylistTitle: String?,
    val largestPlaylistTrackCount: Int?,
)

internal fun parseDesktopPlaylistEntryTrackCount(subtitle: String): Int? {
    val match = Regex("""(?iu)(\d[\d,.]*)\s*(?:songs?|tracks?|videos?|m[uú]sicas?|faixas?|v[ií]deos?|can[cç][õo]es?)""").find(subtitle)
        ?: return null
    return match.groupValues[1].filter(Char::isDigit).toIntOrNull()
}

private val PLAYLIST_PRIVACY_SUBTITLE_PARTS = setOf(
    "public", "private", "unlisted", "particular",
    "public playlist", "private playlist", "unlisted playlist",
    "playlist automática", "playlist automatica", "playlist automática do youtube music",
    "automatic playlist", "automatically generated playlist", "auto playlist",
    "público", "pública", "privado", "privada", "não listado", "não listada",
    "não listado publicamente", "não listada publicamente",
)

internal fun desktopVisiblePlaylistSubtitle(subtitle: String): String =
    subtitle.split(Regex("""\s*[•·]\s*"""))
        .map(String::trim)
        .filter(String::isNotBlank)
        .filterNot { it.lowercase() in PLAYLIST_PRIVACY_SUBTITLE_PARTS }
        .joinToString(" • ")

internal fun buildDesktopPlaylistFolderStatistics(
    entries: List<DesktopPlaylistFolderPageEntry>,
): DesktopPlaylistFolderStatistics {
    val known = entries.mapNotNull { entry ->
        entry.trackCount?.takeIf { it >= 0 }?.let { entry to it }
    }
    val largest = known.maxByOrNull { it.second }
    return DesktopPlaylistFolderStatistics(
        playlistCount = entries.size,
        tracksWithKnownCount = known.sumOf { it.second },
        playlistsWithKnownCount = known.size,
        largestPlaylistTitle = largest?.first?.title,
        largestPlaylistTrackCount = largest?.second,
    )
}

@Composable
internal fun DesktopPlaylistFolderPage(
    folder: DesktopPlaylistFolder,
    entries: List<DesktopPlaylistFolderPageEntry>,
    contentPadding: PaddingValues,
    onOpen: (DesktopPlaylistOrganizationIdentity) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val statistics = remember(entries) { buildDesktopPlaylistFolderStatistics(entries) }
    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 28.dp, end = 24.dp, top = 16.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(7.dp)).background(Color(folder.colorArgb.toInt())),
                contentAlignment = Alignment.Center,
            ) {
                Icon(DesktopIcons.Settings.Folder, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(folder.name, style = MaterialTheme.typography.headlineMedium, color = DesktopForeground)
                Text(
                    "${entries.size} playlists",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesktopSecondary,
                )
            }
            TextButton(onClick = onEdit) { Text("Edit") }
            TextButton(onClick = onDelete) { Text("Delete") }
        }
        HorizontalDivider(color = DesktopForeground.copy(alpha = 0.14f))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlaylistFolderStatisticCard(
                label = "PLAYLISTS",
                value = statistics.playlistCount.toString(),
                detail = "inside this folder",
                modifier = Modifier.weight(1f),
            )
            PlaylistFolderStatisticCard(
                label = "TRACKS COUNTED",
                value = if (statistics.playlistsWithKnownCount > 0) {
                    statistics.tracksWithKnownCount.toString()
                } else "—",
                detail = "${statistics.playlistsWithKnownCount} with a known count",
                modifier = Modifier.weight(1f),
            )
            PlaylistFolderStatisticCard(
                label = "LARGEST PLAYLIST",
                value = statistics.largestPlaylistTitle ?: "—",
                detail = statistics.largestPlaylistTrackCount?.let { "$it tracks" }
                    ?: "Track count unavailable",
                modifier = Modifier.weight(1.2f),
            )
        }
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("This folder is empty. Move playlists here from the sidebar menu.", color = DesktopSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(entries, key = { identityKey(it.identity) }) { entry ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onOpen(entry.identity) }
                            .padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!entry.artworkUrl.isNullOrBlank()) {
                            DesktopArtwork(entry.artworkUrl, Modifier.size(42.dp).clip(RoundedCornerShape(7.dp)))
                        } else {
                            Box(
                                Modifier.size(42.dp).clip(RoundedCornerShape(7.dp))
                                    .background(Color(folder.colorArgb.toInt()).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(DesktopIcons.Actions.PlaylistPlay, null, tint = Color(folder.colorArgb.toInt()))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, color = DesktopForeground, maxLines = 1)
                            Text(desktopVisiblePlaylistSubtitle(entry.subtitle), color = DesktopSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                        Icon(DesktopIcons.Navigation.ChevronRight, contentDescription = null, tint = DesktopSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistFolderStatisticCard(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
            .border(1.dp, DesktopForeground.copy(alpha = 0.07f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            label,
            color = DesktopSecondary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
        Text(
            value,
            color = DesktopForeground,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            detail,
            color = DesktopSecondary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun identityKey(identity: DesktopPlaylistOrganizationIdentity): String = when (identity) {
    is DesktopPlaylistOrganizationIdentity.Remote -> "remote:${identity.accountId}:${identity.browseId}"
    is DesktopPlaylistOrganizationIdentity.Local -> "local:${identity.localPlaylistId}"
}

internal object DesktopPlaylistOrganizationDragRegistry {
    private const val PREFIX = "BITCHORD_CUSTOM_PLAYLIST_ORG:"
    private const val MAX_PENDING = 64
    private val lock = Any()
    private val pending = LinkedHashMap<String, DesktopPlaylistOrganizationDragItem>()

    /** True while a playlist/folder drag payload is registered with the native drag system. */
    val isDragging: Boolean
        get() = synchronized(lock) { pending.isNotEmpty() }

    fun register(item: DesktopPlaylistOrganizationDragItem): String {
        val token = UUID.randomUUID().toString()
        synchronized(lock) {
            pending[token] = item
            while (pending.size > MAX_PENDING) pending.remove(pending.keys.first())
        }
        return PREFIX + token
    }

    fun accepts(transferable: Transferable): Boolean {
        val token = tokenFrom(transferable) ?: return false
        return synchronized(lock) { token in pending }
    }

    fun take(transferable: Transferable): DesktopPlaylistOrganizationDragItem? {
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

/**
 * Makes the entire sidebar row draggable. The drag preview uses the measured row dimensions, so
 * the pointer offset remains exact even when the drag begins near the far edge of a long row.
 */
@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.desktopPlaylistOrganizationDragSource(
    item: DesktopPlaylistOrganizationDragItem,
    label: String,
): Modifier = composed {
    val currentItem by androidx.compose.runtime.rememberUpdatedState(item)
    val currentLabel by androidx.compose.runtime.rememberUpdatedState(label)
    val textMeasurer = rememberTextMeasurer()
    val previewTextStyle = MaterialTheme.typography.bodyMedium.copy(
        color = DesktopForeground,
    )
    val previewBackground = MaterialTheme.colorScheme.surface
    val previewBorder = DesktopForeground.copy(alpha = 0.20f)
    val previewAccent = DesktopTheme.palette.navAccent
    this.then(
        DesktopPlaylistOrganizationDragSourceElement(
            transferData = { offset, _ ->
                val payload = DesktopPlaylistOrganizationDragRegistry.register(currentItem)
                DragAndDropTransferData(
                    transferable = DragAndDropTransferable(StringSelection(payload)),
                    supportedActions = listOf(DragAndDropTransferAction.Move),
                    dragDecorationOffset = offset,
                    onTransferCompleted = { DesktopPlaylistOrganizationDragRegistry.discard(payload) },
                )
            },
            drawDecoration = {
                drawRoundRect(
                    color = previewBackground,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = previewBorder,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                )
                drawRoundRect(
                    color = previewAccent,
                    topLeft = Offset.Zero,
                    size = Size(3.dp.toPx(), size.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
                )
                val textLayout = textMeasurer.measure(
                    text = currentLabel,
                    style = previewTextStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(
                        maxWidth = (size.width - 34.dp.toPx()).toInt().coerceAtLeast(1),
                    ),
                )
                drawText(
                    textLayout,
                    topLeft = Offset(15.dp.toPx(), ((size.height - textLayout.size.height) / 2f).coerceAtLeast(0f)),
                )
            },
        ),
    )
}

@OptIn(ExperimentalComposeUiApi::class)
private data class DesktopPlaylistOrganizationDragSourceElement(
    val transferData: (Offset, IntSize) -> DragAndDropTransferData?,
    val drawDecoration: DrawScope.() -> Unit,
) : ModifierNodeElement<DesktopPlaylistOrganizationDragSourceNode>() {
    override fun create() = DesktopPlaylistOrganizationDragSourceNode(transferData, drawDecoration)
    override fun update(node: DesktopPlaylistOrganizationDragSourceNode) {
        node.update(transferData, drawDecoration)
    }
    override fun InspectorInfo.inspectableProperties() { name = "desktopPlaylistOrganizationDragSource" }
}

@OptIn(ExperimentalComposeUiApi::class)
private class DesktopPlaylistOrganizationDragSourceNode(
    private var transferData: (Offset, IntSize) -> DragAndDropTransferData?,
    private var drawDecoration: DrawScope.() -> Unit,
) : DelegatingNode(), LayoutAwareModifierNode {
    private var sourceSize = IntSize.Zero
    private val sourceNode = delegate(
        DragAndDropSourceModifierNode { offset ->
            val measured = sourceSize
            if (desktopDragSourceCanStart(measured)) {
                val data = transferData(offset, measured)
                if (data != null) {
                    startDragAndDropTransfer(
                        transferData = data,
                        decorationSize = Size(measured.width.toFloat(), measured.height.toFloat()),
                        drawDragDecoration = drawDecoration,
                    )
                }
            }
        },
    )
    private var pointerNode: SuspendingPointerInputModifierNode? = null

    fun update(
        transferData: (Offset, IntSize) -> DragAndDropTransferData?,
        drawDecoration: DrawScope.() -> Unit,
    ) {
        this.transferData = transferData
        this.drawDecoration = drawDecoration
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

    override fun onPlaced(coordinates: androidx.compose.ui.layout.LayoutCoordinates) {
        sourceNode.onPlaced(coordinates)
    }

    override fun onRemeasured(size: IntSize) {
        sourceSize = size
        sourceNode.onRemeasured(size)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.desktopPlaylistOrganizationDropTarget(
    onDrop: (DesktopPlaylistOrganizationDragItem) -> Unit,
    onHoverChanged: (Boolean) -> Unit = {},
): Modifier = composed {
    val currentOnDrop by androidx.compose.runtime.rememberUpdatedState(onDrop)
    val currentOnHoverChanged by androidx.compose.runtime.rememberUpdatedState(onHoverChanged)
    val target = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                currentOnHoverChanged(true)
            }

            override fun onExited(event: DragAndDropEvent) {
                currentOnHoverChanged(false)
            }

            override fun onEnded(event: DragAndDropEvent) {
                currentOnHoverChanged(false)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                currentOnHoverChanged(false)
                val item = DesktopPlaylistOrganizationDragRegistry.take(event.awtTransferable) ?: return false
                currentOnDrop(item)
                return true
            }
        }
    }
    this.dragAndDropTarget(
        shouldStartDragAndDrop = { event -> DesktopPlaylistOrganizationDragRegistry.accepts(event.awtTransferable) },
        target = target,
    )
}
