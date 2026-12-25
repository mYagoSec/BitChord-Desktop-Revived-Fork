package com.music.bitchord.desktop

import com.music.bitchord.desktop.icons.DesktopIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.music.bitchord.ui.player.LyricsPanelColors
import com.music.bitchord.ui.player.LocalLyricsPanelColors
import com.music.bitchord.ui.player.QueuePanelColors
import com.music.bitchord.ui.player.LocalQueuePanelColors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/** What the column beside the page is showing. */
internal enum class DesktopSidePanel { LYRICS, QUEUE, DETAILS }

internal data class DesktopSidePanelEmptyCopy(
    val title: String,
    val description: String,
)

/** Keep empty states specific to the panel, rather than reusing one generic placeholder. */
internal fun desktopSidePanelEmptyCopy(panel: DesktopSidePanel): DesktopSidePanelEmptyCopy =
    when (panel) {
        DesktopSidePanel.LYRICS -> DesktopSidePanelEmptyCopy(
            title = "No lyrics yet",
            description = "Start a song to see its synchronized lyrics here.",
        )
        DesktopSidePanel.QUEUE -> DesktopSidePanelEmptyCopy(
            title = "Nothing queued",
            description = "Add tracks or start an album to build your Up Next list.",
        )
        DesktopSidePanel.DETAILS -> DesktopSidePanelEmptyCopy(
            title = "Nothing playing",
            description = "Artwork, credits and track details appear here while music plays.",
        )
    }

/**
 * Responsive width that gives the right-hand panels more reading room on ultrawide displays
 * without taking the same space from narrower laptop windows.
 */
internal fun desktopSidePanelWidthDp(availableWidthDp: Float): Float = when {
    availableWidthDp < 1_360f -> 320f
    availableWidthDp >= 2_000f -> 400f
    else -> 360f
}

