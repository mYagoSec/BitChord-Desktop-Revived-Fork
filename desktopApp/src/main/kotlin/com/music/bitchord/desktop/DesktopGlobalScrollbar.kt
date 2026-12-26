package com.music.bitchord.desktop

import androidx.compose.foundation.ScrollbarAdapter
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp

internal data class DesktopScrollbarMetrics(
    val scrollOffset: Float,
    val maxScrollOffset: Float,
)

/** Returns null until Foundation has reliable, finite content and viewport measurements. */
internal fun desktopScrollbarMetrics(
    scrollOffset: Int,
    contentSize: Int,
    viewportSize: Int,
): DesktopScrollbarMetrics? {
    if (
        scrollOffset == Int.MAX_VALUE ||
        contentSize == Int.MAX_VALUE ||
        viewportSize == Int.MAX_VALUE ||
        scrollOffset < 0 ||
        contentSize < 0 ||
        viewportSize <= 0
    ) {
        return null
    }

    val maxOffset = (contentSize.toLong() - viewportSize.toLong())
        .coerceAtLeast(0L)
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toFloat()
    return DesktopScrollbarMetrics(
        scrollOffset = scrollOffset.toFloat().coerceIn(0f, maxOffset),
        maxScrollOffset = maxOffset,
    )
}

/**
 * Keeps the scrollbar thumb's displayed range stable while LazyColumn/LazyGrid refine their
 * estimated content size. When the list is idle at the top, the next page-size estimate is adopted.
 */
internal class DesktopScrollableScrollbarAdapter(
    private val state: ScrollableState,
) : ScrollbarAdapter {
    private var stableContentSize: Int? = null

    private data class Metrics(
        val live: DesktopScrollbarMetrics,
        val displayed: DesktopScrollbarMetrics,
    )

    private fun currentMetrics(): Metrics? {
        val indicator = state.scrollIndicatorState ?: return null
        val live = desktopScrollbarMetrics(
            scrollOffset = indicator.scrollOffset,
            contentSize = indicator.contentSize,
            viewportSize = indicator.viewportSize,
        ) ?: return null

        // Refresh at the top after motion stops. During the complete scroll session the
        // displayed content size stays fixed, avoiding thumb growth/shrink as items are measured.
        if (stableContentSize == null || (!state.isScrollInProgress && live.scrollOffset == 0f)) {
            stableContentSize = indicator.contentSize
        }
        val displayed = desktopStableScrollbarMetrics(
            scrollOffset = indicator.scrollOffset,
            contentSize = indicator.contentSize,
            viewportSize = indicator.viewportSize,
            stableContentSize = stableContentSize,
        ) ?: return null
        return Metrics(live = live, displayed = displayed)
    }

    override val scrollOffset: Float
        get() = currentMetrics()?.displayed?.scrollOffset ?: 0f

    override fun maxScrollOffset(containerSize: Int): Float {
        if (containerSize <= 0) return 0f
        return currentMetrics()?.displayed?.maxScrollOffset ?: 0f
    }

    override suspend fun scrollTo(containerSize: Int, scrollOffset: Float) {
        if (containerSize <= 0 || !scrollOffset.isFinite()) return
        val metrics = currentMetrics() ?: return
        val displayedRange = metrics.displayed.maxScrollOffset
        val fraction = if (displayedRange > 0f) {
            (scrollOffset / displayedRange).coerceIn(0f, 1f)
        } else {
            0f
        }
        // The visible thumb uses a stable range; convert its position back to the live range
        // so dragging still reaches the actual bottom if the lazy estimate changed meanwhile.
        val target = fraction * metrics.live.maxScrollOffset
        val delta = target - metrics.live.scrollOffset
        if (delta != 0f) state.scrollBy(delta)
    }
}

/**
 * Maps a changing lazy-layout estimate onto a stable displayed range. Scroll position is
 * normalized against the live range, so the thumb remains draggable all the way to the true end.
 */
internal fun desktopStableScrollbarMetrics(
    scrollOffset: Int,
    contentSize: Int,
    viewportSize: Int,
    stableContentSize: Int?,
): DesktopScrollbarMetrics? {
    val live = desktopScrollbarMetrics(scrollOffset, contentSize, viewportSize) ?: return null
    val displayedContentSize = stableContentSize ?: contentSize
    if (displayedContentSize < 0 || displayedContentSize == Int.MAX_VALUE) return null
    if (displayedContentSize == contentSize) return live

    val displayedMaxOffset = (displayedContentSize.toLong() - viewportSize.toLong())
        .coerceAtLeast(0L)
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toFloat()
    val progress = if (live.maxScrollOffset > 0f) {
        (live.scrollOffset / live.maxScrollOffset).coerceIn(0f, 1f)
    } else {
        0f
    }
    return DesktopScrollbarMetrics(
        scrollOffset = (progress * displayedMaxOffset).coerceIn(0f, displayedMaxOffset),
        maxScrollOffset = displayedMaxOffset,
    )
}

internal data class DesktopGlobalScrollbarRegistration(
    val owner: Any,
    val adapter: ScrollbarAdapter,
)

/** One active owner at a time; stale pages can only clear their own registration. */
internal class DesktopGlobalScrollbarRegistry {
    var active by mutableStateOf<DesktopGlobalScrollbarRegistration?>(null)
        private set

    fun register(owner: Any, adapter: ScrollbarAdapter) {
        active = DesktopGlobalScrollbarRegistration(owner, adapter)
    }

    fun clear(owner: Any) {
        if (active?.owner === owner) active = null
    }
}

internal val LocalDesktopGlobalScrollbarRegistry =
    compositionLocalOf<DesktopGlobalScrollbarRegistry?> { null }

@Composable
internal fun RegisterDesktopGlobalScrollbar(
    state: ScrollableState?,
    enabled: Boolean = true,
) {
    val registry = LocalDesktopGlobalScrollbarRegistry.current ?: return
    val owner = remember { Any() }
    val adapter = remember(state) { state?.let(::DesktopScrollableScrollbarAdapter) }

    DisposableEffect(registry, owner, adapter, enabled) {
        if (enabled && adapter != null) registry.register(owner, adapter)
        onDispose { registry.clear(owner) }
    }
}

@Composable
internal fun DesktopVerticalScrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
) {
    VerticalScrollbar(
        adapter = adapter,
        modifier = modifier
            .width(6.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp),
        style = ScrollbarStyle(
            minimalHeight = 24.dp,
            thickness = 6.dp,
            shape = CircleShape,
            hoverDurationMillis = 180,
            unhoverColor = DesktopTheme.palette.secondary.copy(alpha = 0.42f),
            hoverColor = DesktopTheme.palette.navAccent.copy(alpha = 0.94f),
        ),
    )
}

@Composable
internal fun DesktopGlobalScrollbarOverlay(modifier: Modifier = Modifier) {
    val registry = LocalDesktopGlobalScrollbarRegistry.current ?: return
    val registration = registry.active ?: return
    DesktopVerticalScrollbar(
        adapter = registration.adapter,
        modifier = modifier,
    )
}
