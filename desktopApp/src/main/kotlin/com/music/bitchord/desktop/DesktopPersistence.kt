package com.music.bitchord.desktop

import com.music.bitchord.data.lyrics.LyricsSource
import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.Song
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID
import java.util.prefs.Preferences

/** Small OS-backed store for desktop state; no Android Context is required. */
class DesktopPersistence internal constructor(internal val preferences: Preferences) {
    constructor() : this(Preferences.userRoot().node(DesktopAppIdentity.PREFERENCES_NODE))
    private val sourceJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun likedIds(): Set<String> = readLines(KEY_LIKED_IDS).toSet()

    fun saveLikedIds(ids: Set<String>) = writeLines(KEY_LIKED_IDS, ids.toList())

    /** Thumbed-down tracks. */
    fun dislikedIds(): Set<String> = readLines(KEY_DISLIKED_IDS).toSet()

    fun saveDislikedIds(ids: Set<String>) = writeLines(KEY_DISLIKED_IDS, ids.toList())

    /** Every lyric database, in the order they are asked. */
    fun lyricsSourceOrder(): List<String> =
        // The phone's rule for a saved order meeting a newer build: hidden sources drop out, a new
        // one slots in beside its declared neighbour.
        LyricsSource.ordered(readNames(DesktopLyricsClient.KEY_LYRICS_ORDER).mapNotNull(::lyricsSourceNamed))
            .map { it.label }

    fun saveLyricsSourceOrder(names: List<String>) =
        saveString(DesktopLyricsClient.KEY_LYRICS_ORDER, names.joinToString(","))

    /** The ticked sources. */
    fun lyricsEnabledSources(): Set<String> {
        val known = DesktopLyricsClient.sources.map { it.name }
        val stored = string(DesktopLyricsClient.KEY_LYRICS_SOURCES, UNSET)
        if (stored == UNSET) return known.toSet()
        val ticked = stored.split(',').map(String::trim).filter(String::isNotBlank).toSet()
        val offered = readNames(DesktopLyricsClient.KEY_LYRICS_SOURCES_SEEN).toSet()
        return ticked + known.filterNot { it in offered }
    }

    fun saveLyricsEnabledSources(names: Set<String>) {
        saveString(DesktopLyricsClient.KEY_LYRICS_SOURCES, names.joinToString(","))
        // Whatever was on screen when this was saved has now been offered, so a source left
        // unticked here is a decision rather than an omission.
        saveString(
            DesktopLyricsClient.KEY_LYRICS_SOURCES_SEEN,
            DesktopLyricsClient.sources.joinToString(",") { it.name },
        )
    }

    private fun readNames(key: String): List<String> =
        string(key, "").split(',').map(String::trim).filter(String::isNotBlank)

    /**
     * Distinguishes "never chosen" from "chosen to be empty", which a plain blank string cannot.
     */
    private val UNSET = "\u0000unset"

    fun history(): List<Song> = latestHistory ?: readSongs(KEY_HISTORY)

    fun saveHistory(songs: List<Song>) {
        val snapshot = songs.take(MAX_HISTORY)
        synchronized(playbackSnapshotLock) {
            latestHistory = snapshot
            DesktopPlaybackWrites.submit(KEY_HISTORY) {
                DesktopPreferenceChunks.write(preferences, KEY_HISTORY, snapshot.map(::encodeSong).joinToString("\n"), flush = false)
                preferences.flush()
            }
        }
    }

    fun queue(): List<Song> = latestQueue?.first ?: readSongs(KEY_QUEUE)

    fun saveQueue(songs: List<Song>, index: Int? = null) {
        val snapshot = songs.take(MAX_QUEUE)
        synchronized(playbackSnapshotLock) {
            latestQueue = snapshot to index
            DesktopPlaybackWrites.submit(KEY_QUEUE) {
                // Queue and cursor belong to one ordered snapshot; serialize only on the writer.
                DesktopPreferenceChunks.write(preferences, KEY_QUEUE, snapshot.map(::encodeSong).joinToString("\n"), flush = false)
                if (index != null) DesktopPreferenceChunks.write(preferences, "queue_index", index.toString(), flush = false)
                preferences.flush()
            }
        }
    }

    /** Tracks pinned to YouTube's own upload — see [DesktopOriginalVersion]. */
    internal fun originalVersionIds(): Set<String> = readLines(KEY_ORIGINAL_VERSIONS).toSet()

    internal fun saveOriginalVersionIds(ids: Set<String>) = writeLines(KEY_ORIGINAL_VERSIONS, ids.toList())

