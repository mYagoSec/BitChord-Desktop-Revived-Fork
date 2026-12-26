package com.music.bitchord.desktop

import com.music.bitchord.data.model.ArtistRef
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.Song
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant

/** Explicit file formats for playlist metadata; audio files are never part of these exports. */
internal object DesktopPlaylistExport {
    enum class Format(val extension: String) {
        JSON("json"),
        CSV("csv"),
    }

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private const val APP_ID = "bitchord-custom"
    private const val SCHEMA_VERSION = 1

    data class ImportedPlaylist(
        val title: String,
        val songs: List<Song>,
    )

    @Serializable
    private data class ExportFile(
        val app: String = APP_ID,
        val schemaVersion: Int = SCHEMA_VERSION,
        val exportedAt: String = "",
        val playlistId: String = "",
        val title: String = "",
        val trackCount: Int = -1,
        val tracks: List<ExportTrack> = emptyList(),
    )

    @Serializable
    private data class ExportArtist(
        val name: String,
        val browseId: String? = null,
    )

    @Serializable
    private data class ExportTrack(
        val position: Int,
        val videoId: String,
        val setVideoId: String? = null,
        val title: String = "",
        val artist: String = "",
        val artists: List<ExportArtist> = emptyList(),
        val thumbnailUrl: String? = null,
        val durationText: String? = null,
        val artistId: String? = null,
        val albumId: String? = null,
        val albumName: String? = null,
        val isVideo: Boolean = false,
        val isVideoOrigin: Boolean? = null,
        val isAvailable: Boolean = true,
        val isExplicit: Boolean? = null,
        val sourceQuality: String? = null,
        val localUri: String? = null,
        val localPath: String? = null,
        val downloadFormat: String? = null,
        val localDateAddedSeconds: Long? = null,
        val localDateModifiedSeconds: Long? = null,
        val playbackSource: String? = null,
        val playbackSourceType: String? = null,
        val playbackSourceId: String? = null,
    )

    fun encodeJson(
        playlistId: String,
        title: String,
        songs: List<Song>,
        exportedAt: String = Instant.now().toString(),
    ): String {
        val tracks = songs.mapIndexed { index, song ->
            ExportTrack(
                position = index + 1,
                videoId = song.videoId,
                setVideoId = song.setVideoId,
                title = song.title,
                artist = song.artist,
                artists = song.artists.map { ExportArtist(it.name, it.browseId) },
                thumbnailUrl = song.thumbnailUrl,
                durationText = song.durationText,
                artistId = song.artistId,
                albumId = song.albumId,
                albumName = song.albumName,
                isVideo = song.isVideo,
                isVideoOrigin = song.isVideoOrigin,
                isAvailable = song.isAvailable,
                isExplicit = song.isExplicit,
                sourceQuality = song.sourceQuality,
                localUri = song.localUri,
                localPath = song.localPath,
                downloadFormat = song.downloadFormat,
                localDateAddedSeconds = song.localDateAddedSeconds,
                localDateModifiedSeconds = song.localDateModifiedSeconds,
                playbackSource = song.playbackSource,
                playbackSourceType = song.playbackSourceType?.name,
                playbackSourceId = song.playbackSourceId,
            )
        }
        return json.encodeToString(
            ExportFile(
                exportedAt = exportedAt,
                playlistId = playlistId,
                title = title,
                trackCount = tracks.size,
                tracks = tracks,
            ),
        )
    }

    /**
     * Decodes a BitChord playlist backup without changing its order or collapsing repeated songs.
     * Validation happens before any local playlist state is written.
     */
    fun decodeJson(content: String): ImportedPlaylist {
        val backup = json.decodeFromString<ExportFile>(content)
        require(backup.app == APP_ID) { "This is not a BitChord playlist backup." }
        require(backup.schemaVersion == SCHEMA_VERSION) {
            "Unsupported BitChord backup version: ${backup.schemaVersion}."
        }
        require(backup.playlistId.isNotBlank()) { "The backup is missing its playlist ID." }
        require(backup.title.isNotBlank()) { "The backup is missing its playlist title." }
        require(backup.trackCount == backup.tracks.size) {
            "The backup track count does not match its track data."
        }

        val orderedTracks = backup.tracks.sortedBy(ExportTrack::position)
        require(orderedTracks.map(ExportTrack::position) == (1..backup.trackCount).toList()) {
            "The backup has missing or duplicate track positions."
        }

        val songs = orderedTracks.mapIndexed { index, track ->
            require(track.videoId.isNotBlank()) { "Track ${index + 1} is missing its video or local ID." }
            Song(
                videoId = track.videoId,
                title = track.title,
                artist = track.artist,
                thumbnailUrl = track.thumbnailUrl,
                durationText = track.durationText,
                artistId = track.artistId,
                artists = track.artists.map { ArtistRef(it.name, it.browseId) },
                albumId = track.albumId,
                albumName = track.albumName,
                isVideo = track.isVideo,
                isVideoOrigin = track.isVideoOrigin ?: track.isVideo,
                setVideoId = track.setVideoId,
                localUri = track.localUri,
                downloadFormat = track.downloadFormat,
                localPath = track.localPath,
                localDateAddedSeconds = track.localDateAddedSeconds,
                localDateModifiedSeconds = track.localDateModifiedSeconds,
                sourceQuality = track.sourceQuality,
                isExplicit = track.isExplicit,
                playbackSource = track.playbackSource,
                playbackSourceType = track.playbackSourceType?.let { PlaybackSourceType.valueOf(it) },
                playbackSourceId = track.playbackSourceId,
                isAvailable = track.isAvailable,
            )
        }
        return ImportedPlaylist(title = backup.title, songs = songs)
    }

