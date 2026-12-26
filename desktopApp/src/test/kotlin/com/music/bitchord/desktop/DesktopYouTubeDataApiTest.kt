package com.music.bitchord.desktop

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import javax.imageio.ImageIO

class DesktopYouTubeDataApiTest {

    @Test
    fun uploadsNewHeroImageOnlyAfterVerifyingPlaylistOwner() = withServer { server ->
        val result = runBlocking {
            server.api().setPlaylistImage("access-token", "channel-owned", "playlist-1", png(128, 128), "image/png")
        }

        assertEquals("created-image", result.id)
        assertEquals("playlist-1", result.playlistId)
        assertEquals(1, server.imageListCalls)
        assertEquals(1, server.uploads.size)
        val upload = server.uploads.single()
        assertEquals("POST", upload.method)
        assertTrue(upload.query.contains("part=snippet"))
        assertTrue(upload.query.contains("uploadType=multipart"))
        assertTrue(upload.body.contains("\"playlistId\":\"playlist-1\""))
        assertTrue(upload.body.contains("\"type\":\"hero\""))
        assertTrue(upload.body.contains("Content-Type: image/png"))
    }

    @Test
    fun replacesExistingHeroImageWithoutSendingSnippetOrPart() = withServer { server ->
        server.currentImageId = "existing-image"

        val result = runBlocking {
            server.api().setPlaylistImage("access-token", "channel-owned", "playlist-1", png(128, 128), "image/png")
        }

        assertEquals("existing-image", result.id)
        assertEquals(1, server.imageListCalls)
        assertEquals(1, server.uploads.size)
        val upload = server.uploads.single()
        assertEquals("PUT", upload.method)
        assertFalse(upload.query.contains("part="))
        assertTrue(upload.query.contains("uploadType=multipart"))
        assertTrue(upload.body.contains("\"id\":\"existing-image\""))
        assertFalse(upload.body.contains("\"snippet\""))
    }

    @Test
    fun refusesPlaylistNotOwnedByAnAuthorizedChannelBeforeListingOrUploadingImage() = withServer { server ->
        server.playlistChannelId = "channel-not-authorized"

        try {
            runBlocking {
                server.api().setPlaylistImage("access-token", "channel-owned", "playlist-1", png(128, 128), "image/png")
            }
            fail("Expected playlist ownership verification to fail")
        } catch (expected: DesktopYouTubeDataApi.PlaylistNotOwnedException) {
            assertEquals("playlist-1", expected.playlistId)
            assertEquals("channel-owned", expected.selectedChannelId)
            assertEquals("channel-not-authorized", expected.playlistChannelId)
        }

        assertEquals(0, server.imageListCalls)
        assertTrue(server.uploads.isEmpty())
    }


    @Test
    fun rejectsPlaylistOwnedByAnotherChannelEvenWhenThatChannelIsAlsoOwnedByTheGoogleAccount() = withServer { server ->
        server.ownedChannelIds += "channel-second-owned"
        server.playlistChannelId = "channel-second-owned"

        try {
            runBlocking {
                server.api().setPlaylistImage(
                    "access-token",
                    "channel-owned",
                    "playlist-1",
                    png(128, 128),
                    "image/png",
                )
            }
            fail("Expected a playlist from a different owned channel to be rejected")
        } catch (expected: DesktopYouTubeDataApi.PlaylistNotOwnedException) {
            assertEquals("playlist-1", expected.playlistId)
            assertEquals("channel-owned", expected.selectedChannelId)
            assertEquals("channel-second-owned", expected.playlistChannelId)
        }

        assertEquals(1, server.channelListCalls)
        assertEquals(1, server.playlistLookupCalls)
        assertEquals(0, server.imageListCalls)
        assertTrue(server.uploads.isEmpty())
    }

    @Test
    fun rejectsASelectedChannelThatIsNotInTheAuthenticatedOwnedChannelListBeforePlaylistLookup() = withServer { server ->
        try {
            runBlocking {
                server.api().setPlaylistImage(
                    "access-token",
                    "channel-not-owned",
                    "playlist-1",
                    png(128, 128),
                    "image/png",
                )
            }
            fail("Expected an unowned selected channel to be rejected")
        } catch (expected: DesktopYouTubeDataApi.SelectedChannelNotAuthorizedException) {
            assertEquals("channel-not-owned", expected.selectedChannelId)
        }

        assertEquals(1, server.channelListCalls)
        assertEquals(0, server.playlistLookupCalls)
        assertEquals(0, server.imageListCalls)
        assertTrue(server.uploads.isEmpty())
    }