    fun downloads(): List<Song> = readSongs(KEY_DOWNLOADS)

    fun saveDownloads(songs: List<Song>) = writeSongs(KEY_DOWNLOADS, songs)

    /** Source playlists whose tracks were requested for offline download. Kept separate from
     * editable local playlists so an online playlist is never accidentally modified. */
    fun downloadedPlaylists(): List<DesktopPlaylist> =
        readLines(KEY_DOWNLOADED_PLAYLISTS).mapNotNull(::decodePlaylist)

    fun saveDownloadedPlaylists(playlists: List<DesktopPlaylist>) =
        writeLines(KEY_DOWNLOADED_PLAYLISTS, playlists.map(DesktopPlaylist::toPreferenceLine))

    fun playlists(): List<DesktopPlaylist> = readLines(KEY_PLAYLISTS).mapNotNull(::decodePlaylist)

    fun savePlaylists(playlists: List<DesktopPlaylist>) = writeLines(KEY_PLAYLISTS, playlists.map(DesktopPlaylist::toPreferenceLine))

    fun boolean(key: String, default: Boolean): Boolean = preferences.getBoolean(key, default)

    fun saveBoolean(key: String, value: Boolean) = preferences.putBoolean(key, value)

    fun int(key: String, default: Int): Int = preferences.getInt(key, default)

    fun saveInt(key: String, value: Int) = preferences.putInt(key, value)

    fun float(key: String, default: Float): Float = preferences.getFloat(key, default)

    fun saveFloat(key: String, value: Float) = preferences.putFloat(key, value)

    fun sourceEnabled(sourceId: String): Boolean = boolean("source_${sourceId}_enabled", true)

    fun saveSourceEnabled(sourceId: String, enabled: Boolean) =
        saveBoolean("source_${sourceId}_enabled", enabled)

    /** The source list is the desktop equivalent of Android's encrypted SourceRegistry state. */
    internal fun sourceConfigs(): List<DesktopSourceConfig> {
        val protected = DesktopPreferenceChunks.read(preferences, KEY_SOURCE_CONFIGS_PROTECTED)
        val legacy = DesktopPreferenceChunks.read(preferences, KEY_SOURCE_CONFIGS)
        val raw = if (protected != null) {
            runCatching { Base64.getDecoder().decode(protected) }.getOrNull()
                ?.let(DesktopWindowsCrypto::unprotect)
                ?.toString(StandardCharsets.UTF_8)
        } else {
            legacy
        }
        val stored = raw?.let {
            runCatching { sourceJson.decodeFromString<List<DesktopSourceConfig>>(it) }.getOrNull()
        }
        // Something is stored and could not be read.
        if ((raw != null || protected != null) && stored == null) {
            DesktopTrackLog.log("stored sources could not be read; leaving them untouched")
            return listOf(
                DesktopSourceConfig("jiosaavn", DesktopSourceKind.JIOSAAVN, enabled = sourceEnabled("jiosaavn")),
                DesktopSourceConfig("youtube", DesktopSourceKind.YOUTUBE),
            )
        }
        // A build-seeded module index is no longer carried, and the one this app used to ship has
        // been withdrawn — it answers HTTP 404 now.
        val initial = (stored ?: migrateLegacySources())
            .filterNot { it.kind == DesktopSourceKind.MODULE }
        val withBuiltIns = initial.toMutableList().apply {
            if (none { it.kind == DesktopSourceKind.JIOSAAVN }) {
                add(
                    DesktopSourceConfig(
                        "jiosaavn",
                        DesktopSourceKind.JIOSAAVN,
                        enabled = sourceEnabled("jiosaavn"),
                    ),
                )
            }
            if (none { it.kind == DesktopSourceKind.YOUTUBE }) {
                add(DesktopSourceConfig("youtube", DesktopSourceKind.YOUTUBE))
            }
        }

        // YouTube remains the non-removable catalogue fallback, matching the Android source
        // registry.
        val normalized = withBuiltIns.map {
            if (it.kind == DesktopSourceKind.YOUTUBE && !it.enabled) it.copy(enabled = true) else it
        }.inSourceOrder()
        if (stored == null || normalized != stored || (DesktopPlatform.isWindows && protected == null)) {
            saveSourceConfigs(normalized)
            if (DesktopPlatform.isWindows && stored == null) {
                DesktopPreferenceChunks.remove(preferences, KEY_MODULE_INDEX_URL)
            }
        }
        return normalized
    }

