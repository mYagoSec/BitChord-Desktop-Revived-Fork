package com.music.bitchord.desktop

import com.music.bitchord.data.Http
import com.music.bitchord.data.innertube.StreamResolver
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.bytedeco.ffmpeg.avformat.AVFormatContext
import org.bytedeco.ffmpeg.avformat.AVIOContext
import org.bytedeco.ffmpeg.avformat.Read_packet_Pointer_BytePointer_int
import org.bytedeco.ffmpeg.avformat.Seek_Pointer_long_int
import org.bytedeco.ffmpeg.global.avformat.AVSEEK_SIZE
import org.bytedeco.ffmpeg.global.avformat.avformat_alloc_context
import org.bytedeco.ffmpeg.global.avformat.avio_alloc_context
import org.bytedeco.ffmpeg.global.avformat.avio_context_free
import org.bytedeco.ffmpeg.global.avutil.AVERROR_EOF
import org.bytedeco.ffmpeg.global.avutil.av_free
import org.bytedeco.ffmpeg.global.avutil.av_malloc
import org.bytedeco.javacpp.BytePointer
import org.bytedeco.javacpp.Pointer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.TimeoutException

internal enum class DesktopRangeRequestSource(val logName: String) {
    PREFETCH("prefetch"),
    ON_DEMAND("on-demand"),
}

internal class DesktopRangeRequestFailure(
    val statusCode: Int,
    val offset: Long,
    val requestSource: DesktopRangeRequestSource,
    val attempt: Int,
) : IOException("Audio range request returned HTTP $statusCode")

