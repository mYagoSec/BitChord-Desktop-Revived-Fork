package com.music.bitchord.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt


/** Maximum content height that keeps a menu adjacent to its anchor when enough space exists. */
internal fun desktopMenuPortalMaxHeight(
    anchor: Rect,
    viewportHeight: Int,
    margin: Int,
    minAdjacentHeight: Int,
    keepAdjacent: Boolean,
): Int {
    val below = anchor.bottom.roundToInt() + margin
    val maxWindowHeight = (viewportHeight - 2 * margin).coerceAtLeast(0)
    val adjacentHeight = maxOf(
        anchor.top.roundToInt() - 2 * margin,
        viewportHeight - below - margin,
    )
    return if (keepAdjacent && adjacentHeight >= minAdjacentHeight) {
        minOf(maxWindowHeight, adjacentHeight)
    } else {
        maxWindowHeight
    }
}

/** Places a measured menu, preferring below the anchor and flipping/clamping to the viewport. */
internal fun desktopMenuPortalOffset(
    anchor: Rect,
    childSize: IntSize,
    viewportSize: IntSize,
    margin: Int,
    horizontalBiasPx: Int = 0,
): IntOffset {
    val below = anchor.bottom.roundToInt() + margin
    val above = anchor.top.roundToInt() - childSize.height - margin
    val placeAbove = below + childSize.height + margin > viewportSize.height && above >= margin
    val y = if (placeAbove) above else below
    val x = (anchor.left.roundToInt() + horizontalBiasPx).coerceIn(
        margin, (viewportSize.width - childSize.width - margin).coerceAtLeast(margin),
    )
    val finalY = y.coerceIn(
        margin, (viewportSize.height - childSize.height - margin).coerceAtLeast(margin),
    )
    return IntOffset(x, finalY)
}

/** Renders menus in the main window so Haze can sample the actual page below them. */
internal class DesktopMenuPortalState {
    internal val entry: MutableState<DesktopMenuPortalEntry?> = mutableStateOf(null)
    internal var onClosed: () -> Unit = {}
    internal var originInRoot: Offset = Offset.Zero
    private var press: Offset? = null
    private var pressedAt = 0L

    internal fun show(next: DesktopMenuPortalEntry) {
        val previous = entry.value
        if (previous?.owner === next.owner && previous.anchor == next.anchor &&
            previous.horizontalBiasPx == next.horizontalBiasPx && previous.keepAdjacent == next.keepAdjacent &&
            previous.content === next.content
        ) return

        entry.value = next
        if (previous?.owner !== next.owner) previous?.onDismiss?.invoke()
    }

    internal fun recordPress(position: Offset) {
        press = position + originInRoot
        pressedAt = System.nanoTime()
    }

    internal fun recentPress(): Rect? = press
        ?.takeIf { System.nanoTime() - pressedAt < 500_000_000L }
        ?.let { Rect(it, Size.Zero) }
}

internal fun Modifier.desktopMenuPointer(state: DesktopMenuPortalState): Modifier =
    onGloballyPositioned { state.originInRoot = it.positionInRoot() }
        .pointerInput(state) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) {
                        event.changes.firstOrNull()?.let { state.recordPress(it.position) }
                    }
                }
            }
        }

internal data class DesktopMenuPortalEntry(
    val owner: Any,
    val horizontalBiasPx: Int = 0,
    val anchor: Rect,
    val onDismiss: () -> Unit,
    val content: @Composable () -> Unit,
    val keepAdjacent: Boolean = false,
)

internal val LocalDesktopMenuPortal = staticCompositionLocalOf<DesktopMenuPortalState?> { null }
/** Only the fullscreen player's popup needs a negative placement bias. */
internal val LocalDesktopMenuHorizontalBias = staticCompositionLocalOf { 0.dp }

/**
 * Immediate, un-dimmed context menu. Keep the existing transparent full-screen
 * hit target for outside-click/Escape dismissal and scrolling protection.
 * Only the menu card uses Haze; nothing draws over the page behind it.
 */
@Composable
internal fun DesktopMenuPortal(state: DesktopMenuPortalState) {
    val shown = state.entry.value ?: return
    val focusRequester = remember(shown.owner) { FocusRequester() }
    LaunchedEffect(shown.owner) { focusRequester.requestFocus() }

    Box(
        Modifier.fillMaxSize()
            .focusRequester(focusRequester)
            .onPreviewKeyEvent {
                if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                    shown.onDismiss()
                    true
                } else false
            }
            .focusable(),
    ) {
        val density = LocalDensity.current
        Box(
            Modifier.fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { shown.onDismiss() }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                },
        )
        val margin = with(density) { 12.dp.roundToPx() }
        val minAdjacentHeight = with(density) { 96.dp.roundToPx() }
        Layout(
            content = { Box { key(shown.owner) { shown.content() } } },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val anchor = shown.anchor.translate(-state.originInRoot)
            val maxHeight = desktopMenuPortalMaxHeight(
                anchor = anchor,
                viewportHeight = constraints.maxHeight,
                margin = margin,
                minAdjacentHeight = minAdjacentHeight,
                keepAdjacent = shown.keepAdjacent,
            )
            val child = measurables.single().measure(constraints.copy(
                minWidth = 0,
                minHeight = 0,
                maxWidth = (constraints.maxWidth - 2 * margin).coerceAtLeast(0),
                maxHeight = maxHeight,
            ))
            val offset = desktopMenuPortalOffset(
                anchor = anchor,
                childSize = IntSize(child.width, child.height),
                viewportSize = IntSize(constraints.maxWidth, constraints.maxHeight),
                margin = margin,
                horizontalBiasPx = shown.horizontalBiasPx,
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                child.place(offset.x, offset.y)
            }
        }
    }
}
