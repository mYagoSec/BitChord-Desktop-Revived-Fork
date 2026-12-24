package com.music.bitchord.data.innertube

import com.music.bitchord.data.MonotonicClock
import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.InnerTubeLogLevel
import com.metrolist.innertubex.InnerTubeLogger
import com.metrolist.innertubex.cipher.PlayerConfigRepository
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.PoTokenResult
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.TokenProviderCapabilities

import com.metrolist.innertubex.extraction.strategy.PoTokenProviderKind
import com.metrolist.innertubex.extraction.YtConfigParserImpl
import com.metrolist.innertubex.extraction.generateClientPlaybackNonce
import com.metrolist.innertubex.models.YouTubeLocale
import com.music.bitchord.data.Http
import com.music.bitchord.data.TrackLog
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File
import java.util.LinkedHashMap
import java.util.concurrent.ConcurrentHashMap

/** YouTube stream extraction through InnerTubeX's live-benchmarked client catalog and cipher tiers. */
object InnerTubeXResolver {

    private const val TAG = "BitChord"

    /** A stream InnerTubeX found, and the identity its media fetch has to wear. */
    class Extracted(
        val videoId: String,
        val url: String,
        val kbps: Int,
        val mimeType: String,
        val loudnessDb: Double?,
        val clientName: String,
        /** InnerTubeX's catalog id for the exact client variant; what exclusions key on. */
        val profileId: String,
        val headers: Map<String, String>,
    )

    /**
     * Where the remote player config is remembered between runs — the phone's
     * SharedPreferences, a properties file on the desktop.
     */
    interface ConfigStore {
        fun getString(key: String): String?
        fun getLong(key: String): Long?
        fun putString(key: String, value: String)
        fun putLong(key: String, value: Long)
    }

    /** Whether InnerTubeX's DEBUG lines reach the track log — the phone's debug builds. */
    @Volatile
    var debugLogging: Boolean = false

    private var prefs: ConfigStore? = null
    private var poTokens: TokenProvider? = null
    private var playerDir: File? = null
    private val warmupLock = Any()
    private var warmup: Job? = null
    private val warmupPolicy = InnerTubeXWarmupPolicy()
    private val playerCacheMutex = Mutex()
    private val playerCacheConfigured = java.util.concurrent.atomic.AtomicBoolean(false)

    /**
     * @param filesDir where the preprocessed EJS players are kept.
     * @param poTokenProvider the platform's BotGuard minter — the phone's
     *   WebView one. Null where there is none, which leaves the clients that
     *   need a PoToken out of the catalog.
     */
    fun init(filesDir: File, store: ConfigStore, poTokenProvider: TokenProvider?) {
        prefs = store
        poTokens = poTokenProvider
        playerDir = File(filesDir, "innertubex_players").apply { mkdirs() }
    }

    private suspend fun configurePlayerCache() {
        if (playerCacheConfigured.get()) return
        playerCacheMutex.withLock {
            if (!playerCacheConfigured.get()) {
                cipherService.setPreprocessedPlayerCache(::readPlayer, ::writePlayer)
                playerCacheConfigured.set(true)
            }
        }
    }

    private suspend fun ensureWarmed() {
        // The first extraction and the startup task must install the persistent cache only once.
        configurePlayerCache()
        synchronized(warmupLock) {
            if (warmupPolicy.ensureImmediate()) {
                TrackLog.d(TAG, "Promoting InnerTubeX warm-up to immediate for first extraction")
                scheduleWarmLocked(0)
            }
        }
    }

    /**
     * Called by desktop after the window is interactive and account restoration is complete.
     * Config, cipher/EJS and BotGuard preparation runs asynchronously outside the UI startup path.
     */
    fun scheduleWarmupAfterStartup() {
        synchronized(warmupLock) {
            if (warmupPolicy.scheduleAfterStartup()) {
                TrackLog.d(TAG, "Scheduling InnerTubeX warm-up in ${WARM_DELAY_MS}ms after desktop startup")
                scheduleWarmLocked(WARM_DELAY_MS)
            }
        }
    }

