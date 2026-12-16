package com.music.bitchord.desktop

import androidx.compose.runtime.mutableStateOf
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult

/** The regular Search page's session; Quick Search deliberately owns a different session. */
internal class DesktopSearchSession<T> {
    val query = mutableStateOf("")
    val filter = mutableStateOf(SearchFilter.ALL)
    val rows = mutableStateOf<List<T>>(emptyList())
    val typing = mutableStateOf(false)
    val committed = mutableStateOf(false)
    val inputFocused = mutableStateOf(false)
    val loading = mutableStateOf(false)
    val error = mutableStateOf<String?>(null)
    val generation = mutableStateOf(0L)
    val continuation = mutableStateOf<String?>(null)
    val loadingMore = mutableStateOf(false)
    val loadMoreError = mutableStateOf<String?>(null)

    private val requestedContinuations = mutableSetOf<String>()

    data class Request(val generation: Long, val query: String, val filter: SearchFilter)
    data class MoreRequest(
        val generation: Long,
        val query: String,
        val filter: SearchFilter,
        val token: String,
    )

    private fun clearPages() {
        continuation.value = null
        loadingMore.value = false
        loadMoreError.value = null
        requestedContinuations.clear()
    }

    fun edit(text: String) {
        generation.value++
        query.value = text
        typing.value = text.isNotBlank()
        committed.value = false
        loading.value = false
        error.value = null
        rows.value = emptyList()
        clearPages()
    }

    fun focus(focused: Boolean) {
        inputFocused.value = focused
        // A result can receive focus on mouse-down, before its onClick runs on mouse-up.
        // Keep it mounted during that transfer; dismissal belongs to the whole Search
        // focus group, an outside press, or a completed result action.
        if (focused) typing.value = !committed.value && query.value.isNotBlank()
    }

    fun dismissSuggestions() {
        typing.value = false
    }

    fun reset() {
        edit("")
        focus(false)
    }

    fun submit(): Request? {
        if (query.value.isBlank()) return null
        generation.value++
        typing.value = false
        committed.value = true
        loading.value = true
        error.value = null
        rows.value = emptyList()
        clearPages()
        return Request(generation.value, query.value, filter.value)
    }

    fun isCurrent(request: Request): Boolean = request.generation == generation.value &&
        request.query == query.value && request.filter == filter.value && committed.value

    fun complete(
        request: Request,
        results: List<T>,
        nextContinuation: String? = null,
    ): Boolean {
        if (!isCurrent(request)) return false
        rows.value = results
        continuation.value = nextContinuation?.takeIf(String::isNotBlank)
        requestedContinuations.clear()
        loadingMore.value = false
        loadMoreError.value = null
        error.value = null
        loading.value = false
        return true
    }

    fun fail(request: Request, message: String) {
        if (!isCurrent(request)) return
        rows.value = emptyList()
        clearPages()
        error.value = message
        loading.value = false
    }

    /** Starts the next page once. Failures require explicit retry; repeated tokens stop the cycle. */
    fun beginMore(retry: Boolean = false): MoreRequest? {
        if (!committed.value || loading.value || loadingMore.value) return null
        if (loadMoreError.value != null && !retry) return null
        val token = continuation.value?.takeIf(String::isNotBlank) ?: return null
        if (token in requestedContinuations) {
            continuation.value = null
            return null
        }
        loadMoreError.value = null
        loadingMore.value = true
        return MoreRequest(generation.value, query.value, filter.value, token)
    }

    private fun isCurrent(request: MoreRequest): Boolean =
        request.generation == generation.value &&
            request.query == query.value &&
            request.filter == filter.value &&
            committed.value &&
            continuation.value == request.token

    fun completeMore(
        request: MoreRequest,
        results: List<T>,
        nextContinuation: String?,
        identity: (T) -> String,
    ): Boolean {
        if (!isCurrent(request) || !loadingMore.value) return false
        requestedContinuations += request.token
        val known = rows.value.mapTo(mutableSetOf(), identity)
        val additions = results.filter { known.add(identity(it)) }
        rows.value = rows.value + additions
        continuation.value = nextContinuation?.takeIf { token ->
            token.isNotBlank() && token != request.token && token !in requestedContinuations
        }
        loadingMore.value = false
        loadMoreError.value = null
        return true
    }

    fun failMore(request: MoreRequest, message: String) {
        if (!isCurrent(request) || !loadingMore.value) return
        loadingMore.value = false
        loadMoreError.value = message
    }
}

/** TopTrack and Track represent the same recording; browse hits use their stable browse id. */
internal fun desktopSearchResultIdentity(result: SearchResult): String = when (result) {
    is SearchResult.TopTrack -> "track:${result.song.videoId}"
    is SearchResult.Track -> "track:${result.song.videoId}"
    is SearchResult.Browse -> "browse:${result.item.browseId}"
}
