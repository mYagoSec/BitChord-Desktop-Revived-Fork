package com.music.bitchord.desktop

import com.music.bitchord.data.model.Account
import com.music.bitchord.data.model.AccountChannel
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.security.MessageDigest

/** One Personal or Brand identity available under a Google login. */
@Serializable
data class DesktopYouTubeProfile(
    val profileId: String,
    val name: String,
    val handle: String = "",
    val avatar: String? = null,
    val pageId: String? = null,
    val dataSyncId: String? = null,
    val authUser: String = "0",
    val isBrandAccount: Boolean = false,
)

/** A Google login kept independently from every other captured login. */
@Serializable
data class DesktopGoogleAccount(
    val accountId: String,
    val name: String = "",
    val email: String = "",
    val avatar: String? = null,
    val profiles: List<DesktopYouTubeProfile> = emptyList(),
    val activeProfileId: String? = null,
    /** The browser profile this session was taken from, as the path of its cookie store. */
    val sourceProfile: String? = null,
    /** Opaque OpenID Connect subject used only for YouTube Data API authorization. */
    val youtubeDataOidcSubject: String? = null,
    /** Explicit YouTube Data API channel ID selected for playlist artwork operations. */
    val youtubeDataChannelId: String? = null,
)

/**
 * Resolves the currently selected Music profile, falling back to the account's saved selection
 * and then its first profile only when the explicit current selection is unavailable.
 */
internal fun desktopYouTubeProfileForSelection(
    account: DesktopGoogleAccount,
    selectedProfileId: String?,
): DesktopYouTubeProfile? =
    account.profiles.firstOrNull { it.profileId == selectedProfileId }
        ?: account.profiles.firstOrNull { it.profileId == account.activeProfileId }
        ?: account.profiles.firstOrNull()

/**
 * Adds the verified YouTube Data API identity to the exact saved BitChord account that
 * initiated OAuth. The target is found by its captured account ID and rechecked against its
 * current email; a changed or removed account is never silently rebound.
 */
internal fun accountsWithYouTubeDataIdentity(
    savedAccounts: List<DesktopGoogleAccount>,
    targetAccountId: String,
    expectedEmail: String,
    identity: DesktopYouTubeDataAuth.Identity,
): List<DesktopGoogleAccount>? {
    val index = savedAccounts.indexOfFirst { it.accountId == targetAccountId }
    if (index < 0) return null
    val linked = savedAccounts[index].withVerifiedYouTubeDataIdentity(expectedEmail, identity)
        ?: return null
    return savedAccounts.toMutableList().also { it[index] = linked }
}


/**
 * Selects only a channel returned by the authenticated Data API for the captured account.
 * The OIDC subject must still match the grant linked to that account; Music profile IDs are
 * deliberately not consulted or changed here.
 */
internal fun DesktopGoogleAccount.withSelectedYouTubeDataChannel(
    expectedSubject: String,
    channel: DesktopYouTubeDataApi.OwnedChannel,
): DesktopGoogleAccount? {
    val expected = expectedSubject.trim()
    val linkedSubject = youtubeDataOidcSubject?.trim().orEmpty()
    val channelId = channel.id.trim()
    if (expected.isBlank() || linkedSubject.isBlank() || linkedSubject != expected || channelId.isBlank()) {
        return null
    }
    return copy(youtubeDataChannelId = channelId)
}

/** Applies an explicit selection to the exact account captured before the OAuth flow. */
internal fun accountsWithSelectedYouTubeDataChannel(
    savedAccounts: List<DesktopGoogleAccount>,
    targetAccountId: String,
    expectedSubject: String,
    channel: DesktopYouTubeDataApi.OwnedChannel,
): List<DesktopGoogleAccount>? {
    val index = savedAccounts.indexOfFirst { it.accountId == targetAccountId }
    if (index < 0) return null
    val selected = savedAccounts[index].withSelectedYouTubeDataChannel(expectedSubject, channel)
        ?: return null
    return savedAccounts.toMutableList().also { it[index] = selected }
}

/**
 * Reconciles a saved selection against a fresh channels.list(mine=true) result.
 * A disappeared channel is cleared; another owned channel is never selected automatically.
 */
