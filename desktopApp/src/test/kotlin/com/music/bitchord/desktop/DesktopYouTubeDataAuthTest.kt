package com.music.bitchord.desktop

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

class DesktopYouTubeDataAuthTest {
    @Test
    fun desktopPkceSignInBindsVerifiedOidcSubjectAndRefreshesIndependently() = withServer { server ->
        val backend = FakeBackend()
        val store = DesktopYouTubeDataTokenStore(backend)
        val auth = server.auth(store)

        val result = runBlocking {
            auth.signInInteractive("alice@example.com")
        }

        assertEquals("google-subject-123", result.identity.subject)
        assertEquals("alice@example.com", result.identity.email)
        assertTrue(result.identity.emailVerified)
        assertTrue(result.hasRefreshToken)
        assertFalse(result.sessionOnly)
        assertEquals("refresh-token-1", store.get(TEST_CLIENT_ID, result.identity.subject))
        assertEquals("Bearer access-token-1", server.userInfoAuthorization)

        val authUri = URI(server.authorizationUri ?: error("Authorization URL was not opened"))
        val authorization = decodeQuery(authUri.rawQuery.orEmpty())
        assertEquals(TEST_CLIENT_ID, authorization["client_id"])
        assertEquals("code", authorization["response_type"])
        assertEquals("S256", authorization["code_challenge_method"])
        assertEquals(43, authorization["code_challenge"]?.length)
        assertEquals("offline", authorization["access_type"])
        assertEquals("consent", authorization["prompt"])
        assertEquals("alice@example.com", authorization["login_hint"])
        val scopes = authorization["scope"].orEmpty().split(' ')
        assertTrue(scopes.contains("openid"))
        assertTrue(scopes.contains("email"))
        assertTrue(scopes.contains(DesktopYouTubeDataAuth.YOUTUBE_DATA_SCOPE))
        assertFalse(server.authorizationUri.orEmpty().contains("client_secret"))

        val authorizationRequest = server.tokenRequests.first()
        assertTrue(authorizationRequest.contains("grant_type=authorization_code"))
        assertTrue(authorizationRequest.contains("code_verifier="))
        assertTrue(authorizationRequest.contains("redirect_uri="))
        assertFalse(authorizationRequest.contains("client_secret"))

        val newProcessAuth = server.auth(store)
        val refreshed = runBlocking { newProcessAuth.authorize(result.identity.subject) }
        assertEquals(
            DesktopYouTubeDataAuth.Outcome.Granted("access-token-refreshed"),
            refreshed,
        )
        assertTrue(server.tokenRequests.last().contains("grant_type=refresh_token"))
        assertTrue(server.tokenRequests.last().contains("refresh_token=refresh-token-1"))
        assertEquals("refresh-token-1", store.get(TEST_CLIENT_ID, result.identity.subject))
    }

    @Test
    fun unverifiedEmailIsRejectedAndIssuedTokenIsRevokedWithoutPersistence() = withServer { server ->
        server.userInfoBody =
            """{"sub":"google-subject-123","email":"alice@example.com","email_verified":false}"""
        val backend = FakeBackend()
        val store = DesktopYouTubeDataTokenStore(backend)
        val auth = server.auth(store)

        val result = runCatching {
            runBlocking { auth.signInInteractive("alice@example.com") }
        }

        assertTrue(result.isFailure)
        assertEquals(0, backend.stored.size)
        assertEquals(1, server.revocations.size)
        assertTrue(server.revocations.single().contains("token=refresh-token-1"))
    }

    @Test
    fun differentGoogleEmailIsRejectedAndRefreshTokenIsNotSaved() = withServer { server ->
        server.userInfoBody =
            """{"sub":"google-subject-123","email":"other@example.com","email_verified":true}"""
        val backend = FakeBackend()
        val store = DesktopYouTubeDataTokenStore(backend)
        val auth = server.auth(store)

        val result = runCatching {
            runBlocking { auth.signInInteractive("alice@example.com") }
        }

        assertTrue(result.isFailure)
        assertEquals(0, backend.stored.size)
        assertEquals(1, server.revocations.size)
    }

    @Test
    fun invalidRefreshGrantClearsStoredTokenAndRequestsConsentAgain() = withServer { server ->
        val store = DesktopYouTubeDataTokenStore(FakeBackend())
        assertTrue(store.put(TEST_CLIENT_ID, "google-subject-123", "expired-refresh-token"))
        server.refreshStatus = 400
        server.refreshResponse = """{"error":"invalid_grant"}"""

        val outcome = runBlocking {
            server.auth(store).authorize("google-subject-123")
        }

        assertEquals(DesktopYouTubeDataAuth.Outcome.NeedsConsent, outcome)
        assertNull(store.get(TEST_CLIENT_ID, "google-subject-123"))
    }

