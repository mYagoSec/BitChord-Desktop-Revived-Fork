package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song

/** The credited lead artist and the best provider-backed channel destination for an album. */
internal data class DesktopAlbumArtistPresentation(
    val name: String,
    val browseId: String?,
)

internal fun desktopAlbumArtistPresentation(
    songs: List<Song>,
    collectionCredit: String,
): DesktopAlbumArtistPresentation {
    val leadArtist = songs.asSequence()
        .flatMap { it.artists.asSequence() }
        .firstOrNull()
    val name = leadArtist?.name?.takeIf(String::isNotBlank)
        ?: collectionCredit.takeIf(String::isNotBlank)
        ?: songs.firstOrNull()?.artist?.takeIf(String::isNotBlank).orEmpty()
    val browseId = leadArtist?.browseId?.takeIf(String::isNotBlank)
        ?: songs.firstNotNullOfOrNull { it.artistId?.takeIf(String::isNotBlank) }

    return DesktopAlbumArtistPresentation(name = name, browseId = browseId)
}
