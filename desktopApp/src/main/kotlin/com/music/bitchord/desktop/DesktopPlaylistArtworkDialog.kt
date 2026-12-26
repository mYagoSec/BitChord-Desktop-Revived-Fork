package com.music.bitchord.desktop

import com.music.bitchord.data.model.BrowseType

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageWriteParam
import java.io.File
import javax.imageio.ImageIO
import javax.imageio.ImageReader
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.roundToInt

internal data class DesktopSquareCropBounds(
    val left: Int,
    val top: Int,
    val size: Int,
)

internal data class DesktopPlaylistArtworkSource(
    val originalBytes: ByteArray,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val preview: ImageBitmap,
)

internal fun calculateDesktopSquareCrop(
    width: Int,
    height: Int,
    zoom: Float,
    horizontalCenter: Float,
    verticalCenter: Float,
): DesktopSquareCropBounds {
    require(width > 0 && height > 0) { "Image dimensions must be positive" }
    val safeZoom = zoom.coerceIn(1f, 3f)
    val side = (minOf(width, height) / safeZoom).roundToInt().coerceIn(1, minOf(width, height))
    val maxLeft = width - side
    val maxTop = height - side
    val left = (maxLeft * horizontalCenter.coerceIn(0f, 1f)).roundToInt().coerceIn(0, maxLeft)
    val top = (maxTop * verticalCenter.coerceIn(0f, 1f)).roundToInt().coerceIn(0, maxTop)
    return DesktopSquareCropBounds(left, top, side)
}

internal fun cropDesktopPlaylistArtwork(
    imageBytes: ByteArray,
    mimeType: String,
    zoom: Float,
    horizontalCenter: Float,
    verticalCenter: Float,
    outputMaxEdge: Int = 1600,
): ByteArray {
    require(imageBytes.isNotEmpty()) { "The selected image is empty." }
    require(imageBytes.size.toLong() <= MAX_PLAYLIST_ARTWORK_BYTES) { "Choose an image smaller than 50 MiB." }
    require(mimeType == MIME_JPEG || mimeType == MIME_PNG) { "Choose a JPEG or PNG image." }
    require(outputMaxEdge in 128..2048) { "The crop output size is invalid." }

    val info = inspectPlaylistArtwork(imageBytes)
    require(info.mimeType == mimeType) { "The selected file contents do not match their image type." }
    val source = ImageIO.read(ByteArrayInputStream(imageBytes))
        ?: throw IllegalArgumentException("The selected image could not be decoded.")
    val bounds = calculateDesktopSquareCrop(source.width, source.height, zoom, horizontalCenter, verticalCenter)
    val edge = minOf(outputMaxEdge, bounds.size)
    val imageType = if (mimeType == MIME_PNG) BufferedImage.TYPE_INT_ARGB else BufferedImage.TYPE_INT_RGB
    val square = BufferedImage(edge, edge, imageType)
    val graphics = square.createGraphics()
    try {
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        graphics.drawImage(
            source, 0, 0, edge, edge,
            bounds.left, bounds.top, bounds.left + bounds.size, bounds.top + bounds.size, null,
        )
    } finally {
        graphics.dispose()
        source.flush()
    }

    val encoded = encodeDesktopPlaylistArtwork(square, mimeType)
    square.flush()
    require(encoded.isNotEmpty() && encoded.size.toLong() <= MAX_PLAYLIST_ARTWORK_BYTES) {
        "The cropped image is too large. Choose a smaller image or use JPEG."
    }
    return encoded
}

private data class DesktopPlaylistArtworkImageInfo(
    val width: Int,
    val height: Int,
    val mimeType: String,
)