    @Test
    fun revokeRemovesLocalTokenAndSendsRemoteRevocation() = withServer { server ->
        val store = DesktopYouTubeDataTokenStore(FakeBackend())
        assertTrue(store.put(TEST_CLIENT_ID, "google-subject-123", "refresh-token-to-revoke"))

        val revoked = runBlocking {
            server.auth(store).revoke("google-subject-123")
        }

        assertTrue(revoked)
        assertNull(store.get(TEST_CLIENT_ID, "google-subject-123"))
        assertEquals(1, server.revocations.size)
        assertTrue(server.revocations.single().contains("token=refresh-token-to-revoke"))
    }

    private fun decodeQuery(query: String): Map<String, String> =
        query.split('&').filter(String::isNotBlank).mapNotNull { item ->
            val index = item.indexOf('=')
            if (index < 0) null else {
                URLDecoder.decode(item.substring(0, index), StandardCharsets.UTF_8) to
                    URLDecoder.decode(item.substring(index + 1), StandardCharsets.UTF_8)
            }
        }.toMap()

    private fun withServer(block: (OAuthStub) -> Unit) {
        OAuthStub().use(block)
    }

    private class FakeBackend : DesktopYouTubeDataTokenStore.Backend {
        val stored = mutableMapOf<String, String>()
        override fun put(key: String, token: String): Boolean {
            stored[key] = token
            return true
        }
        override fun get(key: String): String? = stored[key]
        override fun remove(key: String): Boolean {
            stored.remove(key)
            return true
        }
    }

    private class OAuthStub : AutoCloseable {
        private val executor = Executors.newCachedThreadPool()
        val tokenRequests = CopyOnWriteArrayList<String>()
        val revocations = CopyOnWriteArrayList<String>()
        var userInfoBody =
            """{"sub":"google-subject-123","email":"alice@example.com","email_verified":true,"name":"Alice"}"""
        var refreshStatus = 200
        var refreshResponse = """{"access_token":"access-token-refreshed","expires_in":3600}"""
        var revokeStatus = 200
        var authorizationUri: String? = null
        var userInfoAuthorization: String? = null

        private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            setExecutor(executor)
            createContext("/token") { exchange -> handleToken(exchange) }
            createContext("/userinfo") { exchange -> handleUserInfo(exchange) }
            createContext("/revoke") { exchange -> handleRevoke(exchange) }
            start()
        }
        private val root = "http://127.0.0.1:${server.address.port}"

        fun auth(store: DesktopYouTubeDataTokenStore): DesktopYouTubeDataAuth =
            DesktopYouTubeDataAuth(
                tokenStore = store,
                httpClient = HttpClient.newBuilder().build(),
                endpoints = DesktopYouTubeDataAuth.Endpoints(
                    token = "$root/token",
                    userInfo = "$root/userinfo",
                    revoke = "$root/revoke",
                ),
                clientIdProvider = { TEST_CLIENT_ID },
                browserLauncher = { url ->
                    authorizationUri = url
                    val parameters = decodeQuery(URI(url).rawQuery.orEmpty())
                    val redirect = parameters["redirect_uri"] ?: error("No loopback redirect URI")
                    val state = parameters["state"] ?: error("No OAuth state")
                    Thread {
                        val target = URI(
                            "$redirect?code=test-authorization-code&state=" +
                                URLEncoder.encode(state, StandardCharsets.UTF_8),
                        )
                        val callback = HttpRequest.newBuilder(target).GET().build()
                        HttpClient.newHttpClient().send(
                            callback,
                            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8),
                        )
                    }.apply {
                        isDaemon = true
                        start()
                    }
                },
            )

        private fun handleToken(exchange: HttpExchange) {
            val request = exchange.requestBody.use { it.readBytes().toString(StandardCharsets.UTF_8) }
            tokenRequests += request
            if (request.contains("grant_type=authorization_code")) {
                respond(
                    exchange,
                    200,
                    """{"access_token":"access-token-1","refresh_token":"refresh-token-1","expires_in":3600}""",
                )
            } else {
                respond(exchange, refreshStatus, refreshResponse)
            }
        }

        private fun handleUserInfo(exchange: HttpExchange) {
            userInfoAuthorization = exchange.requestHeaders.getFirst("Authorization")
            respond(exchange, 200, userInfoBody)
        }

        private fun handleRevoke(exchange: HttpExchange) {
            revocations += exchange.requestBody.use { it.readBytes().toString(StandardCharsets.UTF_8) }
            respond(exchange, revokeStatus, "{}")
        }

        private fun respond(exchange: HttpExchange, status: Int, body: String) {
            val bytes = body.toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }

        override fun close() {
            server.stop(0)
            executor.shutdownNow()
        }
    }

    companion object {
        private const val TEST_CLIENT_ID = "test-desktop-client.apps.googleusercontent.com"
    }
}
