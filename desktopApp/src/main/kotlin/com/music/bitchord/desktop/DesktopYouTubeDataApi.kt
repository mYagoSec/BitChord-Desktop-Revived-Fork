package com.music.bitchord.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.buildJsonObject
import javax.imageio.ImageReader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.Locale
import javax.imageio.ImageIO

/**
 * Narrow YouTube Data API v3 surface for custom playlist artwork.
 *
 * This client deliberately accepts an OAuth access token from its caller. YouTube Music cookies
 * and the Google Drive appData OAuth grant are not interchangeable with this API's grant.
 */
internal class DesktopYouTubeDataApi(
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .build(),
    private val apiBaseUrl: String = API_BASE_URL,
    private val uploadBaseUrl: String = UPLOAD_BASE_URL,
) {
    data class PlaylistImage(
        val id: String,
        val playlistId: String,
        val type: String,
        val width: Int?,
        val height: Int?,
    )

    /** Only values returned explicitly by playlists.list(status.privacyStatus) are accepted. */
    enum class PlaylistPrivacyStatus(val apiValue: String) {
        PRIVATE("private"),
        UNLISTED("unlisted"),
        PUBLIC("public");

        companion object {
            fun fromApiValue(value: String?): PlaylistPrivacyStatus? = when (
                value?.trim()?.lowercase(Locale.ROOT)
            ) {
                "private" -> PRIVATE
                "unlisted" -> UNLISTED
                "public" -> PUBLIC
                else -> null
            }
        }
    }

    /** A channel returned by the authenticated channels.list(mine=true) query. */
    data class OwnedChannel(
        val id: String,
        val title: String,
        val customUrl: String?,
        val description: String?,
        val thumbnailUrl: String?,
    )

    class ApiException(
        val statusCode: Int,
        val reason: String?,
        message: String,
    ) : IOException(message)

    class SelectedChannelNotAuthorizedException(
        val selectedChannelId: String,
    ) : SecurityException("Selected YouTube channel $selectedChannelId is not owned by the authorized Google account")

    class PlaylistNotOwnedException(
        val playlistId: String,
        val selectedChannelId: String,
        val playlistChannelId: String,
    ) : SecurityException(
        "Playlist $playlistId belongs to channel $playlistChannelId, not selected channel $selectedChannelId",
    )

    /**
     * Verifies that the explicitly selected channel is returned by channels.list(mine=true)
     * and exactly matches the playlist's snippet.channelId before any image-list or upload call.
     * It never changes the playlist itself.
     */
    suspend fun setPlaylistImage(
        accessToken: String,
        selectedChannelId: String,
        playlistId: String,
        imageBytes: ByteArray,
        mimeType: String,
    ): PlaylistImage = withContext(Dispatchers.IO) {
        require(accessToken.isNotBlank()) { "YouTube Data API sign-in is required" }
        val selectedId = selectedChannelId.trim()
        require(selectedId.isNotBlank()) { "A YouTube Data API channel must be selected before editing playlist artwork" }
        require(playlistId.isNotBlank()) { "Playlist ID is missing" }
        validateImage(imageBytes, mimeType)

        val ownedChannels = listOwnedChannelsBlocking(accessToken)
        if (ownedChannels.none { it.id == selectedId }) {
            throw SelectedChannelNotAuthorizedException(selectedId)
        }

        val playlistChannelId = playlistChannelId(accessToken, playlistId)
            ?: throw SecurityException("YouTube could not verify this playlist's owner channel")
        if (playlistChannelId != selectedId) {
            throw PlaylistNotOwnedException(playlistId, selectedId, playlistChannelId)
        }

        val existing = findHeroImage(accessToken, playlistId)
        if (existing != null) {
            updateImage(accessToken, existing.id, existing.playlistId, imageBytes, mimeType)
        } else {
            try {
                insertImage(accessToken, playlistId, imageBytes, mimeType)
            } catch (failure: ApiException) {
                // Another BitChord instance (or YouTube client) may have created the hero image
                // after our list call. Re-list and update only when the server confirms that race.
                if (failure.statusCode != 409 || failure.reason != IMAGE_ALREADY_EXISTS) throw failure
                val racedImage = findHeroImage(accessToken, playlistId) ?: throw failure
                updateImage(accessToken, racedImage.id, racedImage.playlistId, imageBytes, mimeType)
            }
        }
    }

    suspend fun listOwnedChannels(accessToken: String): List<OwnedChannel> = withContext(Dispatchers.IO) {
        listOwnedChannelsBlocking(accessToken)
    }

    /**
     * Resolves a public handle only when the returned channel is also present in
     * channels.list(mine=true) for this same OAuth access token. A public handle
     * lookup alone is never treated as proof that the signed-in account owns it.
     */
    suspend fun findOwnedChannelByHandle(
        accessToken: String,
        handle: String,
    ): OwnedChannel? = withContext(Dispatchers.IO) {
        require(accessToken.isNotBlank()) { "YouTube Data API sign-in is required" }
        val requestedHandle = handle.trim()
        require(
            requestedHandle.startsWith("@") &&
                requestedHandle.length > 1 &&
                !requestedHandle.any(Char::isWhitespace) &&
                '/' !in requestedHandle,
        ) { "A public YouTube channel handle is required" }

        val response = getJson(
            accessToken,
            apiUrl(
                "channels",
                listOf(
                    "part" to "id,snippet",
                    "forHandle" to requestedHandle,
                    "maxResults" to "1",
                ),
            ),
        )
        val resolved = response.array("items").firstNotNullOfOrNull { element ->
            element.jsonObjectOrNull()?.toOwnedChannelOrNull()
        } ?: return@withContext null

        resolved.takeIf { candidate ->
            listOwnedChannelsBlocking(accessToken).any { owned -> owned.id == candidate.id }
        }
    }

    /**
     * Reads a playlist's visibility from the YouTube Data API for the caller's explicitly
     * authorized Google account. A missing/mismatched playlist, omitted field, or unknown enum
     * returns null; authorization and transport failures are allowed to propagate to the caller.
     *
     * This is read-only and never infers privacy from playlist ownership or library state.
     */
    suspend fun getPlaylistPrivacyStatus(
        accessToken: String,
        playlistId: String,
    ): PlaylistPrivacyStatus? = withContext(Dispatchers.IO) {
        require(accessToken.isNotBlank()) { "YouTube Data API sign-in is required" }
        val requestedId = playlistId.trim()
        require(requestedId.isNotBlank()) { "Playlist ID is missing" }

        val body = getJson(
            accessToken,
            apiUrl(
                "playlists",
                listOf(
                    "part" to "status",
                    "id" to requestedId,
                    "maxResults" to "1",
                ),
            ),
        )
        val playlist = body.array("items").firstNotNullOfOrNull { element ->
            element.jsonObjectOrNull()?.takeIf { it.string("id") == requestedId }
        } ?: return@withContext null
        val value = playlist["status"]?.jsonObjectOrNull()?.string("privacyStatus")
        PlaylistPrivacyStatus.fromApiValue(value)
    }

    /**
     * Lists only channels the OAuth-authenticated Google user owns. Every page is requested
     * (50 records at a time); repeated page tokens fail closed and IDs are de-duplicated in API order.
     * No YouTube Music profile/page/dataSync identifiers are accepted or inferred here.
     */
    private fun listOwnedChannelsBlocking(accessToken: String): List<OwnedChannel> {
        require(accessToken.isNotBlank()) { "YouTube Data API sign-in is required" }
        val result = linkedMapOf<String, OwnedChannel>()
        val requestedPageTokens = mutableSetOf<String>()
        var pageToken: String? = null
        do {
            val currentPageToken = pageToken
            if (currentPageToken != null && !requestedPageTokens.add(currentPageToken)) {
                throw IOException("YouTube returned a repeated channel-list pagination token")
            }
            val query = mutableListOf(
                "part" to "id,snippet",
                "mine" to "true",
                "maxResults" to "50",
            )
            currentPageToken?.let { query += "pageToken" to it }
            val body = getJson(accessToken, apiUrl("channels", query))
            body.array("items").forEach { element ->
                val channel = element.jsonObjectOrNull()?.toOwnedChannelOrNull() ?: return@forEach
                result.putIfAbsent(channel.id, channel)
            }
            pageToken = body.string("nextPageToken")?.takeIf(String::isNotBlank)
        } while (pageToken != null)
        return result.values.toList()
    }

    private fun playlistChannelId(accessToken: String, playlistId: String): String? {
        val body = getJson(
            accessToken,
            apiUrl(
                "playlists",
                listOf(
                    "part" to "snippet",
                    "id" to playlistId,
                    "maxResults" to "1",
                ),
            ),
        )
        return body.array("items").firstOrNull()?.jsonObjectOrNull()
            ?.get("snippet")?.jsonObjectOrNull()
            ?.string("channelId")
    }

    private fun findHeroImage(accessToken: String, playlistId: String): PlaylistImage? {
        val body = getJson(
            accessToken,
            apiUrl(
                "playlistImages",
                listOf(
                    "part" to "snippet",
                    "playlistId" to playlistId,
                    "maxResults" to "50",
                ),
            ),
        )
        return body.array("items").firstNotNullOfOrNull { element ->
            val item = element.jsonObjectOrNull() ?: return@firstNotNullOfOrNull null
            val snippet = item["snippet"]?.jsonObjectOrNull() ?: return@firstNotNullOfOrNull null
            if (snippet.string("type") != IMAGE_TYPE_HERO) return@firstNotNullOfOrNull null
            PlaylistImage(
                id = item.string("id") ?: return@firstNotNullOfOrNull null,
                playlistId = snippet.string("playlistId") ?: playlistId,
                type = IMAGE_TYPE_HERO,
                width = snippet.int("width"),
                height = snippet.int("height"),
            )
        }
    }

    private fun insertImage(
        accessToken: String,
        playlistId: String,
        imageBytes: ByteArray,
        mimeType: String,
    ): PlaylistImage {
        val metadata = buildJsonObject {
            put(
                "snippet",
                buildJsonObject {
                    put("playlistId", playlistId)
                    put("type", IMAGE_TYPE_HERO)
                },
            )
        }
        val url = uploadUrl("playlistImages", listOf("part" to "snippet", "uploadType" to "multipart"))
        val body = uploadMultipart(accessToken, url, "POST", metadata.toString().toByteArray(), imageBytes, mimeType)
        return body.toPlaylistImage(playlistId)
    }

    private fun updateImage(
        accessToken: String,
        imageId: String,
        playlistId: String,
        imageBytes: ByteArray,
        mimeType: String,
    ): PlaylistImage {
        // The official media-upload update route rejects both the part query parameter and snippet.
        val metadata = buildJsonObject { put("id", imageId) }
        val body = uploadMultipart(
            accessToken = accessToken,
            url = uploadUrl("playlistImages", listOf("uploadType" to "multipart")),
            method = "PUT",
            metadataBytes = metadata.toString().toByteArray(),
            imageBytes = imageBytes,
            mimeType = mimeType,
        )
        return body.toPlaylistImage(playlistId)
    }

    private fun getJson(accessToken: String, url: String): JsonObject {
        val request = HttpRequest.newBuilder(URI(url))
            .timeout(Duration.ofSeconds(30))
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .GET()
            .build()
        return execute(request)
    }

    private fun uploadMultipart(
        accessToken: String,
        url: String,
        method: String,
        metadataBytes: ByteArray,
        imageBytes: ByteArray,
        mimeType: String,
    ): JsonObject {
        val boundary = "bitchord-" + java.lang.Long.toHexString(System.nanoTime())
        val body = ByteArrayOutputStream(metadataBytes.size + imageBytes.size + 512).apply {
            write("--$boundary\r\n".toByteArray(StandardCharsets.UTF_8))
            write("Content-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray(StandardCharsets.UTF_8))
            write(metadataBytes)
            write("\r\n--$boundary\r\n".toByteArray(StandardCharsets.UTF_8))
            write("Content-Type: $mimeType\r\n".toByteArray(StandardCharsets.UTF_8))
            write("Content-Transfer-Encoding: binary\r\n\r\n".toByteArray(StandardCharsets.UTF_8))
            write(imageBytes)
            write("\r\n--$boundary--\r\n".toByteArray(StandardCharsets.UTF_8))
        }.toByteArray()

        val request = HttpRequest.newBuilder(URI(url))
            .timeout(Duration.ofSeconds(90))
            .header("Authorization", "Bearer $accessToken")
            .header("Content-Type", "multipart/related; boundary=$boundary")
            .method(method, HttpRequest.BodyPublishers.ofByteArray(body))
            .build()
        return execute(request)
    }

    private fun execute(request: HttpRequest): JsonObject {
        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        val parsed = response.body().takeIf(String::isNotBlank)?.let { raw ->
            runCatching { json.parseToJsonElement(raw).jsonObjectOrNull() }.getOrNull()
        }
        if (response.statusCode() !in 200..299) {
            val error = parsed?.get("error")?.jsonObjectOrNull()
            val firstDetail = (error?.get("errors") as? JsonArray)?.firstOrNull()?.jsonObjectOrNull()
            val reason = firstDetail?.string("reason")
            val message = error?.string("message")
                ?: "YouTube Data API request failed (HTTP ${response.statusCode()})"
            throw ApiException(response.statusCode(), reason, message)
        }
        return parsed ?: throw IOException("YouTube Data API returned an empty or invalid response")
    }

    private fun validateImage(bytes: ByteArray, mimeType: String) {
        require(bytes.isNotEmpty()) { "The selected image is empty" }
        require(bytes.size <= MAX_IMAGE_BYTES) { "YouTube playlist images must be 50 MiB or smaller" }
        require(mimeType == MIME_JPEG || mimeType == MIME_PNG) {
            "Choose a JPEG or PNG image"
        }

        val input = ImageIO.createImageInputStream(ByteArrayInputStream(bytes))
            ?: throw IllegalArgumentException("The selected file is not a readable image")
        var reader: ImageReader? = null
        try {
            reader = ImageIO.getImageReaders(input).asSequence().firstOrNull()
                ?: throw IllegalArgumentException("The selected file is not a supported JPEG or PNG image")
            reader.input = input
            val format = reader.formatName
            val formatMatchesMime = when (mimeType) {
                MIME_JPEG -> format.equals("JPEG", ignoreCase = true)
                MIME_PNG -> format.equals("PNG", ignoreCase = true)
                else -> false
            }
            require(formatMatchesMime) { "The selected file contents do not match its image type" }

            val width = reader.getWidth(0)
            val height = reader.getHeight(0)
            require(width > 0 && height > 0) { "The selected image has invalid dimensions" }
            val squareRatio = minOf(width, height).toDouble() / maxOf(width, height).toDouble()
            require(squareRatio >= MIN_SQUARE_RATIO) {
                "YouTube playlist artwork must be square (within 5%); crop the image before uploading"
            }
        } finally {
            reader?.dispose()
            input.close()
        }
    }

    private fun apiUrl(path: String, query: List<Pair<String, String>>): String =
        buildUrl(apiBaseUrl, path, query)

    private fun uploadUrl(path: String, query: List<Pair<String, String>> = emptyList()): String =
        buildUrl(uploadBaseUrl, path, query)

    private fun buildUrl(base: String, path: String, query: List<Pair<String, String>>): String =
        buildString {
            append(base.trimEnd('/')).append('/').append(path.trimStart('/'))
            if (query.isNotEmpty()) {
                append('?')
                append(query.joinToString("&") { (key, value) -> "${enc(key)}=${enc(value)}" })
            }
        }

    private fun enc(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)

    private fun JsonObject.toOwnedChannelOrNull(): OwnedChannel? {
        val channelId = string("id")?.takeIf(String::isNotBlank) ?: return null
        val snippet = this["snippet"]?.jsonObjectOrNull()
        val thumbnails = snippet?.get("thumbnails")?.jsonObjectOrNull()
        val thumbnailUrl = listOf("high", "medium", "default").firstNotNullOfOrNull { size ->
            thumbnails?.get(size)?.jsonObjectOrNull()
                ?.string("url")
                ?.takeIf(String::isNotBlank)
        }
        return OwnedChannel(
            id = channelId,
            title = snippet?.string("title")?.takeIf(String::isNotBlank) ?: channelId,
            customUrl = snippet?.string("customUrl")?.takeIf(String::isNotBlank),
            description = snippet?.string("description")?.takeIf(String::isNotBlank),
            thumbnailUrl = thumbnailUrl,
        )
    }

    private fun JsonObject.toPlaylistImage(fallbackPlaylistId: String): PlaylistImage {
        val snippet = this["snippet"]?.jsonObjectOrNull()
        return PlaylistImage(
            id = string("id") ?: throw IOException("YouTube did not return the playlist image ID"),
            playlistId = snippet?.string("playlistId") ?: fallbackPlaylistId,
            type = snippet?.string("type") ?: IMAGE_TYPE_HERO,
            width = snippet?.int("width"),
            height = snippet?.int("height"),
        )
    }

    private fun JsonObject.string(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        this[key]?.jsonPrimitive?.contentOrNull?.toIntOrNull()

    private fun JsonObject.array(key: String): JsonArray =
        this[key] as? JsonArray ?: JsonArray(emptyList())

    private fun JsonElement.jsonObjectOrNull(): JsonObject? = this as? JsonObject

    companion object {
        private const val API_BASE_URL = "https://youtube.googleapis.com/youtube/v3"
        private const val UPLOAD_BASE_URL = "https://youtube.googleapis.com/upload/youtube/v3"
        private const val IMAGE_TYPE_HERO = "hero"
        private const val MIME_JPEG = "image/jpeg"
        private const val MIME_PNG = "image/png"
        private const val IMAGE_ALREADY_EXISTS = "imageTypeAlreadyExists"
        private const val MAX_IMAGE_BYTES = 50L * 1024L * 1024L
        private const val MIN_SQUARE_RATIO = 0.95
        private val json = Json { ignoreUnknownKeys = true }
    }
}