    /** Must be called with [warmupLock] held. */
    private fun scheduleWarmLocked(delayMs: Long) {
        warmup?.cancel()
        val generation = warmupPolicy.nextGeneration()
        warmup = scope.launch {
            delay(delayMs)
            val thisJob = currentCoroutineContext()[Job] ?: return@launch
            val mayStart = synchronized(warmupLock) {
                warmup === thisJob && warmupPolicy.markStarted(generation)
            }
            if (!mayStart) return@launch
            val start = MonotonicClock.nowMs()
            runCatching {
                configurePlayerCache()
                currentCoroutineContext().ensureActive()
                val stillCurrent = synchronized(warmupLock) {
                    warmup === thisJob && warmupPolicy.isCurrentGeneration(generation)
                }
                if (!stillCurrent) throw CancellationException("InnerTubeX warm-up was superseded")
                innerTube.cookie = Innertube.cookie
                innerTube.visitorData = Innertube.ensureVisitorData()
                innerTube.locale = YouTubeLocale(gl = Innertube.currentRegion, hl = Innertube.currentLanguage)
                currentCoroutineContext().ensureActive()
                val stillCurrentBeforePrewarm = synchronized(warmupLock) {
                    warmup === thisJob && warmupPolicy.isCurrentGeneration(generation)
                }
                if (!stillCurrentBeforePrewarm) {
                    throw CancellationException("InnerTubeX warm-up was superseded")
                }
                extractor.prewarm()
            }.onFailure { if (it is CancellationException) throw it }
                .onFailure { TrackLog.w(TAG, "InnerTubeX warm-up failed: ${it.message}") }
                .onSuccess { TrackLog.d(TAG, "InnerTubeX warmed in ${MonotonicClock.nowMs() - start}ms") }
        }
    }

    /**
     * EJS preprocessed players, kept across processes. Solving a player from
     * scratch is the 8.7s step; a preprocessed one is reused per player version,
     * so only the first launch after YouTube rotates its player pays it.
     */
    private fun readPlayer(key: String): String? =
        playerDir?.let { File(it, key) }?.takeIf { it.isFile }?.readText()

    private fun writePlayer(key: String, value: String?) {
        val dir = playerDir ?: return
        val file = File(dir, key)
        if (value == null) {
            file.delete()
            return
        }
        val tmp = File(dir, "$key.tmp")
        tmp.writeText(value)
        tmp.renameTo(file)
        // Players rotate every few days; only the newest are worth their megabytes.
        dir.listFiles()?.filter { !it.name.endsWith(".tmp") }?.sortedByDescending { it.lastModified() }
            ?.drop(KEPT_PLAYERS)?.forEach { it.delete() }
    }

    /** The installed PoToken provider, or one that can mint nothing when there is not one. */
    private val tokenProvider = object : TokenProvider {
        override val capabilities: TokenProviderCapabilities
            get() = poTokens?.capabilities ?: TokenProviderCapabilities(providers = emptySet(), usesWebView = false)

        override suspend fun getPoToken(videoId: String, visitorData: String, cookie: String?): PoTokenResult? =
            poTokens?.getPoToken(videoId, visitorData, cookie)

        override suspend fun close() {
            poTokens?.close()
        }
    }