private fun encodeDesktopPlaylistArtwork(image: BufferedImage, mimeType: String): ByteArray {
    require(mimeType == MIME_JPEG || mimeType == MIME_PNG) { "Choose a JPEG or PNG image." }
    val format = if (mimeType == MIME_PNG) "png" else "jpg"
    val writer = ImageIO.getImageWritersByFormatName(format).asSequence().firstOrNull()
        ?: throw IllegalStateException("BitChord could not encode this image format.")
    val output = ByteArrayOutputStream()
    val imageOutput = ImageIO.createImageOutputStream(output)
        ?: throw IllegalStateException("BitChord could not create an image output stream.")
    try {
        writer.output = imageOutput
        val parameters = writer.defaultWriteParam
        if (mimeType == MIME_JPEG) {
            parameters.compressionMode = ImageWriteParam.MODE_EXPLICIT
            parameters.compressionQuality = JPEG_COMPRESSION_QUALITY
        }
        writer.write(null, IIOImage(image, null, null), parameters)
        imageOutput.flush()
    } finally {
        writer.dispose()
        imageOutput.close()
    }
    return output.toByteArray()
}

private fun inspectPlaylistArtwork(bytes: ByteArray): DesktopPlaylistArtworkImageInfo {
    require(bytes.isNotEmpty()) { "The selected image is empty." }
    require(bytes.size.toLong() <= MAX_PLAYLIST_ARTWORK_BYTES) { "Choose an image smaller than 50 MiB." }
    val input = ImageIO.createImageInputStream(ByteArrayInputStream(bytes))
        ?: throw IllegalArgumentException("The selected file is not a readable image.")
    var reader: ImageReader? = null
    try {
        reader = ImageIO.getImageReaders(input).asSequence().firstOrNull()
            ?: throw IllegalArgumentException("Choose a supported JPEG or PNG image.")
        reader.input = input
        val mimeType = when {
            reader.formatName.equals("JPEG", ignoreCase = true) -> MIME_JPEG
            reader.formatName.equals("PNG", ignoreCase = true) -> MIME_PNG
            else -> throw IllegalArgumentException("Choose a JPEG or PNG image.")
        }
        val width = reader.getWidth(0)
        val height = reader.getHeight(0)
        require(width > 0 && height > 0) { "The selected image has invalid dimensions." }
        require(width <= MAX_IMAGE_DIMENSION && height <= MAX_IMAGE_DIMENSION) {
            "The image dimensions are too large. Resize it to 16,000 pixels or less on each side."
        }
        require(width.toLong() * height.toLong() <= MAX_IMAGE_PIXELS) {
            "The image contains too many pixels to edit safely in BitChord."
        }
        return DesktopPlaylistArtworkImageInfo(width, height, mimeType)
    } finally {
        reader?.dispose()
        input.close()
    }
}

private fun loadDesktopPlaylistArtwork(file: File): DesktopPlaylistArtworkSource {
    require(file.isFile) { "Choose an image file." }
    require(file.length() in 1..MAX_PLAYLIST_ARTWORK_BYTES) { "Choose an image smaller than 50 MiB." }
    val bytes = file.readBytes()
    val info = inspectPlaylistArtwork(bytes)
    val source = ImageIO.read(ByteArrayInputStream(bytes))
        ?: throw IllegalArgumentException("The selected image could not be decoded.")
    val scale = minOf(1.0, PREVIEW_MAX_EDGE.toDouble() / maxOf(source.width, source.height))
    val previewWidth = (source.width * scale).roundToInt().coerceAtLeast(1)
    val previewHeight = (source.height * scale).roundToInt().coerceAtLeast(1)
    val previewImage = if (previewWidth == source.width && previewHeight == source.height) {
        source
    } else {
        val type = if (info.mimeType == MIME_PNG) BufferedImage.TYPE_INT_ARGB else BufferedImage.TYPE_INT_RGB
        BufferedImage(previewWidth, previewHeight, type).also { scaled ->
            val graphics = scaled.createGraphics()
            try {
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
                graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
                graphics.drawImage(source, 0, 0, previewWidth, previewHeight, null)
            } finally {
                graphics.dispose()
                source.flush()
            }
        }
    }
    val previewBytes = encodeDesktopPlaylistArtwork(previewImage, info.mimeType)
    previewImage.flush()
    return DesktopPlaylistArtworkSource(
        originalBytes = bytes,
        mimeType = info.mimeType,
        width = info.width,
        height = info.height,
        preview = previewBytes.decodeToImageBitmap(),
    )
}