    internal fun saveSourceConfigs(configs: List<DesktopSourceConfig>) {
        val normalized = configs.map { config ->
            if (config.kind == DesktopSourceKind.ADDON) {
                config.copy(baseUrl = DesktopAddonClient.normalizeBase(config.baseUrl))
            } else {
                config
            }
        }
        val raw = sourceJson.encodeToString(normalized)
        if (DesktopPlatform.isWindows) {
            val sealed = DesktopWindowsCrypto.protect(raw.toByteArray(StandardCharsets.UTF_8))
                ?: error("Windows could not protect the configured source credentials")
            DesktopPreferenceChunks.write(
                preferences,
                KEY_SOURCE_CONFIGS_PROTECTED,
                Base64.getEncoder().encodeToString(sealed),
            )
            DesktopPreferenceChunks.remove(preferences, KEY_SOURCE_CONFIGS)
        } else {
            DesktopPreferenceChunks.write(preferences, KEY_SOURCE_CONFIGS, raw)
        }
    }

    /** The stream ceiling in force. */
    internal fun audioQuality(): DesktopAudioQuality =
        DesktopAudioQuality.stored(
            preferences.get(KEY_AUDIO_QUALITY, null),
            hasFourRungs = preferences.getBoolean(KEY_AUDIO_QUALITY_RUNGS, false),
        )

    internal fun saveAudioQuality(value: DesktopAudioQuality) {
        preferences.put(KEY_AUDIO_QUALITY, value.name)
        preferences.putBoolean(KEY_AUDIO_QUALITY_RUNGS, true)
        runCatching { preferences.flush() }
    }

    fun string(key: String, default: String = ""): String =
        (if (key == "queue_index") latestQueue?.second?.toString() else null)
            ?: DesktopPreferenceChunks.read(preferences, key) ?: default

    fun saveString(key: String, value: String) =
        DesktopPreferenceChunks.write(preferences, key, value)

    /** A configured module index, when one is still set up. */
    fun moduleIndexUrl(): String =
        sourceConfigs().firstOrNull { it.kind == DesktopSourceKind.CUSTOM_MODULE }?.baseUrl.orEmpty()

    /** The single module URL older desktop builds stored, as a source entry. */
    private fun migrateLegacySources(): List<DesktopSourceConfig> {
        val legacyUrl = string(KEY_MODULE_INDEX_URL).trim()
        if (legacyUrl.isBlank()) return emptyList()
        return listOf(
            DesktopSourceConfig(
                id = "custom-module",
                kind = DesktopSourceKind.CUSTOM_MODULE,
                baseUrl = legacyUrl,
                enabled = sourceEnabled("module"),
            ),
        )
    }

    private fun readSongs(key: String): List<Song> = readLines(key).mapNotNull(::decodeSong)

    private fun writeSongs(key: String, songs: List<Song>) =
        writeLines(key, songs.map(::encodeSong))

    private fun readLines(key: String): List<String> =
        DesktopPreferenceChunks.read(preferences, key).orEmpty()
            .split('\n')
            .filter(String::isNotBlank)

    private fun writeLines(key: String, lines: List<String>) =
        DesktopPreferenceChunks.write(preferences, key, lines.joinToString("\n"))

    private fun encodeSong(song: Song): String = listOf(
        song.videoId,
        song.title,
        song.artist,
        song.thumbnailUrl.orEmpty(),
        song.durationText.orEmpty(),
        song.artistId.orEmpty(),
        song.albumId.orEmpty(),
        song.albumName.orEmpty(),
        song.localUri.orEmpty(),
        song.localPath.orEmpty(),
        song.isVideo.toString(),
        song.isVideoOrigin.toString(),
        song.setVideoId.orEmpty(),
        song.fromAutoplay.toString(),
        song.localDateAddedSeconds?.toString().orEmpty(),
        song.localDateModifiedSeconds?.toString().orEmpty(),
        song.sourceQuality.orEmpty(),
        song.isExplicit?.toString().orEmpty(),
        song.isAvailable.toString(),
        encodeArtistRefs(song.artists),
        song.downloadFormat.orEmpty(),
        song.playbackSource.orEmpty(),
        song.playbackSourceType?.name.orEmpty(),
        song.playbackSourceId.orEmpty(),
    ).joinToString(DELIMITER, transform = ::encode)