internal fun DesktopGoogleAccount.withAvailableYouTubeDataChannel(
    expectedSubject: String,
    ownedChannels: List<DesktopYouTubeDataApi.OwnedChannel>,
): DesktopGoogleAccount? {
    val expected = expectedSubject.trim()
    val linkedSubject = youtubeDataOidcSubject?.trim().orEmpty()
    if (expected.isBlank() || linkedSubject.isBlank() || linkedSubject != expected) return null
    val availableIds = ownedChannels.asSequence()
        .map { it.id.trim() }
        .filter(String::isNotBlank)
        .toSet()
    val stillAvailable = youtubeDataChannelId?.takeIf { it in availableIds }
    return copy(youtubeDataChannelId = stillAvailable)
}


/** Removes the Data API grant and selected channel only from the matching linked Google subject. */
internal fun DesktopGoogleAccount.withoutYouTubeDataIdentity(
    expectedSubject: String,
): DesktopGoogleAccount? {
    val expected = expectedSubject.trim()
    val linked = youtubeDataOidcSubject?.trim().orEmpty()
    if (expected.isBlank() || linked.isBlank() || linked != expected) return null
    return copy(youtubeDataOidcSubject = null, youtubeDataChannelId = null)
}

internal fun accountsWithoutYouTubeDataIdentity(
    savedAccounts: List<DesktopGoogleAccount>,
    targetAccountId: String,
    expectedSubject: String,
): List<DesktopGoogleAccount>? {
    val index = savedAccounts.indexOfFirst { it.accountId == targetAccountId }
    if (index < 0) return null
    val unlinked = savedAccounts[index].withoutYouTubeDataIdentity(expectedSubject) ?: return null
    return savedAccounts.toMutableList().also { it[index] = unlinked }
}

/** Pure validation keeps OAuth identity binding testable without touching local preferences. */
internal fun DesktopGoogleAccount.withVerifiedYouTubeDataIdentity(
    expectedEmail: String,
    identity: DesktopYouTubeDataAuth.Identity,
): DesktopGoogleAccount? {
    val expected = expectedEmail.trim()
    val storedEmail = email.trim()
    val verifiedEmail = identity.email.trim()
    val subject = identity.subject.trim()
    if (expected.isBlank() || storedEmail.isBlank() || verifiedEmail.isBlank() || subject.isBlank()) return null
    if (!identity.emailVerified) return null
    if (!storedEmail.equals(expected, ignoreCase = true)) return null
    if (!verifiedEmail.equals(expected, ignoreCase = true)) return null

    val existingSubject = youtubeDataOidcSubject?.takeIf(String::isNotBlank)
    if (existingSubject != null && existingSubject != subject) return null
    return copy(youtubeDataOidcSubject = subject)
}


/**
 * Merges a newly captured YouTube Music login into its saved account without discarding
 * details when the account-menu request was temporarily unavailable.
 *
 * A Data API OAuth link is retained only when the recaptured login supplies no new email
 * (temporary omission) or its new email still matches the old email. A changed email clears
 * the link so a later OAuth flow must explicitly verify and bind the new Google identity.
 */
internal fun recapturedDesktopGoogleAccount(
    accountId: String,
    details: Account?,
    profiles: List<DesktopYouTubeProfile>,
    activeProfileId: String?,
    sourceProfile: String?,
    previous: DesktopGoogleAccount?,
): DesktopGoogleAccount {
    val incomingEmail = details?.email?.trim()?.takeIf(String::isNotBlank)
    val previousEmail = previous?.email?.trim()?.takeIf(String::isNotBlank)
    val sameGoogleEmail = previous != null &&
        (incomingEmail == null || incomingEmail.equals(previousEmail, ignoreCase = true))

    return DesktopGoogleAccount(
        accountId = accountId,
        name = details?.name?.takeIf(String::isNotBlank)
            ?: previous?.name?.takeIf { sameGoogleEmail }.orEmpty(),
        email = incomingEmail ?: previous?.email?.takeIf { sameGoogleEmail }.orEmpty(),
        avatar = details?.thumbnailUrl ?: previous?.avatar?.takeIf { sameGoogleEmail },
        profiles = profiles,
        activeProfileId = activeProfileId,
        sourceProfile = sourceProfile ?: previous?.sourceProfile,
        youtubeDataOidcSubject = previous?.youtubeDataOidcSubject.takeIf { sameGoogleEmail },
        youtubeDataChannelId = previous?.youtubeDataChannelId.takeIf { sameGoogleEmail },
    )
}