private fun chooseDesktopPlaylistArtworkFile(): File? {
    val chooser = JFileChooser().apply {
        dialogTitle = "Choose playlist artwork"
        fileFilter = FileNameExtensionFilter("JPEG or PNG images", "jpg", "jpeg", "png")
        isAcceptAllFileFilterUsed = false
    }
    return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}

@Composable
internal fun DesktopPlaylistArtworkDialog(
    collection: DesktopCollection,
    account: DesktopGoogleAccount?,
    onDismiss: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onUploaded: () -> Unit,
) {
    val auth = remember { DesktopYouTubeDataAuth() }
    val api = remember { DesktopYouTubeDataApi() }
    val scope = rememberCoroutineScope()
    val accountId = account?.accountId
    val subject = account?.youtubeDataOidcSubject?.takeIf(String::isNotBlank)
    val selectedChannelId = account?.youtubeDataChannelId?.takeIf(String::isNotBlank)
    val configured = auth.isConfigured()
    var source by remember(collection.browseId) { mutableStateOf<DesktopPlaylistArtworkSource?>(null) }
    var zoom by remember(collection.browseId) { mutableStateOf(1f) }
    var horizontalCenter by remember(collection.browseId) { mutableStateOf(0.5f) }
    var verticalCenter by remember(collection.browseId) { mutableStateOf(0.5f) }
    var loading by remember(collection.browseId) { mutableStateOf(false) }
    var uploading by remember(collection.browseId) { mutableStateOf(false) }
    var error by remember(collection.browseId) { mutableStateOf<String?>(null) }
    var status by remember(collection.browseId) { mutableStateOf<String?>(null) }

    val canEdit = collection.type == BrowseType.PLAYLIST &&
        collection.owned == true &&
        collection.browseId.startsWith("VL") &&
        collection.playlistId.isNotBlank()
    val authorizationReady = configured && accountId != null && !subject.isNullOrBlank() &&
        !selectedChannelId.isNullOrBlank()

    fun chooseImage() {
        if (loading || uploading) return
        val file = chooseDesktopPlaylistArtworkFile() ?: return
        loading = true
        error = null
        status = null
        scope.launch {
            try {
                source = withContext(Dispatchers.IO) { loadDesktopPlaylistArtwork(file) }
                zoom = 1f
                horizontalCenter = 0.5f
                verticalCenter = 0.5f
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                source = null
                error = failure.message ?: "Could not read the selected image."
            } finally {
                loading = false
            }
        }
    }

    fun upload() {
        val selected = source ?: return
        val targetAccountId = accountId ?: return
        val targetSubject = subject ?: return
        val targetChannel = selectedChannelId ?: return
        if (!canEdit || !authorizationReady || uploading || loading) return
        uploading = true
        error = null
        status = "Preparing square artwork…"
        scope.launch {
            try {
                val cropped = withContext(Dispatchers.IO) {
                    cropDesktopPlaylistArtwork(
                        imageBytes = selected.originalBytes,
                        mimeType = selected.mimeType,
                        zoom = zoom,
                        horizontalCenter = horizontalCenter,
                        verticalCenter = verticalCenter,
                    )
                }
                val activeAccountId = withContext(Dispatchers.IO) { DesktopAccounts.active()?.accountId }
                check(activeAccountId == targetAccountId) {
                    "The active BitChord account changed. Reopen this dialog before uploading."
                }
                val savedAccount = withContext(Dispatchers.IO) {
                    DesktopAccounts.accounts().firstOrNull { it.accountId == targetAccountId }
                }
                check(
                    savedAccount?.youtubeDataOidcSubject == targetSubject &&
                        savedAccount.youtubeDataChannelId == targetChannel
                ) {
                    "The connected Google account or selected YouTube channel changed. Refresh Account & integrations first."
                }
                val authorization = auth.authorize(targetSubject)
                val accessToken = when (authorization) {
                    DesktopYouTubeDataAuth.Outcome.NeedsConsent ->
                        throw IllegalStateException("Google authorization needs to be renewed in Account & integrations.")
                    is DesktopYouTubeDataAuth.Outcome.Granted -> authorization.accessToken
                }
                val latestActiveAccountId = withContext(Dispatchers.IO) { DesktopAccounts.active()?.accountId }
                check(latestActiveAccountId == targetAccountId) {
                    "The active BitChord account changed during authorization. Reopen this dialog before uploading."
                }
                val latestSavedAccount = withContext(Dispatchers.IO) {
                    DesktopAccounts.accounts().firstOrNull { it.accountId == targetAccountId }
                }
                check(
                    latestSavedAccount?.youtubeDataOidcSubject == targetSubject &&
                        latestSavedAccount.youtubeDataChannelId == targetChannel
                ) {
                    "The connected Google account or selected YouTube channel changed during authorization. Refresh Account & integrations first."
                }
                status = "Verifying channel ownership and uploading…"
                api.setPlaylistImage(
                    accessToken = accessToken,
                    selectedChannelId = targetChannel,
                    playlistId = collection.playlistId,
                    imageBytes = cropped,
                    mimeType = selected.mimeType,
                )
                DesktopArtworkCache.clear()
                status = "Playlist artwork updated."
                DesktopPlayerHost.showMessage("Playlist artwork updated.")
                onUploaded()
                onDismiss()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: DesktopYouTubeDataApi.PlaylistNotOwnedException) {
                error = "This playlist belongs to a different YouTube channel. Select its exact owner in Account & integrations."
                DesktopTrackLog.log("playlist artwork: ownership mismatch for \${collection.playlistId}: \${failure.message}")
            } catch (failure: DesktopYouTubeDataApi.SelectedChannelNotAuthorizedException) {
                error = "The selected channel is no longer authorized. Refresh Account & integrations and choose it again."
                DesktopTrackLog.log("playlist artwork: selected channel no longer authorized: \${failure.message}")
            } catch (failure: Exception) {
                error = failure.message?.takeIf(String::isNotBlank) ?: "Could not update playlist artwork."
                DesktopTrackLog.log("playlist artwork: upload failed for \${collection.playlistId}: \${failure.message}")
            } finally {
                uploading = false
            }
        }
    }

    DesktopDialogPanel(
        onDismiss = { if (!loading && !uploading) onDismiss() },
        maxWidth = 520,
        popup = true,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Change playlist artwork",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = DesktopForeground,
            )
            Text(
                collection.title,
                style = MaterialTheme.typography.bodyMedium,
                color = DesktopSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!canEdit) {
                Text(
                    "Custom artwork is available only for a YouTube Music playlist owned by the active BitChord account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesktopSecondary,
                )
            } else if (!configured) {
                Text(
                    "This build does not have a YouTube Data API OAuth client configured. Playlist artwork cannot be uploaded from this build.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesktopDestructive,
                )
            } else if (account == null || subject.isNullOrBlank() || selectedChannelId.isNullOrBlank()) {
                Text(
                    "Connect Google and choose the exact YouTube channel that owns this playlist in Account & integrations. BitChord will not guess a channel from your YouTube Music profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesktopSecondary,
                )
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenIntegrations()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open Account & integrations")
                }
            } else {
                Text(
                    "Choose an image and adjust the square crop. The upload is limited to the explicitly selected YouTube channel; BitChord checks that this exact channel owns the playlist before changing its artwork.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesktopSecondary,
                )
                source?.let { selected ->
                    val previewCrop = calculateDesktopSquareCrop(
                        selected.preview.width,
                        selected.preview.height,
                        zoom,
                        horizontalCenter,
                        verticalCenter,
                    )
                    Canvas(
                        Modifier
                            .size(224.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF202028))
                            .border(1.dp, DesktopForeground.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .align(Alignment.CenterHorizontally),
                    ) {
                        drawImage(
                            image = selected.preview,
                            srcOffset = IntOffset(previewCrop.left, previewCrop.top),
                            srcSize = IntSize(previewCrop.size, previewCrop.size),
                            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        )
                        // Rule-of-thirds guides help position the crop in the preview only.
                        // They are never included in the uploaded artwork.
                        val guideColor = Color.White.copy(alpha = 0.24f)
                        val guideWidth = 1.dp.toPx()
                        val oneThird = size.width / 3f
                        val twoThirds = size.width * 2f / 3f
                        drawLine(guideColor, Offset(oneThird, 0f), Offset(oneThird, size.height), guideWidth)
                        drawLine(guideColor, Offset(twoThirds, 0f), Offset(twoThirds, size.height), guideWidth)
                        val horizontalOneThird = size.height / 3f
                        val horizontalTwoThirds = size.height * 2f / 3f
                        drawLine(guideColor, Offset(0f, horizontalOneThird), Offset(size.width, horizontalOneThird), guideWidth)
                        drawLine(guideColor, Offset(0f, horizontalTwoThirds), Offset(size.width, horizontalTwoThirds), guideWidth)
                    }
                    val imageFormatLabel = if (selected.mimeType == MIME_PNG) "PNG" else "JPEG"
                    Text(
                        "${selected.width} × ${selected.height} · $imageFormatLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = DesktopSecondary,
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Zoom",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            color = DesktopForeground,
                        )
                        if (zoom != 1f || horizontalCenter != 0.5f || verticalCenter != 0.5f) {
                            TextButton(
                                onClick = {
                                    zoom = 1f
                                    horizontalCenter = 0.5f
                                    verticalCenter = 0.5f
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text("Reset crop", color = DesktopAccent)
                            }
                        }
                    }
                    Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1f..3f)
                    Text("Horizontal position", style = MaterialTheme.typography.labelMedium, color = DesktopForeground)
                    Slider(
                        value = horizontalCenter,
                        onValueChange = { horizontalCenter = it },
                        valueRange = 0f..1f,
                        enabled = selected.width > previewCrop.size,
                    )
                    Text("Vertical position", style = MaterialTheme.typography.labelMedium, color = DesktopForeground)
                    Slider(
                        value = verticalCenter,
                        onValueChange = { verticalCenter = it },
                        valueRange = 0f..1f,
                        enabled = selected.height > previewCrop.size,
                    )
                } ?: Text(
                    "No image selected. Choose a JPEG or PNG file to preview and crop it before uploading.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesktopSecondary,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = ::chooseImage,
                        enabled = !loading && !uploading,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (source == null) "Choose image…" else "Choose another…")
                    }
                    Button(
                        onClick = ::upload,
                        enabled = source != null && !loading && !uploading,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (uploading) "Uploading…" else "Upload cover")
                    }
                }
            }

            if (loading || uploading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = DesktopAccent)
                Text(
                    if (loading) "Loading image preview…" else status ?: "Uploading playlist artwork…",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesktopSecondary,
                )
            } else if (!status.isNullOrBlank()) {
                Text(status!!, style = MaterialTheme.typography.bodySmall, color = DesktopSecondary)
            }
            if (!error.isNullOrBlank()) {
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = DesktopDestructive)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    enabled = !loading && !uploading,
                    onClick = onDismiss,
                ) { Text("Cancel", color = DesktopSecondary) }
            }
        }
    }
}

private const val MIME_JPEG = "image/jpeg"
private const val MIME_PNG = "image/png"
private const val PREVIEW_MAX_EDGE = 960
private const val MAX_IMAGE_DIMENSION = 16_000
private const val MAX_IMAGE_PIXELS = 40_000_000L
private const val MAX_PLAYLIST_ARTWORK_BYTES = 50L * 1024L * 1024L
private const val JPEG_COMPRESSION_QUALITY = 0.94f