    private fun decodeSong(value: String): Song? {
        val fields = value.split(DELIMITER).map(::decode)
        if (fields.size < 10 || fields[0].isBlank()) return null
        val isVideo = fields.getOrNull(10)?.toBooleanStrictOrNull() ?: false
        return Song(
            videoId = fields[0],
            title = fields[1],
            artist = fields[2],
            thumbnailUrl = fields[3].ifBlank { null },
            durationText = fields[4].ifBlank { null },
            artistId = fields[5].ifBlank { null },
            albumId = fields[6].ifBlank { null },
            albumName = fields[7].ifBlank { null },
            localUri = fields[8].ifBlank { null },
            localPath = fields[9].ifBlank { null },
            isVideo = isVideo,
            isVideoOrigin = fields.getOrNull(11)?.toBooleanStrictOrNull() ?: isVideo,
            setVideoId = fields.getOrNull(12)?.ifBlank { null },
            fromAutoplay = fields.getOrNull(13)?.toBooleanStrictOrNull() ?: false,
            localDateAddedSeconds = fields.getOrNull(14)?.toLongOrNull(),
            localDateModifiedSeconds = fields.getOrNull(15)?.toLongOrNull(),
            sourceQuality = fields.getOrNull(16)?.ifBlank { null },
            isExplicit = fields.getOrNull(17)?.toBooleanStrictOrNull(),
            isAvailable = fields.getOrNull(18)?.toBooleanStrictOrNull() ?: true,
            artists = decodeArtistRefs(fields.getOrNull(19).orEmpty()),
            downloadFormat = fields.getOrNull(20)?.ifBlank { null },
            playbackSource = fields.getOrNull(21)?.ifBlank { null },
            playbackSourceType = fields.getOrNull(22)?.takeIf(String::isNotBlank)?.let { value ->
                runCatching { PlaybackSourceType.valueOf(value) }.getOrNull()
            },
            playbackSourceId = fields.getOrNull(23)?.ifBlank { null },
        )
    }

    internal fun encodePlaylistSnapshot(playlist: DesktopPlaylist): String = playlist.toPreferenceLine()

    internal fun decodePlaylistSnapshot(value: String): DesktopPlaylist? = decodePlaylist(value)

    private fun decodePlaylist(value: String): DesktopPlaylist? {
        val fields = value.split(PLAYLIST_DELIMITER)
        if (fields.size < 3) return null
        val id = decode(fields[0]).ifBlank { return null }
        val title = decode(fields[1]).ifBlank { return null }
        val songs = fields[2].split(SONG_DELIMITER).filter(String::isNotBlank).mapNotNull(::decodeSong)
        return DesktopPlaylist(id, title, songs)
    }

    private fun encode(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decode(value: String): String =
        runCatching { String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8) }.getOrDefault("")

    private companion object {
        private val playbackSnapshotLock = Any()
        @Volatile private var latestQueue: Pair<List<Song>, Int?>? = null
        @Volatile private var latestHistory: List<Song>? = null
        const val KEY_LIKED_IDS = "liked_ids"
        const val KEY_DISLIKED_IDS = "disliked_ids"
        const val KEY_HISTORY = "history"
        const val KEY_QUEUE = "queue"
        const val KEY_DOWNLOADS = "downloads"
        const val KEY_DOWNLOADED_PLAYLISTS = "downloaded_playlists"
        const val KEY_PLAYLISTS = "playlists"
        const val KEY_MODULE_INDEX_URL = "module_index_url"
        private const val KEY_ORIGINAL_VERSIONS = "original_versions"
        private const val KEY_AUDIO_QUALITY = "audio_quality"
        private const val KEY_AUDIO_QUALITY_RUNGS = "audio_quality_rungs"
        const val KEY_SOURCE_CONFIGS = "source_configs"
        const val KEY_SOURCE_CONFIGS_PROTECTED = "source_configs_dpapi_v1"
        const val MAX_HISTORY = 100
        const val MAX_QUEUE = 200
        const val DELIMITER = "|"
        const val PLAYLIST_DELIMITER = "#"
        const val SONG_DELIMITER = ";"
    }
}

data class DesktopPlaylist(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val songs: List<Song> = emptyList(),
)

private fun DesktopPlaylist.toPreferenceLine(): String = listOf(
    Base64.getUrlEncoder().withoutPadding().encodeToString(id.toByteArray(StandardCharsets.UTF_8)),
    Base64.getUrlEncoder().withoutPadding().encodeToString(title.toByteArray(StandardCharsets.UTF_8)),
    songs.joinToString(";") { song ->
        listOf(
            song.videoId,
            song.title,
            song.artist,
            song.thumbnailUrl.orEmpty(),
            song.durationText.orEmpty(),
            song.artistId.orEmpty(),
            song.albumId.orEmpty(),
            song.albumName.orEmpty(),
            song.localUri.orEmpty(),
            song.localPath.orEmpty(),
            song.isVideo.toString(),
            song.isVideoOrigin.toString(),
            song.setVideoId.orEmpty(),
            song.fromAutoplay.toString(),
            song.localDateAddedSeconds?.toString().orEmpty(),
            song.localDateModifiedSeconds?.toString().orEmpty(),
            song.sourceQuality.orEmpty(),
            song.isExplicit?.toString().orEmpty(),
            song.isAvailable.toString(),
            encodeArtistRefs(song.artists),
            song.downloadFormat.orEmpty(),
            song.playbackSource.orEmpty(),
            song.playbackSourceType?.name.orEmpty(),
            song.playbackSourceId.orEmpty(),
        ).joinToString("|", transform = { field ->
            Base64.getUrlEncoder().withoutPadding().encodeToString(field.toByteArray(StandardCharsets.UTF_8))
        })
    },
).joinToString("#")

