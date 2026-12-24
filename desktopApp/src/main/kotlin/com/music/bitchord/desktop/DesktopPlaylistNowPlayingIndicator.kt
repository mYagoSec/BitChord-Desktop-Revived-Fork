package com.music.bitchord.desktop

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal data class DesktopPlaylistNowPlayingVisual(
    val showEqualizer: Boolean,
    val titleColor: Color,
    val indicatorColor: Color,
    val animateIndicator: Boolean,
)

/** Pure presentation policy, separate from the playback and Compose animation implementation. */
internal fun desktopPlaylistNowPlayingVisual(
    isPlaylist: Boolean,
    isCurrentEntry: Boolean,
    accentMode: DesktopAccentMode,
    reduceAnimation: Boolean,
    isActivelyAdvancing: Boolean,
    currentTitleColor: Color,
    inactiveTitleColor: Color,
): DesktopPlaylistNowPlayingVisual {
    val currentPlaylistEntry = isPlaylist && isCurrentEntry
    val redCurrentPlaylistEntry = currentPlaylistEntry && accentMode == DesktopAccentMode.APPLE_MUSIC_RED
    return DesktopPlaylistNowPlayingVisual(
        // The current track must be identifiable in every accent mode; only its color changes.
        showEqualizer = currentPlaylistEntry,
        titleColor = when {
            redCurrentPlaylistEntry -> DESKTOP_APPLE_MUSIC_RED
            isCurrentEntry -> currentTitleColor
            else -> inactiveTitleColor
        },
        indicatorColor = if (redCurrentPlaylistEntry) DESKTOP_APPLE_MUSIC_RED else currentTitleColor,
        animateIndicator = currentPlaylistEntry && isActivelyAdvancing && !reduceAnimation,
    )
}

/**
 * The static branch does not create an infinite transition. Paused, buffering and reduced-motion
 * states therefore draw fixed bars without scheduling animation frames.
 */
internal fun desktopPlaylistNowPlayingAccessibilityLabel(trackNumber: Int): String =
    DesktopStrings.format(
        "d_now_playing_track",
        trackNumber,
        fallback = "Now playing, track %1\$d",
    )

@Composable
internal fun DesktopPlaylistNowPlayingEqualizer(
    color: Color,
    animated: Boolean,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    if (animated) {
        AnimatedDesktopPlaylistEqualizer(color, accessibilityLabel, modifier)
    } else {
        StaticDesktopPlaylistEqualizer(color, accessibilityLabel, modifier)
    }
}

@Composable
private fun StaticDesktopPlaylistEqualizer(color: Color, accessibilityLabel: String, modifier: Modifier) {
    Canvas(modifier.width(28.dp).height(18.dp).semantics { contentDescription = accessibilityLabel }) {
        drawDesktopEqualizerBars(color, 0.34f, 0.76f, 0.48f)
    }
}

@Composable
private fun AnimatedDesktopPlaylistEqualizer(color: Color, accessibilityLabel: String, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "playlist-now-playing-equalizer")
    val first by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "playlist-equalizer-first",
    )
    val middle by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(430, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "playlist-equalizer-middle",
    )
    val last by transition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(610, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "playlist-equalizer-last",
    )
    Canvas(modifier.width(28.dp).height(18.dp).semantics { contentDescription = accessibilityLabel }) {
        drawDesktopEqualizerBars(color, first, middle, last)
    }
}

private fun DrawScope.drawDesktopEqualizerBars(
    color: Color,
    firstHeight: Float,
    middleHeight: Float,
    lastHeight: Float,
) {
    val barWidth = 3.dp.toPx()
    val gap = 3.dp.toPx()
    val maxHeight = size.height * 0.82f
    val totalWidth = barWidth * 3f + gap * 2f
    val startX = (size.width - totalWidth) / 2f
    val radius = CornerRadius(barWidth / 2f)
    drawEqualizerBar(color, startX, barWidth, maxHeight, firstHeight, radius)
    drawEqualizerBar(color, startX + barWidth + gap, barWidth, maxHeight, middleHeight, radius)
    drawEqualizerBar(color, startX + (barWidth + gap) * 2f, barWidth, maxHeight, lastHeight, radius)
}

private fun DrawScope.drawEqualizerBar(
    color: Color,
    left: Float,
    width: Float,
    maxHeight: Float,
    heightFraction: Float,
    radius: CornerRadius,
) {
    val barHeight = (maxHeight * heightFraction).coerceAtLeast(2.dp.toPx())
    drawRoundRect(
        color = color,
        topLeft = Offset(left, (size.height - barHeight) / 2f),
        size = Size(width, barHeight),
        cornerRadius = radius,
    )
}