/** Every Google login this app is holding, and which channel it is acting as. */
internal object DesktopAccounts {

    private const val KEY_ACCOUNTS = "google_accounts_v1"
    private const val KEY_ACTIVE_ACCOUNT = "active_google_account_v1"
    private const val KEY_ACTIVE_PROFILE = "active_google_profile_v1"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val persistence get() = DesktopPersistence()

    fun accounts(): List<DesktopGoogleAccount> {
        val raw = DesktopPreferenceChunks.read(persistence.preferences, KEY_ACCOUNTS) ?: return emptyList()
        return runCatching { json.decodeFromString<List<DesktopGoogleAccount>>(raw) }.getOrDefault(emptyList())
    }

    fun activeAccountId(): String? = persistence.string(KEY_ACTIVE_ACCOUNT).takeIf { it.isNotBlank() }

    fun activeProfileId(): String? = persistence.string(KEY_ACTIVE_PROFILE).takeIf { it.isNotBlank() }

    fun active(): DesktopGoogleAccount? =
        accounts().firstOrNull { it.accountId == activeAccountId() } ?: accounts().firstOrNull()

    fun activeProfile(): DesktopYouTubeProfile? {
        val account = active() ?: return null
        return desktopYouTubeProfileForSelection(account, activeProfileId())
    }

    /** The identity for a stored account, or null when its cookie has gone. */
    fun sessionFor(account: DesktopGoogleAccount, profile: DesktopYouTubeProfile?): DesktopYouTubeAuth.Session? {
        val cookie = cookieOf(account.accountId) ?: return null
        return DesktopYouTubeAuth.Session(
            cookie = cookie,
            authUser = profile?.authUser ?: "0",
            pageId = profile?.pageId,
            dataSyncId = profile?.dataSyncId,
        )
    }

    /** Puts the chosen account into force, renewing it first if it has gone flat. */
    suspend fun activate(): DesktopYouTubeAuth.Session? {
        val account = active() ?: run {
            DesktopYouTubeAuth.adopt(null)
            return null
        }
        val profile = activeProfile()
        val stored = sessionFor(account, profile)
        if (stored == null) {
            DesktopTrackLog.log("account '${account.email.ifBlank { account.name }}' has no stored credential any more")
            DesktopYouTubeAuth.adopt(null)
            return null
        }
        DesktopYouTubeSession.adoptSessionScope(stored.cookie)?.let { live ->
            val session = healedIdentity(account, profile, stored, live)
            DesktopYouTubeAuth.adopt(session)
            return session
        }

        DesktopTrackLog.log("the stored session has expired; looking for a fresh one in the browser it came from")
        val renewed = renewFromBrowser(account)
        if (renewed == null) {
            // Anonymous rather than broken.
            DesktopTrackLog.log("could not renew the session; browsing as a guest until it is signed in again")
            DesktopYouTubeAuth.adopt(null)
        }
        return renewed
    }

