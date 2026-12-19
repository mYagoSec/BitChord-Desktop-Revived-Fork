package com.music.bitchord.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Shows playlist visibility only when Google has confirmed it for the account currently active
 * in BitChord. YouTube Music cookies, channel/profile IDs and cached playlist metadata are never
 * used as a substitute for the verified YouTube Data API identity.
 */
@Composable
internal fun rememberDesktopPlaylistPrivacyLabel(
    playlistId: String,
    isYouTubePlaylist: Boolean,
    activeAccount: DesktopGoogleAccount?,
): String? {
    val auth = remember { DesktopYouTubeDataAuth() }
    val api = remember { DesktopYouTubeDataApi() }
    val label by produceState<String?>(
        initialValue = null,
        playlistId,
        isYouTubePlaylist,
        activeAccount?.accountId,
        activeAccount?.youtubeDataOidcSubject,
    ) {
        value = null
        if (!shouldLookupDesktopPlaylistPrivacy(playlistId, isYouTubePlaylist, activeAccount, auth.isConfigured())) {
            return@produceState
        }
        val target = activeAccount ?: return@produceState
        val subject = target.youtubeDataOidcSubject?.trim()?.takeIf(String::isNotBlank)
            ?: return@produceState
        try {
            val status = when (val authorization = auth.authorize(subject)) {
                DesktopYouTubeDataAuth.Outcome.NeedsConsent -> null
                is DesktopYouTubeDataAuth.Outcome.Granted ->
                    api.getPlaylistPrivacyStatus(authorization.accessToken, playlistId)
            }
            currentCoroutineContext().ensureActive()
            val nowActive = DesktopAccounts.active()
            if (
                nowActive?.accountId == target.accountId &&
                nowActive.youtubeDataOidcSubject?.trim() == subject
            ) {
                value = desktopPlaylistPrivacyLabel(status)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            // Unknown is intentionally represented by no label. Do not infer privacy from ownership,
            // playlist origin, a failed request, or any value cached for another account.
            DesktopTrackLog.log(
                "playlist privacy lookup unavailable: ${failure.javaClass.simpleName}",
            )
        }
    }
    return label
}

internal fun shouldLookupDesktopPlaylistPrivacy(
    playlistId: String,
    isYouTubePlaylist: Boolean,
    activeAccount: DesktopGoogleAccount?,
    oauthConfigured: Boolean,
): Boolean {
    val subject = activeAccount?.youtubeDataOidcSubject?.trim()
    return isYouTubePlaylist &&
        playlistId.isNotBlank() &&
        activeAccount != null &&
        activeAccount.accountId.isNotBlank() &&
        !subject.isNullOrBlank() &&
        oauthConfigured
}

internal fun desktopPlaylistPrivacyLabel(
    status: DesktopYouTubeDataApi.PlaylistPrivacyStatus?,
): String? = when (status) {
    DesktopYouTubeDataApi.PlaylistPrivacyStatus.PRIVATE -> "Private"
    DesktopYouTubeDataApi.PlaylistPrivacyStatus.UNLISTED -> "Unlisted"
    DesktopYouTubeDataApi.PlaylistPrivacyStatus.PUBLIC -> "Public"
    null -> null
}
