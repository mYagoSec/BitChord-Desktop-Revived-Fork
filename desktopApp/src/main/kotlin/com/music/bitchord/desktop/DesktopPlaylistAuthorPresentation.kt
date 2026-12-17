package com.music.bitchord.desktop

import com.music.bitchord.data.model.BrowseType

/**
 * Provider-backed author presentation for a collection header.
 *
 * Owned playlists use the Music profile selected in BitChord. Their response metadata is only a
 * fallback when its author name matches that profile; third-party playlists use their own public
 * creator metadata and never borrow the active account's avatar or handle.
 */
internal data class DesktopPlaylistAuthorPresentation(
    val name: String?,
    val avatarUrl: String?,
    val browseId: String?,
    val handle: String?,
)

internal fun desktopPlaylistAuthorPresentation(
    collection: DesktopCollection,
    activeProfile: DesktopYouTubeProfile?,
): DesktopPlaylistAuthorPresentation? {
    if (collection.type != BrowseType.PLAYLIST || collection.collaborative) return null

    if (collection.owned != true) {
        return DesktopPlaylistAuthorPresentation(
            name = collection.authorName,
            avatarUrl = collection.authorThumbnailUrl,
            browseId = collection.authorBrowseId,
            handle = null,
        )
    }

    val matchesActiveProfileAuthor = collection.authorName?.equals(
        activeProfile?.name,
        ignoreCase = true,
    ) == true
    return DesktopPlaylistAuthorPresentation(
        name = activeProfile?.name?.takeIf(String::isNotBlank) ?: collection.authorName,
        avatarUrl = activeProfile?.avatar?.takeIf(String::isNotBlank)
            ?: collection.authorThumbnailUrl.takeIf { matchesActiveProfileAuthor },
        browseId = activeProfile?.pageId?.takeIf(String::isNotBlank)
            ?: collection.authorBrowseId.takeIf { matchesActiveProfileAuthor },
        handle = activeProfile?.handle?.trim()?.takeIf(::isPublicYouTubeHandle),
    )
}

/** Account-switcher bylines can also be emails or labels; only a valid-looking @handle is usable. */
internal fun isPublicYouTubeHandle(value: String?): Boolean {
    val handle = value?.trim().orEmpty()
    return handle.startsWith("@") &&
        handle.length > 1 &&
        !handle.any(Char::isWhitespace) &&
        '/' !in handle
}
