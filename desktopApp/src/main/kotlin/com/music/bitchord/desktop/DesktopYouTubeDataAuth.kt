package com.music.bitchord.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.awt.Desktop
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.util.Base64
import java.util.Locale

/**
 * Separate installed-app OAuth client for the YouTube Data API.
 *
 * This is intentionally independent from DesktopDriveAuth and DesktopYouTubeAuth:
 * it owns its scope request, PKCE callback, OIDC identity check, access-token cache,
 * refresh-token namespace and revocation path. The desktop OAuth client is public;
 * no client secret is accepted or embedded.
 */
internal class DesktopYouTubeDataAuth(
    private val tokenStore: DesktopYouTubeDataTokenStore = DesktopYouTubeDataTokenStore.platform(),
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .build(),
    private val endpoints: Endpoints = Endpoints(),
    private val clientIdProvider: () -> String = { configuredClientId() },
    private val browserLauncher: (String) -> Unit = { url -> openBrowserDefault(url) },
) {
    internal data class Endpoints(
        val authorization: String = AUTHORIZATION_URL,
        val token: String = TOKEN_URL,
        val userInfo: String = USER_INFO_URL,
        val revoke: String = REVOKE_URL,
    )

    data class Identity(
        val subject: String,
        val email: String,
        val name: String?,
        val picture: String?,
        val emailVerified: Boolean,
    )

    data class SignInResult(
        val identity: Identity,
        val hasRefreshToken: Boolean,
        val sessionOnly: Boolean,
    )

    sealed interface Outcome {
        data class Granted(val accessToken: String) : Outcome
        data object NeedsConsent : Outcome
    }

    private data class Grant(
        val accessToken: String,
        val refreshToken: String?,
        val expiresAtMs: Long,
    )

    private data class CachedAccess(
        val subjectKey: String,
        val accessToken: String,
        val expiresAtMs: Long,
    )

    private val authLock = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedAccess: CachedAccess? = null

    @Volatile
    private var activeCallbackServer: ServerSocket? = null

    internal fun clientId(): String = clientIdProvider().trim()

    fun isConfigured(): Boolean = clientId().isNotBlank()

    fun hasRefreshToken(subject: String): Boolean {
        val client = clientId()
        return client.isNotBlank() && tokenStore.get(client, subject) != null
    }

    fun isSessionOnly(subject: String): Boolean {
        val client = clientId()
        return client.isNotBlank() && tokenStore.isSessionOnly(client, subject)
    }

    /**
     * Reuses a cached access token or refreshes a token stored for the verified OIDC subject.
     * A subject is required; email, pageId, dataSyncId and YouTube Music cookies are not keys.
     */
    suspend fun authorize(subject: String): Outcome = withContext(Dispatchers.IO) {
        require(subject.isNotBlank()) { "Verified Google account subject is missing" }
        val client = clientId().takeIf(String::isNotBlank)
            ?: error("YouTube Data API OAuth client ID is not configured in this build")
        authLock.withLock {
            val subjectKey = DesktopYouTubeDataTokenStore.key(client, subject)
            val cached = cachedAccess
            if (
                cached != null &&
                cached.subjectKey == subjectKey &&
                System.currentTimeMillis() < cached.expiresAtMs - ACCESS_TOKEN_EXPIRY_SKEW_MS
            ) {
                return@withLock Outcome.Granted(cached.accessToken)
            }
            val refreshToken = tokenStore.get(client, subject)
                ?: return@withLock Outcome.NeedsConsent
            refreshAccessToken(client, subject, refreshToken)
        }
    }

    /**
     * Signs in the exact Google account currently selected by BitChord.
     *
     * The email is a one-time identity match only. The returned OIDC subject is the stable
     * identity that callers must retain and use with [authorize]. The refresh token is saved
     * only after userinfo confirms both the subject and a verified matching email.
     */
    suspend fun signInInteractive(
        expectedEmail: String,
        onAuthUrl: (String) -> Unit = {},
    ): SignInResult = withContext(Dispatchers.IO) {
        require(expectedEmail.isNotBlank()) { "The connected Google account email is required" }
        val client = clientId().takeIf(String::isNotBlank)
            ?: error("YouTube Data API OAuth client ID is not configured in this build")

        authLock.withLock {
            val verifier = randomUrlSafe(64)
            val challenge = pkceChallenge(verifier)
            val state = randomUrlSafe(24)
            val server = ServerSocket(0, 4, InetAddress.getByName(LOOPBACK_HOST)).apply {
                soTimeout = CALLBACK_TIMEOUT_MS.toInt()
            }
            activeCallbackServer = server
            val redirectUri = "http://$LOOPBACK_HOST:${server.localPort}/callback"

            try {
                val authUri = authorizationUri(
                    clientId = client,
                    redirectUri = redirectUri,
                    state = state,
                    challenge = challenge,
                    loginHint = expectedEmail.trim(),
                )
                onAuthUrl(authUri)
                browserLauncher(authUri)

                val code = waitForOAuthCallback(server, state)
                val grant = exchangeCode(client, code, verifier, redirectUri)
                val identity = try {
                    fetchIdentity(grant.accessToken)
                } catch (failure: Throwable) {
                    runCatching { revokeRemote(grant.refreshToken ?: grant.accessToken) }
                    throw failure
                }

                if (!identity.emailVerified) {
                    runCatching { revokeRemote(grant.refreshToken ?: grant.accessToken) }
                    error("Google did not confirm that this account's email address is verified")
                }
                if (!identity.email.equals(expectedEmail.trim(), ignoreCase = true)) {
                    runCatching { revokeRemote(grant.refreshToken ?: grant.accessToken) }
                    error("Sign in with the Google account currently connected to BitChord")
                }

                currentCoroutineContext().ensureActive()
                if (activeCallbackServer !== server) error("YouTube sign-in was cancelled")

                val oldRefresh = tokenStore.get(client, identity.subject)
                val refresh = grant.refreshToken?.takeIf(String::isNotBlank) ?: oldRefresh
                val persisted = when {
                    grant.refreshToken.isNullOrBlank() ->
                        refresh != null && !tokenStore.isSessionOnly(client, identity.subject)
                    else -> tokenStore.put(client, identity.subject, grant.refreshToken)
                }
                cachedAccess = CachedAccess(
                    subjectKey = DesktopYouTubeDataTokenStore.key(client, identity.subject),
                    accessToken = grant.accessToken,
                    expiresAtMs = grant.expiresAtMs,
                )
                SignInResult(
                    identity = identity,
                    hasRefreshToken = refresh != null,
                    sessionOnly = refresh == null || !persisted,
                )
            } finally {
                if (activeCallbackServer === server) activeCallbackServer = null
                runCatching { server.close() }
            }
        }
    }

    fun cancelInteractiveSignIn() {
        runCatching { activeCallbackServer?.close() }
        activeCallbackServer = null
    }

    /**
     * Removes local credentials first, then asks Google to revoke the refresh token (or the
     * cached access token when no refresh token exists). False means remote revocation failed;
     * local credentials remain removed either way.
     */
    suspend fun revoke(subject: String): Boolean = withContext(Dispatchers.IO) {
        val client = clientId().takeIf(String::isNotBlank)
            ?: return@withContext false
        require(subject.isNotBlank()) { "Verified Google account subject is missing" }
        authLock.withLock {
            val subjectKey = DesktopYouTubeDataTokenStore.key(client, subject)
            val refresh = tokenStore.get(client, subject)
            val access = cachedAccess?.takeIf { it.subjectKey == subjectKey }?.accessToken
            tokenStore.remove(client, subject)
            if (cachedAccess?.subjectKey == subjectKey) cachedAccess = null
            val token = refresh ?: access ?: return@withLock true
            revokeRemote(token)
        }
    }

    private fun refreshAccessToken(
        clientId: String,
        subject: String,
        refreshToken: String,
    ): Outcome {
        val response = postForm(
            endpoints.token,
            listOf(
                "client_id" to clientId,
                "grant_type" to "refresh_token",
                "refresh_token" to refreshToken,
            ),
        )
        val payload = parseObject(response.body())
        if (response.statusCode() !in 200..299) {
            if (payload?.string("error") == "invalid_grant") {
                tokenStore.remove(clientId, subject)
                cachedAccess = null
                return Outcome.NeedsConsent
            }
            throw oauthFailure(response.statusCode(), payload)
        }

        val body = payload ?: error("Google returned an invalid refresh-token response")
        val accessToken = body.string("access_token")?.takeIf(String::isNotBlank)
            ?: error("Google did not return an access token")
        body.string("refresh_token")?.takeIf(String::isNotBlank)?.let {
            tokenStore.put(clientId, subject, it)
        }
        val expiresAt = expiryTime(body)
        cachedAccess = CachedAccess(
            subjectKey = DesktopYouTubeDataTokenStore.key(clientId, subject),
            accessToken = accessToken,
            expiresAtMs = expiresAt,
        )
        return Outcome.Granted(accessToken)
    }

    private fun exchangeCode(
        clientId: String,
        code: String,
        verifier: String,
        redirectUri: String,
    ): Grant {
        val response = postForm(
            endpoints.token,
            listOf(
                "client_id" to clientId,
                "code" to code,
                "code_verifier" to verifier,
                "grant_type" to "authorization_code",
                "redirect_uri" to redirectUri,
            ),
        )
        val payload = parseObject(response.body())
        if (response.statusCode() !in 200..299) {
            throw oauthFailure(response.statusCode(), payload)
        }
        val body = payload ?: error("Google returned an invalid authorization response")
        val access = body.string("access_token")?.takeIf(String::isNotBlank)
            ?: error("Google did not return an access token")
        return Grant(
            accessToken = access,
            refreshToken = body.string("refresh_token"),
            expiresAtMs = expiryTime(body),
        )
    }

    private fun fetchIdentity(accessToken: String): Identity {
        val request = HttpRequest.newBuilder(URI(endpoints.userInfo))
            .timeout(Duration.ofSeconds(30))
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .GET()
            .build()
        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        val payload = parseObject(response.body())
        if (response.statusCode() !in 200..299) {
            throw oauthFailure(response.statusCode(), payload)
        }
        val body = payload ?: error("Google returned an invalid OpenID Connect userinfo response")
        return Identity(
            subject = body.string("sub")?.takeIf(String::isNotBlank)
                ?: error("Google did not return a stable account subject"),
            email = body.string("email")?.takeIf(String::isNotBlank)
                ?: error("Google did not return the account email"),
            name = body.string("name"),
            picture = body.string("picture"),
            emailVerified = body["email_verified"]?.jsonPrimitive?.booleanOrNull == true,
        )
    }

    private fun postForm(url: String, fields: List<Pair<String, String>>): HttpResponse<String> {
        val body = fields.joinToString("&") { (key, value) -> "${enc(key)}=${enc(value)}" }
        val request = HttpRequest.newBuilder(URI(url))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
            .build()
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
    }

    private fun revokeRemote(token: String): Boolean {
        val response = postForm(endpoints.revoke, listOf("token" to token))
        return response.statusCode() in 200..299
    }

    private fun waitForOAuthCallback(server: ServerSocket, expectedState: String): String {
        val deadline = System.currentTimeMillis() + CALLBACK_TIMEOUT_MS
        while (true) {
            val remaining = deadline - System.currentTimeMillis()
            if (remaining <= 0L) error("Timed out waiting for Google sign-in in your browser")
            server.soTimeout = remaining.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val socket = runCatching { server.accept() }.getOrElse {
                if (activeCallbackServer !== server) error("YouTube sign-in was cancelled")
                if (System.currentTimeMillis() >= deadline) {
                    error("Timed out waiting for Google sign-in in your browser")
                }
                throw it
            }
            socket.use { accepted ->
                val reader = BufferedReader(
                    InputStreamReader(accepted.getInputStream(), StandardCharsets.UTF_8),
                )
                val requestLine = reader.readLine().orEmpty()
                val target = requestLine.split(' ').getOrNull(1).orEmpty()
                if (runCatching { URI(target).path }.getOrNull() != CALLBACK_PATH) {
                    respond(accepted, 404, CALLBACK_NOT_FOUND_HTML)
                    return@use
                }

                val parameters = parseQuery(runCatching { URI(target).rawQuery }.getOrNull().orEmpty())
                if (parameters["state"] != expectedState) {
                    respond(accepted, 400, CALLBACK_FAILED_HTML)
                    error("Google sign-in response did not match the authorization request")
                }
                val oauthError = parameters["error"]
                if (!oauthError.isNullOrBlank()) {
                    respond(accepted, 200, CALLBACK_CANCELLED_HTML)
                    error("Google sign-in was cancelled")
                }
                val code = parameters["code"]?.takeIf(String::isNotBlank)
                if (code == null) {
                    respond(accepted, 400, CALLBACK_FAILED_HTML)
                    error("Google did not return an authorization code")
                }
                respond(accepted, 200, CALLBACK_SUCCESS_HTML)
                return code
            }
        }
    }

    internal fun authorizationUri(
        clientId: String,
        redirectUri: String,
        state: String,
        challenge: String,
        loginHint: String,
    ): String {
        val fields = listOf(
            "client_id" to clientId,
            "redirect_uri" to redirectUri,
            "response_type" to "code",
            "scope" to REQUIRED_SCOPES.joinToString(" "),
            "code_challenge" to challenge,
            "code_challenge_method" to "S256",
            "state" to state,
            "access_type" to "offline",
            "prompt" to "consent",
            "login_hint" to loginHint,
        )
        return endpoints.authorization + "?" +
            fields.joinToString("&") { (key, value) -> "${enc(key)}=${enc(value)}" }
    }

    private fun expiryTime(payload: kotlinx.serialization.json.JsonObject): Long {
        val seconds = payload["expires_in"]?.jsonPrimitive?.longOrNull
            ?.coerceAtLeast(1L) ?: DEFAULT_TOKEN_LIFETIME_SECONDS
        return System.currentTimeMillis() + seconds * 1_000L
    }

    private fun parseObject(raw: String): kotlinx.serialization.json.JsonObject? =
        runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()

    private fun oauthFailure(
        status: Int,
        payload: kotlinx.serialization.json.JsonObject?,
    ): IllegalStateException {
        val description = payload?.string("error_description")
            ?: payload?.string("error")
            ?: "Google OAuth request failed"
        return IllegalStateException("$description (HTTP $status)")
    }

    private fun kotlinx.serialization.json.JsonObject.string(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull

    private fun respond(socket: Socket, status: Int, html: String) {
        val bytes = html.toByteArray(StandardCharsets.UTF_8)
        val label = when (status) {
            200 -> "OK"
            400 -> "Bad Request"
            else -> "Not Found"
        }
        val headers = buildString {
            append("HTTP/1.1 $status $label\r\n")
            append("Content-Type: text/html; charset=utf-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(StandardCharsets.US_ASCII)
        socket.getOutputStream().apply {
            write(headers)
            write(bytes)
            flush()
        }
    }

    private fun parseQuery(query: String): Map<String, String> =
        query.split('&')
            .filter(String::isNotBlank)
            .mapNotNull { item ->
                val separator = item.indexOf('=')
                if (separator < 0) null else {
                    URLDecoder.decode(item.substring(0, separator), StandardCharsets.UTF_8) to
                        URLDecoder.decode(item.substring(separator + 1), StandardCharsets.UTF_8)
                }
            }
            .toMap()

    private fun enc(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8)

    companion object {
        const val YOUTUBE_DATA_SCOPE = "https://www.googleapis.com/auth/youtube.force-ssl"
        private const val OPENID_SCOPE = "openid"
        private const val EMAIL_SCOPE = "email"
        private const val AUTHORIZATION_URL = "https://accounts.google.com/o/oauth2/v2/auth"
        private const val TOKEN_URL = "https://oauth2.googleapis.com/token"
        private const val USER_INFO_URL = "https://openidconnect.googleapis.com/v1/userinfo"
        private const val REVOKE_URL = "https://oauth2.googleapis.com/revoke"
        private const val LOOPBACK_HOST = "127.0.0.1"
        private const val CALLBACK_PATH = "/callback"
        private const val CALLBACK_TIMEOUT_MS = 180_000L
        private const val ACCESS_TOKEN_EXPIRY_SKEW_MS = 60_000L
        private const val DEFAULT_TOKEN_LIFETIME_SECONDS = 3_600L
        private val random = SecureRandom()
        private val REQUIRED_SCOPES = listOf(OPENID_SCOPE, EMAIL_SCOPE, YOUTUBE_DATA_SCOPE)

        private const val CALLBACK_SUCCESS_HTML =
            "<!doctype html><html><head><meta charset=\"utf-8\"><title>BitChord</title></head>" +
                "<body><h2>Google account connected</h2><p>You can close this tab and return to BitChord.</p></body></html>"
        private const val CALLBACK_CANCELLED_HTML =
            "<!doctype html><html><head><meta charset=\"utf-8\"><title>BitChord</title></head>" +
                "<body><h2>Sign-in cancelled</h2><p>Return to BitChord to try again.</p></body></html>"
        private const val CALLBACK_FAILED_HTML =
            "<!doctype html><html><head><meta charset=\"utf-8\"><title>BitChord</title></head>" +
                "<body><h2>Sign-in could not be completed</h2><p>Return to BitChord.</p></body></html>"
        private const val CALLBACK_NOT_FOUND_HTML =
            "<!doctype html><html><head><meta charset=\"utf-8\"><title>BitChord</title></head>" +
                "<body><h2>Not found</h2></body></html>"

        private fun configuredClientId(): String =
            System.getProperty("bitchord.youtubeData.clientId")?.takeIf(String::isNotBlank)
                ?: System.getenv("BITCHORD_YOUTUBE_DATA_CLIENT_ID")?.takeIf(String::isNotBlank)
                ?: System.getenv("YOUTUBE_DATA_CLIENT_ID")?.takeIf(String::isNotBlank)
                ?: ""

        private fun openBrowserDefault(url: String) {
            runCatching {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(URI(url))
                    return
                }
            }
            val os = System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT)
            val command = when {
                os.startsWith("windows") -> listOf("rundll32", "url.dll,FileProtocolHandler", url)
                os.contains("mac") -> listOf("open", url)
                else -> listOf("xdg-open", url)
            }
            ProcessBuilder(command).start()
        }

        private fun randomUrlSafe(byteCount: Int): String {
            val bytes = ByteArray(byteCount)
            random.nextBytes(bytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }

        internal fun pkceChallenge(verifier: String): String =
            Base64.getUrlEncoder().withoutPadding().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(
                    verifier.toByteArray(StandardCharsets.US_ASCII),
                ),
            )
    }
}