/** Reads/caches bounded windows. FFmpeg's native HTTP remains responsible for HLS/DASH/add-ons. */
internal class DesktopRangeStream(
    private val url: String,
    private val headers: Map<String, String> = emptyMap(),
    private val windowBytes: Int = DEFAULT_WINDOW,
    cacheIdentity: String = "",
    private val cache: DesktopAudioCache? = DesktopAudioCache.shared,
    private val cancelled: () -> Boolean = { false },
    private val requestTimeoutMs: Long = 6_000,
    private val networkRead: ((Long) -> Unit)? = null,
    private val prefetchNext: Boolean = false,
    private val onPlaybackRefused: (String, Int) -> Unit = StreamResolver::onDesktopPlaybackRefused,
    private val diagnosticsBinding: DesktopPlaybackDiagnosticsBinding? = null,
) {
    init { require(windowBytes >= 1 && (cache == null || windowBytes <= DesktopAudioCache.MAX_SPAN)) }
    @Volatile var unsupportedRange: Boolean = false
        private set
    var failure: IOException? = null
        private set
    var length: Long = -1L
        private set
    private var position = 0L
    private var window = ByteArray(0)
    private var windowStart = -1L
    private var prefetchedStart = -1L
    private var prefetchFuture: CompletableFuture<RangeResponse?>? = null
    private val reportedPrefetchRefusals = ConcurrentHashMap.newKeySet<Long>()
    private val rangeClient: OkHttpClient by lazy {
        Http.client.newBuilder()
            .callTimeout(requestTimeoutMs, TimeUnit.MILLISECONDS)
            .build()
    }
    private val uri = URI.create(url)
    private val expiresAt = minOf(System.currentTimeMillis() + 24 * 60 * 60 * 1000L,
        Regex("(?:^|&)expire=(\\d+)(?:&|$)").find(uri.rawQuery.orEmpty())?.groupValues?.get(1)
            ?.toLongOrNull()?.takeIf { it in 1..Long.MAX_VALUE / 1000 }?.times(1000) ?: Long.MAX_VALUE)
    private val cacheKey = if (cache == null || uri.userInfo != null || headers.keys.any { it.equals("Authorization", true) || it.equals("Cookie", true) }) null
        else DesktopAudioCache.identity("$cacheIdentity|$url|$windowBytes|" + headers.toSortedMap(String.CASE_INSENSITIVE_ORDER).entries.joinToString())

    fun position(): Long = position
    fun seek(offset: Long) { position = offset.coerceAtLeast(0) }

    fun read(into: ByteArray, count: Int): Int {
        if (cancelled() || Thread.currentThread().isInterrupted) return -1
        if (count <= 0) return 0
        if (length >= 0 && position >= length) return -1
        if (!holds(position) && !fetchWindowFor(position)) return -1
        val offset = (position - windowStart).toInt()
        val taken = minOf(count, into.size, window.size - offset)
        if (taken <= 0) return -1
        System.arraycopy(window, offset, into, 0, taken)
        position += taken
        return taken
    }

    private fun holds(at: Long): Boolean = windowStart >= 0 && at >= windowStart && at < windowStart + window.size

    private fun fetchWindowFor(at: Long): Boolean {
        val start = at - (at % windowBytes)
        val key = cacheKey?.takeIf { expiresAt > System.currentTimeMillis() }
        if (key == null) {
            diagnosticsBinding?.recordRangeCacheBypass()
        } else {
            cache?.read(key, start)?.let {
                windowStart = start; length = it.total; window = it.bytes
                diagnosticsBinding?.recordRangeCacheHit()
                DesktopTrackLog.log("audio range cache=hit offset=" + start + " bytes=" + it.bytes.size)
                return holds(at)
            }
            diagnosticsBinding?.recordRangeCacheMiss()
            DesktopTrackLog.log("audio range cache=miss offset=" + start)
        }
        val end = start + windowBytes - 1
        if (cancelled() || Thread.currentThread().isInterrupted) return false
        val started = if (networkRead != null) System.nanoTime() else 0L
        val response = try {
            consumePrefetchOrFetch(start, end)
        } finally {
            networkRead?.invoke(System.nanoTime() - started)
        } ?: return false
        val status = response.statusCode
        if (status == 416) {
            val total = response.contentRange.orEmpty()
                .removePrefix("bytes */").toLongOrNull()
            if (total != null && at >= total) {
                length = total
                return false
            }
        }
        if (status != 200 && status != 206) {
            reportPlaybackRefusal(start, status)
            failure = DesktopRangeRequestFailure(
                statusCode = status,
                offset = start,
                requestSource = response.requestSource,
                attempt = response.attempt,
            )
            return false
        }
        val body = response.body
        val stated = response.contentRange.orEmpty()
        val range = Regex("bytes (\\d+)-(\\d+)/(\\d+)").matchEntire(stated)
        if (status == 206) {
            val from = range?.groupValues?.get(1)?.toLongOrNull()
            val to = range?.groupValues?.get(2)?.toLongOrNull()
            val total = range?.groupValues?.get(3)?.toLongOrNull()
            if (from != start || to != start + body.size - 1 || total == null || total < start + body.size) {
                failure = IOException("Audio server returned an invalid byte range")
                return false
            }
            windowStart = start
            length = total
        } else {
            windowStart = 0; length = body.size.toLong()
        }
        window = body
        val policy = response.cacheControl.orEmpty().lowercase()
        val maxAge = Regex("(?:^|[, ])max-age=(\\d+)").find(policy)?.groupValues?.get(1)?.toLongOrNull()
        val immutableSource = uri.host.orEmpty().endsWith(".googlevideo.com") &&
            listOf("itag", "lmt", "clen", "expire").all { name -> Regex("(?:^|&)$name=[^&]+").containsMatchIn(uri.rawQuery.orEmpty()) }
        if (cache != null && key != null && (immutableSource || (maxAge ?: 0) > 0) && "no-store" !in policy && "private" !in policy && !response.hasSetCookie) {
            val expiry = minOf(expiresAt, System.currentTimeMillis() + (maxAge ?: 86400L).coerceIn(0, 86400) * 1000)
            cache.write(key, windowStart, body, length, expiry)
        }
        if (prefetchNext && status == 206 && length > windowStart + window.size) {
            schedulePrefetch(windowStart + windowBytes)
        }
        return holds(at)
    }

    private fun buildRangeRequest(start: Long, end: Long): Request {
        val builder = Request.Builder().url(url)
        headers.forEach { (name, value) -> runCatching { builder.header(name, value) } }
        return builder.header("Range", "bytes=$start-$end")
            .header("Accept-Encoding", "identity")
            .get()
            .build()
    }

    private fun consumePrefetchOrFetch(start: Long, end: Long): RangeResponse? {
        val inFlight = if (prefetchedStart == start) prefetchFuture else {
            prefetchFuture?.let {
                DesktopTrackLog.log("audio range prefetch cancelled offset=" + prefetchedStart + " reason=seek-to-different-window")
                it.cancel(true)
            }
            null
        }
        prefetchedStart = -1L
        prefetchFuture = null
        if (inFlight != null) {
            val waitMs = requestTimeoutMs * PREFETCH_ATTEMPTS + PREFETCH_WAIT_GRACE_MS
            val prefetched = try {
                inFlight.get(waitMs, TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
                inFlight.cancel(true)
                Thread.currentThread().interrupt()
                return null
            } catch (_: TimeoutException) {
                DesktopTrackLog.log("audio range prefetch wait expired offset=" + start + "; retrying on demand")
                inFlight.cancel(true)
                null
            } catch (failure: ExecutionException) {
                DesktopTrackLog.log(
                    "audio range prefetch failed offset=" + start + " result=" +
                        (failure.cause?.javaClass?.simpleName ?: "transport") + "; retrying on demand",
                )
                null
            } catch (_: java.util.concurrent.CancellationException) {
                if (cancelled() || Thread.currentThread().isInterrupted) return null
                null
            }
            // Keep terminal responses (notably a late CDN 403) so fetchWindowFor can report the
            // refusal immediately. A timed-out speculative request is cancelled before the
            // bounded on-demand retry starts, so this range is never fetched concurrently.
            if (prefetched != null && prefetched.statusCode !in 502..504) {
                DesktopTrackLog.log(
                    "audio range source=prefetch offset=" + start + " bytes=" + prefetched.body.size +
                        " status=" + prefetched.statusCode,
                )
                return prefetched
            }
            inFlight.cancel(true)
        }
        return fetchRange(buildRangeRequest(start, end), start)
    }

    private fun schedulePrefetch(nextStart: Long) {
        if (cancelled() || prefetchedStart == nextStart) return
        prefetchFuture?.let {
            DesktopTrackLog.log("audio range prefetch cancelled offset=" + prefetchedStart + " reason=replaced")
            it.cancel(true)
        }
        val nextEnd = minOf(nextStart + windowBytes - 1, length - 1)
        if (nextEnd < nextStart) return
        val request = buildRangeRequest(nextStart, nextEnd)
        // Publish the future before enqueueing the HTTP request. The server can observe the
        // request immediately; publishing afterwards lets a concurrent seek miss the in-flight
        // future and issue the same byte range a second time.
        val prefetched = CompletableFuture<RangeResponse?>()
        val activeCall = AtomicReference<CompletableFuture<RangeResponse>?>()
        prefetchedStart = nextStart
        prefetchFuture = prefetched
        prefetched.whenComplete { _, _ ->
            if (prefetched.isCancelled) activeCall.get()?.cancel(true)
        }

        fun issueAttempt(attempt: Int) {
            if (prefetched.isDone || cancelled() || Thread.currentThread().isInterrupted) return
            val startedAt = System.nanoTime()
            val diagnosticRequest = DesktopPlaybackDiagnostics.rangeRequestStarted(
                "prefetch offset=$nextStart attempt=$attempt",
            )
            val requestFuture = enqueueRange(request, DesktopRangeRequestSource.PREFETCH, attempt)
            activeCall.set(requestFuture)
            requestFuture.whenComplete { response, failure ->
                DesktopPlaybackDiagnostics.rangeRequestFinished(diagnosticRequest)
                if (!prefetched.isDone) {
                    val elapsedMs = (System.nanoTime() - startedAt).coerceAtLeast(0L) / 1_000_000L
                    val retryableStatus = response != null && response.statusCode in 502..504
                    if ((failure != null || retryableStatus) && attempt < PREFETCH_ATTEMPTS) {
                        val reason = failure?.cause?.javaClass?.simpleName
                            ?: failure?.javaClass?.simpleName
                            ?: ("HTTP " + response?.statusCode)
                        DesktopTrackLog.log(
                            "audio range source=prefetch offset=" + nextStart + " attempt=" + attempt +
                                " elapsed_ms=" + elapsedMs + " result=" + reason + "; retrying",
                        )
                        issueAttempt(attempt + 1)
                    } else if (failure != null) {
                        DesktopTrackLog.log(
                            "audio range source=prefetch offset=" + nextStart + " attempt=" + attempt +
                                " elapsed_ms=" + elapsedMs + " result=" +
                                (failure.cause?.javaClass?.simpleName ?: failure.javaClass.simpleName),
                        )
                        prefetched.completeExceptionally(failure)
                    } else {
                        val status = response?.statusCode ?: -1
                        val byteCount = response?.body?.size ?: 0
                        DesktopTrackLog.log(
                            "audio range source=prefetch offset=" + nextStart + " attempt=" + attempt +
                                " elapsed_ms=" + elapsedMs + " status=" + status + " bytes=" + byteCount,
                        )
                        prefetched.complete(response)
                    }
                }
            }
        }

        issueAttempt(1)
        prefetched.whenComplete { response, failure ->
            if (failure == null && response != null && response.statusCode in CDN_REFUSAL_CODES) {
                // A refused future range is known while the current window is still playable.
                reportPlaybackRefusal(nextStart, response.statusCode)
            }
        }
    }

    private fun reportPlaybackRefusal(start: Long, status: Int) {
        if (status !in CDN_REFUSAL_CODES || reportedPrefetchRefusals.add(start)) {
            onPlaybackRefused(url, status)
        }
    }

    fun close() {
        prefetchFuture?.let {
            DesktopTrackLog.log("audio range prefetch cancelled offset=" + prefetchedStart + " reason=stream-close")
            it.cancel(true)
        }
        prefetchFuture = null
        prefetchedStart = -1L
        reportedPrefetchRefusals.clear()
        window = ByteArray(0)
        windowStart = -1L
    }

    private fun fetchRange(request: Request, start: Long): RangeResponse? {
        repeat(PREFETCH_ATTEMPTS) { attempt ->
            if (cancelled() || Thread.currentThread().isInterrupted) return null
            val startedAt = System.nanoTime()
            val diagnosticRequest = DesktopPlaybackDiagnostics.rangeRequestStarted(
                "on-demand offset=$start attempt=${attempt + 1} timeoutMs=$requestTimeoutMs",
            )
            val callFuture = enqueueRange(request, DesktopRangeRequestSource.ON_DEMAND, attempt + 1)
            try {
                val response = callFuture.get(requestTimeoutMs, TimeUnit.MILLISECONDS)
                val elapsedMs = (System.nanoTime() - startedAt).coerceAtLeast(0L) / 1_000_000L
                if (attempt == PREFETCH_ATTEMPTS - 1 || response.statusCode !in 502..504) {
                    DesktopTrackLog.log(
                        "audio range source=on-demand offset=" + start + " attempt=" + (attempt + 1) +
                            " elapsed_ms=" + elapsedMs + " status=" + response.statusCode +
                            " bytes=" + response.body.size,
                    )
                    return response
                }
                DesktopTrackLog.log(
                    "audio range source=on-demand offset=" + start + " attempt=" + (attempt + 1) +
                        " elapsed_ms=" + elapsedMs + " status=" + response.statusCode + "; retrying",
                )
            } catch (_: InterruptedException) {
                callFuture.cancel(true)
                Thread.currentThread().interrupt()
                DesktopTrackLog.log("audio range source=on-demand offset=" + start + " cancelled")
                return null
            } catch (_: TimeoutException) {
                callFuture.cancel(true)
                DesktopTrackLog.log(
                    "audio range source=on-demand offset=" + start + " attempt=" + (attempt + 1) +
                        " result=timeout",
                )
                if (attempt == PREFETCH_ATTEMPTS - 1) failure = SocketTimeoutException("Audio range body timed out")
            } catch (e: ExecutionException) {
                if (unsupportedRange) return null
                DesktopTrackLog.log(
                    "audio range source=on-demand offset=" + start + " attempt=" + (attempt + 1) +
                        " result=" + (e.cause?.javaClass?.simpleName ?: "transport") +
                        (if (attempt < PREFETCH_ATTEMPTS - 1) "; retrying" else ""),
                )
                if (attempt == PREFETCH_ATTEMPTS - 1) failure = IOException("Audio range request failed", e.cause)
            } finally {
                DesktopPlaybackDiagnostics.rangeRequestFinished(diagnosticRequest)
            }
        }
        return null
    }

    private fun enqueueRange(
        request: Request,
        requestSource: DesktopRangeRequestSource,
        attempt: Int,
    ): CompletableFuture<RangeResponse> {
        val future = CompletableFuture<RangeResponse>()
        val call = rangeClient.newCall(request)
        future.whenComplete { _, _ -> if (future.isCancelled) call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                future.completeExceptionally(e)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    response.use { res ->
                        val bodyBytes = readBoundedBytes(res, windowBytes) { unsupportedRange = true }
                        future.complete(
                            RangeResponse(
                                statusCode = res.code,
                                body = bodyBytes,
                                contentRange = res.header("Content-Range"),
                                cacheControl = res.header("Cache-Control"),
                                hasSetCookie = res.header("Set-Cookie") != null,
                                requestSource = requestSource,
                                attempt = attempt,
                            ),
                        )
                    }
                } catch (e: Throwable) {
                    future.completeExceptionally(e)
                }
            }
        })
        return future
    }

    private class RangeResponse(
        val statusCode: Int,
        val body: ByteArray,
        val contentRange: String?,
        val cacheControl: String?,
        val hasSetCookie: Boolean,
        val requestSource: DesktopRangeRequestSource,
        val attempt: Int,
    )

    companion object {
        const val DEFAULT_WINDOW = 512 * 1024
        private const val PREFETCH_ATTEMPTS = 2
        private const val PREFETCH_WAIT_GRACE_MS = 250L
        private val CDN_REFUSAL_CODES = setOf(403, 404, 410)

        /** Cancels oversized/ignored range responses before they can allocate a whole track. */
        private fun readBoundedBytes(response: Response, limit: Int, onOversize: () -> Unit): ByteArray {
            val stream = response.body?.byteStream() ?: return ByteArray(0)
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            stream.use { input ->
                while (true) {
                    val read = input.read(chunk)
                    if (read <= 0) break
                    if (buffer.size() + read > limit) {
                        if (response.code == 200) onOversize()
                        throw IOException("range response exceeded window")
                    }
                    buffer.write(chunk, 0, read)
                }
            }
            return buffer.toByteArray()
        }
    }
}

