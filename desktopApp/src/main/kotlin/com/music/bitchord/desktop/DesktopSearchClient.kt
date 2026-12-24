package com.music.bitchord.desktop

import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.PlaylistManualOrderResult
import com.music.bitchord.data.innertube.Innertube
import com.music.bitchord.data.model.ArtistPage
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.HomeFeed
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.KeyedMix
import com.music.bitchord.data.model.LibraryPage
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.MoodGenreSection
import com.music.bitchord.data.model.PlaylistPrivacy
import com.music.bitchord.data.model.PlaylistVideoOrder
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * The desktop's door onto YouTube Music.
 *
 * Nothing here talks to YouTube itself any more: every call is the phone's own
 * [YtMusicRepository] / [Innertube], shared from `:shared`, so a parsing fix
 * lands on both at once. What stays is the desktop's calling convention — the
 * names its pages already use, and [DesktopCollection] for a browsed page.
 */
object DesktopSearchClient {

    suspend fun search(
        query: String,
        filter: SearchFilter = SearchFilter.SONGS,
    ): Result<List<SearchResult>> {
        if (query.isBlank()) return Result.failure(IllegalArgumentException("Search query cannot be empty"))
        return YtMusicRepository.search(query.trim(), filter)
    }

    /** First page for the regular Search screen, retaining YouTube's continuation token. */
    suspend fun searchPage(
        query: String,
        filter: SearchFilter,
    ): Result<YtMusicRepository.SearchPage> {
        if (query.isBlank()) return Result.failure(IllegalArgumentException("Search query cannot be empty"))
        return YtMusicRepository.searchPage(query.trim(), filter)
    }

    /** Later page for the regular Search screen; Quick Search intentionally remains first-page only. */
    suspend fun searchContinuation(
        token: String,
        filter: SearchFilter,
    ): Result<YtMusicRepository.SearchPage> {
        if (token.isBlank()) return Result.failure(IllegalArgumentException("Search continuation cannot be empty"))
        return YtMusicRepository.searchContinuation(token, filter)
    }

    suspend fun home(): Result<HomeFeed> = YtMusicRepository.home()

    /** The original BitChord Radio feed: account-specific, localized music mixes. */
    suspend fun mixedForYouKeyed(): Result<List<KeyedMix>> = YtMusicRepository.mixedForYouKeyed()

    suspend fun moreHome(token: String): Result<HomeFeed> = YtMusicRepository.moreHome(token)

    suspend fun homeSupplement(browseId: String): Result<List<HomeShelf>> =
        YtMusicRepository.homeSupplement(browseId)

    /** Optional personalized shelf, fetched after the regional New feed appears. */
    suspend fun followedArtistsForNew(): Result<HomeShelf?> =
        YtMusicRepository.followedArtistsForNew()

    fun appendFollowedArtistsShelf(
        existing: List<HomeShelf>,
        followed: HomeShelf?,
    ): List<HomeShelf> = com.music.bitchord.data.appendFollowedArtistsShelf(existing, followed)

    suspend fun browseShelves(browseId: String, params: String? = null): Result<List<HomeShelf>> =
        YtMusicRepository.browseShelves(browseId, params)

    val HOME_SUPPLEMENT_BROWSE_IDS: List<String> get() = YtMusicRepository.HOME_SUPPLEMENT_BROWSE_IDS

    suspend fun moodAndGenres(): Result<List<MoodGenreSection>> = YtMusicRepository.moodAndGenres()

    suspend fun moodGenreShelves(browseId: String, params: String?): Result<List<HomeShelf>> =
        YtMusicRepository.moodGenreShelves(browseId, params)

    suspend fun moodGenreArtwork(browseId: String, params: String?): Result<String?> =
        YtMusicRepository.moodGenreArtwork(browseId, params)

    /** An album, playlist or artist song list, in the shape the desktop's collection page draws. */
    /** One metadata-only lookup for a remote playlist's authoritative track count. */
    suspend fun playlistTrackCount(browseId: String): Result<Int?> =
        YtMusicRepository.playlistTrackCount(browseId)