    fun readJson(source: Path): ImportedPlaylist =
        decodeJson(Files.readString(source))

    fun encodeCsv(songs: List<Song>): String = buildString {
        val headers = listOf(
            "position", "videoId", "setVideoId", "title", "artist", "artists",
            "thumbnailUrl", "durationText", "artistId", "albumId", "albumName",
            "isVideo", "isVideoOrigin", "isAvailable", "isExplicit", "sourceQuality",
            "localUri", "localPath", "downloadFormat", "localDateAddedSeconds",
            "localDateModifiedSeconds", "playbackSource", "playbackSourceType",
            "playbackSourceId",
        )
        append(headers.joinToString(",") { csv(it) })
        append("\r\n")
        songs.forEachIndexed { index, song ->
            val values = listOf(
                (index + 1).toString(),
                song.videoId,
                song.setVideoId.orEmpty(),
                song.title,
                song.artist,
                song.artists.joinToString("; ") { artist ->
                    if (artist.browseId.isNullOrBlank()) artist.name else "${artist.name} (${artist.browseId})"
                },
                song.thumbnailUrl.orEmpty(),
                song.durationText.orEmpty(),
                song.artistId.orEmpty(),
                song.albumId.orEmpty(),
                song.albumName.orEmpty(),
                song.isVideo.toString(),
                song.isVideoOrigin.toString(),
                song.isAvailable.toString(),
                song.isExplicit?.toString().orEmpty(),
                song.sourceQuality.orEmpty(),
                song.localUri.orEmpty(),
                song.localPath.orEmpty(),
                song.downloadFormat.orEmpty(),
                song.localDateAddedSeconds?.toString().orEmpty(),
                song.localDateModifiedSeconds?.toString().orEmpty(),
                song.playbackSource.orEmpty(),
                song.playbackSourceType?.name.orEmpty(),
                song.playbackSourceId.orEmpty(),
            )
            append(values.joinToString(",") { csv(it) })
            append("\r\n")
        }
    }

    fun write(
        target: Path,
        format: Format,
        playlistId: String,
        title: String,
        songs: List<Song>,
    ) {
        target.parent?.let { Files.createDirectories(it) }
        val content = when (format) {
            Format.JSON -> encodeJson(playlistId, title, songs)
            Format.CSV -> encodeCsv(songs)
        }
        Files.writeString(target, content)
    }

    /** Uses the native Windows Open dialog and returns null when the user cancels. */
    fun chooseJsonSource(): Path? {
        val owner = Frame.getFrames().firstOrNull { it.isDisplayable && it.isActive }
            ?: Frame.getFrames().firstOrNull { it.isDisplayable }
        val temporaryOwner = owner == null
        val parent = owner ?: Frame()
        return try {
            val dialog = FileDialog(parent, "Import BitChord playlist", FileDialog.LOAD)
            dialog.setFilenameFilter { _, name -> name.endsWith(".json", ignoreCase = true) }
            dialog.isVisible = true
            val filename = dialog.file ?: return null
            val directory = dialog.directory ?: return null
            File(directory, filename).toPath()
        } finally {
            if (temporaryOwner) parent.dispose()
        }
    }

    /** Uses the native Windows Save dialog and returns null when the user cancels. */
    fun chooseDestination(title: String, format: Format): Path? {
        val owner = Frame.getFrames().firstOrNull { it.isDisplayable && it.isActive }
            ?: Frame.getFrames().firstOrNull { it.isDisplayable }
        val temporaryOwner = owner == null
        val parent = owner ?: Frame()
        return try {
            val dialog = FileDialog(parent, "Export playlist", FileDialog.SAVE)
            dialog.file = "${safeFilename(title)}.${format.extension}"
            dialog.isVisible = true
            val filename = dialog.file ?: return null
            val directory = dialog.directory ?: return null
            val withExtension = if (filename.endsWith(".${format.extension}", ignoreCase = true)) {
                filename
            } else {
                "$filename.${format.extension}"
            }
            File(directory, withExtension).toPath()
        } finally {
            if (temporaryOwner) parent.dispose()
        }
    }

    private fun safeFilename(value: String): String =
        value.replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), " ")
            .trim()
            .trim('.')
            .take(100)
            .ifBlank { "Playlist" }

    private fun csv(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}