/**
 * Attaches a [DesktopRangeStream] to an FFmpeg [AVFormatContext] via custom [AVIOContext]
 * so both audio and video decoders share bounded HTTP `Range` reading and clean native disposal.
 */
internal class DesktopWindowedAvio(
    url: String,
    headers: Map<String, String>,
    windowBytes: Int = DesktopRangeStream.DEFAULT_WINDOW,
    cacheIdentity: String = "",
    cache: DesktopAudioCache? = DesktopAudioCache.shared,
    cancelled: () -> Boolean = { false },
    rangeRead: ((Long) -> Unit)? = null,
    prefetchNext: Boolean = false,
    diagnosticsBinding: DesktopPlaybackDiagnosticsBinding? = null,
    onPlaybackRefused: (String, Int) -> Unit = StreamResolver::onDesktopPlaybackRefused,
) : AutoCloseable {
    val source = DesktopRangeStream(
        url = url,
        headers = headers,
        windowBytes = windowBytes,
        cacheIdentity = cacheIdentity,
        cache = cache,
        cancelled = cancelled,
        networkRead = rangeRead,
        prefetchNext = prefetchNext,
        diagnosticsBinding = diagnosticsBinding,
        onPlaybackRefused = onPlaybackRefused,
    )
    private var readPacket: Read_packet_Pointer_BytePointer_int?
    private var seekPacket: Seek_Pointer_long_int?
    private var avio: AVIOContext?
    val formatContext: AVFormatContext = avformat_alloc_context()

    init {
        val scratch = ByteArray(IO_BUFFER_BYTES)
        val read = object : Read_packet_Pointer_BytePointer_int() {
            override fun call(opaque: Pointer?, buffer: BytePointer?, size: Int): Int {
                if (buffer == null) return AVERROR_EOF
                val taken = source.read(scratch, minOf(size, scratch.size))
                if (taken <= 0) return if (source.failure != null) AVERROR_IO else AVERROR_EOF
                buffer.put(scratch, 0, taken)
                return taken
            }
        }
        val seek = object : Seek_Pointer_long_int() {
            override fun call(opaque: Pointer?, offset: Long, whence: Int): Long {
                if (whence == AVSEEK_SIZE) return source.length
                val target = when (whence) {
                    SEEK_CUR -> source.position() + offset
                    SEEK_END -> source.length + offset
                    else -> offset
                }
                source.seek(target)
                return target
            }
        }
        val buffer = BytePointer(av_malloc(IO_BUFFER_BYTES.toLong()))
        val io = avio_alloc_context(buffer, IO_BUFFER_BYTES, 0, null, read, null, seek)
        formatContext.pb(io)
        readPacket = read
        seekPacket = seek
        avio = io
    }

    override fun close() {
        source.close()
        avio?.let {
            av_free(it.buffer())
            it.buffer(null as BytePointer?)
            avio_context_free(it)
        }
        avio = null
        readPacket?.deallocate()
        seekPacket?.deallocate()
        readPacket = null
        seekPacket = null
    }

    companion object {
        const val IO_BUFFER_BYTES = 64 * 1024
        const val VIDEO_WINDOW_BYTES = 1024 * 1024
        private const val AVERROR_IO = -5
        private const val SEEK_CUR = 1
        private const val SEEK_END = 2
    }
}