/** Consistent, theme-aware empty presentation for Lyrics, Queue and Details. */
@Composable
internal fun DesktopSidePanelEmptyState(panel: DesktopSidePanel) {
    val copy = desktopSidePanelEmptyCopy(panel)
    val icon = when (panel) {
        DesktopSidePanel.LYRICS -> DesktopIcons.Player.Lyrics
        DesktopSidePanel.QUEUE -> DesktopIcons.Player.QueueMusic
        DesktopSidePanel.DETAILS -> DesktopIcons.Player.MusicNote
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(62.dp)
                .clip(CircleShape)
                .background(DesktopTheme.palette.cardInsetFill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DesktopSecondary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(17.dp))
        Text(
            copy.title,
            color = DesktopForeground,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            copy.description,
            color = DesktopSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Apple Music's right-hand sidebar: lyrics, queue or details beside the main page.
 * DesktopPageWithSidePanel reserves the panel's measured width on every page; this flag controls
 * only whether the panel uses the frosted Haze material while the Home feed is visible.
 */
@Composable
internal fun DesktopSidePanelColumn(
    panel: DesktopSidePanel?,
    onClose: () -> Unit,
    blurBackground: Boolean = false,
    headerSubtitle: String? = null,
    headerSubtitleOnClick: (() -> Unit)? = null,
    content: @Composable (DesktopSidePanel) -> Unit,
) {
    // Held through the exit, so the column slides out with what it had in it rather than empty.
    var shown by remember { mutableStateOf(panel) }
    if (panel != null) shown = panel
    val haze = LocalDesktopHaze.current
    val glassActive = blurBackground && haze != null &&
        DesktopAppearanceSettings.blurEnabled(DesktopBlurArea.SIDE_PANELS)
    // Lyrics, Queue and Details share the same material even while crossfading.
    val panelFill = DesktopTheme.palette.lyricsSurface
    // Measure the actual window width outside AnimatedVisibility. Its enter/exit animation
    // constrains the child width; measuring inside would change the responsive breakpoint mid-slide.
    BoxWithConstraints(Modifier.fillMaxHeight()) {
        val panelWidth = desktopSidePanelWidthDp(maxWidth.value).dp
        AnimatedVisibility(
            visible = panel != null,
            enter = expandHorizontally(tween(SLIDE_MS, easing = FastOutSlowInEasing), expandFrom = Alignment.Start) +
                fadeIn(tween(SLIDE_MS)),
            exit = shrinkHorizontally(tween(SLIDE_MS, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Start) +
                fadeOut(tween(SLIDE_MS / 2)),
        ) {
            val glass = if (glassActive) {
                Modifier.hazeEffect(state = requireNotNull(haze)) {
                    blurEnabled = true
                    blurRadius = 40.dp
                    backgroundColor = panelFill
                    tints = listOf(HazeTint(panelFill.copy(alpha = 0.73f)))
                }
            } else Modifier.background(panelFill)
            Box(Modifier.width(panelWidth).fillMaxHeight()) {
                Row(Modifier.matchParentSize().then(glass)) {
                Box(Modifier.width(1.dp).fillMaxHeight().background(DesktopDivider))
                Crossfade(
                    targetState = shown ?: return@Row,
                    animationSpec = tween(CROSSFADE_MS),
                    label = "sidePanel",
                ) { which ->
                    Box(
                        Modifier.fillMaxSize().background(
                            if (glassActive) Color.Transparent else panelFill,
                        ),
                    ) {
                        // Keep the existing panel geometry independent from its background material.
                        Column(Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(
                                        if (which == DesktopSidePanel.DETAILS && !headerSubtitle.isNullOrBlank()) {
                                            DETAILS_HEADER_HEIGHT
                                        } else {
                                            HEADER_HEIGHT
                                        },
                                    )
                                    .padding(start = 8.dp, end = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Keep the panel close control away from the window's top-right X.
                                DesktopToolbarButton(onClick = onClose, size = 28.dp) {
                                    Icon(
                                        DesktopIcons.Actions.Close,
                                        DesktopStrings["close", "Close"],
                                        tint = DesktopSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = when (which) {
                                            DesktopSidePanel.LYRICS -> DesktopStrings["lyrics", "Lyrics"]
                                            DesktopSidePanel.DETAILS -> "Now playing"
                                            DesktopSidePanel.QUEUE -> "Queue"
                                        },
                                        color = DesktopForeground,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                    if (which == DesktopSidePanel.DETAILS && !headerSubtitle.isNullOrBlank()) {
                                        Text(
                                            text = headerSubtitle,
                                            modifier = if (headerSubtitleOnClick != null) {
                                                Modifier.clickable(onClick = headerSubtitleOnClick)
                                            } else {
                                                Modifier
                                            },
                                            color = if (headerSubtitleOnClick != null) DesktopAccent else DesktopSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(
                                        start = when (which) {
                                            DesktopSidePanel.LYRICS -> 18.dp
                                            DesktopSidePanel.DETAILS -> 0.dp
                                            DesktopSidePanel.QUEUE -> 14.dp
                                        },
                                        end = when (which) {
                                            DesktopSidePanel.LYRICS -> 18.dp
                                            DesktopSidePanel.DETAILS -> 0.dp
                                            DesktopSidePanel.QUEUE -> 4.dp
                                        },
                                        bottom = if (which == DesktopSidePanel.DETAILS) 0.dp else 14.dp,
                                    ),
                            ) {
                                if (which == DesktopSidePanel.LYRICS && DesktopTheme.isLight) {
                                    CompositionLocalProvider(
                                        LocalLyricsPanelColors provides LyricsPanelColors(
                                            primary = LIGHT_PANEL_PRIMARY,
                                            secondary = LIGHT_PANEL_SECONDARY,
                                            inactive = LIGHT_PANEL_INACTIVE,
                                            iconSurface = Color(0xFF243044),
                                            selection = Color(0xFF1C273B),
                                            isLight = true,
                                        ),
                                    ) { content(which) }
                                } else if (which == DesktopSidePanel.QUEUE && DesktopTheme.isLight) {
                                    CompositionLocalProvider(
                                        LocalQueuePanelColors provides QueuePanelColors(
                                            primary = LIGHT_PANEL_PRIMARY,
                                            secondary = LIGHT_PANEL_SECONDARY,
                                            heading = LIGHT_PANEL_INACTIVE,
                                            muted = LIGHT_PANEL_SECONDARY,
                                        ),
                                    ) { content(which) }
                                } else content(which)
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

private val LIGHT_PANEL_PRIMARY = Color(0xFF1B2230)
private val LIGHT_PANEL_SECONDARY = Color(0xFF596272)
private val LIGHT_PANEL_INACTIVE = Color(0xFF3E485A)

private val HEADER_HEIGHT = 46.dp
private val DETAILS_HEADER_HEIGHT = 58.dp
private const val SLIDE_MS = 260
private const val CROSSFADE_MS = 180