    /**
     * The live shell's own answer about who this cookie acts as, unless the
     * listener deliberately picked a brand channel.
     *
     * What activate() used to do was adopt [stored] — the identity captured
     * when the login was saved — even though it had just gone and read [live],
     * the same question answered by the shell *now*. Google rotates an
     * account's `dataSyncId`, so a stored personal identity can silently go
     * stale; sending it as `onBehalfOfUser` is answered 400 INVALID_ARGUMENT
     * on every browse and next from then on, and this app's own log caught the
     * mismatch and still kept the stale side ("server shell identity differs
     * from selected profile; retaining override"). The feed 400s, radio and
     * history die, and only luck (a run that installed no override) says the
     * account is fine.
     *
     * For the account's own channel there is nothing to preserve: the shell's
     * fresh pair *is* the identity, so it is adopted, written back over the
     * stored profile, and used. A brand channel is different — there the
     * stored pair is the whole point of the override (the shell offers the
     * account's default, not the channel the listener chose), so it stands.
     * Android's equivalent guard is `loadChannels`, which re-detects profiles
     * and refreshes ids on every account load.
     */
    @Synchronized
    private fun healedIdentity(
        account: DesktopGoogleAccount,
        profile: DesktopYouTubeProfile?,
        stored: DesktopYouTubeAuth.Session,
        live: DesktopYouTubeAuth.Session,
    ): DesktopYouTubeAuth.Session {
        // No stored profile at all, or the listener did not pick a brand one:
        // the shell's answer wins, and the stored record learns from it.
        val brand = profile?.pageId?.takeIf { it.isNotBlank() }
        if (brand == null) {
            val changed = stored.dataSyncId != live.dataSyncId ||
                stored.authUser != live.authUser
            if (changed) {
                val fresh = profile?.copy(
                    dataSyncId = live.dataSyncId,
                    authUser = live.authUser,
                ) ?: DesktopYouTubeProfile(
                    profileId = live.dataSyncId ?: account.accountId,
                    name = account.name.ifBlank { "YouTube Music" },
                    handle = account.email,
                    avatar = account.avatar,
                    pageId = null,
                    dataSyncId = live.dataSyncId,
                    authUser = live.authUser,
                    isBrandAccount = false,
                )
                write(
                    accounts().map {
                        if (it.accountId == account.accountId) {
                            it.copy(
                                profiles = it.profiles.map { existing ->
                                    if (existing.profileId == fresh.profileId) fresh else existing
                                },
                                activeProfileId = fresh.profileId,
                            )
                        } else {
                            it
                        }
                    },
                )
                DesktopTrackLog.log(
                    "adopted the shell's fresh channel identity" +
                        if (stored.dataSyncId != live.dataSyncId) " (the stored one had gone stale)" else "",
                )
            }
            return live
        }
        // Brand channel: keep what the listener picked, but take the live
        // session's fresh cookie context for everything else.
        return stored
    }

    /** Reads the source browser's cookies again and saves them if they are live. */
    private suspend fun renewFromBrowser(account: DesktopGoogleAccount): DesktopYouTubeAuth.Session? {
        val candidates = DesktopBrowserCookies.profiles()
        // The one it came from first, then any other holding a live session for the *same account*
        // — matched on the id the shell reports, not on the path.
        val ordered = candidates.sortedByDescending { it.database.toString() == account.sourceProfile }
        for (profile in ordered) {
            val jar = (DesktopBrowserCookies.read(profile) as? DesktopBrowserCookies.Result.Session)?.cookie
                ?: continue
            val scope = DesktopYouTubeSession.adoptSessionScope(jar) ?: continue
            val belongs = scope.dataSyncId == account.accountId ||
                (account.sourceProfile != null && profile.database.toString() == account.sourceProfile)
            if (!belongs) continue
            DesktopYouTubeAuth.adopt(scope)
            writeCookie(account.accountId, jar)
            rememberSource(account, profile.database.toString())
            DesktopTrackLog.log("renewed the session from ${profile.label}")
            return scope
        }
        return null
    }

    /** Notes where a renewal came from, so the next one starts there. */
    @Synchronized
    private fun rememberSource(account: DesktopGoogleAccount, source: String) {
        if (account.sourceProfile == source) return
        write(accounts().map { if (it.accountId == account.accountId) it.copy(sourceProfile = source) else it })
    }

    /** Puts the chosen account and channel into force for this process. */
    fun applyActive(): DesktopYouTubeAuth.Session? {
        val account = active()
        if (account == null) {
            DesktopYouTubeAuth.adopt(null)
            return null
        }
        val session = sessionFor(account, activeProfile())
        DesktopYouTubeAuth.adopt(session)
        if (session == null) {
            DesktopTrackLog.log("account '${account.email.ifBlank { account.name }}' has no stored credential any more")
        }
        return session
    }

