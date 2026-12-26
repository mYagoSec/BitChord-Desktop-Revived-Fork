package com.music.bitchord.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

/**
 * Width available to the main page after measuring the trailing panel.
 * Clamp both values so a transiently narrow window never produces invalid constraints.
 */
internal fun desktopPageContentWidth(
    availableWidthPx: Int,
    trailingPanelWidthPx: Int,
    overlayPanel: Boolean,
): Int {
    val available = availableWidthPx.coerceAtLeast(0)
    if (overlayPanel) return available
    return (available - trailingPanelWidthPx.coerceAtLeast(0)).coerceAtLeast(0)
}

/**
 * The main-page scrollbar belongs to the center page, even when that page remains full width
 * beneath an overlay panel. Keep its track immediately before the measured trailing panel.
 */
internal fun desktopPageScrollbarWidth(
    availableWidthPx: Int,
    trailingPanelWidthPx: Int,
): Int = (
    availableWidthPx.coerceAtLeast(0) - trailingPanelWidthPx.coerceAtLeast(0)
).coerceAtLeast(0)

/** Both slots keep their composition identity when navigation changes the panel placement. */
@Composable
internal fun DesktopPageWithSidePanel(
    overlayPanel: Boolean,
    modifier: Modifier = Modifier,
    panel: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val panelWidth = remember { mutableIntStateOf(0) }
    val overlay = rememberUpdatedState(overlayPanel)
    val shelfInset = remember { { if (overlay.value) panelWidth.intValue else 0 } }
    Layout(
        modifier = modifier,
        content = {
            Box {
                CompositionLocalProvider(LocalDesktopShelfEndInset provides shelfInset) { content() }
            }
            Box(Modifier.fillMaxHeight().onSizeChanged { panelWidth.intValue = it.width }) { panel() }
            Box(Modifier.fillMaxSize()) {
                DesktopGlobalScrollbarOverlay(Modifier.align(Alignment.CenterEnd))
            }
        },
    ) { children, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val trailing = children[1].measure(Constraints(0, width, height, height))
        val pageWidth = desktopPageContentWidth(width, trailing.width, overlayPanel)
        val page = children[0].measure(Constraints.fixed(pageWidth, height))
        val scrollbarWidth = desktopPageScrollbarWidth(width, trailing.width)
        val scrollbarOverlay = children[2].measure(Constraints.fixed(scrollbarWidth, height))
        layout(width, height) {
            page.place(0, 0)
            trailing.place(width - trailing.width, 0)
            scrollbarOverlay.place(0, 0)
        }
    }
}
