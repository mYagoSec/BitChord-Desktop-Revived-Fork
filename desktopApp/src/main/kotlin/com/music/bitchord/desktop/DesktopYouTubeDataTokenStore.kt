package com.music.bitchord.desktop

import com.sun.jna.platform.win32.Crypt32Util
import com.sun.jna.platform.win32.WinCrypt
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.HexFormat
import java.util.Locale
import java.util.prefs.Preferences

/**
 * Stores YouTube Data API refresh tokens independently from Google Drive.
 *
 * Refresh tokens are persisted only through Windows DPAPI or the Linux Secret Service.
 * If a protected backend is unavailable, the token remains in memory for this process only.
 * The persistent key is derived from the public OAuth client ID and verified OIDC subject,
 * never from an email address or YouTube Music cookie identifier.
 */
internal class DesktopYouTubeDataTokenStore(private val backend: Backend?) {
    interface Backend {
        fun put(key: String, token: String): Boolean
        fun get(key: String): String?
        fun remove(key: String): Boolean
    }

    private val session = mutableMapOf<String, String>()
    // Do not resurrect an older persistent value when a replacement/removal failed.
    private val suppressed = mutableSetOf<String>()

    @Synchronized
    fun put(clientId: String, subject: String, token: String): Boolean {
        require(token.isNotBlank())
        val key = key(clientId, subject)
        session.remove(key)
        val persisted = runCatching { backend?.put(key, token) == true }.getOrDefault(false)
        if (persisted) {
            suppressed.remove(key)
        } else {
            suppressed.add(key)
            runCatching { backend?.remove(key) }
            session[key] = token
        }
        return persisted
    }

    @Synchronized
    fun get(clientId: String, subject: String): String? {
        val key = key(clientId, subject)
        return session[key] ?: if (key in suppressed) null else
            runCatching { backend?.get(key) }.getOrNull()?.takeIf(String::isNotBlank)
    }

    @Synchronized
    fun isSessionOnly(clientId: String, subject: String): Boolean =
        key(clientId, subject) in session

    @Synchronized
    fun remove(clientId: String, subject: String) {
        val key = key(clientId, subject)
        session.remove(key)
        suppressed.add(key)
        runCatching { backend?.remove(key) }
    }

    companion object {
        private const val SECRET_LABEL = "BitChord Custom YouTube Data API"

        fun platform(): DesktopYouTubeDataTokenStore {
            val os = System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT)
            val backend = when {
                os.startsWith("windows") -> runCatching {
                    WindowsYouTubeDataDpapiBackend(
                        Preferences.userRoot().node(
                            "${DesktopAppIdentity.YOUTUBE_DATA_PREFERENCES_NODE}/dpapi-v1",
                        ),
                    )
                }.getOrNull()
                os.contains("linux") -> LinuxKeyringBackend
                else -> null
            }
            return DesktopYouTubeDataTokenStore(backend)
        }

        /** A stable, length-bounded key based on an opaque OIDC subject, not a mutable email. */
        fun key(clientId: String, subject: String): String {
            require(clientId.isNotBlank()) { "YouTube OAuth client ID is not configured" }
            require(subject.isNotBlank()) { "Verified Google account subject is missing" }
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(
                    (clientId.trim() + "\u0000" + subject)
                        .toByteArray(StandardCharsets.UTF_8),
                ),
            )
        }

        private object LinuxKeyringBackend : Backend {
            private fun attrs(key: String) = mapOf(
                "service" to DesktopAppIdentity.YOUTUBE_DATA_SECRET_SERVICE,
                "account" to key,
            )

            override fun put(key: String, token: String): Boolean {
                val bytes = token.toByteArray(StandardCharsets.UTF_8)
                return try {
                    if (!DesktopSecretStore.store(SECRET_LABEL, attrs(key), bytes)) return false
                    // Verify that Secret Service persisted the item rather than merely accepting
                    // a request that is still waiting for an unlock prompt.
                    get(key) == token
                } finally {
                    bytes.fill(0)
                }
            }

            override fun get(key: String): String? {
                val bytes = DesktopSecretStore.lookup(attrs(key)) ?: return null
                return try {
                    bytes.toString(StandardCharsets.UTF_8)
                } finally {
                    bytes.fill(0)
                }
            }

            override fun remove(key: String): Boolean =
                DesktopSecretStore.remove(attrs(key))
        }
    }
}

/** Windows DPAPI binds the encrypted YouTube token to the current Windows user. */
internal class WindowsYouTubeDataDpapiBackend(
    private val preferences: Preferences,
) : DesktopYouTubeDataTokenStore.Backend {
    private val flags = WinCrypt.CRYPTPROTECT_UI_FORBIDDEN

    override fun put(key: String, token: String): Boolean {
        val bytes = token.toByteArray(StandardCharsets.UTF_8)
        val encrypted = try {
            Crypt32Util.cryptProtectData(
                bytes,
                key.toByteArray(StandardCharsets.UTF_8),
                flags,
                "BitChord Custom YouTube Data API",
                null,
            )
        } finally {
            bytes.fill(0)
        }
        // Preferences receives only ciphertext, never the refresh token.
        preferences.putByteArray(key, encrypted)
        preferences.flush()
        return get(key) == token
    }

    override fun get(key: String): String? {
        val encrypted = preferences.getByteArray(key, null) ?: return null
        val bytes = Crypt32Util.cryptUnprotectData(
            encrypted,
            key.toByteArray(StandardCharsets.UTF_8),
            flags,
            null,
        )
        return try {
            bytes.toString(StandardCharsets.UTF_8)
        } finally {
            bytes.fill(0)
        }
    }

    override fun remove(key: String): Boolean {
        preferences.remove(key)
        preferences.flush()
        return true
    }
}