    /** Saves a captured login and makes it the active one. */
    @Synchronized
    fun save(
        cookie: String,
        scope: DesktopYouTubeAuth.Session,
        details: Account?,
        channels: List<AccountChannel>,
        sourceProfile: String? = null,
    ): DesktopGoogleAccount {
        val accountId = scope.dataSyncId?.takeIf { it.isNotBlank() } ?: digest(cookie).take(24)
        val profiles = channels.map { channel ->
            DesktopYouTubeProfile(
                profileId = channel.pageId ?: channel.dataSyncId ?: "profile:" + digest(channel.name).take(16),
                name = channel.name,
                handle = channel.subtitle,
                avatar = channel.thumbnailUrl,
                pageId = channel.pageId,
                dataSyncId = channel.dataSyncId,
                authUser = scope.authUser,
                isBrandAccount = channel.pageId != null,
            )
        }.ifEmpty {
            // No switcher answer is not the same as no channels: every login has at least the one
            // the shell is already acting as.
            listOf(
                DesktopYouTubeProfile(
                    profileId = scope.pageId ?: scope.dataSyncId ?: accountId,
                    name = details?.name?.ifBlank { null } ?: "YouTube Music",
                    handle = details?.email.orEmpty(),
                    avatar = details?.thumbnailUrl,
                    pageId = scope.pageId,
                    dataSyncId = scope.dataSyncId,
                    authUser = scope.authUser,
                    isBrandAccount = scope.pageId != null,
                ),
            )
        }
        val chosen = profiles.firstOrNull { it.pageId != null && it.pageId == scope.pageId }
            ?: profiles.firstOrNull { it.dataSyncId != null && it.dataSyncId == scope.dataSyncId }
            ?: profiles.first()
        val previous = accounts().firstOrNull { it.accountId == accountId }
        val account = recapturedDesktopGoogleAccount(
            accountId = accountId,
            details = details,
            profiles = profiles,
            activeProfileId = chosen.profileId,
            sourceProfile = sourceProfile,
            previous = previous,
        )
        writeCookie(accountId, cookie)
        write(accounts().filterNot { it.accountId == accountId } + account)
        select(accountId, chosen.profileId)
        return account
    }

    /**
     * Persists a verified Data API identity on the account captured before OAuth started.
     * It intentionally does not attach the grant to whichever account happens to be active now.
     */
    @Synchronized
    fun bindYouTubeDataIdentity(
        accountId: String,
        expectedEmail: String,
        identity: DesktopYouTubeDataAuth.Identity,
    ): Boolean {
        val updated = accountsWithYouTubeDataIdentity(accounts(), accountId, expectedEmail, identity)
            ?: return false
        write(updated)
        return true
    }



    /** Clears the Data API link after its token has been locally removed/revoked. */
    @Synchronized
    fun unlinkYouTubeDataIdentity(accountId: String, expectedSubject: String): Boolean {
        val updated = accountsWithoutYouTubeDataIdentity(accounts(), accountId, expectedSubject)
            ?: return false
        write(updated)
        return true
    }

    /**
     * Stores an explicitly selected Data API channel on the exact account captured before OAuth.
     * This does not switch or rewrite the active YouTube Music profile.
     */
    @Synchronized
    fun selectYouTubeDataChannel(
        accountId: String,
        expectedSubject: String,
        channel: DesktopYouTubeDataApi.OwnedChannel,
    ): Boolean {
        val updated = accountsWithSelectedYouTubeDataChannel(
            savedAccounts = accounts(),
            targetAccountId = accountId,
            expectedSubject = expectedSubject,
            channel = channel,
        ) ?: return false
        write(updated)
        return true
    }

    /** Clears a stale selection after a fresh owned-channel query, without choosing a fallback. */
    @Synchronized
    fun reconcileYouTubeDataChannelSelection(
        accountId: String,
        expectedSubject: String,
        ownedChannels: List<DesktopYouTubeDataApi.OwnedChannel>,
    ): Boolean {
        val saved = accounts()
        val index = saved.indexOfFirst { it.accountId == accountId }
        if (index < 0) return false
        val reconciled = saved[index].withAvailableYouTubeDataChannel(expectedSubject, ownedChannels)
            ?: return false
        if (reconciled == saved[index]) return true
        write(saved.toMutableList().also { it[index] = reconciled })
        return true
    }

    fun select(accountId: String, profileId: String?) {
        persistence.saveString(KEY_ACTIVE_ACCOUNT, accountId)
        persistence.saveString(KEY_ACTIVE_PROFILE, profileId.orEmpty())
        applyActive()
    }

    @Synchronized
    fun remove(accountId: String) {
        DesktopSecretStore.remove(attributesFor(accountId))
        persistence.saveString(cookieFallbackKey(accountId), "")
        val remaining = accounts().filterNot { it.accountId == accountId }
        write(remaining)
        val next = remaining.firstOrNull()
        persistence.saveString(KEY_ACTIVE_ACCOUNT, next?.accountId.orEmpty())
        persistence.saveString(KEY_ACTIVE_PROFILE, next?.activeProfileId.orEmpty())
        applyActive()
    }