    suspend fun browse(browseId: String, fallback: BrowseItem? = null): Result<DesktopCollection> =
        YtMusicRepository.browseSongs(browseId).map { page ->
            val header = page.header
            DesktopCollection(
                browseId = browseId,
                title = header?.title?.takeIf(String::isNotBlank)
                    ?: fallback?.title?.takeIf(String::isNotBlank)
                    ?: "Collection",
                subtitle = header?.subtitle?.takeIf(String::isNotBlank) ?: fallback?.subtitle.orEmpty(),
                thumbnailUrl = header?.thumbnailUrl ?: fallback?.thumbnailUrl,
                type = fallback?.type?.takeIf { it != BrowseType.OTHER } ?: browseTypeOf(browseId),
                songs = page.songs,
                continuation = page.continuation,
                description = page.description,
                owned = page.owned,
                suggestedSongs = page.suggested,
                authorName = header?.authorName,
                authorBrowseId = header?.authorBrowseId,
                authorThumbnailUrl = header?.authorThumbnailUrl,
                collaborative = header?.collaborative == true,
            )
        }

    /** The rows after a collection's first page, and the token after those. */
    suspend fun moreCollectionSongs(
        token: String,
        @Suppress("UNUSED_PARAMETER") artistFallback: String? = null,
    ): Result<Pair<List<Song>, String?>> =
        YtMusicRepository.moreSongs(token).map { it.songs to it.continuation }

    suspend fun history(): Result<List<Song>> = YtMusicRepository.history()

    suspend fun radio(videoId: String): Result<List<Song>> = YtMusicRepository.radio(videoId)

    suspend fun trackLinks(videoId: String): Result<Song> = YtMusicRepository.trackLinks(videoId)

    suspend fun library(): Result<LibraryPage> = YtMusicRepository.library()

    /** Follows Liked Music's pages past the first, handing each page's ids over as it lands. */
    suspend fun syncLikedIds(firstToken: String, onIds: suspend (Set<String>) -> Unit) {
        val seen = HashSet<String>()
        var next: String? = firstToken
        while (next != null && seen.add(next)) {
            val page = YtMusicRepository.moreSongs(next).getOrNull() ?: return
            onIds(page.songs.mapTo(HashSet()) { it.videoId })
            next = page.continuation
        }
    }

    suspend fun rate(videoId: String, status: LikeStatus): Result<Unit> = YtMusicRepository.rate(videoId, status)

    suspend fun artistPage(browseId: String): Result<ArtistPage> = YtMusicRepository.artistPage(browseId)

    suspend fun setSubscribed(channelId: String, subscribed: Boolean): Result<Unit> =
        YtMusicRepository.setSubscribed(channelId, subscribed)

    suspend fun createPlaylist(
        title: String,
        privacy: PlaylistPrivacy,
        videoIds: List<String> = emptyList(),
    ): Result<String> = YtMusicRepository.createPlaylist(title, privacy, videoIds)

    suspend fun deletePlaylist(playlistId: String): Result<Unit> = YtMusicRepository.deletePlaylist(playlistId)

    suspend fun renamePlaylist(playlistId: String, title: String): Result<Unit> =
        YtMusicRepository.renamePlaylist(playlistId, title)

    suspend fun addToPlaylist(playlistId: String, videoIds: List<String>): Result<Map<String, String>> =
        YtMusicRepository.addToPlaylist(playlistId, videoIds)

    suspend fun addToPlaylistEntries(playlistId: String, videoIds: List<String>): Result<List<Pair<String, String>>> =
        YtMusicRepository.addToPlaylistEntries(playlistId, videoIds)

    suspend fun removeFromPlaylist(playlistId: String, entries: List<Pair<String, String>>): Result<Unit> =
        YtMusicRepository.removeFromPlaylist(playlistId, entries)

    /** Every current playlist row, fetched across pages with its stable set-video id. */
    suspend fun playlistEntries(browseId: String): Result<List<Song>> =
        YtMusicRepository.playlistEntries(browseId)

    /** Persists a complete ordering of a playlist's set-video ids. */
    suspend fun reorderPlaylist(
        playlistId: String,
        current: List<String>,
        target: List<String>,
    ): Result<Unit> = YtMusicRepository.reorderPlaylist(playlistId, current, target)

    suspend fun setPlaylistVideoOrder(
        playlistId: String,
        order: PlaylistVideoOrder,
    ): Result<Unit> = YtMusicRepository.setPlaylistVideoOrder(playlistId, order)