    @Test
    fun rejectsBlankSelectedChannelBeforeMakingRequests() = withServer { server ->
        try {
            runBlocking {
                server.api().setPlaylistImage(
                    "access-token",
                    " ",
                    "playlist-1",
                    png(128, 128),
                    "image/png",
                )
            }
            fail("Expected missing selected channel to be rejected")
        } catch (_: IllegalArgumentException) {
        }

        assertEquals(0, server.channelListCalls)
        assertEquals(0, server.playlistLookupCalls)
        assertEquals(0, server.imageListCalls)
        assertTrue(server.uploads.isEmpty())
    }

    @Test
    fun recoversInsertConflictByRelistingAndUpdatingExistingImage() = withServer { server ->
        server.conflictOnNextInsert = true

        val result = runBlocking {
            server.api().setPlaylistImage("access-token", "channel-owned", "playlist-1", png(128, 128), "image/png")
        }

        assertEquals("raced-image", result.id)
        assertEquals(2, server.imageListCalls)
        assertEquals(listOf("POST", "PUT"), server.uploads.map { it.method })
        assertTrue(server.uploads[1].body.contains("\"id\":\"raced-image\""))
        assertFalse(server.uploads[1].body.contains("\"snippet\""))
    }

    @Test
    fun rejectsNonSquareImagesAndMimeMismatchBeforeMakingRequests() = withServer { server ->
        val nonSquare = png(128, 110)
        try {
            runBlocking {
                server.api().setPlaylistImage("access-token", "channel-owned", "playlist-1", nonSquare, "image/png")
            }
            fail("Expected non-square image to be rejected")
        } catch (_: IllegalArgumentException) {
        }

        val squarePng = png(128, 128)
        try {
            runBlocking {
                server.api().setPlaylistImage("access-token", "channel-owned", "playlist-1", squarePng, "image/jpeg")
            }
            fail("Expected MIME/content mismatch to be rejected")
        } catch (_: IllegalArgumentException) {
        }

        assertEquals(0, server.channelListCalls)
        assertTrue(server.uploads.isEmpty())
    }

    @Test
    fun listsOwnedChannelsWithMetadataAcrossAllPagesAndDeduplicatesIds() = withServer { server ->
        server.paginateChannels = true
        val channels = runBlocking { server.api().listOwnedChannels("access-token") }

        assertEquals(listOf("channel-one", "channel-two", "channel-three"), channels.map { it.id })
        assertEquals("Main channel", channels[0].title)
        assertEquals("@mainchannel", channels[0].customUrl)
        assertEquals("Channel description", channels[0].description)
        assertEquals("https://example.com/main-high.jpg", channels[0].thumbnailUrl)
        assertEquals("Second channel", channels[1].title)
        assertEquals("Third channel", channels[2].title)
        assertEquals(3, channels.size)
        assertEquals(2, server.channelListCalls)
        assertTrue(server.channelQueries[0].contains("part=id%2Csnippet"))
        assertTrue(server.channelQueries[0].contains("mine=true"))
        assertTrue(server.channelQueries[0].contains("maxResults=50"))
        assertTrue(server.channelQueries[1].contains("pageToken=page-two"))
    }

    @Test
    fun repeatedChannelPaginationTokenFailsClosedInsteadOfLoopingForever() = withServer { server ->
        server.repeatChannelPageToken = true
        try {
            runBlocking { server.api().listOwnedChannels("access-token") }
            fail("Expected repeated pagination token to be rejected")
        } catch (expected: java.io.IOException) {
            assertTrue(expected.message.orEmpty().contains("repeated"))
        }
        assertEquals(2, server.channelListCalls)
    }