    private fun write(value: List<DesktopGoogleAccount>) {
        DesktopPreferenceChunks.write(persistence.preferences, KEY_ACCOUNTS, json.encodeToString(kotlinx.serialization.builtins.ListSerializer(DesktopGoogleAccount.serializer()), value))
    }

    // ---- Where the credential itself lives ---------------------------------

    private fun attributesFor(accountId: String) =
        mapOf("application" to "bitchord", "account" to accountId)

    /** The keyring first, and a preference only when there is no keyring. */
    private fun writeCookie(accountId: String, cookie: String) {
        val stored = DesktopSecretStore.store(
            label = DesktopStrings["d_bitchord_youtube_music_session", "BitChord — YouTube Music session"],
            attributes = attributesFor(accountId),
            secret = cookie.toByteArray(Charsets.UTF_8),
        )
        if (stored) {
            persistence.saveString(cookieFallbackKey(accountId), "")
        } else {
            DesktopTrackLog.log("no keyring available; keeping the session in preferences instead")
            DesktopPreferenceChunks.write(persistence.preferences, cookieFallbackKey(accountId), cookie)
        }
    }

    fun cookieOf(accountId: String): String? =
        DesktopSecretStore.lookup(attributesFor(accountId))?.toString(Charsets.UTF_8)?.takeIf { it.isNotBlank() }
            ?: DesktopPreferenceChunks.read(persistence.preferences, cookieFallbackKey(accountId))
                ?.takeIf { it.isNotBlank() }

    private fun cookieFallbackKey(accountId: String) = "google_cookie_$accountId"

    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}

/** Reads the account renderers out of YouTube Music's own account endpoints. */
internal object DesktopAccountParser {

    /** Name, email and photo, from the header the account menu opens with. */
    fun account(root: JsonElement): Account? {
        val header = DesktopSearchClient.renderers(root, "activeAccountHeaderRenderer").firstOrNull() ?: return null
        val name = header.text("accountName")
        if (name.isBlank()) return null
        return Account(
            name = name,
            email = header.text("email").ifBlank { header.text("channelHandle") },
            thumbnailUrl = header.photo(),
        )
    }

    /** The channels a switcher response offers, in the order YouTube lists them. */
    fun channels(root: JsonElement): List<AccountChannel> =
        DesktopSearchClient.renderers(root, "accountItem").mapNotNull { item ->
            val name = item.text("accountName")
            if (name.isBlank()) return@mapNotNull null
            val pageId = item.findString("pageId")
            // `<accountSyncId>||<sessionSyncId>`; only the first half names the account, exactly as
            // in the shell's own DATASYNC_ID.
            val dataSyncId = item.findString("datasyncIdToken")?.substringBefore("||")?.takeIf { it.isNotBlank() }
            if (pageId == null && dataSyncId == null) return@mapNotNull null
            AccountChannel(
                name = name,
                subtitle = item.text("channelHandle").ifBlank { item.text("accountByline") },
                thumbnailUrl = item.photo(),
                pageId = pageId,
                dataSyncId = dataSyncId,
                activeOnWeb = (item["isSelected"] as? JsonPrimitive)?.content == "true",
            )
        }.distinctBy { it.key }

    /** A renderer's `runs`/`simpleText` field, whichever it used. */
    private fun JsonObject.text(field: String): String {
        val node = this[field] as? JsonObject ?: return ""
        (node["runs"] as? JsonArray)?.let { runs ->
            return runs.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull.orEmpty() }
        }
        return node["simpleText"]?.jsonPrimitive?.contentOrNull.orEmpty()
    }

    /** The largest thumbnail the account photo offers. */
    private fun JsonObject.photo(): String? =
        ((this["accountPhoto"] as? JsonObject)?.get("thumbnails") as? JsonArray)
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull

    /** The first value of [key] anywhere inside, whatever it is wrapped in. */
    private fun JsonElement.findString(key: String): String? = when (this) {
        is JsonObject -> (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: values.firstNotNullOfOrNull { it.findString(key) }
        is JsonArray -> firstNotNullOfOrNull { it.findString(key) }
        else -> null
    }
}
