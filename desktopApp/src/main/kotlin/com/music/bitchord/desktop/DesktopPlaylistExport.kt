package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlinx.serialization.Serializable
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
        prettyPrint = true
        encodeDefaults = true
    }

    @Serializable
    private data class ExportFile(
        val app: String = "bitchord-custom",
        val schemaVersion: Int = 1,
        val exportedAt: String,
        val playlistId: String,
        val title: String,
        val trackCount: Int,
        val tracks: List<ExportTrack>,
    )

    @Serializable
    private data class ExportArtist(
        val name: String,
        val browseId: String?,
    )

    @Serializable
    private data class ExportTrack(
        val position: Int,
        val videoId: String,
        val setVideoId: String?,
        val title: String,
        val artist: String,
        val artists: List<ExportArtist>,
        val thumbnailUrl: String?,
        val durationText: String?,
        val artistId: String?,
        val albumId: String?,
        val albumName: String?,
        val isVideo: Boolean,
        val isVideoOrigin: Boolean,
        val isAvailable: Boolean,
        val isExplicit: Boolean?,
        val sourceQuality: String?,
        val localUri: String?,
        val localPath: String?,
        val downloadFormat: String?,
        val localDateAddedSeconds: Long?,
        val localDateModifiedSeconds: Long?,
        val playbackSource: String?,
        val playbackSourceType: String?,
        val playbackSourceId: String?,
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