    private val http = HttpClient(OkHttp) {
        engine { preconfigured = Http.client }
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true })
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 20_000
        }
        expectSuccess = false
    }

    private val logger = InnerTubeLogger { event ->
        if (event.level == InnerTubeLogLevel.DEBUG && !debugLogging) return@InnerTubeLogger
        val details = if (event.details.isEmpty()) "" else event.details.entries.joinToString(prefix = " [", postfix = "]") { "${it.key}=${it.value}" }
        val line = "ITX ${event.tag}: ${event.message}$details"
        if (event.level == InnerTubeLogLevel.INFO || event.level == InnerTubeLogLevel.DEBUG) TrackLog.d(TAG, line) else TrackLog.w(TAG, line)
    }

    private val repository = object : PlayerConfigRepository {
        override val enabled: Boolean get() = prefs != null
        override val sourceUrl: String = PLAYER_CONFIG_URL
        override val defaultSourceUrl: String = PLAYER_CONFIG_URL
        override var cachedJson: String
            get() = prefs?.getString("json").orEmpty()
            set(value) { prefs?.putString("json", value) }
        override var cachedAtMs: Long
            get() = prefs?.getLong("cached_at_ms") ?: 0L
            set(value) { prefs?.putLong("cached_at_ms", value) }
        override var cachedSourceUrl: String
            get() = prefs?.getString("source_url").orEmpty()
            set(value) { prefs?.putString("source_url", value) }
        override var cachedEtag: String
            get() = prefs?.getString("etag").orEmpty()
            set(value) { prefs?.putString("etag", value) }
    }

    private val innerTube = InnerTube(http, logger = logger)
    private val remoteStore = RemotePlayerConfigStore(http, repository, logger)
    private val cipherService = YouTubeCipherService(http, remoteStore, logger)
    private val extractor = InnerTubeExtractor(
        configParser = YtConfigParserImpl(http, innerTube, remoteStore, logger),
        cipherService = cipherService,
        innerTube = innerTube,
        tokenProvider = tokenProvider,
        logger = logger,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The media URLs currently mapped to the exact client profile that minted them. */
    private val streamRegistry = InnerTubeXStreamRegistry()

    /**
     * InnerTubeX picks one format per ask and has no bitrate ceiling of its own:
     * [maxKbps] only chooses between its smallest and best rungs, and
     * [requireM4a] asks for its best AAC-in-MP4.
     *
     * @return a stream for [videoId], or null when every client InnerTubeX would
     *   try is refused or [skipClients] has ruled it out.
     * @throws com.metrolist.innertubex.extraction.StreamResolveException with a
     *   reason when InnerTubeX exhausted its catalog.
     */
    suspend fun extract(
        videoId: String,
        maxKbps: Int,
        skipClients: Set<String> = emptySet(),
        requireM4a: Boolean = false,
    ): Extracted? {
        val blocked = excludedFor(videoId) + skipClients
        val visitor = Innertube.ensureVisitorData()
        val hl = Innertube.currentLanguage
        val gl = Innertube.currentRegion
        if (VisionOsClient.PROFILE_ID !in blocked) {
            VisionOsClient.resolveAudio(videoId, maxKbps, requireM4a, visitor, hl, gl)?.let { fast ->
                streamRegistry.remember(fast)
                return fast
            }
        }
        ensureWarmed()
        innerTube.cookie = Innertube.cookie
        innerTube.visitorData = visitor
        innerTube.locale = YouTubeLocale(gl = gl, hl = hl)
        val stream = extractor.extract(
            videoId = videoId,
            hints = ContentHints().withStreamCapabilities(allowHls = false, allowSabr = false, allowBoundedRange = true),
            excludedClients = blocked,
            audioQuality = when {
                requireM4a -> AudioQuality.MP4
                maxKbps <= LOW_KBPS -> AudioQuality.LOW
                else -> AudioQuality.AUTO
            },
            clientPlaybackNonce = generateClientPlaybackNonce(),
        ) ?: return null
        check(stream.sabrBootstrap == null) { "SABR is not supported by this playback engine" }
        val mime = stream.mimeType.orEmpty()
        val extracted = Extracted(
            videoId = videoId,
            url = stream.audioUrl,
            kbps = (stream.bitrate ?: 0) / 1000,
            mimeType = if (stream.codecs.isNullOrBlank()) mime else "$mime; codecs=\"${stream.codecs}\"",
            loudnessDb = stream.loudnessDb,
            clientName = stream.clientName,
            profileId = stream.profileId,
            headers = stream.headers,
        )
        streamRegistry.remember(extracted)
        return extracted
    }

    /** A music video's picture: a video-only stream, and the identity its fetch has to wear. */
    class VideoStream(
        val videoId: String,
        val url: String,
        val width: Int,
        val height: Int,
        val mimeType: String,
        val headers: Map<String, String>,
        /** Every height this video is offered at, largest first — what a quality picker lists. */
        val heights: List<Int>,
    ) {
        val aspect: Float get() = if (height > 0) width.toFloat() / height else 0f
    }

    /**
     * The picture for [videoId], at most [maxHeight] tall, for the player to
     * show over its own audio — as the web player's videoDeck does. The audio
     * this resolves alongside is ignored: the main player already has its own.
     *
     * @return null when InnerTubeX found no video-only stream, which for a
     *   catalogue track (a still image as its "video") is the normal answer.
     */
    suspend fun extractVideo(videoId: String, maxHeight: Int): VideoStream? {
        val blocked = excludedFor(videoId)
        val visitor = Innertube.ensureVisitorData()
        val hl = Innertube.currentLanguage
        val gl = Innertube.currentRegion
        if (VisionOsClient.PROFILE_ID !in blocked) {
            VisionOsClient.resolveVideo(videoId, maxHeight, visitor, hl, gl)?.let { return it }
        }
        ensureWarmed()
        innerTube.cookie = Innertube.cookie
        innerTube.visitorData = visitor
        innerTube.locale = YouTubeLocale(gl = gl, hl = hl)
        val stream = extractor.extract(
            videoId = videoId,
            hints = ContentHints(wantVideo = true, maxVideoHeight = maxHeight)
                .withStreamCapabilities(allowHls = false, allowSabr = false, allowBoundedRange = true),
            excludedClients = blocked,
            audioQuality = AudioQuality.LOW,
            clientPlaybackNonce = generateClientPlaybackNonce(),
        ) ?: return null
        // A live broadcast's video-only URL is a window that ends in seconds,
        // like its audio one; no picture beats a frozen one.
        val url = stream.videoUrl?.takeUnless(StreamResolver::isLiveUrl) ?: return null
        val width = stream.videoWidth ?: 0
        val height = stream.videoHeight ?: 0
        val mime = stream.videoMimeType.orEmpty()
        TrackLog.d(
            TAG,
            "video: ${width}x$height $mime ${stream.videoCodecs.orEmpty()} via ${stream.clientName}",
            about = videoId,
        )
        return VideoStream(
            videoId = videoId,
            url = url,
            width = width,
            height = height,
            mimeType = mime,
            headers = stream.headers,
            heights = (stream.availableVideoHeights.orEmpty() + height)
                .filter { it > 0 }
                .distinct()
                .sortedDescending(),
        )
    }

    /** Headers the media fetch for [url] must carry, when InnerTubeX minted it. */
    fun headersFor(url: String): Map<String, String>? = streamRegistry.headersFor(url)

    /**
     * Records that googlevideo refused [url] mid-playback.
     *
     * @return the videoId it was minted for, or null when InnerTubeX did not mint it.
     */
    fun onRefused(url: String): String? {
        val refused = streamRegistry.onRefused(url) ?: return null
        recordRefused(refused)
        return refused.videoId
    }

    /**
     * Desktop retains the track identity even if the bounded URL registry has evicted a URL.
     * NewPipe's fallback also uses VISIONOS media URLs, so identify that exact profile from the
     * URL's client marker and exclude it before the next resolve.
     */
    fun onRefused(videoId: String, url: String): String {
        val refused = streamRegistry.onRefused(url)
        if (refused != null) {
            recordRefused(refused)
            return refused.videoId
        }
        val fallbackProfile = fallbackProfileIdForUntrackedUrl(url)
        if (fallbackProfile != null) {
            streamRegistry.exclude(videoId, fallbackProfile)
            VisionOsClient.clearCache(videoId)
            TrackLog.w(
                TAG,
                "InnerTubeX: $fallbackProfile refused $videoId without a retained URL record; skipping it for this track",
                about = videoId,
            )
        }
        return videoId
    }

    internal fun fallbackProfileIdForUntrackedUrl(url: String): String? {
        val parsed = url.toHttpUrlOrNull() ?: return null
        if (!parsed.host.endsWith(".googlevideo.com")) return null
        return when (parsed.queryParameter("c")?.uppercase()) {
            VisionOsClient.CLIENT_NAME -> VisionOsClient.PROFILE_ID
            else -> null
        }
    }

    private fun recordRefused(refused: InnerTubeXRefusedStream) {
        TrackLog.w(
            TAG,
            "InnerTubeX: ${refused.profileId} refused ${refused.videoId}; skipping it for this track",
            about = refused.videoId,
        )
        if (refused.profileId == VisionOsClient.PROFILE_ID) {
            VisionOsClient.clearCache(refused.videoId)
        } else {
            // A refused ciphered URL is the signal the remote cipher config may be stale; it has its own cooldown.
            scope.launch { runCatching { cipherService.refreshAfterStreamRejection() } }
        }
    }

    fun exclude(videoId: String, profileId: String) {
        TrackLog.w(TAG, "InnerTubeX: $profileId refused $videoId; skipping it for this track", about = videoId)
        streamRegistry.exclude(videoId, profileId)
    }

    fun onSessionChanged() {
        streamRegistry.clear()
        VisionOsClient.clearCache()
        // A new cookie or visitor means a new player config and PoToken binding,
        // but only re-warm eagerly if fallback extraction was already initialized.
        if (prefs != null) synchronized(warmupLock) {
            if (warmupPolicy.restartAfterSessionChange()) scheduleWarmLocked(0)
        }
    }

    private fun excludedFor(videoId: String): Set<String> = streamRegistry.excludedFor(videoId)

    private const val PLAYER_CONFIG_URL =
        "https://raw.githubusercontent.com/ZemerTeam/zemer-cipher/master/library/src/main/assets/player_configs.json"
    private const val LOW_KBPS = 64
    /** Delay after desktop becomes interactive; first playback promotes it to immediate. */
    private const val WARM_DELAY_MS = 2_000L
    private const val KEPT_PLAYERS = 3
}