    @Test
    fun resolvesHandleOnlyWhenTheChannelIsOwnedByTheAuthorizedGoogleAccount() = withServer { server ->
        val channel = runBlocking {
            server.api().findOwnedChannelByHandle("access-token", "@mainchannel")
        }

        assertEquals("channel-owned", channel?.id)
        assertEquals("@mainchannel", channel?.customUrl)
        assertEquals(1, server.handleLookupCalls)
        assertEquals(1, server.channelListCalls)
        assertTrue(server.handleQueries.single().contains("forHandle=%40mainchannel"))
        assertTrue(server.handleQueries.single().contains("part=id%2Csnippet"))
        assertFalse(server.handleQueries.single().contains("mine=true"))
        assertEquals("Bearer access-token", server.handleAuthorizationHeaders.single())
        assertTrue(server.channelQueries.single().contains("mine=true"))
        assertEquals("Bearer access-token", server.channelAuthorizationHeaders.single())
    }

    @Test
    fun refusesAHandleWhoseChannelIsNotOwnedByTheAuthorizedGoogleAccount() = withServer { server ->
        server.handleLookupId = "channel-owned-by-someone-else"

        val channel = runBlocking {
            server.api().findOwnedChannelByHandle("access-token", "@mainchannel")
        }

        assertNull(channel)
        assertEquals(1, server.handleLookupCalls)
        assertEquals(1, server.channelListCalls)
        assertTrue(server.channelQueries.single().contains("mine=true"))
    }

    @Test
    fun doesNotListOwnedChannelsWhenThePublicHandleCannotBeResolved() = withServer { server ->
        server.includeHandleItem = false

        val channel = runBlocking {
            server.api().findOwnedChannelByHandle("access-token", "@missinghandle")
        }

        assertNull(channel)
        assertEquals(1, server.handleLookupCalls)
        assertEquals(0, server.channelListCalls)
    }

    @Test
    fun rejectsMalformedHandlesBeforeMakingAnyApiRequest() = withServer { server ->
        listOf("mainchannel", "@", "@two words", "@/channel").forEach { handle ->
            try {
                runBlocking { server.api().findOwnedChannelByHandle("access-token", handle) }
                fail("Expected malformed handle to be rejected")
            } catch (_: IllegalArgumentException) {
            }
        }
        assertEquals(0, server.handleLookupCalls)
        assertEquals(0, server.channelListCalls)
    }

