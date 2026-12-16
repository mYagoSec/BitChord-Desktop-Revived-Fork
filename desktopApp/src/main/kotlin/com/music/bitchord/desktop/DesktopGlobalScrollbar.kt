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

/** Uses Foundation's real pixel metrics, so lists and grids share the same adapter without estimates. */
internal class DesktopScrollableScrollbarAdapter(
    private val state: ScrollableState,
) : ScrollbarAdapter {
    override val scrollOffset: Float
        get() {
            val indicator = state.scrollIndicatorState ?: return 0f
            return desktopScrollbarMetrics(
                scrollOffset = indicator.scrollOffset,
                contentSize = indicator.contentSize,
                viewportSize = indicator.viewportSize,
            )?.scrollOffset ?: 0f
        }

    override fun maxScrollOffset(containerSize: Int): Float {
        if (containerSize <= 0) return 0f
        val indicator = state.scrollIndicatorState ?: return 0f
        return desktopScrollbarMetrics(
            scrollOffset = indicator.scrollOffset,
            contentSize = indicator.contentSize,
            viewportSize = indicator.viewportSize,
        )?.maxScrollOffset ?: 0f
    }

    override suspend fun scrollTo(containerSize: Int, scrollOffset: Float) {
        if (containerSize <= 0 || !scrollOffset.isFinite()) return
        val indicator = state.scrollIndicatorState ?: return
        val metrics = desktopScrollbarMetrics(
            scrollOffset = indicator.scrollOffset,
            contentSize = indicator.contentSize,
            viewportSize = indicator.viewportSize,
        ) ?: return
        val target = scrollOffset.coerceIn(0f, metrics.maxScrollOffset)
        val delta = target - metrics.scrollOffset
        if (delta != 0f) state.scrollBy(delta)
    }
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

internal val DesktopGlobalScrollbarSidePanelGutter = 22.dp

@Composable
internal fun DesktopGlobalScrollbarOverlay(modifier: Modifier = Modifier) {
    val registry = LocalDesktopGlobalScrollbarRegistry.current ?: return
    val registration = registry.active ?: return
    VerticalScrollbar(
        adapter = registration.adapter,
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