/**
 * Artist credits are nested Base64 fields so commas, colons, pipes and non-ASCII names remain
 * lossless inside the existing pipe-delimited, outer-Base64 song record.
 */
private fun encodeArtistRefs(artists: List<ArtistRef>): String =
    artists.joinToString(",") { artist ->
        val name = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(artist.name.toByteArray(StandardCharsets.UTF_8))
        val browseId = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(artist.browseId.orEmpty().toByteArray(StandardCharsets.UTF_8))
        "$name:$browseId"
    }

private fun decodeArtistRefs(value: String): List<ArtistRef> {
    if (value.isBlank()) return emptyList()
    val decoder = Base64.getUrlDecoder()
    return value.split(",").mapNotNull { entry ->
        val separator = entry.indexOf(':')
        if (separator < 0) return@mapNotNull null
        val name = runCatching {
            String(decoder.decode(entry.substring(0, separator)), StandardCharsets.UTF_8)
        }.getOrNull() ?: return@mapNotNull null
        val browseId = runCatching {
            String(decoder.decode(entry.substring(separator + 1)), StandardCharsets.UTF_8)
        }.getOrNull() ?: return@mapNotNull null
        ArtistRef(name = name, browseId = browseId.ifBlank { null })
    }
}

/** Preserve playlist ordering and metadata, but play the actual verified local files. */
internal fun DesktopPlaylist.availableDownloads(downloads: List<Song>): List<Song> {
    if (songs.isEmpty() || downloads.isEmpty()) return emptyList()
    val localById = downloads.filter(DesktopDownloadManager::isSaved).associateBy(Song::videoId)
    return songs.mapNotNull { localById[it.videoId] }.distinctBy(Song::videoId)
}


/** Server-side playlist sort choices remembered per signed-in account/profile. */
internal object DesktopPlaylistServerSortPreferences {
    private const val KEY = "playlist_server_sort_modes_v1"
    private val persistence = DesktopPersistence()
    private val lock = Any()
    private var cache: MutableMap<String, com.music.bitchord.data.model.PlaylistVideoOrder>? = null

    private fun identity(accountId: String?, profileId: String?, browseId: String): String =
        listOf(accountId.orEmpty(), profileId.orEmpty(), browseId).joinToString("\u0000")

    private fun entries(): MutableMap<String, com.music.bitchord.data.model.PlaylistVideoOrder> {
        cache?.let { return it }
        val decoder = Base64.getUrlDecoder()
        val parsed = persistence.string(KEY).lineSequence().mapNotNull { line ->
            val separator = line.indexOf(':')
            if (separator <= 0) return@mapNotNull null
            val key = runCatching {
                String(decoder.decode(line.substring(0, separator)), StandardCharsets.UTF_8)
            }.getOrNull() ?: return@mapNotNull null
            val order = runCatching {
                com.music.bitchord.data.model.PlaylistVideoOrder.valueOf(line.substring(separator + 1))
            }.getOrNull() ?: return@mapNotNull null
            key to order
        }.toMap().toMutableMap()
        cache = parsed
        return parsed
    }

    fun get(accountId: String?, profileId: String?, browseId: String): com.music.bitchord.data.model.PlaylistVideoOrder? =
        synchronized(lock) { entries()[identity(accountId, profileId, browseId)] }

    fun save(
        accountId: String?,
        profileId: String?,
        browseId: String,
        order: com.music.bitchord.data.model.PlaylistVideoOrder,
    ) = synchronized(lock) {
        val updated = entries().apply { put(identity(accountId, profileId, browseId), order) }
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val encoded = updated.entries.sortedBy { it.key }
            .joinToString("\n") { (key, value) ->
                encoder.encodeToString(key.toByteArray(StandardCharsets.UTF_8)) + ":" + value.name
            }
        persistence.saveString(KEY, encoded)
    }
}