/**
 * Keeps the identity of each InnerTubeX-minted media URL so a late CDN refusal can exclude
 * exactly the client profile that produced it, for this video only.
 *
 * This state is isolated from extraction/networking so the attribution and cooldown policy can
 * be tested deterministically without calling YouTube or reflecting into the resolver singleton.
 */
internal data class InnerTubeXRefusedStream(
    val videoId: String,
    val profileId: String,
)

internal class InnerTubeXStreamRegistry(
    private val nowMs: () -> Long = { MonotonicClock.nowMs() },
    private val exclusionMs: Long = 10 * 60 * 1000L,
    private val maxRemembered: Int = 64,
) {
    init {
        require(exclusionMs > 0L)
        require(maxRemembered > 0)
    }

    // Access-ordered and guarded as one unit: updating/reading a URL must not
    // discard every active stream when the bounded registry reaches capacity.
    private val minted = LinkedHashMap<String, InnerTubeXResolver.Extracted>(16, 0.75f, true)
    private val excluded = ConcurrentHashMap<String, ConcurrentHashMap<String, Long>>()

    fun remember(extracted: InnerTubeXResolver.Extracted) {
        synchronized(minted) {
            minted[extracted.url] = extracted
            while (minted.size > maxRemembered) {
                val oldest = minted.entries.iterator()
                if (!oldest.hasNext()) break
                oldest.next()
                oldest.remove()
            }
        }
    }

    fun headersFor(url: String): Map<String, String>? =
        synchronized(minted) { minted[url]?.headers }

    fun onRefused(url: String): InnerTubeXRefusedStream? {
        val refused = synchronized(minted) { minted.remove(url) } ?: return null
        exclude(refused.videoId, refused.profileId)
        return InnerTubeXRefusedStream(refused.videoId, refused.profileId)
    }

    fun exclude(videoId: String, profileId: String) {
        excluded.compute(videoId) { _, current ->
            val profiles = current ?: ConcurrentHashMap()
            profiles[profileId] = nowMs() + exclusionMs
            profiles
        }
    }

    fun excludedFor(videoId: String): Set<String> {
        var activeProfiles = emptySet<String>()
        val now = nowMs()
        excluded.computeIfPresent(videoId) { _, profiles ->
            profiles.entries.removeAll { it.value <= now }
            activeProfiles = profiles.keys.toSet()
            if (profiles.isEmpty()) null else profiles
        }
        return activeProfiles
    }

    fun clear() {
        excluded.clear()
        synchronized(minted) { minted.clear() }
    }
}