    /** Explicitly converts the playlist's current contents to newest-first Manual order. */
    suspend fun setManualPlaylistOrderFromNewestFirst(
        playlistId: String,
        browseId: String,
    ): Result<PlaylistManualOrderResult> =
        YtMusicRepository.setManualPlaylistOrderFromNewestFirst(playlistId, browseId)

    suspend fun setManualPlaylistOrderFromOldestFirst(
        playlistId: String,
        browseId: String,
    ): Result<PlaylistManualOrderResult> =
        YtMusicRepository.setManualPlaylistOrderFromOldestFirst(playlistId, browseId)

    suspend fun searchTypeahead(input: String): Result<List<SearchResult>> =
        YtMusicRepository.searchTypeahead(input).map { it.rows }

    suspend fun searchSuggestions(input: String): Result<List<String>> = YtMusicRepository.searchSuggestions(input)

    suspend fun accountMenu(): Result<JsonObject> = runCatching { Innertube.accountMenu() }

    suspend fun accountsList(): Result<JsonObject> = runCatching { Innertube.accountsList() }

    /** The account's own playlists among a library shelf's items — the ones an edit can target. */
    internal fun userPlaylists(items: List<com.music.bitchord.data.model.ShelfItem>) =
        com.music.bitchord.data.innertube.InnertubeParser.parseUserPlaylists(items)

    internal fun isVideoId(id: String): Boolean = VIDEO_ID.matches(id)

    private val VIDEO_ID = Regex("""[A-Za-z0-9_-]{11}""")

    /** Every object named [name] anywhere under [root], depth first. */
    internal fun renderers(root: JsonElement, name: String): List<JsonObject> = buildList {
        fun walk(element: JsonElement) {
            when (element) {
                is JsonObject -> element.forEach { (key, value) ->
                    if (key == name && value is JsonObject) add(value)
                    walk(value)
                }
                is JsonArray -> element.forEach(::walk)
                else -> Unit
            }
        }
        walk(root)
    }
}

data class DesktopCollection(
    val browseId: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val type: BrowseType,
    val songs: List<Song>,
    /** The token for the rows after these, or null once there are none. */
    val continuation: String? = null,
    /**
     * Whether this is a playlist the account made, rather than one it saved — null when the page
     * does not say, or when it is not a playlist at all.
     */
    val owned: Boolean? = null,
    /** Editorial description returned by the browse response, if present. */
    val description: String? = null,
    /**
     * A page opened before its tracks have arrived: the id and whatever the card that opened it
     * knew, drawn as a loader until the browse answers.
     */
    val loading: Boolean = false,
    /** YouTube Music's separate suggestions shelf for an owned playlist, not part of its track list. */
    val suggestedSongs: List<Song> = emptyList(),
    /** Public creator metadata from the playlist header; absent when YouTube does not supply it. */
    val authorName: String? = null,
    val authorBrowseId: String? = null,
    val authorThumbnailUrl: String? = null,
    /** True when YouTube marks the header facepile as a collaboration. */
    val collaborative: Boolean = false,
) {
    /** The raw id an edit is addressed to; the browse id carries a `VL` prefix. */
    val playlistId: String get() = browseId.removePrefix("VL")
}

/** Safe, unique audio suggestions that are not already present in the complete loaded playlist. */
internal fun desktopPlaylistSuggestions(collection: DesktopCollection): List<Song> {
    if (collection.type != BrowseType.PLAYLIST ||
        !collection.browseId.startsWith("VL") ||
        collection.owned != true
    ) return emptyList()

    val existingVideoIds = collection.songs.mapTo(HashSet(), Song::videoId)
    return collection.suggestedSongs
        .filter { !it.isVideo && DesktopSearchClient.isVideoId(it.videoId) && it.videoId !in existingVideoIds }
        .distinctBy(Song::videoId)
}

internal fun browseTypeOf(browseId: String): BrowseType = when {
    browseId.startsWith("MPREb_") || browseId.startsWith("OLAK5uy_") -> BrowseType.ALBUM
    browseId.startsWith("VL") -> BrowseType.PLAYLIST
    browseId.startsWith("UC") -> BrowseType.ARTIST
    else -> BrowseType.OTHER
}