    private fun png(width: Int, height: Int): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        return ByteArrayOutputStream().use { output ->
            assertTrue(ImageIO.write(image, "png", output))
            output.toByteArray()
        }
    }

    private fun withServer(block: (ApiStub) -> Unit) {
        ApiStub().use(block)
    }

    private class ApiStub : AutoCloseable {
        data class Upload(val method: String, val query: String, val body: String)

        private val executor = Executors.newSingleThreadExecutor()
        private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            setExecutor(this@ApiStub.executor)
            createContext("/") { exchange -> handle(exchange) }
            start()
        }
        private val root = "http://127.0.0.1:${server.address.port}"

        var playlistChannelId = "channel-owned"
        var currentImageId: String? = null
        var conflictOnNextInsert = false
        var channelListCalls = 0
        var handleLookupCalls = 0
        var handleLookupId = "channel-owned"
        var includeHandleItem = true
        var playlistLookupCalls = 0
        var imageListCalls = 0
        val ownedChannelIds = mutableListOf("channel-owned")
        var paginateChannels = false
        var repeatChannelPageToken = false
        val channelQueries = mutableListOf<String>()
        val channelAuthorizationHeaders = mutableListOf<String>()
        val handleQueries = mutableListOf<String>()
        val handleAuthorizationHeaders = mutableListOf<String>()
        val uploads = mutableListOf<Upload>()

        fun api() = DesktopYouTubeDataApi(
            apiBaseUrl = "$root/youtube/v3",
            uploadBaseUrl = "$root/upload/youtube/v3",
        )

        private fun handle(exchange: HttpExchange) {
            val path = exchange.requestURI.path
            val query = exchange.requestURI.rawQuery.orEmpty()
            when {
                path == "/youtube/v3/channels" -> {
                    if (query.contains("forHandle=")) {
                        handleLookupCalls += 1
                        handleQueries += query
                        handleAuthorizationHeaders += exchange.requestHeaders.getFirst("Authorization").orEmpty()
                        val body = if (includeHandleItem) {
                            """{"items":[{"id":"$handleLookupId","snippet":{"title":"Handle result","customUrl":"@mainchannel"}}]}"""
                        } else {
                            """{"items":[]}"""
                        }
                        respond(exchange, 200, body)
                    } else {
                        channelListCalls += 1
                        channelQueries += query
                        channelAuthorizationHeaders += exchange.requestHeaders.getFirst("Authorization").orEmpty()
                        when {
                            repeatChannelPageToken -> {
                                val pageToken = query.substringAfter("pageToken=", "").substringBefore("&")
                                respond(
                                    exchange,
                                    200,
                                    if (pageToken.isBlank()) {
                                        """{"items":[{"id":"channel-one","snippet":{"title":"Main channel"}}],"nextPageToken":"repeat-me"}"""
                                    } else {
                                        """{"items":[{"id":"channel-two","snippet":{"title":"Second channel"}}],"nextPageToken":"repeat-me"}"""
                                    },
                                )
                            }
                            paginateChannels -> {
                                val pageToken = query.substringAfter("pageToken=", "").substringBefore("&")
                                if (pageToken == "page-two") {
                                    respond(
                                        exchange,
                                        200,
                                        """{"items":[
                                            {"id":"channel-two","snippet":{"title":"Duplicate should not replace"}},
                                            {"id":"channel-three","snippet":{"title":"Third channel"}}
                                        ]}""",
                                    )
                                } else {
                                    respond(
                                        exchange,
                                        200,
                                        """{"items":[
                                            {"id":"channel-one","snippet":{
                                                "title":"Main channel",
                                                "customUrl":"@mainchannel",
                                                "description":"Channel description",
                                                "thumbnails":{"default":{"url":"https://example.com/main-default.jpg"},"high":{"url":"https://example.com/main-high.jpg"}}
                                            }},
                                            {"id":"channel-two","snippet":{"title":"Second channel"}}
                                        ],"nextPageToken":"page-two"}""",
                                    )
                                }
                            }
                            else -> {
                                val items = ownedChannelIds.joinToString(",") { id ->
                                    """{"id":"$id","snippet":{"title":"Owned channel"}}"""
                                }
                                respond(exchange, 200, """{"items":[$items]}""")
                            }
                        }
                    }
                }
                path == "/youtube/v3/playlists" -> {
                    playlistLookupCalls += 1
                    respond(
                        exchange,
                        200,
                        """{"items":[{"id":"playlist-1","snippet":{"channelId":"$playlistChannelId"}}]}""",
                    )
                }
                path == "/youtube/v3/playlistImages" -> {
                    imageListCalls += 1
                    val items = currentImageId?.let { id ->
                        """{"id":"$id","snippet":{"playlistId":"playlist-1","type":"hero","width":128,"height":128}}"""
                    }?.let { "[$it]" } ?: "[]"
                    respond(exchange, 200, """{"items":$items}""")
                }
                path == "/upload/youtube/v3/playlistImages" -> {
                    val requestBody = exchange.requestBody.use { it.readBytes() }
                    val record = Upload(
                        method = exchange.requestMethod,
                        query = query,
                        body = requestBody.toString(StandardCharsets.ISO_8859_1),
                    )
                    uploads += record
                    if (exchange.requestMethod == "POST" && conflictOnNextInsert) {
                        conflictOnNextInsert = false
                        currentImageId = "raced-image"
                        respond(
                            exchange,
                            409,
                            """{"error":{"code":409,"message":"Image already exists","errors":[{"reason":"imageTypeAlreadyExists"}]}}""",
                        )
                    } else {
                        val id = if (exchange.requestMethod == "POST") "created-image" else currentImageId ?: "updated-image"
                        currentImageId = id
                        respond(
                            exchange,
                            200,
                            """{"id":"$id","snippet":{"playlistId":"playlist-1","type":"hero","width":128,"height":128}}""",
                        )
                    }
                }
                else -> respond(exchange, 404, """{"error":{"message":"Unexpected path: $path"}}""")
            }
        }

        private fun respond(exchange: HttpExchange, status: Int, text: String) {
            val bytes = text.toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json; charset=UTF-8")
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }

        override fun close() {
            server.stop(0)
            executor.shutdownNow()
        }
    }
}
