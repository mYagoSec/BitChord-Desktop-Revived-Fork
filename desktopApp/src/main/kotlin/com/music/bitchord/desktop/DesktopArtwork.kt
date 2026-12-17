package com.music.bitchord.desktop

import com.music.bitchord.data.Http
import com.music.bitchord.data.innertube.executeCancellable
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.ArtworkHover
import com.music.bitchord.ui.components.ArtworkHoverMode

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.decodeToImageBitmap
import com.music.bitchord.desktop.runtime.SharedLoadCache
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Decoded artwork with a byte budget, shared producers and application ownership.
 * Native bitmap retention and decode concurrency are separate from the JVM heap limit.
 */
internal object DesktopArtworkCache {

    /**
     * Keep a useful decoded-thumbnail working set without allowing native bitmap memory
     * to grow without bound. The limit scales with the configured heap, with a conservative
     * floor and ceiling so smaller portable builds still reuse covers across navigation.
     */
    internal val budgetBytes: Long =
        (Runtime.getRuntime().maxMemory() / 24).coerceIn(16L * 1024 * 1024, 32L * 1024 * 1024)

    private val artworkHttp by lazy {
        Http.imageClient.newBuilder()
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Compressed originals survive decoded-bitmap eviction. This is deliberately a disk cache:
     * increasing the native bitmap budget would make the user's memory-pressure report worse.
     */
    private val diskCache by lazy {
        DesktopArtworkDiskCache(
            directory = DesktopMediaCache.directory.resolve("artwork"),
        )
    }

    /** Four bytes a pixel, which is what every format here decodes to. */
    private val images = lazy {
        val owner = DesktopApplicationResources.owner
        owner.own("artwork") {
            SharedLoadCache<String, ImageBitmap>(owner.scope, budgetBytes,
                sizeOf = { it.width.toLong() * it.height.toLong() * 4L },
                maxConcurrentLoads = 8)
        }
    }

    val heldBytes: Long get() = if (images.isInitialized()) images.value.heldBytes else 0
    /** Fast, non-blocking lookup used to paint a warm cover on the first composition frame. */
    fun peek(url: String?): ImageBitmap? {
        if (url.isNullOrBlank() || !images.isInitialized()) return null
        return images.value.getIfPresent(url)
    }
    val diskHeldBytes: Long get() = diskCache.sizeBytes()
    val diskBudgetBytes: Long get() = DesktopArtworkDiskCache.DEFAULT_BUDGET_BYTES

    /** Everything held, dropped — what the Storage settings' "Clear image cache" does. */
    fun clear() {
        if (images.isInitialized()) images.value.clear()
        diskCache.clear()
    }

    suspend fun load(url: String?): ImageBitmap? {
        if (url.isNullOrBlank()) return null
        return images.value.load(url) {
            try {
                val disk = diskCache
                val cachedBytes = disk.read(url)
                if (cachedBytes != null) {
                    val cachedBitmap = try {
                        cachedBytes.decodeToImageBitmap()
                    } catch (_: Exception) {
                        null
                    }
                    if (cachedBitmap != null) return@load cachedBitmap
                    // A partial write, stale file or invalid response must not poison future loads.
                    disk.remove(url)
                }

                val encoded = fetchEncodedArtwork(artworkHttp, url) ?: return@load null
                val bitmap = encoded.decodeToImageBitmap()
                // Only persist data which successfully decoded into a usable image.
                disk.write(url, encoded)
                bitmap
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }

}

/** Artwork, fetched at the size the surface drawing it actually needs. */
@Composable
fun DesktopArtwork(
    url: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String? = null,
    px: Int? = null,
    hoverMode: ArtworkHoverMode? = null,
    hovered: Boolean? = null,
) {
    val sized = if (px != null) url.artworkAt(px) else url
    var attempt by remember(sized, url) { mutableIntStateOf(0) }
    var bitmap by remember(sized, url) { mutableStateOf(DesktopArtworkCache.peek(sized)) }

    LaunchedEffect(sized, url, attempt) {
        val target = if (attempt >= ARTWORK_UI_RETRIES && !url.isNullOrBlank() && url != sized) url else sized
        if (target.isNullOrBlank()) {
            bitmap = null
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            DesktopArtworkCache.load(target)
        }
        if (loaded != null) {
            bitmap = loaded
        } else if (attempt < ARTWORK_UI_RETRIES) {
            delay(ARTWORK_UI_RETRY_DELAYS_MS[attempt])
            attempt++
        }
    }

    if (hoverMode == null) {
        if (bitmap == null) {
            Box(modifier.background(Color(0xFF2B2B35)))
        } else {
            Image(
                painter = BitmapPainter(bitmap!!),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier,
            )
        }
    } else {
        ArtworkHover(
            modifier = modifier,
            shape = RectangleShape,
            mode = hoverMode,
            hovered = hovered,
        ) {
            if (bitmap == null) {
                Box(Modifier.fillMaxSize().background(Color(0xFF2B2B35)))
            } else {
                Image(
                    painter = BitmapPainter(bitmap!!),
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private const val MAX_ENCODED_ARTWORK_BYTES = 12 * 1024 * 1024
private const val ARTWORK_UI_RETRIES = 2
private val ARTWORK_UI_RETRY_DELAYS_MS = longArrayOf(350L, 900L)

/** A cancellable, size-bounded download of one encoded thumbnail. */
internal suspend fun fetchEncodedArtwork(client: OkHttpClient, url: String): ByteArray? {
    val request = Request.Builder().url(url).build()
    return client.executeCancellable(request) { response ->
        if (!response.isSuccessful) {
            null
        } else {
            response.body?.byteStream()?.use { stream ->
                // Bound the temporary compressed allocation even if a server returns an
                // unexpectedly large body for a thumbnail URL.
                stream.readNBytes(MAX_ENCODED_ARTWORK_BYTES + 1)
                    .takeIf { it.isNotEmpty() && it.size <= MAX_ENCODED_ARTWORK_BYTES }
            }
        }
    }
}
