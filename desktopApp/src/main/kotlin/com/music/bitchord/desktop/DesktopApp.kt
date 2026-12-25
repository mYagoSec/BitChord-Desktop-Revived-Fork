package com.music.bitchord.desktop

import com.music.bitchord.desktop.icons.DesktopIcons

import androidx.compose.foundation.lazy.LazyListState
import com.music.bitchord.ui.components.LocalDesktopSongDragModifier
import com.music.bitchord.ui.components.LocalDesktopArtworkLoadObserver
import com.music.bitchord.ui.components.LocalDesktopSongSelectionHooks
import com.music.bitchord.ui.components.LocalShelfRowChrome
import com.music.bitchord.ui.components.ShelfRowChrome
import com.music.bitchord.ui.components.ShelfRow
import com.music.bitchord.ui.components.contextClick
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateListOf
import com.music.bitchord.ui.components.DESKTOP_PAGE_GUTTER
import com.music.bitchord.ui.components.DESKTOP_SECTION_BOTTOM_PADDING
import com.music.bitchord.ui.components.DESKTOP_SHELF_SPACING
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.ArtworkHoverMode
import com.music.bitchord.ui.components.desktopShelfCardCount
import com.music.bitchord.ui.components.desktopShelfCardWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import com.music.bitchord.ui.components.trackColumnWidth
import com.music.bitchord.ui.player.rememberArtworkColors
import com.music.bitchord.ui.replay.ReplayCreditCard
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.spotify.SpotifyLibrary
import com.music.bitchord.data.spotify.SpotifyPlaylist
import com.music.bitchord.data.spotify.SpotifyImporter
import com.music.bitchord.data.spotify.SPOTIFY_PAGE_PREFIX
import com.music.bitchord.data.model.EntityType
import com.music.bitchord.data.model.SearchHistoryEntity
import com.music.bitchord.ui.LocalPullToRefreshEnabled
import com.music.bitchord.ui.screens.ExploreScreen
import com.music.bitchord.ui.screens.HomeScreen
import com.music.bitchord.ui.screens.LocalDesktopCompactHeadings
import com.music.bitchord.ui.screens.LocalDesktopIntegratedTitleBar
import com.music.bitchord.ui.screens.desktopTopScrollFade
import com.music.bitchord.ui.screens.CompactTrackRow
import com.music.bitchord.ui.screens.LocalDesktopPlaylistDropModifier
import com.music.bitchord.ui.screens.LibraryGridPage
import com.music.bitchord.ui.screens.LibraryLink
import com.music.bitchord.ui.screens.LibraryScreen
import com.music.bitchord.ui.screens.MoodGenrePlaylistsScreen
import com.music.bitchord.ui.screens.SearchScreen
import com.music.bitchord.ui.screens.MixesScreen
import com.music.bitchord.data.NerdStats
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.playback.QueueSource
import com.music.bitchord.playback.QueueTimeline
import com.music.bitchord.playback.QueueTimeline.asQueueEntry
import com.music.bitchord.data.listentogether.partyQueueIndexOf
import com.music.bitchord.data.listentogether.partyUpcomingAfter
import com.music.bitchord.ui.LyricsProviderState
import com.music.bitchord.ui.player.DesktopMenuGlassStyle
import com.music.bitchord.ui.player.LyricsSidePanel
import com.music.bitchord.ui.player.MixViewOverlay
import com.music.bitchord.ui.player.MixViewRequest
import com.music.bitchord.ui.player.NowPlayingScreen
import com.music.bitchord.ui.player.QueueSidePanel
import com.music.bitchord.ui.player.PlayerBack
import com.music.bitchord.ui.player.RepeatModes
import com.music.bitchord.ui.player.rememberMixPulse
import androidx.compose.runtime.SideEffect
import com.music.bitchord.data.model.QueueTier
import com.music.bitchord.data.model.PlaylistVideoOrder
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.focusable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import com.music.bitchord.ui.components.trackArtSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bitchord.desktopapp.generated.resources.Res
import bitchord.desktopapp.generated.resources.artist_hero_more
import bitchord.desktopapp.generated.resources.artist_hero_play
import bitchord.desktopapp.generated.resources.artist_hero_star_filled
import bitchord.desktopapp.generated.resources.artist_hero_star_outline
import bitchord.desktopapp.generated.resources.logo
import bitchord.desktopapp.generated.resources.bitchord_logo_original
import bitchord.desktopapp.generated.resources.bitchord_no_music
import bitchord.desktopapp.generated.resources.bitchord_wordmark
import bitchord.desktopapp.generated.resources.player_transport_next
import bitchord.desktopapp.generated.resources.player_transport_pause
import bitchord.desktopapp.generated.resources.player_transport_play
import bitchord.desktopapp.generated.resources.player_transport_previous
import bitchord.desktopapp.generated.resources.sf_pro_display_bold
import bitchord.desktopapp.generated.resources.sf_pro_display_heavy
import bitchord.desktopapp.generated.resources.sf_pro_display_medium
import bitchord.desktopapp.generated.resources.sf_pro_display_regular
import bitchord.desktopapp.generated.resources.sf_pro_display_semibold
import com.music.bitchord.sharedui.resources.Res as SharedUiRes
import com.music.bitchord.sharedui.resources.spotify_logo
import com.music.bitchord.data.model.ArtistPage
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.LibraryPage
import com.music.bitchord.data.model.mergeLibrarySongPages
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.MoodGenre
import com.music.bitchord.data.model.MoodGenreSection
import com.music.bitchord.data.model.KeyedMix
import com.music.bitchord.data.model.PLAYER_ART_PX
import com.music.bitchord.data.model.PlaylistPrivacy
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.SPOTIFY_MISSING_PREFIX
import com.music.bitchord.data.model.SPOTIFY_PENDING_PREFIX
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.TopPicks
import com.music.bitchord.data.model.TopPick
import com.music.bitchord.data.model.TopPickKind
import com.music.bitchord.data.model.TopPickMood
import com.music.bitchord.ui.screens.MoodGridPage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.SubscriptionState
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.UserPlaylist
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.bestpart.BestPart
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.data.model.isSameTrackAs
import com.music.bitchord.data.model.withoutRepeatsOf
import com.music.bitchord.data.settings.AutomixPerformanceMode
import com.music.bitchord.data.settings.LastPlayerScreen
import com.music.bitchord.data.settings.PlayerTheme
import com.music.bitchord.data.settings.SmartAnalysis
import com.music.bitchord.data.settings.TrackAnalysisState
import com.music.bitchord.data.settings.TransitionWindow
import com.music.bitchord.ui.icons.BitChordIcons
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.system.exitProcess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import org.jetbrains.compose.resources.painterResource

/**
 * The margin every page keeps from the window's edge.
 *
 * Desktop-only pages share Library's edge inset so switching destinations does not move the page
 * content sideways.
 */
internal val DesktopPageGutter = DESKTOP_PAGE_GUTTER

internal val DesktopBackground: Color get() = DesktopTheme.palette.background
internal val DesktopSurface: Color get() = DesktopTheme.palette.surface
private val DesktopSurfaceRaised: Color get() = DesktopTheme.palette.surfaceRaised
internal val DesktopGlass: Color get() = DesktopTheme.palette.glass
internal val DesktopGlassStrong: Color get() = DesktopTheme.palette.glassStrong
internal val DesktopForeground: Color get() = DesktopTheme.palette.foreground
internal val DesktopOnAccent: Color get() = DesktopTheme.palette.onAccent
internal val DesktopSearchFill: Color get() = DesktopTheme.palette.searchSurface
internal val DesktopSubtleFill: Color get() = DesktopTheme.palette.subtleFill

/** The artwork source used by the app-wide color ambience. */
private val LocalDesktopAmbientArtworkUrl = staticCompositionLocalOf<String?> { null }

/** The floating bars in the narrow layout. */
private val DesktopBarGlass: Color get() = DesktopTheme.palette.barGlass

/** The backdrop the floating bars blur. */
internal val LocalDesktopHaze = staticCompositionLocalOf<HazeState?> { null }
/** Only the shelf controls move clear of the Home panel; the feed keeps its full viewport. */
internal val LocalDesktopShelfEndInset = staticCompositionLocalOf<() -> Int> { { 0 } }

/** How much a page's scrollable should keep clear of the floating bars. */
private val LocalDesktopBottomInset = staticCompositionLocalOf { 0.dp }

/** Measured height of the floating mini-player dock at the bottom of the viewport (0.dp when disabled). */
private val LocalDesktopFloatingPlayerHeight = staticCompositionLocalOf { 0.dp }

/** Android's own edge on these bars: `Color.White.copy(alpha = 0.10f)`. */
internal val DesktopBarEdge: Color get() = DesktopTheme.palette.barEdge
internal val DesktopAccent: Color get() = DesktopTheme.palette.accent

/** Deleting, signing out, and anything that failed — the one place a colour survives, as on Android. */
internal val DesktopDestructive: Color get() = DesktopTheme.palette.destructive

/** A chip the way Android draws a chosen segment: solid white with black on it, or nothing at all. */
@Composable
internal fun desktopChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = Color.Transparent,
    labelColor = DesktopSecondary,
    selectedContainerColor = DesktopAccent,
    selectedLabelColor = DesktopOnAccent,
)

/** Android's switch: a white track with a black knob on, a faint wash off. */
@Composable
internal fun desktopSwitchColors() = SwitchDefaults.colors(
    checkedTrackColor = DesktopAccent,
    checkedThumbColor = DesktopOnAccent,
    checkedBorderColor = Color.Transparent,
    uncheckedTrackColor = DesktopForeground.copy(alpha = 0.10f),
    uncheckedThumbColor = DesktopForeground.copy(alpha = 0.35f),
    uncheckedBorderColor = Color.Transparent,
)
internal val DesktopSecondary: Color get() = DesktopTheme.palette.secondary
internal val DesktopDivider: Color get() = DesktopTheme.palette.divider
private const val HOME_REQUEST_TIMEOUT_MS = 12_000L
private const val PLAYER_METADATA_TIMEOUT_MS = 6_000L
private const val STATS_SAMPLE_MS = 5_000L

/** How often the playhead is offered to the history tracker. */
private const val HISTORY_SAMPLE_MS = 5_000L

/** How long the search field is left alone before its typeahead is asked for. */
private const val SUGGESTION_DEBOUNCE_MS = 220L

/** How many tracks a station is built with when one is started explicitly. */
/** A search costs more than a completion, so the live rows wait for a longer pause. */
private const val TYPEAHEAD_MEDIA_DEBOUNCE_MS = 400L

/** How many playable rows the dropdown shows, matching Android's own limit. */
private const val TYPEAHEAD_MEDIA_LIMIT = 8

private const val INITIAL_RADIO_TRACKS = 24

/** An artist's top songs, capped so the release shelves are not buried. */
private const val MAX_ARTIST_SONGS = 20
private const val ARTIST_SONGS_PER_COLUMN = 3

/** The artist photograph's height. */
private val ARTIST_BANNER_HEIGHT = 340.dp

/** The library shelf the account's own playlists arrive on, and the one edits are spliced into. */
private const val PLAYLISTS_SHELF = "Playlists"
private const val STATS_MAX_DELTA_MS = 15_000L
private const val SCROBBLE_THRESHOLD_MS = 180_000L

/** Used for tracking restart of the current song when previous button is pressed. */
private const val BACK_RESTARTS_AFTER_MS = 10_000L

/** How long the supplier waits for the server to echo an AutoPlay queue addition. */
private const val PARTY_AUTOPLAY_ECHO_TIMEOUT_MS = 5_000L

/** The phone gives one empty station response a delayed second chance. */
private const val AUTOPLAY_EMPTY_REFRESH_DELAY_MS = 2_000L

/** Material defaults and shared pages follow the selected desktop appearance. */
internal fun desktopColorScheme() =
    (if (DesktopTheme.isLight) lightColorScheme() else darkColorScheme()).copy(
        primary = DesktopAccent,
        onPrimary = DesktopOnAccent,
        primaryContainer = DesktopAccent.copy(alpha = 0.16f),
        onPrimaryContainer = DesktopForeground,
        background = DesktopBackground,
        onBackground = DesktopForeground,
        surface = DesktopSurface,
        onSurface = DesktopForeground,
        surfaceVariant = DesktopSurfaceRaised,
        onSurfaceVariant = DesktopSecondary,
        outline = DesktopDivider,
        outlineVariant = DesktopDivider,
        surfaceTint = DesktopAccent,
    )

@Composable
internal fun desktopTypography(mode: DesktopFontMode = DesktopFontSettings.mode): Typography =
    desktopSfProTypography(mode)

internal enum class DesktopDestination(val id: String, val label: String) {
    LISTEN_NOW("listen-now", "Home"),
    NEW("new", "New"),
    EXPLORE("explore", "Explore"),
    LIBRARY("library", "Library"),
    SPOTIFY("spotify", "Spotify"),
    SEARCH("search", "Search"),
    RADIO("radio", "Radio"),
    HISTORY("history", "History"),
    DOWNLOADS("downloads", "Downloads"),
    LOCAL_MUSIC("local-music", "Local Music"),
    SETTINGS("settings", "Settings"),
}

internal enum class DesktopRepeatMode {
    OFF,
    ALL,
    ONE,
    ;

    fun next(): DesktopRepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }

    fun label(): String = when (this) {
        OFF -> "Off"
        ALL -> "All"
        ONE -> "One"
    }
}

private data class LocalStartupLibrary(
    val playlists: List<DesktopPlaylist>,
    val downloads: List<Song>,
    val likedIds: Set<String>,
    val dislikedIds: Set<String>,
    val playlistDownloads: kotlinx.coroutines.flow.StateFlow<List<DesktopPlaylistDownload>>,
)

@Composable
internal fun BitChordDesktopApp(
    welcomeLaunch: DesktopWelcomeOnboarding.Launch,
    pipHost: DesktopPipHost,
    playbackService: DesktopPlaybackService,
    startup: DesktopStartup,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val shortcutRootFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { shortcutRootFocusRequester.requestFocus() }
    // Filled once the audio engine exists. Local playback helpers use this single hook so every
    // transport and queue gesture reaches Listen Together without duplicating protocol logic.
    val partySyncHolder = remember(playbackService) { arrayOf<DesktopPartySync?>(playbackService.partySync) }
    val partyState by DesktopListenTogether.state.collectAsState()
    var showFirstLaunchWelcome by remember(welcomeLaunch.markerKey) {
        mutableStateOf(welcomeLaunch.showWelcome)
    }
    var welcomeBusy by remember { mutableStateOf<String?>(null) }
    var welcomeError by remember { mutableStateOf<String?>(null) }
    val persistence = remember { DesktopPersistence() }
    var updater by remember { mutableStateOf<DesktopUpdateService?>(null) }
    LaunchedEffect(showFirstLaunchWelcome) {
        if (!showFirstLaunchWelcome && updater == null) {
            startup.awaitInteractive()
            updater = withContext(Dispatchers.IO) { DesktopUpdateManager.service }
            updater?.startup()
        }
    }
    var sidebarCollapsed by remember { mutableStateOf(persistence.string("sidebar_collapsed", "false") == "true") }
    // Expanded drawer is temporary and must not change the saved desktop preference.
    var sidebarDrawerOpen by remember { mutableStateOf(false) }
    val oldTopPlayerEnabled by DesktopAppearanceSettings.enableOldTopMusicPlayerStyle.collectAsState()
    val useOldExploreCards by DesktopAppearanceSettings.useOldExploreCards.collectAsState()
    var destination by remember { mutableStateOf(DesktopDestination.LISTEN_NOW) }
    val searchSession = remember { DesktopSearchSession<SearchResult>() }
    val query by searchSession.query
    var searchFilter by searchSession.filter
    val searchRows by searchSession.rows
    val searchContinuationToken by searchSession.continuation
    val searchLoadingMore by searchSession.loadingMore
    val searchLoadMoreError by searchSession.loadMoreError
    var searchJob by remember { mutableStateOf<Job?>(null) }
    val fullSearchHaze = remember { HazeState() }
    val menuPortal = remember { DesktopMenuPortalState() }
    // What has been searched before, and what YouTube thinks is being typed.
    val searchHistory by DesktopSearchHistory.recent.collectAsState()
    // Whether anything has been searched for since the field was last emptied: until then the
    // page shows recent searches rather than a result set.
    val searchCommitted by searchSession.committed
    var searchScrollReset by remember { mutableStateOf(0) }
    var searchFocusRequested by remember { mutableStateOf(false) }
    // A typed query alone must never keep its dropdown open after Search loses focus.
    val searchInputFocused by searchSession.inputFocused
    var shortcutEditorFocused by remember { mutableStateOf(false) }
    val shortcutDispatcher = remember { DesktopShortcutDispatcher() }
    val quickSearchState = remember { DesktopQuickSearchState<SearchResult> { quickSearchEntryKey(it) } }
    val quickSearchKeys = remember { DesktopQuickSearchKeys() }
    // Search's own blur preference is still overridden by the global Reduce Blur switch.
    val searchBlurReduced = !DesktopAppearanceSettings.blurEnabled(DesktopBlurArea.SEARCH_PAGE)
    val quickSearchFocusRequester = remember { FocusRequester() }
    var quickSearchRestorePending by remember { mutableStateOf(false) }
    val shortcutWindowInfo = LocalWindowInfo.current
    var shortcutWindowWasFocused by remember { mutableStateOf(shortcutWindowInfo.isWindowFocused) }
    LaunchedEffect(shortcutWindowInfo.isWindowFocused) {
        if (!shortcutWindowInfo.isWindowFocused) {
            shortcutDispatcher.reset()
            quickSearchKeys.reset()
        }
    }
    var searchSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    // Playable rows for the half-typed query, shown under the text completions.
    var searchTypeahead by remember { mutableStateOf<List<SearchResult>>(emptyList()) }
    // False while the query is being set *by* the app.
    var searchTyping by searchSession.typing
    val searchLoading by searchSession.loading
    val searchRequestGeneration by searchSession.generation
    val searchError by searchSession.error
    var topPicks by remember { mutableStateOf<List<TopPick>?>(null) }
    var topPicksLoading by remember { mutableStateOf(false) }
    var showMoodGrid by remember { mutableStateOf(false) }
    var stationJob by remember { mutableStateOf<Job?>(null) }
    var homeState by remember { mutableStateOf<UiState<List<HomeShelf>>>(UiState.Loading) }
    // The home feed is paged: `FEmusic_home` answers with a couple of shelves and a token, and
    // everything else arrives by following it.
    var homeContinuation by remember { mutableStateOf<String?>(null) }
    var homeLoadingMore by remember { mutableStateOf(false) }
    // Recently Played has its own request and its own skeleton at the head of the page, as on the
    // phone; it is only asked for with an account to have played on.
    var homeRecentsLoading by remember { mutableStateOf(false) }
    // A new visit starts at the top. Never retain Home scroll/layout state once Home is left.
    var homeVisit by remember { mutableStateOf(0) }
    val homeListState = remember(homeVisit) { LazyListState() }
    val newListState = rememberLazyListState()
    val exploreListState = rememberLazyListState()
    val moodGenreListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val radioListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()
    val libraryGridState = rememberLazyGridState()
    val spotifyGridState = rememberLazyGridState()
    val moodGridState = rememberLazyGridState()
    /** A Library shelf's "Show all", open as a grid in place of the page. */
    var libraryShowAll by remember { mutableStateOf<HomeShelf?>(null) }
    /** Where the one back button in the top bar goes: every place visited, oldest first. */
    val navHistory = remember { mutableStateListOf<DesktopNavEntry>() }
    val recentPageUsage = remember { mutableStateListOf(DesktopDestination.LISTEN_NOW) }
    /** Set while [goBack] puts a place back, so that move is not itself recorded as a visit. */
    val navRestoring = remember { booleanArrayOf(false) }
    /** Opens a song's menu at the pointer; set by the pages' menu host once it is in place. */
    var pageMenu by remember { mutableStateOf<(Song) -> Unit>({}) }
    val homeSeenTitles = remember { HashSet<String>() }
    var homeGeneration by remember { mutableStateOf(0) }
    var homeIdentity by remember { mutableStateOf<DesktopHomeCache.Identity?>(null) }
    var homeFromCache by remember { mutableStateOf(false) }
    var homeEvicted by remember { mutableStateOf(false) }
    var homeJob by remember { mutableStateOf<Job?>(null) }
    var homeRenderedLogged by remember { mutableStateOf(false) }
    var exploreState by remember { mutableStateOf<UiState<List<MoodGenreSection>>>(UiState.Loading) }
    var newState by remember { mutableStateOf<UiState<List<HomeShelf>>>(UiState.Loading) }
    var radioState by remember { mutableStateOf<UiState<List<KeyedMix>>>(UiState.Loading) }
    var radioLoadedIdentity by remember { mutableStateOf<String?>(null) }
    var radioReloads by remember { mutableStateOf(0) }
    var newReloads by remember { mutableStateOf(0) }
    var selectedMoodGenre by remember { mutableStateOf<MoodGenre?>(null) }
    // Bumped by a retry so the loaders below re-run without the state they are keyed on having to
    // change to something and back again.
    var exploreReloads by remember { mutableStateOf(0) }
    var moodGenreReloads by remember { mutableStateOf(0) }
    var moodGenreShelves by remember { mutableStateOf<UiState<List<HomeShelf>>>(UiState.Loading) }
    // Playback is process-owned: unmounting the entire main Window cannot replace its
    // decoder, queue or current track. These state holders outlive this UI composition.
    var selectedSong by playbackService.selectedSong
    var liveQueue by playbackService.liveQueue
    // The order the queue was in before shuffle rearranged it, so the toggle can be undone.
    var preShuffleOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    // One party AutoPlay top-up at a time; see topUpPartyAutoplay.
    val partyAutoplayLock = remember { Mutex() }
    val queue = liveQueue.songs
    // What was played on this computer. The account's own history replaces it
    // while signed in — see [remoteHistory] — because that is what Android's
    // History screen is and what makes a phone and a desktop agree.
    var history by playbackService.history
    var remoteHistory by remember { mutableStateOf<List<Song>>(emptyList()) }
    var likedIds by remember { mutableStateOf(emptySet<String>()) }
    var libraryLikedIds by remember { mutableStateOf(emptySet<String>()) }
    // In-flight tails belong to the active account/profile and are cancelled on reload or switch.
    var likedSyncJob by remember { mutableStateOf<Job?>(null) }
    var librarySongsJob by remember { mutableStateOf<Job?>(null) }
    var dislikedIds by remember { mutableStateOf(emptySet<String>()) }
    val overlays = remember { DesktopOverlays() }
    var downloads by remember { mutableStateOf(emptyList<Song>()) }
    var playlistDownloadRecords by remember { mutableStateOf(emptyList<DesktopPlaylistDownload>()) }
    var stalePlaylistDownloads by remember { mutableStateOf(setOf<String>()) }
    var localSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var localMusicLoaded by remember { mutableStateOf(false) }
    var localMusicLoading by remember { mutableStateOf(false) }
    var lastScannedLocalRevision by remember { mutableStateOf(-1) }
    var localScanJob by remember { mutableStateOf<Job?>(null) }
    val downloadQueue by DesktopDownloadQueue.active.collectAsState()
    val downloadInProgress = downloadQueue.keys
    val downloadedSongIds = remember(downloads) { downloads.mapTo(HashSet()) { it.videoId } }
    var playlists by remember { mutableStateOf(emptyList<DesktopPlaylist>()) }
    var localLibraryReady by remember { mutableStateOf(false) }
    val localLibrary = remember {
        DesktopStartupTask(scope) {
            val started = System.nanoTime()
            val restored = try {
    withContext(Dispatchers.IO) {
                    val savedDownloads = persistence.downloads()
                    // Migrate the older offline playlist records alongside their existing files.
                    val legacy = persistence.downloadedPlaylists()
                    if (legacy.isNotEmpty()) {
                        DesktopPlaylistDownloads.importLegacy(legacy, savedDownloads)
                        persistence.saveDownloadedPlaylists(emptyList())
                    }
                    LocalStartupLibrary(
                        persistence.playlists(), savedDownloads, persistence.likedIds(),
                        persistence.dislikedIds(), DesktopPlaylistDownloads.records,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                DesktopTrackLog.log("local library restoration failed: ${failure.javaClass.simpleName}")
                return@DesktopStartupTask null
            }
            playlists = restored.playlists
            downloads = restored.downloads
            likedIds = restored.likedIds
            dislikedIds = restored.dislikedIds
            playlistDownloadRecords = restored.playlistDownloads.value
            localLibraryReady = true
            DesktopStartupDiagnostics.record(
                DesktopStartupDiagnostics.Milestone.LOCAL_LIBRARY_RESTORED,
                "Playlists: ${playlists.size}, downloads: ${downloads.size}",
                durationNanos = System.nanoTime() - started,
            )
            restored.playlistDownloads
        }
    }
    LaunchedEffect(localLibrary) {
        startup.awaitInteractive()
        playbackService.awaitRestored()
        localLibrary.await()?.collect { playlistDownloadRecords = it }
    }

    fun deferUntilLibraryRestored(action: () -> Unit): Boolean {
        if (localLibraryReady) return false
        scope.launch {
            if (localLibrary.await() != null) action()
            else DesktopPlayerHost.showMessage("Could not restore the local library")
        }
        return true
    }

    var statsRevision by remember { mutableStateOf(0L) }
    var replayPeriod by remember { mutableStateOf(DesktopReplayPeriod.ALL_TIME) }
    var replaySummary by remember { mutableStateOf(DesktopReplaySummary()) }
    var statsCountedSongs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var playlistTarget by remember { mutableStateOf<Song?>(null) }
    var playlistBatchTarget by remember { mutableStateOf<List<Song>>(emptyList()) }
    var pendingPlaylistAdd by remember { mutableStateOf<DesktopPendingPlaylistAdd?>(null) }
    var pendingPlaylistLookupFailure by remember { mutableStateOf<DesktopPendingPlaylistLookupFailure?>(null) }
    var pendingPlaylistJsonImport by remember { mutableStateOf<DesktopPlaylistExport.ImportedPlaylist?>(null) }
    var playlistJsonImportBusy by remember { mutableStateOf(false) }
    var playlistJsonImportProgress by remember { mutableStateOf<String?>(null) }
    var playlistJsonImportError by remember { mutableStateOf<String?>(null) }
    var selectionContextMenuOpen by remember { mutableStateOf(false) }
    // One busy flag and one message for every playlist edit: only one of them can be in flight,
    // because each is driven by a dialog that is modal.
    var playlistBusy by remember { mutableStateOf(false) }
    var playlistError by remember { mutableStateOf<String?>(null) }
    // The album and artist pages the playing track belongs to, looked up while
    // the player is open. Whatever started a track knew its title and artwork
    // but rarely its ids — a home-feed tile carries neither — so without this
    // the credit under the title is not a link at all. Android does the same
    // thing, and for the same reason; see its `links` in MainActivity.
    var trackLinks by remember { mutableStateOf<Song?>(null) }
    // Settings is a modal over whatever page is open, the way Music puts its own preferences in a
    // sheet rather than a navigation destination.
    var autoplay by remember { mutableStateOf(persistence.boolean("autoplay", true)) }
    var dontRepeatSuggestions by remember {
        mutableStateOf(persistence.boolean(KEY_DONT_REPEAT_SUGGESTIONS, false))
    }
    /** Everything AutoPlay has played or offered this run — see [KEY_DONT_REPEAT_SUGGESTIONS]. */
    val sessionSongHistory = remember { mutableListOf<Song>() }
    var filterNonMusicAudio by remember {
        mutableStateOf(persistence.boolean(DesktopLocalMusic.KEY_FILTER_NON_MUSIC_AUDIO, false))
    }
    var localMusicRevision by remember { mutableStateOf(0) }
    // The track the queued station was built around, so a top-up is asked for once per song rather
    // than once per recomposition.
    var autoplaySeed by remember { mutableStateOf<String?>(null) }
    var autoplayJob by remember { mutableStateOf<Job?>(null) }
    var automix by remember { mutableStateOf(persistence.boolean("automix", false)) }
    var automixArtwork by remember { mutableStateOf(persistence.boolean("automix_artwork", false)) }
    var automixMiniArtwork by remember { mutableStateOf(persistence.boolean("automix_mini_artwork", false)) }
    var automixPerformance by remember {
        mutableStateOf(
            runCatching { AutomixPerformanceMode.valueOf(persistence.string("automix_performance", "BALANCED")) }
                .getOrDefault(AutomixPerformanceMode.BALANCED),
        )
    }
    var automixDuration by remember {
        mutableStateOf(DesktopAutomixDuration.fromStored(persistence.string("automix_duration", "ADAPTIVE")))
    }
    var shuffle by remember { mutableStateOf(persistence.boolean("shuffle", false)) }
    var repeatMode by remember {
        mutableStateOf(
            runCatching { DesktopRepeatMode.valueOf(persistence.string("repeat_mode", "OFF")) }
                .getOrDefault(DesktopRepeatMode.OFF),
        )
    }
    var playbackSpeed by remember { mutableStateOf(persistence.string("playback_speed", "1.0").toFloatOrNull() ?: 1.0f) }
    var volume by remember { mutableStateOf(persistence.string("volume", "1.0").toFloatOrNull()?.coerceIn(0.0f, 1.0f) ?: 1.0f) }
    var crossfadeSeconds by remember { mutableStateOf(persistence.string("crossfade_seconds", "0").toIntOrNull()?.coerceIn(0, 12) ?: 0) }
    var downloadQuality by remember { mutableStateOf(persistence.string("download_quality", "LOSSLESS")) }
    var trayIconEnabled by remember { mutableStateOf(persistence.boolean("tray_icon", true)) }
    var closeToTray by remember { mutableStateOf(persistence.boolean("close_to_tray", true)) }
    // The three the FFmpeg engine unlocked: none of them could exist while JavaFX owned the decode,
    // because none of them can be done without the samples themselves.
    var spatialAudio by remember { mutableStateOf(persistence.boolean("spatial_audio", false)) }
    var dolbyAtmos by remember { mutableStateOf(persistence.boolean("dolby_atmos", true)) }
    var skipSilence by remember { mutableStateOf(persistence.boolean("skip_silence", false)) }
    var outputPrecision by remember { mutableStateOf(persistence.string("output_precision", "PCM_16")) }
    var animatedCanvas by remember { mutableStateOf(persistence.boolean("animated_canvas", true)) }
    var spotifyCanvasCookie by remember { mutableStateOf(DesktopSpotifyToken.cookie()) }
    var spotifyPlaylists by remember { mutableStateOf<List<SpotifyPlaylist>>(emptyList()) }
    var spotifyLoading by remember { mutableStateOf(false) }
    var spotifyError by remember { mutableStateOf<String?>(null) }
    var spotifyReloads by remember { mutableStateOf(0) }
    var spotifyLoadedCookie by remember { mutableStateOf<String?>(null) }
    var spotifyPlaybackResolving by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBestPart by remember { mutableStateOf(persistence.boolean("show_best_part", true)) }
    val bestPartLookup = remember { DesktopBestPart() }
    var showNerdStats by remember { mutableStateOf(persistence.boolean("show_nerd_stats", false)) }
    LaunchedEffect(destination, spotifyCanvasCookie, spotifyReloads) {
        if (destination != DesktopDestination.SPOTIFY) return@LaunchedEffect
        val requestedCookie = spotifyCanvasCookie
        if (requestedCookie.isBlank()) {
            spotifyPlaylists = emptyList()
            spotifyLoadedCookie = null
            spotifyError = null
            spotifyLoading = false
            return@LaunchedEffect
        }
        if (spotifyLoadedCookie != requestedCookie) spotifyPlaylists = emptyList()
        spotifyLoading = true
        spotifyError = null
        spotifyResult { SpotifyLibrary.playlists() }.fold(
            onSuccess = { loaded ->
                if (destination == DesktopDestination.SPOTIFY && spotifyCanvasCookie == requestedCookie) {
                    spotifyPlaylists = loaded
                    spotifyLoadedCookie = requestedCookie
                }
            },
            onFailure = { failure ->
                if (destination == DesktopDestination.SPOTIFY && spotifyCanvasCookie == requestedCookie) {
                    spotifyError = failure.message ?: "Could not load Spotify library"
                }
            },
        )
        if (destination == DesktopDestination.SPOTIFY && spotifyCanvasCookie == requestedCookie) {
            spotifyLoading = false
        }
    }
    var syncedLyrics by remember {
        mutableStateOf(persistence.boolean(DesktopLyricsClient.KEY_SYNCED_LYRICS, true))
    }
    var lyricsBlur by remember {
        mutableStateOf(persistence.boolean(DesktopLyricsClient.KEY_LYRICS_BLUR, true))
    }
    var prioritizeSyllables by remember {
        mutableStateOf(persistence.boolean(DesktopLyricsClient.KEY_PRIORITIZE_SYLLABLES, false))
    }
    var lyricsOrder by remember { mutableStateOf(persistence.lyricsSourceOrder()) }
    var lyricsOn by remember { mutableStateOf(persistence.lyricsEnabledSources()) }
    val videoBetaEnabled by DesktopVideoBeta.enabled.collectAsState()
    val squareVideos = DesktopContentPreferences.squareVideos
    SideEffect { com.music.bitchord.ui.components.VideoThumbnails.square = squareVideos }
    var fullBleedArtwork by remember { mutableStateOf(persistence.boolean("full_bleed_artwork", false)) }
    var accounts by remember { mutableStateOf(DesktopAccounts.accounts()) }
    var activeAccountId by remember { mutableStateOf(DesktopAccounts.activeAccountId()) }
    var activeProfileId by remember { mutableStateOf(DesktopAccounts.activeProfileId()) }
    fun selectedHomeIdentity(): DesktopHomeCache.Identity {
        val account = accounts.firstOrNull { it.accountId == activeAccountId } ?: accounts.firstOrNull()
        val profile = account?.let { desktopYouTubeProfileForSelection(it, activeProfileId) }
        return DesktopHomeCache.Identity(account?.accountId, profile?.profileId)
    }
    val selectedHomeIdentity = selectedHomeIdentity()
    val replayHolder = accounts.firstOrNull { it.accountId == selectedHomeIdentity.accountId }?.name.orEmpty()
    var loadedAccountId by remember { mutableStateOf<String?>(null) }
    var loadedProfileId by remember { mutableStateOf<String?>(null) }
    var signInBusy by remember { mutableStateOf<String?>(null) }
    var signInError by remember { mutableStateOf<String?>(null) }
    var browserSignInJob by remember { mutableStateOf<Job?>(null) }
    val interactiveSignInBrowser = remember { DesktopBrowserSignIn.preferred() }
    val activeAccount = accounts.firstOrNull { it.accountId == activeAccountId } ?: accounts.firstOrNull()
    val playlistPins by DesktopAppUiHost.playlistPins.collectAsState()
    val playlistOrganization by DesktopPlaylistOrganizationState.value.collectAsState()
    LaunchedEffect(activeAccount?.accountId) {
        DesktopAppUiHost.setActiveAccountId(activeAccount?.accountId)
    }
    // The account's own library, fetched once a session is in force.
    var libraryState by remember { mutableStateOf<UiState<LibraryPage>>(UiState.Loading) }
    // Whether YouTube is actually accepting the session, which is not the same as having an account
    // saved.
    var youtubeSignedIn by remember { mutableStateOf(false) }
    // Set by an edit that the library feed has not caught up with yet.
    var libraryStale by remember { mutableStateOf(false) }
    // Bumped when the session changes underneath, so the loader below re-runs without anything it
    // is keyed on having to change to something and back.
    var sessionRevision by remember { mutableStateOf(0) }
    // Read off the library rather than fetched again: the Playlists shelf is the same feed the
    // picker wants, minus the entries no edit can be aimed at.
    val accountPlaylists = remember(libraryState) {
        (libraryState as? UiState.Success)?.data?.shelves
            ?.firstOrNull { it.title == PLAYLISTS_SHELF }
            ?.items
            ?.let(DesktopSearchClient::userPlaylists)
            .orEmpty()
    }
    // The picker displays cached playlist metadata only. Account membership is fetched after
    // the listener chooses one destination, never by enumerating every account playlist.
    // The original BitChord Radio tab loads the signed-in listener's "Mixed for you"
    // feed. Do not reuse another profile's personal mixes after an account switch.
    LaunchedEffect(destination, youtubeSignedIn, activeAccountId, activeProfileId, sessionRevision, radioReloads) {
        if (destination != DesktopDestination.RADIO) return@LaunchedEffect
        if (!youtubeSignedIn) {
            radioLoadedIdentity = null
            radioState = UiState.Loading
            return@LaunchedEffect
        }
        val identity = "$activeAccountId/$activeProfileId/$sessionRevision/$radioReloads"
        if (radioLoadedIdentity == identity) return@LaunchedEffect
        radioLoadedIdentity = identity
        radioState = UiState.Loading
        DesktopSearchClient.mixedForYouKeyed().fold(
            onSuccess = { radioState = UiState.Success(it) },
            onFailure = { radioState = UiState.Error(it.message ?: "Couldn't load your mixes") },
        )
    }

    // The add-to-playlist dialog intentionally keeps only playlists owned by the account. The
    // sidebar is a library browser instead, so it shows the complete paged shelf: owned, saved,
    // and YouTube's built-in playlists such as Liked Music.
    val sidebarAccountPlaylists = remember(libraryState) {
        (libraryState as? UiState.Success)?.data?.shelves
            ?.firstOrNull { it.title == PLAYLISTS_SHELF }
            ?.items
            ?.filter { it.browseId != null }
            .orEmpty()
    }

    fun reloadLibrary() {
        librarySongsJob?.cancel()
        likedSyncJob?.cancel()
        libraryLikedIds = emptySet()
        libraryState = UiState.Loading
        sessionRevision++
    }

    fun libraryIdentityIsCurrent(accountId: String?, profileId: String?, revision: Int): Boolean =
        activeAccountId == accountId &&
            activeProfileId == profileId &&
            sessionRevision == revision &&
            DesktopAccounts.activeAccountId() == accountId &&
            DesktopAccounts.activeProfileId() == profileId

    /**
     * Follows Library Songs without blocking the first library paint. Every
     * page is published into the current LibraryPage, and a failed continuation
     * remains retryable without throwing away the rows already displayed.
     */
    fun startLibrarySongsPagination(accountId: String?, profileId: String?, revision: Int) {
        librarySongsJob?.cancel()
        val initial = (libraryState as? UiState.Success)?.data ?: return
        var token: String? = initial.librarySongsContinuation ?: return
        val likedJob = likedSyncJob
        librarySongsJob = scope.launch {
            likedJob?.join()
            if (!libraryIdentityIsCurrent(accountId, profileId, revision)) return@launch

            var current = (libraryState as? UiState.Success)?.data ?: return@launch
            val firstPageLiked = current.likedSongs.mapTo(HashSet(), Song::videoId)
            val excludedIds = libraryLikedIds + firstPageLiked
            val cleaned = mergeLibrarySongPages(current.librarySongs, emptyList(), excludedIds)
            current = current.copy(
                librarySongs = cleaned,
                librarySongsLoading = true,
                librarySongsError = null,
            )
            libraryState = UiState.Success(current)

            val seenTokens = HashSet<String>()
            while (token != null) {
                if (!libraryIdentityIsCurrent(accountId, profileId, revision)) return@launch
                val requestedToken = token ?: break
                if (!seenTokens.add(requestedToken)) {
                    current = (libraryState as? UiState.Success)?.data ?: return@launch
                    libraryState = UiState.Success(
                        current.copy(
                            librarySongsLoading = false,
                            librarySongsError = "Library Songs continuation repeated; retry the library load.",
                        ),
                    )
                    return@launch
                }

                val result = DesktopSearchClient.moreCollectionSongs(requestedToken)
                if (!libraryIdentityIsCurrent(accountId, profileId, revision)) return@launch
                if (result.isFailure) {
                    current = (libraryState as? UiState.Success)?.data ?: return@launch
                    libraryState = UiState.Success(
                        current.copy(
                            librarySongsLoading = false,
                            librarySongsError = result.exceptionOrNull()?.message
                                ?: "Could not load more library songs.",
                        ),
                    )
                    return@launch
                }

                val (added, nextToken) = result.getOrThrow()
                current = (libraryState as? UiState.Success)?.data ?: return@launch
                val latestFirstPageLiked = current.likedSongs.mapTo(HashSet(), Song::videoId)
                val latestExcludedIds = libraryLikedIds + latestFirstPageLiked
                val merged = mergeLibrarySongPages(current.librarySongs, added, latestExcludedIds)
                token = nextToken
                current = current.copy(
                    librarySongs = merged,
                    librarySongsContinuation = token,
                    librarySongsLoading = token != null,
                    librarySongsError = null,
                )
                libraryState = UiState.Success(current)
            }
        }
    }

    fun retryLibrarySongs() {
        val current = (libraryState as? UiState.Success)?.data ?: return
        if (current.librarySongsLoading || current.librarySongsContinuation == null) return
        startLibrarySongsPagination(activeAccountId, activeProfileId, sessionRevision)
    }

    /** Edits the Playlists shelf in place, without re-fetching it. */
    fun editPlaylistShelf(edit: (List<ShelfItem>) -> List<ShelfItem>) {
        val page = (libraryState as? UiState.Success)?.data ?: return
        val index = page.shelves.indexOfFirst { it.title == PLAYLISTS_SHELF }
        val shelves = if (index >= 0) {
            page.shelves.toMutableList().apply {
                this[index] = this[index].copy(items = edit(this[index].items))
            }
        } else {
            // A fresh account has no Playlists shelf at all, and it is exactly the account most
            // likely to be making its first one.
            val items = edit(emptyList())
            if (items.isEmpty()) return
            listOf(HomeShelf(PLAYLISTS_SHELF, items)) + page.shelves
        }
        libraryState = UiState.Success(page.copy(shelves = shelves.toList()))
    }

    // A single restore is shared by Home, the sidebar, and actions that arrive immediately.
    val restoreAccount = remember {
        DesktopStartupTask(scope) {
            val started = System.nanoTime()
            try {
                withContext(Dispatchers.IO) { DesktopAccounts.activate() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                DesktopTrackLog.log("account restoration failed: ${failure.javaClass.simpleName}")
            }
            youtubeSignedIn = DesktopYouTubeAuth.isSignedIn
            DesktopStartupDiagnostics.record(
                DesktopStartupDiagnostics.Milestone.ACCOUNT_RESTORED,
                durationNanos = System.nanoTime() - started,
            )
        }
    }
    LaunchedEffect(restoreAccount) {
        startup.awaitInteractive()
        restoreAccount.start()
    }
    var audioQuality by remember { mutableStateOf(persistence.audioQuality()) }
    var sourceConfigs by remember { mutableStateOf(persistence.sourceConfigs()) }
    LaunchedEffect(Unit) {
        startup.awaitInteractive()
        playbackService.awaitRestored()
        restoreAccount.await()
        if (sourceConfigs.any { it.enabled && it.kind == DesktopSourceKind.YOUTUBE }) {
            withContext(Dispatchers.IO) {
                runCatching { DesktopYouTubePlayback.configure() }
                    .onFailure { DesktopTrackLog.log("YouTube playback preparation failed: ${it.javaClass.simpleName}") }
            }
        }
    }
    var sourceStatus by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val youtubeSourceEnabled = sourceConfigs.any {
        it.kind == DesktopSourceKind.YOUTUBE && it.enabled
    }
    val sleepTimerMinutes by DesktopSleepTimer.minutes.collectAsState()
    val sleepAfterTrack by DesktopSleepTimer.afterTrack.collectAsState()
    var sleepTimerTick by remember { mutableStateOf(0L) }
    LaunchedEffect(sleepTimerMinutes) {
        while (sleepTimerMinutes != null && currentCoroutineContext().isActive) {
            delay(1_000L)
            sleepTimerTick++
        }
    }
    val sleepRemainingMs = remember(sleepTimerMinutes, sleepTimerTick) {
        DesktopSleepTimer.remainingMs()
    }
    var openedCollection by remember { mutableStateOf<DesktopCollection?>(null) }
    var openedPlaylistFolderId by remember { mutableStateOf<String?>(null) }
    var folderEditorOpen by remember { mutableStateOf(false) }
    var folderEditorTarget by remember { mutableStateOf<DesktopPlaylistFolder?>(null) }
    var folderDeleteTarget by remember { mutableStateOf<DesktopPlaylistFolder?>(null) }
    var playlistServerSortModes by remember { mutableStateOf<Map<String, PlaylistVideoOrder>>(emptyMap()) }
    var playlistSortAppliedInSession by remember { mutableStateOf<Set<String>>(emptySet()) }
    // Cache exact counts by remote playlist identity; null means YouTube answered without a count.
    var remotePlaylistTrackCounts by remember {
        mutableStateOf<Map<DesktopPlaylistOrganizationIdentity.Remote, Int?>>(emptyMap())
    }
    LaunchedEffect(activeAccountId, activeProfileId) {
        // The sort mode belongs to the live YouTube playlist session, not a cached assumption
        // that can survive switching Google accounts or brand profiles.
        playlistServerSortModes = emptyMap()
        playlistSortAppliedInSession = emptySet()
    }
    var collectionLoadingMore by remember { mutableStateOf(false) }
    var collectionError by remember { mutableStateOf<String?>(null) }
    var collectionReloads by remember { mutableStateOf(0) }
    var playlistSortRevision by remember { mutableStateOf(0) }
    var openedBrowse by remember { mutableStateOf<DesktopBrowseTarget?>(null) }
    // Shelves without a server-side See All route still open their loaded items in a browse page.
    var openedLocalShelf by remember { mutableStateOf<HomeShelf?>(null) }
    var browseState by remember { mutableStateOf<UiState<List<HomeShelf>>>(UiState.Loading) }
    var browseReloads by remember { mutableStateOf(0) }
    // The artist page is its own destination rather than a collection with a different header.
    var openedArtist by remember { mutableStateOf<DesktopArtistTarget?>(null) }
    var artistState by remember { mutableStateOf<UiState<ArtistPage>>(UiState.Loading) }
    var artistReloads by remember { mutableStateOf(0) }
    // Identifies which artist the retained result belongs to. Returning from an album to the
    // same artist must not throw away a successful response and show a redundant loading page.
    var artistPageBrowseId by remember { mutableStateOf<String?>(null) }

    fun canonicalSong(song: Song): Song {
        val needsArtist = song.artist.isUnknownArtist()
        val needsArtwork = song.thumbnailUrl.isNullOrBlank()
        if (!needsArtist && !needsArtwork) return song

        val homeSong = (homeState as? UiState.Success)?.data.orEmpty()
            .takeIf { homeIdentity == selectedHomeIdentity() }.orEmpty()
            .asSequence()
            .flatMap { it.items.asSequence() }
            .firstOrNull { it.videoId == song.videoId }
            ?.toSong() ?: return song
        return song.copy(
            artist = if (needsArtist) homeSong.artist else song.artist,
            durationText = song.durationText ?: homeSong.durationText,
            thumbnailUrl = if (needsArtwork) homeSong.thumbnailUrl else song.thumbnailUrl,
        )
    }

    lateinit var startSong: (Song, Boolean) -> Unit
    lateinit var playbackEngine: DesktopPlaybackEngine

    fun saveQueue() {
        // A party queue is temporary. The phone keeps the listener's own queue aside and so does
        // desktop; never let a shared running order overwrite the queue restored after leaving or
        // after a process restart.
        if (DesktopListenTogether.state.value.inParty) return
        persistence.saveQueue(liveQueue.songs, liveQueue.index)
    }

    /** Opens whatever the queue is currently pointing at. */
    fun playCurrent(startPlaying: Boolean = true) {
        val requestedAt = System.nanoTime()
        val song = liveQueue.current ?: return
        selectedSong = song
        history = (listOf(song) + history.filterNot { it.videoId == song.videoId }).take(50)
        if (PhoneConnectController.remote.value.active) {
            val playable = liveQueue.songs.filter { it.localPath == null && it.localUri == null }
            val idx = playable.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
            if (playable.isNotEmpty()) {
                PhoneConnectController.loadQueue(
                    tracks = playable.map { it.toConnectTrack() },
                    index = idx,
                    positionMs = 0L,
                    play = startPlaying,
                )
            }
            saveQueue()
            persistence.saveHistory(history)
            return
        }
        playbackEngine.load(song, startPlaying, requestedAtNanos = requestedAt)
        saveQueue()
        persistence.saveHistory(history)
        partySyncHolder[0]?.onLocalIntent(song.videoId)
        scope.launch { DesktopScrobbling.updateNowPlaying(song) }
    }

    fun partyTrackChangeBlocked(): Boolean {
        if (!DesktopListenTogether.state.value.controlsLocked) return false
        DesktopPlayerHost.showMessage("Only the party host can change playback")
        return true
    }

    /**
     * The phone's party queue for a track picked here: that track, then what the party's members
     * queued by hand. Never the album around it, and never the last track's AutoPlay — the party
     * shares one running order, and the phone builds it exactly this way.
     */
    fun partyPlaybackQueue(tapped: Song): List<Song> {
        val party = DesktopListenTogether.state.value
        val upcoming = partyUpcomingAfter(party.queue, party.playback, party.playback.track?.videoId)
        return QueueTimeline.buildPartyPlaybackQueue(
            tapped,
            tapped.queueSource(),
            DesktopQueue.adopt(liveQueue.upcoming, upcoming.map { it.toDesktopSong() }),
        )
    }

    /** A song played on its own — from a search row, a shelf card, history. */
    fun playSong(song: Song, startPlaying: Boolean = true, source: DesktopQueueSource? = null) {
        if (playbackService.deferUntilRestored { playSong(song, startPlaying, source) }) return
        if (partyTrackChangeBlocked()) return
        val tapped = canonicalSong(song).withSource(source)
        val songs = if (DesktopListenTogether.state.value.inParty) {
            partyPlaybackQueue(tapped)
        } else {
            // The phone's one-off queue: the song, then whatever the listener had queued by hand.
            QueueTimeline.buildOneOffQueue(liveQueue.songs, liveQueue.index, tapped, tapped.queueSource())
        }
        liveQueue = DesktopQueue(songs, index = 0)
        preShuffleOrder = emptyList()
        playCurrent(startPlaying)
    }

    /** Takes a captured cookie all the way to a saved account. */
    suspend fun signIn(cookie: String, label: String, sourceProfile: String? = null) {
        signInError = null
        signInBusy = label
        try {
            restoreAccount.await()
            val scope = withContext(Dispatchers.IO) { DesktopYouTubeSession.adoptSessionScope(cookie) }
            if (scope == null) {
                signInError = "$label is not signed in to YouTube Music."
                return
            }
            DesktopYouTubeAuth.adopt(scope)
            // Asked with the session in force, so they describe the account that was just captured
            // rather than nobody in particular.
            val details = DesktopSearchClient.accountMenu().getOrNull()?.let(DesktopAccountParser::account)
            val channels = DesktopSearchClient.accountsList().getOrNull()
                ?.let(DesktopAccountParser::channels)
                .orEmpty()
            // Off the UI thread: saving reaches the platform keyring over D-Bus, and a blocking
            // call to another process is not something to do on the thread that is drawing.
            withContext(Dispatchers.IO) { DesktopAccounts.save(cookie, scope, details, channels, sourceProfile) }
            accounts = withContext(Dispatchers.IO) { DesktopAccounts.accounts() }
            activeAccountId = DesktopAccounts.activeAccountId()
            activeProfileId = DesktopAccounts.activeProfileId()
            overlays.signIn = false
            overlays.accounts = false
            // Refresh the library whenever the welcome flow signs in, just like Settings.
            sessionRevision++
        } finally {
            signInBusy = null
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0, source: DesktopQueueSource? = null) {
        if (playbackService.deferUntilRestored { playSongs(songs, startIndex, source) }) return
        if (songs.isEmpty()) return
        val requestedIndex = startIndex.coerceIn(songs.indices)
        val selected = songs[requestedIndex]
        if (selected.videoId.startsWith(SPOTIFY_PENDING_PREFIX) ||
            selected.videoId.startsWith(SPOTIFY_MISSING_PREFIX)
        ) {
            DesktopPlayerHost.showMessage("This Spotify track could not be matched to a playable song.")
            return
        }
        if (partyTrackChangeBlocked()) return
        val selection = selectPlayableSongs(songs, requestedIndex) { song ->
            !song.videoId.startsWith(SPOTIFY_PENDING_PREFIX) &&
                !song.videoId.startsWith(SPOTIFY_MISSING_PREFIX)
        } ?: return
        val playable = selection.songs.map(::canonicalSong).map { it.withSource(source) }
        val at = selection.selectedIndex
        if (DesktopListenTogether.state.value.inParty) {
            liveQueue = DesktopQueue(partyPlaybackQueue(playable[at]), index = 0)
            preShuffleOrder = emptyList()
            playCurrent()
            return
        }
        // The phone's context queue: the album up to the pick, the pick, what the listener had
        // queued by hand, then the rest of the album.
        val built = QueueTimeline.buildContextQueue(
            currentTimeline = liveQueue.songs,
            currentIndex = liveQueue.index,
            newContextSongs = playable,
            selectedIndex = at,
            contextSource = playable[at].queueSource(),
        )
        liveQueue = if (shuffle) {
            DesktopQueue.shuffledStartingAt(built.timeline, built.startIndex)
        } else {
            // Keep the complete queue so Previous can navigate to the tracks before the selected one.
            DesktopQueue.startingAt(built.timeline, built.startIndex)
        }
        preShuffleOrder = if (shuffle) built.timeline.map(DesktopQueue::orderKey) else emptyList()
        playCurrent()
    }

    /**
     * Spotify rows start as metadata placeholders; they must NEVER reach the YouTube Music
     * playback engine as Spotify ids. Background matching fills in the playlist progressively,
     * but a listener can also tap a pending or unmatched row and resolve it immediately.
     */
    fun playSpotifyOrYoutubeSongs(
        songs: List<Song>,
        startIndex: Int = 0,
        source: DesktopQueueSource? = null,
    ) {
        val selected = songs.getOrNull(startIndex) ?: return
        val spotify = selected.unresolvedSpotifyTrack()
        if (spotify == null) {
            playSongs(songs, startIndex, source)
            return
        }
        if (partyTrackChangeBlocked()) return
        if (selected.videoId in spotifyPlaybackResolving) {
            DesktopPlayerHost.showMessage("Searching YouTube Music for this track…")
            return
        }
        spotifyPlaybackResolving = spotifyPlaybackResolving + selected.videoId
        val playlistIdAtTap = openedCollection?.browseId
        DesktopPlayerHost.showMessage("Finding ${spotify.title} on YouTube Music…")
        scope.launch {
            try {
                val match = SpotifyImporter.matchTrack(spotify)
                if (playlistIdAtTap != null && openedCollection?.browseId != playlistIdAtTap) {
                    return@launch
                }
                if (match == null) {
                    DesktopPlayerHost.showMessage("Could not find ${spotify.title} on YouTube Music")
                    val current = openedCollection
                    if (current != null && current.browseId == playlistIdAtTap) {
                        val remaining = current.songs.toMutableList()
                        val position = remaining.indexOfFirst { it.videoId == selected.videoId }
                        if (position >= 0) {
                            remaining[position] = selected.copy(videoId = SPOTIFY_MISSING_PREFIX + spotify.id)
                            openedCollection = current.copy(songs = remaining)
                        }
                    }
                    return@launch
                }

                val playable = match.copy(thumbnailUrl = match.thumbnailUrl ?: spotify.imageUrl)
                val updatedQueue = songs.toMutableList().also { it[startIndex] = playable }
                val current = openedCollection
                if (current != null && current.browseId == playlistIdAtTap && playlistIdAtTap?.startsWith(SPOTIFY_PAGE_PREFIX) == true) {
                    val currentRows = current.songs.toMutableList()
                    val currentIndex = currentRows.indexOfFirst { it.videoId == selected.videoId ||
                        it.videoId == SPOTIFY_PENDING_PREFIX + spotify.id ||
                        it.videoId == SPOTIFY_MISSING_PREFIX + spotify.id
                    }
                    if (currentIndex >= 0) {
                        currentRows[currentIndex] = playable
                        openedCollection = current.copy(songs = currentRows)
                    }
                }
                // Use BitChord's existing playback engine and context queue, not Spotify's URL.
                playSongs(updatedQueue, startIndex, source)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                DesktopTrackLog.log("spotify: YouTube Music lookup failed: ${failure.javaClass.simpleName}")
                DesktopPlayerHost.showMessage("Could not play this Spotify track via YouTube Music")
            } finally {
                spotifyPlaybackResolving = spotifyPlaybackResolving - selected.videoId
            }
        }
    }

    /** Moves within the queue, dropping whatever a forward jump passed over. */
    fun playQueueIndex(target: Int) {
        if (playbackService.deferUntilRestored { playQueueIndex(target) }) return
        if (target !in liveQueue.songs.indices) return
        if (partyTrackChangeBlocked()) return
        liveQueue = liveQueue.jumpTo(target)
        playCurrent()
    }

    fun cycleSleepTimer() {
        when {
            sleepAfterTrack -> DesktopSleepTimer.cancel()
            sleepTimerMinutes == null -> DesktopSleepTimer.start(DesktopSleepTimer.presets.first())
            sleepTimerMinutes == DesktopSleepTimer.presets.last() -> DesktopSleepTimer.startAfterTrack()
            else -> {
                val current = DesktopSleepTimer.presets.indexOf(sleepTimerMinutes)
                DesktopSleepTimer.start(DesktopSleepTimer.presets.getOrElse(current + 1) { DesktopSleepTimer.presets.last() })
            }
        }
    }
    startSong = ::playSong

    /** Applies a rating locally and carries it to the account. */
    fun rate(song: Song, status: LikeStatus) {
        if (deferUntilLibraryRestored { rate(song, status) }) return
        likedIds = if (status == LikeStatus.LIKE) likedIds + song.videoId else likedIds - song.videoId
        dislikedIds = if (status == LikeStatus.DISLIKE) {
            dislikedIds + song.videoId
        } else {
            dislikedIds - song.videoId
        }
        persistence.saveLikedIds(likedIds)
        persistence.saveDislikedIds(dislikedIds)
        scope.launch {
            DesktopSearchClient.rate(song.videoId, status)
                .onFailure { DesktopTrackLog.log("youtube: rating ${song.videoId} failed: ${it.message}") }
        }
    }

    fun toggleLike(song: Song) =
        rate(song, if (song.videoId in likedIds) LikeStatus.INDIFFERENT else LikeStatus.LIKE)

    fun toggleDislike(song: Song) =
        rate(song, if (song.videoId in dislikedIds) LikeStatus.INDIFFERENT else LikeStatus.DISLIKE)

    /** The origin the live queue is carrying, for anything appended to it. */
    fun currentQueueSource(): DesktopQueueSource? = liveQueue.current?.playbackSource?.let {
        DesktopQueueSource(
            it,
            liveQueue.current?.playbackSourceType ?: PlaybackSourceType.QUEUE,
            liveQueue.current?.playbackSourceId,
        )
    }

    /**
     * Queues a track by hand, into the listener's own section — "Play next" at its head, "Add to
     * queue" at its end, above the album and AutoPlay either way. In a party, held to the same
     * twenty-five upcoming songs the phone and the server allow.
     */
    fun enqueue(song: Song, next: Boolean) {
        if (playbackService.deferUntilRestored { enqueue(song, next) }) return
        val party = DesktopListenTogether.state.value
        if (party.controlsLocked) return
        if (party.inParty && liveQueue.upcoming.size >= DesktopPartySync.MAX_PARTY_UPCOMING_QUEUE) {
            DesktopPlayerHost.showMessage(
                "Queue is full (maximum ${DesktopPartySync.MAX_PARTY_UPCOMING_QUEUE} songs in party)",
            )
            return
        }
        val queued = canonicalSong(song).copy(radioName = liveQueue.current?.radioName)
            .withSource(currentQueueSource())
        liveQueue = liveQueue.enqueue(queued, playNext = next)
        saveQueue()
        partySyncHolder[0]?.onLocalIntent()
    }

    /** Slots a track in right after the one playing. */
    fun playNext(song: Song) = enqueue(song, next = true)

    /** Puts a track at the end of what the listener queued — not the end of the queue. */
    fun addToQueue(song: Song) = enqueue(song, next = false)

    /**
     * Playlist menu queue actions must not persist the full list once per track.
     * Preserve ordering and publish one party intent for the entire operation.
     */
    fun enqueueSongs(tracks: List<Song>, next: Boolean) {
        if (playbackService.deferUntilRestored { enqueueSongs(tracks, next) }) return
        val party = DesktopListenTogether.state.value
        if (party.controlsLocked) return
        val playable = tracks.filter { it.unresolvedSpotifyTrack() == null }
        if (playable.isEmpty()) return
        if (party.inParty &&
            liveQueue.upcoming.size + playable.size > DesktopPartySync.MAX_PARTY_UPCOMING_QUEUE
        ) {
            DesktopPlayerHost.showMessage(
                "Queue is full (maximum ${DesktopPartySync.MAX_PARTY_UPCOMING_QUEUE} songs in party)",
            )
            return
        }
        val source = currentQueueSource()
        val radio = liveQueue.current?.radioName
        val normalized = playable.map { canonicalSong(it).copy(radioName = radio).withSource(source) }
        liveQueue = liveQueue.enqueueBatch(normalized, playNext = next)
        saveQueue()
        partySyncHolder[0]?.onLocalIntent()
    }

    /** Starts the station YouTube Music builds around one track. */
    fun startRadio(song: Song) {
        if (partyTrackChangeBlocked()) return
        val seed = canonicalSong(song).copy(radioName = song.title)
        scope.launch {
            // AutoPlay's section behind the seed, as the phone queues a station — which is also
            // what lets a party share it: a context tail is never published.
            val related = DesktopAutoplay.tracksFor(listOf(seed), seed, INITIAL_RADIO_TRACKS)
                .getOrNull()
                .orEmpty()
            if (related.isEmpty()) {
                DesktopTrackLog.log("radio: nothing to build a station on for '${song.title}'")
                return@launch
            }
            if (partyTrackChangeBlocked()) return@launch
            if (liveQueue.current?.videoId == seed.videoId) {
                liveQueue = DesktopQueue(listOf(liveQueue.current!!) + related, index = 0)
                saveQueue()
                partySyncHolder[0]?.onLocalIntent()
            } else {
                val station = listOf(seed.asQueueEntry(QueueTier.CONTEXT)) + related
                liveQueue = if (shuffle) DesktopQueue.shuffledStartingAt(station, 0) else DesktopQueue(station, 0)
                preShuffleOrder = if (shuffle) station.map(DesktopQueue::orderKey) else emptyList()
                playCurrent()
            }
            DesktopTrackLog.log("radio: started a station on '${song.title}' with ${related.size} tracks")
        }
    }

    /**
     * Opens an album or playlist in place of whatever page was open. The page it replaces is kept
     * in the history, not underneath: an artist page left standing under an album would be drawn
     * over it, which is how an album opened from an artist once went nowhere.
     */
    fun showCollection(collection: DesktopCollection) {
        // The sort-mode cache is scoped to the active account/profile and is cleared when either
        // changes. Preserve it across navigation so reopening a playlist does not set Manual and
        // reload the same page again.
        openedArtist = null
        openedBrowse = null
        openedLocalShelf = null
        openedPlaylistFolderId = null
        overlays.replay = false
        overlays.settingsPage = null
        collectionError = null
        openedCollection = collection
    }

    /**
     * Opens an album or playlist by id straight away, with a loader where the tracks go, the way an
     * artist's page opens — rather than leaving the click with nothing to show until YouTube answers.
     * [fallback] is what the card that was clicked already knew.
     */
    fun reloadOpenedCollection() {
        val current = openedCollection ?: return
        collectionError = null
        collectionLoadingMore = false
        openedCollection = current.copy(
            songs = emptyList(),
            continuation = null,
            loading = true,
        )
        collectionReloads++
    }

    fun openCollection(browseId: String, fallback: BrowseItem? = null) {
        openedBrowse = null
        val current = openedCollection
        if (current?.browseId == browseId && !current.loading) {
            showCollection(current)
            return
        }
        showCollection(
            DesktopCollection(
                browseId = browseId,
                title = fallback?.title.orEmpty(),
                subtitle = fallback?.subtitle.orEmpty(),
                thumbnailUrl = fallback?.thumbnailUrl,
                type = if (browseId.startsWith("spotify:playlist:")) BrowseType.PLAYLIST
                    else fallback?.type?.takeIf { it != BrowseType.OTHER } ?: browseTypeOf(browseId),
                songs = emptyList(),
                loading = true,
            ),
        )
        collectionReloads++
    }

    /**
     * A downloaded collection meeting its live listing again: if the page and
     * the snapshot have come apart, the record is marked stale — the Downloads
     * row and the page's menu then offer the update. Nothing is fetched in the
     * background; a stale mark is only earned by actually seeing the listing.
     */
    fun notePlaylistDownloadState(loaded: DesktopCollection) {
        val record = DesktopPlaylistDownloads.recordOf(loaded.browseId) ?: return
        val fresh = loaded.songs.filter { it.unresolvedSpotifyTrack() == null }.map(Song::videoId)
        stalePlaylistDownloads = if (playlistDownloadMatchesLiveListing(fresh, record.songs)) {
            stalePlaylistDownloads - loaded.browseId
        } else {
            stalePlaylistDownloads + loaded.browseId
        }
    }

    // Keep Spotify's matching jobs alive when its first page arrives: loadSpotifyPlaylist changes
    // loading=false while it is still resolving Spotify ids into playable YouTube Music tracks.
    // Including loading in LaunchedEffect keys cancelled every matching job after the first page!
    // Explicit reloads change collectionReloads, and navigating to a different id still cancels.
    LaunchedEffect(openedBrowse?.browseId, openedBrowse?.params, browseReloads) {
        val pending = openedBrowse ?: return@LaunchedEffect
        browseState = UiState.Loading
        DesktopSearchClient.browseShelves(pending.browseId, pending.params).fold(
            onSuccess = { shelves ->
                if (openedBrowse == pending) {
                    browseState = if (shelves.any { it.items.isNotEmpty() }) {
                        UiState.Success(shelves.filter { it.items.isNotEmpty() })
                    } else {
                        UiState.Error("Nothing here yet")
                    }
                }
            },
            onFailure = { failure ->
                if (openedBrowse == pending) {
                    browseState = UiState.Error(failure.message ?: "Could not open ${pending.title}")
                }
            },
        )
    }

    LaunchedEffect(openedCollection?.browseId, collectionReloads) {
        val pending = openedCollection?.takeIf { it.loading } ?: return@LaunchedEffect
        collectionError = null
        if (pending.browseId.startsWith("spotify:playlist:")) {
            val playlistId = pending.browseId.removePrefix("spotify:playlist:")
            spotifyResult {
                loadSpotifyPlaylist(
                    playlistId = playlistId,
                    isOpen = { openedCollection?.browseId == pending.browseId },
                ) { transform ->
                    val current = openedCollection
                    if (current?.browseId == pending.browseId) openedCollection = transform(current)
                }
            }.onFailure { failure ->
                if (openedCollection?.browseId == pending.browseId) {
                    collectionError = failure.message ?: "Could not open Spotify playlist"
                    openedCollection = openedCollection?.copy(loading = false)
                }
            }
            return@LaunchedEffect
        }
        var firstPage: DesktopCollection? = null
        val browseFallback = BrowseItem(
            browseId = pending.browseId,
            title = pending.title,
            subtitle = pending.subtitle,
            thumbnailUrl = pending.thumbnailUrl,
            type = pending.type,
        )
        val initialBrowse = DesktopSearchClient.browse(
            browseId = pending.browseId,
            fallback = browseFallback,
        ).getOrElse { failure ->
            val record = DesktopPlaylistDownloads.recordOf(pending.browseId)
            if (record != null) {
                // The downloaded copy goes up when the live listing cannot be reached.
                if (openedCollection?.browseId == pending.browseId) {
                    collectionError = null
                    openedCollection = record.toCollection()
                }
            } else {
                collectionError = failure.message ?: "Could not open ${pending.title.ifBlank { "this page" }}"
            }
            return@LaunchedEffect
        }

        var loaded = initialBrowse
        val rememberedSortMode = playlistServerSortModes[loaded.browseId]
            ?: DesktopPlaylistServerSortPreferences.get(activeAccountId, activeProfileId, loaded.browseId)
        if (rememberedSortMode != null) {
            playlistServerSortModes = playlistServerSortModes + (loaded.browseId to rememberedSortMode)
        }
        // The provider's default playlist arrangement is already Manual. Sending MANUAL
        // again and browsing a second time delayed every first render by two extra requests.
        // Only restore an explicit Newest/Oldest preference, and only once per live session.
        if (
            loaded.type == BrowseType.PLAYLIST &&
            loaded.owned == true &&
            loaded.playlistId.isNotBlank() &&
            shouldReapplyDesktopPlaylistServerSort(
                rememberedSortMode,
                loaded.browseId in playlistSortAppliedInSession,
            )
        ) {
            val orderToApply = checkNotNull(rememberedSortMode)
            val sortStartedAtNanos = System.nanoTime()
            val sortResult = DesktopSearchClient.setPlaylistVideoOrder(loaded.playlistId, orderToApply)
            if (sortResult.isSuccess) {
                playlistSortAppliedInSession = playlistSortAppliedInSession + loaded.browseId
                playlistServerSortModes = playlistServerSortModes + (loaded.browseId to orderToApply)
                DesktopPlaylistServerSortPreferences.save(
                    activeAccountId,
                    activeProfileId,
                    loaded.browseId,
                    orderToApply,
                )
                loaded = DesktopSearchClient.browse(
                    browseId = pending.browseId,
                    fallback = browseFallback,
                ).getOrElse { failure ->
                    DesktopTrackLog.log(
                        "collection: re-applied $orderToApply but refresh failed after ${(System.nanoTime() - sortStartedAtNanos) / 1_000_000L}ms: ${failure.javaClass.simpleName}",
                    )
                    collectionError = failure.message ?: "Playlist order was applied, but the playlist could not be refreshed."
                    return@LaunchedEffect
                }
                DesktopTrackLog.log(
                    "collection: re-applied playlist sort=$orderToApply; loadedTracks=${loaded.songs.size}; elapsedMs=${(System.nanoTime() - sortStartedAtNanos) / 1_000_000L}",
                )
            } else {
                val failure = sortResult.exceptionOrNull()
                playlistServerSortModes = playlistServerSortModes - loaded.browseId
                DesktopTrackLog.log(
                    "collection: could not re-apply playlist sort=$orderToApply: ${failure?.javaClass?.simpleName ?: "unknown"}",
                )
                DesktopPlayerHost.showMessage(
                    failure?.message ?: "Could not apply the saved playlist order.",
                )
            }
        }

        firstPage = loaded
        if (openedCollection?.browseId == pending.browseId) {
            // Keep the initial loader visible until the one correct order is ready. Later pages
            // still arrive in the background and append without clearing the first page.
            collectionLoadingMore = loaded.type == BrowseType.PLAYLIST && loaded.continuation != null
            openedCollection = loaded
        }

        // Playlists are loaded page-by-page until the provider has no continuation.
        // A repeated token or network failure leaves the current token available for
        // an explicit retry; no arbitrary 10-page/1,000-track ceiling truncates the list.
        val initial = firstPage ?: return@LaunchedEffect
        if (initial.type != BrowseType.PLAYLIST || initial.browseId.startsWith("spotify:playlist:")) {
            notePlaylistDownloadState(initial)
            return@LaunchedEffect
        }
        val requestReload = collectionReloads
        var continuation = initial.continuation
        var pageCount = 1
        var allPagesLoaded = continuation == null
        val seenTokens = HashSet<String>()
        try {
            while (continuation != null) {
                val token = continuation
                if (!seenTokens.add(token)) {
                    DesktopTrackLog.log("collection: repeated continuation token for ${pending.browseId}; stopping auto-load")
                    collectionError = "YouTube Music repeated a playlist page token. Use Retry loading tracks to try again."
                    break
                }
                val current = openedCollection?.takeIf {
                    it.browseId == pending.browseId && collectionReloads == requestReload
                } ?: break
                val pageResult = DesktopSearchClient.moreCollectionSongs(
                    token,
                    current.songs.firstOrNull()?.artist,
                )
                val pageFailure = pageResult.exceptionOrNull()
                if (pageFailure != null) {
                    DesktopTrackLog.log("collection: auto-load stopped for ${pending.browseId}: ${pageFailure.message}")
                    collectionError = pageFailure.message ?: "Could not load the rest of this playlist."
                    break
                }
                val (pageSongs, next) = pageResult.getOrThrow()
                val latest = openedCollection?.takeIf {
                    it.browseId == pending.browseId && collectionReloads == requestReload
                } ?: break
                val combined = (latest.songs + pageSongs).distinctBy { it.setVideoId ?: it.videoId }
                openedCollection = latest.copy(
                    songs = combined,
                    continuation = next,
                    loading = false,
                )
                pageCount++
                if (next != null && next in seenTokens) {
                    DesktopTrackLog.log("collection: continuation cycle for ${pending.browseId}; stopping auto-load")
                    collectionError = "YouTube Music repeated a playlist page. The remaining tracks can be retried."
                    break
                }
                continuation = next
                if (next == null) allPagesLoaded = true
            }
        } finally {
            if (openedCollection?.browseId == pending.browseId && collectionReloads == requestReload) {
                collectionLoadingMore = false
                if (allPagesLoaded) {
                    openedCollection?.let { notePlaylistDownloadState(it) }
                    DesktopTrackLog.log("collection: loaded ${pageCount} playlist pages for ${pending.browseId}")
                }
            }
        }
    }

    fun openAlbum(browseId: String) = openCollection(browseId)

    /** Copies the track's YouTube Music link. */
    fun shareSong(song: Song) {
        DesktopExternalLinks.copy("https://music.youtube.com/watch?v=${song.videoId}")
        DesktopTrackLog.log("copied a link to '${song.title}'")
    }

    /**
     * The link YouTube Music's own overflow shares for a release, built from the browse id rather
     * than fetched — nothing about it depends on the tracks or the account. Albums and playlists
     * only: an artist's is a channel link, not a release.
     */
    fun shareCollection(collection: DesktopCollection) {
        val id = collection.browseId
        val url = if (id.startsWith("spotify:playlist:")) {
            "https://open.spotify.com/playlist/${id.removePrefix("spotify:playlist:")}"
        } else when (collection.type) {
            BrowseType.PLAYLIST -> "https://music.youtube.com/playlist?list=${id.removePrefix("VL")}"
            BrowseType.ALBUM -> "https://music.youtube.com/browse/$id"
            else -> return
        }
        DesktopExternalLinks.copy(url)
        DesktopTrackLog.log("copied a link to '${collection.title}'")
    }

    fun downloadSong(song: Song) {
        if (deferUntilLibraryRestored { downloadSong(song) }) return
        // A second tap on something already queued or running calls it off.
        if (song.videoId in downloadInProgress) {
            DesktopDownloadQueue.cancel(song.videoId)
            return
        }
        if (song.videoId in downloads.map(Song::videoId) || song.localPath != null) return
        DesktopDownloadQueue.enqueue(song)
    }

    /** Deletes the file a download saved and forgets the record. */
    fun removeDownload(song: Song) {
        scope.launch {
            if (localLibrary.await() == null) return@launch
            withContext(Dispatchers.IO) { DesktopDownloadManager.delete(song) }
            downloads = downloads.filterNot { it.videoId == song.videoId }
            persistence.saveDownloads(downloads)
        }
    }

    /** Resolve the effective account and profile the same way as the selected Home identity. */
    fun currentEffectiveAccount() =
        accounts.firstOrNull { it.accountId == activeAccountId } ?: accounts.firstOrNull()

    fun currentEffectiveAccountId(): String? = currentEffectiveAccount()?.accountId

    fun currentEffectiveProfileId(): String? =
        currentEffectiveAccount()?.let { desktopYouTubeProfileForSelection(it, activeProfileId)?.profileId }

    /** Fail closed if the listener switches effective YouTube account/profile while a listing is resolving. */
    fun verifyPlaylistAccountContext(expected: DesktopPlaylistAccountContext) {
        check(
            desktopPlaylistAccountContextMatches(
                expected,
                DesktopPlaylistAccountContext(currentEffectiveAccountId(), currentEffectiveProfileId(), youtubeSignedIn),
            ),
        ) {
            "The active YouTube Music account or profile changed during playlist refresh."
        }
    }

    /** Snapshot the listing into a record and ask for everything not yet in hand. */
    fun rememberPlaylistDownload(
        listing: DesktopCollection,
        verifyBeforeCommit: (() -> Unit)? = null,
    ) {
        val commitSnapshot = {
            val record = DesktopPlaylistDownloads.remember(
                listing.copy(songs = listing.songs.filter { it.unresolvedSpotifyTrack() == null }),
                downloads,
            )
            stalePlaylistDownloads = stalePlaylistDownloads - record.id
            val missing = tracksMissingOffline(
                record.songs,
                downloads.map(Song::videoId).toSet(),
                downloadInProgress,
            )
            if (missing.isNotEmpty()) DesktopDownloadQueue.enqueueAll(missing)
            DesktopTrackLog.log(
                "playlist download: '${record.title}' — ${record.songs.size - missing.size} of ${record.songs.size} in hand",
            )
        }

        if (verifyBeforeCommit == null) {
            if (deferUntilLibraryRestored { rememberPlaylistDownload(listing) }) return
            commitSnapshot()
            return
        }

        commitPlaylistDownloadWhenReady(
            deferUntilLibraryRestored = { action -> deferUntilLibraryRestored(action) },
            verifyContext = verifyBeforeCommit,
            onContextRejected = { failure ->
                DesktopTrackLog.log(
                    "playlist download: discarded '${listing.title}' because its account context changed: ${failure.message}",
                )
                DesktopPlayerHost.showMessage(
                    "The active YouTube Music account or profile changed. The existing offline playlist was kept.",
                )
            },
            commit = commitSnapshot,
        )
    }

    /**
     * A collection asked for as a whole — the trigger that makes the playlist
     * itself, not just its songs, live in Downloads. The listing may still be
     * arriving in pages, so before a snapshot is taken any continuation is
     * followed to the end: a download named for 843 songs should ask for 843,
     * not the few hundred that had rendered when it was tapped. Songs already
     * on disk, in the queue, or on another record's ledger are never asked for
     * twice, and a record that already exists is refreshed in place.
     */
    fun downloadCollection(collection: DesktopCollection) {
        // The account's own in-app playlist is already a first-class local list;
        // freezing it into a download record would only let it go stale.
        if (playlists.any { it.id == collection.browseId }) return
        val accountContext = DesktopPlaylistAccountContext(currentEffectiveAccountId(), currentEffectiveProfileId(), youtubeSignedIn)
        scope.launch {
            try {
                val completeListing = loadCompleteCollectionListing(
                    initial = collection,
                    verifyContext = { verifyPlaylistAccountContext(accountContext) },
                ) { token, artist ->
                    DesktopSearchClient.moreCollectionSongs(token, artist)
                }
                verifyPlaylistAccountContext(accountContext)
                rememberPlaylistDownload(completeListing) { verifyPlaylistAccountContext(accountContext) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                DesktopTrackLog.log(
                    "playlist download: could not load the complete listing for '${collection.title}': ${failure.message}",
                )
                DesktopPlayerHost.showMessage(
                    "Could not load the complete playlist. No partial download was started. ${failure.message ?: ""}",
                )
            }
        }
    }

    fun exportSidebarPlaylist(collection: DesktopCollection, format: DesktopPlaylistExport.Format) {
        if (collection.type != BrowseType.PLAYLIST) return
        scope.launch {
            DesktopPlayerHost.showMessage("Preparing playlist export…")
            val target = DesktopPlaylistExport.chooseDestination(collection.title, format) ?: return@launch
            val written = runCatching {
                withContext(Dispatchers.IO) {
                    DesktopPlaylistExport.write(
                        target = target,
                        format = format,
                        playlistId = collection.browseId,
                        title = collection.title,
                        songs = collection.songs,
                    )
                }
            }
            written.onSuccess {
                DesktopPlayerHost.showMessage("Exported ${collection.songs.size} songs to ${target.fileName}")
            }.onFailure { failure ->
                DesktopPlayerHost.showMessage("Could not export playlist: ${failure.message ?: "Unknown error"}")
            }
        }
    }

    fun runSidebarPlaylistAction(collection: DesktopCollection, action: DesktopSidebarPlaylistAction) {
        when (action) {
            DesktopSidebarPlaylistAction.SHUFFLE -> {
                if (collection.songs.isEmpty()) DesktopPlayerHost.showMessage("This playlist is empty.")
                else playSpotifyOrYoutubeSongs(collection.songs.shuffled(), 0, collectionSource(collection))
            }
            DesktopSidebarPlaylistAction.PLAY_NEXT -> {
                if (collection.songs.isEmpty()) DesktopPlayerHost.showMessage("This playlist is empty.")
                else enqueueSongs(collection.songs, next = true)
            }
            DesktopSidebarPlaylistAction.ADD_TO_QUEUE -> {
                if (collection.songs.isEmpty()) DesktopPlayerHost.showMessage("This playlist is empty.")
                else enqueueSongs(collection.songs, next = false)
            }
            DesktopSidebarPlaylistAction.START_MIX -> {
                val seed = collection.songs.firstOrNull {
                    DesktopSearchClient.isVideoId(it.videoId) && it.unresolvedSpotifyTrack() == null
                }
                if (seed == null) DesktopPlayerHost.showMessage("This playlist has no playable tracks.")
                else startRadio(seed)
            }
            DesktopSidebarPlaylistAction.DOWNLOAD_ALL -> downloadCollection(collection)
            DesktopSidebarPlaylistAction.SHARE -> shareCollection(collection)
            DesktopSidebarPlaylistAction.EXPORT_JSON ->
                exportSidebarPlaylist(collection, DesktopPlaylistExport.Format.JSON)
            DesktopSidebarPlaylistAction.EXPORT_CSV ->
                exportSidebarPlaylist(collection, DesktopPlaylistExport.Format.CSV)
        }
    }

    fun handleSidebarPlaylistAction(
        identity: DesktopPlaylistOrganizationIdentity,
        title: String,
        action: DesktopSidebarPlaylistAction,
    ) {
        if (identity is DesktopPlaylistOrganizationIdentity.Local) {
            val local = playlists.firstOrNull { it.id == identity.localPlaylistId }
            if (local == null) {
                DesktopPlayerHost.showMessage("This on-device playlist no longer exists.")
                return
            }
            val collection = DesktopCollection(
                browseId = local.id,
                title = local.title,
                subtitle = "Playlist • ${local.songs.size} songs",
                thumbnailUrl = local.songs.firstOrNull()?.thumbnailUrl,
                type = BrowseType.PLAYLIST,
                songs = local.songs,
            )
            runSidebarPlaylistAction(collection, action)
            return
        }

        val remote = identity as DesktopPlaylistOrganizationIdentity.Remote
        if (currentEffectiveAccountId() != remote.accountId || !youtubeSignedIn) {
            DesktopPlayerHost.showMessage("Switch to the account that contains this playlist to use its actions.")
            return
        }
        val profileIdAtStart = currentEffectiveProfileId()
        val accountContext = DesktopPlaylistAccountContext(
            accountId = remote.accountId,
            profileId = profileIdAtStart,
            signedIn = youtubeSignedIn,
        )
        if (action == DesktopSidebarPlaylistAction.SHARE) {
            shareCollection(
                DesktopCollection(
                    browseId = remote.browseId,
                    title = title,
                    subtitle = "",
                    thumbnailUrl = null,
                    type = BrowseType.PLAYLIST,
                    songs = emptyList(),
                ),
            )
            return
        }

        scope.launch {
            DesktopPlayerHost.showMessage("Loading “${title}”…")
            fun cancelForAccountSwitch(): Boolean {
                if (
                    currentEffectiveAccountId() == remote.accountId &&
                    currentEffectiveProfileId() == profileIdAtStart &&
                    youtubeSignedIn
                ) return false
                DesktopPlayerHost.showMessage("The active account or profile changed. The playlist action was cancelled.")
                return true
            }
            try {
                verifyPlaylistAccountContext(accountContext)
                var listing = DesktopSearchClient.browse(remote.browseId).getOrThrow()
                if (cancelForAccountSwitch()) return@launch
                check(listing.type == BrowseType.PLAYLIST) {
                    "The selected item is no longer a YouTube Music playlist."
                }
                listing = loadCompleteCollectionListing(
                    initial = listing,
                    verifyContext = { verifyPlaylistAccountContext(accountContext) },
                ) { token, artist ->
                    DesktopSearchClient.moreCollectionSongs(token, artist)
                }
                if (cancelForAccountSwitch()) return@launch
                val collection = listing.copy(
                    title = listing.title.takeIf { it.isNotBlank() } ?: title,
                )
                runSidebarPlaylistAction(collection, action)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (!cancelForAccountSwitch()) {
                    DesktopPlayerHost.showMessage(
                        "Could not load “${title}”: ${failure.message ?: "Unknown error"}",
                    )
                }
            }
        }
    }

    /** The Update action on a stale record: fetch the live listing fresh, then merge. */
    fun updatePlaylistDownload(record: DesktopPlaylistDownload) {
        val accountContext = DesktopPlaylistAccountContext(currentEffectiveAccountId(), currentEffectiveProfileId(), youtubeSignedIn)
        if (record.id.startsWith("spotify:playlist:")) {
            // Resolve every Spotify page and its YouTube Music matches before replacing the
            // offline snapshot. Keep the prior record intact if the YouTube match context changes.
            scope.launch {
                try {
                    val completeListing = loadSpotifyPlaylistSnapshot(
                        initial = record.toCollection(),
                        verifyContext = { verifyPlaylistAccountContext(accountContext) },
                    ) { applyUpdate ->
                        loadSpotifyPlaylist(
                            playlistId = record.id.removePrefix("spotify:playlist:"),
                            isOpen = { true },
                        ) { transform ->
                            applyUpdate(transform)
                        }
                    }
                    verifyPlaylistAccountContext(accountContext)
                    rememberPlaylistDownload(completeListing) { verifyPlaylistAccountContext(accountContext) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    DesktopTrackLog.log(
                        "Spotify playlist update: '${record.title}' could not be completed: ${failure.message}",
                    )
                    DesktopPlayerHost.showMessage(
                        "Could not update Spotify playlist “${record.title}”: ${failure.message ?: "Unknown error"}. The existing download was kept.",
                    )
                }
            }
            return
        }
        scope.launch {
            try {
                verifyPlaylistAccountContext(accountContext)
                val firstPage = DesktopSearchClient
                    .browse(browseId = record.id, fallback = record.toBrowseItem())
                    .getOrThrow()
                verifyPlaylistAccountContext(accountContext)
                val completeListing = loadCompleteCollectionListing(
                    initial = firstPage,
                    verifyContext = { verifyPlaylistAccountContext(accountContext) },
                ) { token, artist ->
                    DesktopSearchClient.moreCollectionSongs(token, artist)
                }
                verifyPlaylistAccountContext(accountContext)
                rememberPlaylistDownload(completeListing) { verifyPlaylistAccountContext(accountContext) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                DesktopTrackLog.log(
                    "playlist update: '${record.title}' could not be completed: ${failure.message}",
                )
                DesktopPlayerHost.showMessage(
                    "Could not update “${record.title}”: ${failure.message ?: "Unknown error"}. The existing download was kept.",
                )
            }
        }
    }

    /**
     * Remove only the collection record. Keep all audio files: 1.9.3 has existing
     * independently-downloaded songs, and ownership cannot be safely inferred
     * from the new records alone.
     */
    fun removePlaylistDownload(record: DesktopPlaylistDownload) {
        DesktopPlaylistDownloads.forget(record.id)
        stalePlaylistDownloads = stalePlaylistDownloads - record.id
        DesktopTrackLog.log("removed offline playlist record '${record.title}' (audio files retained)")
    }

    fun buildSidebarPlaylistMenuActions(
        identity: DesktopPlaylistOrganizationIdentity,
        title: String,
        localPlaylist: DesktopPlaylist?,
    ): DesktopCollectionMenuActions {
        val remote = identity as? DesktopPlaylistOrganizationIdentity.Remote
        val downloadRecord = remote?.let { remoteIdentity ->
            playlistDownloadRecords.firstOrNull { it.id == remoteIdentity.browseId }
        }
        val canStartMix = remote != null || localPlaylist?.songs?.any { song ->
            DesktopSearchClient.isVideoId(song.videoId) && song.unresolvedSpotifyTrack() == null
        } == true
        return desktopSidebarPlaylistMenuActions(
            remote = remote != null,
            canStartMix = canStartMix,
            playlistProgress = downloadRecord?.let {
                offlineProgress(it.songs, downloadedSongIds, downloadInProgress)
            },
            playlistStale = downloadRecord?.let { it.id in stalePlaylistDownloads } == true,
            onRemovePlaylistDownload = downloadRecord?.let { record -> { removePlaylistDownload(record) } },
        ) { action ->
            handleSidebarPlaylistAction(identity, title, action)
        }
    }
    /** Keeps a station queued ahead of whatever is playing. */

    /**
     * How many AutoPlay tracks the party already has waiting after [videoId], or null outside a
     * party or while its queue does not hold that track yet.
     */
    fun partyAutoplayWaiting(party: DesktopListenTogether.State, videoId: String): Int? {
        if (!party.inParty) return null
        if (partyQueueIndexOf(party.queue, party.playback, videoId) < 0) return null
        return partyUpcomingAfter(party.queue, party.playback, videoId).count { it.fromAutoplay }
    }

    /**
     * Sends [suggestions] to the party and waits for them to come back; the phone's
     * `topUpPartyAutoplay`.
     *
     * Serialised, and the send-and-wait not cancellable, because a track change cancels the load in
     * flight and starts another: the second used to read the party before the first batch had
     * echoed, find nothing waiting, and send the same station again — every suggestion twice, on
     * every device. Holding the lock until the echo means the next top-up reads a queue that
     * already has these in it, and filters against it.
     */
    suspend fun topUpPartyAutoplay(currentId: String, suggestions: List<Song>): Boolean =
        partyAutoplayLock.withLock {
            withContext(NonCancellable) {
                val party = DesktopListenTogether.state.value
                val waiting = partyUpcomingAfter(party.queue, party.playback, currentId)
                val waitingIds = waiting.mapTo(HashSet()) { it.videoId }
                val room = MAX_QUEUED_AUTOPLAY - waiting.count { it.fromAutoplay }
                val fresh = suggestions.filterNot { it.videoId in waitingIds }.take(room.coerceAtLeast(0))
                if (fresh.isEmpty()) return@withContext true
                DesktopListenTogether.queueAdd(fresh.map { it.toPartyTrack(0L) })
                val added = fresh.first().videoId
                withTimeoutOrNull(PARTY_AUTOPLAY_ECHO_TIMEOUT_MS) {
                    DesktopListenTogether.state.first { state -> state.queue.items.any { it.videoId == added } }
                } != null
            }
        }

    fun loadAutoplaySongs(playFirst: Boolean = false, seedOverride: Song? = null) {
        val current = selectedSong ?: return
        val party = DesktopListenTogether.state.value
        if (!DesktopAutoplay.enabled(party, autoplay) ||
            repeatMode == DesktopRepeatMode.ALL ||
            (party.inParty && DesktopAutoplay.supplierId(party) != party.you?.memberId)
        ) return

        if (dontRepeatSuggestions && sessionSongHistory.none { it.videoId == current.videoId }) sessionSongHistory += current

        // In a party the server's queue is the one being topped up, and this computer's copy of it
        // lags by however long reconcile is held off. Counted from the copy, a batch that had
        // already landed read as missing and the same station went out again.
        val queued = partyAutoplayWaiting(party, current.videoId)
            ?: liveQueue.songs.drop(liveQueue.index + 1).count { it.fromAutoplay }
        val needed = MAX_QUEUED_AUTOPLAY - queued
        if (needed <= 0 && !playFirst) return
        // One request per seed.
        if (!playFirst && autoplaySeed == current.videoId) return
        autoplaySeed = current.videoId

        autoplayJob?.cancel()
        autoplayJob = scope.launch {
            var remaining = needed.coerceAtLeast(1)
            var emptyRefreshesRemaining = 1
            while (isActive) {
                DesktopTrackLog.log("autoplay: building a station from '${current.title}'")
                val at = liveQueue.songs.size
                // What the queue holds — the party's too — plus everything this session has
                // already offered.
                val partyQueue = DesktopListenTogether.state.value
                    .takeIf { it.inParty }?.queue?.items.orEmpty().map { it.toDesktopSong() }
                val suggestions = DesktopAutoplay.tracksFor(
                    existing = if (dontRepeatSuggestions) {
                        liveQueue.songs + partyQueue + sessionSongHistory
                    } else {
                        liveQueue.songs + partyQueue
                    },
                    seedSong = seedOverride ?: current,
                    limit = remaining,
                ).getOrElse { failure ->
                    DesktopTrackLog.log("autoplay: could not build a station: ${failure.message}")
                    emptyList()
                }
                // The listener may have moved on while the station was being fetched; appending
                // then would attach it to the wrong seed.
                val latestParty = DesktopListenTogether.state.value
                if (selectedSong?.videoId != current.videoId ||
                    !DesktopAutoplay.enabled(latestParty, autoplay) ||
                    (latestParty.inParty && DesktopAutoplay.supplierId(latestParty) != latestParty.you?.memberId)
                ) return@launch
                if (suggestions.isEmpty()) {
                    DesktopTrackLog.log("autoplay: no station came back for '${current.title}'")
                    // Match the phone's bounded recovery: retry once after a short delay, but only
                    // while the current track genuinely has no tail to play next.
                    if (liveQueue.index < 0 || liveQueue.index != liveQueue.songs.lastIndex) return@launch
                    if (emptyRefreshesRemaining-- <= 0) return@launch
                    delay(AUTOPLAY_EMPTY_REFRESH_DELAY_MS)
                    remaining = MAX_QUEUED_AUTOPLAY
                    continue
                }
                // The station carries on from what was playing, so it keeps that queue's origin —
                // Android holds the source on every queue item, not just the ones picked by hand.
                val inherited = current.playbackSource?.let {
                    DesktopQueueSource(it, current.playbackSourceType ?: PlaybackSourceType.QUEUE, current.playbackSourceId)
                }
                val queuedSuggestions = suggestions.map { it.withSource(inherited) }
                if (latestParty.inParty) {
                    // Match the phone: the server owns the party queue. Do not mutate this one
                    // device first; queueAdd is echoed back and all members apply it atomically.
                    val landed = topUpPartyAutoplay(current.videoId, queuedSuggestions)
                    if (!landed) {
                        autoplaySeed = null
                        DesktopTrackLog.log("autoplay: party refused the queue top-up; retry is armed")
                        return@launch
                    }
                    if (playFirst) DesktopListenTogether.next()
                } else {
                    liveQueue = liveQueue.append(queuedSuggestions)
                    saveQueue()
                    // The mix continues from where it was added rather than starting a queue of
                    // its own.
                    if (playFirst) playQueueIndex(at)
                }
                if (dontRepeatSuggestions) sessionSongHistory += suggestions
                DesktopTrackLog.log(
                    "autoplay: queued ${suggestions.size} after '${current.title}'",
                )
                return@launch
            }
        }
    }

    /**
     * Turning AutoPlay on or off, and what that does to the queue.
     *
     * Android runs one path for this — `toggleAutoplayFromNotification` — whether the switch was
     * thrown in the player or anywhere else, and it does more than set a flag. Off drops the
     * suggestions it had already queued, because switching it off is the listener saying they do
     * not want them. On clears the seed first, so the station is fetched again for the track
     * already playing rather than being refused as one this seed has been loaded for.
     */
    fun setAutoplay(enabled: Boolean) {
        if (playbackService.deferUntilRestored { setAutoplay(enabled) }) return
        if (DesktopListenTogether.state.value.controlsLocked) return
        autoplay = enabled
        persistence.saveBoolean("autoplay", enabled)
        autoplayJob?.cancel()
        autoplayJob = null
        autoplaySeed = null
        if (DesktopListenTogether.state.value.inParty) {
            // As on the phone, the server owns the effective setting and queue while connected.
            // Keep the personal preference for after leaving, but do not trim or top up this one
            // device ahead of the server's state broadcast.
            DesktopListenTogether.setAutoplay(enabled)
            return
        }
        if (enabled) {
            loadAutoplaySongs()
        } else {
            val trimmed = liveQueue.withoutAutoplay()
            if (trimmed !== liveQueue) {
                liveQueue = trimmed
                saveQueue()
            }
        }
    }

    fun playNext() {
        if (playbackService.deferUntilRestored { playNext() }) return
        if (PhoneConnectController.remote.value.active) {
            PhoneConnectController.next()
            return
        }
        if (DesktopListenTogether.state.value.controlsLocked) return
        when {
            liveQueue.hasNext -> {
                liveQueue = liveQueue.next()
                playCurrent()
            }
            repeatMode == DesktopRepeatMode.ALL && liveQueue.songs.isNotEmpty() -> {
                liveQueue = liveQueue.copy(index = 0)
                playCurrent()
            }
            DesktopAutoplay.enabled(DesktopListenTogether.state.value, autoplay) ->
                loadAutoplaySongs(playFirst = true)
        }
    }

    fun playPrevious() {
        if (playbackService.deferUntilRestored { playPrevious() }) return
        if (PhoneConnectController.remote.value.active) {
            PhoneConnectController.previous()
            return
        }
        if (DesktopListenTogether.state.value.controlsLocked) return
        val positionMs = playbackEngine.state.value.positionMs

        // After 10 seconds, Previous restarts the current song.
        if (positionMs > BACK_RESTARTS_AFTER_MS) {
            playbackEngine.seekTo(0L)
            partySyncHolder[0]?.onLocalIntent()
            return
        }

        // Within 10 seconds, Previous goes to the previous song in queue.
        if (!liveQueue.hasPrevious) return
        liveQueue = liveQueue.previous()
        playCurrent()
    }

    /**
     * Shuffle rearranges the queue rather than switching playback to a hidden random order, so what
     * the queue shows stays what plays.
     */
    fun setShuffle(enabled: Boolean) {
        if (playbackService.deferUntilRestored { setShuffle(enabled) }) return
        if (PhoneConnectController.remote.value.active) {
            shuffle = enabled
            persistence.saveBoolean("shuffle", enabled)
            PhoneConnectController.setShuffle(enabled)
            return
        }
        if (DesktopListenTogether.state.value.controlsLocked) return
        shuffle = enabled
        persistence.saveBoolean("shuffle", enabled)
        liveQueue = if (enabled) {
            preShuffleOrder = liveQueue.orderKeys()
            liveQueue.shuffledAhead()
        } else {
            liveQueue.inOrderOf(preShuffleOrder).also { preShuffleOrder = emptyList() }
        }
        saveQueue()
        partySyncHolder[0]?.onLocalIntent()
    }

    fun closePlaylistDialogs() {
        overlays.playlistDialog = false
        playlistTarget = null
        playlistBatchTarget = emptyList()
        pendingPlaylistAdd = null
        pendingPlaylistLookupFailure = null
        overlays.rename = false
        overlays.delete = false
        playlistError = null
        playlistBusy = false
    }

    /** Creates a playlist — on the account when every selected track belongs there. */
    fun createPlaylist(title: String, privacy: PlaylistPrivacy) {
        if (deferUntilLibraryRestored { createPlaylist(title, privacy) }) return
        val name = title.trim()
        if (name.isBlank()) return
        val seedSongs = playlistBatchTarget.ifEmpty { listOfNotNull(playlistTarget) }
        val firstSeed = seedSongs.firstOrNull()
        val canUseAccount = DesktopYouTubeAuth.isSignedIn &&
            seedSongs.all { DesktopSearchClient.isVideoId(it.videoId) }

        // A local/Spotify-only track cannot be inserted into a YouTube playlist. Keep the
        // selected Song objects intact in a local playlist instead of discarding metadata.
        if (!canUseAccount) {
            playlists = playlists + DesktopPlaylist(title = name, songs = seedSongs)
            persistence.savePlaylists(playlists)
            closePlaylistDialogs()
            DesktopSongSelection.clear()
            return
        }
        playlistBusy = true
        playlistError = null
        scope.launch {
            DesktopSearchClient.createPlaylist(name, privacy, seedSongs.map(Song::videoId))
                .onSuccess { playlistId ->
                    closePlaylistDialogs()
                    DesktopSongSelection.clear()
                    editPlaylistShelf { items ->
                        val card = ShelfItem(
                            title = name,
                            subtitle = when (seedSongs.size) {
                                0 -> ""
                                1 -> "1 song"
                                else -> "${seedSongs.size} songs"
                            },
                            thumbnailUrl = firstSeed?.thumbnailUrl,
                            videoId = null,
                            browseId = "VL$playlistId",
                        )
                        listOf(card) + items.filterNot { it.browseId == card.browseId }
                    }
                    libraryStale = true
                }
                .onFailure {
                    playlistBusy = false
                    playlistError = it.message ?: "Could not create the playlist"
                }
        }
    }

    fun openPlaylist(playlist: DesktopPlaylist) {
        showCollection(
            DesktopCollection(
                browseId = playlist.id,
                title = playlist.title,
                subtitle = "Playlist • ${playlist.songs.size} songs",
                thumbnailUrl = playlist.songs.firstOrNull()?.thumbnailUrl,
                type = BrowseType.PLAYLIST,
                songs = playlist.songs,
            ),
        )
    }

    fun openPlaylistFolder(folderId: String) {
        if (playlistOrganization.folders.none { it.id == folderId }) return
        openedArtist = null
        openedCollection = null
        openedBrowse = null
        openedLocalShelf = null
        selectedMoodGenre = null
        libraryShowAll = null
        overlays.replay = false
        overlays.settingsPage = null
        openedPlaylistFolderId = folderId
    }

    fun addToPlaylist(
        playlist: DesktopPlaylist,
        duplicateChoice: DesktopPlaylistDuplicateChoice? = null,
        selectedOverride: List<Song>? = null,
    ) {
        val selected = selectedOverride ?: playlistBatchTarget.ifEmpty { listOfNotNull(playlistTarget) }
        if (selected.isEmpty()) return
        val current = playlists.firstOrNull { it.id == playlist.id }
        if (current == null) {
            playlistError = "This local playlist no longer exists."
            return
        }
        val existingVideoIds = current.songs.mapTo(HashSet(), Song::videoId)
        val duplicates = findAlreadyPresentPlaylistVideoIds(selected, existingVideoIds)
        if (duplicates.isNotEmpty() && duplicateChoice == null) {
            pendingPlaylistAdd = DesktopPendingPlaylistAdd(
                localPlaylistId = current.id,
                playlistTitle = current.title,
                selectedSongs = selected,
                alreadyPresentVideoIds = duplicates,
            )
            return
        }
        val toAdd = songsForPlaylistAdd(
            selected,
            existingVideoIds,
            duplicateChoice ?: DesktopPlaylistDuplicateChoice.ADD_ALL,
        )
        if (toAdd.isEmpty()) {
            closePlaylistDialogs()
            DesktopPlayerHost.showMessage("All selected tracks are already in “${current.title}”.")
            return
        }
        playlists = playlists.map { item ->
            if (item.id == current.id) item.copy(songs = item.songs + toAdd) else item
        }
        persistence.savePlaylists(playlists)
        closePlaylistDialogs()
        DesktopSongSelection.clear()
        DesktopPlayerHost.showMessage(
            if (toAdd.size == 1) "Added “${toAdd.first().title}” to “${current.title}”."
            else "Added ${toAdd.size} tracks to “${current.title}”.",
        )
    }

    /**
     * Adds to an account playlist and records the exact newly-created set-video IDs.
     * The before/after snapshots must agree apart from the additions; otherwise history is
     * skipped rather than attributing another device's concurrent edits to this action.
     */
    suspend fun addToAccountPlaylistWithHistory(
        playlistId: String,
        playlistTitle: String,
        selectedSongs: List<Song>,
        recordHistory: Boolean = true,
        requireVerifiedAdd: Boolean = false,
        preloadedBeforeEntries: List<Song>? = null,
    ): Result<Unit> {
        val validSongs = selectedSongs.filter { DesktopSearchClient.isVideoId(it.videoId) }
        if (validSongs.isEmpty() || (requireVerifiedAdd && validSongs.size != selectedSongs.size)) {
            return Result.failure(IllegalArgumentException("Every moved track must be a YouTube Music track."))
        }
        val browseId = "VL$playlistId"
        val beforeResult = preloadedBeforeEntries?.let { Result.success(it) }
            ?: DesktopSearchClient.playlistEntries(browseId)
        if (requireVerifiedAdd && beforeResult.isFailure) {
            return Result.failure(beforeResult.exceptionOrNull() ?: IllegalStateException("Could not verify the destination playlist before adding tracks."))
        }
        val before = beforeResult.getOrNull()
        val addedResult = DesktopSearchClient.addToPlaylistEntries(
            playlistId,
            validSongs.map(Song::videoId),
        )
        if (addedResult.isFailure) {
            return Result.failure(addedResult.exceptionOrNull() ?: IllegalStateException("Could not add tracks to the playlist."))
        }

        val addedPairs = addedResult.getOrThrow()
        val after = DesktopSearchClient.playlistEntries(browseId).getOrNull()
        if (after == null) {
            DesktopTrackLog.log("playlist history: add succeeded for $playlistId but the updated listing could not be read")
            return if (requireVerifiedAdd) {
                Result.failure(IllegalStateException("The destination may have changed, but BitChord could not confirm the added tracks. The source playlist was left untouched; refresh the destination to check."))
            } else Result.success(Unit)
        }

        if (before == null) {
            DesktopTrackLog.log("playlist history: add succeeded for $playlistId but the previous listing could not be read; skipped its undo record")
        } else {
            val beforeIds = before.mapNotNull { it.setVideoId?.takeIf(String::isNotBlank) }
            val afterIds = after.mapNotNull { it.setVideoId?.takeIf(String::isNotBlank) }
            val addedIds = addedPairs.map { it.second }
            val addedIdSet = addedIds.toSet()
            val afterByEntryId = after.associateBy { it.setVideoId }
            val addedSongs = addedPairs.mapNotNull { (videoId, entryId) ->
                afterByEntryId[entryId]?.takeIf { it.videoId == videoId }
            }
            val responseMatchesRequest = addedPairs.size == validSongs.size &&
                addedIds.all(String::isNotBlank) &&
                addedIdSet.size == addedIds.size &&
                addedPairs.groupingBy { it.first }.eachCount() ==
                    validSongs.groupingBy(Song::videoId).eachCount()
            val snapshotsMatch = beforeIds.size == before.size &&
                beforeIds.size == beforeIds.distinct().size &&
                afterIds.size == after.size &&
                afterIds.size == afterIds.distinct().size &&
                afterIds.filterNot { it in addedIdSet } == beforeIds &&
                addedSongs.size == addedPairs.size

            if (requireVerifiedAdd && (!responseMatchesRequest || !snapshotsMatch)) {
                return Result.failure(IllegalStateException("The destination playlist changed while tracks were being added. BitChord left the source untouched; check the destination before retrying."))
            }
            if (recordHistory && responseMatchesRequest && snapshotsMatch) {
                DesktopPlaylistHistory.recordAdded(
                    playlistId = playlistId,
                    playlistTitle = playlistTitle,
                    tracks = addedSongs.map { song ->
                        DesktopPlaylistHistoryTrack(
                            entryId = song.setVideoId.orEmpty(),
                            videoId = song.videoId,
                            title = song.title,
                            artist = song.artist,
                        )
                    },
                    beforeOrder = beforeIds,
                    afterOrder = afterIds,
                ).onFailure { failure ->
                    DesktopTrackLog.log("playlist history: could not record add to $playlistId: ${failure.message}")
                }
            } else if (recordHistory) {
                DesktopTrackLog.log("playlist history: skipped add record for $playlistId because entry IDs or the playlist snapshot did not match")
            }
        }

        if (openedCollection?.browseId == browseId) {
            openedCollection = openedCollection?.copy(songs = after, continuation = null)
        }
        return Result.success(Unit)
    }

    fun addToAccountPlaylist(
        playlist: UserPlaylist,
        duplicateChoice: DesktopPlaylistDuplicateChoice? = null,
        selectedOverride: List<Song>? = null,
        preloadedBeforeEntries: List<Song>? = null,
    ) {
        val selected = selectedOverride ?: playlistBatchTarget.ifEmpty { listOfNotNull(playlistTarget) }
        if (selected.isEmpty()) return
        val videoIds = selected.map(Song::videoId).filter(DesktopSearchClient::isVideoId)
        if (videoIds.isEmpty() || videoIds.size != selected.size) {
            playlistBusy = false
            DesktopPlayerHost.showMessage("These tracks cannot all be added to a YouTube Music playlist.")
            return
        }
        playlistBusy = true
        playlistError = null
        pendingPlaylistLookupFailure = null
        scope.launch {
            val membership = if (preloadedBeforeEntries != null) {
                Result.success(playlistMembershipForAdd(selected, preloadedBeforeEntries))
            } else {
                lookupPlaylistMembershipForAdd(
                    browseId = playlist.browseId,
                    selectedSongs = selected,
                    fetchEntries = DesktopSearchClient::playlistEntries,
                )
            }
            val snapshot = membership.getOrElse { failure ->
                playlistBusy = false
                pendingPlaylistLookupFailure = DesktopPendingPlaylistLookupFailure(
                    accountPlaylist = playlist,
                    selectedSongs = selected,
                    reason = failure.message ?: "Could not verify this playlist.",
                )
                return@launch
            }
            val before = snapshot.entries
            val existingVideoIds = snapshot.existingVideoIds
            val duplicates = snapshot.alreadyPresentVideoIds
            if (duplicates.isNotEmpty() && duplicateChoice == null) {
                pendingPlaylistAdd = DesktopPendingPlaylistAdd(
                    accountPlaylist = playlist,
                    playlistTitle = playlist.title,
                    selectedSongs = selected,
                    alreadyPresentVideoIds = duplicates,
                    beforeEntries = before,
                )
                playlistBusy = false
                return@launch
            }
            val toAdd = songsForPlaylistAdd(
                selected,
                existingVideoIds,
                duplicateChoice ?: DesktopPlaylistDuplicateChoice.ADD_ALL,
            )
            if (toAdd.isEmpty()) {
                closePlaylistDialogs()
                DesktopPlayerHost.showMessage("All selected tracks are already in “${playlist.title}”.")
                return@launch
            }
            addToAccountPlaylistWithHistory(
                playlist.playlistId,
                playlist.title,
                toAdd,
                preloadedBeforeEntries = before,
            ).onSuccess {
                closePlaylistDialogs()
                DesktopSongSelection.clear()
                libraryStale = true
                DesktopPlayerHost.showMessage(
                    if (toAdd.size == 1) "Added “${toAdd.first().title}” to “${playlist.title}”."
                    else "Added ${toAdd.size} tracks to “${playlist.title}”.",
                )
            }.onFailure { failure ->
                DesktopTrackLog.log("playlist: could not add ${videoIds.size} selected tracks: ${failure.message}")
                playlistBusy = false
                DesktopPlayerHost.showMessage(failure.message ?: "Could not add to ${playlist.title}")
            }
        }
    }

    /** Removes a drag source only after the destination has been confirmed. */
    suspend fun removeDraggedSongsFromSource(
        source: DesktopPlaylistDragSource,
        recordHistory: Boolean = true,
    ): Result<DesktopPlaylistMoveEndpointSnapshot> = runCatching {
        when (source.kind) {
            DesktopPlaylistDragSourceKind.LOCAL -> {
                val beforePlaylist = playlists.firstOrNull { it.id == source.playlistId }
                    ?: error("The local source playlist no longer exists.")
                val updated = removeLocalPlaylistDragEntries(playlists, source)
                    ?: error("The local source playlist changed while the tracks were being moved. Its tracks were kept.")
                val afterPlaylist = updated.firstOrNull { it.id == source.playlistId }
                    ?: error("The local source playlist could not be reloaded after saving.")
                persistence.savePlaylists(updated)
                playlists = updated
                openedCollection?.takeIf { it.browseId == source.playlistId }?.let { open ->
                    openedCollection = open.copy(songs = afterPlaylist.songs, continuation = null)
                }
                DesktopPlaylistMoveEndpointSnapshot(
                    kind = DesktopPlaylistHistoryEndpointKind.LOCAL,
                    playlistId = source.playlistId,
                    playlistTitle = source.playlistTitle,
                    tracks = source.entries.map { entry ->
                        val index = entry.localIndex ?: error("The local source entry is incomplete.")
                        DesktopPlaylistHistoryTrack(
                            entryId = "local-$index",
                            videoId = entry.song.videoId,
                            title = entry.song.title,
                            artist = entry.song.artist,
                        )
                    },
                    beforeLocalSnapshot = persistence.encodePlaylistSnapshot(beforePlaylist),
                    afterLocalSnapshot = persistence.encodePlaylistSnapshot(afterPlaylist),
                )
            }
            DesktopPlaylistDragSourceKind.ACCOUNT -> {
                val sourceBrowseId = "VL$" + source.playlistId
                val before = DesktopSearchClient.playlistEntries(sourceBrowseId).getOrThrow()
                val entries = resolveAccountPlaylistMoveEntries(source, before)
                    ?: error("The account source playlist changed. BitChord kept its tracks and did not remove anything.")
                val beforeOrder = before.map { song ->
                    song.setVideoId?.takeIf(String::isNotBlank)
                        ?: error("The source playlist no longer has stable entry IDs. No tracks were removed.")
                }
                check(beforeOrder.size == beforeOrder.distinct().size) {
                    "The source playlist has duplicate entry IDs. No tracks were removed."
                }
                val removedIds = entries.mapTo(HashSet()) { it.first }
                val historyTracks = source.entries.map { entry ->
                    DesktopPlaylistHistoryTrack(
                        entryId = entry.accountEntryId.orEmpty(),
                        videoId = entry.song.videoId,
                        title = entry.song.title,
                        artist = entry.song.artist,
                    )
                }
                DesktopSearchClient.removeFromPlaylist(source.playlistId, entries).getOrThrow()
                val after = DesktopSearchClient.playlistEntries(sourceBrowseId).getOrThrow()
                check(after.none { it.setVideoId in removedIds }) {
                    "The destination was updated, but the source tracks are still present. Check both playlists."
                }
                val afterOrder = after.map { song ->
                    song.setVideoId?.takeIf(String::isNotBlank)
                        ?: error("The source changed after removal; its final state could not be verified.")
                }
                if (afterOrder == beforeOrder.filterNot { it in removedIds } && recordHistory) {
                    DesktopPlaylistHistory.recordRemoved(
                        playlistId = source.playlistId,
                        playlistTitle = source.playlistTitle,
                        tracks = historyTracks,
                        beforeOrder = beforeOrder,
                        afterOrder = afterOrder,
                    ).onFailure { failure ->
                        DesktopTrackLog.log("playlist history: could not record moved source tracks: ${failure.message}")
                    }
                } else if (afterOrder != beforeOrder.filterNot { it in removedIds }) {
                    DesktopTrackLog.log("playlist history: source tracks were removed, but the remaining order changed concurrently; skipped the move's removal history record")
                }
                openedCollection?.takeIf { it.browseId == sourceBrowseId }?.let { open ->
                    openedCollection = open.copy(songs = after, continuation = null)
                }
                libraryStale = true
                DesktopPlaylistMoveEndpointSnapshot(
                    kind = DesktopPlaylistHistoryEndpointKind.ACCOUNT,
                    playlistId = source.playlistId,
                    playlistTitle = source.playlistTitle,
                    beforeOrder = beforeOrder,
                    afterOrder = afterOrder,
                    tracks = historyTracks,
                )
            }
        }
    }

    /** Adds to an account playlist and captures the destination entries for a single MOVE undo. */
    suspend fun addToAccountPlaylistForMove(
        playlistId: String,
        playlistTitle: String,
        selectedSongs: List<Song>,
    ): Result<DesktopPlaylistMoveEndpointSnapshot> = runCatching {
        val videoIds = selectedSongs.map(Song::videoId)
        check(videoIds.isNotEmpty() && videoIds.all(DesktopSearchClient::isVideoId)) {
            "Every moved track must be a YouTube Music track."
        }
        val browseId = "VL$" + playlistId
        val before = DesktopSearchClient.playlistEntries(browseId).getOrThrow()
        val beforeOrder = before.map { song ->
            song.setVideoId?.takeIf(String::isNotBlank)
                ?: error("The destination playlist has no stable entry IDs. No tracks were added.")
        }
        check(beforeOrder.size == beforeOrder.distinct().size) {
            "The destination playlist has duplicate entry IDs. No tracks were added."
        }
        val addedPairs = DesktopSearchClient.addToPlaylistEntries(playlistId, videoIds).getOrThrow()
        val addedIds = addedPairs.map { it.second }
        check(addedPairs.size == videoIds.size &&
            addedIds.all(String::isNotBlank) &&
            addedIds.size == addedIds.distinct().size &&
            addedPairs.groupingBy { it.first }.eachCount() == videoIds.groupingBy { it }.eachCount()
        ) {
            "YouTube did not confirm every added playlist entry. The source playlist was left untouched; refresh the destination."
        }
        val after = DesktopSearchClient.playlistEntries(browseId).getOrThrow()
        val afterOrder = after.map { song ->
            song.setVideoId?.takeIf(String::isNotBlank)
                ?: error("The destination changed after adding tracks. The source was left untouched; refresh the destination.")
        }
        val addedSet = addedIds.toSet()
        check(afterOrder.size == afterOrder.distinct().size &&
            afterOrder.filterNot { it in addedSet } == beforeOrder &&
            addedSet.all { it in afterOrder }
        ) {
            "The destination playlist changed while tracks were being added. The source was left untouched; refresh the destination."
        }
        val afterById = after.associateBy { it.setVideoId }
        val historyTracks = addedPairs.map { (videoId, entryId) ->
            val song = afterById[entryId]?.takeIf { it.videoId == videoId }
                ?: error("YouTube's new playlist entries could not be identified safely. The source was left untouched.")
            DesktopPlaylistHistoryTrack(
                entryId = entryId,
                videoId = videoId,
                title = song.title,
                artist = song.artist,
            )
        }
        openedCollection?.takeIf { it.browseId == browseId }?.let { open ->
            openedCollection = open.copy(songs = after, continuation = null)
        }
        libraryStale = true
        DesktopPlaylistMoveEndpointSnapshot(
            kind = DesktopPlaylistHistoryEndpointKind.ACCOUNT,
            playlistId = playlistId,
            playlistTitle = playlistTitle,
            beforeOrder = beforeOrder,
            afterOrder = afterOrder,
            tracks = historyTracks,
        )
    }

    fun recordCompletedPlaylistMove(
        source: DesktopPlaylistMoveEndpointSnapshot,
        destination: DesktopPlaylistMoveEndpointSnapshot,
        movedSongs: List<Song>,
    ): Result<Unit> {
        val move = DesktopPlaylistHistoryMove(
            sourceKind = source.kind,
            sourcePlaylistId = source.playlistId,
            sourcePlaylistTitle = source.playlistTitle,
            destinationKind = destination.kind,
            destinationPlaylistId = destination.playlistId,
            destinationPlaylistTitle = destination.playlistTitle,
            sourceBeforeOrder = source.beforeOrder,
            sourceAfterOrder = source.afterOrder,
            sourceTracks = if (source.kind == DesktopPlaylistHistoryEndpointKind.ACCOUNT) source.tracks else emptyList(),
            sourceBeforeSnapshot = source.beforeLocalSnapshot,
            sourceAfterSnapshot = source.afterLocalSnapshot,
            destinationBeforeOrder = destination.beforeOrder,
            destinationAfterOrder = destination.afterOrder,
            destinationTracks = if (destination.kind == DesktopPlaylistHistoryEndpointKind.ACCOUNT) destination.tracks else emptyList(),
            destinationBeforeSnapshot = destination.beforeLocalSnapshot,
            destinationAfterSnapshot = destination.afterLocalSnapshot,
        )
        val movedTrackSnapshots = source.tracks.ifEmpty {
            movedSongs.mapIndexed { index, song ->
                DesktopPlaylistHistoryTrack(
                    entryId = "move-$index",
                    videoId = song.videoId,
                    title = song.title,
                    artist = song.artist,
                )
            }
        }
        return DesktopPlaylistHistory.recordMove(move, movedTrackSnapshots)
    }

    /** A drag from an owned account playlist can be moved; other sources remain copy-only. */
    fun addSongsToAccountPlaylist(playlist: ShelfItem, payload: DesktopSongDragPayload) {
        val browseId = playlist.browseId ?: return
        val destinationId = browseId.removePrefix("VL")
        val droppedSongs = payload.songs
        val source = payload.source
        if (droppedSongs.isEmpty()) return
        if (source?.kind == DesktopPlaylistDragSourceKind.ACCOUNT && source.playlistId == destinationId) {
            DesktopPlayerHost.showMessage("Those tracks are already in ${playlist.title}")
            return
        }
        val videoIds = droppedSongs.map(Song::videoId).filter(DesktopSearchClient::isVideoId)
        if (videoIds.isEmpty()) {
            DesktopPlayerHost.showMessage("Only YouTube Music tracks can be added to an account playlist")
            return
        }
        if (deferUntilLibraryRestored { addSongsToAccountPlaylist(playlist, payload) }) return
        val canMove = source != null && videoIds.size == droppedSongs.size
        DesktopPlayerHost.showMessage(
            if (canMove) "Moving ${videoIds.size} songs to ${playlist.title}…"
            else "Adding ${videoIds.size} songs to ${playlist.title}…",
        )
        scope.launch {
            if (!canMove || source == null) {
                addToAccountPlaylistWithHistory(
                    playlistId = destinationId,
                    playlistTitle = playlist.title,
                    selectedSongs = droppedSongs,
                ).onSuccess {
                    closePlaylistDialogs()
                    DesktopSongSelection.clear()
                    libraryStale = true
                    DesktopPlayerHost.showMessage("Added ${videoIds.size} songs to ${playlist.title}")
                }.onFailure { failure ->
                    DesktopTrackLog.log("playlist: drag-add failed for $browseId: ${failure.message}")
                    DesktopPlayerHost.showMessage(failure.message ?: "Could not add to ${playlist.title}")
                }
                return@launch
            }

            val destinationResult = addToAccountPlaylistForMove(destinationId, playlist.title, droppedSongs)
            if (destinationResult.isFailure) {
                val failure = destinationResult.exceptionOrNull()
                DesktopTrackLog.log("playlist: move destination failed for $browseId: ${failure?.message}")
                DesktopPlayerHost.showMessage(failure?.message ?: "Could not add to ${playlist.title}")
                return@launch
            }
            val destinationSnapshot = destinationResult.getOrThrow()
            val sourceResult = removeDraggedSongsFromSource(source, recordHistory = false)
            if (sourceResult.isFailure) {
                val failure = sourceResult.exceptionOrNull()
                DesktopTrackLog.log("playlist move: destination updated but source removal failed: ${failure?.message}")
                DesktopPlaylistHistory.recordAdded(
                    playlistId = destinationSnapshot.playlistId,
                    playlistTitle = destinationSnapshot.playlistTitle,
                    tracks = destinationSnapshot.tracks,
                    beforeOrder = destinationSnapshot.beforeOrder,
                    afterOrder = destinationSnapshot.afterOrder,
                )
                DesktopPlayerHost.showMessage(
                    "Added ${videoIds.size} songs to ${playlist.title}, but could not remove them from ${source.playlistTitle}. They remain in both playlists.",
                )
                return@launch
            }
            recordCompletedPlaylistMove(sourceResult.getOrThrow(), destinationSnapshot, droppedSongs)
                .onFailure { failure ->
                    DesktopTrackLog.log("playlist move: could not record the completed move: ${failure.message}")
                }
            DesktopSongSelection.clear()
            DesktopPlayerHost.showMessage(
                "Moved ${videoIds.size} songs from ${source.playlistTitle} to ${playlist.title}. Undo is available in either playlist.",
            )
        }
    }

    /** Local-to-local moves save both lists in one update; cross-boundary moves verify destination first. */
    /** Moves tracks between local and remote playlists without writing two unrelated history rows. */
    fun addSongsToLocalPlaylist(playlist: DesktopPlaylist, payload: DesktopSongDragPayload) {
        val droppedSongs = payload.songs
        val source = payload.source
        if (droppedSongs.isEmpty()) return
        if (source?.kind == DesktopPlaylistDragSourceKind.LOCAL && source.playlistId == playlist.id) {
            DesktopPlayerHost.showMessage("Those tracks are already in ${playlist.title}")
            return
        }
        if (deferUntilLibraryRestored { addSongsToLocalPlaylist(playlist, payload) }) return

        if (source?.kind == DesktopPlaylistDragSourceKind.LOCAL) {
            val beforeSource = playlists.firstOrNull { it.id == source.playlistId }
            val beforeDestination = playlists.firstOrNull { it.id == playlist.id }
            if (beforeSource == null || beforeDestination == null) {
                DesktopPlayerHost.showMessage("The source or destination playlist no longer exists. Nothing was moved.")
                return
            }
            val updated = moveLocalPlaylistDragEntries(playlists, source, playlist.id, droppedSongs)
            if (updated == null) {
                DesktopPlayerHost.showMessage("The source or destination playlist changed. Nothing was moved.")
                return
            }
            val afterSource = updated.firstOrNull { it.id == source.playlistId } ?: return
            val afterDestination = updated.firstOrNull { it.id == playlist.id } ?: return
            runCatching { persistence.savePlaylists(updated) }
                .onFailure { failure ->
                    DesktopTrackLog.log("playlist move: local transaction failed: ${failure.message}")
                    DesktopPlayerHost.showMessage("Could not save the playlist move: ${failure.message ?: "storage error"}")
                }
                .onSuccess {
                    playlists = updated
                    listOf(source.playlistId, playlist.id).forEach { id ->
                        openedCollection?.takeIf { it.browseId == id }?.let { open ->
                            val saved = updated.firstOrNull { it.id == id }?.songs.orEmpty()
                            openedCollection = open.copy(songs = saved, continuation = null)
                        }
                    }
                    val sourceSnapshot = DesktopPlaylistMoveEndpointSnapshot(
                        kind = DesktopPlaylistHistoryEndpointKind.LOCAL,
                        playlistId = source.playlistId,
                        playlistTitle = beforeSource.title,
                        tracks = source.entries.map { entry ->
                            val index = entry.localIndex ?: error("The local source entry is incomplete.")
                            DesktopPlaylistHistoryTrack(
                                "local-$index",
                                entry.song.videoId,
                                entry.song.title,
                                entry.song.artist,
                            )
                        },
                        beforeLocalSnapshot = persistence.encodePlaylistSnapshot(beforeSource),
                        afterLocalSnapshot = persistence.encodePlaylistSnapshot(afterSource),
                    )
                    val destinationSnapshot = DesktopPlaylistMoveEndpointSnapshot(
                        kind = DesktopPlaylistHistoryEndpointKind.LOCAL,
                        playlistId = playlist.id,
                        playlistTitle = beforeDestination.title,
                        beforeLocalSnapshot = persistence.encodePlaylistSnapshot(beforeDestination),
                        afterLocalSnapshot = persistence.encodePlaylistSnapshot(afterDestination),
                    )
                    recordCompletedPlaylistMove(sourceSnapshot, destinationSnapshot, droppedSongs)
                        .onFailure { failure ->
                            DesktopTrackLog.log("playlist move: could not record local move: ${failure.message}")
                        }
                    DesktopPlayerHost.showMessage(
                        "Moved ${droppedSongs.size} songs from ${source.playlistTitle} to ${playlist.title}. Undo is available in either playlist.",
                    )
                }
            return
        }

        val currentDestination = playlists.firstOrNull { it.id == playlist.id }
        if (currentDestination == null) {
            DesktopPlayerHost.showMessage("The destination playlist no longer exists. Nothing was added.")
            return
        }
        val updatedDestination = currentDestination.copy(songs = currentDestination.songs + droppedSongs)
        val updatedPlaylists = playlists.map { current ->
            if (current.id == playlist.id) updatedDestination else current
        }
        val saved = runCatching { persistence.savePlaylists(updatedPlaylists) }
        if (saved.isFailure) {
            DesktopPlayerHost.showMessage("Could not save tracks to ${playlist.title}: ${saved.exceptionOrNull()?.message ?: "storage error"}")
            return
        }
        playlists = updatedPlaylists
        openedCollection?.takeIf { it.browseId == playlist.id }?.let { open ->
            openedCollection = open.copy(songs = updatedDestination.songs, continuation = null)
        }

        if (source?.kind == DesktopPlaylistDragSourceKind.ACCOUNT) {
            val destinationSnapshot = DesktopPlaylistMoveEndpointSnapshot(
                kind = DesktopPlaylistHistoryEndpointKind.LOCAL,
                playlistId = playlist.id,
                playlistTitle = playlist.title,
                beforeLocalSnapshot = persistence.encodePlaylistSnapshot(currentDestination),
                afterLocalSnapshot = persistence.encodePlaylistSnapshot(updatedDestination),
            )
            scope.launch {
                val sourceResult = removeDraggedSongsFromSource(source, recordHistory = false)
                if (sourceResult.isFailure) {
                    val reason = sourceResult.exceptionOrNull()?.message ?: "the source could not be verified"
                    DesktopTrackLog.log("playlist move: local destination saved but account source removal failed: $reason")
                    DesktopPlayerHost.showMessage(
                        "Added ${droppedSongs.size} songs to ${playlist.title}, but could not remove them from ${source.playlistTitle}. They remain in both playlists.",
                    )
                } else {
                    recordCompletedPlaylistMove(sourceResult.getOrThrow(), destinationSnapshot, droppedSongs)
                        .onFailure { failure ->
                            DesktopTrackLog.log("playlist move: could not record account-to-local move: ${failure.message}")
                        }
                    DesktopPlayerHost.showMessage(
                        "Moved ${droppedSongs.size} songs from ${source.playlistTitle} to ${playlist.title}. Undo is available in either playlist.",
                    )
                }
            }
        } else {
            DesktopPlayerHost.showMessage("Added ${droppedSongs.size} songs to ${playlist.title}")
        }
    }

    /** Restores both ends of a playlist move; safe to retry after partial network completion. */
    suspend fun undoPlaylistMove(entry: DesktopPlaylistHistoryEntry): Result<Unit> = runCatching {
        val move = entry.move ?: error("This move is missing its source and destination snapshots.")

        fun decodeLocal(id: String, snapshot: String?, label: String): DesktopPlaylist {
            val restored = persistence.decodePlaylistSnapshot(snapshot.orEmpty())
                ?: error("The saved $label playlist snapshot could not be read.")
            check(restored.id == id) { "The saved $label playlist snapshot belongs to another playlist." }
            return restored
        }

        fun currentLocal(id: String, label: String): DesktopPlaylist =
            playlists.firstOrNull { it.id == id } ?: error("The $label playlist no longer exists.")

        val sourceLocalBefore = if (move.sourceKind == DesktopPlaylistHistoryEndpointKind.LOCAL) {
            decodeLocal(move.sourcePlaylistId, move.sourceBeforeSnapshot, "source")
        } else null
        val sourceLocalAfter = if (move.sourceKind == DesktopPlaylistHistoryEndpointKind.LOCAL) {
            decodeLocal(move.sourcePlaylistId, move.sourceAfterSnapshot, "source")
        } else null
        val destinationLocalBefore = if (move.destinationKind == DesktopPlaylistHistoryEndpointKind.LOCAL) {
            decodeLocal(move.destinationPlaylistId, move.destinationBeforeSnapshot, "destination")
        } else null
        val destinationLocalAfter = if (move.destinationKind == DesktopPlaylistHistoryEndpointKind.LOCAL) {
            decodeLocal(move.destinationPlaylistId, move.destinationAfterSnapshot, "destination")
        } else null

        val sourceLocalNeedsRestore = if (sourceLocalBefore != null && sourceLocalAfter != null) {
            val current = persistence.encodePlaylistSnapshot(currentLocal(move.sourcePlaylistId, "source"))
            when (current) {
                persistence.encodePlaylistSnapshot(sourceLocalBefore) -> false
                persistence.encodePlaylistSnapshot(sourceLocalAfter) -> true
                else -> error("The source playlist changed after the move. Nothing was undone.")
            }
        } else false
        val destinationLocalNeedsRestore = if (destinationLocalBefore != null && destinationLocalAfter != null) {
            val current = persistence.encodePlaylistSnapshot(currentLocal(move.destinationPlaylistId, "destination"))
            when (current) {
                persistence.encodePlaylistSnapshot(destinationLocalBefore) -> false
                persistence.encodePlaylistSnapshot(destinationLocalAfter) -> true
                else -> error("The destination playlist changed after the move. Nothing was undone.")
            }
        } else false

        // Preflight the account destination before restoring anything to the source.
        var destinationRows: List<Song>? = null
        var destinationRemovalPairs: List<Pair<String, String>> = emptyList()
        if (move.destinationKind == DesktopPlaylistHistoryEndpointKind.ACCOUNT) {
            destinationRows = DesktopSearchClient.playlistEntries("VL$" + move.destinationPlaylistId).getOrThrow()
            destinationRemovalPairs = planAccountPlaylistMoveDestinationRemoval(
                destinationBeforeOrder = move.destinationBeforeOrder,
                destinationAfterOrder = move.destinationAfterOrder,
                destinationTracks = move.destinationTracks,
                currentSongs = destinationRows!!,
            ) ?: error("The destination playlist changed outside BitChord. Nothing was undone.")
        }

        // Restore the account source first. Missing entries are appended, then moved back
        // to their exact former positions. The plan can resume an interrupted partial add.
        var sourceRows: List<Song>? = null
        if (move.sourceKind == DesktopPlaylistHistoryEndpointKind.ACCOUNT) {
            sourceRows = DesktopSearchClient.playlistEntries("VL$" + move.sourcePlaylistId).getOrThrow()
            var plan = planAccountPlaylistMoveSourceRestore(
                sourceBeforeOrder = move.sourceBeforeOrder,
                sourceAfterOrder = move.sourceAfterOrder,
                sourceTracks = move.sourceTracks,
                currentSongs = sourceRows!!,
            ) ?: error("The source playlist changed outside BitChord. Nothing was undone.")

            if (plan.missingTracks.isNotEmpty()) {
                val added = DesktopSearchClient.addToPlaylistEntries(
                    move.sourcePlaylistId,
                    plan.missingTracks.map(DesktopPlaylistHistoryTrack::videoId),
                ).getOrThrow()
                check(added.size == plan.missingTracks.size &&
                    added.map { it.second }.all(String::isNotBlank) &&
                    added.map { it.second }.distinct().size == added.size &&
                    added.groupingBy { it.first }.eachCount() ==
                        plan.missingTracks.groupingBy(DesktopPlaylistHistoryTrack::videoId).eachCount()
                ) {
                    "YouTube did not confirm all restored source tracks. The destination was left untouched; retry Undo to finish."
                }
                sourceRows = DesktopSearchClient.playlistEntries("VL$" + move.sourcePlaylistId).getOrThrow()
                plan = planAccountPlaylistMoveSourceRestore(
                    sourceBeforeOrder = move.sourceBeforeOrder,
                    sourceAfterOrder = move.sourceAfterOrder,
                    sourceTracks = move.sourceTracks,
                    currentSongs = sourceRows!!,
                ) ?: error("The restored source tracks could not be identified safely. The destination was left untouched; retry Undo.")
                check(plan.missingTracks.isEmpty()) {
                    "Some source tracks are still missing. The destination was left untouched; retry Undo to finish."
                }
            }

            val targetOrder = plan.targetOrder
                ?: error("The original source order could not be reconstructed safely.")
            val currentOrder = sourceRows!!.map { it.setVideoId.orEmpty() }
            if (currentOrder != targetOrder) {
                DesktopSearchClient.reorderPlaylist(move.sourcePlaylistId, currentOrder, targetOrder).getOrThrow()
                sourceRows = DesktopSearchClient.playlistEntries("VL$" + move.sourcePlaylistId).getOrThrow()
                val confirmed = sourceRows!!.map { song ->
                    song.setVideoId?.takeIf(String::isNotBlank)
                        ?: error("The restored source playlist could not be verified.")
                }
                check(confirmed == targetOrder) {
                    "BitChord could not confirm the restored source order. The destination was left untouched; retry Undo."
                }
            }
        }

        // A local source is restored before a remote destination is touched.
        if (sourceLocalNeedsRestore && sourceLocalBefore != null) {
            val updated = playlists.map { current ->
                if (current.id == move.sourcePlaylistId) sourceLocalBefore else current
            }
            persistence.savePlaylists(updated)
            playlists = updated
        }

        // Remove only the exact remaining destination entries created by this move.
        if (move.destinationKind == DesktopPlaylistHistoryEndpointKind.ACCOUNT) {
            if (destinationRemovalPairs.isNotEmpty()) {
                DesktopSearchClient.removeFromPlaylist(move.destinationPlaylistId, destinationRemovalPairs).getOrThrow()
                destinationRows = DesktopSearchClient.playlistEntries("VL$" + move.destinationPlaylistId).getOrThrow()
            }
            val confirmed = destinationRows!!.map { song ->
                song.setVideoId?.takeIf(String::isNotBlank)
                    ?: error("The restored destination playlist could not be verified.")
            }
            check(confirmed == move.destinationBeforeOrder) {
                "BitChord could not confirm the destination rollback. Retry Undo to finish."
            }
        }

        // A local destination is changed only after the source has been restored.
        if (destinationLocalNeedsRestore && destinationLocalBefore != null) {
            val updated = playlists.map { current ->
                if (current.id == move.destinationPlaylistId) destinationLocalBefore else current
            }
            persistence.savePlaylists(updated)
            playlists = updated
        }

        sourceRows?.let { rows ->
            openedCollection?.takeIf { it.browseId == "VL$" + move.sourcePlaylistId }?.let { open ->
                openedCollection = open.copy(songs = rows, continuation = null)
            }
        }
        destinationRows?.let { rows ->
            openedCollection?.takeIf { it.browseId == "VL$" + move.destinationPlaylistId }?.let { open ->
                openedCollection = open.copy(songs = rows, continuation = null)
            }
        }
        if (move.sourceKind == DesktopPlaylistHistoryEndpointKind.LOCAL) {
            openedCollection?.takeIf { it.browseId == move.sourcePlaylistId }?.let { open ->
                openedCollection = open.copy(
                    songs = playlists.firstOrNull { it.id == move.sourcePlaylistId }?.songs.orEmpty(),
                    continuation = null,
                )
            }
        }
        if (move.destinationKind == DesktopPlaylistHistoryEndpointKind.LOCAL) {
            openedCollection?.takeIf { it.browseId == move.destinationPlaylistId }?.let { open ->
                openedCollection = open.copy(
                    songs = playlists.firstOrNull { it.id == move.destinationPlaylistId }?.songs.orEmpty(),
                    continuation = null,
                )
            }
        }
        libraryStale = true
    }

    playbackEngine = playbackService.engine
    // Party reconciliation stays alive in tray/PiP; there is never a second PartySync on restore.
    val partySync = playbackService.partySync
    fun togglePlayPauseFromUser() {
        if (playbackService.deferUntilRestored { togglePlayPauseFromUser() }) return
        if (PhoneConnectController.remote.value.active) {
            PhoneConnectController.togglePlayPause()
            return
        }
        if (partySync.handleLockedPlayPause()) return
        if (playbackEngine.state.value.song == null) {
            playCurrent()
        } else {
            playbackEngine.togglePlayPause()
            partySync.onLocalIntent()
        }
    }
    fun playFromUser() {
        if (playbackService.deferUntilRestored { playFromUser() }) return
        if (PhoneConnectController.remote.value.active) {
            PhoneConnectController.play()
            return
        }
        if (DesktopListenTogether.state.value.controlsLocked) {
            if (!playbackEngine.state.value.isPlaying) partySync.handleLockedPlayPause()
            return
        }
        if (playbackEngine.state.value.song == null) {
            playCurrent()
        } else {
            playbackEngine.play()
            partySync.onLocalIntent()
        }
    }
    fun pauseFromUser() {
        if (playbackService.deferUntilRestored { pauseFromUser() }) return
        if (PhoneConnectController.remote.value.active) {
            PhoneConnectController.pause()
            return
        }
        if (DesktopListenTogether.state.value.controlsLocked) {
            if (playbackEngine.state.value.isPlaying) partySync.handleLockedPlayPause()
            return
        }
        playbackEngine.pause()
        partySync.onLocalIntent()
    }
    SideEffect {
        playbackService.shuffleState.value = shuffle
        playbackService.repeatState.value = repeatMode.name
        playbackService.rateState.value = playbackSpeed
    }
    // The main UI contributes richer queue/party actions only while it is mounted. On tray/PiP
    // the process playback service owns the callbacks and does not retain this composition.
    DisposableEffect(playbackService, partySync) {
        val callbacks = DesktopPlaybackService.UiCallbacks(
            onEnded = {
                selectedSong?.let(DesktopScrobbling::onPlaybackEnded)
                if (DesktopSleepTimer.afterTrack.value) {
                    DesktopSleepTimer.cancel()
                } else if (repeatMode == DesktopRepeatMode.ONE) {
                    val song = selectedSong
                    if (song != null && liveQueue.current?.videoId == song.videoId) playCurrent()
                    else song?.let { startSong(it, true) }
                } else playNext()
            },
            onCrossfaded = { song ->
                scope.launch {
                    liveQueue = liveQueue.afterHandoffTo(song.videoId)
                    saveQueue()
                    selectedSong = song
                    history = (listOf(song) + history.filterNot { it.videoId == song.videoId }).take(50)
                    persistence.saveHistory(history)
                    DesktopScrobbling.updateNowPlaying(song)
                    partySyncHolder[0]?.onLocalIntent()
                }
            },
            onPlay = ::playFromUser,
            onPause = ::pauseFromUser,
            onPlayPause = ::togglePlayPauseFromUser,
            onNext = ::playNext,
            onPrevious = ::playPrevious,
            onSeek = { positionMs ->
                if (!DesktopListenTogether.state.value.controlsLocked) {
                    playbackEngine.seekTo(positionMs)
                    partySync.onLocalIntent()
                }
            },
            onShuffleChanged = { enabled ->
                shuffle = enabled
                persistence.saveBoolean("shuffle", enabled)
            },
            onLoopStatusChanged = { status ->
                repeatMode = when (status) {
                    "Track" -> DesktopRepeatMode.ONE
                    "Playlist" -> DesktopRepeatMode.ALL
                    else -> DesktopRepeatMode.OFF
                }
                persistence.saveString("repeat_mode", repeatMode.name)
            },
            onRateChanged = { value ->
                playbackSpeed = value.toFloat().coerceIn(0.25f, 3.0f)
                persistence.saveString("playback_speed", playbackSpeed.toString())
            },
            onVolumeChanged = { value ->
                volume = value.toFloat().coerceIn(0.0f, 1.0f)
                persistence.saveString("volume", volume.toString())
            },
            onPartyAutoplay = {
                autoplayJob?.cancel()
                autoplayJob = null
                autoplaySeed = null
            },
            onLoadRemoteQueue = { tracks, index, positionMs, play, remoteRepeat ->
                val songs = DesktopQueue.adopt(liveQueue.songs, tracks.map { it.toDesktopConnectSong() })
                if (songs.isNotEmpty()) {
                    val safeIndex = index.coerceIn(songs.indices)
                    liveQueue = DesktopQueue(songs, safeIndex).trimmed()
                    preShuffleOrder = emptyList()
                    remoteRepeat?.let { mode ->
                        repeatMode = when (mode.uppercase()) {
                            "ONE" -> DesktopRepeatMode.ONE
                            "ALL" -> DesktopRepeatMode.ALL
                            else -> DesktopRepeatMode.OFF
                        }
                        persistence.saveString("repeat_mode", repeatMode.name)
                    }
                    liveQueue.current?.let { target ->
                        selectedSong = target
                        history = (listOf(target) + history.filterNot { it.videoId == target.videoId }).take(50)
                        playbackEngine.load(target, play, startAtMs = positionMs.coerceAtLeast(0L))
                        saveQueue()
                        persistence.saveHistory(history)
                        partySyncHolder[0]?.onLocalIntent(target.videoId)
                        scope.launch { DesktopScrobbling.updateNowPlaying(target) }
                    }
                }
            },
            onUpdateRemoteUpcoming = { tracks ->
                val updated = liveQueue.withPartyUpcoming(tracks.map { it.toDesktopConnectSong() })
                if (updated !== liveQueue) {
                    liveQueue = updated
                    saveQueue()
                }
            },
            onJumpToRemote = { videoId, index, positionMs, play ->
                val targetIndex = index?.takeIf { it in liveQueue.songs.indices && liveQueue.songs[it].videoId == videoId }
                    ?: liveQueue.songs.indices.firstOrNull { liveQueue.songs[it].videoId == videoId }
                if (targetIndex != null) {
                    liveQueue = liveQueue.copy(index = targetIndex)
                    liveQueue.current?.let { target ->
                        selectedSong = target
                        history = (listOf(target) + history.filterNot { it.videoId == target.videoId }).take(50)
                        playbackEngine.load(target, play, startAtMs = positionMs.coerceAtLeast(0L))
                        saveQueue()
                        persistence.saveHistory(history)
                        partySyncHolder[0]?.onLocalIntent(target.videoId)
                        scope.launch { DesktopScrobbling.updateNowPlaying(target) }
                    }
                }
            },
        )
        playbackService.attach(callbacks)
        onDispose { playbackService.detach(callbacks) }
    }

    LaunchedEffect(playbackSpeed) { playbackEngine.setPlaybackSpeed(playbackSpeed) }
    LaunchedEffect(volume) { playbackEngine.setVolume(volume) }
    LaunchedEffect(audioQuality) { playbackEngine.setAudioQuality(audioQuality.name) }
    LaunchedEffect(automixPerformance) {
        playbackEngine.setAutomixPerformance(automixPerformance)
    }
    LaunchedEffect(automixDuration) {
        playbackEngine.setAutomixPhraseBars(automixDuration.phraseBars)
    }
    // Every one of the seven settings renders the same curve, so they are collected together
    // rather than destructured — seven sources of one tuning is seven chances to read them in the
    // wrong order.
    val eqEnabled by DesktopEqualizerSettings.enabled.collectAsState()
    val eqMode by DesktopEqualizerSettings.mode.collectAsState()
    val eqToneX by DesktopEqualizerSettings.toneX.collectAsState()
    val eqToneY by DesktopEqualizerSettings.toneY.collectAsState()
    val eqFocused by DesktopEqualizerSettings.focused.collectAsState()
    val eqBalance by DesktopEqualizerSettings.balance.collectAsState()
    val eqBands by DesktopEqualizerSettings.bands.collectAsState()
    LaunchedEffect(eqEnabled, eqMode, eqToneX, eqToneY, eqFocused, eqBalance, eqBands) {
        playbackEngine.setEqualizer(eqEnabled, DesktopEqualizerSettings.curve(), eqBalance)
    }
    LaunchedEffect(spatialAudio, skipSilence, outputPrecision) {
        playbackEngine.setSpatialAudio(spatialAudio)
        playbackEngine.setSkipSilence(skipSilence)
        playbackEngine.setOutputPrecision(outputPrecision)
    }
    // Not while listening together, exactly as on the phone: a blend starts the next track early,
    // by a length this computer decides from its own copy of the audio, so every member would begin
    // the next song at a different moment and be dragged back by a correcting seek. The transition a
    // party shares is the plain one. The settings themselves are left alone and come back after.
    val inParty = partyState.inParty
    LaunchedEffect(automix, crossfadeSeconds, inParty, sleepAfterTrack, audioQuality, selectedSong?.videoId, queue, liveQueue.index, shuffle, repeatMode) {
        playbackEngine.setAutomixEnabled(automix && !inParty)
        playbackEngine.setCrossfadeSeconds(if (inParty) 0 else crossfadeSeconds)
        // Exactly what Next would play, so a crossfade can never blend into anything else. Shuffle
        // is already the queue's order; picking "the first track that is not this one" under it
        // blended into a song from history whenever the current one was not at the top.
        // Repeat-one prepares nothing: the track ends and [onEnded] starts it again, rather than
        // blending into the next one.
        val next = selectedSong
            ?.takeIf { repeatMode != DesktopRepeatMode.ONE && !inParty && !sleepAfterTrack }
            ?.let { liveQueue.followingFor(it.videoId, repeatAll = repeatMode == DesktopRepeatMode.ALL) }
        playbackEngine.prepareNext(next)
    }
    // Topped up on every track change, the way Android does it, rather than only once the queue has
    // run dry.
    LaunchedEffect(selectedSong?.videoId, autoplay, repeatMode) {
        loadAutoplaySongs()
    }
    // Retry only while genuinely playing with no following track and no request already running.
    LaunchedEffect(selectedSong?.videoId, autoplay, repeatMode, activeAccountId, activeProfileId) {
        var retry = 0
        while (currentCoroutineContext().isActive) {
            delay(15_000)
            val current = selectedSong ?: continue
            val snapshot = playbackEngine.state.value
            val party = DesktopListenTogether.state.value
            if (!snapshot.isPlaying || snapshot.isLoading || snapshot.awaitingAudio) continue
            if (!DesktopAutoplay.queueNeedsRefresh(
                    DesktopAutoplay.enabled(party, autoplay), repeatMode == DesktopRepeatMode.ALL,
                    liveQueue.index, liveQueue.songs.size, autoplayJob?.isActive == true)) continue
            val earlier = (history + liveQueue.songs.take(liveQueue.index.coerceAtLeast(0)))
                .asReversed().distinctBy(Song::videoId).filter { it.videoId != current.videoId }
            val seed = earlier.getOrNull(if (earlier.isEmpty()) 0 else retry++ % earlier.size)
            autoplaySeed = null
            loadAutoplaySongs(seedOverride = seed)
        }
    }
    val partyAutoplaySupplier = DesktopAutoplay.supplierId(partyState)
    LaunchedEffect(
        partyState.code,
        partyState.playback.autoplayEnabled,
        partyAutoplaySupplier,
    ) {
        if (partyState.inParty &&
            partyState.playback.autoplayEnabled &&
            partyAutoplaySupplier == partyState.you?.memberId
        ) {
            autoplayJob?.cancel()
            autoplayJob = null
            autoplaySeed = null
            loadAutoplaySongs()
        }
    }
    LaunchedEffect(liveQueue.songs.size, liveQueue.index, partyState.queue.seq) {
        val currentId = selectedSong?.videoId
        val shouldRefresh = DesktopAutoplay.queueNeedsRefresh(
            enabled = DesktopAutoplay.enabled(partyState, autoplay),
            repeatAll = repeatMode == DesktopRepeatMode.ALL,
            currentIndex = liveQueue.index,
            itemCount = liveQueue.songs.size,
            loadInProgress = autoplayJob?.isActive == true,
        )
        // Only re-arm a seed that has already been attempted. The track-change effect above owns
        // the initial load; this effect owns later local or server queue edits that expose a tail.
        if (shouldRefresh && currentId != null && autoplaySeed == currentId) {
            autoplayJob = null
            autoplaySeed = null
            loadAutoplaySongs()
        }
    }
    LaunchedEffect(Unit) {
        while (currentCoroutineContext().isActive) {
            delay(1_000L)
            if (DesktopSleepTimer.isExpired()) {
                DesktopSleepTimer.cancel()
                playbackEngine.pause()
            }
        }
    }
    val playbackPresentation = remember(playbackEngine) { playbackEngine.state.presentationStates() }
    val localPlayback by playbackPresentation.collectAsState(initial = DesktopPlaybackState())
    val phoneRemote by PhoneConnectController.remote.collectAsState()
    val playback = if (phoneRemote.active) {
        localPlayback.copy(
            song = phoneRemote.track?.toDesktopConnectSong() ?: localPlayback.song,
            isPlaying = phoneRemote.isPlaying,
            isLoading = phoneRemote.isLoading,
            awaitingAudio = phoneRemote.buffering,
            positionMs = phoneRemote.estimatedPositionMs(),
            durationMs = phoneRemote.effectiveDurationMs(),
            volume = phoneRemote.volume,
        )
    } else {
        localPlayback
    }
    val playbackBuffering = playback.isLoading || (playback.isPlaying && playback.awaitingAudio)

    // The shared player reads the playhead off this one object, and only where it
    // draws it — see PlaybackPosition — so a tick never recomposes the player.
    val playerPosition = playbackService.position
    // Preferences change infrequently; the live playhead remains isolated in PlaybackPosition.
    val desktopAccentMode by DesktopAppearanceSettings.accentMode.collectAsState()
    val desktopReduceAnimation by DesktopAppearanceSettings.reduceAnimation.collectAsState()

    LaunchedEffect(phoneRemote.active, phoneRemote.track?.videoId, phoneRemote.queue, phoneRemote.queueIndex) {
        if (!phoneRemote.active) return@LaunchedEffect
        phoneRemote.track?.toDesktopConnectSong()?.let { remoteSong ->
            if (selectedSong?.videoId != remoteSong.videoId) {
                selectedSong = remoteSong
            }
        }
        if (phoneRemote.queue.isNotEmpty()) {
            val remoteSongs = phoneRemote.queue.map { it.toDesktopConnectSong() }
            val safeIdx = phoneRemote.queueIndex.coerceIn(0, remoteSongs.lastIndex)
            if (liveQueue.songs.map { it.videoId } != remoteSongs.map { it.videoId } || liveQueue.index != safeIdx) {
                liveQueue = DesktopQueue(remoteSongs, safeIdx)
            }
        }
    }
    LaunchedEffect(
        phoneRemote.active,
        phoneRemote.track?.videoId,
        phoneRemote.isPlaying,
        phoneRemote.isLoading,
        phoneRemote.buffering,
        phoneRemote.positionMs,
        phoneRemote.anchorMs,
        phoneRemote.durationMs,
        phoneRemote.clockOffsetMs,
    ) {
        if (!phoneRemote.active) return@LaunchedEffect
        fun reportLive(state: PhoneRemotePlaybackState) {
            playerPosition.report(
                positionMs = state.estimatedPositionMs(),
                isPlaying = state.isPlaying,
                advancing = state.isPlaying && !state.isLoading && !state.buffering,
            )
        }
        reportLive(phoneRemote)
        while (true) {
            val live = PhoneConnectController.remote.value
            if (!live.active || !live.isPlaying) break
            delay(250L)
            val updated = PhoneConnectController.remote.value
            if (!updated.active) break
            reportLive(updated)
        }
    }

    // Lyrics and motion artwork follow whatever is *playing*, not whatever page happens to be open.
    // This is where Android keeps it — `MainActivity`, keyed on the player's own track — so the
    // lookup starts the moment a track does and the panel is already populated by the time anyone
    // opens the player. Run from the player page instead, nothing was fetched until it was opened,
    // and a track half a minute in then showed a skeleton and arrived mid-song.
    val lyricsSession = playbackService.lyricsSession
    val lyricsSnapshot = lyricsSession.state
    val lyrics = lyricsSnapshot.result
    // The provider picked for this track in the player's lyrics drawer, if any.
    // Associate provider overrides with their song without relying on a main-window recomposition.
    var lyricsOnly by remember { mutableStateOf<Pair<String, String>?>(null) }
    val lyricsLoading = lyricsSnapshot.loading
    val lyricsError = lyricsSnapshot.error
    var canvas by remember { mutableStateOf<DesktopCanvasArtwork?>(null) }

    // Keep the request settings live; the actual lyrics collector is process-owned, so the
    // PiP and future tracks still receive lyrics after the main composition has been removed.
    SideEffect {
        playbackService.lyricsSettings.value = DesktopLyricsRequest(
            selectedSong, playback.durationMs, syncedLyrics, videoBetaEnabled,
            prioritizeSyllables, lyricsOn, lyricsOrder,
            lyricsOnly?.takeIf { it.first == selectedSong?.videoId }?.second,
        )
    }

    val canvasSong = selectedSong?.withDesktopPlayerMetadata(trackLinks)
    LaunchedEffect(canvasSong?.videoId, canvasSong?.albumName, canvasSong?.isVideo, animatedCanvas) {
        val current = canvasSong
        if (current == null || !animatedCanvas || current.isVideo) {
            canvas = null
            return@LaunchedEffect
        }
        // Paint what is already known before waiting on anything: re-opening the player on a track
        // resolved a minute ago should not go dark on its way back to the same clip.
        canvas = DesktopCanvasClient.cached(current)
        canvas = withContext(Dispatchers.IO) { DesktopCanvasClient.lookup(current) }
    }

    val nextQueueSong = liveQueue.songs.getOrNull(liveQueue.index + 1)
    LaunchedEffect(nextQueueSong?.videoId, animatedCanvas) {
        val upcoming = nextQueueSong ?: return@LaunchedEffect
        if (!animatedCanvas || upcoming.isVideo) return@LaunchedEffect
        delay(2_000L)
        withContext(Dispatchers.IO) { DesktopCanvasClient.prefetch(upcoming, warmMedia = true) }
    }


    LaunchedEffect(playback.song?.videoId, playback.isPlaying, playback.durationMs) {
        val snapshot = playbackEngine.state.value
        DesktopScrobbling.onPlaybackStateChanged(snapshot)
        DesktopWindowsMedia.publish(snapshot)
    }
    // Refetched on opening the page rather than cached for the session: the
    // point of it is that something played elsewhere shows up here.
    LaunchedEffect(destination, youtubeSignedIn, sessionRevision) {
        if (destination != DesktopDestination.HISTORY || !youtubeSignedIn) return@LaunchedEffect
        DesktopSearchClient.history().onSuccess { remoteHistory = it }
    }
    var miniPlayerMenuOpen by remember(
        selectedSong?.videoId, activeAccountId, activeProfileId, overlays.nowPlaying, oldTopPlayerEnabled,
    ) { mutableStateOf(false) }
    val needsPlayerTrackLinks = overlays.nowPlaying || miniPlayerMenuOpen
    LaunchedEffect(selectedSong?.videoId, needsPlayerTrackLinks, activeAccountId, activeProfileId) {
        trackLinks = null
        val current = selectedSong ?: return@LaunchedEffect
        if (!needsPlayerTrackLinks || !current.canFetchDesktopPlayerMetadata()) return@LaunchedEffect

        val needsCover = current.thumbnailUrl.isNullOrBlank()
        val needsCredits = current.artistId == null || current.albumId == null
        if (!needsCover && !needsCredits) return@LaunchedEffect
        val first = withTimeoutOrNull(PLAYER_METADATA_TIMEOUT_MS) {
            DesktopSearchClient.trackLinks(current.videoId).getOrNull()
        }
        trackLinks = first
        if (needsCover && first == null) {
            delay(750)
            trackLinks = withTimeoutOrNull(PLAYER_METADATA_TIMEOUT_MS) {
                DesktopSearchClient.trackLinks(current.videoId).getOrNull()
            }
        }
    }
    fun playerSongWithLinks(song: Song): Song = song.withDesktopPlayerMetadata(trackLinks)
    val discordRpcEnabled by DesktopDiscordRpc.enabled.collectAsState()
    // Re-publish when the setting is enabled and periodically while a track plays.
    // This sends the current track immediately after toggling on, retries transient failures,
    // and lets DesktopDiscordRpc notice a dead local socket and reconnect when Discord returns.
    LaunchedEffect(
        playback.song?.videoId,
        playback.isPlaying,
        playback.durationMs,
        playbackSpeed,
        discordRpcEnabled,
    ) {
        if (!playback.isPlaying || !discordRpcEnabled) {
            DesktopDiscordRpc.onPlaybackStateChanged(playbackEngine.state.value, playbackSpeed)
            return@LaunchedEffect
        }
        while (currentCoroutineContext().isActive) {
            DesktopDiscordRpc.refreshLocalClient()
            DesktopDiscordRpc.onPlaybackStateChanged(playbackEngine.state.value, playbackSpeed)
            delay(5_000L)
        }
    }
    // The account's own history on YouTube Music, which is what the home feed is built out of.
    DisposableEffect(playback.song?.videoId) {
        val leavingId = playback.song?.videoId
        val previous = playbackEngine.state.value.positionMs / 1_000
        onDispose { DesktopPlaybackTracker.onTrackChanged(previous, leavingId) }
    }
    LaunchedEffect(playback.song?.videoId, playback.isPlaying) {
        val songId = playback.song?.videoId ?: return@LaunchedEffect
        if (!playback.isPlaying) return@LaunchedEffect
        DesktopPlaybackTracker.onPlaying(songId)
        while (currentCoroutineContext().isActive) {
            delay(HISTORY_SAMPLE_MS)
            val snapshot = playbackEngine.state.value
            if (snapshot.song?.videoId != songId) break
            DesktopPlaybackTracker.onProgress(songId, snapshot.positionMs / 1_000)
        }
    }
    LaunchedEffect(playback.song?.videoId, playback.isPlaying) {
        val songId = playback.song?.videoId ?: return@LaunchedEffect
        if (!playback.isPlaying) return@LaunchedEffect
        var previousPosition = playbackEngine.state.value.positionMs
        var countedAsPlay = songId in statsCountedSongs
        while (currentCoroutineContext().isActive) {
            delay(STATS_SAMPLE_MS)
            val snapshot = playbackEngine.state.value
            if (!snapshot.isPlaying || snapshot.song?.videoId != songId) break
            val position = snapshot.positionMs
            val delta = (position - previousPosition).takeIf { it in 1L..STATS_MAX_DELTA_MS } ?: 0L
            if (delta > 0L) {
                val threshold = snapshot.durationMs.takeIf { it > 0L }?.let { minOf(it / 2L, SCROBBLE_THRESHOLD_MS) }
                    ?: SCROBBLE_THRESHOLD_MS
                val reachedThreshold = !countedAsPlay && position >= threshold
                DesktopListeningStats.record(snapshot.song, delta, reachedThreshold)
                if (reachedThreshold) {
                    countedAsPlay = true
                    statsCountedSongs = statsCountedSongs + songId
                }
                statsRevision++
            }
            previousPosition = position
        }
    }
    LaunchedEffect(Unit) {
        DesktopDriveBackup.init()
    }
    val listeningStatsRevision by DesktopListeningStats.revision.collectAsState()
    LaunchedEffect(statsRevision, listeningStatsRevision, replayPeriod, activeAccountId) {
        replaySummary = withContext(Dispatchers.IO) { DesktopListeningStats.summary(replayPeriod) }
    }
    DisposableEffect(playbackEngine) {
        // Drop screen callbacks eagerly. Global platform hosts must not hold this composition.
        onDispose {
            DesktopMusicVideo.stop()
            DesktopPlayerHost.clearWindowCallbacks()
        }
    }
    /** Opens an artist's page, from a card, a search row or the player's credit. */
    fun openArtist(browseId: String, name: String) {
        val target = DesktopArtistTarget(browseId, name)
        if (openedArtist == target && artistState is UiState.Success) return
        openedCollection = null
        openedBrowse = null
        openedLocalShelf = null
        overlays.replay = false
        overlays.settingsPage = null
        openedArtist = target
        artistPageBrowseId = null
        artistState = UiState.Loading
        artistReloads++
    }

    /** Opens a public YouTube channel page from a playlist's verified creator identity. */
    fun openPlaylistAuthor(browseId: String, name: String, avatarUrl: String?) {
        if (browseId.isBlank()) return
        openedArtist = null
        openedCollection = null
        openedLocalShelf = null
        selectedMoodGenre = null
        libraryShowAll = null
        overlays.replay = false
        overlays.settingsPage = null
        openedBrowse = DesktopBrowseTarget(
            browseId = browseId,
            title = name,
            params = null,
            profileAvatarUrl = avatarUrl,
            isProfile = true,
        )
        browseState = UiState.Loading
        browseReloads++
    }

    /**
     * The "…" menu for one row, wherever it is drawn.
     *
     * Built once so a row on Downloads or Local Music offers what the player's own "…" offers —
     * Android opens the same `SongActionsSheet` from every one of them.
     */
    fun removeHistorySong(song: Song) {
        scope.launch {
            val token = song.feedbackToken
            if (youtubeSignedIn) {
                if (token == null) {
                    DesktopPlayerHost.showMessage("This history item has no removal token")
                    return@launch
                }
                val removed = YtMusicRepository.removeFromHistory(token)
                if (removed.isFailure) {
                    DesktopPlayerHost.showMessage("Could not remove from history")
                    return@launch
                }
                YtMusicRepository.invalidateHistoryCache()
                remoteHistory = remoteHistory.filterNot { it.videoId == song.videoId }
            }
            playbackService.awaitRestored()
            history = history.filterNot { it.videoId == song.videoId }
            persistence.saveHistory(history)
        }
    }

    fun songActionsFor(song: Song) = DesktopSongActions(
        signedIn = youtubeSignedIn,
        disliked = song.videoId in dislikedIds,
        downloaded = downloads.any { it.videoId == song.videoId },
        downloadInProgress = song.videoId in downloadInProgress,
        sleepTimerMinutes = sleepTimerMinutes,
        sleepAfterTrack = sleepAfterTrack,
        onToggleDislike = ::toggleDislike,
        onAddToPlaylist = { playlistTarget = it },
        onDownload = ::downloadSong,
        onRemoveDownload = ::removeDownload,
        onStartRadio = ::startRadio,
        onPlayNext = ::playNext,
        onAddToQueue = ::addToQueue,
        onOpenAlbum = ::openAlbum,
        onOpenArtist = { id -> openArtist(id, song.artist) },
        onSleepTimer = { minutes ->
            if (minutes == null) DesktopSleepTimer.cancel() else DesktopSleepTimer.start(minutes)
        },
        onSleepAfterTrack = { DesktopSleepTimer.startAfterTrack() },
        onShare = ::shareSong,
        onRemoveHistory = if (destination == DesktopDestination.HISTORY) ::removeHistorySong else null,
    )

    /** The "…" a song row hangs off, built the same way on every page that offers one. */
    @Composable
    fun songMenu(song: Song, onRemoveFromPlaylist: (() -> Unit)? = null) = DesktopSongMenuAnchor(
        song = song,
        liked = song.videoId in likedIds,
        actions = songActionsFor(song).copy(
            onRemoveFromPlaylist = onRemoveFromPlaylist?.let { remove -> { _: Song -> remove() } },
        ),
        onToggleLike = { toggleLike(song) },
        onRevertToOriginal = null,
        onUpgradeQuality = null,
    )

    /** Replay counts artists by name, so the page has to be found from the name alone. */
    fun openArtistByName(name: String) {
        scope.launch {
            val match = DesktopSearchClient.search(name, SearchFilter.ARTISTS)
                .getOrDefault(emptyList())
                .filterIsInstance<SearchResult.Browse>()
                .map { it.item }
                .firstOrNull { it.browseId.isNotBlank() }
                ?: return@launch
            openArtist(match.browseId, match.title)
        }
    }

    LaunchedEffect(openedArtist, artistReloads) {
        val target = openedArtist ?: return@LaunchedEffect
        if (artistState !is UiState.Loading) return@LaunchedEffect
        DesktopSearchClient.artistPage(target.browseId).fold(
            onSuccess = {
                artistPageBrowseId = target.browseId
                artistState = UiState.Success(it)
            },
            onFailure = {
                artistPageBrowseId = target.browseId
                artistState = UiState.Error(it.message ?: "Could not open ${target.name}")
            },
        )
    }

    fun toggleSubscription(subscription: SubscriptionState) {
        val target = openedArtist ?: return
        val next = !subscription.subscribed
        // Painted before the network answers and put back if it refuses.
        artistState = (artistState as? UiState.Success)?.let { current ->
            UiState.Success(current.data.copy(subscription = subscription.copy(subscribed = next)))
        } ?: artistState
        scope.launch {
            DesktopSearchClient.setSubscribed(subscription.channelId, next).onFailure { failure ->
                DesktopTrackLog.log("subscription: ${target.name} failed: ${failure.message}")
                artistState = (artistState as? UiState.Success)?.let { current ->
                    UiState.Success(current.data.copy(subscription = subscription))
                } ?: artistState
            }
        }
    }

    /** A search hit or a recent search that is a page: an artist's own, or a collection's. */
    fun openBrowseItem(item: BrowseItem) {
        if (item.type == BrowseType.ARTIST) {
            openArtist(item.browseId, item.title)
        } else {
            openCollection(item.browseId, item)
        }
    }

    fun openBrowseShelf(browseId: String, title: String, params: String? = null) {
        openedArtist = null
        openedCollection = null
        openedLocalShelf = null
        selectedMoodGenre = null
        libraryShowAll = null
        overlays.replay = false
        overlays.settingsPage = null
        openedBrowse = DesktopBrowseTarget(browseId, title, params)
        browseState = UiState.Loading
        browseReloads++
    }

    fun openShelfDestination(shelf: HomeShelf) {
        val browseId = shelf.moreBrowseId
        if (browseId == null) {
            if (shelf.items.isEmpty()) return
            // Use the feed's actual items when it has no server-provided destination.
            // This keeps the heading useful without fabricating an Innertube browse id.
            openedArtist = null
            openedCollection = null
            openedBrowse = null
            selectedMoodGenre = null
            libraryShowAll = null
            overlays.replay = false
            overlays.settingsPage = null
            openedLocalShelf = shelf
            browseState = UiState.Success(listOf(shelf))
            browseReloads++
            return
        }
        openedLocalShelf = null
        val fallback = BrowseItem(
            browseId = browseId,
            title = shelf.title,
            subtitle = shelf.subtitle,
            thumbnailUrl = shelf.items.firstOrNull()?.thumbnailUrl,
            type = browseTypeOf(browseId),
        )
        when {
            browseTypeOf(browseId) == BrowseType.ARTIST -> openArtist(browseId, shelf.title)
            browseTypeOf(browseId) == BrowseType.ALBUM ||
                browseId.startsWith("VL") || browseId.startsWith("PL") ||
                browseId.startsWith("OLAK") -> openCollection(browseId, fallback)
            else -> openBrowseShelf(browseId, shelf.title, shelf.moreParams)
        }
    }

    fun openShelfItem(item: ShelfItem, shelfTitle: String? = null) {
        val videoId = item.videoId
        val browseId = item.browseId
        when {
            videoId != null -> {
                val source = shelfTitle?.let { DesktopQueueSource(it, PlaybackSourceType.HOME) }
                playSong(item.toSong(), source = source)
            }
            // An artist is a page of its own, not a list of tracks with a photograph on top.
            browseTypeOf(browseId.orEmpty()) == BrowseType.ARTIST ->
                openArtist(browseId!!, item.title)
            browseId != null -> openCollection(
                browseId = browseId,
                fallback = BrowseItem(
                    browseId = browseId,
                    title = item.title,
                    subtitle = item.subtitle,
                    thumbnailUrl = item.thumbnailUrl,
                    type = BrowseType.OTHER,
                ),
            )
        }
    }

    fun openMenu(song: Song) {
        if (DesktopSongSelection.isSelected(song)) {
            selectionContextMenuOpen = true
        } else {
            selectionContextMenuOpen = false
            pageMenu(song)
        }
    }

    /** What the phone records for a search hit: the thing picked, not the words typed to find it. */
    fun recordSongSearch(song: Song) = DesktopSearchHistory.record(
        SearchHistoryEntity(
            id = song.videoId,
            title = song.title,
            subtitle = song.artist,
            artworkUrl = song.thumbnailUrl,
            entityType = EntityType.TRACK,
        ),
    )

    fun recordBrowseSearch(item: BrowseItem) = DesktopSearchHistory.record(
        SearchHistoryEntity(
            id = item.browseId,
            title = item.title,
            subtitle = item.subtitle,
            artworkUrl = item.thumbnailUrl,
            entityType = when (item.type) {
                BrowseType.ALBUM -> EntityType.ALBUM
                BrowseType.ARTIST -> EntityType.ARTIST
                BrowseType.PLAYLIST -> EntityType.PLAYLIST
                else -> EntityType.TRACK
            },
        ),
    )

    /** Typing, from the page's field or the sidebar's: the typeahead follows, and an empty field goes back to recents. */
    fun editQuery(text: String) {
        searchJob?.cancel()
        searchSession.edit(text)
        searchSuggestions = emptyList()
        searchTypeahead = emptyList()
    }

    fun search() {
        val typedHit = searchTypeahead.firstNotNullOfOrNull { row ->
            when (row) {
                is SearchResult.TopTrack -> row.song
                is SearchResult.Track -> row.song
                else -> null
            }
        }
        val request = searchSession.submit() ?: return
        typedHit?.let(::recordSongSearch)
        searchJob?.cancel()
        overlays.settingsPage = null
        selectedMoodGenre = null
        openedArtist = null
        openedCollection = null
        destination = DesktopDestination.SEARCH
        searchSuggestions = emptyList()
        searchTypeahead = emptyList()
        searchFocusRequested = false
        searchScrollReset++
        searchJob = scope.launch {
            try {
                restoreAccount.await()
                val result = DesktopSearchClient.searchPage(request.query, request.filter)
                currentCoroutineContext().ensureActive()
                result.fold(
                    onSuccess = { page ->
                        val rows = page.rows
                        if (searchSession.complete(request, rows, page.continuation)) {
                            if (typedHit == null) rows.firstNotNullOfOrNull { row ->
                                when (row) {
                                    is SearchResult.TopTrack -> row.song
                                    is SearchResult.Track -> row.song
                                    else -> null
                                }
                            }?.let(::recordSongSearch)
                        }
                    },
                    onFailure = { searchSession.fail(request, it.message ?: "Search failed") },
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                searchSession.fail(request, failure.message ?: "Search failed")
            }
        }
    }

    /** Loads the continuation for the committed Search query; failed pages require an explicit retry. */
    fun loadMoreSearch(retry: Boolean = false) {
        val request = searchSession.beginMore(retry) ?: return
        searchJob?.cancel()
        searchJob = scope.launch {
            try {
                restoreAccount.await()
                val result = DesktopSearchClient.searchContinuation(request.token, request.filter)
                currentCoroutineContext().ensureActive()
                result.fold(
                    onSuccess = { page ->
                        searchSession.completeMore(
                            request = request,
                            results = page.rows,
                            nextContinuation = page.continuation,
                            identity = ::desktopSearchResultIdentity,
                        )
                    },
                    onFailure = { failure ->
                        searchSession.failMore(request, failure.message ?: "Could not load more results")
                    },
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                searchSession.failMore(request, failure.message ?: "Could not load more results")
            }
        }
    }

    /** The typeahead, one request behind the keystrokes rather than one per. */
    LaunchedEffect(query, searchTyping, searchRequestGeneration) {
        if (!searchTyping || query.isBlank()) {
            searchSuggestions = emptyList()
            return@LaunchedEffect
        }
        val requestedQuery = query
        val requestedGeneration = searchRequestGeneration
        delay(SUGGESTION_DEBOUNCE_MS)
        if (!searchTyping || query != requestedQuery) return@LaunchedEffect
        restoreAccount.await()
        val response = DesktopSearchClient.searchSuggestions(requestedQuery)
        currentCoroutineContext().ensureActive()
        response
            .onSuccess { if (searchTyping && query == requestedQuery && searchRequestGeneration == requestedGeneration) searchSuggestions = it }
            .onFailure { if (searchTyping && query == requestedQuery && searchRequestGeneration == requestedGeneration) searchSuggestions = emptyList() }
    }

    // Its own pass, on its own delay: a search costs far more than a completion, so it waits for a
    // longer pause in the typing rather than riding the same one.
    LaunchedEffect(query, searchTyping, searchRequestGeneration) {
        if (!searchTyping || query.isBlank()) {
            searchTypeahead = emptyList()
            return@LaunchedEffect
        }
        val requestedQuery = query
        val requestedGeneration = searchRequestGeneration
        delay(TYPEAHEAD_MEDIA_DEBOUNCE_MS)
        if (!searchTyping || query != requestedQuery) return@LaunchedEffect
        restoreAccount.await()
        val response = DesktopSearchClient.searchTypeahead(requestedQuery)
        currentCoroutineContext().ensureActive()
        response
            .onSuccess { if (searchTyping && query == requestedQuery && searchRequestGeneration == requestedGeneration) searchTypeahead = it.take(TYPEAHEAD_MEDIA_LIMIT) }
            .onFailure { if (searchTyping && query == requestedQuery && searchRequestGeneration == requestedGeneration) searchTypeahead = emptyList() }
    }

    fun runSearch(term: String) {
        editQuery(term)
        search()
    }

    fun releaseShortcutTextFocus() {
        focusManager.clearFocus()
        shortcutEditorFocused = false
        runCatching { shortcutRootFocusRequester.requestFocus() }
    }

    fun openQuickSearch() {
        if (overlays.quickSearch) return
        searchFocusRequested = false
        releaseShortcutTextFocus()
        quickSearchState.reset()
        quickSearchRestorePending = false
        overlays.quickSearch = true
    }

    fun dismissQuickSearch() {
        if (!overlays.quickSearch) return
        overlays.quickSearch = false
        quickSearchState.reset()
        quickSearchRestorePending = true
    }

    fun selectQuickSearchResult(result: SearchResult, keepOpen: Boolean) {
        if (!overlays.quickSearch || !quickSearchState.canPlay(result)) return
        when (result) {
            is SearchResult.Track, is SearchResult.TopTrack -> {
                val song = when (result) {
                    is SearchResult.Track -> result.song
                    is SearchResult.TopTrack -> result.song
                    else -> return
                }
                if (partyTrackChangeBlocked()) {
                    quickSearchState.playbackError("Only the party host can change playback")
                    return
                }
                recordSongSearch(song)
                playSong(song, source = DesktopQueueSource(DesktopStrings["search", "Search"], PlaybackSourceType.SEARCH))
            }
            is SearchResult.Browse -> {
                recordBrowseSearch(result.item)
                openBrowseItem(result.item)
            }
        }
        if (!keepOpen) dismissQuickSearch()
    }

    fun openQuickSearchInFullSearch(term: String) {
        val requested = term.trim()
        if (requested.isBlank() || !overlays.quickSearch) return
        // Close the palette first, then reuse the regular Search session and its existing request.
        dismissQuickSearch()
        searchFilter = SearchFilter.ALL
        runSearch(requested)
    }

    fun selectDestination(next: DesktopDestination) {
        val page = if (next == DesktopDestination.EXPLORE) DesktopDestination.SEARCH else next
        val alreadyOnSearch = destination == DesktopDestination.SEARCH && selectedMoodGenre == null &&
            openedArtist == null && openedCollection == null && openedBrowse == null && overlays.settingsPage == null
        if (page != DesktopDestination.SEARCH) releaseShortcutTextFocus()
        if (page == DesktopDestination.LIBRARY && libraryStale) {
            libraryStale = false
            reloadLibrary()
        }
        openedArtist = null
        openedCollection = null
        openedBrowse = null
        openedLocalShelf = null
        openedPlaylistFolderId = null
        overlays.replay = false
        overlays.settingsPage = null
        selectedMoodGenre = null
        libraryShowAll = null
        if (page == DesktopDestination.SEARCH) {
            if (!alreadyOnSearch) {
                searchJob?.cancel()
                searchSession.reset()
                searchSuggestions = emptyList()
                searchTypeahead = emptyList()
            }
            searchFocusRequested = true
        }
        // Coil's 32 MiB LRU is already bounded. Keep warm artwork across page switches;
        // full cache eviction belongs to explicit memory-pressure / hidden-window cleanup.
        destination = page
    }

    // Settings' search and scroll outlive a visit to one of its pages, and start over each time
    // Settings itself is opened.
    var settingsSession by remember { mutableStateOf(0) }
    var settingsQuery by remember(settingsSession) { mutableStateOf("") }
    val settingsScroll = remember(settingsSession) { DesktopSettingsScroll() }
    val settingsPageState = key(settingsSession) { rememberSaveableStateHolder() }
    // Keep the saveable UI state (not the full page data) for a small number of recently
    // visited destinations. This restores list/grid scroll positions without retaining an
    // unbounded number of page compositions or duplicating thousands of playlist rows.
    val pageSaveableStateHolder = rememberSaveableStateHolder()
    val pageSaveableStateUsage = remember { mutableStateListOf<String>() }

    /** Settings in place of the page — from the sidebar, the account switcher or the tray. */
    fun openSettings() {
        releaseShortcutTextFocus()
        overlays.nowPlaying = false
        if (overlays.settingsPage == null) settingsSession++
        overlays.settingsPage = DesktopSettingsPage.MAIN
    }

    fun openSettingsPage(page: DesktopSettingsPage) {
        // A focused search field disappears when a result opens a page. Return focus to the
        // shortcut host before that happens so Back and keyboard traversal work immediately.
        releaseShortcutTextFocus()
        overlays.settingsPage = page
    }
    // A tray Settings request remounts the main Window first, then opens a fresh settings page.
    val openSettingsRequest by DesktopWindowVisibility.settingsRequest.collectAsState()
    LaunchedEffect(openSettingsRequest) {
        if (openSettingsRequest != 0L) openSettings()
    }

    /** Folder shortcuts match the default sidebar order; Spotify uses its brand icon. */
    val libraryLinks = remember {
        listOf(
            LibraryLink(
                item = ShelfItem(
                    title = "History",
                    subtitle = "Recently played tracks",
                    thumbnailUrl = null,
                    videoId = null,
                    browseId = LOCAL_HISTORY_ID,
                ),
                icon = BitChordIcons.Clock,
            ),
            LibraryLink(
                item = ShelfItem(
                    title = DesktopStrings["downloads", "Downloads"],
                    subtitle = DesktopStrings["downloaded_songs", "Downloaded songs"],
                    thumbnailUrl = null,
                    videoId = null,
                    browseId = LOCAL_DOWNLOADS_ID,
                ),
                icon = DesktopIcons.Actions.Download,
            ),
            LibraryLink(
                item = ShelfItem(
                    title = DesktopStrings["local_music", "Local Music"],
                    subtitle = DesktopStrings["d_audio_files_on_this_computer", "Audio files on this computer"],
                    thumbnailUrl = null,
                    videoId = null,
                    browseId = LOCAL_MUSIC_ID,
                ),
                icon = DesktopIcons.Settings.Folder,
            ),
            LibraryLink(
                item = ShelfItem(
                    title = "Spotify",
                    subtitle = "Playlists and Liked Songs · plays via YouTube Music",
                    thumbnailUrl = null,
                    videoId = null,
                    browseId = SPOTIFY_LIBRARY_ID,
                ),
                icon = BitChordIcons.Library,
                logo = SharedUiRes.drawable.spotify_logo,
            ),
        )
    }

    /**
     * The Library's "On device" shelf: the playlists kept on this computer rather than on the
     * account — the desktop's counterpart of the phone's downloaded releases, and like them
     * reachable from nowhere else.
     */
    val libraryDeviceItems = remember(playlists) {
        playlists.map { playlist ->
            ShelfItem(
                title = playlist.title,
                subtitle = "Playlist • ${playlist.songs.size} songs",
                thumbnailUrl = playlist.songs.firstOrNull()?.thumbnailUrl,
                videoId = null,
                browseId = LOCAL_PLAYLIST_PREFIX + playlist.id,
            )
        }
    }

    /** A Library card: a folder is a page of this app's, a local playlist is opened from here. */
    fun openLibraryItem(item: ShelfItem) {
        val browseId = item.browseId.orEmpty()
        when {
            browseId == SPOTIFY_LIBRARY_ID -> selectDestination(DesktopDestination.SPOTIFY)
            browseId == LOCAL_HISTORY_ID -> selectDestination(DesktopDestination.HISTORY)
            browseId == LOCAL_DOWNLOADS_ID -> selectDestination(DesktopDestination.DOWNLOADS)
            browseId == LOCAL_MUSIC_ID -> selectDestination(DesktopDestination.LOCAL_MUSIC)
            browseId.startsWith(LOCAL_PLAYLIST_PREFIX) ->
                playlists.firstOrNull { it.id == browseId.removePrefix(LOCAL_PLAYLIST_PREFIX) }?.let(::openPlaylist)
            else -> openShelfItem(item)
        }
    }

    /**
     * Adds shelves to the page as they arrive, skipping any heading already on it and any shelf
     * that repeats one's releases — the phone's `publishHomeShelves`. Recently Played is
     * [prepend]ed and replaces any stale copy the core feed carried.
     */
    fun publishHomeShelves(shelves: List<HomeShelf>, prepend: Boolean = false) {
        val existing = (homeState as? UiState.Success)?.data.orEmpty()
        if (prepend) {
            val replacing = shelves.map { it.title.lowercase() }.toSet()
            homeSeenTitles.addAll(replacing)
            homeState = UiState.Success(shelves + existing.filterNot { it.title.lowercase() in replacing })
            if (!homeRenderedLogged) {
                homeRenderedLogged = true
                DesktopStartupDiagnostics.record(DesktopStartupDiagnostics.Milestone.HOME_FEED_RENDERED)
            }
            return
        }
        val added = shelves.withoutRepeatsOf(existing)
            .filter { it.items.isNotEmpty() && homeSeenTitles.add(it.title.lowercase()) }
        if (added.isNotEmpty()) {
            homeState = UiState.Success(existing + added)
            if (!homeRenderedLogged) {
                homeRenderedLogged = true
                DesktopStartupDiagnostics.record(DesktopStartupDiagnostics.Milestone.HOME_FEED_RENDERED)
            }
        }
    }

    /**
     * The phone's Home: the core feed, the account's own Recently Played at its head, and the
     * supplementary browse feeds, all asked for at once and laid down as each lands. Signed out
     * there is no Recently Played to ask for, which is also how the phone has it.
     */
    fun openTopPick(pick: TopPick, label: String) {
        if (pick.kind == TopPickKind.LATEST_RELEASE && pick.browseId != null) {
            openShelfItem(ShelfItem(pick.title, pick.subtitle, pick.images.firstOrNull(), videoId = null, browseId = pick.browseId), label)
        } else {
            stationJob?.cancel()
            stationJob = scope.launch {
                TopPicks.queue(pick).fold(
                    onSuccess = { songs ->
                        currentCoroutineContext().ensureActive()
                        if (songs.isNotEmpty()) playSongs(songs, source = DesktopQueueSource(label, PlaybackSourceType.HOME))
                        else DesktopPlayerHost.showMessage("Could not load this station")
                    },
                    onFailure = { DesktopPlayerHost.showMessage("Could not load this station") },
                )
            }
        }
    }

    LaunchedEffect(activeAccountId, activeProfileId, sessionRevision) {
        stationJob?.cancel()
        topPicks = null
    }
    LaunchedEffect(activeAccountId, activeProfileId, sessionRevision, homeState, homeFromCache, history, DesktopContentPreferences.hideTopPicks) {
        val shelves = (homeState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (homeFromCache || DesktopContentPreferences.hideTopPicks || homeIdentity != selectedHomeIdentity()) {
            return@LaunchedEffect
        }
        topPicksLoading = true
        try {
            topPicks = TopPicks.build(shelves, TopPicks.LocalTaste(songs = history))
        } finally { topPicksLoading = false }
    }

    /** Release the complete Home feed on navigation, irrespective of current RSS. */
    fun discardHome() {
        if (homeEvicted) return
        homeJob?.cancel()
        homeJob = null
        homeGeneration++ // Late network responses from a departed Home may never refill it.
        homeState = UiState.Loading
        homeContinuation = null
        homeSeenTitles.clear()
        homeLoadingMore = false
        homeRecentsLoading = false
        topPicks = null
        topPicksLoading = false
        homeIdentity = null
        homeFromCache = false
        homeRenderedLogged = false
        homeEvicted = true
        homeVisit++ // Dispose the previous LazyListState and its scroll position.
    }

    fun loadHome() {
        val generation = ++homeGeneration
        homeJob?.cancel()
        topPicks = null
        val identity = selectedHomeIdentity()
        homeIdentity = identity
        homeFromCache = false
        homeContinuation = null
        homeSeenTitles.clear()
        homeLoadingMore = false
        homeRecentsLoading = false
        homeRenderedLogged = false
        if (!youtubeSourceEnabled) {
            homeState = UiState.Error("YouTube Music is disabled")
            return
        }
        homeState = UiState.Loading
        homeJob = scope.launch {
            startup.awaitInteractive()
            val cache = withContext(Dispatchers.IO) {
                DesktopHomeCache(DesktopMediaCache.directory.resolve("home-v1.json"))
            }
            val cached = withContext(Dispatchers.IO) { cache.read(identity) }
            fun current() = generation == homeGeneration && identity == selectedHomeIdentity()
            if (!current()) return@launch
            if (cached.isNotEmpty()) {
                homeFromCache = true
                homeState = UiState.Success(cached)
            }
            restoreAccount.await()
            if (!current()) return@launch
            val session = DesktopYouTubeAuth.session
            val selectedProfile = accounts.firstOrNull { it.accountId == identity.accountId }
                ?.profiles?.firstOrNull { it.profileId == identity.profileId }
            // Keep the selected account's offline page if its credentials cannot be renewed.
            if (session == null && identity.accountId != null && cached.isNotEmpty()) return@launch
            DesktopStartupDiagnostics.once(DesktopStartupDiagnostics.Milestone.HOME_FEED_REQUESTED)
            var primaryPending = true
            val pendingShelves = mutableListOf<Pair<List<HomeShelf>, Boolean>>()
            fun publishFresh(shelves: List<HomeShelf>, mainPage: Boolean = false, prepend: Boolean = false) {
                if (!current() || session != DesktopYouTubeAuth.session || shelves.none { it.items.isNotEmpty() }) return
                if (!mainPage && homeFromCache && primaryPending) {
                    pendingShelves += shelves to prepend
                    return
                }
                if (mainPage && homeFromCache) {
                    homeFromCache = false
                    homeState = UiState.Loading
                    homeSeenTitles.clear()
                }
                publishHomeShelves(shelves, prepend)
            }
            fun finishPrimary() {
                primaryPending = false
                pendingShelves.forEach { (shelves, prepend) -> publishFresh(shelves, prepend = prepend) }
                pendingShelves.clear()
            }
            homeRecentsLoading = session != null
            var mainFeedError: String? = null
            coroutineScope {
                launch {
                    val result = withTimeoutOrNull(HOME_REQUEST_TIMEOUT_MS) { DesktopSearchClient.home() }
                    if (!current() || session != DesktopYouTubeAuth.session) return@launch
                    val feed = result?.getOrNull()
                    if (feed != null) {
                        homeContinuation = feed.continuation
                        publishFresh(feed.shelves, mainPage = true)
                    } else {
                        mainFeedError = result?.exceptionOrNull()?.message ?: "Home request timed out"
                    }
                    finishPrimary()
                    if (feed != null && identity.matchesSession(session, selectedProfile)) {
                        withContext(Dispatchers.IO) { cache.write(identity, feed.shelves) }
                    }
                }
                if (session != null) {
                    launch {
                        val shelf = withTimeoutOrNull(HOME_REQUEST_TIMEOUT_MS) {
                            YtMusicRepository.homeRecentlyPlayed().getOrNull()
                        }
                        if (!current()) return@launch
                        homeRecentsLoading = false
                        shelf?.let { publishFresh(listOf(it), prepend = true) }
                    }
                }
                DesktopSearchClient.HOME_SUPPLEMENT_BROWSE_IDS.forEach { browseId ->
                    launch {
                        val shelves = withTimeoutOrNull(HOME_REQUEST_TIMEOUT_MS) {
                            DesktopSearchClient.homeSupplement(browseId).getOrNull()
                        }
                        shelves?.let { publishFresh(it) }
                    }
                }
            }
            if (current() && session == DesktopYouTubeAuth.session && homeState is UiState.Loading) {
                homeState = UiState.Error(mainFeedError ?: "No Home recommendations are available yet")
            }
        }
    }

    /** The next page of the core feed, as the list nears its end; a no-op once it has run dry. */
    fun loadMoreHome() {
        val token = homeContinuation ?: return
        if (homeLoadingMore || homeState !is UiState.Success) return
        val generation = homeGeneration
        homeLoadingMore = true
        scope.launch {
            DesktopSearchClient.moreHome(token).fold(
                onSuccess = { feed ->
                    if (generation != homeGeneration) return@fold
                    val before = homeSeenTitles.size
                    publishHomeShelves(feed.shelves)
                    // A page with nothing new is the feed looping back on itself, not running dry.
                    homeContinuation = feed.continuation.takeIf { homeSeenTitles.size > before }
                },
                onFailure = { if (generation == homeGeneration) homeContinuation = null },
            )
            if (generation == homeGeneration) homeLoadingMore = false
        }
    }

    // Preferences update the process-owned tray, which remains alive while this Window is gone.
    SideEffect { DesktopWindowVisibility.configureTray(trayIconEnabled, closeToTray) }

    LaunchedEffect(Unit) {
        startup.awaitInteractive()
        DesktopHorizontalScroll.install()
        playbackService.awaitRestored()
        if (localLibrary.await() == null) return@LaunchedEffect
        val beforeVerification = downloads
        if (beforeVerification.isNotEmpty()) {
            val started = System.nanoTime()
            val onDisk = withContext(Dispatchers.IO) { DesktopDownloadManager.verified(beforeVerification) }
            val validIds = onDisk.mapTo(HashSet(), Song::videoId)
            val missing = beforeVerification.filterNot { it.videoId in validIds }.associateBy(Song::videoId)
            val current = downloads
            // A download finished during verification can replace a previously missing record.
            val verified = current.filterNot { song -> missing[song.videoId] === song }
            if (verified.size != current.size) {
                downloads = verified
                persistence.saveDownloads(verified)
            }
            DesktopStartupDiagnostics.record(
                DesktopStartupDiagnostics.Milestone.DOWNLOAD_VERIFY,
                durationNanos = System.nanoTime() - started,
            )
        }
    }

    // No inactive Home cache, even below 650 MiB. This also covers artist/album/playlist
    // detail pages and settings that keep the destination unchanged. Fullscreen Now Playing
    // is only an overlay: keep Home's feed and scroll ready underneath it.
    val homeVisible = isHomeFeedVisible(
        destination = destination,
        nestedPageOpen = openedArtist != null || openedCollection != null ||
            openedBrowse != null || selectedMoodGenre != null,
        settingsOpen = overlays.settingsPage != null,
        replayOpen = overlays.replay,
        moodGridOpen = showMoodGrid,
        nowPlayingOpen = overlays.nowPlaying,
    )
    LaunchedEffect(homeVisible, selectedHomeIdentity, sessionRevision, youtubeSourceEnabled) {
        if (!homeVisible) {
            if (!homeEvicted) {
                discardHome()
                DesktopTrackLog.log("memory: discarded Home feed after leaving the page")
            }
        } else {
            homeEvicted = false
            loadHome()
        }
    }

    // The mark on a downloaded row, for the shared pages.
    LaunchedEffect(downloads) {
        DesktopAppUiHost.downloaded.value = downloads.mapTo(HashSet(), Song::videoId)
    }

    // What reached disk goes into the library's own record, which is what the Downloads page and
    // every row's tick read from. The same song hydrates every playlist record holding it, so the
    // snapshot itself can play offline without asking the library.
    LaunchedEffect(Unit) {
        DesktopDownloadQueue.finished.collect { saved ->
            if (localLibrary.await() == null) return@collect
            downloads = (listOf(saved) + downloads.filterNot { it.videoId == saved.videoId }).take(2000)
            persistence.saveDownloads(downloads)
            DesktopPlaylistDownloads.hydrate(saved)
        }
    }

    // Lazy Local Music scanning: triggered when navigating to Local Music or when settings/folders change
    LaunchedEffect(destination, localMusicRevision) {
        val needsScan = !localMusicLoaded && destination == DesktopDestination.LOCAL_MUSIC ||
            (localMusicRevision > lastScannedLocalRevision && (destination == DesktopDestination.LOCAL_MUSIC || localMusicLoaded))
        if (needsScan) {
            lastScannedLocalRevision = localMusicRevision
            localScanJob?.cancel()
            localScanJob = scope.launch {
                localMusicLoading = true
                val scanned = withContext(Dispatchers.IO) { DesktopLocalMusic.scan() }
                localSongs = scanned
                localMusicLoaded = true
                localMusicLoading = false
                DesktopStartupDiagnostics.record(
                    DesktopStartupDiagnostics.Milestone.LOCAL_MUSIC_SCAN,
                    "${scanned.size} songs",
                )
                DesktopLocalMusicWatcher.restart()
                DesktopStartupDiagnostics.record(DesktopStartupDiagnostics.Milestone.LOCAL_MUSIC_WATCHER)
            }
        }
    }

    // Watcher change listener: updates localSongs when filesystem edits occur
    LaunchedEffect(Unit) {
        DesktopLocalMusicWatcher.changes.collect {
            if (localMusicLoaded) {
                val scanned = withContext(Dispatchers.IO) { DesktopLocalMusic.scan() }
                localSongs = scanned
            }
        }
    }

    suspend fun loadExplore() {
        if (!youtubeSourceEnabled) {
            exploreState = UiState.Error("YouTube Music is disabled")
            return
        }
        exploreState = UiState.Loading
        DesktopSearchClient.moodAndGenres().fold(
            onSuccess = { sections ->
                exploreState = if (sections.isEmpty()) {
                    UiState.Error("Nothing to explore right now")
                } else {
                    UiState.Success(sections)
                }
            },
            onFailure = { exploreState = UiState.Error(it.message ?: "Could not load Explore") },
        )
    }

    LaunchedEffect(destination, exploreReloads, searchCommitted) {
        val showingBrowseLanding = destination == DesktopDestination.SEARCH && !searchCommitted
        if ((destination == DesktopDestination.EXPLORE || showingBrowseLanding) &&
            (exploreState is UiState.Loading || exploreReloads > 0)
        ) {
            loadExplore()
        }
    }

    suspend fun loadNew() {
        if (!youtubeSourceEnabled) {
            newState = UiState.Error("YouTube Music is disabled")
            return
        }
        val requestedReload = newReloads
        newState = UiState.Loading
        // Publish the country-aware Explore feed as soon as it arrives. Followed
        // artists are optional enrichment and must not hold the page open.
        DesktopSearchClient.homeSupplement("FEmusic_explore").fold(
            onSuccess = { feed ->
                val shelves = feed.filter { shelf ->
                    shelf.items.isNotEmpty() &&
                        !shelf.title.contains("episode", ignoreCase = true) &&
                        !shelf.title.contains("podcast", ignoreCase = true)
                }
                newState = UiState.Success(shelves)

                // Start the optional request only after Explore has been published.
                // Ignore stale results when the user navigates or reloads New.
                val followed = DesktopSearchClient.followedArtistsForNew().getOrNull()
                if (followed != null && destination == DesktopDestination.NEW &&
                    newReloads == requestedReload
                ) {
                    val current = (newState as? UiState.Success)?.data
                    if (current != null) {
                        val enriched = DesktopSearchClient.appendFollowedArtistsShelf(current, followed)
                        if (enriched != current) newState = UiState.Success(enriched)
                    }
                }
            },
            onFailure = { failure ->
                newState = UiState.Error(failure.message ?: "Could not load new music")
            },
        )
    }

    LaunchedEffect(destination, newReloads) {
        if (destination == DesktopDestination.NEW &&
            (newState is UiState.Loading || newReloads > 0)
        ) {
            loadNew()
        }
    }

    // Page composables are disposed on navigation. Under pressure, release old page state
    // and idle native runtimes, but retain the bounded artwork caches for smooth re-entry.
    // Full decoded-cache/working-set trim is reserved for when the window is hidden.
    // Home itself is discarded separately on every departure, regardless of RSS.
    LaunchedEffect(Unit) {
        var lastActiveTrimNanos = System.nanoTime()
        while (isActive) {
            delay(5_000L)
            val rss = withContext(Dispatchers.IO) { DesktopPageMemoryPolicy.processResidentBytes() }
            if (rss == null || rss < DesktopPageMemoryPolicy.TRIM_THRESHOLD_BYTES) continue
            val evict = DesktopPageMemoryPolicy.oldestEvictable(recentPageUsage, destination)
            if (evict == null) {
                val now = System.nanoTime()
                if (DesktopPageMemoryPolicy.shouldTrimActivePage(rss, now - lastActiveTrimNanos)) {
                    withContext(Dispatchers.IO) { DesktopPageMemoryPolicy.trimNativeHeapOnly() }
                    lastActiveTrimNanos = System.nanoTime()
                    DesktopTrackLog.log("memory: trimmed native heap on the active page at ${rss / 1_048_576L} MiB RSS")
                }
                continue
            }
            when (evict) {
                DesktopDestination.LISTEN_NOW -> discardHome()
                DesktopDestination.NEW -> newState = UiState.Loading
                DesktopDestination.SEARCH, DesktopDestination.EXPLORE -> {
                    searchJob?.cancel()
                    searchJob = null
                    searchSession.reset()
                    searchSuggestions = emptyList()
                    searchTypeahead = emptyList()
                    exploreState = UiState.Loading
                    moodGenreShelves = UiState.Loading
                }
                else -> Unit
            }
            recentPageUsage.remove(evict)
            withContext(Dispatchers.IO) {
                // The page's Compose state has been released. Keep the two bounded decoded
                // artwork caches warm so returning to the page does not trigger re-downloads.
                DesktopPageMemoryPolicy.trimNativeHeapOnly()
            }
            DesktopTrackLog.log("memory: evicted inactive page ${evict.id} at ${rss / 1_048_576L} MiB RSS")
        }
    }

    // Category buttons carry no artwork of their own, so a few are resolved at a time from the
    // shelves they open. Key on success rather than the Success data: each returned cover updates
    // exploreState, but must not cancel and restart the remaining requests.
    LaunchedEffect(destination, exploreReloads, searchCommitted, exploreState is UiState.Success) {
        if (!shouldResolveExploreArtwork(destination, searchCommitted)) return@LaunchedEffect
        val sections = (exploreState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (sections.all { section -> section.items.all { it.thumbnailUrl != null } }) return@LaunchedEffect
        val limiter = Semaphore(4)
        coroutineScope {
            sections.flatMap(MoodGenreSection::items)
                .filter { it.thumbnailUrl == null }
                .forEach { item ->
                    launch {
                        val artwork = limiter.withPermit {
                            DesktopSearchClient.moodGenreArtwork(item.browseId, item.params).getOrNull()
                        } ?: return@launch
                        val current = (exploreState as? UiState.Success)?.data ?: return@launch
                        exploreState = UiState.Success(
                            current.map { section ->
                                section.copy(
                                    items = section.items.map { entry ->
                                        if (entry.browseId == item.browseId && entry.params == item.params) {
                                            entry.copy(thumbnailUrl = artwork)
                                        } else {
                                            entry
                                        }
                                    },
                                )
                            },
                        )
                    }
                }
        }
    }

    /** Fetches the rest of a collection, retaining the current page while retrying. */
    fun loadMoreCollectionSongs() {
        val collection = openedCollection ?: return
        if (collection.continuation == null || collectionLoadingMore) return
        val requestReload = collectionReloads
        collectionLoadingMore = true
        scope.launch {
            try {
                var token = collection.continuation
                val seenTokens = HashSet<String>()
                while (token != null) {
                    if (!seenTokens.add(token)) {
                        DesktopPlayerHost.showMessage("YouTube Music repeated a playlist page token.")
                        break
                    }
                    val current = openedCollection?.takeIf {
                        it.browseId == collection.browseId && collectionReloads == requestReload
                    } ?: break
                    val page = DesktopSearchClient.moreCollectionSongs(
                        token,
                        current.songs.firstOrNull()?.artist,
                    )
                    val pageFailure = page.exceptionOrNull()
                    if (pageFailure != null) {
                        DesktopTrackLog.log("collection: could not load more for ${collection.browseId}: ${pageFailure.message}")
                        DesktopPlayerHost.showMessage(pageFailure.message ?: "Could not load more tracks")
                        break
                    }
                    val (pageSongs, next) = page.getOrThrow()
                    val latest = openedCollection?.takeIf {
                        it.browseId == collection.browseId && collectionReloads == requestReload
                    } ?: break
                    val combined = (latest.songs + pageSongs).distinctBy { it.setVideoId ?: it.videoId }
                    openedCollection = latest.copy(songs = combined, continuation = next, loading = false)
                    if (next != null && next in seenTokens) {
                        DesktopPlayerHost.showMessage("YouTube Music repeated a playlist page token.")
                        break
                    }
                    token = next
                    if (token == null) openedCollection?.let(::notePlaylistDownloadState)
                }
            } finally {
                if (openedCollection?.browseId == collection.browseId && collectionReloads == requestReload) {
                    collectionLoadingMore = false
                }
            }
        }
    }

    /** Changes remote sort without clearing the visible playlist while the new pages load. */
    fun setOpenPlaylistVideoOrder(order: PlaylistVideoOrder) {
        val collection = openedCollection ?: return
        if (collection.type != BrowseType.PLAYLIST || collection.owned != true) return
        val request = ++playlistSortRevision
        collectionReloads++
        val requestReload = collectionReloads
        collectionLoadingMore = false
        scope.launch {
            fun isCurrentRequest(): Boolean =
                playlistSortRevision == request &&
                    collectionReloads == requestReload &&
                    openedCollection?.browseId == collection.browseId

            try {
                val changed = DesktopSearchClient.setPlaylistVideoOrder(collection.playlistId, order)
                val changeFailure = changed.exceptionOrNull()
                if (changeFailure != null) {
                    if (isCurrentRequest()) DesktopPlayerHost.showMessage(
                        changeFailure.message ?: "Could not change playlist order",
                    )
                    return@launch
                }
                if (!isCurrentRequest()) return@launch

                playlistServerSortModes = playlistServerSortModes + (collection.browseId to order)
                playlistSortAppliedInSession = playlistSortAppliedInSession + collection.browseId
                DesktopPlaylistServerSortPreferences.save(
                    activeAccountId,
                    activeProfileId,
                    collection.browseId,
                    order,
                )
                val refreshed = DesktopSearchClient.browse(collection.browseId).getOrElse { failure ->
                    DesktopTrackLog.log("playlist: sort changed but refresh failed for ${collection.browseId}: ${failure.message}")
                    if (isCurrentRequest()) DesktopPlayerHost.showMessage(
                        failure.message ?: "Sort changed, but the playlist could not be refreshed.",
                    )
                    return@launch
                }
                if (!isCurrentRequest()) return@launch

                openedCollection = refreshed.copy(loading = false)
                var token = refreshed.continuation
                val seenTokens = HashSet<String>()
                collectionLoadingMore = token != null
                while (token != null) {
                    if (!seenTokens.add(token)) {
                        DesktopPlayerHost.showMessage("YouTube Music repeated a playlist page token.")
                        break
                    }
                    val latest = openedCollection?.takeIf {
                        it.browseId == collection.browseId && isCurrentRequest()
                    } ?: break
                    val page = DesktopSearchClient.moreCollectionSongs(token, latest.songs.firstOrNull()?.artist)
                    val pageFailure = page.exceptionOrNull()
                    if (pageFailure != null) {
                        DesktopTrackLog.log("playlist: sorted page load failed for ${collection.browseId}: ${pageFailure.message}")
                        DesktopPlayerHost.showMessage(pageFailure.message ?: "Could not load the full sorted playlist")
                        break
                    }
                    val (pageSongs, next) = page.getOrThrow()
                    val current = openedCollection?.takeIf {
                        it.browseId == collection.browseId && isCurrentRequest()
                    } ?: break
                    val combined = (current.songs + pageSongs).distinctBy { it.setVideoId ?: it.videoId }
                    openedCollection = current.copy(songs = combined, continuation = next, loading = false)
                    if (next != null && next in seenTokens) {
                        DesktopPlayerHost.showMessage("YouTube Music repeated a playlist page token.")
                        break
                    }
                    token = next
                }
                if (token == null && isCurrentRequest()) {
                    openedCollection?.let(::notePlaylistDownloadState)
                }
            } finally {
                if (isCurrentRequest()) collectionLoadingMore = false
            }
        }
    }

    /** Converts the complete playlist to a draggable Manual arrangement in the selected date order. */
    fun setOpenPlaylistManualOrder(seedOrder: PlaylistVideoOrder) {
        val collection = openedCollection ?: return
        if (collection.type != BrowseType.PLAYLIST || collection.owned != true) return
        val newestFirst = seedOrder == PlaylistVideoOrder.NEWEST_FIRST
        val oldestFirst = seedOrder == PlaylistVideoOrder.NEWEST_LAST
        if (!newestFirst && !oldestFirst) return
        val direction = if (newestFirst) "newest-first" else "oldest-first"
        val manualMode = if (newestFirst) {
            PlaylistVideoOrder.MANUAL_NEWEST_FIRST
        } else {
            PlaylistVideoOrder.MANUAL_OLDEST_FIRST
        }
        val displayName = if (newestFirst) "Manual Newest" else "Manual Oldest"
        val request = ++playlistSortRevision
        collectionReloads++
        val requestReload = collectionReloads
        val startedAtNanos = System.nanoTime()
        collectionLoadingMore = true
        DesktopTrackLog.log("playlist $displayName started; currently visible tracks=${collection.songs.size}")
        DesktopPlayerHost.showMessage("Building $displayName from the complete playlist…")
        scope.launch {
            fun isCurrentRequest(): Boolean =
                playlistSortRevision == request &&
                    collectionReloads == requestReload &&
                    openedCollection?.browseId == collection.browseId

            try {
                val result = if (newestFirst) {
                    DesktopSearchClient.setManualPlaylistOrderFromNewestFirst(
                        playlistId = collection.playlistId,
                        browseId = collection.browseId,
                    )
                } else {
                    DesktopSearchClient.setManualPlaylistOrderFromOldestFirst(
                        playlistId = collection.playlistId,
                        browseId = collection.browseId,
                    )
                }
                val migration = result.getOrElse { failure ->
                    DesktopTrackLog.log(
                        "playlist $displayName failed after ${(System.nanoTime() - startedAtNanos) / 1_000_000L}ms: ${failure.javaClass.simpleName}",
                    )
                    if (isCurrentRequest()) DesktopPlayerHost.showMessage(
                        failure.message ?: "Could not build $displayName.",
                    )
                    return@launch
                }
                if (!isCurrentRequest()) return@launch

                DesktopPlaylistHistory.recordReorder(
                    playlistId = collection.playlistId,
                    playlistTitle = collection.title,
                    beforeOrder = migration.previousOrder,
                    afterOrder = migration.songs.mapNotNull(Song::setVideoId),
                ).onFailure { failure ->
                    DesktopTrackLog.log("playlist history: could not record $displayName baseline: ${failure.javaClass.simpleName}")
                }
                playlistServerSortModes = playlistServerSortModes + (collection.browseId to manualMode)
                DesktopPlaylistServerSortPreferences.save(
                    activeAccountId,
                    activeProfileId,
                    collection.browseId,
                    manualMode,
                )
                openedCollection = openedCollection?.copy(
                    songs = migration.songs,
                    continuation = null,
                    loading = false,
                )
                collectionError = null
                DesktopTrackLog.log(
                    "playlist $displayName completed; direction=$direction; tracks=${migration.songs.size}; elapsedMs=${(System.nanoTime() - startedAtNanos) / 1_000_000L}",
                )
                DesktopPlayerHost.showMessage("$displayName saved · ${migration.songs.size} tracks. Drag to customize.")
            } finally {
                if (playlistSortRevision == request && collectionReloads == requestReload) {
                    collectionLoadingMore = false
                }
                DesktopTrackLog.log(
                    "playlist $displayName flow ended; elapsedMs=${(System.nanoTime() - startedAtNanos) / 1_000_000L}",
                )
            }
        }
    }

    fun setOpenPlaylistManualNewestFirst() =
        setOpenPlaylistManualOrder(PlaylistVideoOrder.NEWEST_FIRST)

    fun setOpenPlaylistManualOldestFirst() =
        setOpenPlaylistManualOrder(PlaylistVideoOrder.NEWEST_LAST)

    fun updateOpenPlaylistTitle(browseId: String, title: String) {
        openedCollection = openedCollection
            ?.takeIf { it.browseId == browseId }
            ?.copy(title = title)
            ?: openedCollection
        editPlaylistShelf { items ->
            items.map { if (it.browseId == browseId) it.copy(title = title) else it }
        }
        libraryStale = true
    }

    fun renameOpenPlaylist(title: String) {
        val collection = openedCollection ?: return
        val previousTitle = collection.title
        playlistBusy = true
        playlistError = null
        scope.launch {
            DesktopSearchClient.renamePlaylist(collection.playlistId, title)
                .onSuccess {
                    DesktopPlaylistHistory.recordRename(
                        playlistId = collection.playlistId,
                        playlistTitle = title,
                        beforeTitle = previousTitle,
                        afterTitle = title,
                    ).onFailure { failure ->
                        DesktopTrackLog.log("playlist history: could not record rename: ${failure.message}")
                    }
                    updateOpenPlaylistTitle(collection.browseId, title)
                    closePlaylistDialogs()
                }
                .onFailure {
                    playlistBusy = false
                    playlistError = it.message ?: "Could not rename the playlist"
                }
        }
    }

    fun deleteOpenPlaylist() {
        val collection = openedCollection ?: return
        playlistBusy = true
        playlistError = null
        scope.launch {
            DesktopSearchClient.deletePlaylist(collection.playlistId)
                .onSuccess {
                    closePlaylistDialogs()
                    // Its page is the one open, and a deleted playlist has nothing left to show.
                    if (openedCollection?.browseId == collection.browseId) openedCollection = null
                    editPlaylistShelf { items -> items.filterNot { it.browseId == collection.browseId } }
                    libraryStale = true
                }
                .onFailure {
                    playlistBusy = false
                    playlistError = it.message ?: "Could not delete the playlist"
                }
        }
    }

    /** Removes exact playlist entries and records the snapshots needed for a safe undo. */
    fun removeSongsFromOpenPlaylist(selected: List<Song>) {
        val collection = openedCollection ?: return
        val entries = selected.mapNotNull { song ->
            song.setVideoId?.takeIf(String::isNotBlank)?.let { it to song.videoId }
        }.distinctBy { it.first }
        if (entries.isEmpty()) return

        val beforeSongs = collection.songs
        val beforeOrder = beforeSongs.mapNotNull { it.setVideoId?.takeIf(String::isNotBlank) }
        val removedIds = entries.mapTo(HashSet()) { it.first }
        val removedSongs = beforeSongs.filter { it.setVideoId in removedIds }
        val canRecord = beforeOrder.size == beforeSongs.size &&
            beforeOrder.size == beforeOrder.distinct().size &&
            removedSongs.size == entries.size

        scope.launch {
            DesktopSearchClient.removeFromPlaylist(collection.playlistId, entries).onSuccess {
                val afterSongs = DesktopSearchClient.playlistEntries(collection.browseId).getOrNull()
                if (canRecord && afterSongs != null) {
                    val afterOrder = afterSongs.mapNotNull { it.setVideoId?.takeIf(String::isNotBlank) }
                    val expectedAfterOrder = beforeOrder.filterNot { it in removedIds }
                    if (afterOrder.size == afterSongs.size && afterOrder == expectedAfterOrder) {
                        DesktopPlaylistHistory.recordRemoved(
                            playlistId = collection.playlistId,
                            playlistTitle = collection.title,
                            tracks = removedSongs.map { song ->
                                DesktopPlaylistHistoryTrack(
                                    entryId = song.setVideoId.orEmpty(),
                                    videoId = song.videoId,
                                    title = song.title,
                                    artist = song.artist,
                                )
                            },
                            beforeOrder = beforeOrder,
                            afterOrder = afterOrder,
                        ).onFailure { failure ->
                            DesktopTrackLog.log("playlist history: could not record removal from ${collection.playlistId}: ${failure.message}")
                        }
                    } else {
                        DesktopTrackLog.log("playlist history: skipped removal record for ${collection.playlistId}; the refreshed listing differs from the expected removal")
                    }
                } else {
                    DesktopTrackLog.log("playlist history: removal succeeded for ${collection.playlistId} but could not be confirmed")
                }

                val current = openedCollection
                if (current != null && current.browseId == collection.browseId) {
                    openedCollection = current.copy(
                        songs = afterSongs ?: beforeSongs.filterNot { it.setVideoId in removedIds },
                        continuation = null,
                    )
                }
                DesktopSongSelection.clear()
                DesktopPlayerHost.showMessage(
                    if (entries.size == 1) "Removed 1 song from ${collection.title}"
                    else "Removed ${entries.size} songs from ${collection.title}",
                )
            }.onFailure { failure ->
                DesktopTrackLog.log("playlist: could not remove ${entries.size} entries: ${failure.message}")
                DesktopPlayerHost.showMessage("Could not remove selected songs from ${collection.title}")
            }
        }
    }

    fun removeFromOpenPlaylist(song: Song) = removeSongsFromOpenPlaylist(listOf(song))

    /**
     * Fetch the signed-in account's library as soon as its session is restored. The sidebar needs
     * the Playlists shelf on Home and every other destination, not just after visiting Library.
     * Account switches, playlist-picker refreshes and explicit retries still reload it.
     */
    LaunchedEffect(activeAccountId, activeProfileId, sessionRevision, destination == DesktopDestination.LIBRARY, overlays.playlistDialog) {
        startup.awaitInteractive()
        restoreAccount.await()
        youtubeSignedIn = DesktopYouTubeAuth.isSignedIn
        if (!DesktopYouTubeAuth.isSignedIn) {
            librarySongsJob?.cancel()
            likedSyncJob?.cancel()
            libraryLikedIds = emptySet()
            libraryState = UiState.Success(LibraryPage(emptyList(), emptyList(), emptyList()))
            loadedAccountId = null
            loadedProfileId = null
            return@LaunchedEffect
        }
        val accountChanged = loadedAccountId != activeAccountId || loadedProfileId != activeProfileId
        if (!DesktopLibraryLoadPolicy.shouldFetch(
                accountChanged = accountChanged,
                hasLoadedLibrary = libraryState is UiState.Success,
                playlistDialogOpen = overlays.playlistDialog,
                libraryVisible = destination == DesktopDestination.LIBRARY,
            )
        ) {
            return@LaunchedEffect
        }
        librarySongsJob?.cancel()
        likedSyncJob?.cancel()
        libraryLikedIds = emptySet()
        libraryState = UiState.Loading
        DesktopSearchClient.library().fold(
            onSuccess = { page ->
                libraryState = UiState.Success(
                    page.copy(
                        likedContinuation = null,
                        librarySongsLoading = page.librarySongsContinuation != null,
                    ),
                )
                loadedAccountId = activeAccountId
                loadedProfileId = activeProfileId
                DesktopStartupDiagnostics.record(DesktopStartupDiagnostics.Milestone.LIBRARY_LOADED)
                DesktopTrackLog.log(
                    "library: ${page.likedSongs.size} liked, ${page.librarySongs.size} added, " +
                        "shelves ${page.shelves.joinToString { "${it.title}=${it.items.size}" }}",
                )
                val fromAccount = page.likedSongs.mapTo(HashSet(), Song::videoId)
                libraryLikedIds = fromAccount
                if (!likedIds.containsAll(fromAccount)) {
                    likedIds = likedIds + fromAccount
                    withContext(Dispatchers.IO) { persistence.saveLikedIds(likedIds) }
                }
                // Liked Music ids are completed in the background; the Songs
                // pager waits for that job before publishing later pages.
                val syncingForAccount = activeAccountId
                val syncingForProfile = activeProfileId
                page.likedContinuation?.let { token ->
                    likedSyncJob?.cancel()
                    likedSyncJob = scope.launch {
                        val extra = HashSet<String>()
                        DesktopSearchClient.syncLikedIds(token, onIds = { ids -> extra += ids })
                        if (
                            syncingForAccount != DesktopAccounts.activeAccountId() ||
                            syncingForProfile != DesktopAccounts.activeProfileId()
                        ) return@launch
                        libraryLikedIds = libraryLikedIds + extra
                        if (!likedIds.containsAll(extra)) {
                            likedIds = likedIds + extra
                            withContext(Dispatchers.IO) { persistence.saveLikedIds(likedIds) }
                            DesktopTrackLog.log("library: liked sync added ${extra.size} ids past the first pages")
                        }
                    }
                }
                if (page.librarySongsContinuation != null) {
                    startLibrarySongsPagination(activeAccountId, activeProfileId, sessionRevision)
                }
            },
            onFailure = { libraryState = UiState.Error(it.message ?: "Could not load your library") },
        )
        // A session refused mid-flight is dropped by the request itself, so the answer to "are we
        // signed in" is only settled once the call is over.
        youtubeSignedIn = DesktopYouTubeAuth.isSignedIn
    }

    fun here() = DesktopNavEntry(
        destination = destination,
        artist = openedArtist,
        collection = openedCollection,
        browse = openedBrowse,
        folderId = openedPlaylistFolderId,
        mood = selectedMoodGenre,
        showAll = libraryShowAll,
        replay = overlays.replay,
        settings = overlays.settingsPage,
    )

    // Every move between places is a visit, however it was made — the sidebar, a card, a search
    // hit, the player's credits. The place left is what back returns to.
    LaunchedEffect(Unit) {
        var last: DesktopNavEntry? = null
        snapshotFlow { here() }.collect { now ->
            val before = last
            if (before != null && before.key != now.key) {
                if (navRestoring[0]) {
                    navRestoring[0] = false
                } else {
                    navHistory.add(before)
                    if (navHistory.size > NAV_HISTORY_LIMIT) navHistory.removeAt(0)
                }
            }
            // The newest copy of the same place, so an album that has paged in more tracks comes
            // back with them.
            recentPageUsage.remove(now.destination)
            recentPageUsage.add(now.destination)
            last = now
        }
    }

    /** Back to the place before this one — the top bar's arrow, the mouse's back button, Alt+Left. */
    fun goBack() {
        val entry = navHistory.removeLastOrNull() ?: return
        if (entry.key == here().key) return
        if (overlays.settingsPage != null && overlays.settingsPage != entry.settings) {
            releaseShortcutTextFocus()
        }
        navRestoring[0] = true
        destination = if (entry.destination == DesktopDestination.EXPLORE) DesktopDestination.SEARCH else entry.destination
        overlays.replay = entry.replay
        overlays.settingsPage = entry.settings
        collectionError = null
        openedCollection = entry.collection
        openedBrowse = entry.browse
        openedPlaylistFolderId = entry.folderId
        libraryShowAll = entry.showAll
        if (entry.mood != selectedMoodGenre) {
            selectedMoodGenre = entry.mood
            moodGenreShelves = UiState.Loading
        }
        if (entry.artist != openedArtist) {
            openedArtist = entry.artist
            if (entry.artist != null && artistPageBrowseId != entry.artist.browseId) {
                artistPageBrowseId = null
                artistState = UiState.Loading
                artistReloads++
            }
        }
    }

    fun openMoodGenre(item: MoodGenre) {
        // Category cards now live in Search, rather than the removed Explore tab.
        destination = DesktopDestination.SEARCH
        searchTyping = false
        searchFocusRequested = false
        selectedMoodGenre = item
        moodGenreShelves = UiState.Loading
    }

    LaunchedEffect(selectedMoodGenre, moodGenreReloads) {
        val item = selectedMoodGenre ?: return@LaunchedEffect
        if (moodGenreShelves !is UiState.Loading) return@LaunchedEffect
        DesktopSearchClient.moodGenreShelves(item.browseId, item.params).fold(
            onSuccess = { shelves ->
                moodGenreShelves = if (shelves.isEmpty()) {
                    UiState.Error("Nothing to explore here yet")
                } else {
                    UiState.Success(shelves)
                }
            },
            onFailure = { moodGenreShelves = UiState.Error(it.message ?: "Could not load this category") },
        )
    }

    // The menu the shared player's "…" opens.
    var playerMenuOpen by remember(selectedSong?.videoId) { mutableStateOf(false) }

    /**
     * The expanded Now Playing sheet covers the entire page even when the OS
     * window itself is not fullscreen. Always dismiss that sheet before opening
     * an artist, and exit true window fullscreen if it is enabled.
     *
     * Artist navigation from the Details side panel continues to call openArtist
     * directly, so that panel stays visible over the destination artist page.
     */
    fun dismissExpandedPlayerForNavigation() {
        DesktopWindowMode.exit()
        overlays.nowPlaying = false
        playerMenuOpen = false
    }

    fun openArtistFromPlayer(browseId: String, name: String) {
        dismissExpandedPlayerForNavigation()
        openArtist(browseId, name)
    }

    var mediaVersionJob by remember { mutableStateOf<Job?>(null) }
    var mediaVersionSwitching by remember { mutableStateOf(false) }
    LaunchedEffect(selectedSong?.videoId, activeAccountId, activeProfileId, videoBetaEnabled) { mediaVersionJob?.cancel() }
    fun switchMediaVersion() {
        if (!videoBetaEnabled || mediaVersionJob?.isActive == true || DesktopListenTogether.state.value.inParty) return
        val original = liveQueue.current ?: return
        val slot = liveQueue.index
        val account = activeAccountId
        mediaVersionJob = scope.launch {
            mediaVersionSwitching = true
            try {
                val resolved = withContext(Dispatchers.IO) {
                    if (original.isVideo) YtMusicRepository.resolveAudio(original)
                    else YtMusicRepository.resolveVideo(original)
                }
                if (liveQueue.index != slot || liveQueue.current !== original ||
                    activeAccountId != account || !DesktopVideoBeta.enabled.value || DesktopListenTogether.state.value.inParty) return@launch
                if (resolved == null || resolved.isVideo == original.isVideo) {
                    DesktopPlayerHost.showMessage("No matching version found")
                    return@launch
                }
                val updated = liveQueue.withMediaVersion(original, resolved) ?: run {
                    DesktopPlayerHost.showMessage("No matching version found")
                    return@launch
                }
                val replacement = updated.current ?: return@launch
                // Only update the queue and history when the audio-thread handoff has succeeded.
                // Keeping the existing session prevents an audible stop during the network lookup.
                val changed = withContext(Dispatchers.IO) {
                    playbackEngine.switchVersion(original.videoId, replacement)
                }
                if (!changed) {
                    if (liveQueue.current === original) {
                        DesktopPlayerHost.showMessage("Could not switch version during this transition")
                    }
                    return@launch
                }
                liveQueue = updated
                selectedSong = replacement
                history = history.map { if (it.videoId == original.videoId) replacement else it }.distinctBy { it.videoId }
                saveQueue()
                persistence.saveHistory(history)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { DesktopPlayerHost.showMessage("Could not load this version; current playback continues") }
            finally { mediaVersionSwitching = false }
        }
    }

    // Convert video renditions to catalogue audio when the listener asks for music only.
    LaunchedEffect(DesktopContentPreferences.preferMusicOnly, selectedSong?.videoId, selectedSong?.isVideo, activeAccountId, videoBetaEnabled) {
        if (DesktopContentPreferences.preferMusicOnly && videoBetaEnabled && selectedSong?.isVideo == true &&
            !DesktopListenTogether.state.value.inParty) switchMediaVersion()
    }
    // Look up the following queue row ahead of the actual crossfade/AutoMix handoff.
    LaunchedEffect(DesktopContentPreferences.preferMusicOnly, liveQueue.songs, liveQueue.index, activeAccountId) {
        if (!DesktopContentPreferences.preferMusicOnly || DesktopListenTogether.state.value.inParty) return@LaunchedEffect
        val nextIndex = liveQueue.index + 1
        val next = liveQueue.songs.getOrNull(nextIndex)?.takeIf { it.isVideo && it.localUri == null && it.localPath == null } ?: return@LaunchedEffect
        val expectedAccount = activeAccountId
        val converted = withContext(Dispatchers.IO) { runCatching { YtMusicRepository.resolveAudio(next) }.getOrNull() }
            ?.takeUnless { it.isVideo } ?: return@LaunchedEffect
        if (!DesktopContentPreferences.preferMusicOnly || expectedAccount != activeAccountId ||
            liveQueue.songs.getOrNull(nextIndex) !== next || liveQueue.index >= nextIndex) return@LaunchedEffect
        liveQueue = liveQueue.copy(songs = liveQueue.songs.toMutableList().also { rows ->
            rows[nextIndex] = converted.copy(
                queueEntryId = next.queueEntryId,
                queueTier = next.queueTier,
                radioName = next.radioName,
                playbackSource = next.playbackSource,
                playbackSourceType = next.playbackSourceType,
                playbackSourceId = next.playbackSourceId,
            ).withPlaylistEntryIdentityFrom(next)
        })
        saveQueue()
    }

    /** The song menu's verbs for [song], as the player sheet offers them. */
    fun playerSongActions(song: Song) = DesktopSongActions(
        onSwitchMediaVersion = (::switchMediaVersion).takeIf { videoBetaEnabled && !mediaVersionSwitching && !DesktopListenTogether.state.value.inParty && song.localUri == null && song.localPath == null },
        signedIn = youtubeSignedIn,
        disliked = song.videoId in dislikedIds,
        downloaded = downloads.any { it.videoId == song.videoId },
        downloadInProgress = song.videoId in downloadInProgress,
        sleepTimerMinutes = sleepTimerMinutes,
        sleepAfterTrack = sleepAfterTrack,
        onToggleDislike = ::toggleDislike,
        onAddToPlaylist = { playlistTarget = it },
        onDownload = ::downloadSong,
        onRemoveDownload = ::removeDownload,
        onStartRadio = ::startRadio,
        onPlayNext = ::playNext,
        onAddToQueue = ::addToQueue,
        // Expanded Now Playing closes for both album and artist navigation.
        onOpenAlbum = { id ->
            overlays.nowPlaying = false
            openAlbum(id)
        },
        onOpenArtist = { id ->
            openArtistFromPlayer(id, song.artist)
        },
        onSleepTimer = { minutes ->
            if (minutes == null) DesktopSleepTimer.cancel() else DesktopSleepTimer.start(minutes)
        },
        onSleepAfterTrack = { DesktopSleepTimer.startAfterTrack() },
        onShare = ::shareSong,
    )

    @Composable
    fun playerTrackMenu(song: Song, onDismiss: () -> Unit, miniPlayerActions: DesktopMiniPlayerMenuActions? = null) {
        DesktopSongMenuFor(
            song = playerSongWithLinks(song),
            liked = song.videoId in likedIds,
            actions = playerSongActions(song),
            onToggleLike = { toggleLike(song) },
            onRevertToOriginal = {
                DesktopOriginalVersion.pin(song.videoId)
                playbackEngine.reloadCurrent()
            }.takeIf {
                playback.streamSourceId != null &&
                    playback.streamSourceId != "youtube" &&
                    DesktopMusicSources.hasYouTubeOriginal(song) &&
                    !DesktopOriginalVersion.isPinned(song.videoId)
            },
            onUpgradeQuality = {
                DesktopOriginalVersion.clear(song.videoId)
                playbackEngine.reloadCurrent(forceSourceRefresh = true)
            }.takeIf { DesktopOriginalVersion.isPinned(song.videoId) },
            onDismiss = onDismiss,
            miniPlayerActions = miniPlayerActions,
            onAutomixOverview = { MixViewRequest.open = true }.takeIf {
                automix &&
                    !song.isVideo &&
                    playback.song?.let { it.videoId == song.videoId && it.queueEntryId == song.queueEntryId } == true
            },
        )
    }

    // What the shared player reads as settings, kept in step with the window's own.
    SideEffect {
        DesktopPlayerHost.videoSpeed = playbackSpeed
        DesktopPlayerSettings.animatedCanvas.value = animatedCanvas
        DesktopPlayerSettings.fullBleedArtwork.value = fullBleedArtwork
        DesktopPlayerSettings.lyricsBlur.value = lyricsBlur
        DesktopPlayerSettings.syncedLyrics.value = syncedLyrics
        DesktopPlayerSettings.showNerdStats.value = showNerdStats
        DesktopPlayerSettings.smartFadeEnabled.value = automix
        DesktopPlayerSettings.automixArtwork.value = automixArtwork
        DesktopPlayerSettings.automixMiniArtwork.value = automixMiniArtwork
        DesktopPlayerSettings.smartAnalysis.value = playback.smartAnalysis
        DesktopPlayerSettings.smartMixInProgress.value = playback.mixing
        DesktopPlayerSettings.smartTransitionWindow.value = playback.transitionWindow
        DesktopPlayerSettings.lyricsSourceOrder.value =
            DesktopLyricsClient.enabledSources(lyricsOrder, lyricsOn).mapNotNull(::lyricsSourceNamed)
        DesktopPlayerHost.volumeLevel.value = volume
        DesktopPlayerHost.onVolumeChange = {
            volume = it
            persistence.saveString("volume", it.toString())
        }
        DesktopPlayerHost.onOpenConnect = { openSettingsPage(DesktopSettingsPage.CONNECT) }
    }

    // The engine's measured stream, as the player's quality badge and stats line read it.
    LaunchedEffect(playback.streamFormat, playback.streamSourceId) {
        NerdStats.current.value = playback.streamFormat?.let { format ->
            val codec = format.codec?.substringAfterLast('/')?.substringBefore(';')?.trim()?.lowercase()
            NerdStats.Snapshot(
                mimeType = codec?.let { "audio/$it" },
                bitrateKbps = format.kbps,
                sampleRateHz = format.sampleRateHz,
                channels = format.channels,
                bitDepth = format.bitDepth,
                sourceName = playback.streamSourceId,
            )
        }
    }
    LaunchedEffect(playback.searchingBetter, selectedSong?.videoId) {
        NerdStats.racingLossless.value = selectedSong?.videoId
            ?.takeIf { playback.searchingBetter }
            ?.let(::setOf)
            .orEmpty()
    }
    LaunchedEffect(playback.streamFormat, playback.isPlaying) {
        DesktopPlayerHost.pipeline.value = playbackEngine.pipeline()
    }
    DesktopPlayerHost.pipelineDialog = { onDismiss ->
        DesktopAudioPipelineDialog(
            format = playback.streamFormat,
            sourceName = playback.streamSourceId?.let { id ->
                sourceConfigs.firstOrNull { it.id == id }?.displayName
            },
            pipeline = playbackEngine.pipeline(),
            onDismiss = onDismiss,
        )
    }

    // What the player and the lyrics column beside the page both read, worked out once for the two.
    val sharedLyrics = lyrics?.lines
    val sharedLyricsSource = remember(lyrics) { lyrics?.source?.let(::lyricsSourceNamed) }
    val sharedLyricsUnavailable = !lyricsLoading && sharedLyrics.isNullOrEmpty()
    val providerStates = remember(lyricsOrder, lyricsOn, sharedLyricsSource, lyricsLoading) {
        DesktopLyricsClient.enabledSources(lyricsOrder, lyricsOn)
            .mapNotNull(::lyricsSourceNamed)
            .associateWith { source ->
                when {
                    source == sharedLyricsSource -> LyricsProviderState.FOUND
                    lyricsLoading -> LyricsProviderState.FETCHING
                    else -> LyricsProviderState.NOT_FETCHED
                }
            }
    }

    // The queue's edits, for the player's queue and the queue column alike.
    fun removeFromQueue(at: Int) {
        if (DesktopListenTogether.state.value.controlsLocked) return
        val edited = liveQueue.removeAt(at)
        if (edited !== liveQueue) {
            liveQueue = edited
            saveQueue()
            partySyncHolder[0]?.onLocalIntent()
        }
    }

    fun moveInQueue(from: Int, to: Int) {
        if (DesktopListenTogether.state.value.controlsLocked) return
        val edited = liveQueue.move(from, to)
        if (edited !== liveQueue) {
            liveQueue = edited
            saveQueue()
            partySyncHolder[0]?.onLocalIntent()
        }
    }

    // Clears what the listener queued by hand, as the phone's Clear does; the album and AutoPlay
    // stay where they are.
    fun clearQueue() {
        if (playbackService.deferUntilRestored { clearQueue() }) return
        if (DesktopListenTogether.state.value.controlsLocked) return
        val edited = liveQueue.withoutUserQueue()
        if (edited === liveQueue) return
        liveQueue = edited
        saveQueue()
        partySyncHolder[0]?.onLocalIntent()
    }

    fun seekPlayer(target: Long) {
        if (PhoneConnectController.remote.value.active) {
            val duration = PhoneConnectController.remote.value.effectiveDurationMs()
            val clamped = if (duration > 0L) target.coerceIn(0L, duration) else target.coerceAtLeast(0L)
            PhoneConnectController.seek(clamped)
            return
        }
        if (DesktopListenTogether.state.value.controlsLocked) return
        val duration = playback.durationMs
        playbackEngine.seekTo(
            if (duration > 0) target.coerceIn(0L, duration) else target.coerceAtLeast(0L),
        )
        partySyncHolder[0]?.onLocalIntent()
    }

    /** One importer for the Spotify page and the Library shortcut. */
    suspend fun importSpotifyPlaylist(
        input: String,
        toAccount: Boolean,
        report: (String) -> Unit,
    ): String {
                val playlistId = SpotifyImporter.extractPlaylistId(input)
                    ?: error("Enter a valid Spotify playlist URL.")
                if (toAccount && !DesktopYouTubeAuth.isSignedIn) {
                    error("Sign in to YouTube Music first, or save the playlist locally.")
                }
                report("Loading Spotify playlist…")
                val (title, tracks) = SpotifyImporter.fetchPlaylistTracks(playlistId)
                report("Matching 0 of ${tracks.size} songs…")
                val (matched, missing) = SpotifyImporter.resolveToSongs(tracks) { done, total ->
                    report("Matching $done of $total songs…")
                }
                if (matched.isEmpty()) {
                    error("No matching songs found on YouTube Music. Nothing was imported.")
                }
                if (toAccount) {
                    report("Creating playlist on YouTube Music…")
                    val newId = DesktopSearchClient.createPlaylist(
                        title, PlaylistPrivacy.PRIVATE,
                    ).getOrThrow()
                    // Bounded batches avoid oversized Innertube mutations.
                    // Report partial progress rather than saying the import fully succeeded
                    // if YouTube Music rejects an add request.
                    val saved = try {
                        writeSpotifyPlaylistBatches(
                            items = matched.map(Song::videoId),
                            batchSize = 50,
                            writeBatch = { chunk ->
                                DesktopSearchClient.addToPlaylist(newId, chunk).getOrThrow()
                            },
                            onProgress = { completed ->
                                report("Saved $completed of ${matched.size} songs…")
                            },
                        )
                    } catch (cancelled: CancellationException) {
                        // The remote playlist was already created; it may now contain earlier
                        // batches, so refresh the user's library when the cancelled job settles.
                        libraryStale = true
                        throw cancelled
                    } catch (failure: SpotifyPlaylistBatchWriteException) {
                        libraryStale = true
                        error(
                            "Created '$title' but only saved ${failure.completedCount} of ${matched.size} songs. " +
                                "Check your YouTube Music library before retrying. ${failure.cause?.message.orEmpty()}",
                        )
                    }
                    editPlaylistShelf { items ->
                        listOf(
                            ShelfItem(title = title, subtitle = "$saved songs",
                                thumbnailUrl = matched.firstOrNull()?.thumbnailUrl,
                                videoId = null, browseId = "VL$newId"),
                        ) + items.filterNot { it.browseId == "VL$newId" }
                    }
                    libraryStale = true
                } else {
                    check(localLibrary.await() != null) { "Could not restore the local library" }
                    playlists = playlists + DesktopPlaylist(title = title, songs = matched)
                    persistence.savePlaylists(playlists)
                }
                return "Imported ${matched.size} of ${tracks.size} songs into " +
                    (if (toAccount) "YouTube Music" else "a local playlist") +
                    (if (missing.isNotEmpty()) ". ${missing.size} songs could not be matched." else ".")

    }

    /** Opens a validated backup and lets the listener choose where to restore it. */
    fun importBitChordPlaylistJson() {
        if (pendingPlaylistJsonImport != null || playlistJsonImportBusy) return
        val source = DesktopPlaylistExport.chooseJsonSource() ?: return
        scope.launch {
            val decoded = runCatching {
                withContext(Dispatchers.IO) { DesktopPlaylistExport.readJson(source) }
            }
            if (decoded.isFailure) {
                DesktopPlayerHost.showMessage(
                    "Could not import playlist: " + (decoded.exceptionOrNull()?.message ?: "Invalid backup file"),
                )
                return@launch
            }
            pendingPlaylistJsonImport = decoded.getOrThrow()
            playlistJsonImportError = null
            playlistJsonImportProgress = null
        }
    }

    fun finishPlaylistJsonImport(message: String) {
        pendingPlaylistJsonImport = null
        playlistJsonImportError = null
        playlistJsonImportProgress = null
        DesktopPlayerHost.showMessage(message)
    }

    fun restorePlaylistJsonOnDevice() {
        val backup = pendingPlaylistJsonImport ?: return
        if (playlistJsonImportBusy) return
        playlistJsonImportBusy = true
        playlistJsonImportError = null
        playlistJsonImportProgress = "Saving playlist on this device…"
        scope.launch {
            try {
                check(localLibrary.await() != null) { "Could not restore the local library." }
                val updated = playlists + DesktopPlaylist(title = backup.title, songs = backup.songs)
                withContext(Dispatchers.IO) { persistence.savePlaylists(updated) }
                playlists = updated
                finishPlaylistJsonImport(
                    "Restored '" + backup.title + "' with " + backup.songs.size + " tracks to On device.",
                )
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                playlistJsonImportError = failure.message ?: "Could not save the local playlist."
            } finally {
                playlistJsonImportBusy = false
            }
        }
    }

    fun restorePlaylistJsonToAccount() {
        val backup = pendingPlaylistJsonImport ?: return
        if (playlistJsonImportBusy) return
        if (!youtubeSignedIn || !DesktopYouTubeAuth.isSignedIn) {
            playlistJsonImportError = "Sign in to YouTube Music before restoring to your account."
            return
        }
        val remoteSongs = backup.songs.filter { song ->
            song.isAvailable && DesktopSearchClient.isVideoId(song.videoId)
        }
        if (remoteSongs.isEmpty()) {
            playlistJsonImportError = "This backup has no available YouTube Music tracks to restore remotely."
            return
        }

        playlistJsonImportBusy = true
        playlistJsonImportError = null
        playlistJsonImportProgress = "Creating a new private playlist…"
        scope.launch {
            var createdPlaylistId: String? = null
            var addedCount = 0
            var restoredRows: List<Song> = emptyList()
            try {
                val playlistId = DesktopSearchClient.createPlaylist(
                    title = backup.title,
                    privacy = PlaylistPrivacy.PRIVATE,
                ).getOrThrow()
                createdPlaylistId = playlistId
                val browseId = "VL" + playlistId

                remoteSongs.chunked(50).forEachIndexed { chunkIndex, chunk ->
                    playlistJsonImportProgress =
                        "Adding tracks: " + addedCount + " of " + remoteSongs.size + "…"
                    val added = DesktopSearchClient.addToPlaylistEntries(
                        playlistId,
                        chunk.map(Song::videoId),
                    ).getOrThrow()
                    val expectedCounts = chunk.groupingBy(Song::videoId).eachCount()
                    val addedCounts = added.groupingBy { it.first }.eachCount()
                    val addedEntryIds = added.map { it.second }
                    check(
                        added.size == chunk.size &&
                            addedCounts == expectedCounts &&
                            addedEntryIds.all(String::isNotBlank) &&
                            addedEntryIds.size == addedEntryIds.distinct().size
                    ) {
                        "YouTube Music did not confirm every entry in batch " + (chunkIndex + 1) +
                            ". The private playlist was kept; refresh it before retrying."
                    }
                    addedCount += chunk.size
                }

                playlistJsonImportProgress = "Restoring the original playlist order…"
                val currentRows = DesktopSearchClient.playlistEntries(browseId).getOrThrow()
                val expectedVideoIds = remoteSongs.map(Song::videoId)
                val targetOrder = remotePlaylistRestoreOrder(expectedVideoIds, currentRows)
                    ?: error(
                        "The playlist entries returned by YouTube Music did not match the backup. " +
                            "The new private playlist was kept; its current contents are shown in your library."
                    )
                val currentOrder = currentRows.map { row ->
                    row.setVideoId?.takeIf(String::isNotBlank)
                        ?: error("YouTube Music returned an entry without a stable ID.")
                }
                if (currentOrder != targetOrder) {
                    DesktopSearchClient.reorderPlaylist(playlistId, currentOrder, targetOrder).getOrThrow()
                }

                playlistJsonImportProgress = "Verifying the restored playlist…"
                restoredRows = DesktopSearchClient.playlistEntries(browseId).getOrThrow()
                val verifiedOrder = remotePlaylistRestoreOrder(expectedVideoIds, restoredRows)
                check(
                    verifiedOrder == targetOrder &&
                        restoredRows.map(Song::videoId) == expectedVideoIds
                ) {
                    "YouTube Music did not confirm the backup's exact track order. " +
                        "The private playlist was kept; check it before retrying."
                }

                editPlaylistShelf { items ->
                    listOf(
                        ShelfItem(
                            title = backup.title,
                            subtitle = remoteSongs.size.toString() + " songs",
                            thumbnailUrl = restoredRows.firstOrNull()?.thumbnailUrl,
                            videoId = null,
                            browseId = browseId,
                        ),
                    ) + items.filterNot { it.browseId == browseId }
                }
                libraryStale = true

                val skipped = backup.songs.size - remoteSongs.size
                finishPlaylistJsonImport(
                    "Created private playlist '" + backup.title + "' with " + remoteSongs.size +
                        " tracks in the original order." +
                        (if (skipped > 0) " " + skipped + " local or unavailable entries were skipped." else "")
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val createdId = createdPlaylistId
                if (createdId == null) {
                    playlistJsonImportError = failure.message ?: "Could not create the private playlist."
                } else {
                    // Keep a partially restored playlist visible. Never delete a playlist that
                    // YouTube may already have accepted, and never tell the user to retry blindly.
                    val browseId = "VL" + createdId
                    restoredRows = DesktopSearchClient.playlistEntries(browseId).getOrNull().orEmpty()
                    editPlaylistShelf { items ->
                        listOf(
                            ShelfItem(
                                title = backup.title,
                                subtitle = restoredRows.size.toString() + " songs",
                                thumbnailUrl = restoredRows.firstOrNull()?.thumbnailUrl
                                    ?: remoteSongs.firstOrNull()?.thumbnailUrl,
                                videoId = null,
                                browseId = browseId,
                            ),
                        ) + items.filterNot { it.browseId == browseId }
                    }
                    libraryStale = true
                    val skipped = backup.songs.size - remoteSongs.size
                    finishPlaylistJsonImport(
                        "The private playlist '" + backup.title + "' was created, but the import stopped after " +
                            restoredRows.size + " confirmed tracks. Refresh it and inspect its contents before retrying. " +
                            (failure.message ?: "The final order could not be confirmed.") +
                            (if (skipped > 0) " " + skipped + " local or unavailable entries were omitted." else "")
                    )
                }
            } finally {
                playlistJsonImportBusy = false
            }
        }
    }

    LaunchedEffect(destination, openedCollection?.browseId, openedArtist?.browseId, openedBrowse?.title) {
        DesktopSongSelection.clear()
    }

    val shortcutBlockedByModal = showFirstLaunchWelcome ||
        pendingPlaylistJsonImport != null ||
        overlays.accounts || overlays.signIn || overlays.playlistDialog || overlays.spotifyImport ||
        playlistTarget != null || overlays.rename || overlays.delete || overlays.downloadManager ||
        overlays.lastfmLogin || overlays.listenBrainzToken || overlays.discordToken ||
        overlays.listenTogether || overlays.audioOutputAnchor != null || overlays.pipeline || playerMenuOpen

    val playerBackDepth = PlayerBack.depth.value
    var previousPlayerBackDepth by remember { mutableStateOf(playerBackDepth) }
    var shortcutNowPlayingWasOpen by remember { mutableStateOf(overlays.nowPlaying) }

    // A lyric row (and several other player controls) is focusable on desktop. If that row is
    // clicked and the lyrics layer is then closed, the focused node leaves composition. Compose
    // can legitimately end up with no focused descendant at all, so the root preview shortcut
    // handler stops receiving keys. PlayerBack is the authoritative stack for those inner player
    // layers; when the final layer disappears, hand keyboard ownership back to the app root.
    LaunchedEffect(playerBackDepth) {
        val previous = previousPlayerBackDepth
        previousPlayerBackDepth = playerBackDepth
        if (previous > 0 && playerBackDepth == 0 && overlays.nowPlaying) {
            androidx.compose.runtime.withFrameNanos { }
            if (PlayerBack.depth.value != 0 || !overlays.nowPlaying || shortcutBlockedByModal ||
                overlays.shortcuts || overlays.quickSearch || shortcutEditorFocused
            ) {
                return@LaunchedEffect
            }
            shortcutDispatcher.reset()
            quickSearchKeys.reset()
            repeat(3) {
                if (PlayerBack.depth.value != 0 || !overlays.nowPlaying || shortcutBlockedByModal ||
                    overlays.shortcuts || overlays.quickSearch || shortcutEditorFocused
                ) {
                    return@LaunchedEffect
                }
                if (runCatching { shortcutRootFocusRequester.requestFocus() }.getOrDefault(false)) {
                    return@LaunchedEffect
                }
                androidx.compose.runtime.withFrameNanos { }
            }
        }
    }

    // Closing the whole player can remove the same focused lyric/control node one level later.
    // Repair that transition too, including mouse-driven dismissals that never pass through Escape.
    LaunchedEffect(overlays.nowPlaying) {
        val wasOpen = shortcutNowPlayingWasOpen
        shortcutNowPlayingWasOpen = overlays.nowPlaying
        if (wasOpen && !overlays.nowPlaying) {
            androidx.compose.runtime.withFrameNanos { }
            shortcutDispatcher.reset()
            quickSearchKeys.reset()
            repeat(3) {
                if (overlays.nowPlaying || shortcutBlockedByModal || overlays.shortcuts ||
                    overlays.quickSearch || shortcutEditorFocused
                ) {
                    return@LaunchedEffect
                }
                if (runCatching { shortcutRootFocusRequester.requestFocus() }.getOrDefault(false)) {
                    return@LaunchedEffect
                }
                androidx.compose.runtime.withFrameNanos { }
            }
        }
    }

    // Focusable Compose popups/dropdowns may temporarily move native window focus away from the
    // main scene without being represented by DesktopOverlays (context menus and DropdownMenu are
    // examples). When the main window comes back, repair keyboard ownership after the popup has
    // actually disappeared. Waiting a frame also lets a Search editor restore itself first.
    LaunchedEffect(shortcutWindowInfo.isWindowFocused) {
        val wasFocused = shortcutWindowWasFocused
        shortcutWindowWasFocused = shortcutWindowInfo.isWindowFocused
        if (!wasFocused && shortcutWindowInfo.isWindowFocused) {
            androidx.compose.runtime.withFrameNanos { }
            yield()
            shortcutDispatcher.reset()
            quickSearchKeys.reset()
            if (overlays.quickSearch) {
                runCatching { quickSearchFocusRequester.requestFocus() }
            } else if (!shortcutEditorFocused && !shortcutBlockedByModal) {
                repeat(3) {
                    if (shortcutEditorFocused || overlays.quickSearch || shortcutBlockedByModal) {
                        return@LaunchedEffect
                    }
                    if (runCatching { shortcutRootFocusRequester.requestFocus() }.getOrDefault(false)) {
                        return@LaunchedEffect
                    }
                    androidx.compose.runtime.withFrameNanos { }
                }
            }
        }
    }

    // Rows/buttons inside these overlays can own Compose focus. When the overlay is removed, Compose
    // does not always hand focus back to the page automatically, leaving the root shortcut handler
    // with no focused descendant. Retry for a few frames: requestFocus can legally return false
    // while the disappearing popup still owns the focus transaction.
    var shortcutModalWasBlocking by remember { mutableStateOf(shortcutBlockedByModal) }
    LaunchedEffect(shortcutBlockedByModal) {
        val wasBlocking = shortcutModalWasBlocking
        shortcutModalWasBlocking = shortcutBlockedByModal
        if (wasBlocking && !shortcutBlockedByModal) {
            yield()
            shortcutDispatcher.reset()
            quickSearchKeys.reset()
            repeat(3) {
                if (shortcutEditorFocused || overlays.quickSearch || overlays.shortcuts || shortcutBlockedByModal) {
                    return@LaunchedEffect
                }
                if (runCatching { shortcutRootFocusRequester.requestFocus() }.getOrDefault(false)) {
                    return@LaunchedEffect
                }
                androidx.compose.runtime.withFrameNanos { }
            }
        }
    }

    // Wait for the overlay's focused field to leave composition. If another dialog took over,
    // defer restoration rather than stealing its focus. The old Search query is never modified.
    LaunchedEffect(quickSearchRestorePending, overlays.quickSearch, shortcutBlockedByModal, overlays.shortcuts) {
        if (quickSearchRestorePending && !overlays.quickSearch && !shortcutBlockedByModal && !overlays.shortcuts) {
            focusManager.clearFocus()
            shortcutEditorFocused = false
            shortcutDispatcher.reset()
            quickSearchKeys.reset()
            repeat(3) {
                androidx.compose.runtime.withFrameNanos { }
                if (shortcutEditorFocused || overlays.quickSearch || shortcutBlockedByModal || overlays.shortcuts) {
                    return@LaunchedEffect
                }
                if (runCatching { shortcutRootFocusRequester.requestFocus() }.getOrDefault(false)) {
                    quickSearchRestorePending = false
                    return@LaunchedEffect
                }
            }
            // Do not leave the flag permanently armed if this window is being hidden/closed.
            quickSearchRestorePending = false
        }
    }

    val pipController = pipHost.controller
    fun openPip() {
        if (pipController.show()) {
            dismissExpandedPlayerForNavigation()
        } else DesktopPlayerHost.showMessage("Picture in picture is unavailable; playback continues")
    }

    MaterialTheme(
        colorScheme = desktopColorScheme(),
        typography = desktopTypography(DesktopFontSettings.mode),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides DesktopForeground,
            LocalNowPlaying provides DesktopNowPlayingState(
                song = playback.song,
                isPlaying = playback.isPlaying,
                isBuffering = playbackBuffering,
                position = playerPosition,
            ),
            LocalDesktopAccentMode provides desktopAccentMode,
            LocalDesktopReduceAnimation provides desktopReduceAnimation,
            LocalDesktopAmbientArtworkUrl provides selectedSong?.thumbnailUrl,
            LocalDesktopCompactHeadings provides true,
            LocalDesktopShortcutTextFocus provides { shortcutEditorFocused = it },
            LocalDesktopShortcutModalVisible provides {
                showFirstLaunchWelcome || overlays.shortcuts || overlays.quickSearch
            },
        ) {
            // The frosted material belongs to the actual Home feed, not to nested browse pages
            // that happen to retain LISTEN_NOW as their primary destination.
            val homePanelUsesGlass = destination == DesktopDestination.LISTEN_NOW &&
                !showMoodGrid &&
                overlays.settingsPage == null &&
                !overlays.replay &&
                openedArtist == null &&
                openedCollection == null &&
                openedBrowse == null &&
                openedLocalShelf == null
            val artistPageVisible = openedArtist != null &&
                overlays.settingsPage == null && !overlays.replay && openedBrowse == null
            val releaseCollectionPageVisible = openedCollection?.type in setOf(BrowseType.PLAYLIST, BrowseType.ALBUM) &&
                overlays.settingsPage == null && !overlays.replay && openedBrowse == null
            val appWideArtworkAmbience by DesktopArtworkAmbienceSettings.appWideEnabled.collectAsState()
            val ambientArtworkUrl = LocalDesktopAmbientArtworkUrl.current
                .takeIf { appWideArtworkAmbience && !overlays.replay }
            DesktopFrame(
                // The phone's page is black, not the near-black of its cards.
                containerColor = DesktopBackground,
                sidebarCollapsed = sidebarCollapsed,
                sidebarDrawerOpen = sidebarDrawerOpen,
                onSidebarCollapsedChange = { collapsed ->
                    sidebarCollapsed = collapsed
                    persistence.saveString("sidebar_collapsed", collapsed.toString())
                },
                onSidebarDrawerOpenChange = { sidebarDrawerOpen = it },
                hasFloatingPlayer = !oldTopPlayerEnabled,
                fullBleedTop = artistPageVisible || releaseCollectionPageVisible,
                menuPortal = menuPortal,
                onMenuClosed = { runCatching { shortcutRootFocusRequester.requestFocus() } },
                // Only Replay dresses itself; everywhere else the chrome sits on the plain surface.
                backdrop = { transparentBase ->
                    Box(Modifier.fillMaxSize().then(
                        if (destination == DesktopDestination.SEARCH) {
                            Modifier.hazeSource(fullSearchHaze, zIndex = -1f)
                        } else Modifier,
                    )) {
                        DesktopPageBackdrop(
                            artworkUrl = replaySummary.songs.firstOrNull()?.song?.thumbnailUrl
                                .takeIf { overlays.replay && DesktopTheme.isDark },
                            ambientArtworkUrl = ambientArtworkUrl,
                            transparentBase = transparentBase,
                        )
                    }
                },
                modifier = Modifier
                    .drawWithContent {
                        DesktopFramePerformanceDiagnostics.onFrameDrawn()
                        drawContent()
                        startup.shellDrawn()
                        if (homeVisible && homeIdentity == selectedHomeIdentity && homeState is UiState.Success) {
                            DesktopStartupDiagnostics.once(
                                if (homeFromCache) DesktopStartupDiagnostics.Milestone.HOME_CACHE_RENDERED
                                else DesktopStartupDiagnostics.Milestone.HOME_FRESH_RENDERED,
                            )
                        }
                    }
                    .focusRequester(shortcutRootFocusRequester)
                    // Global desktop shortcuts live in the preview phase. Focusable Compose
                    // controls activate themselves from Space/Enter during the bubble phase;
                    // handling shortcuts here keeps a focused player/lyrics/button from stealing
                    // Space before Play/Pause sees it.
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown && event.type != KeyEventType.KeyUp) {
                            return@onPreviewKeyEvent false
                        }

                        val pressed = event.type == KeyEventType.KeyDown
                        val shortcutKey = DesktopShortcutKey(
                            keyCode = event.key.nativeKeyCode,
                            ctrl = event.isCtrlPressed,
                            alt = event.isAltPressed,
                            shift = event.isShiftPressed,
                            pressed = pressed,
                        )

                        // Quick Search owns navigation and play/dismiss keys, while ordinary
                        // editing goes to its field. Its pending releases are drained even after a
                        // mouse dismissal, before the page/player behind it can see those events.
                        val quickAction = quickSearchKeys.handle(
                            keyCode = shortcutKey.keyCode,
                            pressed = pressed,
                            active = overlays.quickSearch,
                            ctrl = shortcutKey.ctrl,
                            alt = shortcutKey.alt,
                            shift = shortcutKey.shift,
                            meta = event.isMetaPressed,
                            globalShortcut = DesktopShortcut.matching(
                                shortcutKey.keyCode, shortcutKey.ctrl, shortcutKey.alt, shortcutKey.shift,
                            ) != null,
                        )
                        if (quickAction != DesktopQuickSearchKeyAction.PASS) {
                            if (!pressed) shortcutDispatcher.release(shortcutKey.keyCode)
                            when (quickAction) {
                                DesktopQuickSearchKeyAction.PREVIOUS -> quickSearchState.move(-1)
                                DesktopQuickSearchKeyAction.NEXT -> quickSearchState.move(1)
                                DesktopQuickSearchKeyAction.PLAY -> {
                                    if (quickSearchState.isSearchAllSelected()) {
                                        openQuickSearchInFullSearch(quickSearchState.state.value.query)
                                    } else {
                                        quickSearchState.selected()?.let { selectQuickSearchResult(it, keepOpen = false) }
                                    }
                                }
                                DesktopQuickSearchKeyAction.PLAY_KEEP_OPEN -> {
                                    // Shift+Enter retains the current song playback behavior; it must not
                                    // navigate when the Search all footer is selected.
                                    quickSearchState.selected()?.let {
                                        if (it is SearchResult.Track || it is SearchResult.TopTrack) {
                                            selectQuickSearchResult(it, keepOpen = true)
                                        }
                                    }
                                }
                                DesktopQuickSearchKeyAction.DISMISS -> dismissQuickSearch()
                                DesktopQuickSearchKeyAction.FOCUS_QUERY -> runCatching { quickSearchFocusRequester.requestFocus() }
                                else -> Unit
                            }
                            return@onPreviewKeyEvent true
                        }
                        if (overlays.quickSearch) {
                            // The opening Ctrl+K was captured by the normal dispatcher.
                            return@onPreviewKeyEvent !pressed && shortcutDispatcher.release(shortcutKey.keyCode)
                        }
                        if (menuPortal.entry.value != null) {
                            // The in-window menu owns keys while open, just as the old focusable
                            // Popup did. Keep dispatcher release bookkeeping in sync.
                            if (!pressed) shortcutDispatcher.release(shortcutKey.keyCode)
                            return@onPreviewKeyEvent false
                        }

                        // Release bookkeeping before looking at the current focus/modal state.
                        // Focus can move between key-down and key-up (Ctrl+K is the obvious case).
                        if (!pressed) {
                            val capturedShortcut = shortcutDispatcher.release(shortcutKey.keyCode)

                            if (capturedShortcut) return@onPreviewKeyEvent true

                            return@onPreviewKeyEvent when (event.key) {
                                Key.MediaPlayPause -> {
                                    if (selectedSong != null) togglePlayPauseFromUser()
                                    true
                                }
                                Key.MediaNext -> {
                                    playNext()
                                    true
                                }
                                Key.MediaPrevious -> {
                                    playPrevious()
                                    true
                                }
                                Key.DirectionLeft -> if (event.isAltPressed && !overlays.nowPlaying) {
                                    goBack()
                                    true
                                } else {
                                    false
                                }
                                // One layer at a time, innermost first. A text editor is a layer too:
                                // Escape leaves it without navigating away, then keyboard shortcuts
                                // immediately belong to the app again.
                                Key.Escape -> when {
                                    overlays.shortcuts -> {
                                        overlays.shortcuts = false
                                        true
                                    }
                                    sidebarDrawerOpen -> {
                                        sidebarDrawerOpen = false
                                        true
                                    }
                                    DesktopSongSelection.hasSelection -> {
                                        DesktopSongSelection.clear()
                                        true
                                    }
                                    overlays.nowPlaying && PlayerBack.dispatch() -> true
                                    MixViewRequest.open -> {
                                        MixViewRequest.open = false
                                        true
                                    }
                                    // The OS fullscreen layer is above Now Playing. Exiting it
                                    // must not leave the main window fullscreen without controls.
                                    DesktopWindowMode.exitOnEscape() -> true
                                    overlays.nowPlaying -> {
                                        overlays.nowPlaying = false
                                        true
                                    }
                                    overlays.sidePanel != null -> {
                                        overlays.sidePanel = null
                                        true
                                    }
                                    shortcutEditorFocused -> {
                                        releaseShortcutTextFocus()
                                        true
                                    }
                                    overlays.settingsPage != null &&
                                        !overlays.lastfmLogin && !overlays.listenBrainzToken && !overlays.discordToken -> {
                                        goBack()
                                        true
                                    }
                                    else -> false
                                }
                                else -> false
                            }
                        }

                        if (
                            pressed && event.key == Key.A && event.isCtrlPressed &&
                            !event.isAltPressed && !event.isMetaPressed &&
                            !shortcutEditorFocused && !searchInputFocused &&
                            !shortcutBlockedByModal && !overlays.quickSearch &&
                            openedCollection?.type == BrowseType.PLAYLIST
                        ) {
                            openedCollection?.let { collection ->
                                DesktopSongSelection.selectAll(
                                    collection.songs,
                                    hasMorePages = collection.continuation != null || collectionLoadingMore,
                                )
                            }
                            return@onPreviewKeyEvent true
                        }

                        val shortcut = shortcutDispatcher.dispatch(
                            shortcutKey,
                            editableFocused = shortcutEditorFocused,
                            shortcutsModalOpen = overlays.shortcuts,
                            anotherModalOpen = shortcutBlockedByModal,
                        ) ?: return@onPreviewKeyEvent false

                        when (shortcut) {
                            DesktopShortcut.QUICK_SEARCH -> openQuickSearch()
                            DesktopShortcut.SEARCH_PAGE -> selectDestination(DesktopDestination.SEARCH)
                            DesktopShortcut.SHOW_SHORTCUTS -> overlays.shortcuts = !overlays.shortcuts
                            DesktopShortcut.PLAY_PAUSE -> togglePlayPauseFromUser()
                            DesktopShortcut.PREVIOUS -> playPrevious()
                            DesktopShortcut.NEXT -> playNext()
                            DesktopShortcut.SEEK_BACKWARD ->
                                if (selectedSong != null) seekPlayer(playbackEngine.state.value.positionMs - 5_000L)
                            DesktopShortcut.SEEK_FORWARD ->
                                if (selectedSong != null) seekPlayer(playbackEngine.state.value.positionMs + 5_000L)
                            DesktopShortcut.VOLUME_UP -> {
                                volume = (volume + 0.05f).coerceIn(0f, 1f)
                                persistence.saveString("volume", volume.toString())
                            }
                            DesktopShortcut.VOLUME_DOWN -> {
                                volume = (volume - 0.05f).coerceIn(0f, 1f)
                                persistence.saveString("volume", volume.toString())
                            }
                            DesktopShortcut.SHUFFLE -> setShuffle(!shuffle)
                            DesktopShortcut.REPEAT -> if (!DesktopListenTogether.state.value.controlsLocked) {
                                repeatMode = repeatMode.next()
                                persistence.saveString("repeat_mode", repeatMode.name)
                            }
                            DesktopShortcut.HOME -> selectDestination(DesktopDestination.LISTEN_NOW)
                            DesktopShortcut.LYRICS -> overlays.toggleSidePanel(DesktopSidePanel.LYRICS)
                        }
                        true
                    }
                    .focusable(),
                sidebar = { collapsed, onToggleCollapse, dismissDrawer ->
                    DesktopSidebar(
                        collapsed = collapsed,
                        onToggleCollapse = onToggleCollapse,
                        destination = destination,
                        settingsOpen = overlays.settingsPage != null,
                        accountPlaylists = sidebarAccountPlaylists,
                        localPlaylists = playlists,
                        openedCollectionId = openedCollection?.browseId,
                        nowPlayingSourceType = playback.song?.playbackSourceType,
                        nowPlayingSourceId = playback.song?.playbackSourceId,
                        openedPlaylistFolderId = openedPlaylistFolderId,
                        organization = playlistOrganization,
                        onOpenPlaylistFolder = ::openPlaylistFolder,
                        onCreateFolder = {
                            folderEditorTarget = null
                            folderEditorOpen = true
                        },
                        onEditFolder = { folder ->
                            folderEditorTarget = folder
                            folderEditorOpen = true
                        },
                        onDeleteFolder = { folder -> folderDeleteTarget = folder },
                        accountName = activeAccount?.name?.takeIf(String::isNotBlank) ?: "Sign in",
                        accountIdentity = "$activeAccountId/$activeProfileId",
                        accountId = activeAccount?.accountId,
                        youtubeSignedIn = youtubeSignedIn,
                        accountAvatar = activeAccount?.avatar
                            ?: activeAccount?.profiles?.firstOrNull()?.avatar,
                        // Account switching belongs in the sidebar for both player layouts.
                        showAccountInSidebar = true,
                        onOpenAccounts = {
                            dismissDrawer()
                            DesktopTrackLog.log("accounts: opening the switcher")
                            overlays.accounts = true
                        },
                        onOpenQuickSearch = {
                            dismissDrawer()
                            openQuickSearch()
                        },
                        onDestinationSelected = {
                            dismissDrawer()
                            selectDestination(it)
                        },
                        onOpenAccountPlaylist = {
                            dismissDrawer()
                            openShelfItem(it, PLAYLISTS_SHELF)
                        },
                        onBuildPlaylistMenuActions = ::buildSidebarPlaylistMenuActions,
                        onOpenLocalPlaylist = {
                            dismissDrawer()
                            openPlaylist(it)
                        },
                        onDropAccountPlaylist = ::addSongsToAccountPlaylist,
                        onDropLocalPlaylist = ::addSongsToLocalPlaylist,
                        onOpenSettings = {
                            dismissDrawer()
                            openSettings()
                        },
                    )
                },
                topBar = { _ ->
                    if (oldTopPlayerEnabled) {
                        DesktopTopBar(
                            song = selectedSong ?: liveQueue.current,
                            isPlaying = playback.isPlaying,
                            isLoading = playbackBuffering,
                            previousEnabled = liveQueue.hasPrevious || playerPosition.positionMs > BACK_RESTARTS_AFTER_MS,
                            progress = if (playback.durationMs > 0L) playerPosition.positionMs.toFloat() / playback.durationMs.toFloat() else 0f,
                            volume = playback.volume,
                            shuffle = shuffle,
                            repeatMode = repeatMode,
                            onPlayPause = ::togglePlayPauseFromUser,
                            onPrevious = ::playPrevious,
                            onNext = ::playNext,
                            onShuffleChange = ::setShuffle,
                            onRepeatModeChange = {
                                repeatMode = it
                                persistence.saveString("repeat_mode", it.name)
                            },
                            onOpenNowPlaying = {
                                releaseShortcutTextFocus()
                                overlays.nowPlaying = true
                            },
                            onVolumeChange = {
                                volume = it
                                persistence.saveString("volume", it.toString())
                            },
                            onOpenAudioOutput = { overlays.audioOutputAnchor = it },
                            onOpenPip = ::openPip,
                            onOpenLyrics = {
                                releaseShortcutTextFocus()
                                overlays.toggleSidePanel(DesktopSidePanel.LYRICS)
                            },
                            onOpenQueue = {
                                releaseShortcutTextFocus()
                                overlays.toggleSidePanel(DesktopSidePanel.QUEUE)
                            },
                            onOpenDetails = {
                                releaseShortcutTextFocus()
                                overlays.toggleSidePanel(DesktopSidePanel.DETAILS)
                            },
                            sidePanel = overlays.sidePanel,
                        )
                    }
                },
                bottomBar = { compact ->
                    val current = selectedSong ?: liveQueue.current
                    val muted by playbackEngine.muted.collectAsState()
                    val pipOpen by pipController.open.collectAsState()
                    DesktopBottomChrome(
                        compact = compact,
                        destination = destination,
                        settingsOpen = overlays.settingsPage != null,
                        showPlayer = !oldTopPlayerEnabled,
                        song = current,
                        isPlaying = playback.isPlaying,
                        isLoading = playbackBuffering,
                        previousEnabled = liveQueue.hasPrevious || playerPosition.positionMs > BACK_RESTARTS_AFTER_MS,
                        progress = if (playback.durationMs > 0L) playerPosition.positionMs.toFloat() / playback.durationMs.toFloat() else 0f,
                        volume = volume,
                        muted = muted,
                        onToggleMute = playbackEngine::toggleMute,
                        pipOpen = pipOpen,
                        audioOutputOpen = overlays.audioOutputAnchor != null,
                        shuffle = shuffle,
                        repeatMode = repeatMode,
                        sidePanel = overlays.sidePanel,
                        onDestinationSelected = ::selectDestination,
                        onExpand = {
                            releaseShortcutTextFocus()
                            overlays.nowPlaying = true
                        },
                        onPlayPause = ::togglePlayPauseFromUser,
                        onPrevious = ::playPrevious,
                        onNext = ::playNext,
                        onShuffleChange = ::setShuffle,
                        onRepeatModeChange = {
                            repeatMode = it
                            persistence.saveString("repeat_mode", it.name)
                        },
                        onVolumeChange = {
                            volume = it
                            persistence.saveString("volume", it.toString())
                        },
                        onOpenAudioOutput = { overlays.audioOutputAnchor = it },
                        onOpenPip = ::openPip,
                        onOpenLyrics = {
                            releaseShortcutTextFocus()
                            overlays.toggleSidePanel(DesktopSidePanel.LYRICS)
                        },
                        onOpenQueue = {
                            releaseShortcutTextFocus()
                            overlays.toggleSidePanel(DesktopSidePanel.QUEUE)
                        },
                        onOpenDetails = {
                            releaseShortcutTextFocus()
                            overlays.toggleSidePanel(DesktopSidePanel.DETAILS)
                        },
                        liked = current?.videoId in likedIds,
                        onToggleLike = current?.takeIf { youtubeSignedIn || it.localUri != null }
                            ?.let { song -> { toggleLike(song) } },
                        songMenu = if (current != null) {
                            { miniPlayerActions ->
                                Box {
                                    DesktopMoreButton(
                                        onClick = { miniPlayerMenuOpen = true },
                                        tint = miniPlayerActionTint(miniPlayerMenuOpen),
                                    )
                                    if (miniPlayerMenuOpen) {
                                        playerTrackMenu(current, onDismiss = { miniPlayerMenuOpen = false }, miniPlayerActions = miniPlayerActions)
                                    }
                                }
                            }
                        } else null,
                    )
                },
                trailing = {
                    val current = selectedSong
                    val localPlaylistIds = playlists.mapTo(HashSet()) { it.id }
                    val detailsPlaylistTitle = current
                        ?.takeIf { song ->
                            isDesktopPlaylistPlaybackOrigin(
                                song.playbackSourceType,
                                song.playbackSourceId,
                                localPlaylistIds,
                            )
                        }
                        ?.playbackSource
                        ?.takeIf(String::isNotBlank)
                    val detailsPlaylistOpen: (() -> Unit)? = current?.let { song ->
                        val sourceId = song.playbackSourceId
                        if (song.playbackSourceType != PlaybackSourceType.BROWSE || sourceId.isNullOrBlank()) {
                            null
                        } else {
                            val localPlaylist = playlists.firstOrNull { it.id == sourceId }
                            val playlistBrowseId = desktopPlaylistBrowseIdForPlayback(sourceId)
                            when {
                                localPlaylist != null -> ({
                                    overlays.sidePanel = null
                                    openPlaylist(localPlaylist)
                                })
                                playlistBrowseId != null -> ({
                                    overlays.sidePanel = null
                                    openCollection(
                                        playlistBrowseId,
                                        BrowseItem(
                                            browseId = playlistBrowseId,
                                            title = song.playbackSource.orEmpty(),
                                            subtitle = "",
                                            thumbnailUrl = null,
                                            type = BrowseType.PLAYLIST,
                                        ),
                                    )
                                })
                                else -> null
                            }
                        }
                    }
                    DesktopSidePanelColumn(
                        panel = overlays.sidePanel,
                        blurBackground = homePanelUsesGlass,
                        onClose = { overlays.sidePanel = null },
                        headerSubtitle = detailsPlaylistTitle,
                        headerSubtitleOnClick = detailsPlaylistOpen.takeIf { detailsPlaylistTitle != null },
                    ) { which ->
                        if (current == null) {
                            DesktopSidePanelEmptyState(which)
                            return@DesktopSidePanelColumn
                        }
                        when (which) {
                            DesktopSidePanel.LYRICS -> {
                                val song = checkNotNull(current)
                                LyricsSidePanel(
                                song = song,
                                isPlaying = playback.isPlaying,
                                position = playerPosition,
                                lyrics = sharedLyrics,
                                lyricsSource = sharedLyricsSource,
                                lyricsProviderStates = providerStates,
                                onSelectLyricsProvider = { source -> selectedSong?.let { lyricsOnly = it.videoId to source.label } },
                                lyricsUnavailable = sharedLyricsUnavailable,
                                onSeek = ::seekPlayer,
                                modifier = Modifier.fillMaxSize(),
                                )
                            }
                            DesktopSidePanel.QUEUE -> QueueSidePanel(
                                queue = liveQueue.songs,
                                queueIndex = liveQueue.index,
                                autoplayEnabled = DesktopAutoplay.enabled(partyState, autoplay),
                                showAutoplayHeading = false,
                                onJumpTo = ::playQueueIndex,
                                onRemove = ::removeFromQueue,
                                onMove = ::moveInQueue,
                                onClear = ::clearQueue,
                                modifier = Modifier.fillMaxSize(),
                                showTitle = false,
                            )
                            DesktopSidePanel.DETAILS -> {
                                val song = checkNotNull(current)
                                DesktopNowPlayingDetailsPanel(
                                song = song,
                                isPlaying = playback.isPlaying,
                                signedIn = youtubeSignedIn,
                                likeStatus = when (song.videoId) {
                                    in likedIds -> LikeStatus.LIKE
                                    in dislikedIds -> LikeStatus.DISLIKE
                                    else -> LikeStatus.INDIFFERENT
                                },
                                onToggleLike = { toggleLike(song) },
                                lyrics = sharedLyrics,
                                lyricsLoading = lyricsLoading,
                                position = playerPosition,
                                queue = liveQueue.songs,
                                queueIndex = liveQueue.index,
                                onShowLyrics = { overlays.sidePanel = DesktopSidePanel.LYRICS },
                                onShowQueue = { overlays.sidePanel = DesktopSidePanel.QUEUE },
                                onPlayQueueIndex = ::playQueueIndex,
                                onOpenArtist = { id, name ->
                                    // Keep Now Playing open while the artist page changes underneath it.
                                    if (id != null) {
                                        openArtist(id, name)
                                    } else {
                                        scope.launch {
                                            YtMusicRepository.findArtistPageId(name).getOrNull()
                                                ?.let { found -> openArtist(found, name) }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                },
                overlay = {
                    DesktopPlayerSheet(
                        onOpenPip = ::openPip,
                        dragToDismiss = !videoBetaEnabled || selectedSong?.isVideo != true,
                        visible = overlays.nowPlaying && selectedSong != null,
                        onDismiss = {
                            DesktopWindowMode.exit()
                            overlays.nowPlaying = false
                        },
                    ) { windowWidth, windowHeight ->
                        val current = selectedSong ?: return@DesktopPlayerSheet
                        val continuousBackdropMotion by DesktopPlayerThemeSettings.continuousBackdropMotion.collectAsState()
                        val playerSong = playerSongWithLinks(current)
                        val bestPartTrack = current.videoId to current.queueEntryId
                        val bestPartDuration = playback.song?.takeIf {
                            (it.videoId to it.queueEntryId) == bestPartTrack
                        }?.let { playback.durationMs } ?: 0L
                        val bestPartStart = if (
                            overlays.nowPlaying && showBestPart && !partyState.controlsLocked &&
                            !(videoBetaEnabled && current.isVideo) &&
                            bestPartDuration >= BestPart.MIN_SONG_MS
                        ) {
                            // The result state is replaced synchronously on a track change. A late
                            // curve can never light up the new track's button. Lyrics reuse the
                            // existing provider request and are only read for this track.
                            val answer = remember(bestPartTrack, current.localUri, current.localPath) {
                                mutableStateOf<BestPartLookupResult?>(null)
                            }
                            LaunchedEffect(answer) {
                                answer.value = BestPartLookupResult(bestPartLookup.heatmap(current, bestPartDuration))
                            }
                            val lines = if (syncedLyrics && lyricsSnapshot.trackId == current.videoId) {
                                sharedLyrics.orEmpty()
                            } else emptyList()
                            remember(answer.value, lines, bestPartDuration) {
                                answer.value?.let { BestPart.startMs(it.heat, lines, bestPartDuration) }
                            }
                        } else null
                        NowPlayingScreen(
                            song = playerSong,
                            isPlaying = playback.isPlaying,
                            isLoading = playbackBuffering,
                            position = playerPosition,
                            durationMs = playback.durationMs,
                            audioVersionSwitching = mediaVersionSwitching,
                            qualityUpgraded = false,
                            queue = liveQueue.songs,
                            queueIndex = liveQueue.index,
                            hasPrevious = liveQueue.hasPrevious,
                            hasNext = liveQueue.hasNext,
                            repeatMode = when (repeatMode) {
                                DesktopRepeatMode.OFF -> RepeatModes.OFF
                                DesktopRepeatMode.ONE -> RepeatModes.ONE
                                DesktopRepeatMode.ALL -> RepeatModes.ALL
                            },
                            shuffleEnabled = shuffle,
                            autoplayEnabled = DesktopAutoplay.enabled(partyState, autoplay),
                            showAutoplayHeading = false,
                            signedIn = youtubeSignedIn,
                            accountName = activeAccount?.name?.takeIf(String::isNotBlank),
                            likeStatus = when (current.videoId) {
                                in likedIds -> LikeStatus.LIKE
                                in dislikedIds -> LikeStatus.DISLIKE
                                else -> LikeStatus.INDIFFERENT
                            },
                            onToggleLike = { toggleLike(current) },
                            onPlayPause = ::togglePlayPauseFromUser,
                            onNext = ::playNext,
                            onPrevious = ::playPrevious,
                            onBlockedControl = {
                                DesktopPlayerHost.showMessage("Only the party host can change playback")
                            },
                            onSeek = ::seekPlayer,
                            onSeekFraction = { fraction ->
                                val duration = playbackEngine.state.value.durationMs
                                if (duration > 0) seekPlayer((fraction * duration).toLong())
                            },
                            onToggleShuffle = { setShuffle(!shuffle) },
                            // The phone's order: off, all, one.
                            onCycleRepeat = {
                                repeatMode = when (repeatMode) {
                                    DesktopRepeatMode.OFF -> DesktopRepeatMode.ALL
                                    DesktopRepeatMode.ALL -> DesktopRepeatMode.ONE
                                    DesktopRepeatMode.ONE -> DesktopRepeatMode.OFF
                                }
                                persistence.saveString("repeat_mode", repeatMode.name)
                            },
                            onToggleAutoplay = {
                                setAutoplay(!DesktopAutoplay.enabled(DesktopListenTogether.state.value, autoplay))
                            },
                            onJumpTo = ::playQueueIndex,
                            onRemoveFromQueue = ::removeFromQueue,
                            onMoveInQueue = ::moveInQueue,
                            onClearQueue = ::clearQueue,
                            onOpenMenu = { playerMenuOpen = true },
                            onOpenAlbum = { id ->
                                overlays.nowPlaying = false
                                openAlbum(id)
                            },
                            // The lead credit carries the track's own channel
                            // id and opens straight away; anyone else on the
                            // line has no id, so the page is found from the
                            // name — and only when the answer is that name
                            // exactly, so a fragment like "2115" opens nothing
                            // rather than White 2115.
                            onOpenArtist = { id, name ->
                                // Close immediately on a tap, even if this credit needs a
                                // network lookup. The full-window sheet is not OS fullscreen.
                                // The separate Now Playing Details panel remains unchanged.
                                dismissExpandedPlayerForNavigation()
                                if (id != null) {
                                    openArtist(id, name)
                                } else {
                                    scope.launch {
                                        YtMusicRepository.findArtistPageId(name).getOrNull()
                                            ?.let { found -> openArtist(found, name) }
                                    }
                                }
                            },
                            showPlaylistOrigin = isDesktopPlaylistPlaybackOrigin(
                                sourceType = playerSong.playbackSourceType,
                                sourceId = playerSong.playbackSourceId,
                                localPlaylistIds = playlists.mapTo(HashSet(), DesktopPlaylist::id),
                            ),
                            onOpenPlaybackSource = {
                                val id = playerSong.playbackSourceId
                                overlays.nowPlaying = false
                                if (playerSong.playbackSourceType == PlaybackSourceType.BROWSE && id != null) {
                                    val localPlaylist = playlists.firstOrNull { it.id == id }
                                    val playlistBrowseId = desktopPlaylistBrowseIdForPlayback(id)
                                    when {
                                        localPlaylist != null -> openPlaylist(localPlaylist)
                                        playlistBrowseId != null -> openCollection(
                                            playlistBrowseId,
                                            BrowseItem(
                                                browseId = playlistBrowseId,
                                                title = playerSong.playbackSource.orEmpty(),
                                                subtitle = "",
                                                thumbnailUrl = null,
                                                type = BrowseType.PLAYLIST,
                                            ),
                                        )
                                        else -> openAlbum(id)
                                    }
                                }
                            },
                            onListenTogether = {
                                overlays.nowPlaying = false
                                overlays.listenTogether = true
                            },
                            lyrics = sharedLyrics,
                            lyricsSource = sharedLyricsSource,
                            lyricsProviderStates = providerStates,
                            onSelectLyricsProvider = { source -> selectedSong?.let { lyricsOnly = it.videoId to source.label } },
                            lyricsUnavailable = sharedLyricsUnavailable,
                            lyricsOffsetOpen = false,
                            onDismissLyricsOffset = {},
                            windowWidth = windowWidth,
                            windowHeight = windowHeight,
                            continuousLegacyBackdropMotionEnabled = continuousBackdropMotion,
                            legacyBackdropMotionVisible = overlays.nowPlaying &&
                                shortcutWindowInfo.isWindowFocused &&
                                overlays.settingsPage == null &&
                                !shortcutBlockedByModal,
                            bestPartStartMs = bestPartStart,
                            onBestPartSeek = { target ->
                                val active = playbackEngine.state.value.song
                                // A queued click and engine hand-off can cross before composition
                                // catches up. Never send this track's timestamp to its successor.
                                if (active != null &&
                                    (active.videoId to active.queueEntryId) == bestPartTrack &&
                                    selectedSong?.let { (it.videoId to it.queueEntryId) == bestPartTrack } == true
                                ) seekPlayer(target)
                            },
                        )
                        if (playerMenuOpen) {
                            // Where the player's "…" sits: the right column's credits row, at
                            // the right edge of the centred two-column layout.
                            val columnEdge = if (videoBetaEnabled && current.isVideo && windowWidth >= 560.dp && windowHeight >= 420.dp) {
                                val sidebarWidth = com.music.bitchord.ui.player.desktopVideoSidebarWidth(windowWidth - 56.dp)
                                windowWidth / 2 - sidebarWidth - 28.dp - 24.dp - 18.dp
                            } else minOf(windowWidth, 1100.dp) / 2 - 47.dp
                            Box(
                                Modifier
                                    .align(Alignment.Center)
                                    .offset(x = columnEdge)
                                    .size(34.dp),
                            ) {
                                CompositionLocalProvider(LocalDesktopMenuHorizontalBias provides (-220).dp) {
                                    playerTrackMenu(current, onDismiss = { playerMenuOpen = false })
                                }
                            }
                        }
                        val message by DesktopPlayerHost.messages.collectAsState()
                        LaunchedEffect(message) {
                            if (message != null) {
                                delay(2_500)
                                DesktopPlayerHost.messages.value = null
                            }
                        }
                        message?.let { text ->
                            Text(
                                text = text,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 36.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                    }
                    if (!overlays.nowPlaying || selectedSong == null) {
                        MixViewOverlay(hazeState = fullSearchHaze)
                    }
                    playback.error?.takeIf { !playback.isLoading && !playback.isPlaying }?.let { message ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                            Text(
                                text = message,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(start = 16.dp, end = 16.dp, bottom = if (overlays.nowPlaying) 36.dp else 104.dp)
                                    .widthIn(max = 560.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.84f))
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                    }
                    val globallySelectedSongs = DesktopSongSelection.selectedSongs
                    LaunchedEffect(globallySelectedSongs.isEmpty()) {
                        if (globallySelectedSongs.isEmpty()) selectionContextMenuOpen = false
                    }
                    val canRemoveSelectedFromPlaylist = openedCollection
                        ?.takeIf { it.type == BrowseType.PLAYLIST && it.owned == true }
                        ?.let { collection ->
                            globallySelectedSongs.isNotEmpty() && globallySelectedSongs.all { selected ->
                                val entryId = selected.setVideoId
                                !entryId.isNullOrBlank() && collection.songs.any { it.setVideoId == entryId }
                            }
                        } == true
                    if (
                        selectionContextMenuOpen &&
                        globallySelectedSongs.isNotEmpty() &&
                        !overlays.nowPlaying &&
                        !shortcutBlockedByModal
                    ) {
                        DesktopSongSelectionMenu(
                            selectedCount = globallySelectedSongs.size,
                            canDownload = globallySelectedSongs.any {
                                DesktopSearchClient.isVideoId(it.videoId) && it.unresolvedSpotifyTrack() == null
                            },
                            canRemoveFromPlaylist = canRemoveSelectedFromPlaylist,
                            onPlay = {
                                if (openedCollection?.type == BrowseType.PLAYLIST) {
                                    playSpotifyOrYoutubeSongs(
                                        globallySelectedSongs,
                                        0,
                                        openedCollection?.let(::collectionSource),
                                    )
                                } else {
                                    playSongs(
                                        globallySelectedSongs,
                                        0,
                                        openedCollection?.let(::collectionSource) ?: openedArtist?.let(::artistSource),
                                    )
                                }
                            },
                            onPlayNext = { enqueueSongs(globallySelectedSongs, next = true) },
                            onAddToQueue = { enqueueSongs(globallySelectedSongs, next = false) },
                            onAddToPlaylist = {
                                playlistTarget = null
                                playlistBatchTarget = globallySelectedSongs
                                overlays.playlistDialog = true
                            },
                            onDownload = {
                                globallySelectedSongs
                                    .filter { DesktopSearchClient.isVideoId(it.videoId) && it.unresolvedSpotifyTrack() == null }
                                    .distinctBy(Song::videoId)
                                    .forEach(::downloadSong)
                            },
                            onRemoveFromPlaylist = { removeSongsFromOpenPlaylist(globallySelectedSongs) },
                            onClearSelection = DesktopSongSelection::clear,
                            onDismiss = { selectionContextMenuOpen = false },
                        )
                    }
                    if (
                        globallySelectedSongs.isNotEmpty() &&
                        openedCollection?.type != BrowseType.PLAYLIST &&
                        !overlays.nowPlaying &&
                        !shortcutBlockedByModal
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                            DesktopGlobalSongSelectionToolbar(
                                selectedSongs = globallySelectedSongs,
                                onPlay = {
                                    playSongs(
                                        globallySelectedSongs,
                                        0,
                                        openedCollection?.let(::collectionSource) ?: openedArtist?.let(::artistSource),
                                    )
                                },
                                onPlayNext = { enqueueSongs(globallySelectedSongs, next = true) },
                                onAddToQueue = { enqueueSongs(globallySelectedSongs, next = false) },
                                onAddToPlaylist = {
                                    playlistTarget = null
                                    playlistBatchTarget = globallySelectedSongs
                                    overlays.playlistDialog = true
                                },
                                onDownload = {
                                    globallySelectedSongs
                                        .filter { DesktopSearchClient.isVideoId(it.videoId) && it.unresolvedSpotifyTrack() == null }
                                        .forEach(::downloadSong)
                                },
                                onClear = DesktopSongSelection::clear,
                                canDownload = globallySelectedSongs.any {
                                    DesktopSearchClient.isVideoId(it.videoId) && it.unresolvedSpotifyTrack() == null
                                },
                                modifier = Modifier.padding(bottom = 112.dp),
                            )
                        }
                    }
                    DesktopConnectPairApprovalDialog()
                    if (overlays.accounts) {
                        DesktopAccountSelector(
                            accounts = accounts,
                            activeAccountId = activeAccountId,
                            activeProfileId = activeProfileId,
                            busy = signInBusy != null,
                            onSelect = { account, profile ->
                                scope.launch {
                                    restoreAccount.await()
                                    DesktopAccounts.select(account.accountId, profile.profileId)
                                    activeAccountId = account.accountId
                                    activeProfileId = profile.profileId
                                }
                            },
                            onAddAccount = { overlays.accounts = false; overlays.signIn = true },
                            onRemoveAccount = { account ->
                                scope.launch {
                                    restoreAccount.await()
                                    accounts = withContext(Dispatchers.IO) {
                                        DesktopAccounts.remove(account.accountId)
                                        DesktopAccounts.accounts()
                                    }
                                    activeAccountId = DesktopAccounts.activeAccountId()
                                    activeProfileId = DesktopAccounts.activeProfileId()
                                }
                            },
                            onDismiss = { overlays.accounts = false },
                        )
                    }

                    if (overlays.signIn) {
                        DesktopSignInDialog(
                            busy = signInBusy,
                            error = signInError,
                            interactiveBrowser = interactiveSignInBrowser,
                            webSignInAvailable = DesktopWebSignIn.available,
                            onWebSignIn = {
                                browserSignInJob?.cancel()
                                browserSignInJob = scope.launch {
                                    signInError = null
                                    signInBusy = "In-app YouTube Music"
                                    try {
                                        val cookie = DesktopWebSignIn.captureYouTube()
                                        // Use the same verified account/session code as the existing
                                        // Chrome/Edge path (including multi-profile selection).
                                        signIn(cookie, "In-app YouTube Music")
                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        signInError = failure.message ?: "Could not complete in-app sign-in."
                                    } finally {
                                        signInBusy = null
                                        browserSignInJob = null
                                    }
                                }
                            },
                            onBrowserSignIn = { browser ->
                                browserSignInJob?.cancel()
                                browserSignInJob = scope.launch {
                                    signInError = null
                                    signInBusy = browser.label
                                    try {
                                        val cookie = DesktopBrowserSignIn.capture(browser)
                                        signIn(cookie, browser.label)
                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        signInError = failure.message ?: "Could not complete browser sign-in."
                                    } finally {
                                        signInBusy = null
                                        browserSignInJob = null
                                    }
                                }
                            },
                            onImport = { profile ->
                                scope.launch {
                                    when (val found = withContext(Dispatchers.IO) { DesktopBrowserCookies.read(profile) }) {
                                        is DesktopBrowserCookies.Result.Session ->
                            signIn(found.cookie, profile.label, profile.database.toString())
                                        DesktopBrowserCookies.Result.SignedOut ->
                                            signInError = "${profile.label} is not signed in."
                                        is DesktopBrowserCookies.Result.Unavailable ->
                                            signInError = "${profile.label}: ${found.reason}."
                                    }
                                }
                            },
                            onPaste = { pasted ->
                                scope.launch {
                                    if (!DesktopBrowserCookies.hasSigningSecret(pasted)) {
                                        signInError = "That cookie has no signing secret in it — copy the whole header."
                                    } else {
                                        signIn(pasted, "the cookie you pasted")
                                    }
                                }
                            },
                            onDismiss = {
                                browserSignInJob?.cancel()
                                overlays.signIn = false
                                signInError = null
                            },
                        )
                    }
                    if (overlays.spotifyImport) {
                        DesktopSpotifyImportDialog(
                            onImport = ::importSpotifyPlaylist,
                            onDismiss = { overlays.spotifyImport = false },
                        )
                    }
                    pendingPlaylistJsonImport?.let { backup ->
                        DesktopPlaylistJsonImportDialog(
                            backup = backup,
                            signedIn = youtubeSignedIn,
                            busy = playlistJsonImportBusy,
                            progress = playlistJsonImportProgress,
                            error = playlistJsonImportError,
                            onRestoreLocal = ::restorePlaylistJsonOnDevice,
                            onRestoreAccount = ::restorePlaylistJsonToAccount,
                            onDismiss = {
                                if (!playlistJsonImportBusy) {
                                    pendingPlaylistJsonImport = null
                                    playlistJsonImportError = null
                                    playlistJsonImportProgress = null
                                }
                            },
                        )
                    }
                    if (folderEditorOpen) {
                        DesktopPlaylistFolderEditorDialog(
                            folder = folderEditorTarget,
                            onDismiss = {
                                folderEditorOpen = false
                                folderEditorTarget = null
                            },
                            onSave = { name, color ->
                                val editing = folderEditorTarget
                                if (editing == null) {
                                    DesktopPlaylistOrganizationState.createFolder(name, color)
                                } else {
                                    DesktopPlaylistOrganizationState.renameFolder(editing.id, name)
                                    DesktopPlaylistOrganizationState.setFolderColor(editing.id, color)
                                }
                                folderEditorOpen = false
                                folderEditorTarget = null
                            },
                        )
                    }
                    folderDeleteTarget?.let { folder ->
                        DesktopPlaylistFolderDeleteDialog(
                            folder = folder,
                            onDismiss = { folderDeleteTarget = null },
                            onConfirm = {
                                DesktopPlaylistOrganizationState.deleteFolder(folder.id)
                                if (DesktopPlaylistPin.Folder(folder.id) in playlistPins) {
                                    DesktopAppUiHost.toggleFolderPin(folder.id)
                                }
                                if (openedPlaylistFolderId == folder.id) openedPlaylistFolderId = null
                                folderDeleteTarget = null
                            },
                        )
                    }
                    if (overlays.playlistDialog || playlistTarget != null) {
                        DesktopPlaylistDialog(
                            song = playlistTarget,
                            selectedSongs = playlistBatchTarget,
                            accountPlaylists = accountPlaylists,
                            localPlaylists = playlists,
                            activeAccountId = activeAccount?.accountId,
                            playlistPins = playlistPins,
                            organization = playlistOrganization,
                            signedIn = youtubeSignedIn,
                            canUseAccount = (playlistBatchTarget.ifEmpty { listOfNotNull(playlistTarget) })
                                .all { DesktopSearchClient.isVideoId(it.videoId) },
                            busy = playlistBusy,
                            error = playlistError,
                            onPickAccount = { playlist ->
                                val selected = playlistBatchTarget.ifEmpty { listOfNotNull(playlistTarget) }
                                closePlaylistDialogs()
                                addToAccountPlaylist(playlist, selectedOverride = selected)
                            },
                            onPickLocal = { playlist ->
                                val selected = playlistBatchTarget.ifEmpty { listOfNotNull(playlistTarget) }
                                closePlaylistDialogs()
                                addToPlaylist(playlist, selectedOverride = selected)
                            },
                            onCreate = ::createPlaylist,
                            onDismiss = ::closePlaylistDialogs,
                        )
                    }
                    pendingPlaylistAdd?.let { pending ->
                        DesktopPlaylistAddDuplicateDialog(
                            playlistTitle = pending.playlistTitle,
                            selectedCount = pending.selectedSongs.size,
                            alreadyPresentCount = pending.selectedSongs.count { it.videoId in pending.alreadyPresentVideoIds },
                            onChoice = { choice ->
                                pendingPlaylistAdd = null
                                pending.accountPlaylist?.let { playlist ->
                                    addToAccountPlaylist(
                                        playlist,
                                        choice,
                                        pending.selectedSongs,
                                        pending.beforeEntries,
                                    )
                                }
                                pending.localPlaylistId?.let { playlistId ->
                                    val playlist = playlists.firstOrNull { it.id == playlistId }
                                    if (playlist != null) addToPlaylist(playlist, choice, pending.selectedSongs)
                                    else DesktopPlayerHost.showMessage("This local playlist no longer exists.")
                                }
                            },
                            onDismiss = { pendingPlaylistAdd = null },
                        )
                    }
                    pendingPlaylistLookupFailure?.let { failed ->
                        DesktopPlaylistAddCheckFailureDialog(
                            playlistTitle = failed.accountPlaylist.title,
                            reason = failed.reason,
                            onRetry = {
                                pendingPlaylistLookupFailure = null
                                addToAccountPlaylist(
                                    failed.accountPlaylist,
                                    selectedOverride = failed.selectedSongs,
                                )
                            },
                            onDismiss = { pendingPlaylistLookupFailure = null },
                        )
                    }
                    if (overlays.rename) {
                        DesktopRenamePlaylistDialog(
                            current = openedCollection?.title.orEmpty(),
                            busy = playlistBusy,
                            error = playlistError,
                            onRename = ::renameOpenPlaylist,
                            onDismiss = ::closePlaylistDialogs,
                        )
                    }
                    if (overlays.delete) {
                        DesktopDeletePlaylistDialog(
                            title = openedCollection?.title.orEmpty(),
                            busy = playlistBusy,
                            error = playlistError,
                            onDelete = ::deleteOpenPlaylist,
                            onDismiss = ::closePlaylistDialogs,
                        )
                    }
                    if (overlays.downloadManager) {
                        DesktopDownloadManagerDialog(onDismiss = { overlays.downloadManager = false })
                    }
                    if (overlays.lastfmLogin) {
                        DesktopLastfmLoginDialog(onDismiss = { overlays.lastfmLogin = false })
                    }
                    if (overlays.listenBrainzToken) {
                        DesktopListenBrainzTokenDialog(onDismiss = { overlays.listenBrainzToken = false })
                    }
                    if (overlays.discordToken) {
                        DesktopDiscordTokenDialog(onDismiss = { overlays.discordToken = false })
                    }
                    if (overlays.listenTogether) {
                        DesktopListenTogetherDialog(
                            autoplayEnabled = autoplay,
                            onDismiss = { overlays.listenTogether = false },
                        )
                    }
                    overlays.audioOutputAnchor?.let { anchor ->
                        DesktopAudioOutputMenu(anchor = anchor, onDismiss = { overlays.audioOutputAnchor = null })
                    }
                    if (overlays.pipeline) {
                        DesktopAudioPipelineDialog(
                            format = playback.streamFormat,
                            sourceName = playback.streamSourceId?.let { id ->
                                sourceConfigs.firstOrNull { it.id == id }?.displayName
                            },
                            pipeline = playbackEngine.pipeline(),
                            onDismiss = { overlays.pipeline = false },
                        )
                    }
                    if (overlays.shortcuts) {
                        DesktopKeyboardShortcutsModal(onDismiss = { overlays.shortcuts = false })
                    }
                    if (overlays.quickSearch) {
                        DesktopQuickSearch(
                            controller = quickSearchState,
                            focusRequester = quickSearchFocusRequester,
                            onSelect = { selectQuickSearchResult(it, keepOpen = false) },
                            onSearchAll = ::openQuickSearchInFullSearch,
                            onDismiss = ::dismissQuickSearch,
                        )
                    }
                    if (showFirstLaunchWelcome) {
                        DesktopWelcomeScreen(
                            // Preserve existing sign-ins on an upgrade or a second portable copy.
                            youtubeConnected = accounts.isNotEmpty(),
                            spotifyConnected = spotifyCanvasCookie.isNotBlank(),
                            busy = welcomeBusy,
                            error = welcomeError,
                            onYouTube = {
                                if (welcomeBusy == null) {
                                    welcomeBusy = "youtube"
                                    welcomeError = null
                                    scope.launch {
                                        try {
                                            // Reuse the account verification and session storage
                                            // from the existing Settings sign-in path.
                                            val browser = interactiveSignInBrowser
                                            val cookie = if (browser != null) {
                                                DesktopBrowserSignIn.capture(browser)
                                            } else {
                                                DesktopWebSignIn.captureYouTube()
                                            }
                                            signIn(cookie, browser?.label ?: "YouTube Music")
                                            if (signInError != null || accounts.isEmpty()) {
                                                welcomeError = signInError ?: "Could not connect YouTube Music."
                                            }
                                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                            welcomeError = "YouTube Music sign-in was cancelled. You can retry."
                                        } catch (failure: Exception) {
                                            welcomeError = failure.message ?: "Could not connect YouTube Music."
                                        } finally {
                                            welcomeBusy = null
                                        }
                                    }
                                }
                            },
                            onSpotify = {
                                if (welcomeBusy == null) {
                                    welcomeBusy = "spotify"
                                    welcomeError = null
                                    scope.launch {
                                        try {
                                            // Same embedded-browser sign-in already used for
                                            // Spotify under Settings > Account & Integration.
                                            val cookie = DesktopWebSignIn.captureSpotify()
                                            check(cookie.isNotBlank()) { "Spotify did not return a session." }
                                            DesktopSpotifyToken.setCookie(cookie)
                                            DesktopSpotifyLibraryAuth.invalidate()
                                            DesktopSpotifyLibraryAuth.warmTokens()
                                            spotifyCanvasCookie = cookie
                                            spotifyReloads++
                                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                            welcomeError = "Spotify sign-in was cancelled. You can retry."
                                        } catch (failure: Exception) {
                                            welcomeError = failure.message ?: "Could not connect Spotify."
                                        } finally {
                                            welcomeBusy = null
                                        }
                                    }
                                }
                            },
                            onFinish = {
                                if (welcomeBusy == null) {
                                    try {
                                        DesktopWelcomeOnboarding.complete(welcomeLaunch)
                                        showFirstLaunchWelcome = false
                                        welcomeError = null
                                    } catch (failure: Exception) {
                                        welcomeError = "Could not save welcome status. Please retry."
                                    }
                                }
                            },
                        )
                    }
                    // The update dialog is a scene-level DesktopDialogPanel
                    // (unlike the previous native AlertDialog), so it must be
                    // composed LAST in the DesktopFrame overlay. Composing it
                    // before DesktopFrame lets the page receive the pointer
                    // events and makes View update appear unresponsive.
                        updater?.let { service ->
                            DesktopUpdateDialog(service) {
                                playbackService.awaitRestored()
                                val ownQueue = if (DesktopListenTogether.state.value.inParty) null else liveQueue.songs.toList() to liveQueue.index
                                val savedHistory = history.toList()
                                desktopUpdateShutdown.finish {
                                    ownQueue?.let { (songs, index) ->
                                        persistence.saveQueue(songs, index)
                                    }
                                    persistence.saveHistory(savedHistory)
                                    persistence.preferences.flush()
                                    DesktopMusicVideo.stop()
                                    playbackEngine.shutdown() // Existing bounded 2-second audio-thread join.
                                    DesktopWindowsMedia.stop()
                                    DesktopWindowsTaskbarControls.stop()
                                }
                                exitProcess(0)
                            }
                        }
                },
            ) { contentPadding ->
                // Desktop pages start at the same top edge as Library. Only preserve space for the
                // floating player/navigation bar at the bottom in compact windows.
                val sharedPagePadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())
                CompositionLocalProvider(
                    LocalPullToRefreshEnabled provides false,
                    LocalShelfRowChrome provides DesktopShelfRowChrome,
                ) {
                DesktopPointerMenuHost<DesktopPageSongMenuTarget>(
                    menu = { target, onDismiss ->
                        val song = target.song
                        // Home shelves carry titles but not album/artist browse IDs. Resolve only
                        // the clicked track, while its menu is mounted, never the whole feed.
                        val menuSong = if (target.fromHome) {
                            var resolved by remember(song, activeAccountId, activeProfileId) {
                                mutableStateOf(song)
                            }
                            LaunchedEffect(song, activeAccountId, activeProfileId) {
                                resolved = song.withDesktopHomeMenuLinks { videoId ->
                                    withTimeoutOrNull(PLAYER_METADATA_TIMEOUT_MS) {
                                        DesktopSearchClient.trackLinks(videoId).getOrNull()
                                    }
                                }
                            }
                            resolved
                        } else song
                        DesktopSongMenuFor(
                            song = menuSong,
                            liked = song.videoId in likedIds,
                            actions = songActionsFor(song),
                            onToggleLike = { toggleLike(song) },
                            onRevertToOriginal = null,
                            onUpgradeQuality = null,
                            onDismiss = onDismiss,
                            showSleepTimer = !target.fromHome,
                        )
                    },
                ) { openTarget ->
                val openMenu: (Song) -> Unit = remember(openTarget) {
                    { song -> openTarget(DesktopPageSongMenuTarget(song)) }
                }
                pageMenu = openMenu
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.type == PointerEventType.Press && event.buttons.isBackPressed) goBack()
                                }
                            }
                        },
                ) {
                    val pageScrollbarState: ScrollableState? = when {
                        overlays.settingsPage != null || overlays.replay ||
                            openedBrowse != null || openedLocalShelf != null || openedArtist != null ||
                            openedCollection != null -> null
                        destination == DesktopDestination.LISTEN_NOW &&
                            showMoodGrid && !DesktopContentPreferences.hideHomeMoods -> moodGridState
                        destination == DesktopDestination.LISTEN_NOW -> homeListState
                        destination == DesktopDestination.RADIO -> radioListState
                        destination == DesktopDestination.NEW -> newListState
                        (destination == DesktopDestination.SEARCH || destination == DesktopDestination.EXPLORE) &&
                            selectedMoodGenre != null -> moodGenreListState
                        destination == DesktopDestination.SEARCH && searchCommitted -> searchListState
                        destination == DesktopDestination.SPOTIFY -> spotifyGridState
                        destination == DesktopDestination.LIBRARY && libraryShowAll != null -> libraryGridState
                        destination == DesktopDestination.LIBRARY -> libraryListState
                        else -> null
                    }
                    RegisterDesktopGlobalScrollbar(pageScrollbarState)
                    val pageStateKey = here().key.toString()
                    LaunchedEffect(pageStateKey) {
                        pageSaveableStateUsage.remove(pageStateKey)
                        pageSaveableStateUsage.add(pageStateKey)
                        while (pageSaveableStateUsage.size > 8) {
                            val evictedKey = pageSaveableStateUsage.removeAt(0)
                            pageSaveableStateHolder.removeState(evictedKey)
                        }
                    }
                    pageSaveableStateHolder.SaveableStateProvider(pageStateKey) {
                    when {
                        // Settings and its pages stand in for the page, held to the width the
                        // Settings card had. Its prompts are still cards, over the page.
                        overlays.settingsPage != null -> Box(
                            Modifier.fillMaxSize(),
                        ) {
                            val page = requireNotNull(overlays.settingsPage)
                            val stateKey = "$settingsSession:${page.name}"
                            settingsPageState.SaveableStateProvider(stateKey) {
                                DesktopSettingsPageTransition {
                                    CompositionLocalProvider(
                                        LocalDesktopPanelIsPage provides true,
                                        LocalDesktopSettingsBack provides if (page == DesktopSettingsPage.MAIN) null else ::goBack,
                                    ) {
                                        when (page) {
                                            DesktopSettingsPage.EQUALIZER -> DesktopEqualizerDialog(onDismiss = ::goBack)
                                            DesktopSettingsPage.AUDIO_OUTPUT -> DesktopAudioOutputPage(onBack = ::goBack)
                                            DesktopSettingsPage.LISTEN_TOGETHER -> DesktopListenTogetherDialog(
                                                autoplayEnabled = autoplay,
                                                onDismiss = ::goBack,
                                            )
                                            DesktopSettingsPage.CONNECT -> DesktopConnectDialog(onDismiss = ::goBack)
                                            DesktopSettingsPage.LYRICS_SOURCES -> DesktopLyricsSourcesDialog(
                                                order = lyricsOrder,
                                                enabled = lyricsOn,
                                                prioritizeSyllables = prioritizeSyllables,
                                                onReorder = {
                                                    lyricsOrder = it
                                                    persistence.saveLyricsSourceOrder(it)
                                                },
                                                onToggle = { name ->
                                                    lyricsOn = if (name in lyricsOn) lyricsOn - name else lyricsOn + name
                                                    persistence.saveLyricsEnabledSources(lyricsOn)
                                                },
                                                onPrioritizeSyllables = {
                                                    prioritizeSyllables = it
                                                    persistence.saveBoolean(DesktopLyricsClient.KEY_PRIORITIZE_SYLLABLES, it)
                                                },
                                                onReset = {
                                                    lyricsOrder = DesktopLyricsClient.sources.map { it.name }
                                                    lyricsOn = lyricsOrder.toSet()
                                                    prioritizeSyllables = false
                                                    persistence.saveLyricsSourceOrder(lyricsOrder)
                                                    persistence.saveLyricsEnabledSources(lyricsOn)
                                                    persistence.saveBoolean(DesktopLyricsClient.KEY_PRIORITIZE_SYLLABLES, false)
                                                },
                                                onDismiss = ::goBack,
                                            )
                                            DesktopSettingsPage.TRANSLATION_LANGUAGE -> DesktopTranslationLanguageDialog(onDismiss = ::goBack)
                                            DesktopSettingsPage.SPOTIFY_CANVAS -> DesktopSpotifyCanvasDialog(
                                                onDismiss = ::goBack,
                                                onSaved = { cookie ->
                                                    spotifyCanvasCookie = cookie
                                                    DesktopSpotifyLibraryAuth.invalidate()
                                                    if (cookie.isNotBlank()) DesktopSpotifyLibraryAuth.warmTokens()
                                                    // Even reconnecting to the same account must retry.
                                                    spotifyReloads++
                                                },
                                            )
                                            DesktopSettingsPage.INTEGRATIONS -> DesktopIntegrationsDialog(
                                                youtubeDataAccount = activeAccount,
                                                onYouTubeDataAccountChanged = {
                                                    accounts = DesktopAccounts.accounts()
                                                    activeAccountId = DesktopAccounts.activeAccountId()
                                                    activeProfileId = DesktopAccounts.activeProfileId()
                                                },
                                                onOpenYouTube = { overlays.accounts = true },
                                                song = playback.song,
                                                spotifyConnected = spotifyCanvasCookie.isNotBlank(),
                                                onOpenSpotify = { openSettingsPage(DesktopSettingsPage.SPOTIFY_CANVAS) },
                                                onDisconnectSpotify = {
                                                    DesktopSpotifyToken.setCookie("")
                                                    DesktopSpotifyLibraryAuth.invalidate()
                                                    spotifyCanvasCookie = ""
                                                    spotifyPlaylists = emptyList()
                                                    spotifyLoadedCookie = null
                                                    spotifyError = null
                                                    spotifyLoading = false
                                                    spotifyReloads++
                                                    if (openedCollection?.browseId?.startsWith(SPOTIFY_PAGE_PREFIX) == true) {
                                                        openedCollection = null
                                                    }
                                                    DesktopPlayerHost.showMessage("Spotify disconnected. YouTube Music playback is unchanged.")
                                                },
                                                onOpenLastfm = { overlays.lastfmLogin = true },
                                                onOpenListenBrainz = { overlays.listenBrainzToken = true },
                                                onOpenDiscordToken = { overlays.discordToken = true },
                                                onDismiss = ::goBack,
                                            )
                                            DesktopSettingsPage.DRIVE_BACKUP -> {
                                                val driveBackupListState = settingsScroll.forPage(DesktopSettingsPage.DRIVE_BACKUP)
                                                RegisterDesktopGlobalScrollbar(driveBackupListState)
                                                DesktopDriveBackupPage(
                                                    listState = driveBackupListState,
                                                    bottomScrollInset = contentPadding,
                                                    onOpenDevices = { openSettingsPage(DesktopSettingsPage.DRIVE_DEVICES) },
                                                )
                                            }
                                            DesktopSettingsPage.DRIVE_DEVICES -> {
                                                val driveDevicesListState = settingsScroll.forPage(DesktopSettingsPage.DRIVE_DEVICES)
                                                RegisterDesktopGlobalScrollbar(driveDevicesListState)
                                                DesktopDriveDevicesPage(
                                                    listState = driveDevicesListState,
                                                    bottomScrollInset = contentPadding,
                                                )
                                            }
                                            DesktopSettingsPage.LICENSES -> DesktopLicensesPage()
                                            else -> DesktopSettingsScreen(
                                                page = page,
                                                bottomScrollInset = contentPadding.calculateBottomPadding(),
                                                onOpenPage = ::openSettingsPage,
                                                onBack = ::goBack,
                                                scroll = settingsScroll,
                                                updater = updater,
                                                query = settingsQuery,
                                                onQueryChange = {
                                                    settingsQuery = it
                                                    settingsScroll.results.requestScrollToItem(0)
                                                },
                                                autoplay = autoplay,
                                                onAutoplayChange = ::setAutoplay,
                                                automix = automix,
                                                onAutomixChange = {
                                                    automix = it
                                                    persistence.saveBoolean("automix", it)
                                                },
                                                automixArtwork = automixArtwork,
                                                onAutomixArtworkChange = {
                                                    DesktopPlayerSettings.skipArtworkThrough =
                                                        DesktopPlayerHost.autoMixVisual.value?.pair?.generation ?: 0
                                                    automixArtwork = it
                                                    persistence.saveBoolean("automix_artwork", it)
                                                },
                                                automixMiniArtwork = automixMiniArtwork,
                                                onAutomixMiniArtworkChange = {
                                                    DesktopPlayerSettings.skipMiniArtworkThrough =
                                                        DesktopPlayerHost.autoMixVisual.value?.pair?.generation ?: 0
                                                    automixMiniArtwork = it
                                                    persistence.saveBoolean("automix_mini_artwork", it)
                                                },
                                                automixDuration = automixDuration,
                                                onAutomixDurationChange = {
                                                    automixDuration = it
                                                    persistence.saveString("automix_duration", it.name)
                                                },
                                                automixPerformance = automixPerformance,
                                                onAutomixPerformanceChange = {
                                                    automixPerformance = it
                                                    persistence.saveString("automix_performance", it.name)
                                                },
                                                shuffle = shuffle,
                                                onShuffleChange = ::setShuffle,
                                                repeatMode = repeatMode,
                                                onRepeatModeChange = {
                                                    repeatMode = it
                                                    persistence.saveString("repeat_mode", it.name)
                                                },
                                                playbackSpeed = playbackSpeed,
                                                onPlaybackSpeedChange = {
                                                    playbackSpeed = it
                                                    persistence.saveString("playback_speed", it.toString())
                                                },
                                                crossfadeSeconds = crossfadeSeconds,
                                                onCrossfadeSecondsChange = {
                                                    crossfadeSeconds = it
                                                    persistence.saveString("crossfade_seconds", it.toString())
                                                },
                                                animatedCanvas = animatedCanvas,
                                                showNerdStats = showNerdStats,
                                                showBestPart = showBestPart,
                                                onShowBestPartChange = {
                                                    showBestPart = it
                                                    persistence.saveBoolean("show_best_part", it)
                                                },
                                                fullBleedArtwork = fullBleedArtwork,
                                                onAnimatedCanvasChange = {
                                                    animatedCanvas = it
                                                    persistence.saveBoolean("animated_canvas", it)
                                                },
                                                spotifyCanvasReady = spotifyCanvasCookie.isNotBlank(),
                                                dontRepeatSuggestions = dontRepeatSuggestions,
                                                onDontRepeatSuggestionsChange = {
                                                    dontRepeatSuggestions = it
                                                    persistence.saveBoolean(KEY_DONT_REPEAT_SUGGESTIONS, it)
                                                },
                                                onChooseLocalMusicFolder = { onChosen ->
                                                    DesktopLocalMusic.chooseFolder()?.let { chosen ->
                                                        DesktopLocalMusic.setFolder(chosen)
                                                        onChosen()
                                                        localMusicRevision++
                                                    }
                                                },
                                                onLocalMusicFolderChanged = { localMusicRevision++ },
                                                filterNonMusicAudio = filterNonMusicAudio,
                                                onFilterNonMusicAudioChange = {
                                                    filterNonMusicAudio = it
                                                    persistence.saveBoolean(DesktopLocalMusic.KEY_FILTER_NON_MUSIC_AUDIO, it)
                                                    // The scan's result changes with it, so it has to be taken again.
                                                    localMusicRevision++
                                                },
                                                syncedLyrics = syncedLyrics,
                                                onSyncedLyricsChange = {
                                                    syncedLyrics = it
                                                    persistence.saveBoolean(DesktopLyricsClient.KEY_SYNCED_LYRICS, it)
                                                },
                                                lyricsBlur = lyricsBlur,
                                                onLyricsBlurChange = {
                                                    lyricsBlur = it
                                                    persistence.saveBoolean(DesktopLyricsClient.KEY_LYRICS_BLUR, it)
                                                },
                                                enabledLyricsSources = DesktopLyricsClient.enabledSources(lyricsOrder, lyricsOn),
                                                onShowNerdStatsChange = {
                                                    showNerdStats = it
                                                    persistence.saveBoolean("show_nerd_stats", it)
                                                },
                                                onFullBleedArtworkChange = {
                                                    fullBleedArtwork = it
                                                    persistence.saveBoolean("full_bleed_artwork", it)
                                                },
                                                spatialAudio = spatialAudio,
                                                onSpatialAudioChange = {
                                                    spatialAudio = it
                                                    persistence.saveBoolean("spatial_audio", it)
                                                },
                                                dolbyAtmos = dolbyAtmos,
                                                onDolbyAtmosChange = {
                                                    dolbyAtmos = it
                                                    DesktopAddonSettings.dolbyAtmosEnabled = it
                                                    persistence.saveBoolean("dolby_atmos", it)
                                                    DesktopAddonSource.clearCompletedTrackCalls()
                                                },
                                                skipSilence = skipSilence,
                                                onSkipSilenceChange = {
                                                    skipSilence = it
                                                    persistence.saveBoolean("skip_silence", it)
                                                },
                                                outputPrecision = outputPrecision,
                                                onOutputPrecisionChange = {
                                                    outputPrecision = it
                                                    persistence.saveString("output_precision", it)
                                                },
                                                outputSummary = playbackEngine.outputSummary(),
                                                trayIconEnabled = trayIconEnabled,
                                                closeToTray = closeToTray,
                                                onCloseToTrayChange = {
                                                    closeToTray = it
                                                    persistence.saveBoolean("close_to_tray", it)
                                                },
                                                onTrayIconChange = {
                                                    trayIconEnabled = it
                                                    persistence.saveBoolean("tray_icon", it)
                                                },
                                                downloadQuality = downloadQuality,
                                                onDownloadQualityChange = {
                                                    downloadQuality = it
                                                    persistence.saveString("download_quality", it)
                                                },
                                                audioQuality = audioQuality,
                                                onAudioQualityChange = {
                                                    audioQuality = it
                                                    persistence.saveAudioQuality(it)
                                                },
                                                sleepAfterTrack = sleepAfterTrack,
                                                sleepRemainingMs = sleepRemainingMs,
                                                onSleepTimerCycle = ::cycleSleepTimer,
                                                sourceConfigs = sourceConfigs,
                                                sourceStatus = sourceStatus,
                                                onSourceEnabledChange = { config, enabled ->
                                                    val next = sourceConfigs.map {
                                                        if (it.id == config.id && it.kind != DesktopSourceKind.YOUTUBE) {
                                                            it.copy(enabled = enabled)
                                                        } else {
                                                            it
                                                        }
                                                    }
                                                    persistence.saveSourceConfigs(next)
                                                    sourceConfigs = persistence.sourceConfigs()
                                                    DesktopModuleSource.reload()
                                                },
                                                onSaveSource = { saved ->
                                                    // Replaced by id, so any number of addons can be configured.
                                                    val without = sourceConfigs.filterNot {
                                                        it.id == saved.id ||
                                                            (saved.kind == DesktopSourceKind.CUSTOM_MODULE &&
                                                                it.kind == DesktopSourceKind.CUSTOM_MODULE)
                                                    }
                                                    persistence.saveSourceConfigs((without + saved).inSourceOrder())
                                                    sourceConfigs = persistence.sourceConfigs()
                                                    // Whatever was held for this entry describes a server that may no
                                                    // longer be the one selected.
                                                    DesktopAddonSource.forget(saved.id)
                                                    DesktopModuleSource.reload()
                                                },
                                                onRemoveSource = { config ->
                                                    if (config.isUserAdded) {
                                                        persistence.saveSourceConfigs(sourceConfigs.filterNot { it.id == config.id })
                                                        sourceConfigs = persistence.sourceConfigs()
                                                        DesktopAddonSource.forget(config.id)
                                                        DesktopModuleSource.reload()
                                                    }
                                                },
                                                onMoveSource = { config, delta ->
                                                    val next = moveUserSource(sourceConfigs, config.id, delta)
                                                    persistence.saveSourceConfigs(next)
                                                    sourceConfigs = persistence.sourceConfigs()
                                                },
                                                onTestSource = { candidate ->
                                                    sourceStatus = sourceStatus + (candidate.id to "Checking source…")
                                                    scope.launch {
                                                        val health = if (candidate.kind == DesktopSourceKind.ADDON) {
                                                            DesktopAddonSource.health(candidate)
                                                        } else {
                                                            DesktopModuleSource.health(candidate)
                                                        }
                                                        health.fold(
                                                            onSuccess = { sourceStatus = sourceStatus + (candidate.id to it) },
                                                            onFailure = {
                                                                sourceStatus = sourceStatus +
                                                                    (candidate.id to (it.message ?: "Source unavailable"))
                                                            },
                                                        )
                                                    }
                                                },
                                                onOpenReplay = {
                                                    overlays.settingsPage = null
                                                    overlays.replay = true
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        overlays.replay -> DesktopReplayPage(
                            summary = replaySummary,
                            period = replayPeriod,
                            holder = replayHolder,
                            onPeriodChange = { replayPeriod = it },
                            onPlaySong = { playSong(it) },
                            onOpenArtist = ::openArtistByName,
                            contentPadding = contentPadding,
                        )
                        openedPlaylistFolderId != null -> {
                            val folder = playlistOrganization.folders.firstOrNull { it.id == openedPlaylistFolderId }
                            if (folder == null) {
                                DesktopPageScaffold(contentPadding) {
                                    DesktopEmptyPage(DesktopIcons.Settings.Folder, "Folder unavailable", "This playlist folder no longer exists.")
                                }
                            } else {
                                val accountEntries = sidebarAccountPlaylists.mapNotNull { item ->
                                    val browseId = item.browseId?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                                    val owner = activeAccount?.accountId?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                                    val identity = DesktopPlaylistOrganizationIdentity.Remote(owner, browseId)
                                    identity to DesktopPlaylistFolderPageEntry(
                                        identity,
                                        item.title,
                                        item.subtitle,
                                        item.thumbnailUrl,
                                        parseDesktopPlaylistEntryTrackCount(item.subtitle),
                                    )
                                }.toMap()
                                val localEntries = playlists.associate { playlist ->
                                    val identity = DesktopPlaylistOrganizationIdentity.Local(playlist.id)
                                    identity to DesktopPlaylistFolderPageEntry(
                                        identity,
                                        playlist.title,
                                        playlist.songs.size.toString() + " songs",
                                        playlist.songs.firstOrNull()?.thumbnailUrl,
                                        playlist.songs.size,
                                    )
                                }
                                val entriesByIdentity = accountEntries + localEntries
                                val entries = DesktopPlaylistOrganizationStore.orderedFolderMembers(
                                    folder,
                                    entriesByIdentity.mapValues { it.value.title },
                                ).mapNotNull(entriesByIdentity::get)
                                val remoteFolderIdentities = entries.mapNotNull {
                                    it.identity as? DesktopPlaylistOrganizationIdentity.Remote
                                }
                                LaunchedEffect(folder.id, activeAccount?.accountId, remoteFolderIdentities) {
                                    val missing = remoteFolderIdentities.filterNot(remotePlaylistTrackCounts::containsKey)
                                    if (missing.isNotEmpty()) {
                                        val semaphore = Semaphore(2)
                                        val fetched = coroutineScope {
                                            missing.map { identity ->
                                                async {
                                                    val result = semaphore.withPermit {
                                                        DesktopSearchClient.playlistTrackCount(identity.browseId)
                                                    }
                                                    if (result.isSuccess) identity to result.getOrNull() else null
                                                }
                                            }.awaitAll().filterNotNull().toMap()
                                        }
                                        remotePlaylistTrackCounts = remotePlaylistTrackCounts + fetched
                                    }
                                }
                                val entriesWithCounts = entries.map { entry ->
                                    val remote = entry.identity as? DesktopPlaylistOrganizationIdentity.Remote
                                        ?: return@map entry
                                    if (remotePlaylistTrackCounts.containsKey(remote)) {
                                        // Keep a precise count parsed from the shelf subtitle if the
                                        // header response did not expose one.
                                        entry.copy(trackCount = remotePlaylistTrackCounts[remote] ?: entry.trackCount)
                                    } else {
                                        entry
                                    }
                                }
                                DesktopPlaylistFolderPage(
                                    folder = folder,
                                    entries = entriesWithCounts,
                                    contentPadding = contentPadding,
                                    onOpen = { identity ->
                                        when (identity) {
                                            is DesktopPlaylistOrganizationIdentity.Remote -> {
                                                val item = sidebarAccountPlaylists.firstOrNull { it.browseId == identity.browseId }
                                                if (item != null) {
                                                    openCollection(
                                                        item.browseId.orEmpty(),
                                                        BrowseItem(
                                                            browseId = item.browseId.orEmpty(),
                                                            title = item.title,
                                                            subtitle = item.subtitle,
                                                            thumbnailUrl = item.thumbnailUrl,
                                                            type = BrowseType.PLAYLIST,
                                                        ),
                                                    )
                                                }
                                            }
                                            is DesktopPlaylistOrganizationIdentity.Local ->
                                                playlists.firstOrNull { it.id == identity.localPlaylistId }?.let(::openPlaylist)
                                        }
                                    },
                                    onEdit = {
                                        folderEditorTarget = folder
                                        folderEditorOpen = true
                                    },
                                    onDelete = { folderDeleteTarget = folder },
                                )
                            }
                        }
                        (openedBrowse != null || openedLocalShelf != null) -> DesktopShelfBrowsePage(
                            title = openedBrowse?.title ?: openedLocalShelf?.title.orEmpty(),
                            state = browseState,
                            onItemClick = { item -> openShelfItem(item, openedBrowse?.title ?: openedLocalShelf?.title) },
                            onItemLongPress = { item -> if (item.videoId != null) openMenu(item.toSong()) },
                            onRetry = { if (openedBrowse != null) browseReloads++ },
                            contentPadding = sharedPagePadding,
                            profileAvatarUrl = openedBrowse?.takeIf { it.isProfile }?.profileAvatarUrl,
                            isProfile = openedBrowse?.isProfile == true,
                        )
                        openedArtist != null -> DesktopArtistPage(
                            state = artistState,
                            fallbackName = openedArtist!!.name,
                            artistBrowseId = openedArtist!!.browseId,
                            currentSong = playback.song,
                            isPlaying = playback.isPlaying,
                            onRetry = {
                                artistState = UiState.Loading
                                artistReloads++
                            },
                            onPlaySongs = { songs, index ->
                                playSongs(songs, index, openedArtist?.let { artistSource(it) })
                            },
                            onShuffle = { songs ->
                                playSongs(songs, 0, openedArtist?.let { artistSource(it) })
                            },
                            onOpenMenu = { song -> openMenu(song) },
                            onShelfItemClick = ::openShelfItem,
                            onOpenShelfDestination = ::openShelfDestination,
                            // A channel subscription is the account's, so a guest is never shown
                            // the button.
                            onToggleSubscription = if (youtubeSignedIn) ::toggleSubscription else null,
                            contentPadding = contentPadding,
                        )
                        openedCollection?.loading == true -> DesktopPageScaffold(contentPadding) {
                            Box(Modifier.fillMaxSize()) {
                                val error = collectionError
                                if (error != null) {
                                    DesktopErrorPage(error) { collectionReloads++ }
                                } else {
                                    val title = openedCollection?.title.orEmpty()
                                    DesktopLoadingPage(if (title.isBlank()) "Loading…" else "Loading $title…")
                                }
                            }
                        }
                        openedCollection != null -> DesktopCollectionPage(
                            collection = openedCollection!!,
                            activeAccount = activeAccount,
                            activeProfileId = activeProfileId,
                            accountLibraryContainsPlaylist =
                                if (
                                    libraryState is UiState.Success &&
                                    loadedAccountId == activeAccountId &&
                                    loadedProfileId == activeProfileId
                                ) {
                                    val activeBrowseId = openedCollection!!.browseId
                                    val normalizedBrowseId =
                                        desktopPlaylistBrowseIdForPlayback(activeBrowseId) ?: activeBrowseId
                                    sidebarAccountPlaylists.any { item ->
                                        val itemBrowseId = item.browseId.orEmpty()
                                        itemBrowseId == activeBrowseId ||
                                            (desktopPlaylistBrowseIdForPlayback(itemBrowseId) ?: itemBrowseId) == normalizedBrowseId
                                    }
                                } else {
                                    null
                                },
                            loadingMore = collectionLoadingMore,
                            onLoadMore = ::loadMoreCollectionSongs,
                            onPlaylistArtworkChanged = ::reloadOpenedCollection,
                            onOpenIntegrations = { openSettingsPage(DesktopSettingsPage.INTEGRATIONS) },
                            onOpenPlaylistAuthor = ::openPlaylistAuthor,
                            onOpenArtist = ::openArtist,
                            onOpenAlbum = ::openAlbum,
                            onRename = { overlays.rename = true }.takeIf { openedCollection?.owned == true },
                            onShare = openedCollection
                                ?.takeIf { it.type == BrowseType.ALBUM || it.type == BrowseType.PLAYLIST }
                                ?.let { collection -> { shareCollection(collection) } },
                            onDelete = { overlays.delete = true }.takeIf { openedCollection?.owned == true },
                            onRemoveFromPlaylist = ::removeFromOpenPlaylist
                                .takeIf { openedCollection?.owned == true },
                            onRemoveSongsFromPlaylist = ::removeSongsFromOpenPlaylist
                                .takeIf { openedCollection?.owned == true },
                            onAddSongsToPlaylist = { selected ->
                                playlistTarget = null
                                playlistBatchTarget = selected
                                overlays.playlistDialog = true
                            },
                            onAddSuggestedSong = { browseId, song ->
                                val target = openedCollection?.takeIf {
                                    it.browseId == browseId && it.owned == true
                                }
                                if (target == null) {
                                    Result.failure(IllegalStateException("This playlist is no longer available for editing."))
                                } else {
                                    addToAccountPlaylistWithHistory(
                                        playlistId = target.playlistId,
                                        playlistTitle = target.title,
                                        selectedSongs = listOf(song),
                                        requireVerifiedAdd = true,
                                    )
                                }
                            },
                            onPlaylistTitleRestored = { restoredTitle ->
                                openedCollection?.let { active ->
                                    updateOpenPlaylistTitle(active.browseId, restoredTitle)
                                }
                            },
                            onUndoMove = ::undoPlaylistMove,
                            onPlaylistOrderRestored = { orderedSongs ->
                                openedCollection = openedCollection?.copy(
                                    songs = orderedSongs,
                                    continuation = null,
                                )
                            },
                            onPlaylistReordered = { beforeOrder, orderedSongs ->
                                val active = openedCollection
                                if (active != null) {
                                    DesktopPlaylistHistory.recordReorder(
                                        playlistId = active.playlistId,
                                        playlistTitle = active.title,
                                        beforeOrder = beforeOrder,
                                        afterOrder = orderedSongs.mapNotNull(Song::setVideoId),
                                    ).onFailure { failure ->
                                        DesktopTrackLog.log("playlist history: could not record reorder: ${failure.message}")
                                    }
                                }
                                openedCollection = openedCollection?.copy(
                                    songs = orderedSongs,
                                    continuation = null,
                                )
                            },
                            onSetPlaylistVideoOrder = ::setOpenPlaylistVideoOrder,
                            onSetManualPlaylistOrderFromNewestFirst = ::setOpenPlaylistManualNewestFirst,
                            onSetManualPlaylistOrderFromOldestFirst = ::setOpenPlaylistManualOldestFirst,
                            serverSortMode = playlistServerSortModes[openedCollection!!.browseId],
                            likedIds = likedIds,
                            onPlaySongs = { songs, index ->
                                playSpotifyOrYoutubeSongs(songs, index, openedCollection?.let { collectionSource(it) })
                            },
                            onShuffle = { songs ->
                                playSpotifyOrYoutubeSongs(songs.shuffled(), 0, openedCollection?.let { collectionSource(it) })
                            },
                            onDownloadAll = { downloadCollection(openedCollection!!) },
                            playlistDownload = playlistDownloadRecords.firstOrNull { it.id == openedCollection!!.browseId },
                            playlistStale = openedCollection!!.browseId in stalePlaylistDownloads,
                            onRemovePlaylistDownload = playlistDownloadRecords
                                .firstOrNull { it.id == openedCollection!!.browseId }
                                ?.let { record -> { removePlaylistDownload(record) } },
                            signedIn = youtubeSignedIn,
                            onLibraryChanged = ::reloadLibrary,
                            onStartMix = ::startRadio,
                            onQueueSongs = ::enqueueSongs,
                            onContextMenu = ::openMenu,
                            songMenu = { track, index ->
                                if (track.unresolvedSpotifyTrack() == null) {
                                    songMenu(
                                        track,
                                        onRemoveFromPlaylist = if (openedCollection?.owned == true && track.setVideoId != null) {
                                            { removeFromOpenPlaylist(track) }
                                        } else null,
                                    )
                                } else {
                                    DesktopSpotifyPendingSongMenu {
                                        openedCollection?.let { collection ->
                                            playSpotifyOrYoutubeSongs(
                                                collection.songs, index, collectionSource(collection),
                                            )
                                        }
                                    }
                                }
                            },
                            animatedCanvas = animatedCanvas,
                            onToggleLike = { song ->
                                toggleLike(song)
                            },
                            onAddToPlaylist = { playlistTarget = it },
                            onDownload = ::downloadSong,
                            downloadedIds = downloads.map(Song::videoId).toSet(),
                            downloadInProgress = downloadInProgress,
                            contentPadding = contentPadding,
                        )
                        destination == DesktopDestination.LISTEN_NOW && showMoodGrid && !DesktopContentPreferences.hideHomeMoods -> Column(Modifier.fillMaxSize()) {
                            TextButton(onClick = { showMoodGrid = false }) { Text("Back to Home") }
                            MoodGridPage(
                                gridState = moodGridState,
                                onClick = { mood, label -> openTopPick(TopPicks.moodStation(mood), label) },
                                contentPadding = sharedPagePadding,
                                artworkMotion = !shortcutBlockedByModal && overlays.settingsPage == null && !overlays.nowPlaying && shortcutWindowInfo.isWindowFocused && !DesktopAppearanceSettings.reduceAnimation.value,
                            )
                        }
                        destination == DesktopDestination.LISTEN_NOW -> HomeScreen(
                            topPicks = topPicks.takeIf {
                                !DesktopContentPreferences.hideTopPicks && homeIdentity == selectedHomeIdentity
                            },
                            topPicksLoading = topPicksLoading && !DesktopContentPreferences.hideTopPicks,
                            listenerName = accounts.firstOrNull { it.accountId == selectedHomeIdentity.accountId }?.name,
                            onTopPickClick = if (DesktopContentPreferences.hideTopPicks) null else ::openTopPick,
                            onMoodClick = if (DesktopContentPreferences.hideHomeMoods) null else { mood, label -> openTopPick(TopPicks.moodStation(mood), label) },
                            onMoodsShowAll = { showMoodGrid = true },
                            // Expanded/fullscreen Now Playing is only a cover over Home. Do not
                            // flip the underlying artwork mode when it opens or closes: doing so
                            // can recreate visible artwork and look like the feed refreshed.
                            artworkMotion = !shortcutBlockedByModal && overlays.settingsPage == null && shortcutWindowInfo.isWindowFocused && !DesktopAppearanceSettings.reduceAnimation.value,
                            state = if (homeIdentity != selectedHomeIdentity) UiState.Loading
                            else (homeState as? UiState.Success<List<HomeShelf>>)?.let { loaded ->
                                val prefs = DesktopContentPreferences
                                val trimmed = loaded.data.mapNotNull { shelf ->
                                    if (prefs.hideRecents && (shelf.title.equals("Recents", ignoreCase = true) || shelf.title.equals("Recently played", ignoreCase = true))) return@mapNotNull null
                                    if (!prefs.hideHomeVideos) return@mapNotNull shelf
                                    if (shelf.layout == com.music.bitchord.data.model.ShelfLayout.VIDEO) return@mapNotNull null
                                    val kept = shelf.items.filterNot { it.isVideo }
                                    if (kept.isEmpty()) null else shelf.copy(items = kept)
                                }
                                UiState.Success(trimmed)
                            } ?: homeState,
                            listState = homeListState,
                            onItemClick = { item, shelfTitle -> openShelfItem(item, shelfTitle) },
                            onRetry = ::loadHome,
                            refreshing = false,
                            onRefresh = ::loadHome,
                            pullState = rememberPullToRefreshState(),
                            contentPadding = sharedPagePadding,
                            title = "Home",
                            signedIn = true,
                            onItemLongPress = { item ->
                                if (item.videoId != null) {
                                    openTarget(DesktopPageSongMenuTarget(item.toSong(), fromHome = true))
                                }
                            },
                            onLoadMore = ::loadMoreHome,
                            loadingMore = homeLoadingMore,
                            recentlyPlayedLoading = homeRecentsLoading && !DesktopContentPreferences.hideRecents,
                            leadHero = false,
                            onShelfOpen = ::openShelfDestination,
                        )
                        destination == DesktopDestination.RADIO -> MixesScreen(
                            title = "Radio",
                            state = radioState,
                            signedIn = youtubeSignedIn,
                            listState = radioListState,
                            onItemClick = { item -> openShelfItem(item, "Radio") },
                            // Existing desktop playlist long-press actions are not implemented;
                            // avoid replacing a browse destination with a track-only song menu.
                            onItemLongPress = null,
                            onRetry = { radioReloads++ },
                            onSignIn = { overlays.signIn = true },
                            refreshing = false,
                            onRefresh = { radioReloads++ },
                            pullState = rememberPullToRefreshState(),
                            contentPadding = sharedPagePadding,
                        )
                        destination == DesktopDestination.NEW -> DesktopNewPage(
                            state = newState,
                            listState = newListState,
                            onItemClick = { item, shelfTitle -> openShelfItem(item, shelfTitle) },
                            onItemLongPress = { item -> if (item.videoId != null) openMenu(item.toSong()) },
                            onRetry = { newReloads++ },
                            onOpenMore = ::openShelfDestination,
                            contentPadding = sharedPagePadding,
                        )
                        (destination == DesktopDestination.SEARCH || destination == DesktopDestination.EXPLORE) && selectedMoodGenre != null -> Column(Modifier.fillMaxSize()) {
                            MoodGenrePlaylistsScreen(
                                title = selectedMoodGenre!!.title,
                                state = moodGenreShelves,
                                listState = moodGenreListState,
                                onItemClick = { item -> openShelfItem(item, selectedMoodGenre?.title) },
                                onRetry = {
                                    moodGenreShelves = UiState.Loading
                                    moodGenreReloads++
                                },
                                contentPadding = PaddingValues(bottom = sharedPagePadding.calculateBottomPadding()),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        destination == DesktopDestination.SEARCH -> SearchScreen(
                            query = query,
                            onQueryChange = ::editQuery,
                            filter = searchFilter,
                            // The playing row's indicator, as the phone passes it: the engine's
                            // live state, not the selection a track change publishes behind it.
                            currentSong = playback.song,
                            isPlaying = playback.isPlaying,
                            onFilterChange = {
                                searchFilter = it
                                if (query.isNotBlank()) search()
                            },
                            results = when {
                                searchLoading -> UiState.Loading
                                searchError != null -> UiState.Error(searchError!!)
                                searchCommitted -> UiState.Success(searchRows)
                                else -> null
                            },
                            loadingMore = searchLoadingMore,
                            onLoadMore = { loadMoreSearch() },
                            hasMore = searchContinuationToken != null,
                            loadMoreError = searchLoadMoreError,
                            onRetryLoadMore = { loadMoreSearch(retry = true) },
                            listState = searchListState,
                            scrollResetTrigger = searchScrollReset,
                            focusRequested = searchFocusRequested,
                            onFocusHandled = { searchFocusRequested = false },
                            onSongClick = { songs, index ->
                                songs.getOrNull(index)?.let { song ->
                                    recordSongSearch(song)
                                    playSong(song, source = DesktopQueueSource(DesktopStrings["search", "Search"], PlaybackSourceType.SEARCH))
                                }
                            },
                            onSongLongPress = ::openMenu,
                            onSongSwipe = { song ->
                                if (DesktopAppUiHost.swipeToPlayNext.value) playNext(song) else addToQueue(song)
                            },
                            onTopResultPlay = { song ->
                                recordSongSearch(song)
                                playSong(song, source = DesktopQueueSource(DesktopStrings["search", "Search"], PlaybackSourceType.SEARCH))
                                searchSession.dismissSuggestions()
                                releaseShortcutTextFocus()
                            },
                            onTopResultPlaylist = { song ->
                                recordSongSearch(song)
                                playlistTarget = song
                            },
                            onBrowseClick = { item ->
                                recordBrowseSearch(item)
                                openBrowseItem(item)
                            },
                            history = searchHistory,
                            // The typed text leads the list, put there by the keystroke rather than
                            // taken from the response — the page drops it, as the phone's does.
                            suggestions = if (searchTyping && query.isNotBlank()) {
                                listOf(query) +
                                    searchSuggestions.filterNot { it.equals(query, ignoreCase = true) }
                            } else {
                                emptyList()
                            },
                            typeaheadResults = if (searchTyping && query.isNotBlank()) searchTypeahead else emptyList(),
                            onSubmit = ::search,
                            onSuggestionClick = ::runSearch,
                            onHistoryClick = { entity ->
                                // Going back to a recent does not record it again, as on the phone.
                                when (entity.entityType) {
                                    EntityType.TRACK -> playSong(
                                        Song(
                                            videoId = entity.id,
                                            title = entity.title,
                                            artist = entity.subtitle,
                                            thumbnailUrl = entity.artworkUrl,
                                        ),
                                        source = DesktopQueueSource(entity.title, PlaybackSourceType.SEARCH),
                                    )
                                    EntityType.ARTIST -> openArtist(entity.id, entity.title)
                                    EntityType.ALBUM, EntityType.PLAYLIST -> openBrowseItem(
                                        BrowseItem(
                                            browseId = entity.id,
                                            title = entity.title,
                                            subtitle = entity.subtitle,
                                            thumbnailUrl = entity.artworkUrl,
                                            type = if (entity.entityType == EntityType.ALBUM) BrowseType.ALBUM else BrowseType.PLAYLIST,
                                        ),
                                    )
                                }
                            },
                            onHistoryRemove = DesktopSearchHistory::remove,
                            onHistoryClear = DesktopSearchHistory::clear,
                            onTypeaheadLongPress = ::openMenu,
                            contentPadding = sharedPagePadding,
                            modifier = Modifier.desktopSearchFocus(searchSession),
                            topPadding = 0.dp,
                            showField = true,
                            searchField = { focusRequester ->
                                Box(
                                    Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    DesktopSearchField(
                                        query = query,
                                        onQueryChange = ::editQuery,
                                        onSearch = ::search,
                                        focusRequester = focusRequester,
                                        searchHaze = fullSearchHaze,
                                        onFocusChanged = { focused ->
                                            searchSession.focus(focused)
                                        },
                                        modifier = Modifier.widthIn(max = 540.dp).padding(horizontal = 24.dp),
                                        placeholder = "Artists, Songs, Lyrics, and More",
                                        pill = true,
                                    )
                                }
                            },
                            showLanding = !searchCommitted,
                            landingSuggestionsEnabled = searchTyping,
                            onLandingOutsidePress = {
                                // Observe, don't consume, the click: the first press may also
                                // open a mood card or scroll the Explore landing underneath.
                                if (searchInputFocused || searchTyping) {
                                    searchSession.dismissSuggestions()
                                    searchSuggestions = emptyList()
                                    searchTypeahead = emptyList()
                                    searchFocusRequested = false
                                    releaseShortcutTextFocus()
                                }
                            },
                            landingContentModifier = Modifier.hazeSource(fullSearchHaze),
                            landingPanelDecoration = Modifier.desktopSearchGlass(
                                fullSearchHaze, RoundedCornerShape(14.dp), searchBlurReduced,
                            ),
                            landingPanelColor = Color.Transparent,
                            landingPanelShadowElevation = 0.dp,
                            landingContent = {
                                RegisterDesktopGlobalScrollbar(exploreListState, enabled = !searchCommitted)
                                ExploreScreen(
                                    state = exploreState,
                                    listState = exploreListState,
                                    onCategoryClick = ::openMoodGenre,
                                    onRetry = { exploreReloads++ },
                                    refreshing = false,
                                    onRefresh = { exploreReloads++ },
                                    pullState = rememberPullToRefreshState(),
                                    contentPadding = sharedPagePadding,
                                    modifier = Modifier.fillMaxSize(),
                                    showTitle = false,
                                    showSectionHeadings = true,
                                    useOldCards = useOldExploreCards,
                                )
                            },
                        )
                        destination == DesktopDestination.SPOTIFY -> DesktopSpotifyLibraryPage(
                            playlists = spotifyPlaylists,
                            connected = spotifyCanvasCookie.isNotBlank(),
                            loading = spotifyLoading,
                            error = spotifyError,
                            gridState = spotifyGridState,
                            contentPadding = sharedPagePadding,
                            onConnect = { overlays.settingsPage = DesktopSettingsPage.SPOTIFY_CANVAS },
                            onManageAccount = { overlays.settingsPage = DesktopSettingsPage.INTEGRATIONS },
                            onRetry = {
                                // Revalidate the session and re-harvest a bearer on Refresh; the old
                                // handler reused a failed/stale token and reproduced the same error.
                                DesktopSpotifyLibraryAuth.invalidate()
                                spotifyReloads++
                            },
                            onOpenPlaylist = { playlist ->
                                openCollection(
                                    browseId = SPOTIFY_PAGE_PREFIX + playlist.id,
                                    fallback = BrowseItem(
                                        browseId = SPOTIFY_PAGE_PREFIX + playlist.id,
                                        title = playlist.name,
                                        subtitle = playlist.owner.orEmpty(),
                                        thumbnailUrl = playlist.imageUrl,
                                        type = BrowseType.PLAYLIST,
                                    ),
                                )
                            },
                            onImport = ::importSpotifyPlaylist,
                        )
                        destination == DesktopDestination.LIBRARY && libraryShowAll != null -> Column(Modifier.fillMaxSize()) {
                            // The phone keeps the grid's sort beside it, in the bar above; here it sits
                            // at the end of the row the way back is on.
                            Row(
                                Modifier.fillMaxWidth().padding(top = 8.dp, end = 12.dp),
                                horizontalArrangement = Arrangement.End,
                            ) { DesktopLibrarySortMenu() }
                            CompositionLocalProvider(
                                LocalDesktopPlaylistDropModifier provides { item ->
                                    val target = sidebarAccountPlaylists.firstOrNull { it.browseId == item.browseId }
                                    if (target != null) {
                                        Modifier.desktopPlaylistCardDropTarget { payload ->
                                            addSongsToAccountPlaylist(target, payload)
                                        }
                                    } else Modifier
                                },
                            ) {
                                LibraryGridPage(
                                    shelf = libraryShowAll!!,
                                gridState = libraryGridState,
                                onItemClick = ::openLibraryItem,
                                onItemLongPress = { item -> if (item.videoId != null) openMenu(item.toSong()) },
                                contentPadding = PaddingValues(bottom = sharedPagePadding.calculateBottomPadding()),
                                modifier = Modifier.weight(1f),
                                onNewPlaylist = { overlays.playlistDialog = true }
                                    .takeIf { libraryShowAll?.title == PLAYLISTS_SHELF },
                                    onImportSpotifyPlaylist = { overlays.spotifyImport = true }
                                        .takeIf { libraryShowAll?.title == PLAYLISTS_SHELF },
                                )
                            }
                        }
                        destination == DesktopDestination.LIBRARY -> CompositionLocalProvider(
                            LocalDesktopPlaylistDropModifier provides { item ->
                                val target = sidebarAccountPlaylists.firstOrNull { it.browseId == item.browseId }
                                if (target != null) {
                                    Modifier.desktopPlaylistCardDropTarget { payload ->
                                        addSongsToAccountPlaylist(target, payload)
                                    }
                                } else Modifier
                            },
                        ) {
                            val libraryDownloadedIds = remember(downloads) { downloads.mapTo(HashSet(), Song::videoId) }
                            LibraryScreen(
                            signedIn = youtubeSignedIn,
                            state = libraryState,
                            listState = libraryListState,
                            onShelfItemClick = ::openLibraryItem,
                            onShelfItemLongPress = { item -> if (item.videoId != null) openMenu(item.toSong()) },
                            onNewPlaylist = { overlays.playlistDialog = true },
                            onImportSpotifyPlaylist = { overlays.spotifyImport = true },
                            onImportPlaylistJson = ::importBitChordPlaylistJson,
                            onShowAll = { shelf -> libraryShowAll = shelf },
                            replay = {
                                // The phone's wallet of Replay cards, or nothing until there is
                                // listening to deal them from.
                                val cards = remember(replaySummary) { replaySummary.heroCards() }
                                if (!replaySummary.isEmpty && cards.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(DESKTOP_SHELF_SPACING),
                                    ) {
                                        cards.forEach { card ->
                                            ReplayCreditCard(
                                                label = card.label,
                                                value = card.value,
                                                detail = card.detail,
                                                artworkUrl = card.artworkUrl,
                                                holder = replayHolder,
                                                memberSince = replaySummary.memberSince(),
                                                onClick = { overlays.replay = true },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            },
                            onSignIn = { overlays.accounts = true },
                            onRetry = ::reloadLibrary,
                            refreshing = false,
                            onRefresh = ::reloadLibrary,
                            pullState = rememberPullToRefreshState(),
                            contentPadding = sharedPagePadding,
                            links = libraryLinks,
                            deviceItems = libraryDeviceItems,
                            showTitle = true,
                            animateHover = !DesktopAppearanceSettings.reduceAnimation.value,
                            librarySongRow = { song, candidates, onPlay ->
                                DesktopSongRow(
                                    song = song,
                                    liked = false,
                                    onClick = onPlay,
                                    onToggleLike = null,
                                    onDownload = ::downloadSong,
                                    onAddToPlaylist = { playlistTarget = it },
                                    downloaded = song.videoId in libraryDownloadedIds,
                                    downloadInProgress = song.videoId in downloadInProgress,
                                    menu = { selectedSong -> songMenu(selectedSong) },
                                    selectionCandidates = candidates,
                                    onContextMenu = ::openMenu,
                                )
                            },
                            onPlayLibrarySongs = { songs, index ->
                                playSongs(
                                    songs,
                                    index,
                                    DesktopQueueSource(DesktopStrings["library", "Library"], PlaybackSourceType.BROWSE),
                                )
                            },
                            onShuffleLibrarySongs = { songs ->
                                if (!shuffle) setShuffle(true)
                                playSongs(
                                    songs,
                                    0,
                                    DesktopQueueSource(DesktopStrings["library", "Library"], PlaybackSourceType.BROWSE),
                                )
                            },
                            onRetryLibrarySongs = ::retryLibrarySongs,
                            )
                        }
                        destination == DesktopDestination.HISTORY -> DesktopHistoryPage(
                            // The account's history when there is one, and what
                            // this computer played when there is not.
                            history = remoteHistory.ifEmpty { history },
                            onSongClick = { playSong(it, source = DesktopQueueSource(DesktopStrings["history", "History"], PlaybackSourceType.HISTORY)) },
                            onDownload = ::downloadSong,
                            onAddToPlaylist = { playlistTarget = it },
                            downloadedIds = downloads.map(Song::videoId).toSet(),
                            downloadInProgress = downloadInProgress,
                            contentPadding = contentPadding,
                            onContextMenu = ::openMenu,
                            menu = { song -> songMenu(song) },
                        )
                        destination == DesktopDestination.DOWNLOADS -> Box(Modifier.fillMaxSize()) {
                            DesktopDownloadsPage(
                                persistence = persistence,
                                downloads = downloads,
                                playlistRecords = playlistDownloadRecords,
                                downloadedIds = downloads.map(Song::videoId).toSet(),
                                downloadInProgress = downloadInProgress,
                                playlistStaleIds = stalePlaylistDownloads,
                                onOpenPlaylist = { record -> openCollection(record.id, record.toBrowseItem()) },
                                onUpdatePlaylist = ::updatePlaylistDownload,
                                onRemovePlaylist = ::removePlaylistDownload,
                                onSongClick = { playSong(it, source = DesktopQueueSource(DesktopStrings["downloads", "Downloads"], PlaybackSourceType.BROWSE)) },
                                contentPadding = contentPadding,
                                onContextMenu = ::openMenu,
                                menu = { song -> songMenu(song) },
                            )
                            // Only while there is a queue to look at.
                            if (downloadInProgress.isNotEmpty()) {
                                DesktopActionButton(
                                    "Queue · ${downloadInProgress.size}",
                                    BitChordIcons.Download,
                                    onClick = { overlays.downloadManager = true },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 28.dp, bottom = 28.dp + contentPadding.calculateBottomPadding()),
                                )
                            }
                        }
                        destination == DesktopDestination.LOCAL_MUSIC -> DesktopLocalMusicPage(
                            persistence = persistence,
                            songs = remember(localSongs, downloads) {
                                DesktopLocalMusic.withDownloadedArtwork(localSongs, downloads)
                            },
                            loading = localMusicLoading,
                            onSongClick = { playSong(it, source = DesktopQueueSource(DesktopStrings["local_music", "Local Music"], PlaybackSourceType.BROWSE)) },
                            contentPadding = contentPadding,
                            onContextMenu = ::openMenu,
                            menu = { song -> songMenu(song) },
                        )
                    }
                    }
                }
                }

            }
        }
        }
    }

}

@Composable
internal fun DesktopTopBar(
    song: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    previousEnabled: Boolean,
    progress: Float,
    volume: Float,
    shuffle: Boolean,
    repeatMode: DesktopRepeatMode,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffleChange: (Boolean) -> Unit,
    onRepeatModeChange: (DesktopRepeatMode) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenAudioOutput: (Rect) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenPip: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenDetails: () -> Unit,
    /** Which panel the column beside the page is showing, lit on its button. */
    sidePanel: DesktopSidePanel?,
) {
    // The same beat clock the player's scrubber runs, so this line and the player breathe
    // together through an Automix blend.
    val mixBlend = DesktopPlayerSettings.smartMixBlend.collectAsState()
    val reduceAnimation by DesktopPlayerSettings.reduceAnimation.collectAsState()
    val mixPulse = rememberMixPulse({ mixBlend.value }, enabled = !reduceAnimation)
    val currentProgress by rememberUpdatedState(progress)

    val fullScreen by DesktopWindowMode.fullScreen.collectAsState()
    val uiScalePercent by DesktopUiScaleSettings.percent.collectAsState()
    val captionInsetEnd = DesktopWindowsCaptionMetrics.captionInsetEnd(
        isWindows = DesktopPlatform.isWindows,
        isFullscreen = fullScreen,
        uiScalePercent = uiScalePercent,
        isNativeCaptionAttached = DesktopWindowsNativeCaption.attachedRevision >= 0 && DesktopWindowsNativeCaption.isAttached,
    )

    // Render the whole bar as a flat, opaque theme surface even if dynamic blur is enabled.
    BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp)) {
        // The top player adapts to the actual space beside the sidebar (minus any integrated caption
        // buttons on Windows), not the sidebar's rail breakpoint. The current track must never disappear.
        val availableWidthDp = (maxWidth.value - captionInsetEnd.value).coerceAtLeast(0f)
        val fullControls = DesktopTopBarWidthPolicy.showFullControls(availableWidthDp)
        val showCompactSkip = DesktopTopBarWidthPolicy.showCompactSkipControls(availableWidthDp)
        val showCompactPanels = DesktopTopBarWidthPolicy.showCompactSidePanels(availableWidthDp)
        Box(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(DesktopTheme.palette.chromeSurface)
                    .padding(start = 14.dp, end = 12.dp + captionInsetEnd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Brand, navigation and account switching live in the sidebar.
                // The legacy top bar hosts playback controls only.
                if (fullControls) {
                    Row(
                        modifier = Modifier.registerTitleBarInteractive("topbar_transport"),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DesktopToolbarButton(onClick = { onShuffleChange(!shuffle) }, size = 32.dp) {
                            Icon(
                                DesktopIcons.Player.Shuffle,
                                DesktopStrings["shuffle", "Shuffle"],
                                tint = if (shuffle) DesktopAccent else DesktopForeground,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        DesktopToolbarButton(onClick = onPrevious, enabled = previousEnabled, size = 32.dp) {
                            Icon(
                                painterResource(Res.drawable.player_transport_previous),
                                DesktopStrings["widget_previous", "Previous"],
                                tint = if (previousEnabled) DesktopForeground else DesktopSecondary.copy(alpha = 0.40f),
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        DesktopToolbarButton(onClick = onPlayPause, size = 32.dp) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = DesktopForeground,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    painterResource(if (isPlaying) Res.drawable.player_transport_pause else Res.drawable.player_transport_play),
                                    if (isPlaying) "Pause" else "Play",
                                    tint = DesktopForeground,
                                    modifier = Modifier.size(23.dp),
                                )
                            }
                        }
                        DesktopToolbarButton(onClick = onNext, size = 32.dp) {
                            Icon(
                                painterResource(Res.drawable.player_transport_next),
                                DesktopStrings["widget_next", "Next"],
                                tint = DesktopForeground,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        DesktopToolbarButton(
                            onClick = { onRepeatModeChange(repeatMode.next()) },
                            size = 32.dp,
                        ) {
                            val tint = if (repeatMode != DesktopRepeatMode.OFF) DesktopAccent else DesktopForeground
                            Icon(
                                if (repeatMode == DesktopRepeatMode.ONE) {
                                    DesktopIcons.Player.RepeatOne
                                } else {
                                    DesktopIcons.Player.Repeat
                                },
                                "Repeat ${repeatMode.label()}",
                                tint = tint,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    Box(
                        Modifier.weight(1f).padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            modifier = Modifier
                                .widthIn(min = 300.dp, max = 520.dp)
                                .fillMaxWidth()
                                .height(46.dp)
                                .registerTitleBarInteractive("topbar_track_card")
                                .border(1.dp, DesktopForeground.copy(alpha = 0.06f), RoundedCornerShape(4.dp))
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(onClick = onOpenNowPlaying),
                            color = DesktopTheme.palette.topPlayerSurface,
                            tonalElevation = 0.dp,
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                if (song == null) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            BitChordIcons.MusicNote,
                                            DesktopStrings["playback_channel_name", "Now playing"],
                                            tint = DesktopSecondary.copy(alpha = 0.65f),
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                } else {
                                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                        DesktopAutoMixArtwork(
                                            song, ROW_ART_PX,
                                            Modifier.size(44.dp).clip(RoundedCornerShape(3.dp)),
                                        )
                                        Column(
                                            Modifier.weight(1f).padding(start = 12.dp, end = 56.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                song.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                song.artist,
                                                color = DesktopSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                    // Drawn rather than sized: through a blend the line covers
                                    // the full width and pulses on the beat, as the player's
                                    // scrubber does, and reading either in draw keeps the frame
                                    // clock from recomposing the whole bar.
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 44.dp)
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .drawBehind {
                                                val base = currentProgress.coerceIn(0f, 1f)
                                                val fraction = base + (1f - base) * mixPulse.cover
                                                drawRect(
                                                    color = DesktopForeground.copy(alpha = mixPulse.alpha(0.48f)),
                                                    size = Size(size.width * fraction, size.height),
                                                )
                                            },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Narrow desktop windows retain transport and track information.
                    // Lower-priority controls give way before the song title does.
                    Row(
                        modifier = Modifier.registerTitleBarInteractive("topbar_compact_transport"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                    if (showCompactSkip) {
                        DesktopToolbarButton(onClick = onPrevious, enabled = previousEnabled, size = 32.dp) {
                            Icon(
                                painterResource(Res.drawable.player_transport_previous),
                                DesktopStrings["widget_previous", "Previous"],
                                tint = if (previousEnabled) DesktopForeground else DesktopSecondary.copy(alpha = 0.40f),
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    DesktopToolbarButton(onClick = onPlayPause, size = 36.dp) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = DesktopForeground,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                painterResource(if (isPlaying) Res.drawable.player_transport_pause else Res.drawable.player_transport_play),
                                if (isPlaying) "Pause" else "Play",
                                tint = DesktopForeground,
                                modifier = Modifier.size(23.dp),
                            )
                        }
                    }
                    if (showCompactSkip) {
                        DesktopToolbarButton(onClick = onNext, size = 32.dp) {
                            Icon(
                                painterResource(Res.drawable.player_transport_next),
                                DesktopStrings["widget_next", "Next"],
                                tint = DesktopForeground,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp, end = 4.dp)
                            .height(46.dp)
                            .registerTitleBarInteractive("topbar_compact_track")
                            .border(1.dp, DesktopForeground.copy(alpha = 0.06f), RoundedCornerShape(4.dp))
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onOpenNowPlaying),
                        color = DesktopTheme.palette.topPlayerSurface,
                        tonalElevation = 0.dp,
                    ) {
                        if (song == null) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    BitChordIcons.MusicNote,
                                    DesktopStrings["playback_channel_name", "Now playing"],
                                    tint = DesktopSecondary.copy(alpha = 0.65f),
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        } else {
                            Box(Modifier.fillMaxSize()) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                    DesktopAutoMixArtwork(
                                        song, ROW_ART_PX,
                                        Modifier.size(44.dp).clip(RoundedCornerShape(3.dp)),
                                    )
                                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                        Text(
                                            song.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            song.artist,
                                            color = DesktopSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                Box(
                                    Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 44.dp)
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .drawBehind {
                                            val base = currentProgress.coerceIn(0f, 1f)
                                            val fraction = base + (1f - base) * mixPulse.cover
                                            drawRect(
                                                color = DesktopForeground.copy(alpha = mixPulse.alpha(0.48f)),
                                                size = Size(size.width * fraction, size.height),
                                            )
                                        },
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.registerTitleBarInteractive("topbar_right_controls"),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (fullControls) {
                    Icon(
                        DesktopIcons.Audio.VolumeUp,
                        DesktopStrings["d_volume", "Volume"],
                        tint = DesktopForeground,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    DesktopThinSlider(
                        value = volume,
                        onValueChange = onVolumeChange,
                        idleHeight = 4.dp,
                        activeHeight = 8.dp,
                        modifier = Modifier.width(78.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    DesktopAudioOutputButton(onOpenAudioOutput, iconSize = 19.dp, tint = DesktopForeground)
                    }
                    if (fullControls || showCompactPanels) {
                    DesktopToolbarButton(onClick = onOpenLyrics, size = 32.dp) {
                        Icon(
                            DesktopIcons.Player.Lyrics,
                            DesktopStrings["lyrics", "Lyrics"],
                            tint = if (sidePanel == DesktopSidePanel.LYRICS) DesktopAccent else DesktopForeground,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    DesktopPipLauncher(onOpenPip, enabled = song != null, tint = DesktopForeground, iconSize = 19.dp)
                    DesktopToolbarButton(onClick = onOpenQueue, size = 32.dp) {
                        Icon(
                            DesktopIcons.Player.Queue,
                            DesktopStrings["queue", "Queue"],
                            tint = if (sidePanel == DesktopSidePanel.QUEUE) DesktopAccent else DesktopForeground,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    DesktopToolbarButton(onClick = onOpenDetails, size = 32.dp) {
                        Icon(
                            DesktopIcons.Status.Info,
                            "Now playing details",
                            tint = if (sidePanel == DesktopSidePanel.DETAILS) DesktopAccent else DesktopForeground,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    }
                }
            }
            }
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                thickness = 1.dp,
                color = desktopChromeDivider(),
            )
        }
    }
}

@Composable
private fun DesktopPlaylistReorderHandle(dragModifier: Modifier = Modifier) {
    Box(
        Modifier.size(44.dp)
            .clip(RoundedCornerShape(7.dp))
            .then(dragModifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            DesktopIcons.Actions.DragHandle,
            contentDescription = "Hold and drag to reorder playlist track",
            tint = DesktopAccent.copy(alpha = 0.92f),
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun DesktopPlaylistDragHandle(
    dragModifier: Modifier,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(DesktopTheme.palette.navSelectedSurface)
            .then(dragModifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            DesktopIcons.Actions.DragHandle,
            "Drag song to a playlist",
            tint = DesktopSecondary,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
internal fun DesktopToolbarButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .desktopHoverWash()
            .clickable(
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

private enum class DesktopPlaylistSidebarFilter(
    val label: String,
    val description: String,
) {
    ALL("All", "Every account and local playlist"),
    CREATED_BY_ME("Made by me", "Playlists you created, including local playlists"),
    SUBSCRIBED("Subscribed", "Playlists saved from other creators"),
}

@Composable
private fun DesktopSidebar(
    collapsed: Boolean,
    onToggleCollapse: () -> Unit,
    destination: DesktopDestination,
    settingsOpen: Boolean,
    accountPlaylists: List<ShelfItem>,
    localPlaylists: List<DesktopPlaylist>,
    openedCollectionId: String?,
    nowPlayingSourceType: PlaybackSourceType?,
    nowPlayingSourceId: String?,
    openedPlaylistFolderId: String?,
    organization: DesktopPlaylistOrganization,
    onOpenPlaylistFolder: (String) -> Unit,
    onCreateFolder: () -> Unit,
    onEditFolder: (DesktopPlaylistFolder) -> Unit,
    onDeleteFolder: (DesktopPlaylistFolder) -> Unit,
    accountName: String,
    accountIdentity: String,
    accountId: String?,
    youtubeSignedIn: Boolean,
    accountAvatar: String?,
    showAccountInSidebar: Boolean,
    onOpenAccounts: () -> Unit,
    onOpenQuickSearch: () -> Unit,
    onDestinationSelected: (DesktopDestination) -> Unit,
    onOpenAccountPlaylist: (ShelfItem) -> Unit,
    onOpenLocalPlaylist: (DesktopPlaylist) -> Unit,
    onBuildPlaylistMenuActions: (DesktopPlaylistOrganizationIdentity, String, DesktopPlaylist?) -> DesktopCollectionMenuActions,
    onDropAccountPlaylist: (ShelfItem, DesktopSongDragPayload) -> Unit,
    onDropLocalPlaylist: (DesktopPlaylist, DesktopSongDragPayload) -> Unit,
    onOpenSettings: () -> Unit,
) {
    fun playlistIsNowPlaying(identity: DesktopPlaylistOrganizationIdentity): Boolean =
        desktopSidebarPlaylistIsNowPlaying(
            identity = identity,
            sourceType = nowPlayingSourceType,
            sourceId = nowPlayingSourceId,
            activeAccountId = accountId,
        )

    var playlistFilter by remember(accountIdentity) {
        mutableStateOf(DesktopPlaylistSidebarFilter.ALL)
    }
    var playlistFilterMenuOpen by remember(accountIdentity) { mutableStateOf(false) }
    var playlistSortMenuOpen by remember(accountIdentity) { mutableStateOf(false) }
    var ownedPlaylistIds by remember(accountIdentity) { mutableStateOf<Set<String>>(emptySet()) }
    var savedPlaylistIds by remember(accountIdentity) { mutableStateOf<Set<String>>(emptySet()) }
    var ownershipUnknownCount by remember(accountIdentity) { mutableStateOf(0) }
    var ownershipCheckedKey by remember(accountIdentity) { mutableStateOf<String?>(null) }
    var ownershipLoading by remember(accountIdentity) { mutableStateOf(false) }
    var ownershipError by remember(accountIdentity) { mutableStateOf<String?>(null) }
    val candidateBrowseIds = remember(accountPlaylists) {
        accountPlaylists.mapNotNull { it.browseId }.filter { it.startsWith("VL") }.distinct()
    }
    val ownershipRequestKey = remember(accountIdentity, candidateBrowseIds) {
        "$accountIdentity|${candidateBrowseIds.sorted().joinToString("|")}"
    }
    val needsOwnership = playlistFilter != DesktopPlaylistSidebarFilter.ALL
    LaunchedEffect(needsOwnership, ownershipRequestKey, youtubeSignedIn) {
        if (needsOwnership && youtubeSignedIn && candidateBrowseIds.isNotEmpty() &&
            ownershipCheckedKey != ownershipRequestKey
        ) {
            ownershipLoading = true
            ownershipError = null
            try {
                YtMusicRepository.playlistOwnership(candidateBrowseIds).fold(
                    onSuccess = { snapshot ->
                        ownedPlaylistIds = snapshot.owned
                        savedPlaylistIds = snapshot.saved
                        ownershipUnknownCount = snapshot.unknown.size
                        ownershipCheckedKey = ownershipRequestKey
                    },
                    onFailure = { failure ->
                        ownedPlaylistIds = emptySet()
                        savedPlaylistIds = emptySet()
                        ownershipUnknownCount = 0
                        ownershipError = failure.message ?: "Could not verify playlist ownership"
                        ownershipCheckedKey = ownershipRequestKey
                    },
                )
            } finally {
                ownershipLoading = false
            }
        }
    }
    val ownershipVerified = youtubeSignedIn &&
        (candidateBrowseIds.isEmpty() || ownershipCheckedKey == ownershipRequestKey) &&
        ownershipError == null
    val visibleAccountPlaylists = when (playlistFilter) {
        DesktopPlaylistSidebarFilter.ALL -> accountPlaylists
        DesktopPlaylistSidebarFilter.CREATED_BY_ME ->
            if (ownershipVerified) accountPlaylists.filter { it.browseId in ownedPlaylistIds } else emptyList()
        DesktopPlaylistSidebarFilter.SUBSCRIBED ->
            if (ownershipVerified) accountPlaylists.filter { it.browseId in savedPlaylistIds } else emptyList()
    }
    // Local playlists are always user-created; they belong in both All and Made by me.
    val visibleLocalPlaylists = when (playlistFilter) {
        DesktopPlaylistSidebarFilter.ALL,
        DesktopPlaylistSidebarFilter.CREATED_BY_ME -> localPlaylists
        DesktopPlaylistSidebarFilter.SUBSCRIBED -> emptyList()
    }
    val playlistPins by DesktopAppUiHost.playlistPins.collectAsState()
    val activePins = DesktopPlaylistPinStore.activePins(playlistPins, accountId)
    val accountByIdentity = remember(accountId, visibleAccountPlaylists) {
        val owner = accountId?.takeIf(String::isNotBlank)
        if (owner == null) emptyMap() else visibleAccountPlaylists.mapNotNull { playlist ->
            val browseId = playlist.browseId?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            DesktopPlaylistOrganizationIdentity.Remote(owner, browseId) to playlist
        }.toMap()
    }
    val localByIdentity = remember(visibleLocalPlaylists) {
        visibleLocalPlaylists.associate { playlist ->
            DesktopPlaylistOrganizationIdentity.Local(playlist.id) to playlist
        }
    }
    val availablePlaylistNames = remember(accountByIdentity, localByIdentity) {
        accountByIdentity.mapValues { it.value.title } + localByIdentity.mapValues { it.value.title }
    }
    val resolvedPins = activePins.filter { pin ->
        when (pin) {
            is DesktopPlaylistPin.Remote ->
                DesktopPlaylistOrganizationIdentity.Remote(pin.accountId, pin.browseId) in accountByIdentity
            is DesktopPlaylistPin.Local ->
                DesktopPlaylistOrganizationIdentity.Local(pin.localPlaylistId) in localByIdentity
            is DesktopPlaylistPin.Folder -> organization.folders.any { it.id == pin.folderId }
            is DesktopPlaylistPin.UnassignedLegacy -> false
        }
    }
    val individuallyPinnedIdentities = resolvedPins.mapNotNullTo(LinkedHashSet()) { pin ->
        when (pin) {
            is DesktopPlaylistPin.Remote -> DesktopPlaylistOrganizationIdentity.Remote(pin.accountId, pin.browseId)
            is DesktopPlaylistPin.Local -> DesktopPlaylistOrganizationIdentity.Local(pin.localPlaylistId)
            is DesktopPlaylistPin.Folder,
            is DesktopPlaylistPin.UnassignedLegacy -> null
        }
    }
    val pinnedFolderIds = resolvedPins.filterIsInstance<DesktopPlaylistPin.Folder>()
        .mapTo(LinkedHashSet(), DesktopPlaylistPin.Folder::folderId)
    val pinnedFolderMembers = organization.folders
        .filter { it.id in pinnedFolderIds }
        .flatMapTo(LinkedHashSet()) { folder ->
            DesktopPlaylistOrganizationStore.orderedFolderMembers(folder, availablePlaylistNames)
        }
    val unpinnedFolders = DesktopPlaylistOrganizationStore.orderedFolders(organization, pinnedFolderIds)
    val unfiledPlaylists = DesktopPlaylistOrganizationStore.orderedUnfiled(
        organization,
        availablePlaylistNames,
    ).filterNot { it in individuallyPinnedIdentities }
    val hasUnpinnedPlaylists = unfiledPlaylists.isNotEmpty()
    val showPlaylistCovers = DesktopContentPreferences.showPlaylistCoversInSidebar

    fun playlistPin(identity: DesktopPlaylistOrganizationIdentity): DesktopPlaylistPin = when (identity) {
        is DesktopPlaylistOrganizationIdentity.Remote -> DesktopPlaylistPin.Remote(identity.accountId, identity.browseId)
        is DesktopPlaylistOrganizationIdentity.Local -> DesktopPlaylistPin.Local(identity.localPlaylistId)
    }

    fun togglePlaylistPin(identity: DesktopPlaylistOrganizationIdentity) {
        when (identity) {
            is DesktopPlaylistOrganizationIdentity.Remote ->
                DesktopAppUiHost.toggleRemotePin(identity.accountId, identity.browseId)
            is DesktopPlaylistOrganizationIdentity.Local ->
                DesktopAppUiHost.toggleLocalPin(identity.localPlaylistId)
        }
    }

    fun movePlaylistToFolder(
        identity: DesktopPlaylistOrganizationIdentity,
        targetFolderId: String?,
    ) {
        if (targetFolderId != null && playlistPin(identity) in activePins) {
            togglePlaylistPin(identity)
        }
        DesktopPlaylistOrganizationState.movePlaylist(identity, targetFolderId)
    }

    fun handlePlaylistOrganizationDrop(
        dragged: DesktopPlaylistOrganizationDragItem,
        target: DesktopPlaylistOrganizationIdentity,
        targetFolderId: String?,
        targetPinned: Boolean,
    ) {
        when (dragged) {
            is DesktopPlaylistOrganizationDragItem.Playlist -> {
                val moving = dragged.identity
                if (moving == target) return
                val movingPin = playlistPin(moving)
                if (targetFolderId != null) {
                    if (movingPin in activePins) togglePlaylistPin(moving)
                    if (DesktopPlaylistOrganizationStore.folderFor(organization, moving) == targetFolderId) {
                        DesktopPlaylistOrganizationState.moveFolderMemberBefore(targetFolderId, moving, target)
                    } else {
                        DesktopPlaylistOrganizationState.movePlaylist(moving, targetFolderId, target)
                    }
                } else if (targetPinned) {
                    DesktopPlaylistOrganizationState.movePlaylist(moving, null, target)
                    if (movingPin !in activePins) togglePlaylistPin(moving)
                    DesktopAppUiHost.moveActivePinBefore(movingPin, playlistPin(target))
                } else {
                    if (movingPin in activePins) togglePlaylistPin(moving)
                    DesktopPlaylistOrganizationState.setUnfiledSortMode(DesktopPlaylistSidebarSortMode.MANUAL)
                    DesktopPlaylistOrganizationState.movePlaylist(moving, null, target)
                }
            }
            is DesktopPlaylistOrganizationDragItem.Folder -> {
                if (targetPinned) {
                    DesktopAppUiHost.moveActivePinBefore(
                        DesktopPlaylistPin.Folder(dragged.folderId),
                        playlistPin(target),
                    )
                }
            }
        }
    }

    fun handleFolderOrganizationDrop(
        dragged: DesktopPlaylistOrganizationDragItem,
        targetFolderId: String,
        targetPinned: Boolean,
    ) {
        when (dragged) {
            is DesktopPlaylistOrganizationDragItem.Playlist -> {
                val moving = dragged.identity
                val movingPin = playlistPin(moving)
                if (movingPin in activePins) togglePlaylistPin(moving)
                DesktopPlaylistOrganizationState.movePlaylist(moving, targetFolderId)
            }
            is DesktopPlaylistOrganizationDragItem.Folder -> {
                val movingFolderId = dragged.folderId
                if (movingFolderId == targetFolderId) return
                val movingPin = DesktopPlaylistPin.Folder(movingFolderId)
                val targetPin = DesktopPlaylistPin.Folder(targetFolderId)
                val movingPinned = movingPin in activePins
                when {
                    movingPinned && targetPinned ->
                        DesktopAppUiHost.moveActivePinBefore(movingPin, targetPin)
                    movingPinned && !targetPinned -> {
                        DesktopAppUiHost.toggleFolderPin(movingFolderId)
                        DesktopPlaylistOrganizationState.moveFolderBefore(movingFolderId, targetFolderId)
                    }
                    !movingPinned && targetPinned -> {
                        DesktopAppUiHost.toggleFolderPin(movingFolderId)
                        DesktopAppUiHost.moveActivePinBefore(movingPin, targetPin)
                    }
                    else -> DesktopPlaylistOrganizationState.moveFolderBefore(movingFolderId, targetFolderId)
                }
            }
        }
    }
    val width by animateDpAsState(
        targetValue = if (collapsed) 72.dp else 220.dp,
        animationSpec = tween(durationMillis = 180),
        label = "Sidebar width",
    )
    // UI zoom reduces Compose density, making 13 dp text only ~10 px at 80%.
    // Keep this brand wordmark at least its 100% physical size for legibility.
    val uiScalePercent by DesktopUiScaleSettings.percent.collectAsState()
    val wordmarkScaleCompensation = (100f / uiScalePercent).coerceAtLeast(1f)
    val micaSidebarEnabled by DesktopAppearanceSettings.micaSidebar.collectAsState()
    val wallpaperTone by DesktopSidebarMica.wallpaperTone.collectAsState()
    LaunchedEffect(micaSidebarEnabled) {
        if (micaSidebarEnabled && DesktopSidebarMica.isSupported) {
            while (true) {
                DesktopSidebarMica.refresh()
                delay(60_000)
            }
        }
    }
    val sidebarColor = if (micaSidebarEnabled && DesktopSidebarMica.isSupported) {
        DesktopSidebarMica.surface(wallpaperTone, DesktopTheme.isDark, DesktopTheme.palette.sidebarSurface)
    } else {
        DesktopTheme.palette.sidebarSurface
    }
    Box(
        Modifier
            .width(width)
            .fillMaxHeight()
            .clipToBounds()
            .then(
                if (micaSidebarEnabled && DesktopSidebarMica.isSupported) {
                    Modifier.background(sidebarColor)
                } else {
                    // Let the page atmosphere bleed subtly into the navigation rail, like a
                    // frosted material. The shared blur preference still provides a cheap,
                    // opaque fallback when blur is disabled.
                    Modifier.desktopChromeGlass(edge = DesktopChromeEdge.END, fade = 0.16f)
                },
            ),
    ) {
        Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
        ) {
            if (collapsed) {
                Box(Modifier.fillMaxWidth().height(35.dp), contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onToggleCollapse,
                        modifier = Modifier.registerTitleBarInteractive("sidebar_toggle_collapsed"),
                    ) {
                        Image(
                            painter = painterResource(Res.drawable.bitchord_logo_original),
                            contentDescription = "Expand sidebar",
                            colorFilter = ColorFilter.tint(DesktopForeground),
                            modifier = Modifier.width(28.dp).height(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            } else Row(
                Modifier.fillMaxWidth().padding(start = 9.dp, top = 1.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(Res.drawable.bitchord_logo_original),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(DesktopForeground),
                    modifier = Modifier.width(28.dp).height(18.dp),
                )
                // Keep the compact, proportional wordmark clear at 80% through 125%
                // UI zoom. The SVG also has breathing room around its glyph outlines.
                Spacer(Modifier.width(13.dp))
                Image(
                    painter = painterResource(Res.drawable.bitchord_wordmark),
                    contentDescription = "BitChord",
                    modifier = Modifier
                        .width(84.dp * wordmarkScaleCompensation)
                        .height(18.dp * wordmarkScaleCompensation),
                    alignment = Alignment.CenterStart,
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(DesktopForeground),
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onToggleCollapse,
                    modifier = Modifier.size(28.dp).registerTitleBarInteractive("sidebar_toggle_expanded"),
                ) {
                    Icon(DesktopIcons.Navigation.ChevronLeft, "Collapse sidebar", tint = DesktopSecondary, modifier = Modifier.size(20.dp))
                }
            }
            if (collapsed) {
                Box(
                    Modifier.fillMaxWidth().height(40.dp).clip(CircleShape)
                        .desktopHoverWash()
                        .clickable(onClick = onOpenQuickSearch),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        BitChordIcons.Search,
                        contentDescription = "Open quick search",
                        tint = DesktopSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            } else {
                val searchShape = RoundedCornerShape(11.dp)
                Row(
                    Modifier.fillMaxWidth().height(40.dp)
                        .clip(searchShape)
                        .background(DesktopSearchFill.copy(alpha = 0.66f))
                        .border(1.dp, DesktopBarEdge.copy(alpha = 0.9f), searchShape)
                        .desktopHoverFill(corner = 11.dp, alpha = 0.045f)
                        .clickable(onClick = onOpenQuickSearch)
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        BitChordIcons.Search,
                        contentDescription = null,
                        tint = DesktopSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "Search music",
                        color = DesktopSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Ctrl K",
                        color = DesktopSecondary.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            DesktopSidebarItem(
                DesktopPrimaryNavigationIcons.Home,
                DesktopStrings["home", "Home"],
                !settingsOpen && destination == DesktopDestination.LISTEN_NOW,
                collapsed = collapsed,
                modifier = Modifier.registerTitleBarInteractive("sidebar_nav_home"),
            ) {
                onDestinationSelected(DesktopDestination.LISTEN_NOW)
            }
            DesktopSidebarItem(DesktopPrimaryNavigationIcons.New, "New", !settingsOpen && destination == DesktopDestination.NEW, collapsed = collapsed) {
                onDestinationSelected(DesktopDestination.NEW)
            }
            DesktopSidebarItem(DesktopPrimaryNavigationIcons.Search, "Search",
                !settingsOpen && (destination == DesktopDestination.SEARCH || destination == DesktopDestination.EXPLORE), collapsed = collapsed) {
                onDestinationSelected(DesktopDestination.SEARCH)
            }
            DesktopSidebarItem(DesktopPrimaryNavigationIcons.Radio, "Radio", !settingsOpen && destination == DesktopDestination.RADIO, collapsed = collapsed) {
                onDestinationSelected(DesktopDestination.RADIO)
            }
            // Match the mobile tab bar glyphs; Library and Spotify remain independent destinations.
            DesktopSidebarItem(DesktopPrimaryNavigationIcons.Library, "Library", !settingsOpen && destination == DesktopDestination.LIBRARY, collapsed = collapsed) {
                onDestinationSelected(DesktopDestination.LIBRARY)
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = desktopChromeDivider())
            Spacer(Modifier.height(12.dp))
            DesktopSidebarItem(BitChordIcons.Clock, "History", !settingsOpen && destination == DesktopDestination.HISTORY, collapsed = collapsed) {
                onDestinationSelected(DesktopDestination.HISTORY)
            }
            val queued by DesktopDownloadQueue.active.collectAsState()
            DesktopSidebarItem(
                BitChordIcons.Download,
                if (queued.isEmpty()) "Downloads" else "Downloads · ${queued.size}",
                !settingsOpen && destination == DesktopDestination.DOWNLOADS,
                collapsed = collapsed,
            ) {
                onDestinationSelected(DesktopDestination.DOWNLOADS)
            }
            DesktopSidebarItem(BitChordIcons.Library, "Local Music", !settingsOpen && destination == DesktopDestination.LOCAL_MUSIC, collapsed = collapsed) {
                onDestinationSelected(DesktopDestination.LOCAL_MUSIC)
            }
            DesktopSidebarItem(
                BitChordIcons.Library, "Spotify", !settingsOpen && destination == DesktopDestination.SPOTIFY,
                collapsed = collapsed, logo = SharedUiRes.drawable.spotify_logo,
            ) {
                onDestinationSelected(DesktopDestination.SPOTIFY)
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = desktopChromeDivider())
            Spacer(Modifier.height(12.dp))
            if (!collapsed) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Playlists",
                        color = DesktopSecondary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = onCreateFolder,
                        modifier = Modifier.size(26.dp),
                    ) {
                        Icon(
                            DesktopIcons.Settings.Folder,
                            "Create playlist folder",
                            tint = DesktopSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { playlistSortMenuOpen = true },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(
                                DesktopIcons.Navigation.Sort,
                                "Sort playlists",
                                tint = DesktopSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = playlistSortMenuOpen,
                            onDismissRequest = { playlistSortMenuOpen = false },
                        ) {
                            DesktopPlaylistSidebarSortMode.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                option.label,
                                                fontWeight = if (organization.unfiledSortMode == option) FontWeight.SemiBold else FontWeight.Medium,
                                            )
                                            Text(
                                                option.description,
                                                color = DesktopSecondary,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    },
                                    onClick = {
                                        DesktopPlaylistOrganizationState.setUnfiledSortMode(option)
                                        playlistSortMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                    Box {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .desktopHoverFill(alpha = 0.08f)
                                .clickable { playlistFilterMenuOpen = true },
                            color = DesktopTheme.palette.navSelectedSurface,
                            shape = RoundedCornerShape(9.dp),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(
                                    if (ownershipLoading && needsOwnership) "Checking…" else playlistFilter.label,
                                    color = DesktopForeground,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                                Text(
                                    "⌄",
                                    color = DesktopSecondary,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = playlistFilterMenuOpen,
                            onDismissRequest = { playlistFilterMenuOpen = false },
                        ) {
                            DesktopPlaylistSidebarFilter.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                option.label,
                                                fontWeight = if (playlistFilter == option) FontWeight.SemiBold else FontWeight.Medium,
                                            )
                                            Text(
                                                option.description,
                                                color = DesktopSecondary,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    },
                                    onClick = {
                                        playlistFilter = option
                                        playlistFilterMenuOpen = false
                                    },
                                    enabled = option != DesktopPlaylistSidebarFilter.SUBSCRIBED || youtubeSignedIn,
                                )
                            }
                        }
                    }
                }
            }
            val playlistNavState = rememberLazyListState()
            val playlistNavScrollbarAdapter = remember(playlistNavState) {
                DesktopScrollableScrollbarAdapter(playlistNavState)
            }
            val sidebarScrollScope = rememberCoroutineScope()
            if (collapsed) {
                DesktopSidebarItem(DesktopIcons.Actions.PlaylistPlay, "Browse playlists", false, collapsed = true) {
                    onToggleCollapse()
                }
                Spacer(Modifier.weight(1f))
            } else {
                var dragScrollDirection by remember { mutableStateOf(0) }
                LaunchedEffect(dragScrollDirection) {
                    while (dragScrollDirection != 0) {
                        playlistNavState.scrollBy(dragScrollDirection * 8f)
                        delay(16L)
                    }
                }
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    LazyColumn(
                        state = playlistNavState,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(playlistNavState) {
                                coroutineScope {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            // The sidebar accepts song drags and playlist/folder organization drags.
                                            // Both must keep wheel scrolling available while the native drag is active.
                                            if (
                                                event.type != PointerEventType.Scroll ||
                                                (!DesktopSongDragRegistry.isDragging && !DesktopPlaylistOrganizationDragRegistry.isDragging)
                                            ) continue
                                            val change = event.changes.firstOrNull() ?: continue
                                            val delta = change.scrollDelta.y
                                            if (delta != 0f) {
                                                change.consume()
                                                sidebarScrollScope.launch { playlistNavState.scrollBy(delta * 1.35f) }
                                            }
                                        }
                                    }
                                }
                            }
                            .desktopTopScrollFade(playlistNavState),
                        contentPadding = PaddingValues(top = 20.dp, bottom = 20.dp, end = 14.dp),
                    ) {
                if (needsOwnership && ownershipVerified && ownershipUnknownCount > 0) {
                    item(key = "playlist-ownership-unknown") {
                        Text(
                            "$ownershipUnknownCount playlist${if (ownershipUnknownCount == 1) "" else "s"} could not be classified. Open All to see them.",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            color = DesktopSecondary.copy(alpha = 0.68f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                if (resolvedPins.isNotEmpty()) {
                    item(key = "sidebar-pinned-heading") {
                        Text(
                            "Fixadas",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            color = DesktopSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    resolvedPins.forEach { pin ->
                        when (pin) {
                            is DesktopPlaylistPin.Folder -> {
                                val folder = organization.folders.firstOrNull { it.id == pin.folderId }
                                if (folder != null) {
                                    item(key = "pinned-folder:${folder.id}") {
                                        DesktopSidebarFolderRow(
                                            folder = folder,
                                            selected = openedPlaylistFolderId == folder.id,
                                            pinned = true,
                                            onClick = { onOpenPlaylistFolder(folder.id) },
                                            onEdit = { onEditFolder(folder) },
                                            onDelete = { onDeleteFolder(folder) },
                                            onTogglePin = { DesktopAppUiHost.toggleFolderPin(folder.id) },
                                            onToggleCollapsed = {
                                                DesktopPlaylistOrganizationState.setFolderCollapsed(folder.id, !folder.collapsed)
                                            },
                                            onCreateFolder = onCreateFolder,
                                            onDropOrganization = { dragged ->
                                                handleFolderOrganizationDrop(dragged, folder.id, targetPinned = true)
                                            },
                                        )
                                    }
                                    if (!folder.collapsed) {
                                        val members = DesktopPlaylistOrganizationStore.orderedFolderMembers(
                                            folder,
                                            availablePlaylistNames,
                                        )
                                        items(members, key = { identity -> "pinned-folder-member:${identityKey(identity)}" }) { identity ->
                                            DesktopSidebarPlaylistRow(
                                                identity = identity,
                                                accountPlaylist = accountByIdentity[identity],
                                                localPlaylist = localByIdentity[identity],
                                                selected = when (identity) {
                                                    is DesktopPlaylistOrganizationIdentity.Remote -> openedCollectionId == identity.browseId
                                                    is DesktopPlaylistOrganizationIdentity.Local -> openedCollectionId == identity.localPlaylistId
                                                },
                                                pinned = identity in individuallyPinnedIdentities,
                                                currentFolderId = folder.id,
                                                organization = organization,
                                                showPlaylistCovers = showPlaylistCovers,
                                                nowPlaying = playlistIsNowPlaying(identity),
                                                onBuildPlaylistMenuActions = onBuildPlaylistMenuActions,
                                                onCreateFolder = onCreateFolder,
                                                onTogglePin = { togglePlaylistPin(identity) },
                                                onMoveToFolder = { targetFolder -> movePlaylistToFolder(identity, targetFolder) },
                                                onClick = {
                                                    when (identity) {
                                                        is DesktopPlaylistOrganizationIdentity.Remote ->
                                                            accountByIdentity[identity]?.let(onOpenAccountPlaylist)
                                                        is DesktopPlaylistOrganizationIdentity.Local ->
                                                            localByIdentity[identity]?.let(onOpenLocalPlaylist)
                                                    }
                                                },
                                                onDropSongToAccount = onDropAccountPlaylist,
                                                onDropSongToLocal = onDropLocalPlaylist,
                                                onDropOrganization = { dragged ->
                                                    handlePlaylistOrganizationDrop(dragged, identity, folder.id, targetPinned = true)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            is DesktopPlaylistPin.Remote -> {
                                val identity = DesktopPlaylistOrganizationIdentity.Remote(pin.accountId, pin.browseId)
                                if (identity !in pinnedFolderMembers) {
                                    val playlist = accountByIdentity[identity]
                                    if (playlist != null) {
                                        item(key = "pinned:${identityKey(identity)}") {
                                            DesktopSidebarPlaylistRow(
                                                identity = identity,
                                                accountPlaylist = playlist,
                                                localPlaylist = null,
                                                selected = !settingsOpen && openedCollectionId == pin.browseId,
                                                pinned = true,
                                                currentFolderId = DesktopPlaylistOrganizationStore.folderFor(organization, identity),
                                                organization = organization,
                                                showPlaylistCovers = showPlaylistCovers,
                                                nowPlaying = playlistIsNowPlaying(identity),
                                                onBuildPlaylistMenuActions = onBuildPlaylistMenuActions,
                                                onCreateFolder = onCreateFolder,
                                                onTogglePin = { DesktopAppUiHost.toggleRemotePin(pin.accountId, pin.browseId) },
                                                onMoveToFolder = { targetFolder -> movePlaylistToFolder(identity, targetFolder) },
                                                onClick = { onOpenAccountPlaylist(playlist) },
                                                onDropSongToAccount = onDropAccountPlaylist,
                                                onDropSongToLocal = onDropLocalPlaylist,
                                                onDropOrganization = { dragged ->
                                                    handlePlaylistOrganizationDrop(
                                                        dragged,
                                                        identity,
                                                        targetFolderId = null,
                                                        targetPinned = true,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            is DesktopPlaylistPin.Local -> {
                                val identity = DesktopPlaylistOrganizationIdentity.Local(pin.localPlaylistId)
                                if (identity !in pinnedFolderMembers) {
                                    val playlist = localByIdentity[identity]
                                    if (playlist != null) {
                                        item(key = "pinned:${identityKey(identity)}") {
                                            DesktopSidebarPlaylistRow(
                                                identity = identity,
                                                accountPlaylist = null,
                                                localPlaylist = playlist,
                                                selected = !settingsOpen && openedCollectionId == pin.localPlaylistId,
                                                pinned = true,
                                                currentFolderId = DesktopPlaylistOrganizationStore.folderFor(organization, identity),
                                                organization = organization,
                                                showPlaylistCovers = showPlaylistCovers,
                                                nowPlaying = playlistIsNowPlaying(identity),
                                                onBuildPlaylistMenuActions = onBuildPlaylistMenuActions,
                                                onCreateFolder = onCreateFolder,
                                                onTogglePin = { DesktopAppUiHost.toggleLocalPin(pin.localPlaylistId) },
                                                onMoveToFolder = { targetFolder -> movePlaylistToFolder(identity, targetFolder) },
                                                onClick = { onOpenLocalPlaylist(playlist) },
                                                onDropSongToAccount = onDropAccountPlaylist,
                                                onDropSongToLocal = onDropLocalPlaylist,
                                                onDropOrganization = { dragged ->
                                                    handlePlaylistOrganizationDrop(
                                                        dragged,
                                                        identity,
                                                        targetFolderId = null,
                                                        targetPinned = true,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            is DesktopPlaylistPin.UnassignedLegacy -> Unit
                        }
                    }
                }

                if (unpinnedFolders.isNotEmpty()) {
                    item(key = "sidebar-folders-heading") {
                        Text(
                            "Folders",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            color = DesktopSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    unpinnedFolders.forEach { folder ->
                        item(key = "folder:${folder.id}") {
                            DesktopSidebarFolderRow(
                                folder = folder,
                                selected = openedPlaylistFolderId == folder.id,
                                pinned = false,
                                onClick = { onOpenPlaylistFolder(folder.id) },
                                onEdit = { onEditFolder(folder) },
                                onDelete = { onDeleteFolder(folder) },
                                onTogglePin = { DesktopAppUiHost.toggleFolderPin(folder.id) },
                                onToggleCollapsed = {
                                    DesktopPlaylistOrganizationState.setFolderCollapsed(folder.id, !folder.collapsed)
                                },
                                onCreateFolder = onCreateFolder,
                                onDropOrganization = { dragged ->
                                    handleFolderOrganizationDrop(dragged, folder.id, targetPinned = false)
                                },
                            )
                        }
                        if (!folder.collapsed) {
                            val members = DesktopPlaylistOrganizationStore.orderedFolderMembers(
                                folder,
                                availablePlaylistNames,
                            ).filterNot { it in individuallyPinnedIdentities }
                            items(members, key = { identity -> "folder-member:${identityKey(identity)}" }) { identity ->
                                DesktopSidebarPlaylistRow(
                                    identity = identity,
                                    accountPlaylist = accountByIdentity[identity],
                                    localPlaylist = localByIdentity[identity],
                                    selected = when (identity) {
                                        is DesktopPlaylistOrganizationIdentity.Remote -> openedCollectionId == identity.browseId
                                        is DesktopPlaylistOrganizationIdentity.Local -> openedCollectionId == identity.localPlaylistId
                                    },
                                    pinned = false,
                                    currentFolderId = folder.id,
                                    organization = organization,
                                    showPlaylistCovers = showPlaylistCovers,
                                    nowPlaying = playlistIsNowPlaying(identity),
                                    onBuildPlaylistMenuActions = onBuildPlaylistMenuActions,
                                    onCreateFolder = onCreateFolder,
                                    onTogglePin = { togglePlaylistPin(identity) },
                                    onMoveToFolder = { targetFolder -> movePlaylistToFolder(identity, targetFolder) },
                                    onClick = {
                                        when (identity) {
                                            is DesktopPlaylistOrganizationIdentity.Remote ->
                                                accountByIdentity[identity]?.let(onOpenAccountPlaylist)
                                            is DesktopPlaylistOrganizationIdentity.Local ->
                                                localByIdentity[identity]?.let(onOpenLocalPlaylist)
                                        }
                                    },
                                    onDropSongToAccount = onDropAccountPlaylist,
                                    onDropSongToLocal = onDropLocalPlaylist,
                                    onDropOrganization = { dragged ->
                                        handlePlaylistOrganizationDrop(dragged, identity, folder.id, targetPinned = false)
                                    },
                                )
                            }
                        }
                    }
                }

                if (hasUnpinnedPlaylists) {
                    item(key = "sidebar-all-playlists-heading") {
                        Text(
                            "All playlists",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            color = DesktopSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    items(unfiledPlaylists, key = { identity -> "unfiled:${identityKey(identity)}" }) { identity ->
                        DesktopSidebarPlaylistRow(
                            identity = identity,
                            accountPlaylist = accountByIdentity[identity],
                            localPlaylist = localByIdentity[identity],
                            selected = when (identity) {
                                is DesktopPlaylistOrganizationIdentity.Remote -> openedCollectionId == identity.browseId
                                is DesktopPlaylistOrganizationIdentity.Local -> openedCollectionId == identity.localPlaylistId
                            },
                            pinned = false,
                            currentFolderId = null,
                            organization = organization,
                            showPlaylistCovers = showPlaylistCovers,
                            nowPlaying = playlistIsNowPlaying(identity),
                            onBuildPlaylistMenuActions = onBuildPlaylistMenuActions,
                            onCreateFolder = onCreateFolder,
                            onTogglePin = { togglePlaylistPin(identity) },
                            onMoveToFolder = { targetFolder -> movePlaylistToFolder(identity, targetFolder) },
                            onClick = {
                                when (identity) {
                                    is DesktopPlaylistOrganizationIdentity.Remote ->
                                        accountByIdentity[identity]?.let(onOpenAccountPlaylist)
                                    is DesktopPlaylistOrganizationIdentity.Local ->
                                        localByIdentity[identity]?.let(onOpenLocalPlaylist)
                                }
                            },
                            onDropSongToAccount = onDropAccountPlaylist,
                            onDropSongToLocal = onDropLocalPlaylist,
                            onDropOrganization = { dragged ->
                                handlePlaylistOrganizationDrop(dragged, identity, null, targetPinned = false)
                            },
                        )
                    }
                }
                if (visibleAccountPlaylists.isEmpty() && visibleLocalPlaylists.isEmpty() &&
                    resolvedPins.isEmpty() && unpinnedFolders.isEmpty()
                ) {
                    item {
                        Text(
                            when {
                                needsOwnership && youtubeSignedIn && ownershipLoading -> "Checking playlist ownership…"
                                needsOwnership && youtubeSignedIn && ownershipError != null -> ownershipError!!
                                playlistFilter == DesktopPlaylistSidebarFilter.SUBSCRIBED && !youtubeSignedIn ->
                                    "Sign in to see subscribed playlists"
                                playlistFilter == DesktopPlaylistSidebarFilter.CREATED_BY_ME ->
                                    "No playlists created by you were found"
                                playlistFilter == DesktopPlaylistSidebarFilter.SUBSCRIBED ->
                                    "No subscribed playlists were found"
                                else -> "Your playlists will appear here"
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                            color = DesktopSecondary.copy(alpha = 0.68f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                    }
                    Box(
                        Modifier.align(Alignment.TopCenter).fillMaxWidth().height(20.dp)
                            .desktopSidebarDragScrollEdgeTarget(-1) { dragScrollDirection = it },
                    )
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(20.dp)
                            .desktopSidebarDragScrollEdgeTarget(1) { dragScrollDirection = it },
                    )
                    if (playlistNavState.canScrollForward || playlistNavState.canScrollBackward) {
                        DesktopVerticalScrollbar(
                            adapter = playlistNavScrollbarAdapter,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }
            }
            HorizontalDivider(color = desktopChromeDivider())
            Spacer(Modifier.height(8.dp))
            if (showAccountInSidebar) {
                if (collapsed) {
                    Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) {
                        DesktopAccountButton(avatar = accountAvatar, onClick = onOpenAccounts)
                    }
                } else Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .desktopHoverFill(corner = 8.dp, alpha = 0.07f)
                        .clickable(onClick = onOpenAccounts)
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DesktopAccountButton(avatar = accountAvatar, onClick = onOpenAccounts)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            accountName,
                            color = DesktopForeground,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (accountName == "Sign in") "Connect account" else "Account",
                            color = DesktopSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            DesktopSidebarItem(DesktopIcons.Settings.General, "Settings", settingsOpen, collapsed = collapsed) {
                onOpenSettings()
            }
        }
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .width(1.dp)
                .fillMaxHeight()
                .background(desktopChromeDivider()),
        )
    }
}


private fun identityKey(identity: DesktopPlaylistOrganizationIdentity): String = when (identity) {
    is DesktopPlaylistOrganizationIdentity.Remote -> "remote:${identity.accountId}:${identity.browseId}"
    is DesktopPlaylistOrganizationIdentity.Local -> "local:${identity.localPlaylistId}"
}

@Composable
private fun DesktopSidebarPlaylistRow(
    identity: DesktopPlaylistOrganizationIdentity,
    accountPlaylist: ShelfItem?,
    localPlaylist: DesktopPlaylist?,
    selected: Boolean,
    pinned: Boolean,
    currentFolderId: String?,
    organization: DesktopPlaylistOrganization,
    showPlaylistCovers: Boolean,
    nowPlaying: Boolean,
    onCreateFolder: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveToFolder: (String?) -> Unit,
    onClick: () -> Unit,
    onBuildPlaylistMenuActions: (DesktopPlaylistOrganizationIdentity, String, DesktopPlaylist?) -> DesktopCollectionMenuActions,
    onDropSongToAccount: (ShelfItem, DesktopSongDragPayload) -> Unit,
    onDropSongToLocal: (DesktopPlaylist, DesktopSongDragPayload) -> Unit,
    onDropOrganization: (DesktopPlaylistOrganizationDragItem) -> Unit,
) {
    val title = accountPlaylist?.title ?: localPlaylist?.title.orEmpty()
    val thumbnailUrl = accountPlaylist?.thumbnailUrl ?: localPlaylist?.songs?.firstOrNull()?.thumbnailUrl
    var menuOpen by remember(identity) { mutableStateOf(false) }
    var dropHovered by remember(identity) { mutableStateOf(false) }
    var organizationDropHovered by remember(identity) { mutableStateOf(false) }
    val songDrop = when {
        accountPlaylist != null -> Modifier.desktopSongDropTarget(
            onDrop = { payload -> onDropSongToAccount(accountPlaylist, payload) },
            onHoverChanged = { dropHovered = it },
        )
        localPlaylist != null -> Modifier.desktopSongDropTarget(
            onDrop = { payload -> onDropSongToLocal(localPlaylist, payload) },
            onHoverChanged = { dropHovered = it },
        )
        else -> Modifier
    }
    val folderGuide = if (currentFolderId != null) {
        Modifier
            .padding(start = 18.dp)
            .drawWithContent {
                // A compact accent pill keeps the folder hierarchy visible without
                // repeating a full-height rail and elbow beside every playlist row.
                val markerHeight = 14.dp.toPx()
                drawRoundRect(
                    color = DesktopTheme.palette.navAccent.copy(alpha = 0.48f),
                    topLeft = androidx.compose.ui.geometry.Offset(
                        x = 4.dp.toPx(),
                        y = ((size.height - markerHeight) / 2f).coerceAtLeast(0f),
                    ),
                    size = androidx.compose.ui.geometry.Size(3.dp.toPx(), markerHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        1.5.dp.toPx(),
                        1.5.dp.toPx(),
                    ),
                )
                drawContent()
            }
    } else Modifier
    DesktopSidebarItem(
        icon = DesktopIcons.Actions.PlaylistPlay,
        label = title,
        selected = selected,
        thumbnailUrl = thumbnailUrl.takeIf { showPlaylistCovers },
        nowPlaying = nowPlaying,
        modifier = folderGuide.then(
            songDrop.desktopPlaylistOrganizationDropTarget(
                onDrop = onDropOrganization,
                onHoverChanged = { organizationDropHovered = it },
            ),
        ),
        dropTargetHovered = dropHovered,
        dropTargetActive = dropHovered,
        dropInsertionBefore = organizationDropHovered,
        onContextMenu = { menuOpen = true },
        dragItem = DesktopPlaylistOrganizationDragItem.Playlist(identity),
        pinned = pinned,
        onClick = onClick,
    )
    DesktopPlaylistOrganizationContextMenu(
        expanded = menuOpen,
        isPinned = pinned,
        folders = organization.folders,
        currentFolderId = currentFolderId,
        collectionActions = onBuildPlaylistMenuActions(identity, title, localPlaylist),
        onDismiss = { menuOpen = false },
        onOpenPlaylist = onClick,
        onTogglePin = onTogglePin,
        onMoveToFolder = onMoveToFolder,
        onCreateFolder = onCreateFolder,
    )
}

@Composable
private fun DesktopSidebarFolderRow(
    folder: DesktopPlaylistFolder,
    selected: Boolean,
    pinned: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleCollapsed: () -> Unit,
    onCreateFolder: () -> Unit,
    onDropOrganization: (DesktopPlaylistOrganizationDragItem) -> Unit,
) {
    var menuOpen by remember(folder.id) { mutableStateOf(false) }
    DesktopSidebarItem(
        icon = DesktopIcons.Settings.Folder,
        label = folder.name,
        selected = selected,
        modifier = Modifier.desktopPlaylistOrganizationDropTarget(onDropOrganization),
        onContextMenu = { menuOpen = true },
        dragItem = DesktopPlaylistOrganizationDragItem.Folder(folder.id),
        pinned = pinned,
        trailingIcon = if (folder.collapsed) DesktopIcons.Navigation.ChevronRight else DesktopIcons.Window.ExpandMore,
        onTrailingIconClick = onToggleCollapsed,
        onClick = onClick,
    )
    DesktopPlaylistFolderContextMenu(
        expanded = menuOpen,
        folder = folder,
        pinned = pinned,
        onDismiss = { menuOpen = false },
        onEdit = onEdit,
        onTogglePin = onTogglePin,
        onToggleCollapsed = onToggleCollapsed,
        onDelete = onDelete,
        onCreateFolder = onCreateFolder,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesktopSidebarItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    collapsed: Boolean = false,
    logo: org.jetbrains.compose.resources.DrawableResource? = null,
    thumbnailUrl: String? = null,
    modifier: Modifier = Modifier,
    dropTargetHovered: Boolean = false,
    dropTargetActive: Boolean = false,
    dropInsertionBefore: Boolean = false,
    onContextMenu: (() -> Unit)? = null,
    dragItem: DesktopPlaylistOrganizationDragItem? = null,
    pinned: Boolean = false,
    nowPlaying: Boolean = false,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onTrailingIconClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val navShape = RoundedCornerShape(8.dp)
    val isDark = DesktopTheme.isDark
    val selectedRim = if (selected) {
        Modifier.border(
            width = 0.75.dp,
            brush = Brush.verticalGradient(
                0.0f to if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.65f),
                0.4f to if (isDark) Color.White.copy(alpha = 0.08f) else Color(0x181D2636),
                1.0f to if (isDark) Color.White.copy(alpha = 0.04f) else Color(0x261D2636),
            ),
            shape = navShape,
        )
    } else {
        Modifier
    }
    if (collapsed) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text(label) } },
            state = rememberTooltipState(),
        ) {
            Box(
                modifier.fillMaxWidth().height(42.dp)
                    .clip(navShape)
                    .background(if (selected) DesktopTheme.palette.navSelectedSurface else Color.Transparent)
                    .then(selectedRim)
                    .desktopHoverFill(alpha = if (selected) 0.035f else 0.075f)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Box(
                    Modifier.align(Alignment.CenterStart).width(3.dp).height(18.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(DesktopTheme.palette.navAccent),
                )
                if (logo != null) {
                    Icon(painterResource(logo), label, tint = if (selected) DesktopTheme.palette.navAccent else DesktopSecondary, modifier = Modifier.size(20.dp))
                } else if (thumbnailUrl != null) {
                    DesktopArtwork(thumbnailUrl, Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)), px = ROW_ART_PX)
                } else {
                    Icon(icon, label, tint = if (selected) DesktopTheme.palette.navAccent else DesktopSecondary, modifier = Modifier.size(20.dp))
                }
                if (nowPlaying) {
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(12.dp)
                            .clip(CircleShape)
                            .background(DesktopTheme.palette.navSelectedSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            DesktopIcons.Player.Play,
                            contentDescription = "Now playing",
                            tint = DesktopTheme.palette.navAccent,
                            modifier = Modifier.size(8.dp),
                        )
                    }
                }
            }
        }
        return
    }
    Row(
        modifier
            .padding(top = if (dropInsertionBefore) 8.dp else 0.dp)
            .fillMaxWidth()
            .contextClick(onContextMenu)
            .clip(navShape)
            .background(
                when {
                    dropTargetHovered -> DesktopTheme.palette.navAccent.copy(alpha = 0.22f)
                    dropTargetActive -> DesktopTheme.palette.navAccent.copy(alpha = 0.055f)
                    selected -> DesktopTheme.palette.navSelectedSurface
                    else -> Color.Transparent
                },
            )
            .then(
                if (dropTargetActive) Modifier.border(1.35.dp, DesktopTheme.palette.navAccent.copy(alpha = 0.96f), navShape)
                else selectedRim,
            )
            .desktopHoverFill(alpha = if (selected || dropTargetHovered) 0.035f else 0.075f)
            .then(dragItem?.let { Modifier.desktopPlaylistOrganizationDragSource(it, label) } ?: Modifier)
            .drawWithContent {
                drawContent()
                if (dropInsertionBefore) {
                    val inset = 10.dp.toPx()
                    drawLine(
                        color = DesktopTheme.palette.navAccent,
                        start = androidx.compose.ui.geometry.Offset(inset, 1.dp.toPx()),
                        end = androidx.compose.ui.geometry.Offset(size.width - inset, 1.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Box(
                Modifier.width(3.dp).height(18.dp)
                    .clip(RoundedCornerShape(3.dp)).background(DesktopTheme.palette.navAccent),
            )
        } else {
            Spacer(Modifier.width(3.dp))
        }
        Spacer(Modifier.width(6.dp))
        if (logo != null) {
            Icon(painterResource(logo), label, tint = if (selected) DesktopTheme.palette.navAccent else DesktopSecondary, modifier = Modifier.size(18.dp))
        } else if (thumbnailUrl != null) {
            DesktopArtwork(thumbnailUrl, Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)), px = ROW_ART_PX)
        } else {
            Icon(icon, label, tint = if (selected) DesktopTheme.palette.navAccent else DesktopSecondary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = if (selected) DesktopForeground else DesktopSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (nowPlaying) {
            Icon(
                DesktopIcons.Player.Play,
                contentDescription = "Now playing",
                tint = DesktopTheme.palette.navAccent,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        if (pinned) {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = { PlainTooltip { Text("Pinned") } },
                state = rememberTooltipState(),
            ) {
                Icon(
                    DesktopIcons.Actions.Pin,
                    contentDescription = "Pinned",
                    tint = DesktopTheme.palette.navAccent,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        trailingIcon?.let { icon ->
            if (onTrailingIconClick != null) {
                Box(
                    modifier = Modifier.size(20.dp).clickable(onClick = onTrailingIconClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = if (icon == DesktopIcons.Window.ExpandMore) "Collapse folder" else "Expand folder",
                        tint = DesktopSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Icon(
                    icon,
                    contentDescription = if (icon == DesktopIcons.Window.ExpandMore) "Collapse folder" else "Expand folder",
                    tint = DesktopSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun DesktopBottomChrome(
    compact: Boolean,
    destination: DesktopDestination,
    settingsOpen: Boolean,
    showPlayer: Boolean,
    song: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    previousEnabled: Boolean,
    progress: Float,
    volume: Float,
    muted: Boolean,
    onToggleMute: () -> Unit,
    pipOpen: Boolean,
    audioOutputOpen: Boolean,
    shuffle: Boolean,
    repeatMode: DesktopRepeatMode,
    sidePanel: DesktopSidePanel?,
    onDestinationSelected: (DesktopDestination) -> Unit,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffleChange: (Boolean) -> Unit,
    onRepeatModeChange: (DesktopRepeatMode) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenAudioOutput: (Rect) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenPip: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenDetails: () -> Unit,
    liked: Boolean,
    onToggleLike: (() -> Unit)?,
    songMenu: (@Composable (DesktopMiniPlayerMenuActions) -> Unit)?,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showPlayer) {
            DesktopMiniPlayer(
                song = song,
                isPlaying = isPlaying,
                isLoading = isLoading,
                previousEnabled = previousEnabled,
                progress = progress,
                volume = volume,
                muted = muted,
                onToggleMute = onToggleMute,
                pipOpen = pipOpen,
                audioOutputOpen = audioOutputOpen,
                shuffle = shuffle,
                repeatMode = repeatMode,
                sidePanel = sidePanel,
                onExpand = onExpand,
                onPlayPause = onPlayPause,
                onPrevious = onPrevious,
                onNext = onNext,
                onShuffleChange = onShuffleChange,
                onRepeatModeChange = onRepeatModeChange,
                onVolumeChange = onVolumeChange,
                onOpenAudioOutput = onOpenAudioOutput,
                onOpenLyrics = onOpenLyrics,
                onOpenPip = onOpenPip,
                onOpenQueue = onOpenQueue,
                onOpenDetails = onOpenDetails,
                liked = liked,
                onToggleLike = onToggleLike,
                songMenu = songMenu,
            )
        }
        if (compact) DesktopFloatingNavigation(destination, settingsOpen, onDestinationSelected)
    }
}

@Composable
private fun DesktopFloatingNavigation(
    destination: DesktopDestination,
    settingsOpen: Boolean,
    onDestinationSelected: (DesktopDestination) -> Unit,
) {
    // Use the same mobile tab glyphs as the expanded sidebar; Search replaces legacy Explore.
    val tabs = listOf(
        DesktopDestination.LISTEN_NOW to (DesktopPrimaryNavigationIcons.Home to "Home"),
        DesktopDestination.NEW to (DesktopPrimaryNavigationIcons.New to "New"),
        DesktopDestination.SEARCH to (DesktopPrimaryNavigationIcons.Search to "Search"),
        DesktopDestination.RADIO to (DesktopPrimaryNavigationIcons.Radio to "Radio"),
        DesktopDestination.LIBRARY to (DesktopPrimaryNavigationIcons.Library to "Library"),
    )
    val selected: DesktopDestination? = if (settingsOpen) {
        null
    } else {
        when (destination) {
            DesktopDestination.EXPLORE -> DesktopDestination.SEARCH // Support restored legacy routes.
            DesktopDestination.SPOTIFY -> DesktopDestination.LIBRARY
            else -> tabs.firstOrNull { it.first == destination }?.first
        }
    }
    val shape = RoundedCornerShape(percent = 50)
    Surface(
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .clip(shape)
            .desktopBarGlass(shape, DesktopBlurArea.FLOATING_PLAYER),
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEach { (item, iconAndLabel) ->
                val isSelected = item == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (isSelected) DesktopTheme.palette.navAccent.copy(alpha = 0.18f) else Color.Transparent)
                        .clickable { onDestinationSelected(item) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(iconAndLabel.first, iconAndLabel.second, tint = if (isSelected) DesktopTheme.palette.navAccent else DesktopSecondary, modifier = Modifier.size(20.dp))
                    Text(iconAndLabel.second, color = if (isSelected) DesktopForeground else DesktopSecondary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
internal fun DesktopSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocusChanged: (Boolean) -> Unit = {},
    placeholder: String = "Search",
    pill: Boolean = false,
    searchHaze: HazeState? = null,
    settings: Boolean = false,
) {
    val searchShape = if (pill) RoundedCornerShape(percent = 50) else RoundedCornerShape(7.dp)
    val onShortcutFocusChanged = LocalDesktopShortcutTextFocus.current
    val shortcutModalVisible = LocalDesktopShortcutModalVisible.current
    val searchBlurReduced = !DesktopAppearanceSettings.blurEnabled(DesktopBlurArea.SEARCH_PAGE)
    val searchSurface = if (settings) {
        Modifier.background(DesktopCardInsetFill, searchShape)
    } else if (searchHaze != null) {
        Modifier.desktopSearchGlass(searchHaze, searchShape, searchBlurReduced)
    } else if (searchBlurReduced) {
        Modifier.background(DesktopSearchFill, searchShape)
            .border(1.dp, DesktopForeground.copy(alpha = 0.10f), searchShape)
    } else {
        Modifier.desktopBarGlass(searchShape, DesktopBlurArea.SEARCH_PAGE)
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(if (pill) 42.dp else 36.dp)
            .clip(searchShape)
            .then(searchSurface)
            .then(if (settings) Modifier else Modifier.clickable { focusRequester.requestFocus() })
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = query,
            onValueChange = { value ->
                if (shortcutModalVisible?.invoke() != true) onQueryChange(value)
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (settings) Modifier.semantics { contentDescription = placeholder } else Modifier)
                .focusRequester(focusRequester)
                .onFocusChanged {
                    onFocusChanged(it.isFocused)
                    onShortcutFocusChanged?.invoke(it.isFocused)
                }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Enter) {
                        onSearch()
                        true
                    } else {
                        false
                    }
                },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = DesktopForeground),
            cursorBrush = SolidColor(DesktopAccent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            decorationBox = { innerTextField ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        BitChordIcons.Search,
                        contentDescription = if (settings) null else "Search",
                        tint = DesktopSecondary,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .then(if (settings) Modifier else Modifier.clickable { onSearch() })
                            .padding(3.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isBlank()) {
                            Text(placeholder, color = DesktopSecondary, maxLines = 1)
                        }
                        innerTextField()
                    }
                    if (pill && query.isNotEmpty()) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onQueryChange("")
                                    focusRequester.requestFocus()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                DesktopIcons.Actions.Close,
                                "Clear search",
                                tint = DesktopSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
internal fun DesktopFrame(
    containerColor: Color,
    hasFloatingPlayer: Boolean,
    fullBleedTop: Boolean = false,
    menuPortal: DesktopMenuPortalState,
    onMenuClosed: () -> Unit,
    modifier: Modifier = Modifier,
    sidebarCollapsed: Boolean,
    sidebarDrawerOpen: Boolean,
    onSidebarCollapsedChange: (Boolean) -> Unit,
    onSidebarDrawerOpenChange: (Boolean) -> Unit,
    /**
     * The open page's own colours, painted across the whole window rather than only the content
     * area, so the title bar, top bar and sidebar take their tint from the page they are framing
     * instead of staying a flat slab beside it.
     */
    /** Receives true when its solid base should be left clear for the system material. */
    backdrop: @Composable (transparentBase: Boolean) -> Unit,
    // Frame selects inline expanded, inline rail, or floating expanded presentation.
    sidebar: @Composable (Boolean, () -> Unit, () -> Unit) -> Unit,
    bottomBar: @Composable (Boolean) -> Unit,
    topBar: @Composable (Boolean) -> Unit,
    /** The column on the far side of the page — the lyrics or the queue, when one is open. */
    trailing: @Composable () -> Unit = {},
    overlay: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val haze = remember { HazeState() }
    val menuHaze = remember { HazeState() }
    val globalScrollbarRegistry = remember { DesktopGlobalScrollbarRegistry() }
    menuPortal.onClosed = onMenuClosed
    val oldTopPlayerEnabled by DesktopAppearanceSettings.enableOldTopMusicPlayerStyle.collectAsState()
    val fullScreen by DesktopWindowMode.fullScreen.collectAsState()
    val placement by DesktopWindowMode.placement.collectAsState()
    val uiScalePercent by DesktopUiScaleSettings.percent.collectAsState()
    val integratedCaptionActive = DesktopWindowsCaptionMetrics.isIntegratedTitleBarActive(
        isWindows = DesktopPlatform.isWindows,
        isFullscreen = fullScreen,
        isNativeCaptionAttached = DesktopWindowsNativeCaption.attachedRevision >= 0 && DesktopWindowsNativeCaption.isAttached,
    )
    val hitTestRegistry = remember { DesktopTitleBarHitTestRegistry() }
    val windowActions = LocalDesktopWindowActions.current
    val density = LocalDensity.current
    val systemDensity = LocalDesktopSystemDensity.current ?: density
    val integratedTitleBarSpacerHeight = DesktopWindowsCaptionMetrics.integratedTitleBarHeight(uiScalePercent)
    val artworkLoadObserver: ((Boolean, Long, Int, String?) -> Unit)? = remember {
        if (!DesktopStartupDiagnostics.isEnabled) {
            null
        } else {
            { success, durationNanos, attempt, dataSource ->
                // Only slow/error requests are useful during manual diagnosis. Keep this off
                // the Compose draw and image-decoder threads with the existing bounded reporter.
                if (!success || durationNanos >= 250_000_000L) {
                    DesktopPlaybackDiagnostics.report {
                        DesktopTrackLog.log(
                            "[ARTWORK_UI] result=${if (success) "success" else "error"} " +
                                "durationMs=${durationNanos / 1_000_000} attempt=$attempt " +
                                "source=${dataSource ?: "unknown"}",
                        )
                    }
                }
            }
        }
    }
    LaunchedEffect(
        DesktopWindowsNativeCaption.attachedRevision,
        integratedCaptionActive,
        oldTopPlayerEnabled,
        density,
        systemDensity,
    ) {
        if (DesktopPlatform.isWindows) {
            val heightPx = when {
                !integratedCaptionActive -> 0
                oldTopPlayerEnabled -> with(density) { DesktopWindowsCaptionMetrics.TOP_PLAYER_HEIGHT.roundToPx() }
                else -> with(systemDensity) { DesktopWindowsCaptionMetrics.INTEGRATED_TITLE_BAR_HEIGHT.roundToPx() }
            }
            DesktopWindowsNativeCaption.setTitleBarHeight(heightPx)
        }
    }
    hitTestRegistry.overlayBlocked = menuPortal.entry.value != null
    val hasIntegratedTitleBarSpacer = !oldTopPlayerEnabled && integratedCaptionActive && !fullBleedTop
    CompositionLocalProvider(
        LocalDesktopArtworkLoadObserver provides artworkLoadObserver,
        LocalDesktopHaze provides haze,
        LocalDesktopMenuPortal provides menuPortal,
        LocalDesktopTitleBarHitTestRegistry provides hitTestRegistry,
        LocalDesktopIntegratedTitleBar provides hasIntegratedTitleBarSpacer,
        LocalDesktopGlobalScrollbarRegistry provides globalScrollbarRegistry,
    ) {
        Box(modifier.fillMaxSize().background(containerColor).desktopMenuPointer(menuPortal)) {
            // Preserve blur for the floating player; the sidebar itself remains opaque.
            Box(Modifier.fillMaxSize().hazeSource(haze)) { backdrop(false) }
            // Capture the visible page and expanded player, excluding the menu itself.
            Column(Modifier.fillMaxSize().hazeSource(menuHaze)) {
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val narrow = DesktopSidebarWidthPolicy.shouldUseRail(maxWidth.value)
                        val inlineCollapsed = DesktopSidebarWidthPolicy.isInlineCollapsed(
                            maxWidth.value, sidebarCollapsed,
                        )
                        val drawerVisible = DesktopSidebarWidthPolicy.isDrawerVisible(
                            maxWidth.value, sidebarDrawerOpen,
                        )
                        // Resizing back to desktop width must not reopen a stale drawer later.
                        LaunchedEffect(narrow) {
                            if (!narrow) onSidebarDrawerOpenChange(false)
                        }

                        Row(Modifier.fillMaxSize()) {
                            sidebar(
                                inlineCollapsed,
                                {
                                    if (narrow) onSidebarDrawerOpenChange(true)
                                    else onSidebarCollapsedChange(!sidebarCollapsed)
                                },
                                { onSidebarDrawerOpenChange(false) },
                            )
                            Column(Modifier.weight(1f).fillMaxHeight()) {
                                // Only the legacy top player uses compact chrome at narrow widths.
                                topBar(narrow)
                                if (!oldTopPlayerEnabled && integratedCaptionActive && !fullBleedTop) {
                                    Spacer(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(integratedTitleBarSpacerHeight),
                                    )
                                }
                                // Geometry and material are independent: every page reserves the
                                // measured panel width, while Home can still keep its frosted material.
                                DesktopPageWithSidePanel(
                                    overlayPanel = false,
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    panel = trailing,
                                ) {
                                    Box(Modifier.fillMaxSize()) {
                                        var floatingPlayerDockHeightPx by remember { mutableStateOf(0) }
                                        val density = LocalDensity.current
                                        val floatingPlayerHeight = if (hasFloatingPlayer) {
                                            val measured = with(density) { floatingPlayerDockHeightPx.toDp() }
                                            // Match the default dock height (8.dp top + 58.dp pill + 20.dp bottom)
                                            // on the initial frame before onSizeChanged reports to avoid any jump.
                                            if (measured > 0.dp) measured else 86.dp
                                        } else {
                                            0.dp
                                        }
                                        CompositionLocalProvider(
                                            LocalDesktopFloatingPlayerHeight provides floatingPlayerHeight,
                                        ) {
                                            Box(Modifier.fillMaxSize().hazeSource(haze)) {
                                                content(
                                                    PaddingValues(
                                                        start = 0.dp,
                                                        end = 0.dp,
                                                        bottom = when {
                                                            oldTopPlayerEnabled -> 16.dp
                                                            narrow && hasFloatingPlayer -> 132.dp
                                                            narrow -> 24.dp
                                                            else -> 132.dp
                                                        },
                                                    ),
                                                )
                                            }
                                        }
                                        // The page column already excludes the trailing panel's measured
                                        // animated width, so the floating player stays inside the reflowed viewport.
                                        val shelfEndInset = LocalDesktopShelfEndInset.current
                                        val playerEndPadding = with(density) { shelfEndInset().coerceAtLeast(0).toDp() }
                                        Box(
                                            Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .padding(end = playerEndPadding)
                                                .onSizeChanged { floatingPlayerDockHeightPx = it.height },
                                            contentAlignment = Alignment.BottomCenter,
                                        ) { bottomBar(false) }
                                    }
                                }
                            }
                        }

                        // A temporary Task-Manager-style drawer: no reflow of the content below.
                        androidx.compose.animation.AnimatedVisibility(
                            visible = drawerVisible,
                            enter = fadeIn(animationSpec = tween(150)),
                            exit = fadeOut(animationSpec = tween(120)),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.26f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) { onSidebarDrawerOpenChange(false) },
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = drawerVisible,
                            modifier = Modifier.align(Alignment.CenterStart),
                            enter = slideInHorizontally(
                                initialOffsetX = { -it / 3 }, animationSpec = tween(180),
                            ),
                            exit = slideOutHorizontally(
                                targetOffsetX = { -it / 3 }, animationSpec = tween(140),
                            ),
                        ) {
                            val drawerShape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
                            Box(
                                Modifier
                                    .width(220.dp)
                                    .fillMaxHeight()
                                    .shadow(elevation = 18.dp, shape = drawerShape)
                                    .clip(drawerShape),
                            ) {
                                sidebar(
                                    false,
                                    { onSidebarDrawerOpenChange(false) },
                                    { onSidebarDrawerOpenChange(false) },
                                )
                            }
                        }
                    }
                    overlay()
                }
            }
            if (integratedCaptionActive && windowActions != null) {
                DesktopWindowsCaptionButtons(
                    isMaximized = placement == androidx.compose.ui.window.WindowPlacement.Maximized,
                    height = DesktopWindowsCaptionMetrics.INTEGRATED_TITLE_BAR_HEIGHT,
                    onMinimize = windowActions.onMinimize,
                    onToggleMaximize = windowActions.onToggleMaximize,
                    onClose = windowActions.onClose,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
            // Menus overlay the entire client area. They must never take space in the Column.
            CompositionLocalProvider(LocalDesktopHaze provides menuHaze) {
                DesktopMenuPortal(menuPortal)
            }
        }
    }
}

/**
 * What [DesktopFrame] paints behind the window.
 *
 * [artworkUrl] is the page's lead artwork when it has one, and the mesh built from it is laid under
 * ink so a page of text stays readable over it.
 */
@Composable
private fun DesktopPageBackdrop(
    artworkUrl: String?,
    ambientArtworkUrl: String? = null,
    transparentBase: Boolean,
) {
    val fallbackColor = if (DesktopTheme.isLight) DesktopTheme.palette.replaySurface else DesktopBackground
    Box(
        Modifier
            .fillMaxSize()
            .then(if (transparentBase) Modifier else Modifier.background(fallbackColor)),
    ) {
        when {
            artworkUrl != null -> {
                DesktopMesh(artworkUrl)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.30f),
                                Color.Black.copy(alpha = 0.72f),
                                Color.Black.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
                )
            }
            !ambientArtworkUrl.isNullOrBlank() -> {
                val palette = rememberDesktopArtworkPalette(ambientArtworkUrl)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.radialGradient(
                            listOf(
                                palette.primary.copy(alpha = if (DesktopTheme.isDark) 0.16f else 0.10f),
                                palette.secondary.copy(alpha = if (DesktopTheme.isDark) 0.08f else 0.055f),
                                Color.Transparent,
                            ),
                        ),
                    ),
                )
            }
        }
    }
}

/** What the mesh is averaged from — coarse by design. */
/** Whether AutoPlay may offer a song this session has already played or suggested. */
internal const val KEY_DONT_REPEAT_SUGGESTIONS = "dont_repeat_suggestions"

internal const val KEY_LIBRARY_SORT = "library_sort"

private const val MESH_SOURCE_PX = 120



/** Enough to scroll through, short of turning the shelf into the history page. */
/** The Library's "On device" cards — the phone's ids for the two folders, so their cards draw alike. */
private const val LOCAL_HISTORY_ID = "local:history"
private const val LOCAL_DOWNLOADS_ID = "local:downloads"
private const val LOCAL_MUSIC_ID = "local:all"
private const val LOCAL_PLAYLIST_PREFIX = "desktop-playlist:"



/**
 * An artist: their picture, the numbers under it, their top songs, and the carousels of what they
 * have released.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopArtistPage(
    state: UiState<ArtistPage>,
    fallbackName: String,
    artistBrowseId: String? = null,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    onRetry: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    /** The ⋮ on a top song, or a right-click on it. */
    onOpenMenu: (Song) -> Unit,
    onShelfItemClick: (ShelfItem, String?) -> Unit,
    onOpenShelfDestination: (HomeShelf) -> Unit,
    /** Null for a guest: a channel subscription is the account's. */
    onToggleSubscription: ((SubscriptionState) -> Unit)?,
    contentPadding: PaddingValues,
) {
    // Use Continued's artist metadata and caching; keep Revived's UI and behaviour.
    val artistName = (state as? UiState.Success)?.data?.name?.takeIf(String::isNotBlank) ?: fallbackName
    // Canonicalize only the metadata lookup. The artist's displayed name stays Revived's.
    val lookupName = canonicalAppleArtistName(artistName)
    val artistKey = lookupName.filter(Char::isLetterOrDigit).lowercase()
    var appleArt by remember(artistKey) {
        mutableStateOf(DesktopAppleArtistArtRepository.cached(lookupName))
    }
    LaunchedEffect(artistKey) {
        appleArt = DesktopAppleArtistArtRepository.artFor(lookupName)
    }
    DesktopPageScaffold(contentPadding) {
        when (state) {
            UiState.Loading -> Box(Modifier.fillMaxSize()) {
                DesktopLoadingPage("Loading $fallbackName…")
            }
            is UiState.Error -> Box(Modifier.fillMaxSize()) {
                DesktopErrorPage(state.message, onRetry)
            }
            is UiState.Success -> {
                val artist = state.data
                val name = artistName

                val palette = rememberDesktopArtworkPalette(if (appleArt?.background != null) null else artist.thumbnailUrl)
                val artistBackground = appleArtistWash(appleArt?.background ?: palette.primary.toArgb())
                val artistForeground = Color.White
                val artistSecondary = Color.White.copy(alpha = 0.72f)
                val artistScheme = MaterialTheme.colorScheme.copy(
                    background = artistBackground,
                    surface = artistBackground,
                    surfaceVariant = artistBackground.copy(alpha = 0.94f),
                    onBackground = artistForeground,
                    onSurface = artistForeground,
                    onSurfaceVariant = artistSecondary,
                    outline = artistForeground.copy(alpha = 0.18f),
                    outlineVariant = artistForeground.copy(alpha = 0.10f),
                )

                val top = artist.songs.take(MAX_ARTIST_SONGS)
                // Restore Revived's original shelves, keeping the Music Videos section.
                val shelves = artist.sections.map { shelf ->
                    if (shelf.title.equals("Videos", ignoreCase = true) ||
                        shelf.title.equals("Music Videos", ignoreCase = true)
                    ) shelf.copy(title = "Music Videos") else shelf
                }
                val latestRelease = shelves
                    .filter {
                        it.title.equals("Albums", ignoreCase = true) ||
                            it.title.equals("Singles", ignoreCase = true) ||
                            it.title.equals("Singles & EPs", ignoreCase = true)
                    }
                    .flatMap { it.items }
                    .maxByOrNull {
                        Regex("""\b(?:19|20)\d{2}\b""").find(it.subtitle)?.value?.toIntOrNull() ?: 0
                    }
                val subscription = artist.subscription
                val toggle = onToggleSubscription
                val toggleSubscription: (() -> Unit)? =
                    if (subscription != null && toggle != null) {
                        { toggle(subscription) }
                    } else {
                        null
                    }
                val artistListState = rememberLazyListState()
                RegisterDesktopGlobalScrollbar(artistListState)
                val collapseProgress by remember(artistListState) {
                    derivedStateOf {
                        if (artistListState.firstVisibleItemIndex > 0) 1f
                        else (artistListState.firstVisibleItemScrollOffset / 340f).coerceIn(0f, 1f)
                    }
                }
                val circular = shouldUseCircularArtistFallback(appleArt)
                val artistBio = appleArt?.bio?.takeIf(String::isNotBlank) ?: artist.description?.takeIf(String::isNotBlank)
                var showingArtistInfo by remember(artistKey) { mutableStateOf(false) }

                MaterialTheme(colorScheme = artistScheme) {
                    CompositionLocalProvider(LocalContentColor provides artistForeground) {
                        val floatingPlayerHeight = LocalDesktopFloatingPlayerHeight.current
                        BoxWithConstraints(Modifier.fillMaxSize().background(artistBackground)) {
                            val viewportHeight = maxHeight
                            LazyColumn(
                                state = artistListState,
                                modifier = Modifier.fillMaxSize().desktopTopScrollFade(artistListState),
                                contentPadding = pagePadding(bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                item(key = "artist-header") {
                                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                                        val heroHeight = if (circular) {
                                            if (maxWidth < 650.dp) 392.dp else 446.dp
                                        } else {
                                            (maxWidth / 1.72f).coerceIn(580.dp, 820.dp)
                                        }
                                        val controlsBottomLift = computeArtistHeroControlsLiftDp(
                                            heroHeightDp = heroHeight.value,
                                            viewportHeightDp = viewportHeight.value,
                                            floatingPlayerHeightDp = floatingPlayerHeight.value,
                                            circular = circular,
                                        ).dp
                                        DesktopArtistBanner(
                                            fallbackUrl = artist.thumbnailUrl,
                                            name = name,
                                            browseId = artistBrowseId,
                                            appleArt = appleArt,
                                            background = artistBackground,
                                            heroHeight = heroHeight,
                                            headerWidth = maxWidth,
                                            circular = circular,
                                            collapseProgress = collapseProgress,
                                            controlsBottomLift = controlsBottomLift,
                                            onPlay = { if (top.isNotEmpty()) onPlaySongs(top, 0) },
                                            onShuffle = { if (top.isNotEmpty()) onShuffle(top) },
                                            onToggleSubscription = toggleSubscription,
                                            subscribed = subscription?.subscribed == true,
                                            onShowInfo = artistBio?.let { { showingArtistInfo = true } },
                                        )
                                    }
                                }
    
                                // Continued's Latest Release / three-row Top Songs layout,
                                // using Revived's own card styling, scrolling, and menus.
                                if (top.isNotEmpty() || latestRelease != null) {
                                    item(key = "artist-highlights") {
                                        DesktopArtistHighlights(
                                            latest = latestRelease,
                                            songs = top,
                                            currentSong = currentSong,
                                            isPlaying = isPlaying,
                                            onReleaseClick = { release ->
                                                onShelfItemClick(release, "Latest Release")
                                            },
                                            onPlaySong = { index -> onPlaySongs(top, index) },
                                            onOpenMenu = onOpenMenu,
                                            onOpenTopSongs = artist.moreSongsBrowseId?.let { browseId ->
                                                {
                                                    onOpenShelfDestination(
                                                        HomeShelf(title = "Top Songs", items = emptyList(), moreBrowseId = browseId),
                                                    )
                                                }
                                            },
                                        )
                                    }
                                }

                                shelves.forEach { shelf ->
                                    item(key = "artist-shelf-${shelf.title}") {
                                        Box(Modifier.padding(top = 18.dp)) {
                                            DesktopShelf(
                                                shelf,
                                                onItemClick = onShelfItemClick,
                                                onOpenMore = onOpenShelfDestination,
                                            )
                                        }
                                    }
                                }
    
                                artist.description?.takeIf(String::isNotBlank)?.let { blurb ->
                                    item(key = "artist-about") {
                                        Column(Modifier.padding(top = 22.dp)) {
                                            SectionTitle("About artist")
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                blurb,
                                                color = artistSecondary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(horizontal = DesktopPageGutter),
                                            )
                                        }
                                    }
                                }
    
                                if (artist.subscriberCountText != null || artist.monthlyListenerCount != null) {
                                    item(key = "artist-stats") {
                                        Row(
                                            Modifier.fillMaxWidth().padding(
                                                horizontal = DesktopPageGutter,
                                                vertical = 12.dp,
                                            ),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            artist.subscriberCountText?.let {
                                                DesktopStatChip(
                                                    DesktopIcons.Settings.Account,
                                                    "${it.substringBefore(' ')} subscribers",
                                                )
                                            }
                                            artist.monthlyListenerCount?.let {
                                                DesktopStatChip(
                                                    DesktopIcons.Audio.GraphicEq,
                                                    "${it.substringBefore(' ')} monthly listeners",
                                                )
                                            }
                                        }
                                    }
                                }
    
                                if (top.isEmpty() && shelves.isEmpty()) {
                                    item(key = "artist-empty") {
                                        DesktopEmptyPage(
                                            DesktopIcons.Settings.Account,
                                            "Nothing to show for $name",
                                            "YouTube Music has no songs or releases on this page.",
                                        )
                                    }
                                }
                            }
                            if (showingArtistInfo && artistBio != null) {
                                DesktopDialogFrame(
                                    onDismiss = { showingArtistInfo = false },
                                    maxWidth = 520.dp,
                                    dismissOnEscape = true,
                                ) {
                                    DesktopDialogHeading(name, "About")
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 360.dp)
                                            .verticalScroll(rememberScrollState())
                                            .padding(horizontal = 24.dp, vertical = 12.dp),
                                    ) {
                                        Text(
                                            artistBio,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium,
                                            lineHeight = 21.sp,
                                        )
                                    }
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        TextButton(onClick = { showingArtistInfo = false }) {
                                            Text(DesktopStrings["close", "Close"])
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun shouldUseCircularArtistFallback(art: DesktopAppleArtistArt?): Boolean =
    art?.wideVideoUrl == null && art?.squareVideoUrl == null && art?.hasWideArtwork != true

internal fun computeArtistStillBackdropAlpha(collapseProgress: Float): Float =
    0.82f * (1f - collapseProgress.coerceIn(0f, 1f) * 0.55f)

internal fun shouldUseLetterboxFeatherMotion(
    art: DesktopAppleArtistArt?,
    videoAspect: Float?,
): Boolean =
    (art?.wideVideoUrl == null && art?.squareVideoUrl != null) ||
        (videoAspect != null && videoAspect >= 2.35f)

internal const val ARTIST_HERO_DEFAULT_BOTTOM_PADDING_DP = 24f
internal const val ARTIST_HERO_FLOATING_PLAYER_GAP_DP = 16f

/**
 * Computes extra upward lift (in dp) for the artist hero's bottom-center identity & action row
 * (Subscribe / Play / Shuffle) when it would otherwise overlap or fall behind the floating player.
 */
internal fun computeArtistHeroControlsLiftDp(
    heroHeightDp: Float,
    viewportHeightDp: Float,
    floatingPlayerHeightDp: Float,
    circular: Boolean,
    defaultBottomPaddingDp: Float = ARTIST_HERO_DEFAULT_BOTTOM_PADDING_DP,
    clearanceGapDp: Float = ARTIST_HERO_FLOATING_PLAYER_GAP_DP,
): Float {
    if (floatingPlayerHeightDp <= 0f || viewportHeightDp <= 0f || heroHeightDp <= 0f) return 0f
    val controlsBottomY = heroHeightDp - defaultBottomPaddingDp
    val safeBottomY = viewportHeightDp - (floatingPlayerHeightDp + clearanceGapDp)
    val overlap = controlsBottomY - safeBottomY
    if (overlap <= 0f) return 0f
    val minTopReserveDp = if (circular) 340f else 240f
    val maxLift = (heroHeightDp - defaultBottomPaddingDp - minTopReserveDp).coerceAtLeast(0f)
    return overlap.coerceAtMost(maxLift)
}

/**
 * Apple Music-style artist hero: full-screen motion when the artist has a looping clip
 * (with feathered letterbox/inset framing for ultra-wide or square-only clips), or a
 * centered circular portrait over an adaptive dark wash when no motion clip exists.
 */
@Composable
private fun DesktopArtistBanner(
    fallbackUrl: String?,
    name: String,
    browseId: String?,
    appleArt: DesktopAppleArtistArt?,
    background: Color,
    heroHeight: Dp,
    headerWidth: Dp,
    circular: Boolean,
    collapseProgress: Float,
    controlsBottomLift: Dp = 0.dp,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleSubscription: (() -> Unit)?,
    subscribed: Boolean,
    onShowInfo: (() -> Unit)?,
) {
    val reducedBlur by DesktopAppearanceSettings.reduceDynamicBlur.collectAsState()
    val compact = headerWidth < 650.dp
    val motionUrl = appleArt?.wideVideoUrl ?: appleArt?.squareVideoUrl
    var videoSize by remember(motionUrl) { mutableStateOf<Size?>(null) }
    val videoAspect = videoSize?.let { if (it.height > 0f) it.width / it.height else null }
    val letterboxFeather = !circular && shouldUseLetterboxFeatherMotion(appleArt, videoAspect)
    val shareUrl = appleArt?.pageUrl
        ?: browseId?.takeIf(String::isNotBlank)?.let { "https://music.youtube.com/channel/$it" }
    var menuExpanded by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxWidth().height(heroHeight).background(background).clipToBounds()) {
        if (circular) {
            val backdropUrl = appleArt?.heroUrl ?: fallbackUrl
            DesktopArtwork(
                backdropUrl,
                Modifier
                    .matchParentSize()
                    .blur(if (reducedBlur) 0.dp else 18.dp)
                    .graphicsLayer { alpha = computeArtistStillBackdropAlpha(collapseProgress) },
                px = HEADER_ART_PX,
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to background.copy(alpha = 0.18f),
                        0.42f to background.copy(alpha = 0.40f),
                        0.68f to background.copy(alpha = 0.70f),
                        0.86f to background.copy(alpha = 0.92f),
                        1f to background,
                    ),
                ),
            )
        } else {
            val heroHaze = remember { HazeState() }
            val stillGround = if (letterboxFeather && videoAspect != null && videoAspect >= 2.35f) {
                Color.Black
            } else {
                background
            }
            Box(Modifier.matchParentSize().hazeSource(heroHaze)) {
                Box(Modifier.matchParentSize().background(stillGround))
                if (!letterboxFeather || (appleArt?.wideVideoUrl == null && appleArt?.squareVideoUrl != null)) {
                    DesktopAppleArtistHero(
                        fallbackUrl = fallbackUrl,
                        appleUrl = appleArt?.heroUrl,
                        fallbackPx = HEADER_ART_PX,
                        modifier = Modifier
                            .matchParentSize()
                            .then(if (letterboxFeather) Modifier.blur(if (reducedBlur) 0.dp else 44.dp).graphicsLayer { alpha = 0.36f } else Modifier),
                    )
                }

                motionUrl?.let { url ->
                    if (letterboxFeather) {
                        val isSquareOnly = appleArt?.wideVideoUrl == null && appleArt?.squareVideoUrl != null
                        val insetModifier = if (isSquareOnly) {
                            Modifier
                                .align(Alignment.Center)
                                .fillMaxHeight(0.86f)
                                .aspectRatio(1f)
                        } else {
                            Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .padding(horizontal = if (compact) 20.dp else 56.dp, vertical = 28.dp)
                                .fillMaxHeight()
                        }
                        DesktopContinuedArtistMotionView(
                            url = url,
                            modifier = insetModifier
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        Brush.horizontalGradient(
                                            0f to Color.Transparent,
                                            0.08f to Color.White,
                                            0.92f to Color.White,
                                            1f to Color.Transparent,
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                    drawRect(
                                        Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.10f to Color.White,
                                            0.86f to Color.White,
                                            1f to Color.Transparent,
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                },
                            fallbackUrl = appleArt?.squareVideoUrl?.takeIf { it != url },
                            maxEdge = 1440,
                            contentScale = ContentScale.Fit,
                            publishBackdrop = false,
                            onVideoSize = { videoSize = it },
                        )
                    } else {
                        DesktopContinuedArtistMotionView(
                            url = url,
                            modifier = Modifier.matchParentSize(),
                            fallbackUrl = appleArt?.squareVideoUrl?.takeIf { it != url },
                            maxEdge = 1440,
                            contentScale = ContentScale.Crop,
                            publishBackdrop = false,
                            onVideoSize = { videoSize = it },
                        )
                    }
                }
            }

            // Live Apple-style bottom blur over the playing video frames (only behind the lower
            // ~30% where the logo & controls sit, keeping the upper motion crisp and wide).
            if (!reducedBlur && !letterboxFeather) {
                Box(
                    Modifier
                        .matchParentSize()
                        .hazeEffect(state = heroHaze) {
                            blurEnabled = true
                            backgroundColor = background
                            blurRadius = 32.dp
                            tints = listOf(HazeTint(background.copy(alpha = 0.22f)))
                            mask = Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.68f to Color.Transparent,
                                0.86f to Color.White.copy(alpha = 0.72f),
                                1f to Color.White,
                            )
                        },
                )
            }
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.66f to Color.Transparent,
                        0.78f to background.copy(alpha = 0.30f),
                        0.90f to background.copy(alpha = 0.76f),
                        1f to background,
                    ),
                ),
            )
            // Subtle top chrome scrim for legibility of window controls & hero actions.
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.16f),
                        0.28f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
                ),
            )
        }

        // Scroll cross-fade: scrolling down smoothly washes the motion backdrop into the solid ground.
        if (collapseProgress > 0.005f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = (collapseProgress * 0.78f).coerceIn(0f, 0.78f) }
                    .background(background),
            )
        }

        // Top-right floating Share & More controls (Apple Music parity), offset below Windows caption buttons.
        val integratedTopOffset = if (LocalDesktopWindowActions.current != null && DesktopPlatform.isWindows) {
            DesktopWindowsCaptionMetrics.INTEGRATED_TITLE_BAR_HEIGHT + 10.dp
        } else {
            14.dp
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = integratedTopOffset, end = 16.dp)
                .graphicsLayer { alpha = (1f - collapseProgress * 0.45f).coerceIn(0.4f, 1f) },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (shareUrl != null) {
                DesktopArtistHeroAction(
                    icon = DesktopIcons.Actions.Share,
                    contentDescription = "Share $name",
                    size = 32.dp,
                    iconSize = 16.dp,
                    onClick = {
                        DesktopExternalLinks.copy(shareUrl)
                        DesktopTrackLog.log("copied a link to '$name'")
                    },
                )
            }
            Box {
                DesktopArtistHeroAction(
                    contentDescription = "More options for $name",
                    size = 32.dp,
                    onClick = { menuExpanded = true },
                ) {
                    Image(
                        painter = painterResource(Res.drawable.artist_hero_more),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Color.White),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(16.dp),
                    )
                }
                DesktopDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DesktopDropdownMenuItem(
                        text = { Text(DesktopStrings["play", "Play"]) },
                        onClick = { menuExpanded = false; onPlay() },
                    )
                    DesktopDropdownMenuItem(
                        text = { Text(DesktopStrings["shuffle", "Shuffle"]) },
                        onClick = { menuExpanded = false; onShuffle() },
                    )
                    if (onToggleSubscription != null) {
                        DesktopDropdownMenuItem(
                            text = { Text(if (subscribed) "Unsubscribe" else "Subscribe") },
                            onClick = { menuExpanded = false; onToggleSubscription() },
                        )
                    }
                    if (shareUrl != null) {
                        DesktopDropdownMenuItem(
                            text = { Text("Copy artist link") },
                            onClick = {
                                menuExpanded = false
                                DesktopExternalLinks.copy(shareUrl)
                                DesktopTrackLog.log("copied a link to '$name'")
                            },
                        )
                    }
                    if (onShowInfo != null) {
                        DesktopDropdownMenuItem(
                            text = { Text("Artist info") },
                            onClick = { menuExpanded = false; onShowInfo() },
                        )
                    }
                }
            }
        }

        // Bottom-center identity (circular avatar if no motion, wordmark/title, and action buttons)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = controlsBottomLift)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = if (circular) 0f else 0.22f),
                        1f to Color.Transparent,
                    ),
                )
                .padding(horizontal = DesktopPageGutter, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (circular) {
                    val portraitUrl = appleArt?.portraitUrl ?: appleArt?.heroUrl ?: fallbackUrl
                    DesktopArtwork(
                        portraitUrl,
                        modifier = Modifier
                            .size(if (compact) 156.dp else 184.dp)
                            .clip(CircleShape)
                            .border(0.67.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                        px = 400,
                    )
                }

                val maxLogoW = minOf(headerWidth.value * 0.36f, if (circular) 244f else 260f)
                val maxLogoH = if (circular) 76f else minOf(heroHeight.value * 0.19f, 100f)
                DesktopAppleArtistLogo(
                    url = appleArt?.logoUrl,
                    contentDescription = name,
                    artistName = name,
                    maxBoxWidthDp = maxLogoW,
                    maxBoxHeightDp = maxLogoH,
                    fallback = {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = if (circular) 34.sp else 40.sp,
                                lineHeight = if (circular) 40.sp else 46.sp,
                                fontWeight = FontWeight.Bold,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.34f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 16f,
                                ),
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onToggleSubscription != null) {
                        DesktopArtistHeroAction(
                            contentDescription = if (subscribed) "Unsubscribe" else "Subscribe",
                            onClick = onToggleSubscription,
                        ) {
                            Image(
                                painter = painterResource(
                                    if (subscribed) Res.drawable.artist_hero_star_filled
                                    else Res.drawable.artist_hero_star_outline,
                                ),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(Color.White),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    val playButtonColor = appleArt?.keyColor
                        ?.let { Color(it) }
                        ?.takeIf { it.luminance() >= 0.45f }
                        ?: Color.White
                    val playTriangleTint = lerp(Color(0xFF141416), background, 0.50f)
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(playButtonColor)
                            .semantics { contentDescription = "Play $name" }
                            .clickable(onClick = onPlay),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(Res.drawable.artist_hero_play),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(playTriangleTint),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(start = 3.dp).size(22.dp),
                        )
                    }

                    DesktopArtistHeroAction(
                        icon = BitChordIcons.Shuffle,
                        contentDescription = "Shuffle",
                        onClick = onShuffle,
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopArtistHeroAction(
    icon: ImageVector,
    contentDescription: String,
    size: Dp = 40.dp,
    iconSize: Dp = 19.dp,
    onClick: () -> Unit,
) {
    DesktopArtistHeroAction(
        contentDescription = contentDescription,
        size = size,
        onClick = onClick,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun DesktopArtistHeroAction(
    contentDescription: String,
    size: Dp = 40.dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    // Keep the shape explicit at every layer with subtle frosted glass border parity.
    Box(
        Modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.26f), CircleShape)
            .border(0.75.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .desktopHoverWash()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Continued's Latest Release + Top Songs placement, rendered with Revived styles. */
@Composable
private fun DesktopArtistHighlights(
    latest: ShelfItem?,
    songs: List<Song>,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    onReleaseClick: (ShelfItem) -> Unit,
    onPlaySong: (Int) -> Unit,
    onOpenMenu: (Song) -> Unit,
    onOpenTopSongs: (() -> Unit)? = null,
) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(
            start = DesktopPageGutter,
            end = DesktopPageGutter,
            top = 24.dp,
            bottom = 6.dp,
        ),
    ) {
        val sideBySide = desktopArtistHighlightsSideBySide(
            maxWidthDp = maxWidth.value,
            hasLatestRelease = latest != null,
            hasTopSongs = songs.isNotEmpty(),
        )
        if (sideBySide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                latest?.let { release ->
                    DesktopArtistLatestRelease(
                        release = release,
                        onClick = { onReleaseClick(release) },
                        modifier = Modifier.width(320.dp),
                    )
                }
                DesktopArtistTopSongs(
                    songs = songs,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    onPlaySong = onPlaySong,
                    onOpenMenu = onOpenMenu,
                    onOpenTopSongs = onOpenTopSongs,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                latest?.let { release ->
                    DesktopArtistLatestRelease(
                        release = release,
                        onClick = { onReleaseClick(release) },
                        modifier = Modifier.width(320.dp),
                    )
                }
                if (songs.isNotEmpty()) {
                    DesktopArtistTopSongs(
                        songs = songs,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        onPlaySong = onPlaySong,
                        onOpenMenu = onOpenMenu,
                        onOpenTopSongs = onOpenTopSongs,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopArtistLatestRelease(
    release: ShelfItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hoverInteraction = remember { MutableInteractionSource() }
    val hovered by hoverInteraction.collectIsHoveredAsState()
    val coverHoverInteraction = remember { MutableInteractionSource() }
    val coverHovered by coverHoverInteraction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(8.dp)
    Column(modifier) {
        SectionTitle("Latest Release", gutter = 0.dp)
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .hoverable(hoverInteraction)
                .desktopNoHoverClickable(hoverShape = shape, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(160.dp)
                    .hoverable(coverHoverInteraction)
                    .desktopCoverHover(coverHovered, shape),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(DesktopGlass)
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), shape),
                ) {
                    DesktopArtwork(
                        release.thumbnailUrl,
                        Modifier.fillMaxSize(),
                        px = 320,
                        hoverMode = ArtworkHoverMode.DARKEN_ONLY,
                        hovered = hovered,
                    )
                }
            }
            Column(Modifier.weight(1f).padding(start = 16.dp, end = 12.dp)) {
                Regex("""\b(?:19|20)\d{2}\b""").find(release.subtitle)?.value?.let { year ->
                    Text(
                        year,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    release.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    release.subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Home-style multi-column track grid with dividers and live playing indicators. */
@Composable
private fun DesktopArtistTopSongs(
    songs: List<Song>,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    onPlaySong: (Int) -> Unit,
    onOpenMenu: (Song) -> Unit,
    onOpenTopSongs: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (songs.isEmpty()) return
    Column(modifier) {
        SectionTitle(
            "Top Songs",
            gutter = 0.dp,
            trailing = if (onOpenTopSongs != null) {
                { TextButton(onClick = { onOpenTopSongs() }) { Text("View all") } }
            } else null,
            onClick = onOpenTopSongs,
        )
        Spacer(Modifier.height(12.dp))
        BoxWithConstraints {
            val columnSpacing = DESKTOP_SHELF_SPACING
            val columnWidth = ((maxWidth - columnSpacing * 2) / 3).coerceAtLeast(210.dp)
            ShelfRow(
                contentPadding = PaddingValues(0.dp),
                horizontalArrangement = Arrangement.spacedBy(columnSpacing),
            ) {
                items(songs.withIndex().chunked(ARTIST_SONGS_PER_COLUMN)) { column ->
                    Column(Modifier.width(columnWidth)) {
                        column.forEachIndexed { rowIdx, (index, song) ->
                            val isCurrent = currentSong?.videoId == song.videoId
                            CompactTrackRow(
                                title = song.title,
                                subtitle = listOfNotNull(
                                    song.albumName?.takeIf(String::isNotBlank) ?: song.artist.takeIf(String::isNotBlank),
                                    song.viewCountText,
                                ).joinToString(" · "),
                                thumbnailUrl = song.thumbnailUrl,
                                onClick = { onPlaySong(index) },
                                onLongPress = { onOpenMenu(song) },
                                song = song,
                                selectionCandidates = songs,
                                isCurrent = isCurrent,
                                isPlaying = isCurrent && isPlaying,
                                showDivider = rowIdx < column.lastIndex,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopStatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
            .border(0.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** The artist page that is open, and the name to bill it under until it loads. */
/** The page an artist's tracks were started from. */
private fun artistSource(target: DesktopArtistTarget) =
    DesktopQueueSource(target.name, PlaybackSourceType.BROWSE, target.browseId)

/** The album or playlist a queue was started from. */
private fun collectionSource(collection: DesktopCollection) =
    DesktopQueueSource(collection.title, PlaybackSourceType.BROWSE, collection.browseId)

/** Where a queue was started from, for the player's "Playing from" caption. */
internal data class DesktopQueueSource(
    val title: String,
    val type: PlaybackSourceType,
    val id: String? = null,
)

/**
 * Where this row says it was played from, as the shared queue rules take it — the phone's
 * `play()` makes the same one from the first row of what it was handed.
 */
private fun Song.queueSource(): QueueSource = QueueSource(
    title = playbackSource ?: albumName ?: "Queue",
    type = playbackSourceType ?: PlaybackSourceType.QUEUE,
    id = playbackSourceId,
)

/** Stamps [source] onto a row, leaving one that already names its origin alone. */
private fun Song.withSource(source: DesktopQueueSource?): Song =
    if (source == null) this else copy(
        playbackSource = source.title,
        playbackSourceType = source.type,
        playbackSourceId = source.id,
    )

private data class DesktopArtistTarget(val browseId: String, val name: String)
private data class DesktopPendingPlaylistAdd(
    val accountPlaylist: UserPlaylist? = null,
    val localPlaylistId: String? = null,
    val playlistTitle: String,
    val selectedSongs: List<Song>,
    val alreadyPresentVideoIds: Set<String>,
    val beforeEntries: List<Song>? = null,
)
private data class DesktopPendingPlaylistLookupFailure(
    val accountPlaylist: UserPlaylist,
    val selectedSongs: List<Song>,
    val reason: String,
)
private data class DesktopBrowseTarget(
    val browseId: String,
    val title: String,
    val params: String?,
    val profileAvatarUrl: String? = null,
    val isProfile: Boolean = false,
)

/** One place the window has been: which page, and whatever was open on it. */
private data class DesktopNavEntry(
    val destination: DesktopDestination,
    val artist: DesktopArtistTarget?,
    val collection: DesktopCollection?,
    val browse: DesktopBrowseTarget?,
    val folderId: String?,
    val mood: MoodGenre?,
    val showAll: HomeShelf?,
    val replay: Boolean,
    val settings: DesktopSettingsPage?,
) {
    /** What makes two entries the same place: an album that paged in more tracks has not moved. */
    val key: List<Any?>
        get() = listOf(destination, artist?.browseId, collection?.browseId, browse?.browseId, browse?.params, folderId, mood?.browseId, mood?.params, showAll?.title, replay, settings)
}

/** Deep enough for any way back anyone takes; the oldest fall off. */
private const val NAV_HISTORY_LIMIT = 50

@Composable
private fun DesktopHistoryPage(
    history: List<Song>,
    onSongClick: (Song) -> Unit,
    onDownload: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    downloadedIds: Set<String>,
    downloadInProgress: Set<String>,
    contentPadding: PaddingValues,
    menu: (@Composable (Song) -> Unit)? = null,
    onContextMenu: ((Song) -> Unit)? = null,
) {
    val historyListState = rememberLazyListState()
    RegisterDesktopGlobalScrollbar(historyListState)
    DesktopPageScaffold(contentPadding) {
        LazyColumn(
            state = historyListState,
            modifier = Modifier.fillMaxSize().desktopTopScrollFade(historyListState),
            contentPadding = pagePadding(start = DesktopPageGutter, end = DesktopPageGutter, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "history-heading") {
                Text(
                    "History",
                    style = MaterialTheme.typography.headlineLarge,
                    color = DesktopForeground,
                    modifier = Modifier.padding(top = 0.dp, bottom = 12.dp),
                )
            }
            if (history.isEmpty()) item { DesktopEmptyPage(BitChordIcons.Clock, "Nothing played yet", "Songs you play will show up here.") }
            else items(history, key = Song::videoId) {
                DesktopSongRow(
                    song = it,
                    liked = false,
                    onClick = onSongClick,
                    onToggleLike = null,
                    onDownload = onDownload,
                    onAddToPlaylist = onAddToPlaylist,
                    downloaded = it.videoId in downloadedIds,
                    downloadInProgress = it.videoId in downloadInProgress,
                    menu = menu,
                    selectionCandidates = history,
                    onContextMenu = onContextMenu,
                )
            }
        }
    }
}

@Composable
internal fun DesktopDownloadsPage(
    persistence: DesktopPersistence,
    downloads: List<Song>,
    playlistRecords: List<DesktopPlaylistDownload>,
    downloadedIds: Set<String>,
    downloadInProgress: Set<String>,
    playlistStaleIds: Set<String>,
    onSongClick: (Song) -> Unit,
    onOpenPlaylist: (DesktopPlaylistDownload) -> Unit,
    onUpdatePlaylist: (DesktopPlaylistDownload) -> Unit,
    onRemovePlaylist: (DesktopPlaylistDownload) -> Unit,
    contentPadding: PaddingValues,
    menu: (@Composable (Song) -> Unit)? = null,
    onContextMenu: ((Song) -> Unit)? = null,
) {
    DesktopLocalMusicPage(
        persistence = persistence,
        songs = downloads,
        onSongClick = onSongClick,
        contentPadding = contentPadding,
        menu = menu,
        onContextMenu = onContextMenu,
        title = DesktopStrings["downloads", "Downloads"],
        subtitle = DesktopStrings["d_available_offline", "Available offline"],
        emptyIcon = BitChordIcons.Download,
        emptyTitle = DesktopStrings["d_no_downloads", "No downloads"],
        emptyDescription = DesktopStrings["d_downloaded_songs_will_appear_here", "Downloaded songs will appear here."],
        persistenceKey = "downloaded",
        playlistsTab = { view ->
            DesktopPlaylistDownloadsContent(
                records = playlistRecords,
                view = view,
                downloadedIds = downloadedIds,
                downloadInProgress = downloadInProgress,
                staleIds = playlistStaleIds,
                onOpen = onOpenPlaylist,
                onUpdate = onUpdatePlaylist,
                onRemove = onRemovePlaylist,
            )
        },
        songsEmptyTitle = "No downloaded songs",
        songsEmptyDescription = "Downloaded songs will appear here.",
    )
}

/** Downloaded collections can be browsed as covers or as full-width rows. */
@Composable
private fun DesktopPlaylistDownloadsContent(
    records: List<DesktopPlaylistDownload>,
    view: DesktopLibraryView,
    downloadedIds: Set<String>,
    downloadInProgress: Set<String>,
    staleIds: Set<String>,
    onOpen: (DesktopPlaylistDownload) -> Unit,
    onUpdate: (DesktopPlaylistDownload) -> Unit,
    onRemove: (DesktopPlaylistDownload) -> Unit,
) {
    if (records.isEmpty()) {
        DesktopEmptyPage(
            BitChordIcons.Download,
            "No playlist downloads",
            "Download a playlist or album from its menu, and it will stand here.",
        )
        return
    }
    val showGrid = view == DesktopLibraryView.GRID
    val gridState = rememberLazyGridState()
    RegisterDesktopGlobalScrollbar(gridState)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (showGrid) desktopShelfCardCount(maxWidth + DesktopPageGutter * 2) else 1
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            modifier = Modifier.fillMaxSize().desktopTopScrollFade(gridState),
            contentPadding = pagePadding(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(DESKTOP_SHELF_SPACING),
            verticalArrangement = Arrangement.spacedBy(if (showGrid) 24.dp else 4.dp),
        ) {
            gridItems(records, key = DesktopPlaylistDownload::id) { record ->
                val progress = offlineProgress(record.songs, downloadedIds, downloadInProgress)
                val stale = record.id in staleIds
                val open = { onOpen(record) }
                val update = { onUpdate(record) }.takeIf { stale }
                val remove = { onRemove(record) }
                if (showGrid) {
                    DesktopPlaylistDownloadTile(record, progress, stale, open, update, remove)
                } else {
                    DesktopPlaylistDownloadRow(record, progress, stale, open, update, remove)
                }
            }
        }
    }
}

/** The decode a tile's cover asks for — wide enough that even the widest column keeps its detail. */
private const val TILE_ART_PX = 400

/**
 * A small lift and soft accent shadow for artwork covers. The content is clipped by
 * the caller inside this outer layer, so the shadow can breathe beyond the artwork's
 * rounded edges without changing the surrounding card's hit target.
 */
@Composable
private fun Modifier.desktopCoverHover(
    hovered: Boolean,
    shape: RoundedCornerShape,
): Modifier {
    val lift by animateDpAsState(
        targetValue = if (hovered) (-3).dp else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "desktop-cover-lift",
    )
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.025f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "desktop-cover-scale",
    )
    val elevation by animateDpAsState(
        targetValue = if (hovered) 13.dp else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "desktop-cover-glow-elevation",
    )
    val glow by animateFloatAsState(
        targetValue = if (hovered) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "desktop-cover-glow-alpha",
    )
    return this
        .graphicsLayer {
            translationY = lift.toPx()
            scaleX = scale
            scaleY = scale
        }
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = DesktopAccent.copy(alpha = 0.18f * glow),
            spotColor = DesktopAccent.copy(alpha = 0.28f * glow),
        )
}

/** The tile a downloaded collection stands on — a square cover carrying its state, opened by a click, kept by its menu. */
@Composable
private fun DesktopPlaylistDownloadTile(
    record: DesktopPlaylistDownload,
    progress: DesktopPlaylistDownloadProgress,
    stale: Boolean,
    onOpen: () -> Unit,
    onUpdate: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    val tileHoverInteraction = remember { MutableInteractionSource() }
    val tileHovered by tileHoverInteraction.collectIsHoveredAsState()
    val coverHoverInteraction = remember { MutableInteractionSource() }
    val coverHovered by coverHoverInteraction.collectIsHoveredAsState()
    val coverShape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().hoverable(tileHoverInteraction).desktopNoHoverClickable { onOpen() }) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .hoverable(coverHoverInteraction)
                .desktopCoverHover(coverHovered, coverShape),
        ) {
            Box(Modifier.matchParentSize().clip(coverShape)) {
                DesktopArtwork(
                    record.thumbnailUrl,
                    Modifier.matchParentSize(),
                    px = TILE_ART_PX,
                    hoverMode = ArtworkHoverMode.DARKEN_ONLY,
                    hovered = tileHovered,
                )
                // A short scrim along the foot of the cover — the bar and the badges
                // read against busy artwork because of it.
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.62f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.42f),
                            ),
                        ),
                )
                if (progress.downloading) {
                    LinearProgressIndicator(
                        progress = { progress.fraction },
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp),
                        color = DesktopAccent,
                        trackColor = DesktopForeground.copy(alpha = 0.2f),
                    )
                }
                when {
                    progress.complete -> DesktopPlaylistDownloadTileBadge(
                        DesktopIcons.Actions.Downloaded,
                        "Available offline",
                        DesktopAccent,
                    )
                    stale -> DesktopPlaylistDownloadTileBadge(
                        DesktopIcons.Actions.Refresh,
                        "Update available",
                        DesktopSecondary,
                    )
                }
                DesktopPlaylistDownloadMenuButton(
                    onOpen, onUpdate, onRemove, modifier = Modifier.align(Alignment.TopEnd), visible = tileHovered,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        DesktopPlaylistDownloadLabels(record, progress, stale)
    }
}

@Composable
private fun DesktopPlaylistDownloadRow(
    record: DesktopPlaylistDownload,
    progress: DesktopPlaylistDownloadProgress,
    stale: Boolean,
    onOpen: () -> Unit,
    onUpdate: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth()
            .hoverable(interaction)
            .clip(RoundedCornerShape(10.dp))
            .background(if (DesktopTheme.isDark) DesktopGlass.copy(alpha = 0.38f) else DesktopTheme.palette.cardInsetFill)
            .desktopNoHoverClickable(onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DesktopArtwork(
            record.thumbnailUrl,
            Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)),
            px = ROW_ART_PX,
            hoverMode = ArtworkHoverMode.DARKEN_ONLY,
            hovered = hovered,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            DesktopPlaylistDownloadLabels(record, progress, stale)
            if (progress.downloading) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.padding(top = 5.dp).width(160.dp).height(3.dp),
                    color = DesktopAccent,
                    trackColor = DesktopForeground.copy(alpha = 0.2f),
                )
            }
        }
        DesktopPlaylistDownloadMenuButton(onOpen, onUpdate, onRemove)
    }
}

@Composable
private fun DesktopPlaylistDownloadMenuButton(
    onOpen: () -> Unit,
    onUpdate: (() -> Unit)?,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    if (visible || open) {
        Box(modifier) {
            DesktopMoreButton(onClick = { open = true })
            if (open) {
                DesktopPlaylistDownloadRowMenu(
                    onOpen = onOpen,
                    onUpdate = onUpdate,
                    onRemove = onRemove,
                    onDismiss = { open = false },
                )
            }
        }
    }
}

@Composable
private fun DesktopPlaylistDownloadLabels(
    record: DesktopPlaylistDownload,
    progress: DesktopPlaylistDownloadProgress,
    stale: Boolean,
) {
    Text(
        record.title,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        fontWeight = FontWeight.Medium,
    )
    Text(
        playlistDownloadLine(record, progress, stale),
        color = DesktopSecondary,
        style = MaterialTheme.typography.bodySmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The state chip at a tile's corner — the icon says where the collection stands, the dark disc backs it. */
@Composable
private fun DesktopPlaylistDownloadTileBadge(icon: ImageVector, contentDescription: String, tint: Color) {
    Box(
        Modifier
            .padding(8.dp)
            .size(26.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(16.dp))
    }
}

/** The billing line under the record's title — where it stands, in one clause. */
private fun playlistDownloadLine(
    record: DesktopPlaylistDownload,
    progress: DesktopPlaylistDownloadProgress,
    stale: Boolean,
): String {
    val billing = if (record.playlist) "Playlist" else "Album"
    return when {
        progress.downloading -> "$billing · ${progress.done + progress.active} of ${progress.total} downloading"
        stale -> "$billing · ${record.songs.size} songs · update available"
        progress.complete -> "$billing · ${record.songs.size} songs · available offline"
        progress.done > 0 -> "$billing · ${progress.done} of ${progress.total} downloaded"
        else -> "$billing · ${record.songs.size} songs"
    }
}

/** The tabs a local-music page can carry — the Downloads page inserts Playlists between Songs and Artists. */
internal enum class DownloadsTab(val label: String) {
    SONGS("Songs"),
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
}

/** A local-music page's tab kinds in order — the Downloads page carries a Playlists tab between Songs and Artists. */
internal fun downloadsTabs(withPlaylists: Boolean): List<DownloadsTab> = buildList {
    add(DownloadsTab.SONGS)
    if (withPlaylists) add(DownloadsTab.PLAYLISTS)
    add(DownloadsTab.ARTISTS)
    add(DownloadsTab.ALBUMS)
}

/** A page with a Playlists tab opens on it — the downloaded collections are the page's own headline. */
internal fun downloadsDefaultTabIndex(tabs: List<DownloadsTab>): Int =
    tabs.indexOf(DownloadsTab.PLAYLISTS).takeIf { it >= 0 } ?: 0

@Composable
private fun DesktopLocalMusicPage(
    persistence: DesktopPersistence,
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
    contentPadding: PaddingValues,
    loading: Boolean = false,
    title: String = "Local Music",
    subtitle: String = "Audio files found in Music and Downloads",
    emptyIcon: androidx.compose.ui.graphics.vector.ImageVector = BitChordIcons.MusicNote,
    emptyTitle: String = "No local music",
    emptyDescription: String = "Put audio files in your Music folder and reopen this page.",
    persistenceKey: String = "local",
    menu: (@Composable (Song) -> Unit)? = null,
    onContextMenu: ((Song) -> Unit)? = null,
    /** A Playlists tab between Songs and Artists — the Downloads page's downloaded collections. */
    playlistsTab: (@Composable (DesktopLibraryView) -> Unit)? = null,
    /** Copy for the songs list's own empty state, for a page that has a playlists tab to show instead. */
    songsEmptyTitle: String = "No matching music",
    songsEmptyDescription: String = "Try a different search.",
) {
    // Tab kinds in order — the Downloads page carries a Playlists tab between Songs and Artists,
    // and opens on it: the downloaded collections are the page's own headline.
    val tabs = downloadsTabs(playlistsTab != null)
    var selectedTab by remember(persistenceKey) { mutableStateOf(downloadsDefaultTabIndex(tabs)) }
    var searchQuery by remember(persistenceKey) { mutableStateOf("") }
    var drillDown by remember(persistenceKey) { mutableStateOf<Pair<String, List<Song>>?>(null) }
    // Preserve the square grid introduced for Playlists and the list default for songs.
    val isPlaylistsTab = tabs[selectedTab] == DownloadsTab.PLAYLISTS && drillDown == null
    val viewKey = if (isPlaylistsTab) "${persistenceKey}_playlists_view" else "${persistenceKey}_view"
    val defaultView = if (isPlaylistsTab) DesktopLibraryView.GRID else DesktopLibraryView.LIST
    var view by remember(viewKey) {
        val savedView = persistence.string(viewKey, defaultView.name)
        mutableStateOf(DesktopLibraryView.entries.firstOrNull { it.name == savedView } ?: defaultView)
    }
    var sort by remember(persistenceKey) {
        mutableStateOf(
            runCatching {
                DesktopLibrarySort.valueOf(persistence.string("${persistenceKey}_sort", "TITLE_ASC"))
            }.getOrDefault(DesktopLibrarySort.TITLE_ASC),
        )
    }
    val filteredSongs = remember(songs, sort, searchQuery) {
        songs.sortedForDesktopLibrary(sort).filter { song ->
            searchQuery.isBlank() || song.title.contains(searchQuery, true) || song.artist.contains(searchQuery, true) ||
                song.albumName.orEmpty().contains(searchQuery, true)
        }
    }
    val artists = remember(filteredSongs) {
        filteredSongs.groupBy { it.artist.ifBlank { "On This Computer" } }
            .entries.sortedBy { it.key.lowercase() }
    }
    val albums = remember(filteredSongs) {
        filteredSongs.groupBy { it.albumName?.takeIf(String::isNotBlank) ?: "Unknown Album" }
            .entries.sortedBy { it.key.lowercase() }
    }
    DesktopPageScaffold(contentPadding) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = DesktopPageGutter),
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 0.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = DesktopForeground,
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = selectedTab == index
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent)
                                .selectable(
                                    selected = selected,
                                    role = androidx.compose.ui.semantics.Role.Tab,
                                    onClick = { selectedTab = index },
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .width(172.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
                            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = BitChordIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp),
                        )
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                )
                            }
                            androidx.compose.foundation.text.BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = DesktopForeground),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
                            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                            .clickable {
                                sort = when (sort) {
                                    DesktopLibrarySort.TITLE_ASC -> DesktopLibrarySort.TITLE_DESC
                                    DesktopLibrarySort.TITLE_DESC -> DesktopLibrarySort.DATE_ADDED
                                    DesktopLibrarySort.DATE_ADDED -> DesktopLibrarySort.DATE_MODIFIED
                                    DesktopLibrarySort.DATE_MODIFIED -> DesktopLibrarySort.TITLE_ASC
                                }
                                persistence.saveString("${persistenceKey}_sort", sort.name)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "Sort: ${sort.label()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DesktopForeground,
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
                            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                            .clickable {
                                view = if (view == DesktopLibraryView.LIST) DesktopLibraryView.GRID else DesktopLibraryView.LIST
                                persistence.saveString(viewKey, view.name)
                            }
                            .padding(7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (view == DesktopLibraryView.LIST) BitChordIcons.GridView else BitChordIcons.ListView,
                            contentDescription = "Change view",
                            tint = DesktopForeground,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            if (loading) {
                DesktopLoadingPage("Scanning local music…")
            } else if (songs.isEmpty() && playlistsTab == null) {
                DesktopEmptyPage(emptyIcon, emptyTitle, emptyDescription)
            } else if (drillDown != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { drillDown = null }) { Icon(DesktopIcons.Navigation.ArrowBack, DesktopStrings["back", "Back"]) }
                    Text(drillDown!!.first, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(6.dp))
                DesktopLibrarySongContent(drillDown!!.second, view, onSongClick, menu, onContextMenu = onContextMenu)
            } else when (tabs[selectedTab]) {
                DownloadsTab.SONGS -> DesktopLibrarySongContent(
                    filteredSongs,
                    view,
                    onSongClick,
                    menu,
                    onContextMenu = onContextMenu,
                    emptyTitle = songsEmptyTitle,
                    emptyDescription = songsEmptyDescription,
                )
                DownloadsTab.PLAYLISTS ->
                    playlistsTab?.invoke(view)
                        ?: DesktopEmptyPage(emptyIcon, emptyTitle, emptyDescription)
                DownloadsTab.ARTISTS -> DesktopLibraryGroupingContent(artists, view, onGroupClick = { drillDown = it })
                DownloadsTab.ALBUMS -> DesktopLibraryGroupingContent(albums, view, onGroupClick = { drillDown = it })
            }
        }
    }
}

private fun DesktopLibrarySort.label(): String = when (this) {
    DesktopLibrarySort.TITLE_ASC -> "A–Z"
    DesktopLibrarySort.TITLE_DESC -> "Z–A"
    DesktopLibrarySort.DATE_ADDED -> "Added"
    DesktopLibrarySort.DATE_MODIFIED -> "Modified"
}

@Composable
private fun DesktopLibrarySongContent(
    songs: List<Song>,
    view: DesktopLibraryView,
    onSongClick: (Song) -> Unit,
    menu: (@Composable (Song) -> Unit)? = null,
    onContextMenu: ((Song) -> Unit)? = null,
    emptyTitle: String = "No matching music",
    emptyDescription: String = "Try a different search.",
) {
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val activeScrollState: ScrollableState? = when {
        songs.isEmpty() -> null
        view == DesktopLibraryView.GRID -> gridState
        else -> listState
    }
    RegisterDesktopGlobalScrollbar(activeScrollState)
    if (songs.isEmpty()) {
        DesktopEmptyPage(BitChordIcons.Search, emptyTitle, emptyDescription)
    } else if (view == DesktopLibraryView.GRID) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val columns = desktopShelfCardCount(maxWidth + DesktopPageGutter * 2)
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier.fillMaxSize().desktopTopScrollFade(gridState),
                contentPadding = pagePadding(bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(DESKTOP_SHELF_SPACING),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                gridItems(songs, key = Song::videoId) { song ->
                    val artworkHoverInteraction = remember { MutableInteractionSource() }
                    val artworkHovered by artworkHoverInteraction.collectIsHoveredAsState()
                    val selectionHooks = LocalDesktopSongSelectionHooks.current
                    val selected = selectionHooks?.isSelected?.invoke(song) == true
                    val selectionToggle = selectionHooks?.let { hooks ->
                        { hooks.onSelect(song, songs, true, false) }
                    }
                    val rowClick = if (selectionHooks != null) {
                        Modifier.desktopSongSelectionClick(
                            onPlay = { onSongClick(song) },
                            onSelect = { control, shift -> selectionHooks.onSelect(song, songs, control, shift) },
                        )
                    } else {
                        Modifier.desktopNoHoverClickable { onSongClick(song) }
                    }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .hoverable(artworkHoverInteraction)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) DesktopTheme.palette.navSelectedSurface else Color.Transparent)
                            .then(rowClick)
                            .contextClick(onContextMenu?.let { handler -> { handler(song) } }),
                    ) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp))) {
                            DesktopArtwork(
                                song.thumbnailUrl,
                                Modifier.fillMaxSize(),
                                px = CARD_ART_PX,
                                hoverMode = ArtworkHoverMode.DARKEN_ONLY,
                                hovered = artworkHovered,
                            )
                            if (artworkHovered) {
                                Box(
                                    Modifier.align(Alignment.TopStart).padding(8.dp),
                                ) {
                                    DesktopPlaylistDragHandle(LocalDesktopSongDragModifier.current(song))
                                }
                            }
                            if (selectionToggle != null && (artworkHovered || selected)) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(23.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.5f))
                                        .clickable(onClick = selectionToggle),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Box(
                                            Modifier.size(14.dp).clip(CircleShape).background(DesktopTheme.palette.navAccent),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(DesktopIcons.Actions.CheckCircle, "Selected", tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    } else {
                                        Box(Modifier.size(11.dp).border(1.4.dp, Color.White.copy(alpha = 0.9f), CircleShape))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                        Text(song.artist, color = DesktopSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().desktopTopScrollFade(listState),
            contentPadding = pagePadding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(songs, key = Song::videoId) { song ->
                DesktopSongRow(
                    song,
                    liked = false,
                    onClick = onSongClick,
                    onToggleLike = null,
                    downloaded = song.localPath != null,
                    menu = menu,
                    selectionCandidates = songs,
                    onContextMenu = onContextMenu,
                )
            }
        }
    }
}

@Composable
private fun DesktopLibraryGroupingContent(
    groups: List<Map.Entry<String, List<Song>>>,
    view: DesktopLibraryView,
    onGroupClick: (Pair<String, List<Song>>) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val activeScrollState: ScrollableState? = when {
        groups.isEmpty() -> null
        view == DesktopLibraryView.GRID -> gridState
        else -> listState
    }
    RegisterDesktopGlobalScrollbar(activeScrollState)
    if (groups.isEmpty()) {
        DesktopEmptyPage(BitChordIcons.Search, "Nothing here yet", "Music will be grouped as it is added.")
    } else if (view == DesktopLibraryView.GRID) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val columns = desktopShelfCardCount(maxWidth + DesktopPageGutter * 2)
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier.fillMaxSize().desktopTopScrollFade(gridState),
                contentPadding = pagePadding(bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(DESKTOP_SHELF_SPACING),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                gridItems(groups, key = { it.key }) { group ->
                    val artworkHoverInteraction = remember { MutableInteractionSource() }
                    val artworkHovered by artworkHoverInteraction.collectIsHoveredAsState()
                    Column(Modifier.fillMaxWidth().hoverable(artworkHoverInteraction).desktopNoHoverClickable { onGroupClick(group.key to group.value) }) {
                        DesktopArtwork(
                            group.value.firstOrNull()?.thumbnailUrl,
                            Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape),
                            px = CARD_ART_PX,
                            hoverMode = ArtworkHoverMode.DARKEN_ONLY,
                            hovered = artworkHovered,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(group.key, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                        Text("${group.value.size} songs", color = DesktopSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().desktopTopScrollFade(listState),
            contentPadding = pagePadding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(groups, key = { it.key }) { group ->
                val artworkHoverInteraction = remember { MutableInteractionSource() }
                val artworkHovered by artworkHoverInteraction.collectIsHoveredAsState()
                Row(
                    Modifier.fillMaxWidth().hoverable(artworkHoverInteraction).desktopNoHoverClickable { onGroupClick(group.key to group.value) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DesktopArtwork(
                        group.value.firstOrNull()?.thumbnailUrl,
                        Modifier.size(54.dp).clip(CircleShape),
                        px = ROW_ART_PX,
                        hoverMode = ArtworkHoverMode.DARKEN_ONLY,
                        hovered = artworkHovered,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(group.key, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                        Text("${group.value.size} songs", color = DesktopSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(BitChordIcons.Play, DesktopStrings["open", "Open"], tint = DesktopSecondary)
                }
            }
        }
    }
}

internal fun shouldShowCollectionHeaderWash(
    collectionType: BrowseType,
    enabled: Boolean,
    firstVisibleItemIndex: Int,
): Boolean =
    (collectionType == BrowseType.PLAYLIST || collectionType == BrowseType.ALBUM) &&
        enabled && firstVisibleItemIndex == 0

internal fun playlistHeaderWashTranslationY(scrollOffsetPx: Int): Float =
    -scrollOffsetPx.toFloat()

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopCollectionPage(
    collection: DesktopCollection,
    loadingMore: Boolean,
    onLoadMore: () -> Unit,
    /** The three edits only a playlist's owner is offered. */
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    /** Copies the release's own YouTube Music link; null for anything with no link to share. */
    onShare: (() -> Unit)?,
    onRemoveFromPlaylist: ((Song) -> Unit)?,
    onRemoveSongsFromPlaylist: ((List<Song>) -> Unit)?,
    onAddSongsToPlaylist: (List<Song>) -> Unit,
    onAddSuggestedSong: (suspend (String, Song) -> Result<Unit>)?,
    onPlaylistTitleRestored: (String) -> Unit,
    onUndoMove: suspend (DesktopPlaylistHistoryEntry) -> Result<Unit>,
    onPlaylistOrderRestored: (List<Song>) -> Unit,
    onPlaylistReordered: (List<String>, List<Song>) -> Unit,
    onSetPlaylistVideoOrder: (PlaylistVideoOrder) -> Unit,
    onSetManualPlaylistOrderFromNewestFirst: () -> Unit,
    onSetManualPlaylistOrderFromOldestFirst: () -> Unit,
    serverSortMode: PlaylistVideoOrder?,
    likedIds: Set<String>,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onDownloadAll: (List<Song>) -> Unit,
    signedIn: Boolean,
    activeAccount: DesktopGoogleAccount?,
    activeProfileId: String?,
    accountLibraryContainsPlaylist: Boolean?,
    onLibraryChanged: () -> Unit,
    onStartMix: (Song) -> Unit,
    onQueueSongs: (List<Song>, Boolean) -> Unit,
    songMenu: @Composable (Song, Int) -> Unit,
    animatedCanvas: Boolean,
    onToggleLike: (Song) -> Unit,
    onDownload: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    downloadedIds: Set<String>,
    downloadInProgress: Set<String>,
    /** The record for this page's whole-collection download, when one exists. */
    playlistDownload: DesktopPlaylistDownload?,
    /** The record's snapshot no longer matches the live listing. */
    playlistStale: Boolean = false,
    /** Throws the whole-collection download away; offered when a record exists. */
    onRemovePlaylistDownload: (() -> Unit)? = null,
    contentPadding: PaddingValues,
    onContextMenu: ((Song) -> Unit)? = null,
    onPlaylistArtworkChanged: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenPlaylistAuthor: (String, String, String?) -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    var reorderMode by remember(collection.browseId) { mutableStateOf(false) }
    var reorderSaving by remember(collection.browseId) { mutableStateOf(false) }
    var reorderSongs by remember(collection.browseId) { mutableStateOf<List<Song>?>(null) }
    var originalReorderIds by remember(collection.browseId) { mutableStateOf<List<String>?>(null) }
    var reorderError by remember(collection.browseId) { mutableStateOf<String?>(null) }
    var reorderInsertionIndex by remember(collection.browseId) { mutableStateOf<Int?>(null) }
    LaunchedEffect(reorderMode) {
        if (!reorderMode) reorderInsertionIndex = null
    }
    val songs = reorderSongs ?: collection.songs
    var playlistArtworkDialogOpen by remember(collection.browseId) { mutableStateOf(false) }
    var resolvingPlaylistAuthor by remember(collection.browseId) { mutableStateOf(false) }
    // Long provider descriptions start compact, but can be expanded without navigating away.
    var descriptionExpanded by remember(collection.browseId, collection.description) {
        mutableStateOf(false)
    }
    var descriptionHasOverflow by remember(collection.browseId, collection.description) {
        mutableStateOf(false)
    }
    val selectedTracks = DesktopSongSelection.selectedSongs
    val playableSelectedTracks = selectedTracks.filter(Song::isAvailable)
    LaunchedEffect(collection.browseId, collection.songs, collection.continuation, loadingMore) {
        DesktopSongSelection.includeLoadedPage(
            collection.songs,
            hasMorePages = collection.continuation != null || loadingMore,
        )
    }
    // The phone's "search this list": a filter over the rows already loaded.
    var searching by remember(collection.browseId) { mutableStateOf(false) }
    var listQuery by remember(collection.browseId) { mutableStateOf("") }
    var sortMenuOpen by remember(collection.browseId) { mutableStateOf(false) }
    var sortMode by remember(collection.browseId) { mutableStateOf("default") }
    var showUnavailableTracks by remember(collection.browseId) { mutableStateOf(true) }
    // Index the stable collection snapshot, not the mutable drag snapshot: moving a
    // handle must not rebuild normalized search keys on every pointer update.
    val playlistSearchIndex = remember(collection.songs, reorderMode) {
        if (reorderMode) null else buildDesktopPlaylistSearchIndex(collection.songs)
    }
    val shownSongs = remember(songs, collection.songs, playlistSearchIndex, listQuery, sortMode, reorderMode) {
        when {
            reorderMode -> songs.withIndex().toList()
            reorderSongs != null && listQuery.isBlank() && sortMode == "default" -> songs.withIndex().toList()
            else -> filterDesktopPlaylistSearchIndex(
                index = checkNotNull(playlistSearchIndex),
                query = listQuery,
                sortMode = sortMode,
            )
        }
    }
    val duplicateVisiblePlaylistVideoIds = remember(collection.type, shownSongs) {
        if (collection.type == BrowseType.PLAYLIST) {
            shownSongs.groupingBy { it.value.videoId }.eachCount()
                .filterValues { it > 1 }.keys
        } else {
            emptySet()
        }
    }
    val unavailableTrackCount = remember(collection.songs) {
        collection.songs.count { !it.isAvailable }
    }
    val displayedSongs = remember(shownSongs, showUnavailableTracks) {
        if (showUnavailableTracks) shownSongs else shownSongs.filter { it.value.isAvailable }
    }
    val reorderVisibleIndices = remember(displayedSongs) { displayedSongs.map { it.index } }
    val inlinePlaylistReorderAvailable = reorderSongs != null &&
        collection.type == BrowseType.PLAYLIST &&
        collection.owned == true &&
        serverSortMode?.isManual == true &&
        sortMode == "default" &&
        !searching &&
        listQuery.isBlank() &&
        collection.continuation == null &&
        !loadingMore
    val playlistDragSourceKind = when {
        collection.type != BrowseType.PLAYLIST -> null
        collection.browseId.startsWith("VL") && collection.owned == true ->
            DesktopPlaylistDragSourceKind.ACCOUNT
        !collection.browseId.startsWith("VL") && !collection.browseId.startsWith(SPOTIFY_PAGE_PREFIX) ->
            DesktopPlaylistDragSourceKind.LOCAL
        else -> null
    }
    val searchStatus = if (collection.type == BrowseType.PLAYLIST) {
        playlistCollectionSearchStatus(
            query = listQuery,
            matchCount = shownSongs.size,
            loadedTrackCount = songs.size,
            hasMorePages = collection.continuation != null,
            loadingMore = loadingMore,
        )
    } else {
        null
    }
    var moreOpen by remember(collection.browseId) { mutableStateOf(false) }
    var duplicateDialogOpen by remember(collection.browseId) { mutableStateOf(false) }
    var duplicateScanRequested by remember(collection.browseId) { mutableStateOf(false) }
    var historyDialogOpen by remember(collection.browseId) { mutableStateOf(false) }
    var historyEntries by remember(collection.browseId) { mutableStateOf(emptyList<DesktopPlaylistHistoryEntry>()) }
    var historyBusyId by remember(collection.browseId) { mutableStateOf<String?>(null) }
    var historyError by remember(collection.browseId) { mutableStateOf<String?>(null) }
    var undoNoticeError by remember(collection.browseId) { mutableStateOf<String?>(null) }
    var replacementTarget by remember(collection.browseId) { mutableStateOf<Song?>(null) }
    val latestUndoNotice by DesktopPlaylistHistory.latestUndoNotice.collectAsState()
    val activeUndoNotice = latestUndoNotice?.takeIf { notice ->
        val age = (System.currentTimeMillis() - notice.createdAtEpochMs).coerceAtLeast(0L)
        (notice.playlistId == collection.playlistId ||
            notice.move?.sourcePlaylistId == collection.playlistId ||
            notice.move?.destinationPlaylistId == collection.playlistId) &&
            notice.undoneAtEpochMs == null &&
            (age < PLAYLIST_UNDO_NOTICE_DURATION_MS || historyBusyId == notice.id || undoNoticeError != null)
    }
    LaunchedEffect(latestUndoNotice?.id) {
        undoNoticeError = null
    }
    LaunchedEffect(activeUndoNotice?.id, historyBusyId, undoNoticeError) {
        val notice = activeUndoNotice ?: return@LaunchedEffect
        if (historyBusyId != null) return@LaunchedEffect
        val age = (System.currentTimeMillis() - notice.createdAtEpochMs).coerceAtLeast(0L)
        val remaining = if (undoNoticeError != null) {
            PLAYLIST_UNDO_NOTICE_DURATION_MS
        } else {
            (PLAYLIST_UNDO_NOTICE_DURATION_MS - age).coerceAtLeast(0L)
        }
        delay(remaining)
        if (historyBusyId == null) {
            DesktopPlaylistHistory.dismissNotice(notice.id)
            undoNoticeError = null
        }
    }
    val duplicateGroups = remember(songs, duplicateScanRequested) {
        if (duplicateScanRequested) findPlaylistDuplicateGroups(songs) else emptyList()
    }
    val scope = rememberCoroutineScope()
    val playlistAuthorDataAuth = remember { DesktopYouTubeDataAuth() }
    val playlistAuthorDataApi = remember { DesktopYouTubeDataApi() }
    val playlistSuggestions = remember(
        collection.browseId, collection.songs, collection.suggestedSongs, collection.owned,
    ) {
        desktopPlaylistSuggestions(collection)
    }
    var addingSuggestedSongIds by remember(collection.browseId) { mutableStateOf(emptySet<String>()) }
    var suggestedAddError by remember(collection.browseId) { mutableStateOf<String?>(null) }
    val showPlaylistSuggestions = collection.type == BrowseType.PLAYLIST &&
        collection.owned == true &&
        collection.browseId.startsWith("VL") &&
        collection.continuation == null &&
        !loadingMore &&
        !searching &&
        listQuery.isBlank() &&
        !reorderMode &&
        playlistSuggestions.isNotEmpty()

    fun addSuggestedSong(song: Song) {
        val add = onAddSuggestedSong ?: return
        if (song.videoId in addingSuggestedSongIds) return
        addingSuggestedSongIds = addingSuggestedSongIds + song.videoId
        suggestedAddError = null
        scope.launch {
            val result = try {
                add(collection.browseId, song)
            } catch (failure: Exception) {
                Result.failure(failure)
            }
            addingSuggestedSongIds = addingSuggestedSongIds - song.videoId
            result.fold(
                onSuccess = { suggestedAddError = null },
                onFailure = { failure ->
                    suggestedAddError = failure.message ?: "Could not add this song to the playlist."
                },
            )
        }
    }

    fun refreshPlaylistHistory() {
        historyEntries = DesktopPlaylistHistory.entries(collection.playlistId)
    }

    fun removePlaylistHistoryEntry(entry: DesktopPlaylistHistoryEntry) {
        DesktopPlaylistHistory.remove(collection.playlistId, entry.id)
            .onSuccess {
                historyError = null
                DesktopPlaylistHistory.dismissNotice(entry.id)
                undoNoticeError = null
                refreshPlaylistHistory()
            }
            .onFailure { failure ->
                historyError = failure.message ?: "Could not remove that history entry."
            }
    }

    suspend fun replaceUnavailableTrack(
        unavailableTrack: Song,
        replacement: Song,
    ): Result<Unit> {
        var beforeOrder: List<String>? = null
        var addedEntryId: String? = null
        var originalRemovalStarted = false

        return try {
            check(collection.type == BrowseType.PLAYLIST &&
                collection.owned == true &&
                collection.browseId.startsWith("VL")
            ) {
                "Only playlists owned by this account can replace unavailable tracks."
            }
            check(!unavailableTrack.isAvailable) {
                "This track is no longer marked unavailable. Refresh the playlist before replacing it."
            }
            check(replacement.isAvailable && !replacement.isVideo &&
                DesktopSearchClient.isVideoId(replacement.videoId)
            ) {
                "Choose an available YouTube Music song as the replacement."
            }
            check(replacement.videoId != unavailableTrack.videoId) {
                "The replacement must be a different recording."
            }

            val beforeRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
            val capturedOrder = beforeRows.map { row ->
                row.setVideoId?.takeIf(String::isNotBlank)
                    ?: error("This playlist does not expose stable entry IDs for every track.")
            }
            check(capturedOrder.isNotEmpty() && capturedOrder.size == capturedOrder.distinct().size) {
                "The playlist entries could not be identified uniquely. Nothing was changed."
            }
            beforeOrder = capturedOrder

            val oldEntryId = unavailableTrack.setVideoId?.takeIf(String::isNotBlank)
                ?: error("The unavailable track has no stable playlist entry ID.")
            check(beforeRows.count { row ->
                row.setVideoId == oldEntryId &&
                    row.videoId == unavailableTrack.videoId &&
                    !row.isAvailable
            } == 1) {
                "The playlist changed or this unavailable entry is no longer present. Refresh before trying again."
            }

            val addedPairs = DesktopSearchClient.addToPlaylistEntries(
                collection.playlistId,
                listOf(replacement.videoId),
            ).getOrThrow()
            val created = addedPairs.singleOrNull()
            check(created != null &&
                created.first == replacement.videoId &&
                created.second.isNotBlank()
            ) {
                "YouTube did not confirm the new playlist entry. Refresh the playlist before trying again."
            }
            addedEntryId = created.second

            val afterAddRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
            val plan = planUnavailableTrackReplacement(
                beforeRows = beforeRows,
                afterAddRows = afterAddRows,
                unavailableTrack = unavailableTrack,
                replacement = replacement,
                addedEntryId = created.second,
            ) ?: error(
                "The playlist changed while the replacement was being added. The original track was left in place."
            )

            val afterAddOrder = afterAddRows.map { it.setVideoId.orEmpty() }
            DesktopSearchClient.reorderPlaylist(
                collection.playlistId,
                afterAddOrder,
                plan.orderWithBothEntries,
            ).getOrThrow()

            val reorderedRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
            val reorderedOrder = reorderedRows.map { row ->
                row.setVideoId?.takeIf(String::isNotBlank)
                    ?: error("The temporary playlist order could not be verified.")
            }
            check(reorderedOrder == plan.orderWithBothEntries) {
                "BitChord could not confirm the replacement position. The original track was not removed."
            }

            // Once this request starts, its remote outcome may be ambiguous if the response is lost.
            // Leave both rows untouched on failure and let the user refresh instead of risking data loss.
            originalRemovalStarted = true
            DesktopSearchClient.removeFromPlaylist(
                collection.playlistId,
                listOf(plan.oldEntryId to plan.oldVideoId),
            ).getOrThrow()

            val finalRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
            val finalOrder = finalRows.map { row ->
                row.setVideoId?.takeIf(String::isNotBlank)
                    ?: error("The updated playlist could not be verified.")
            }
            check(finalOrder == plan.finalOrder) {
                "The replacement may have been saved, but BitChord could not confirm the final playlist order. Refresh before making another change."
            }

            DesktopPlaylistHistory.recordReplaced(
                playlistId = collection.playlistId,
                playlistTitle = collection.title,
                beforeOrder = capturedOrder,
                afterOrder = plan.finalOrder,
                replacedTrack = plan.oldTrack,
                replacementTrack = plan.replacementTrack,
            ).onFailure { failure ->
                DesktopTrackLog.log(
                    "playlist history: could not record replacement in " +
                        collection.playlistId + ": " + failure.message,
                )
                DesktopPlayerHost.showMessage(
                    "Track replaced, but the Undo record could not be saved. " +
                        "Check playlist history before making another edit.",
                )
            }
            onPlaylistOrderRestored(finalRows)
            Result.success(Unit)
        } catch (failure: kotlinx.coroutines.CancellationException) {
            throw failure
        } catch (failure: Exception) {
            val knownAddedEntryId = addedEntryId
            val originalOrder = beforeOrder
            if (!originalRemovalStarted && knownAddedEntryId != null && originalOrder != null) {
                val rollback = runCatching {
                    val latestRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                    val latestOrder = latestRows.map { row ->
                        row.setVideoId?.takeIf(String::isNotBlank)
                            ?: error("The playlist no longer exposes stable entry IDs.")
                    }
                    val addedRows = latestRows.filter { it.setVideoId == knownAddedEntryId }
                    check(addedRows.size == 1 && addedRows.single().videoId == replacement.videoId &&
                        latestOrder.filterNot { it == knownAddedEntryId } == originalOrder
                    ) {
                        "The playlist changed after the suggestion was added; the new row was left untouched."
                    }
                    DesktopSearchClient.removeFromPlaylist(
                        collection.playlistId,
                        listOf(knownAddedEntryId to replacement.videoId),
                    ).getOrThrow()
                    val confirmedRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                    val confirmedOrder = confirmedRows.map { row ->
                        row.setVideoId?.takeIf(String::isNotBlank)
                            ?: error("The rollback could not be verified.")
                    }
                    check(confirmedOrder == originalOrder) {
                        "The suggestion was removed, but the original playlist order could not be confirmed."
                    }
                }
                if (rollback.isFailure) {
                    return Result.failure(
                        IllegalStateException(
                            "The replacement stopped before removing the unavailable song. " +
                                "BitChord could not safely roll back the added suggestion; refresh and inspect the playlist. " +
                                (rollback.exceptionOrNull()?.message.orEmpty()),
                            failure,
                        ),
                    )
                }
            } else if (!originalRemovalStarted && knownAddedEntryId == null && originalOrder != null) {
                return Result.failure(
                    IllegalStateException(
                        "The add request did not return a stable entry ID. The unavailable song was not removed; " +
                            "refresh the playlist to check whether YouTube added a second row.",
                        failure,
                    ),
                )
            }
            Result.failure(failure)
        }
    }

    fun undoPlaylistHistoryEntry(entry: DesktopPlaylistHistoryEntry) {
        if (historyBusyId != null || entry.undoneAtEpochMs != null) return
        historyBusyId = entry.id
        historyError = null
        scope.launch {
            try {
                when (entry.action) {
                    DesktopPlaylistHistoryAction.MOVE -> {
                        onUndoMove(entry).getOrThrow()
                    }
                    DesktopPlaylistHistoryAction.REPLACE -> {
                        var currentRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                        var plan = planUnavailableTrackReplacementUndo(entry, currentRows)
                            ?: error("The playlist changed outside BitChord. The replacement was not undone.")

                        if (plan.phase == DesktopPlaylistReplacementUndoPhase.ADD_ORIGINAL) {
                            val original = entry.tracks.singleOrNull()
                                ?: error("The replacement history has no original track snapshot.")
                            val added = DesktopSearchClient.addToPlaylistEntries(
                                collection.playlistId,
                                listOf(original.videoId),
                            ).getOrThrow()
                            check(added.size == 1 &&
                                added.single().first == original.videoId &&
                                added.single().second.isNotBlank()
                            ) {
                                "YouTube did not confirm restoring the original track. Retry Undo to finish."
                            }
                            currentRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                            plan = planUnavailableTrackReplacementUndo(entry, currentRows)
                                ?: error("The restored original track could not be identified safely. Retry Undo to finish.")
                        }

                        if (plan.phase == DesktopPlaylistReplacementUndoPhase.REORDER_BOTH) {
                            val currentOrder = currentRows.map { row ->
                                row.setVideoId?.takeIf(String::isNotBlank)
                                    ?: error("The playlist no longer exposes stable entry IDs.")
                            }
                            DesktopSearchClient.reorderPlaylist(
                                collection.playlistId,
                                currentOrder,
                                plan.orderWithBothEntries,
                            ).getOrThrow()
                            currentRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                            plan = planUnavailableTrackReplacementUndo(entry, currentRows)
                                ?: error("The original track was restored, but its position could not be verified. Retry Undo.")
                        }

                        if (plan.phase == DesktopPlaylistReplacementUndoPhase.REMOVE_REPLACEMENT) {
                            DesktopSearchClient.removeFromPlaylist(
                                collection.playlistId,
                                listOf(plan.replacementEntryId to plan.replacementVideoId),
                            ).getOrThrow()
                            currentRows = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                            plan = planUnavailableTrackReplacementUndo(entry, currentRows)
                                ?: error("The replacement row was removed, but the restored playlist could not be verified.")
                        }

                        check(plan.phase == DesktopPlaylistReplacementUndoPhase.ALREADY_RESTORED) {
                            "The replacement could not be safely undone. Refresh the playlist before trying again."
                        }
                        onPlaylistOrderRestored(currentRows)
                    }
                    DesktopPlaylistHistoryAction.RENAME -> {
                        val expectedTitle = entry.afterTitle
                            ?: error("This history entry is missing the newer playlist name.")
                        val restoredTitle = entry.beforeTitle
                            ?: error("This history entry is missing the previous playlist name.")
                        val current = DesktopSearchClient.browse(collection.browseId).getOrThrow()
                        when (current.title) {
                            expectedTitle -> {
                                DesktopSearchClient.renamePlaylist(collection.playlistId, restoredTitle).getOrThrow()
                                val confirmed = DesktopSearchClient.browse(collection.browseId).getOrThrow()
                                check(confirmed.title == restoredTitle) {
                                    "BitChord could not confirm the restored playlist name. Reload the playlist before trying again."
                                }
                            }
                            restoredTitle -> Unit // A previous attempt succeeded; only its confirmation was interrupted.
                            else -> error("The playlist name changed outside BitChord. Nothing was undone.")
                        }
                        onPlaylistTitleRestored(restoredTitle)
                    }
                    DesktopPlaylistHistoryAction.REORDER -> {
                        val latest = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                        val currentOrder = latest.map { song ->
                            song.setVideoId?.takeIf(String::isNotBlank)
                                ?: error("The playlist no longer exposes stable entry IDs. Nothing was reordered.")
                        }
                        when {
                            currentOrder == entry.beforeOrder -> onPlaylistOrderRestored(latest)
                            canUndoPlaylistHistoryOrder(currentOrder, entry.afterOrder) -> {
                                DesktopSearchClient.reorderPlaylist(
                                    collection.playlistId,
                                    currentOrder,
                                    entry.beforeOrder,
                                ).getOrThrow()
                                val confirmed = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                                val confirmedOrder = confirmed.map { song ->
                                    song.setVideoId?.takeIf(String::isNotBlank)
                                        ?: error("The restored playlist order could not be verified.")
                                }
                                check(confirmedOrder == entry.beforeOrder) {
                                    "BitChord could not confirm the restored order. Reload the playlist before trying again."
                                }
                                onPlaylistOrderRestored(confirmed)
                            }
                            else -> error("The playlist order changed elsewhere. Reload it; this history entry was not applied.")
                        }
                    }
                    DesktopPlaylistHistoryAction.ADD -> {
                        val latest = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                        val currentOrder = latest.map { song ->
                            song.setVideoId?.takeIf(String::isNotBlank)
                                ?: error("The playlist no longer exposes stable entry IDs. Nothing was removed.")
                        }
                        when {
                            currentOrder == entry.beforeOrder -> onPlaylistOrderRestored(latest)
                            currentOrder == entry.afterOrder -> {
                                check(entry.tracks.isNotEmpty()) { "This addition history entry has no removable track IDs." }
                                DesktopSearchClient.removeFromPlaylist(
                                    collection.playlistId,
                                    entry.tracks.map { it.entryId to it.videoId },
                                ).getOrThrow()
                                val confirmed = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                                val confirmedOrder = confirmed.map { song ->
                                    song.setVideoId?.takeIf(String::isNotBlank)
                                        ?: error("The updated playlist could not be verified.")
                                }
                                check(confirmedOrder == entry.beforeOrder) {
                                    "BitChord could not confirm the removed tracks. Reload the playlist before trying again."
                                }
                                onPlaylistOrderRestored(confirmed)
                            }
                            else -> error("The playlist changed elsewhere. Nothing was removed.")
                        }
                    }
                    DesktopPlaylistHistoryAction.REMOVE -> {
                        val latest = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                        var currentOrder = latest.map { song ->
                            song.setVideoId?.takeIf(String::isNotBlank)
                                ?: error("The playlist no longer exposes stable entry IDs. Nothing was restored.")
                        }
                        var currentSongs = latest
                        var currentHistoryTracks = latest.map { song ->
                            DesktopPlaylistHistoryTrack(song.setVideoId.orEmpty(), song.videoId, song.title, song.artist)
                        }

                        if (currentOrder == entry.afterOrder) {
                            check(entry.tracks.isNotEmpty()) { "This removal history entry has no songs to restore." }
                            DesktopSearchClient.addToPlaylistEntries(
                                collection.playlistId,
                                entry.tracks.map(DesktopPlaylistHistoryTrack::videoId),
                            ).getOrThrow()
                            currentSongs = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                            currentHistoryTracks = currentSongs.map { song ->
                                DesktopPlaylistHistoryTrack(song.setVideoId.orEmpty(), song.videoId, song.title, song.artist)
                            }
                            currentOrder = currentSongs.map { song ->
                                song.setVideoId?.takeIf(String::isNotBlank)
                                    ?: error("The restored tracks do not have stable playlist entry IDs.")
                            }
                        }

                        val restoredOrder = restoredOrderAfterReadding(entry, currentHistoryTracks)
                            ?: error("The playlist changed elsewhere, or the restored tracks could not be identified safely.")
                        if (currentOrder != restoredOrder) {
                            DesktopSearchClient.reorderPlaylist(
                                collection.playlistId,
                                currentOrder,
                                restoredOrder,
                            ).getOrThrow()
                            currentSongs = DesktopSearchClient.playlistEntries(collection.browseId).getOrThrow()
                            val confirmedOrder = currentSongs.map { song ->
                                song.setVideoId?.takeIf(String::isNotBlank)
                                    ?: error("The restored playlist order could not be verified.")
                            }
                            check(confirmedOrder == restoredOrder) {
                                "BitChord could not confirm the restored playlist order. Reload the playlist before trying again."
                            }
                        }
                        onPlaylistOrderRestored(currentSongs)
                    }
                }
                DesktopPlaylistHistory.markUndone(collection.playlistId, entry.id).getOrThrow()
                DesktopPlaylistHistory.dismissNotice(entry.id)
                undoNoticeError = null
            } catch (failure: kotlinx.coroutines.CancellationException) {
                throw failure
            } catch (failure: Exception) {
                historyError = failure.message ?: "Could not undo this playlist change."
                if (activeUndoNotice?.id == entry.id) undoNoticeError = historyError
                DesktopTrackLog.log("playlist history: undo failed: ${failure.message}")
            } finally {
                historyBusyId = null
                refreshPlaylistHistory()
            }
        }
    }

    fun exportPlaylist(format: DesktopPlaylistExport.Format) {
        if (collection.type != BrowseType.PLAYLIST) return
        scope.launch {
            DesktopPlayerHost.showMessage("Preparing playlist export…")
            val exportSongs = if (collection.browseId.startsWith("VL")) {
                DesktopSearchClient.playlistEntries(collection.browseId)
            } else {
                Result.success(songs)
            }
            val tracks = exportSongs.getOrNull()
            if (tracks == null) {
                DesktopPlayerHost.showMessage(
                    "Could not load the complete playlist: ${exportSongs.exceptionOrNull()?.message ?: "Unknown error"}",
                )
                return@launch
            }
            val target = DesktopPlaylistExport.chooseDestination(collection.title, format) ?: return@launch
            val written = runCatching {
                withContext(Dispatchers.IO) {
                    DesktopPlaylistExport.write(
                        target = target,
                        format = format,
                        playlistId = collection.browseId,
                        title = collection.title,
                        songs = tracks,
                    )
                }
            }
            written.onSuccess {
                DesktopPlayerHost.showMessage("Exported ${tracks.size} songs to ${target.fileName}")
            }.onFailure { failure ->
                DesktopPlayerHost.showMessage("Could not export playlist: ${failure.message ?: "Unknown error"}")
            }
        }
    }

    fun movePlaylistSong(from: Int, to: Int) {
        val current = reorderSongs ?: return
        if (from !in current.indices || to !in current.indices || from == to) return
        reorderSongs = current.toMutableList().apply {
            val moved = removeAt(from)
            add(to, moved)
        }
    }

    fun restorePlaylistReorderDrag() {
        val original = originalReorderIds ?: return
        val current = reorderSongs ?: return
        val byId = current.associateBy { it.setVideoId.orEmpty() }
        if (original.all(byId::containsKey)) {
            reorderSongs = original.map { byId.getValue(it) }
        }
        reorderInsertionIndex = null
    }

    fun beginPlaylistReorder() {
        if (reorderSongs != null || reorderSaving || reorderMode) return
        if (serverSortMode?.isManual != true) return
        reorderError = null
        // The complete page has already been loaded before this effect runs. Reuse
        // that stable snapshot rather than making a second full playlist request just
        // to make the drag handles appear.
        val entries = collection.songs
        val ids = entries.mapNotNull(Song::setVideoId)
        if (entries.isEmpty() || ids.size != entries.size ||
            ids.any(String::isBlank) || ids.distinct().size != ids.size
        ) {
            reorderError = "This playlist does not expose stable entry IDs for every track."
        } else {
            reorderSongs = entries
            originalReorderIds = ids
        }
    }

    fun cancelPlaylistReorder() {
        reorderMode = false
        reorderSongs = null
        originalReorderIds = null
        reorderError = null
    }

    LaunchedEffect(
        collection.browseId,
        collection.type,
        collection.owned,
        collection.playlistId,
        collection.songs,
        serverSortMode,
        collection.loading,
        loadingMore,
        collection.continuation,
    ) {
        val canReorderThisPlaylist = collection.type == BrowseType.PLAYLIST &&
            collection.owned == true &&
            collection.playlistId.isNotBlank()
        if (
            canReorderThisPlaylist &&
            serverSortMode?.isManual == true &&
            !collection.loading &&
            !loadingMore &&
            collection.continuation == null
        ) {
            // Reuse the stable, fully loaded page snapshot. The list stays interactive;
            // each row gets its handle without another network walk over the playlist.
            beginPlaylistReorder()
        } else if (serverSortMode?.isManual != true && reorderSongs != null) {
            cancelPlaylistReorder()
        }
    }

    fun savePlaylistReorder() {
        val before = originalReorderIds ?: return
        val orderedSongs = reorderSongs ?: return
        val target = orderedSongs.mapNotNull(Song::setVideoId)
        if (target.size != orderedSongs.size || target.size != before.size ||
            target.toSet() != before.toSet() || target.distinct().size != target.size
        ) {
            reorderError = "The playlist changed while it was being reordered. Reload it before saving."
            return
        }
        if (target == before) {
            onPlaylistReordered(before, orderedSongs)
            cancelPlaylistReorder()
            return
        }
        reorderSaving = true
        reorderError = null
        scope.launch {
            // Check that another device has not changed the playlist since we loaded the drag list.
            // Never submit positions calculated from a stale snapshot.
            DesktopSearchClient.playlistEntries(collection.browseId)
                .onSuccess { latestEntries ->
                    val latestIds = latestEntries.mapNotNull(Song::setVideoId)
                    if (latestIds != before) {
                        reorderError = "This playlist changed elsewhere. Refresh it before dragging again."
                    } else {
                        val moveResult = DesktopSearchClient.reorderPlaylist(
                            collection.playlistId,
                            latestIds,
                            target,
                        )
                        if (moveResult.isSuccess) {
                            onPlaylistReordered(before, orderedSongs)
                            cancelPlaylistReorder()
                        } else {
                            // A large reorder can be sent in batches. If a later batch fails,
                            // earlier moves may already have reached YouTube. Re-read the real
                            // order before offering a retry, so the next Save starts from reality.
                            val moveFailure = moveResult.exceptionOrNull()
                            DesktopSearchClient.playlistEntries(collection.browseId)
                                .onSuccess { actualEntries ->
                                    val actualIds = actualEntries.mapNotNull(Song::setVideoId)
                                    val sameEntries = actualIds.size == target.size &&
                                        actualIds.distinct().size == actualIds.size &&
                                        actualIds.toSet() == target.toSet()
                                    if (!sameEntries) {
                                        reorderError = "The playlist changed while saving. Refresh before making another change."
                                    } else if (actualIds == target) {
                                        onPlaylistReordered(before, actualEntries)
                                        cancelPlaylistReorder()
                                    } else {
                                        if (actualIds != before) onPlaylistReordered(before, actualEntries)
                                        originalReorderIds = actualIds
                                        reorderSongs = actualEntries
                                        reorderError = "Some moves were saved before the connection failed. Drag once more to finish the order."
                                    }
                                }
                                .onFailure { refreshFailure ->
                                    reorderError = "The save could not be confirmed. Refresh before dragging again. " +
                                        (moveFailure?.message ?: refreshFailure.message.orEmpty())
                                }
                        }
                    }
                }
                .onFailure { failure ->
                    reorderError = failure.message ?: "Could not verify the playlist before saving."
                }
            reorderSaving = false
        }
    }
    val pinnedIds by DesktopAppUiHost.pinnedPlaylists.collectAsState()
    val playableSongs = remember(songs) {
        songs.filter { it.isAvailable && it.unresolvedSpotifyTrack() == null }
    }
    // Any YouTube playlist page can expose its own save toggle, whether it belongs to this
    // account or is a public/community playlist opened from somebody else's profile. Spotify
    // playlists have no YouTube library state and are never rated against a Spotify identifier.
    var libraryState by remember(collection.browseId, activeAccount?.accountId, activeProfileId) {
        mutableStateOf<com.music.bitchord.data.model.LibraryState?>(null)
    }
    var libraryStateLoading by remember(collection.browseId, activeAccount?.accountId, activeProfileId) {
        mutableStateOf(false)
    }
    var libraryActionBusy by remember(collection.browseId, activeAccount?.accountId, activeProfileId) {
        mutableStateOf(false)
    }
    val resolvedLibraryState = resolveDesktopPlaylistLibraryState(
        signedIn = signedIn,
        pageState = libraryState,
        playlistId = collection.playlistId,
        publicPlaylist = collection.owned == false,
        accountLibraryContainsPlaylist = accountLibraryContainsPlaylist,
    )

    fun toggleCollectionLibrarySaved() {
        val current = resolvedLibraryState ?: return
        if (libraryActionBusy) return
        libraryActionBusy = true
        scope.launch {
            try {
                YtMusicRepository.setSaved(current.playlistId, !current.saved)
                    .onSuccess {
                        libraryState = current.copy(saved = !current.saved)
                        onLibraryChanged()
                    }
                    .onFailure { failure ->
                        DesktopPlayerHost.showMessage(
                            "Could not update library: ${failure.message ?: "Unknown error"}",
                        )
                    }
            } finally {
                libraryActionBusy = false
            }
        }
    }
    LaunchedEffect(
        collection.browseId,
        signedIn,
        activeAccount?.accountId,
        activeProfileId,
    ) {
        // Never leave the previous account's saved marker visible while the new account is queried.
        libraryState = null
        libraryStateLoading = false
        val isRemotePlaylist = collection.type == BrowseType.PLAYLIST &&
            !collection.browseId.startsWith(SPOTIFY_PAGE_PREFIX) &&
            collection.playlistId.isNotBlank()
        if (signedIn && isRemotePlaylist) {
            libraryStateLoading = true
            try {
                val lookup = YtMusicRepository.releaseLibraryState(collection.browseId)
                libraryState = lookup.getOrNull()
                if (lookup.getOrNull() == null && collection.owned == false) {
                    DesktopTrackLog.log(
                        "playlist library-state page omitted bookmark; active profile membership=" +
                            (accountLibraryContainsPlaylist?.toString() ?: "pending"),
                    )
                }
                lookup.exceptionOrNull()?.let { failure ->
                    DesktopTrackLog.log(
                        "playlist library-state lookup failed: ${failure.javaClass.simpleName}",
                    )
                }
                if (resolvedLibraryState == null && lookup.isSuccess) {
                    DesktopTrackLog.log("playlist library-state lookup returned no save action for this page")
                }
            } finally {
                libraryStateLoading = false
            }
        }
    }
    val subtitleParts = collection.subtitle
        .split(" • ", " · ", " | ")
        .map(String::trim)
        .filter(String::isNotBlank)
    val credit = subtitleParts.firstOrNull {
        desktopVisiblePlaylistSubtitle(it).isNotBlank() &&
            it.lowercase() !in setOf(
            "album", "single", "ep", "playlist", "artist",
            "private", "unlisted", "public", "particular",
            "privado", "privada", "não listado", "não listada",
            "não listado(a)", "não listada(o)", "público", "pública",
        ) &&
            !it.matches(Regex("\\d{4}")) &&
            !it.matches(Regex("\\d{1,2}:\\d{2}(?::\\d{2})?")) &&
            !it.matches(Regex("[0-9,.]+\\s*(?:songs?|tracks?)", RegexOption.IGNORE_CASE))
    }.orEmpty()
    val activePlaylistProfile = remember(activeAccount?.accountId, activeProfileId, activeAccount?.profiles) {
        activeAccount?.let { account -> desktopYouTubeProfileForSelection(account, activeProfileId) }
    }
    val playlistAuthor = desktopPlaylistAuthorPresentation(collection, activePlaylistProfile)
    val playlistAuthorName = playlistAuthor?.name
    val playlistAuthorAvatar = playlistAuthor?.avatarUrl
    val playlistAuthorBrowseId = playlistAuthor?.browseId
    val activeProfileHandle = playlistAuthor?.handle
    val canResolvePlaylistAuthorHandle =
        collection.type == BrowseType.PLAYLIST &&
            playlistAuthorDataAuth.isConfigured() &&
            collection.owned == true &&
            !collection.collaborative &&
            playlistAuthorBrowseId == null &&
            playlistAuthorName != null &&
            activeProfileHandle != null

    fun openPlaylistAuthor() {
        val knownBrowseId = playlistAuthorBrowseId
        if (knownBrowseId != null) {
            onOpenPlaylistAuthor(knownBrowseId, playlistAuthorName.orEmpty(), playlistAuthorAvatar)
            return
        }
        if (!canResolvePlaylistAuthorHandle || resolvingPlaylistAuthor) return

        val targetAccount = activeAccount ?: run {
            onOpenIntegrations()
            return
        }
        val expectedSubject = targetAccount.youtubeDataOidcSubject
            ?.trim()
            ?.takeIf(String::isNotBlank)
        val targetProfile = activePlaylistProfile ?: run {
            onOpenIntegrations()
            return
        }
        val requestedHandle = activeProfileHandle ?: return

        if (expectedSubject == null || !playlistAuthorDataAuth.isConfigured()) {
            onOpenIntegrations()
            return
        }

        resolvingPlaylistAuthor = true
        scope.launch {
            try {
                val accessToken = when (
                    val authorization = playlistAuthorDataAuth.authorize(expectedSubject)
                ) {
                    DesktopYouTubeDataAuth.Outcome.NeedsConsent -> {
                        onOpenIntegrations()
                        return@launch
                    }
                    is DesktopYouTubeDataAuth.Outcome.Granted -> authorization.accessToken
                }
                val channel = playlistAuthorDataApi.findOwnedChannelByHandle(
                    accessToken = accessToken,
                    handle = requestedHandle,
                )
                if (channel == null) {
                    DesktopPlayerHost.showMessage(
                        "This public profile could not be verified for the active Google account.",
                    )
                    return@launch
                }

                // A slow network response must not open a profile for an account or
                // channel the listener switched away from while this lookup was running.
                val currentAccount = DesktopAccounts.active()
                val currentProfile = DesktopAccounts.activeProfile()
                val sameActiveIdentity =
                    currentAccount != null &&
                        currentAccount.accountId == targetAccount.accountId &&
                        currentAccount.youtubeDataOidcSubject?.trim() == expectedSubject &&
                        currentProfile != null &&
                        currentProfile.profileId == targetProfile.profileId &&
                        currentProfile.handle.trim() == requestedHandle
                if (!sameActiveIdentity) {
                    DesktopPlayerHost.showMessage(
                        "The active YouTube profile changed. Open the creator again to retry.",
                    )
                    return@launch
                }

                onOpenPlaylistAuthor(
                    channel.id,
                    playlistAuthorName.orEmpty(),
                    playlistAuthorAvatar,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                DesktopTrackLog.log("public YouTube profile handle lookup failed")
                DesktopPlayerHost.showMessage("Could not verify this public YouTube profile.")
            } finally {
                resolvingPlaylistAuthor = false
            }
        }
    }

    val displayCredit = if (
        collection.type == BrowseType.PLAYLIST &&
        playlistAuthorName != null &&
        credit.equals(playlistAuthorName, ignoreCase = true)
    ) "" else credit
    val albumArtist = remember(songs, credit) {
        desktopAlbumArtistPresentation(songs, credit)
    }
    val albumArtistName = albumArtist.name
    val albumArtistBrowseId = albumArtist.browseId
    val appleArtistArtRevision by DesktopAppleArtistArtRepository.updates.collectAsState()
    val appleAlbumArtistArt by produceState<DesktopAppleArtistArt?>(
        initialValue = DesktopAppleArtistArtRepository.cached(albumArtistName),
        key1 = albumArtistName,
        key2 = appleArtistArtRevision,
        key3 = collection.type,
    ) {
        value = if (collection.type == BrowseType.ALBUM && albumArtistName.isNotBlank()) {
            DesktopAppleArtistArtRepository.artFor(albumArtistName)
        } else null
    }
    val appleAlbumInfo by produceState<DesktopAppleAlbumInfo?>(null, collection.title, albumArtistName, collection.type) {
        value = if (collection.type == BrowseType.ALBUM) {
            DesktopAppleArtistArtRepository.albumInfoFor(
                album = collection.title,
                artist = albumArtistName,
            )
        } else {
            null
        }
    }
    val typeLabel = when (collection.type) {
        BrowseType.ALBUM -> "Album"
        BrowseType.PLAYLIST -> "Playlist"
        BrowseType.ARTIST -> "Artist"
        BrowseType.OTHER -> "Collection"
    }
    val totalSeconds = remember(songs) { songs.sumOf { it.durationText.durationMillis() / 1_000L } }
    val coverUrl = collection.thumbnailUrl ?: songs.firstOrNull()?.thumbnailUrl
    val playlistHeaderAmbience by DesktopArtworkAmbienceSettings.playlistHeaderEnabled.collectAsState()
    val releaseCoverDepthEnabled by DesktopArtworkAmbienceSettings.releaseCoverDepthEnabled.collectAsState()
    val releaseCoverDepthStyle = desktopReleaseCoverDepthStyle(
        enabled = releaseCoverDepthEnabled,
        isDark = DesktopTheme.isDark,
    )
    val isReleaseCollection = collection.type == BrowseType.PLAYLIST || collection.type == BrowseType.ALBUM
    val showHeaderAmbience = !isReleaseCollection || playlistHeaderAmbience
    val coverPalette = if (showHeaderAmbience) rememberArtworkColors(coverUrl) else null
    val glowColor = if (isReleaseCollection) {
        collectionReleaseAmbienceColor(
            artworkColors = coverPalette?.colors.orEmpty(),
            fallback = Color(0xFFC45F3F),
            background = MaterialTheme.colorScheme.background,
        )
    } else {
        // Preserve the original artwork aura for artists and other collection pages.
        collectionAmbienceColor(
            artworkColors = coverPalette?.colors.orEmpty(),
            fallback = DesktopAccent,
            background = MaterialTheme.colorScheme.background,
        )
    }
    val animatedGlowColor by animateColorAsState(
        targetValue = glowColor,
        animationSpec = tween(durationMillis = 620),
        label = "collection-header-artwork-ambience",
    )
    val metadata = desktopCollectionMetadataLine(
        typeLabel = typeLabel,
        genre = appleAlbumInfo?.genre,
        releaseYear = subtitleParts.firstOrNull { it.matches(Regex("\\d{4}")) },
        songCount = songs.size,
        duration = totalSeconds.takeIf { it > 0 }?.let(::formatCollectionDuration),
    )
    val collectionListState = remember(collection.browseId) { LazyListState() }
    val ambienceDensity = LocalDensity.current
    var collectionPageTopPx by remember(collection.browseId) { mutableStateOf(0f) }
    var collectionAmbienceEndPx by remember(collection.browseId) { mutableStateOf(0f) }
    // End the wash a little before the release header boundary so it does not wash the track list.
    val collectionAmbienceFallbackHeightPx = with(ambienceDensity) { 280.dp.toPx() }
    val collectionAmbienceBottomInsetPx = with(ambienceDensity) { 36.dp.toPx() }
    val collectionAmbienceHeightPx = collectionAmbienceEndPx.takeIf { it > 0f }
        ?: (collectionAmbienceFallbackHeightPx - collectionAmbienceBottomInsetPx).coerceAtLeast(1f)
    val collectionHeaderFadeColor = MaterialTheme.colorScheme.background
    val scrollbarTrackWidthPx = with(LocalDensity.current) { 18.dp.toPx() }
    val scrollbarVerticalInsetPx = with(LocalDensity.current) { 8.dp.toPx() }
    val scrollbarMinimumThumbHeightPx = with(LocalDensity.current) { 24.dp.toPx() }
    DesktopPageScaffold(contentPadding) {
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { collectionPageTopPx = it.positionInRoot().y }
                // A quick click on the empty scrollbar track moves one viewport. The native
                // scrollbar still owns presses on its thumb, so dragging remains unchanged.
                .pointerInput(
                    collectionListState,
                    scrollbarTrackWidthPx,
                    scrollbarVerticalInsetPx,
                    scrollbarMinimumThumbHeightPx,
                ) {
                    coroutineScope {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull() ?: continue
                                // Only a quick primary-button click pages the list. Middle-click
                                // autoscroll and right-click/context actions pass through untouched.
                                if (event.type != PointerEventType.Press || !event.buttons.isPrimaryPressed) {
                                    continue
                                }
                                val trackTop = scrollbarVerticalInsetPx
                                val trackBottom = size.height - scrollbarVerticalInsetPx
                                val onScrollbarTrack =
                                    change.position.x >= size.width - scrollbarTrackWidthPx &&
                                        change.position.y in trackTop..trackBottom
                                if (!onScrollbarTrack) continue

                                val layout = collectionListState.layoutInfo
                                val target = collectionScrollbarPageTargetIndex(
                                    totalItemCount = layout.totalItemsCount,
                                    firstVisibleItemIndex = collectionListState.firstVisibleItemIndex,
                                    visibleItemCount = layout.visibleItemsInfo.size,
                                    pointerY = change.position.y - trackTop,
                                    trackHeight = trackBottom - trackTop,
                                    minimumThumbHeight = scrollbarMinimumThumbHeightPx,
                                )
                                if (target != null) {
                                    change.consume()
                                    launch { collectionListState.animateScrollToItem(target) }
                                }
                            }
                        }
                    }
                },
        ) {
            if (isReleaseCollection && playlistHeaderAmbience) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(with(ambienceDensity) { collectionAmbienceHeightPx.toDp() })
                        .graphicsLayer {
                            // Follow the collection header while it scrolls; hide the wash once
                            // the header has left the first LazyColumn item.
                            translationY = playlistHeaderWashTranslationY(collectionListState.firstVisibleItemScrollOffset)
                            alpha = if (
                                shouldShowCollectionHeaderWash(
                                    collectionType = collection.type,
                                    enabled = playlistHeaderAmbience,
                                    firstVisibleItemIndex = collectionListState.firstVisibleItemIndex,
                                )
                            ) 1f else 0f
                        }
                        .drawWithContent {
                            // One broad horizontal artwork-colour field, like the reference: it
                            // spans artwork and copy without creating isolated circular spotlights.
                            drawRect(
                                Brush.horizontalGradient(
                                    colorStops = collectionAmbienceHorizontalAlphaStops(DesktopTheme.isDark)
                                        .map { (position, alpha) ->
                                            position to animatedGlowColor.copy(alpha = alpha)
                                        }
                                        .toTypedArray(),
                                ),
                            )
                            // Fade the wash back to the page surface at the header's lower edge.
                            // This cover is limited to the measured header height; nothing extends
                            // into the first tracks.
                            drawRect(
                                Brush.verticalGradient(
                                    colorStops = collectionAmbienceFadeStops(collectionHeaderFadeColor),
                                    startY = 0f,
                                    endY = size.height * COLLECTION_AMBIENCE_FADE_END_FRACTION,
                                ),
                            )
                            drawContent()
                        },
                )
            }
            LazyColumn(
                state = collectionListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 12.dp)
                    .pointerInput(collectionListState) {
                        coroutineScope {
                            var autoScrollSpeed = 0f
                            val autoScrollJob = launch {
                                while (isActive) {
                                    val speed = autoScrollSpeed
                                    if (speed != 0f) collectionListState.scrollBy(speed)
                                    delay(16L)
                                }
                            }
                            try {
                                awaitPointerEventScope {
                                    var middleButtonDown = false
                                    var anchorY = 0f
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull() ?: continue
                                        val middlePressed = event.buttons.isTertiaryPressed
                                        when {
                                            event.type == PointerEventType.Press && middlePressed -> {
                                                middleButtonDown = true
                                                anchorY = change.position.y
                                                autoScrollSpeed = 0f
                                                change.consume()
                                            }
                                            middleButtonDown && middlePressed && event.type == PointerEventType.Move -> {
                                                // Move the cursor away from the middle-click anchor to set
                                                // direction and speed; scrolling continues while held.
                                                autoScrollSpeed = ((change.position.y - anchorY) * 0.06f)
                                                    .coerceIn(-32f, 32f)
                                                change.consume()
                                            }
                                            !middlePressed -> {
                                                middleButtonDown = false
                                                autoScrollSpeed = 0f
                                            }
                                        }
                                    }
                                }
                            } finally {
                                autoScrollSpeed = 0f
                                autoScrollJob.cancel()
                            }
                        }
                    }
                    .desktopTopScrollFade(collectionListState),
                contentPadding = pagePadding(
                    start = DesktopPageGutter,
                    top = DesktopPageGutter,
                    end = DesktopPageGutter,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
            item {
                // A compact web-player-scale detail header for BOTH albums and playlists.
                // Preserve the app's font family, theme, artwork renderer and menu behavior.
                val compactCollectionHeader =
                    collection.type == BrowseType.PLAYLIST || collection.type == BrowseType.ALBUM
                BoxWithConstraints(
                    Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            if (isReleaseCollection) {
                                val headerBottomInPagePx =
                                    coordinates.positionInRoot().y + coordinates.size.height - collectionPageTopPx
                                collectionAmbienceEndPx = collectionAmbienceExtentPx(
                                    headerBottomInPagePx = headerBottomInPagePx,
                                    scrollOffsetPx = collectionListState.firstVisibleItemScrollOffset,
                                    fallbackHeightPx = collectionAmbienceFallbackHeightPx,
                                    bottomInsetPx = collectionAmbienceBottomInsetPx,
                                )
                            }
                        }
                        .padding(
                            start = 0.dp,
                            top = if (compactCollectionHeader) 4.dp else 0.dp,
                            bottom = if (compactCollectionHeader) 24.dp else 36.dp,
                        ),
                ) {
                    // Keep web-inspired proportions readable without assuming a screenshot scale.
                    // Move the actions below the header at narrow window widths.
                    val stacked = compactCollectionHeader && maxWidth < 520.dp
                    val showPlaylistStatisticsButton =
                        compactCollectionHeader && collection.type == BrowseType.PLAYLIST &&
                            songs.isNotEmpty() && shouldShowDesktopPlaylistStatistics(maxWidth.value)
                    val playlistStatisticsComplete = collection.continuation == null && !loadingMore
                    val releaseMetrics = desktopReleaseHeaderMetrics(maxWidth.value, stacked)
                    val artworkSize = if (compactCollectionHeader) releaseMetrics.artworkSizeDp.dp else 286.dp
                    // The services hang motion artwork off the release, so a page for one asks for
                    // it directly rather than picking a track and hoping it sits on the right
                    // edition.
                    val albumCanvas by produceState<DesktopCanvasArtwork?>(null, collection.title, animatedCanvas) {
                        value = if (!animatedCanvas) {
                            null
                        } else {
                            withContext(Dispatchers.IO) {
                                DesktopCanvasClient.lookupAlbum(
                                    collection.title,
                                    songs.firstOrNull()?.artist.orEmpty(),
                                )
                            }
                        }
                    }
                    val artworkShape = RoundedCornerShape(10.dp)
                    val artworkHoverInteraction = remember(collection.browseId) { MutableInteractionSource() }
                    val artworkHovered by artworkHoverInteraction.collectIsHoveredAsState()
                    val artworkScale by animateFloatAsState(
                        targetValue = if (collection.type == BrowseType.PLAYLIST && artworkHovered) 1.025f else 1f,
                        animationSpec = tween(durationMillis = 180),
                        label = "playlist-cover-hover-scale",
                    )
                    val canEditPlaylistArtwork =
                        playlistAuthorDataAuth.isConfigured() &&
                            collection.type == BrowseType.PLAYLIST &&
                            collection.owned == true &&
                            collection.browseId.startsWith("VL") &&
                            collection.playlistId.isNotBlank()
                    val artwork: @Composable () -> Unit = {
                        Box(
                            Modifier
                                .size(artworkSize)
                                .hoverable(artworkHoverInteraction)
                                .graphicsLayer {
                                    scaleX = artworkScale
                                    scaleY = artworkScale
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            val showCoverAura = showHeaderAmbience &&
                                collection.type != BrowseType.PLAYLIST &&
                                collection.type != BrowseType.ALBUM
                            val showReleaseCoverDepth = compactCollectionHeader && releaseCoverDepthStyle.enabled
                            if (showCoverAura) {
                                // Albums and playlists share the broader scroll-following wash behind
                                // the complete release header; other collection types keep their local aura.
                                Box(
                                    Modifier
                                        .requiredSize(artworkSize + 56.dp)
                                        .offset(y = 8.dp)
                                        .background(
                                            Brush.radialGradient(
                                                0.0f to animatedGlowColor.copy(alpha = 0.28f),
                                                0.62f to animatedGlowColor.copy(alpha = 0.10f),
                                                1.0f to Color.Transparent,
                                            ),
                                        ),
                                )
                                // Keep the blurred cover echo local to non-release collection headers.
                                Box(
                                    Modifier
                                        .requiredSize(artworkSize + 128.dp)
                                        .offset(y = 10.dp)
                                        .blur(24.dp, BlurredEdgeTreatment.Unbounded)
                                        .graphicsLayer { alpha = 0.44f },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    DesktopArtwork(
                                        coverUrl,
                                        Modifier.size(artworkSize * 0.95f),
                                    )
                                }
                            }
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .shadow(
                                        elevation = when {
                                            showCoverAura -> 20.dp
                                            collection.type == BrowseType.PLAYLIST && artworkHovered -> 17.dp
                                            collection.type == BrowseType.PLAYLIST -> 6.dp
                                            showReleaseCoverDepth -> releaseCoverDepthStyle.elevationDp.dp
                                            else -> 0.dp
                                        },
                                        shape = artworkShape,
                                        clip = false,
                                        ambientColor = when {
                                            showCoverAura -> animatedGlowColor.copy(alpha = 0.45f)
                                            collection.type == BrowseType.PLAYLIST -> animatedGlowColor.copy(
                                                alpha = if (artworkHovered) 0.48f else 0.20f,
                                            )
                                            showReleaseCoverDepth -> Color.Black.copy(alpha = releaseCoverDepthStyle.ambientAlpha)
                                            else -> Color.Transparent
                                        },
                                        spotColor = when {
                                            showCoverAura -> animatedGlowColor.copy(alpha = 0.45f)
                                            collection.type == BrowseType.PLAYLIST -> animatedGlowColor.copy(
                                                alpha = if (artworkHovered) 0.52f else 0.24f,
                                            )
                                            showReleaseCoverDepth -> Color.Black.copy(alpha = releaseCoverDepthStyle.spotAlpha)
                                            else -> Color.Transparent
                                        },
                                    )
                                    .clip(artworkShape),
                            ) {
                                DesktopArtwork(
                                    coverUrl,
                                    Modifier.fillMaxSize(),
                                )
                                albumCanvas?.let {
                                    DesktopCanvasView(it.url, Modifier.fillMaxSize(), fallbackUrl = it.fallbackUrl)
                                }
                            }
                            if (canEditPlaylistArtwork && artworkHovered) {
                                Row(
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 10.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.Black.copy(alpha = 0.76f))
                                        .clickable { playlistArtworkDialogOpen = true }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        DesktopIcons.Actions.Edit,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        "Change cover",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                    val hasHeaderIdentity =
                        (collection.type == BrowseType.PLAYLIST && collection.collaborative) ||
                            playlistAuthorName != null ||
                            (collection.type == BrowseType.ALBUM && albumArtistName.isNotBlank()) ||
                            displayCredit.isNotBlank()
                    val identity: @Composable () -> Unit = {
                        Column {
                            if (collection.type == BrowseType.PLAYLIST && collection.collaborative) {
                                Text(
                                    "Collaborative playlist",
                                    color = DesktopSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            } else if (playlistAuthorName != null) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable(
                                            enabled = !resolvingPlaylistAuthor &&
                                                (playlistAuthorBrowseId != null || canResolvePlaylistAuthorHandle),
                                            onClick = ::openPlaylistAuthor,
                                        )
                                        .padding(vertical = 3.dp, horizontal = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier
                                            .size(if (compactCollectionHeader) 28.dp else 34.dp)
                                            .clip(CircleShape)
                                            .background(DesktopForeground.copy(alpha = 0.10f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!playlistAuthorAvatar.isNullOrBlank()) {
                                            DesktopArtwork(
                                                playlistAuthorAvatar,
                                                Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop,
                                            )
                                        } else {
                                            Text(
                                                playlistAuthorName.take(1).uppercase(),
                                                color = DesktopForeground,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(9.dp))
                                    Text(
                                        playlistAuthorName,
                                        color = DesktopAccent,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (resolvingPlaylistAuthor) {
                                        Spacer(Modifier.width(8.dp))
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            color = DesktopAccent,
                                            strokeWidth = 1.5.dp,
                                        )
                                    }
                                }
                            }
                            if (collection.type == BrowseType.ALBUM && albumArtistName.isNotBlank()) {
                                Spacer(Modifier.height(if (compactCollectionHeader) 4.dp else 6.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(28.dp))
                                        .clickable(enabled = albumArtistBrowseId != null) {
                                            albumArtistBrowseId?.let { id ->
                                                onOpenArtist(id, albumArtistName)
                                            }
                                        }
                                        .padding(horizontal = 2.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (compactCollectionHeader) 34.dp else 46.dp)
                                            .clip(CircleShape)
                                            .background(DesktopForeground.copy(alpha = 0.10f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val artistImage = appleAlbumArtistArt?.portraitUrl
                                            ?: appleAlbumArtistArt?.heroUrl
                                        if (!artistImage.isNullOrBlank()) {
                                            DesktopArtwork(
                                                artistImage,
                                                Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop,
                                            )
                                        } else {
                                            Text(
                                                albumArtistName.take(1).uppercase(),
                                                color = DesktopForeground,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(verticalArrangement = Arrangement.Center) {
                                        Text(
                                            albumArtistName,
                                            color = DesktopAccent,
                                            style = if (compactCollectionHeader) {
                                                MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = if (stacked) 16.sp else 19.sp,
                                                    lineHeight = if (stacked) 21.sp else 24.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            } else MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            "Artist",
                                            color = DesktopSecondary,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            } else if (displayCredit.isNotBlank()) {
                                Spacer(Modifier.height(if (compactCollectionHeader) 4.dp else 6.dp))
                                Text(
                                    displayCredit,
                                    color = DesktopAccent,
                                    style = if (compactCollectionHeader) {
                                        MaterialTheme.typography.titleMedium.copy(
                                            fontSize = if (stacked) 16.sp else 20.sp,
                                            lineHeight = if (stacked) 22.sp else 25.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    } else MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    val headline: @Composable () -> Unit = {
                        Column {
                            // Album/playlist type remains in the metadata line; don't duplicate
                            // the large eyebrow above the compact title.
                            if (!compactCollectionHeader) {
                                Text(
                                    typeLabel.uppercase(),
                                    color = DesktopSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp,
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            Text(
                                collection.title,
                                style = if (compactCollectionHeader) {
                                    MaterialTheme.typography.titleMedium.copy(
                                        fontSize = releaseMetrics.titleFontSizeSp.sp,
                                        lineHeight = releaseMetrics.titleLineHeightSp.sp,
                                    )
                                } else MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!compactCollectionHeader) {
                                identity()
                            }
                            if (metadata.isNotBlank()) {
                                Spacer(Modifier.height(if (compactCollectionHeader) 6.dp else 8.dp))
                                Text(
                                    metadata,
                                    color = DesktopSecondary,
                                    style = if (compactCollectionHeader) {
                                        MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
                                    } else MaterialTheme.typography.bodySmall,
                                    maxLines = if (stacked) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (compactCollectionHeader && hasHeaderIdentity) {
                                Spacer(Modifier.height(6.dp))
                                identity()
                            }
                        }
                    }
                    val description = collection.description?.trim()?.takeIf { it.isNotBlank() }
                    val releaseDescriptionAccent = DESKTOP_APPLE_MUSIC_RED
                    val blurb: @Composable () -> Unit = {
                        if (description != null) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    description,
                                    color = if (isReleaseCollection) {
                                        releaseDescriptionAccent
                                    } else {
                                        DesktopForeground.copy(alpha = 0.84f)
                                    },
                                    style = if (isReleaseCollection) {
                                        desktopReleaseDescriptionStyle(MaterialTheme.typography.bodyMedium)
                                    } else {
                                        MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.Normal,
                                        )
                                    },
                                    maxLines = if (descriptionExpanded) Int.MAX_VALUE else 3,
                                    overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { layout ->
                                        // Keep the collapsed overflow measurement while expanded so
                                        // the "Show less" affordance remains visible.
                                        if (!descriptionExpanded) {
                                            descriptionHasOverflow = layout.hasVisualOverflow
                                        }
                                    },
                                )
                                if (descriptionHasOverflow || descriptionExpanded) {
                                    TextButton(
                                        onClick = { descriptionExpanded = !descriptionExpanded },
                                        contentPadding = PaddingValues(
                                            horizontal = 0.dp,
                                            vertical = 0.dp,
                                        ),
                                    ) {
                                        Text(
                                            if (descriptionExpanded) {
                                                DesktopStrings["show_less", "Show less"]
                                            } else {
                                                DesktopStrings["read_more", "Read more"]
                                            },
                                            color = if (isReleaseCollection) releaseDescriptionAccent else DesktopAccent,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    val buttonSize = if (compactCollectionHeader) releaseMetrics.actionSizeDp.dp else 50.dp
                    val collectionActionIconTint = desktopCollectionActionIconTint(
                        LocalDesktopAccentMode.current,
                        DesktopForeground,
                    )
                    val primaryActions: @Composable (Modifier) -> Unit = { primaryModifier ->
                            if (!reorderMode) {
                                Row(
                                    modifier = primaryModifier,
                                    horizontalArrangement = Arrangement.spacedBy(if (compactCollectionHeader) 8.dp else 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DesktopCircleButton(
                                        BitChordIcons.Shuffle,
                                        DesktopStrings["shuffle", "Shuffle"],
                                        onClick = { if (playableSongs.isNotEmpty()) onShuffle(playableSongs) },
                                        size = buttonSize,
                                         iconTint = collectionActionIconTint,
                                    )
                                    DesktopPlayPill(
                                        label = DesktopStrings["play", "Play"],
                                        onClick = {
                                            val visibleSongs = shownSongs.map { it.value }.filter(Song::isAvailable)
                                            if (visibleSongs.isNotEmpty()) onPlaySongs(visibleSongs, 0)
                                        },
                                        iconOnly = !compactCollectionHeader,
                                        size = buttonSize,
                                        compact = compactCollectionHeader,
                                    )
                                    if (playableSongs.isNotEmpty()) {
                                        DesktopCircleButton(
                                            BitChordIcons.Download,
                                            DesktopStrings["download", "Download"],
                                            onClick = { onDownloadAll(playableSongs) },
                                            size = buttonSize,
                                             iconTint = collectionActionIconTint,
                                        )
                                    }
                                }
                            }
                    }
                    // Keep the original Shuffle / Search / More handlers and menu anchor.
                    // Scale only the compact header controls; other screens stay untouched.
                    val actions: @Composable (Modifier, Boolean, Boolean) -> Unit = { actionsModifier, alignToEnd, includePrimary ->
                        Row(
                            modifier = actionsModifier,
                            horizontalArrangement = if (alignToEnd) Arrangement.End else Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (includePrimary) primaryActions(Modifier)

                            if (includePrimary) {
                                if (alignToEnd) {
                                    if (!reorderMode) Spacer(Modifier.width(12.dp))
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(if (compactCollectionHeader) 8.dp else 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!reorderMode && collection.type == BrowseType.PLAYLIST && unavailableTrackCount > 0) {
                                    TextButton(
                                        onClick = { showUnavailableTracks = !showUnavailableTracks },
                                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            if (showUnavailableTracks) {
                                                "Hide unavailable ($unavailableTrackCount)"
                                            } else {
                                                "Show unavailable ($unavailableTrackCount)"
                                            },
                                            color = DesktopSecondary,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                                if (
                                    !reorderMode &&
                                    collection.type == BrowseType.PLAYLIST &&
                                    (resolvedLibraryState != null || libraryStateLoading)
                                ) {
                                    TextButton(
                                        onClick = ::toggleCollectionLibrarySaved,
                                        enabled = !libraryActionBusy && resolvedLibraryState != null,
                                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                                    ) {
                                        if (libraryStateLoading && resolvedLibraryState == null) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "Checking library…",
                                                color = DesktopSecondary,
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        } else {
                                            Icon(
                                                if (resolvedLibraryState?.saved == true) DesktopIcons.Actions.RemoveCircle else DesktopIcons.Actions.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                if (resolvedLibraryState?.saved == true) "Remove from library" else "Add to library",
                                                color = DesktopSecondary,
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }
                                if (!reorderMode && collection.type == BrowseType.PLAYLIST && songs.isNotEmpty()) {
                                    Box {
                                        TextButton(
                                            onClick = { sortMenuOpen = true },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                when {
                                                    sortMode == "title-asc" -> "A–Z"
                                                    sortMode == "title-desc" -> "Z–A"
                                                    serverSortMode == PlaylistVideoOrder.NEWEST_FIRST -> "Newest"
                                                    serverSortMode == PlaylistVideoOrder.NEWEST_LAST -> "Oldest"
                                                    serverSortMode == PlaylistVideoOrder.MANUAL_NEWEST_FIRST -> "Manual Newest"
                                                    serverSortMode == PlaylistVideoOrder.MANUAL_OLDEST_FIRST -> "Manual Oldest"
                                                    serverSortMode == PlaylistVideoOrder.MANUAL -> "Manual"
                                                    else -> "Sort"
                                                },
                                                color = DesktopSecondary,
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = sortMenuOpen,
                                            onDismissRequest = { sortMenuOpen = false },
                                        ) {
                                            if (collection.owned == true) {
                                                DropdownMenuItem(
                                                    text = { Text("Added: newest first") },
                                                    onClick = {
                                                        sortMode = "default"
                                                        sortMenuOpen = false
                                                        onSetPlaylistVideoOrder(PlaylistVideoOrder.NEWEST_FIRST)
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Added: oldest first") },
                                                    onClick = {
                                                        sortMode = "default"
                                                        sortMenuOpen = false
                                                        onSetPlaylistVideoOrder(PlaylistVideoOrder.NEWEST_LAST)
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Manual order · keep saved arrangement") },
                                                    onClick = {
                                                        sortMode = "default"
                                                        sortMenuOpen = false
                                                        onSetPlaylistVideoOrder(PlaylistVideoOrder.MANUAL)
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Manual Newest") },
                                                    onClick = {
                                                        sortMode = "default"
                                                        sortMenuOpen = false
                                                        onSetManualPlaylistOrderFromNewestFirst()
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Manual Oldest") },
                                                    onClick = {
                                                        sortMode = "default"
                                                        sortMenuOpen = false
                                                        onSetManualPlaylistOrderFromOldestFirst()
                                                    },
                                                )
                                            } else {
                                                DropdownMenuItem(
                                                    text = { Text("Default order") },
                                                    onClick = {
                                                        sortMode = "default"
                                                        sortMenuOpen = false
                                                    },
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text("Title (A–Z)") },
                                                onClick = {
                                                    sortMode = "title-asc"
                                                    sortMenuOpen = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Title (Z–A)") },
                                                onClick = {
                                                    sortMode = "title-desc"
                                                    sortMenuOpen = false
                                                },
                                            )
                                        }
                                    }
                                }
                                if (!reorderMode) {
                                    DesktopCircleButton(
                                        if (searching) DesktopIcons.Actions.Close else BitChordIcons.Search,
                                        if (searching) DesktopStrings["close_search", "Close search"] else DesktopStrings["search_this_list", "Search this list"],
                                        onClick = {
                                            searching = !searching
                                            if (!searching) listQuery = ""
                                        },
                                        size = buttonSize,
                                    )
                                }
                                if (!reorderMode && showPlaylistStatisticsButton) {
                                    DesktopPlaylistStatisticsPill(
                                        songs = songs,
                                        isComplete = playlistStatisticsComplete,
                                    )
                                }
                                if (!reorderMode) Box {
                                    DesktopCircleButton(
                                        DesktopIcons.Actions.More,
                                        DesktopStrings["more", "More"],
                                        onClick = { moreOpen = true },
                                        size = buttonSize,
                                    )
                                if (moreOpen) {
                                    DesktopCollectionContextMenu(
                                        actions = DesktopCollectionMenuActions(
                                            onShuffle = { onShuffle(songs) },
                                            onFind = {
                                                searching = !searching
                                                if (!searching) listQuery = ""
                                            },
                                            onFindDuplicates = if (collection.type == BrowseType.PLAYLIST) {
                                                {
                                                    if (collection.continuation != null || loadingMore) {
                                                        DesktopPlayerHost.showMessage(
                                                            "Wait for the playlist to finish loading before checking duplicates.",
                                                        )
                                                    } else {
                                                        duplicateScanRequested = true
                                                        duplicateDialogOpen = true
                                                    }
                                                }
                                            } else null,
                                            onShowHistory = if (collection.type == BrowseType.PLAYLIST && collection.owned == true) {
                                                {
                                                    refreshPlaylistHistory()
                                                    historyError = null
                                                    historyDialogOpen = true
                                                }
                                            } else null,
                                            onStartMix = playableSongs.firstOrNull()?.let { seed ->
                                                { onStartMix(seed) }
                                            },
                                            onPlayNext = playableSongs.takeIf(List<Song>::isNotEmpty)?.let { queue ->
                                                { onQueueSongs(queue, true) }
                                            },
                                            onAddToQueue = playableSongs.takeIf(List<Song>::isNotEmpty)?.let { queue ->
                                                { onQueueSongs(queue, false) }
                                            },
                                            onDownloadAll = playableSongs.takeIf(List<Song>::isNotEmpty)?.let { ready ->
                                                { onDownloadAll(ready) }
                                            },
                                            playlistProgress = playlistDownload?.let { record ->
                                                offlineProgress(record.songs, downloadedIds, downloadInProgress)
                                            },
                                            playlistStale = playlistStale,
                                            onRemovePlaylistDownload = onRemovePlaylistDownload,
                                            onExportJson = if (collection.type == BrowseType.PLAYLIST) {
                                                { exportPlaylist(DesktopPlaylistExport.Format.JSON) }
                                            } else null,
                                            onExportCsv = if (collection.type == BrowseType.PLAYLIST) {
                                                { exportPlaylist(DesktopPlaylistExport.Format.CSV) }
                                            } else null,
                                            onShare = onShare,
                                            onSaveToLibrary = resolvedLibraryState?.let { { toggleCollectionLibrarySaved() } },
                                            savedToLibrary = resolvedLibraryState?.saved == true,
                                            onPin = if (collection.type == BrowseType.PLAYLIST && !activeAccount?.accountId.isNullOrBlank()) {
                                                { DesktopAppUiHost.toggleRemotePin(activeAccount!!.accountId, collection.browseId) }
                                            } else null,
                                            pinned = collection.browseId in pinnedIds,
                                            onRename = onRename,
                                            onDelete = onDelete,
                                        ),
                                        onDismiss = { moreOpen = false },
                                    )
                                }
                            }
                        }
                        }
                    }
                    // Keep a fixed description viewport: expanding long provider copy scrolls
                    // inside it instead of moving the collection controls.
                    val headerDescriptionScrollState = rememberScrollState()
                    if (stacked) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                artwork()
                                Column(
                                    modifier = Modifier.weight(1f).height(artworkSize),
                                    verticalArrangement = Arrangement.Top,
                                ) {
                                    headline()
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .verticalScroll(headerDescriptionScrollState),
                            ) {
                                if (description != null) blurb()
                            }
                            Spacer(Modifier.height(6.dp))
                            primaryActions(Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            actions(Modifier.fillMaxWidth(), true, false)
                        }
                    } else {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = if (compactCollectionHeader) Alignment.Top else Alignment.CenterVertically,
                        ) {
                            artwork()
                            Spacer(Modifier.width(if (compactCollectionHeader) 26.dp else 30.dp))
                            if (compactCollectionHeader) {
                                Column(
                                    modifier = Modifier.weight(1f).height(artworkSize),
                                    verticalArrangement = Arrangement.Top,
                                ) {
                                    headline()
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(72.dp)
                                            .verticalScroll(headerDescriptionScrollState),
                                    ) {
                                        if (description != null) blurb()
                                    }
                                    Spacer(Modifier.weight(1f))
                                    // Primary actions stay at the bottom of the same fixed-height
                                    // column for playlists with/without descriptions or creator names.
                                    actions(Modifier.fillMaxWidth(), false, true)
                                }
                            } else {
                                Column(Modifier.weight(1f)) {
                                    headline()
                                    Spacer(Modifier.height(24.dp))
                                    actions(Modifier.fillMaxWidth(), false, true)
                                }
                            }
                        }
                    }
                }
            }
            if (searching && !reorderMode) {
                item(key = "collection-search") {
                    DesktopSearchField(
                        query = listQuery,
                        onQueryChange = { listQuery = it },
                        onSearch = {},
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        placeholder = DesktopStrings["search_this_list", "Search this list"],
                    )
                }
            }
            searchStatus?.let { message ->
                item(key = "collection-search-status") {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = DesktopSecondary,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    )
                }
            }
            if (reorderMode) {
                item(key = "playlist-reorder-instruction") {
                    Text(
                        "Drag a track up or down to change the playlist order. Click to play.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DesktopSecondary,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    )
                }
            }
            reorderError?.let { message ->
                item(key = "playlist-reorder-error") {
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = DesktopSecondary,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    )
                }
            }
            if (
                collection.type == BrowseType.PLAYLIST &&
                selectedTracks.isNotEmpty()
            ) {
                item(key = "playlist-selection-toolbar") {
                    DesktopSelectionToolbarFrame(
                        selectedCount = selectedTracks.size,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        DesktopSelectionToolbarButton(
                            "Play selected songs",
                            { onPlaySongs(playableSelectedTracks, 0) },
                            size = 32.dp,
                            accented = true,
                        ) {
                            Icon(DesktopIcons.Player.Play, null, tint = DesktopAccent, modifier = Modifier.size(17.dp))
                        }
                        DesktopSelectionToolbarButton("Play selected songs next", { onQueueSongs(playableSelectedTracks, true) }, size = 32.dp) {
                            Icon(DesktopIcons.Actions.PlayNext, null, tint = DesktopForeground, modifier = Modifier.size(17.dp))
                        }
                        DesktopSelectionToolbarButton("Add selected songs to queue", { onQueueSongs(playableSelectedTracks, false) }, size = 32.dp) {
                            Icon(DesktopIcons.Player.Queue, null, tint = DesktopForeground, modifier = Modifier.size(17.dp))
                        }
                        DesktopSelectionToolbarDivider()
                        DesktopSelectionToolbarButton("Add selected songs to a playlist", { onAddSongsToPlaylist(playableSelectedTracks) }, size = 32.dp) {
                            Icon(DesktopIcons.Actions.AddToPlaylist, null, tint = DesktopForeground, modifier = Modifier.size(17.dp))
                        }
                        DesktopSelectionToolbarButton(
                            "Download selected songs",
                            {
                                playableSelectedTracks
                                    .filter { DesktopSearchClient.isVideoId(it.videoId) && it.unresolvedSpotifyTrack() == null }
                                    .distinctBy(Song::videoId)
                                    .forEach(onDownload)
                            },
                            size = 32.dp,
                        ) {
                            Icon(DesktopIcons.Actions.Download, null, tint = DesktopForeground, modifier = Modifier.size(17.dp))
                        }
                        if (onRemoveSongsFromPlaylist != null && selectedTracks.all { it.setVideoId != null }) {
                            DesktopSelectionToolbarButton(
                                "Remove selected songs from playlist",
                                { onRemoveSongsFromPlaylist(selectedTracks) },
                                size = 32.dp,
                                destructive = true,
                            ) {
                                Icon(DesktopIcons.Actions.RemoveFromPlaylist, null, tint = DesktopDestructive, modifier = Modifier.size(17.dp))
                            }
                        }
                        DesktopSelectionToolbarDivider()
                        DesktopSelectionToolbarButton("Clear song selection", DesktopSongSelection::clear, size = 32.dp) {
                            Icon(DesktopIcons.Actions.Close, null, tint = DesktopSecondary, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }

            if (collection.type == BrowseType.PLAYLIST) {
                item(key = "playlist-track-table-header") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!reorderMode) Spacer(Modifier.width(38.dp))
                        Text(
                            "#",
                            Modifier.width(28.dp),
                            color = DesktopSecondary,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.width(68.dp))
                        Text(
                            "Title",
                            Modifier.weight(0.42f),
                            color = DesktopSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Text(
                            "Album",
                            Modifier.weight(0.25f).padding(horizontal = 8.dp),
                            color = DesktopSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        val addedIndicator = desktopPlaylistAddedSortIndicator(serverSortMode)
                        TextButton(
                            onClick = {
                                sortMode = "default"
                                if (serverSortMode == PlaylistVideoOrder.NEWEST_FIRST) {
                                    onSetManualPlaylistOrderFromNewestFirst()
                                } else {
                                    onSetPlaylistVideoOrder(nextDesktopPlaylistAddedSort(serverSortMode))
                                }
                            },
                            enabled = collection.owned == true,
                            modifier = Modifier.weight(0.18f).padding(horizontal = 4.dp),
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                        ) {
                            Text(
                                "Date added" + (addedIndicator?.let { " $it" } ?: ""),
                                color = DesktopSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                        Text(
                            "Duration",
                            Modifier.width(58.dp),
                            color = DesktopSecondary,
                            fontSize = 10.sp,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(if (collection.owned == true) 170.dp else 136.dp))
                    }
                }
            }
            itemsIndexed(displayedSongs, key = { _, (index, song) ->
                song.setVideoId?.let { "playlist-entry-$it" } ?: "${song.videoId}-$index"
            }) { position, (index, song) ->
                val draggedSongs = if (DesktopSongSelection.isSelected(song)) {
                    DesktopSongSelection.selectedSongs
                } else {
                    listOf(song)
                }
                val dragOrigin = playlistDragSourceKind?.let { kind ->
                    createDesktopPlaylistDragSource(
                        kind = kind,
                        playlistId = collection.playlistId,
                        playlistTitle = collection.title,
                        sourceSongs = songs,
                        draggedSongs = draggedSongs,
                        anchorSong = song,
                        anchorIndex = index,
                    )
                }
                val dragModifier = if (reorderMode) {
                    Modifier
                } else if (dragOrigin != null) {
                    Modifier.desktopSongDragSource(draggedSongs, dragOrigin)
                } else {
                    LocalDesktopSongDragModifier.current(song)
                }
                Column(Modifier.fillMaxWidth()) {
                    if (inlinePlaylistReorderAvailable && reorderInsertionIndex == position) {
                        Box(
                            Modifier.fillMaxWidth().height(7.dp).padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(DesktopTheme.palette.navAccent),
                            )
                        }
                    }
                    DesktopCollectionSongRow(
                        // Striped by place on screen, not track number, so a filtered list still
                        // alternates.
                        striped = position % 2 == 1,
                        song = song,
                        dragModifier = dragModifier,
                        collectionType = collection.type,
                        ambiguousPlaylistTrack = song.videoId in duplicateVisiblePlaylistVideoIds,
                        liked = song.videoId in likedIds,
                        onClick = { _ ->
                            val availableRows = shownSongs.map { it.value }.filter(Song::isAvailable)
                            val startAt = availableRows.indexOf(song)
                            if (startAt >= 0) {
                                onPlaySongs(availableRows, startAt)
                            } else {
                                DesktopPlayerHost.showMessage(
                                    DesktopStrings["playlist_track_unavailable", "This track is unavailable"],
                                )
                            }
                        },
                        // Unavailable rows keep their playlist-removal action, but cannot be
                        // liked, downloaded, or added to another playlist.
                        onToggleLike = onToggleLike.takeUnless {
                            reorderMode || !song.isAvailable || song.unresolvedSpotifyTrack() != null
                        },
                        onDownload = onDownload.takeUnless {
                            reorderMode || !song.isAvailable || song.unresolvedSpotifyTrack() != null
                        },
                        onAddToPlaylist = onAddToPlaylist.takeUnless {
                            reorderMode || !song.isAvailable || song.unresolvedSpotifyTrack() != null
                        },
                        downloaded = song.videoId in downloadedIds,
                        downloadInProgress = song.videoId in downloadInProgress,
                        number = if (sortMode == "default") index + 1 else position + 1,
                        reorderable = inlinePlaylistReorderAvailable,
                        reorderIndex = position,
                        reorderItemCount = reorderVisibleIndices.size,
                        reorderVisibleIndices = reorderVisibleIndices,
                        onMove = ::movePlaylistSong,
                        onReorderInsertionIndexChanged = { reorderInsertionIndex = it },
                        onReorderDropped = ::savePlaylistReorder,
                        onReorderCancelled = ::restorePlaylistReorderDrag,
                        onOpenArtist = onOpenArtist,
                        onOpenAlbum = onOpenAlbum,
                        onRemove = onRemoveFromPlaylist?.takeIf { !reorderMode && song.setVideoId != null },
                        onFindReplacement = if (
                            !reorderMode &&
                            !song.isAvailable &&
                            collection.type == BrowseType.PLAYLIST &&
                            collection.owned == true &&
                            collection.browseId.startsWith("VL")
                        ) {
                            { replacementTarget = song }
                        } else null,
                        selected = !reorderMode && DesktopSongSelection.isSelected(song),
                        onSelectionClick = if (reorderMode) null else { control, shift ->
                            DesktopSongSelection.select(song, shownSongs.map { it.value }, control, shift)
                        },
                        onToggleSelection = if (reorderMode) null else {
                            { DesktopSongSelection.select(song, shownSongs.map { it.value }, control = true, shift = false) }
                        },
                        onContextMenu = onContextMenu.takeIf { song.isAvailable && !reorderMode },
                        // The direct remove control stays available on greyed-out playlist entries.
                        menu = if (reorderMode || !song.isAvailable) null else ({ songMenu(song, index) }),
                    )
                }
            }
            if (showPlaylistSuggestions) {
                item(key = "playlist-suggestions-heading") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            "Suggested for this playlist",
                            style = MaterialTheme.typography.titleMedium,
                            color = DesktopForeground,
                        )
                        Text(
                            "Music picked by YouTube Music",
                            style = MaterialTheme.typography.bodySmall,
                            color = DesktopSecondary,
                        )
                    }
                }
                suggestedAddError?.let { message ->
                    item(key = "playlist-suggestions-error") {
                        Text(
                            message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        )
                    }
                }
                itemsIndexed(
                    items = playlistSuggestions,
                    key = { _, song -> "playlist-suggestion-${song.videoId}" },
                ) { index, suggestion ->
                    val adding = suggestion.videoId in addingSuggestedSongIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onPlaySongs(playlistSuggestions, index) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DesktopArtwork(
                            suggestion.thumbnailUrl,
                            Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                suggestion.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DesktopForeground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                suggestion.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = DesktopSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (onAddSuggestedSong != null) {
                            DesktopToolbarButton(
                                onClick = { addSuggestedSong(suggestion) },
                                enabled = !adding,
                                size = 32.dp,
                            ) {
                                if (adding) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = DesktopAccent,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        DesktopIcons.Actions.AddToPlaylist,
                                        "Add to playlist",
                                        tint = DesktopForeground,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (collection.type == BrowseType.ALBUM && (songs.isNotEmpty() || appleAlbumInfo != null)) {
                item(key = "collection-album-footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        appleAlbumInfo?.releaseDate?.let { date ->
                            Text(
                                text = date,
                                style = MaterialTheme.typography.bodySmall,
                                color = DesktopSecondary,
                            )
                        }
                        if (songs.isNotEmpty()) {
                            val minutes = (totalSeconds / 60L).coerceAtLeast(1L)
                            Text(
                                text = "${songs.size} songs, $minutes minutes",
                                style = MaterialTheme.typography.bodySmall,
                                color = DesktopSecondary,
                            )
                        }
                        appleAlbumInfo?.copyright?.let { copy ->
                            Text(
                                text = copy,
                                style = MaterialTheme.typography.bodySmall,
                                color = DesktopSecondary,
                            )
                        }
                    }
                }
            }
            if (collection.continuation != null && !reorderMode) {
                // Pages are fetched automatically as the collection opens. Keep an explicit
                // retry action here for a failed continuation request.
                item(key = "collection-more") {
                    if (collection.type != BrowseType.PLAYLIST) {
                        // Albums and other browsable collections keep their original
                        // scroll-triggered pagination. Playlists load eagerly above.
                        LaunchedEffect(songs.size) { onLoadMore() }
                    }
                    Box(
                        Modifier.fillMaxWidth().height(72.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (loadingMore) {
                            CircularProgressIndicator(
                                color = DesktopAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            TextButton(onClick = onLoadMore) {
                                Text(if (collection.type == BrowseType.PLAYLIST) "Retry loading tracks" else "Load more tracks")
                            }
                        }
                    }
                }
            }
        }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(collectionListState),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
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
            activeUndoNotice?.let { entry ->
                val undoNoticeHasError = undoNoticeError != null
                val undoNoticeIsBusy = historyBusyId == entry.id
                val undoNoticeAccent = if (undoNoticeHasError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.inversePrimary
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 22.dp)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = undoNoticeAccent.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(16.dp),
                        ),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    tonalElevation = 4.dp,
                    shadowElevation = 10.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(undoNoticeAccent.copy(alpha = 0.14f))
                                .border(
                                    width = 1.dp,
                                    color = undoNoticeAccent.copy(alpha = 0.22f),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (undoNoticeIsBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = undoNoticeAccent,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = DesktopIcons.Actions.Undo,
                                    contentDescription = null,
                                    tint = undoNoticeAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = when {
                                    undoNoticeHasError -> "UNDO NEEDS ATTENTION"
                                    undoNoticeIsBusy -> "UNDOING CHANGE"
                                    else -> "UNDO AVAILABLE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = undoNoticeAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                entry.undoNoticeMessage(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            undoNoticeError?.let { message ->
                                Text(
                                    message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        TextButton(
                            enabled = historyBusyId == null,
                            onClick = { undoPlaylistHistoryEntry(entry) },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.inversePrimary,
                            ),
                        ) {
                            Text(if (undoNoticeIsBusy) "Undoing…" else "Undo")
                        }
                        TextButton(
                            enabled = historyBusyId == null,
                            onClick = {
                                DesktopPlaylistHistory.dismissNotice(entry.id)
                                undoNoticeError = null
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            ),
                        ) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }
    }
    if (duplicateDialogOpen) {
        DesktopPlaylistDuplicatesDialog(
            groups = duplicateGroups,
            canRemove = onRemoveSongsFromPlaylist != null,
            onDismiss = { duplicateDialogOpen = false },
            onRemove = { selected ->
                duplicateDialogOpen = false
                onRemoveSongsFromPlaylist?.invoke(selected)
            },
        )
    }
    if (historyDialogOpen) {
        DesktopPlaylistHistoryDialog(
            playlistTitle = collection.title,
            entries = historyEntries,
            busyEntryId = historyBusyId,
            error = historyError,
            onUndo = ::undoPlaylistHistoryEntry,
            onDelete = ::removePlaylistHistoryEntry,
            onDismiss = {
                historyDialogOpen = false
                historyError = null
            },
        )
    }
    replacementTarget?.let { target ->
        DesktopUnavailableTrackReplacementDialog(
            unavailableTrack = target,
            onDismissRequest = { replacementTarget = null },
            onReplace = { candidate -> replaceUnavailableTrack(target, candidate) },
        )
    }
    if (playlistArtworkDialogOpen) {
        DesktopPlaylistArtworkDialog(
            collection = collection,
            account = activeAccount,
            onDismiss = { playlistArtworkDialogOpen = false },
            onOpenIntegrations = onOpenIntegrations,
            onUploaded = {
                playlistArtworkDialogOpen = false
                onPlaylistArtworkChanged()
            },
        )
    }
}

/**
 * The width of a collection row's action cluster, fixed so the duration column lines up down the
 * table whichever rows can be removed.
 */
private fun collectionActionsWidth(hasRemove: Boolean, hasReplacement: Boolean): Dp =
    when {
        hasRemove && hasReplacement -> 204.dp
        hasRemove || hasReplacement -> 170.dp
        else -> 136.dp
    }

@Composable
private fun DesktopCollectionSongRow(
    song: Song,
    dragModifier: Modifier = Modifier,
    collectionType: BrowseType,
    ambiguousPlaylistTrack: Boolean = false,
    liked: Boolean,
    onClick: (Song) -> Unit,
    onToggleLike: ((Song) -> Unit)?,
    onDownload: ((Song) -> Unit)?,
    onAddToPlaylist: ((Song) -> Unit)?,
    downloaded: Boolean,
    downloadInProgress: Boolean,
    number: Int,
    reorderable: Boolean = false,
    reorderIndex: Int = number - 1,
    reorderItemCount: Int = 0,
    reorderVisibleIndices: List<Int> = emptyList(),
    onMove: (Int, Int) -> Unit = { _, _ -> },
    onReorderInsertionIndexChanged: (Int?) -> Unit = {},
    onReorderDropped: () -> Unit = {},
    onReorderCancelled: () -> Unit = {},
    onOpenArtist: (String, String) -> Unit = { _, _ -> },
    onOpenAlbum: (String) -> Unit = {},
    /** Every other row is shaded, so a wide row can be followed across to its buttons. */
    striped: Boolean,
    /** Takes this row out of the playlist being read. */
    onRemove: ((Song) -> Unit)? = null,
    /** Opens the manual, confidence-ranked replacement picker. */
    onFindReplacement: (() -> Unit)? = null,
    selected: Boolean = false,
    onSelectionClick: ((control: Boolean, shift: Boolean) -> Unit)? = null,
    onToggleSelection: (() -> Unit)? = null,
    onContextMenu: ((Song) -> Unit)? = null,
    menu: (@Composable (Song) -> Unit)? = null,
) {
    val rowHoverInteraction = remember { MutableInteractionSource() }
    val rowHovered by rowHoverInteraction.collectIsHoveredAsState()
    var measuredRowHeightPx by remember(song.setVideoId) { mutableStateOf(0f) }
    val currentReorderMove by rememberUpdatedState(onMove)
    val currentReorderIndex by rememberUpdatedState(reorderIndex)
    val currentReorderCount by rememberUpdatedState(reorderItemCount)
    val currentReorderVisibleIndices by rememberUpdatedState(reorderVisibleIndices)
    val currentReorderRowHeight by rememberUpdatedState(measuredRowHeightPx)
    val currentReorderInsertionIndexChanged by rememberUpdatedState(onReorderInsertionIndexChanged)
    val currentReorderDropped by rememberUpdatedState(onReorderDropped)
    val currentReorderCancelled by rememberUpdatedState(onReorderCancelled)
    val reorderGestureModifier = if (reorderable) {
        Modifier.pointerInput(song.setVideoId ?: song.videoId) {
            var activeIndex = currentReorderIndex
            var visibleIndices = currentReorderVisibleIndices.toList()
            var accumulatedOffsetPx = 0f
            var movedDuringGesture = false
            detectDragGestures(
                onDragStart = {
                    activeIndex = currentReorderIndex
                    visibleIndices = currentReorderVisibleIndices.toList()
                    accumulatedOffsetPx = 0f
                    movedDuringGesture = false
                    currentReorderInsertionIndexChanged(activeIndex)
                },
                onDragEnd = {
                    currentReorderInsertionIndexChanged(null)
                    if (movedDuringGesture) currentReorderDropped()
                },
                onDragCancel = {
                    currentReorderInsertionIndexChanged(null)
                    if (movedDuringGesture) currentReorderCancelled()
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val rowStepPx = currentReorderRowHeight.takeIf { it > 0f } ?: 56.dp.toPx()
                    val next = advanceDesktopPlaylistReorder(
                        currentIndex = activeIndex,
                        itemCount = currentReorderCount,
                        accumulatedOffsetPx = accumulatedOffsetPx + dragAmount.y,
                        rowStepPx = rowStepPx,
                    )
                    val mappedMoves = mapDesktopFilteredReorderMoves(visibleIndices, next.moves)
                    mappedMoves.moves.forEach { (from, to) -> currentReorderMove(from, to) }
                    visibleIndices = mappedMoves.visibleIndices
                    if (mappedMoves.moves.isNotEmpty()) movedDuringGesture = true
                    activeIndex = next.index
                    currentReorderInsertionIndexChanged(activeIndex)
                    accumulatedOffsetPx = next.remainingOffsetPx
                },
            )
        }
    } else {
        Modifier
    }
    Row(
        Modifier
            .fillMaxWidth()
            .onSizeChanged { measuredRowHeightPx = it.height.toFloat() }
            .hoverable(rowHoverInteraction)
            .clip(RoundedCornerShape(6.dp))
            .background(
                when {
                    selected -> DesktopTheme.palette.navAccent.copy(alpha = 0.18f)
                    striped -> DesktopForeground.copy(alpha = 0.04f)
                    else -> Color.Transparent
                },
            )
            .then(
                if (selected) Modifier.border(1.dp, DesktopTheme.palette.navAccent.copy(alpha = 0.52f), RoundedCornerShape(6.dp))
                else Modifier,
            )
            .then(if (reorderable) reorderGestureModifier else dragModifier)
            .desktopSongSelectionClick(
                onPlay = { onClick(song) },
                onSelect = { control, shift -> onSelectionClick?.invoke(control, shift) },
            )
            .contextClick(onContextMenu?.let { handler -> { handler(song) } })
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val nowPlayingState = LocalNowPlaying.current
        val nowPlaying = if (collectionType == BrowseType.PLAYLIST) {
            song.matchesPlaylistNowPlayingEntry(nowPlayingState.song, ambiguousPlaylistTrack)
        } else {
            song.isNowPlaying(nowPlayingState.song)
        }
        val accentMode = LocalDesktopAccentMode.current
        val reduceAnimation = LocalDesktopReduceAnimation.current
        val rowVisual = desktopPlaylistNowPlayingVisual(
            isPlaylist = collectionType == BrowseType.PLAYLIST,
            isCurrentEntry = nowPlaying,
            accentMode = accentMode,
            reduceAnimation = reduceAnimation,
            // Do not subscribe to the mutable playhead when motion is reduced.
            isActivelyAdvancing = !reduceAnimation &&
                collectionType == BrowseType.PLAYLIST &&
                nowPlaying && accentMode == DesktopAccentMode.APPLE_MUSIC_RED &&
                nowPlayingState.isActivelyAdvancing,
            currentTitleColor = DesktopForeground,
            inactiveTitleColor = DesktopForeground.copy(alpha = 0.75f),
        )
        if (onToggleSelection != null) {
            IconButton(
                onClick = onToggleSelection,
                modifier = Modifier.size(if (collectionType == BrowseType.PLAYLIST) 30.dp else 23.dp),
            ) {
                if (selected) {
                    Box(
                        Modifier.size(if (collectionType == BrowseType.PLAYLIST) 16.dp else 12.dp)
                            .clip(CircleShape)
                            .background(DesktopTheme.palette.navAccent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            DesktopIcons.Actions.CheckCircle,
                            "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(if (collectionType == BrowseType.PLAYLIST) 12.dp else 10.dp),
                        )
                    }
                } else {
                    Canvas(Modifier.size(if (collectionType == BrowseType.PLAYLIST) 17.dp else 12.dp)) {
                        drawCircle(
                            color = DesktopSecondary.copy(alpha = 0.72f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                }
            }
            Spacer(Modifier.width(if (collectionType == BrowseType.PLAYLIST) 8.dp else 6.dp))
        }
        if (rowVisual.showEqualizer) {
            DesktopPlaylistNowPlayingEqualizer(
                color = rowVisual.indicatorColor,
                animated = rowVisual.animateIndicator,
                accessibilityLabel = desktopPlaylistNowPlayingAccessibilityLabel(number),
            )
        } else {
            Text(
                number.toString(),
                Modifier.width(28.dp),
                color = DesktopSecondary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Spacer(Modifier.width(12.dp))
        // No sleeve on an album's rows.
        if (collectionType != BrowseType.ALBUM) {
            DesktopArtwork(
                song.thumbnailUrl,
                Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)),
                px = ROW_ART_PX,
                hoverMode = ArtworkHoverMode.DARKEN_AND_PLAY,
                hovered = rowHovered,
            )
            Spacer(Modifier.width(12.dp))
        }
        val artistBrowseId = song.artistId
            ?: song.artists.firstOrNull { !it.browseId.isNullOrBlank() }?.browseId
        val artistDisplayName = song.artists.firstOrNull { it.browseId == artistBrowseId }?.name
            ?: song.artist
        val artistLine = listOfNotNull(
            song.artist.takeIf(String::isNotBlank),
            song.viewCountText,
        ).joinToString(" · ")
        Column(
            Modifier.weight(0.42f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                song.title,
                color = rowVisual.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium,
            )
            if (collectionType == BrowseType.PLAYLIST) {
                Text(
                    artistLine,
                    Modifier.clickable(enabled = artistBrowseId != null) {
                        artistBrowseId?.let { onOpenArtist(it, artistDisplayName) }
                    },
                    color = if (artistBrowseId != null) DesktopAccent else DesktopSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!song.isAvailable) {
                Text(
                    DesktopStrings["playlist_track_unavailable", "Unavailable"],
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
        if (collectionType != BrowseType.PLAYLIST) {
            Box(
                Modifier
                    .weight(0.20f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    artistLine,
                    Modifier.clickable(enabled = artistBrowseId != null) {
                        artistBrowseId?.let { onOpenArtist(it, artistDisplayName) }
                    },
                    color = if (artistBrowseId != null) DesktopAccent else DesktopSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // Every row of an album is on that album; the column would only repeat the page's title.
        if (collectionType != BrowseType.ALBUM) {
            Box(
                Modifier
                    .weight(0.25f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    song.albumName ?: "—",
                    Modifier.clickable(enabled = song.albumId != null) {
                        song.albumId?.let(onOpenAlbum)
                    },
                    color = if (song.albumId != null) DesktopAccent else DesktopSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (collectionType == BrowseType.PLAYLIST) {
            Text(
                "—",
                Modifier.weight(0.18f).padding(horizontal = 8.dp),
                color = DesktopSecondary.copy(alpha = 0.72f),
                fontSize = 11.sp,
                maxLines = 1,
            )
        }
        Text(
            song.durationText ?: "—",
            Modifier.width(58.dp),
            color = DesktopSecondary,
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodySmall,
        )
        Row(
            Modifier.width(collectionActionsWidth(onRemove != null, onFindReplacement != null)),
            horizontalArrangement = Arrangement.End,
        ) {
            onRemove?.let { remove ->
                IconButton(onClick = { remove(song) }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        DesktopIcons.Actions.RemoveCircle,
                        DesktopStrings["d_remove_from_playlist", "Remove from playlist"],
                        tint = DesktopSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            onFindReplacement?.let { find ->
                DesktopSelectionToolbarButton("Find a replacement for this track", find, size = 34.dp) {
                    Icon(BitChordIcons.Search, null, tint = DesktopSecondary, modifier = Modifier.size(18.dp))
                }
            }
            onToggleLike?.let { onLike ->
                IconButton(onClick = { onLike(song) }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (liked) BitChordIcons.HeartFilled else BitChordIcons.Heart,
                        "Favorite",
                        tint = if (liked) DesktopAccent else DesktopSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            onDownload?.let { onSave ->
                IconButton(onClick = { if (!downloaded) onSave(song) }, modifier = Modifier.size(34.dp)) {
                    if (downloadInProgress) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = DesktopAccent, strokeWidth = 2.dp)
                    } else {
                        Icon(
                            if (downloaded) BitChordIcons.Download else BitChordIcons.Download,
                            if (downloaded) "Downloaded" else "Download",
                            tint = if (downloaded) DesktopAccent else DesktopSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            onAddToPlaylist?.let { onAdd ->
                IconButton(onClick = { onAdd(song) }, modifier = Modifier.size(34.dp)) {
                    Icon(BitChordIcons.Plus, DesktopStrings["add_to_playlist", "Add to playlist"], tint = DesktopSecondary, modifier = Modifier.size(18.dp))
                }
            }
            // The trailing ellipsis is always on the right of '+' and shares the main
            // player song menu. Spotify placeholders show a safe matching action instead.
            menu?.invoke(song)
        }
    }
}


/** The track playing, for rows that want to say so. */
private val LocalNowPlaying = compositionLocalOf { DesktopNowPlayingState() }
private val LocalDesktopAccentMode = compositionLocalOf { DesktopAccentMode.CURRENT }
private val LocalDesktopReduceAnimation = compositionLocalOf { false }

/** Whether this row is the track currently reported by the playback engine. */
private fun Song.isNowPlaying(currentSong: Song?): Boolean = isSameTrackAs(currentSong)

/** The frosted pane shared by floating bars, Search, and Quick Search. */
@Composable
internal fun Modifier.desktopBarGlass(
    shape: Shape,
    area: DesktopBlurArea = DesktopBlurArea.APP_CHROME,
): Modifier =
    desktopFrosted(
        DesktopBarGlass,
        tintAlpha = 0.55f,
        allowBlur = DesktopAppearanceSettings.blurEnabled(area),
    ).border(0.5.dp, DesktopBarEdge, shape)

/**
 * Menu glass shares Quick Search's exact frosted material, including tint,
 * noise, blur radius and edge. Keep its separate MENUS_POPUPS blur preference:
 * disabling Quick Search's blur must not unexpectedly disable every menu.
 * DesktopMenuGlass owns only the visual surface, never menu dimensions.
 */
@Composable
internal fun Modifier.desktopMenuGlass(shape: Shape): Modifier {
    val isDark = DesktopTheme.isDark
    val rimBrush = Brush.verticalGradient(
        0.0f to if (isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.70f),
        0.35f to if (isDark) Color.White.copy(alpha = 0.10f) else Color(0x221D2636),
        1.0f to if (isDark) Color.White.copy(alpha = 0.045f) else Color(0x2E1D2636),
    )
    return this
        .shadow(
            elevation = 20.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.22f),
        )
        .clip(shape)
        .desktopFrosted(
            DesktopBarGlass,
            tintAlpha = DesktopMenuGlassStyle.TINT_ALPHA,
            allowBlur = DesktopAppearanceSettings.blurEnabled(DesktopBlurArea.MENUS_POPUPS),
            blurRadius = DesktopMenuGlassStyle.BLUR_RADIUS_DP.dp,
        )
        .border(0.75.dp, rimBrush, shape)
}

/** The edge of a chrome pane that meets the page, and so has to dissolve into it. */
internal enum class DesktopChromeEdge { NONE, BOTTOM, END }

/**
 * The same pane for the window's own chrome — square-edged, and a shade denser, because the sidebar
 * and top bar carry far more text than a floating bar does.
 *
 * [edge] names the side the page is on. The pane's tint is dissolved across the last [fade] of it so
 * the two meet in a gradient rather than on a line.
 */
@Composable
internal fun Modifier.desktopChromeGlass(
    edge: DesktopChromeEdge = DesktopChromeEdge.NONE,
    fade: Float = 0.2f,
): Modifier = desktopFrosted(
    opaque = DesktopTheme.palette.chromeSurface.copy(alpha = 0.88f),
    tintAlpha = 0.46f,
    allowBlur = DesktopAppearanceSettings.blurEnabled(DesktopBlurArea.APP_CHROME),
    edge = edge,
    fade = fade,
)

/**
 * The application toolbar and sidebar are opaque client content. DWM material, when accepted,
 * is limited to the separate native caption and does not replace this in-app glass.
 */
@Composable
internal fun Modifier.desktopWindowGlass(
    edge: DesktopChromeEdge = DesktopChromeEdge.NONE,
    fade: Float = 0.2f,
): Modifier = desktopChromeGlass(edge, fade)

/**
 * Separator within opaque application chrome, independent of the native caption material.
 */
@Composable
internal fun desktopChromeDivider(): Color = DesktopDivider

@Composable
private fun Modifier.desktopFrosted(
    opaque: Color,
    tintAlpha: Float,
    allowBlur: Boolean,
    edge: DesktopChromeEdge = DesktopChromeEdge.NONE,
    fade: Float = 0f,
    blurRadius: Dp = 30.dp,
): Modifier {
    val haze = LocalDesktopHaze.current
    if (haze == null || !allowBlur) {
        return this.background(edge.dissolve(opaque, fade) ?: SolidColor(opaque))
    }
    val dissolve = edge.dissolve(DesktopTheme.palette.chromeSurface, fade)
    return this.hazeEffect(state = haze) {
        // Spelled out rather than taken from a preset.
        blurEnabled = true
        backgroundColor = DesktopTheme.palette.chromeSurface
        this.blurRadius = blurRadius
        // Dark enough that white text on the pane always wins, translucent enough that the
        // colour of what is behind it still comes through.
        tints = listOf(HazeTint(DesktopTheme.palette.chromeSurface.copy(alpha = tintAlpha)))
        noiseFactor = 0.04f
        // Assigned either way: the scope belongs to the node and outlives the draw, so a pane that
        // stops dissolving — the leading stretch of the top bar, when the window grows back out of
        // compact — would otherwise keep the mask it was given in the other layout.
        mask = dissolve
    }
}

/** The gradient that takes [colour] to nothing across the pane's last [fade]. */
private fun DesktopChromeEdge.dissolve(colour: Color, fade: Float): Brush? {
    if (this == DesktopChromeEdge.NONE || fade <= 0f) return null
    val stops = arrayOf(
        0f to colour,
        (1f - fade).coerceIn(0f, 1f) to colour,
        1f to Color.Transparent,
    )
    return if (this == DesktopChromeEdge.BOTTOM) {
        Brush.verticalGradient(*stops)
    } else {
        Brush.horizontalGradient(*stops)
    }
}

/** Android's description of each rung. */
/** Android's wording for the Automix line, so both players read alike. */
private fun TrackAnalysisState.label(): String = when (this) {
    TrackAnalysisState.ANALYSED -> "analysed"
    TrackAnalysisState.REFINING -> "analysed, refining…"
    TrackAnalysisState.ANALYSING -> "analysing…"
    TrackAnalysisState.WAITING -> "waiting"
    TrackAnalysisState.FAILED -> "failed"
}

@Composable
private fun DesktopShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem, String?) -> Unit,
    gutter: Dp = DesktopPageGutter,
    onOpenMore: ((HomeShelf) -> Unit)? = null,
) {
    Column(Modifier.padding(bottom = DESKTOP_SECTION_BOTTOM_PADDING)) {
        val canOpenMore = (shelf.moreBrowseId != null || shelf.items.isNotEmpty()) && onOpenMore != null
        SectionTitle(
            shelf.title,
            shelf.subtitle,
            gutter,
            trailing = if (canOpenMore) {
                { TextButton(onClick = { onOpenMore?.invoke(shelf) }) { Text("View all") } }
            } else null,
            onClick = if (canOpenMore) {{ onOpenMore?.invoke(shelf) }} else null,
        )
        BoxWithConstraints {
            val squareWidth = desktopShelfCardWidth(maxWidth, gutter)
            DesktopScrollableRow(gutter = gutter, spacing = DESKTOP_SHELF_SPACING) {
                items(shelf.items, key = { it.videoId ?: it.browseId ?: it.title }) { item ->
                    val media = desktopShelfMediaPresentation(item, DesktopContentPreferences.squareVideos)
                    // Keep the entire 16:9 frame and make its height match a square card.
                    val cardWidth = if (media.isWidescreen) squareWidth * media.aspectRatio else squareWidth
                    DesktopShelfCard(item, cardWidth = cardWidth) { onItemClick(it, shelf.title) }
                }
            }
        }
    }
}

/**
 * A sideways row with the affordances a desktop needs to move it.
 *
 * A carousel longer than the window has no way to be scrolled with a mouse — the wheel belongs to
 * the page underneath — so this adds the three that work: dragging it, the pointer's horizontal
 * ticks while it is hovered, and a paging arrow at whichever end still has more.
 *
 * Shared rather than repeated: every shelf-shaped row in the app wants the same three.
 */
@Composable
internal fun DesktopScrollableRow(
    gutter: Dp = DesktopPageGutter,
    spacing: Dp = DESKTOP_SHELF_SPACING,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val rowState = rememberLazyListState()
    DesktopShelfRowChrome.Wrap(rowState) {
        LazyRow(
            state = rowState,
            modifier = Modifier.padding(horizontal = gutter),
            contentPadding = PaddingValues(0.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
}

/**
 * What every sideways shelf is wrapped in on the desktop — the shared pages' rows too, through
 * [LocalShelfRowChrome]. A mouse cannot swipe a row, so it gets the arrows it pages with, a drag
 * to pull it by, and the horizontal wheel while the pointer is over it.
 */
internal object DesktopShelfRowChrome : ShelfRowChrome {
    @Composable
    override fun Wrap(state: LazyListState, row: @Composable () -> Unit) {
        val scope = rememberCoroutineScope()
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        val endInset = LocalDesktopShelfEndInset.current

        /** Snap cleanly by the number of visible items per page. */
        fun page(forward: Boolean) {
            val info = state.layoutInfo
            val total = info.totalItemsCount
            if (total == 0) return
            val viewportStart = info.viewportStartOffset
            val viewportEnd = info.viewportEndOffset
            val visibleCount = info.visibleItemsInfo
                .count { it.offset >= viewportStart - 4 && it.offset + it.size <= viewportEnd + 4 }
                .coerceAtLeast(1)
            val current = state.firstVisibleItemIndex
            val target = if (forward) {
                (current + visibleCount).coerceAtMost((total - visibleCount).coerceAtLeast(0))
            } else {
                (current - visibleCount).coerceAtLeast(0)
            }
            scope.launch { state.animateScrollToItem(target, scrollOffset = 0) }
        }

        // Whichever row the pointer is in takes the horizontal ticks; the page underneath keeps the
        // wheel, as it does everywhere else.
        LaunchedEffect(hovered) {
            if (!hovered) return@LaunchedEffect
            DesktopHorizontalScroll.ticks.collect { tick -> state.scrollBy(tick * SHELF_WHEEL_STEP) }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .hoverable(interaction)
                // A row can be taken hold of and pulled, which is the first thing anyone tries.
                .draggable(
                    state = rememberDraggableState { delta -> scope.launch { state.scrollBy(-delta) } },
                    orientation = Orientation.Horizontal,
                ),
        ) {
            row()
            DesktopShelfArrow(
                alignment = Alignment.CenterStart,
                icon = DesktopIcons.Navigation.ChevronLeft,
                description = DesktopStrings["d_scroll_left", "Scroll left"],
                visible = hovered && state.canScrollBackward,
                onClick = { page(forward = false) },
            )
            DesktopShelfArrow(
                alignment = Alignment.CenterEnd,
                icon = BitChordIcons.ChevronRight,
                description = DesktopStrings["d_scroll_right", "Scroll right"],
                visible = hovered && state.canScrollForward,
                modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset(-endInset(), 0) },
                onClick = { page(forward = true) },
            )
        }
    }
}

/** How much of the outgoing card stays visible after a paged scroll. */
internal const val SHELF_PAGE_OVERLAP_PX = 120

/** How far one notch of a horizontal scroll moves a shelf. */
internal const val SHELF_WHEEL_STEP = 90f

@Composable
internal fun BoxScope.DesktopShelfArrow(
    alignment: Alignment,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    visible: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.align(alignment).padding(horizontal = 6.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, description, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun DesktopShelfCard(
    item: ShelfItem,
    cardWidth: Dp? = null,
    onClick: (ShelfItem) -> Unit,
) {
    val media = desktopShelfMediaPresentation(item, DesktopContentPreferences.squareVideos)
    val width = cardWidth ?: if (media.isWidescreen) 252.dp else 184.dp
    val shape = RoundedCornerShape(10.dp)
    val artworkHoverInteraction = remember { MutableInteractionSource() }
    val artworkHovered by artworkHoverInteraction.collectIsHoveredAsState()
    Column(
        Modifier
            .width(width)
            .hoverable(artworkHoverInteraction)
            .clickable(
                interactionSource = artworkHoverInteraction,
                indication = null,
                onClick = { onClick(item) },
            ),
    ) {
        Box(
            Modifier
                .width(width).aspectRatio(media.aspectRatio)
                .testTag("shelf-art-${item.videoId ?: item.browseId}")
                .clip(shape)
                .background(DesktopGlass)
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), shape),
        ) {
            DesktopArtwork(
                item.thumbnailUrl,
                Modifier.fillMaxSize(),
                contentScale = media.contentScale,
                px = CARD_ART_PX,
                hoverMode = ArtworkHoverMode.DARKEN_ONLY,
                hovered = artworkHovered,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            item.title,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            if (item.browseId != null) desktopVisiblePlaylistSubtitle(item.subtitle) else item.subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesktopGlobalSongSelectionToolbar(
    selectedSongs: List<Song>,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownload: () -> Unit,
    onClear: () -> Unit,
    canDownload: Boolean,
    modifier: Modifier = Modifier,
) {
    DesktopSelectionToolbarFrame(
        selectedCount = selectedSongs.size,
        modifier = modifier.widthIn(max = 720.dp).fillMaxWidth(0.94f),
    ) {
        DesktopSelectionToolbarButton("Play selected songs", onPlay, accented = true) {
            Icon(DesktopIcons.Player.Play, null, tint = DesktopAccent, modifier = Modifier.size(17.dp))
        }
        DesktopSelectionToolbarButton("Play selected songs next", onPlayNext) {
            Icon(DesktopIcons.Actions.PlayNext, null, tint = DesktopForeground, modifier = Modifier.size(17.dp))
        }
        DesktopSelectionToolbarButton("Add selected songs to queue", onAddToQueue) {
            Icon(DesktopIcons.Player.Queue, null, tint = DesktopForeground, modifier = Modifier.size(17.dp))
        }
        DesktopSelectionToolbarDivider()
        DesktopSelectionToolbarButton("Add selected songs to a playlist", onAddToPlaylist) {
            Icon(DesktopIcons.Actions.AddToPlaylist, null, tint = DesktopForeground, modifier = Modifier.size(17.dp))
        }
        if (canDownload) {
            DesktopSelectionToolbarButton("Download selected songs", onDownload) {
                Icon(DesktopIcons.Actions.Download, null, tint = DesktopForeground, modifier = Modifier.size(17.dp))
            }
        }
        DesktopSelectionToolbarDivider()
        DesktopSelectionToolbarButton("Clear song selection", onClear) {
            Icon(DesktopIcons.Actions.Close, null, tint = DesktopSecondary, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun DesktopSelectionToolbarFrame(
    selectedCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(DesktopTheme.palette.navSelectedSurface)
            .border(1.dp, desktopChromeDivider(), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        content = {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(27.dp)
                        .clip(CircleShape)
                        .background(DesktopAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        selectedCount.toString(),
                        color = DesktopAccent,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Text(
                    "selected",
                    color = DesktopForeground,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                )
            }
            content()
        },
    )
}

@Composable
private fun DesktopSelectionToolbarDivider() {
    Box(
        Modifier
            .padding(horizontal = 2.dp)
            .width(1.dp)
            .height(22.dp)
            .background(desktopChromeDivider()),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesktopSelectionToolbarButton(
    label: String,
    onClick: () -> Unit,
    size: Dp = 34.dp,
    accented: Boolean = false,
    destructive: Boolean = false,
    content: @Composable () -> Unit,
) {
    val containerColor = when {
        accented -> DesktopAccent.copy(alpha = 0.13f)
        destructive -> DesktopDestructive.copy(alpha = 0.10f)
        else -> Color.Transparent
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        DesktopToolbarButton(
            onClick = onClick,
            size = size,
            modifier = Modifier.background(containerColor, CircleShape),
        ) { content() }
    }
}

@Composable
private fun DesktopSongRow(
    song: Song,
    liked: Boolean,
    onClick: (Song) -> Unit,
    onToggleLike: ((Song) -> Unit)?,
    onDownload: ((Song) -> Unit)? = null,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    downloaded: Boolean = false,
    downloadInProgress: Boolean = false,
    number: Int? = null,
    /** The row's own "…", when the page has a menu to give it. */
    menu: (@Composable (Song) -> Unit)? = null,
    selectionCandidates: List<Song> = listOf(song),
    onContextMenu: ((Song) -> Unit)? = null,
) {
    val rowHoverInteraction = remember { MutableInteractionSource() }
    val rowHovered by rowHoverInteraction.collectIsHoveredAsState()
    val selectionHooks = LocalDesktopSongSelectionHooks.current
    val selected = selectionHooks?.isSelected?.invoke(song) == true
    val onSelectionToggle = selectionHooks?.let { hooks ->
        { hooks.onSelect(song, selectionCandidates, true, false) }
    }
    val selectionClick = if (selectionHooks != null) {
        Modifier.desktopSongSelectionClick(
            onPlay = { onClick(song) },
            onSelect = { control, shift ->
                selectionHooks.onSelect(song, selectionCandidates, control, shift)
            },
        )
    } else {
        Modifier.desktopNoHoverClickable { onClick(song) }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .hoverable(rowHoverInteraction)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) DesktopTheme.palette.navAccent.copy(alpha = 0.18f)
                else if (DesktopTheme.isDark) DesktopGlass.copy(alpha = 0.38f)
                else DesktopTheme.palette.cardInsetFill,
            )
            .then(if (selected) Modifier.border(1.dp, DesktopTheme.palette.navAccent.copy(alpha = 0.52f), RoundedCornerShape(10.dp)) else Modifier)
            .then(selectionClick)
            .contextClick(onContextMenu?.let { handler -> { handler(song) } })
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onSelectionToggle != null && (rowHovered || selected)) {
            Box(
                Modifier.size(23.dp).clip(CircleShape).clickable(onClick = onSelectionToggle),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        Modifier.size(14.dp).clip(CircleShape).background(DesktopTheme.palette.navAccent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(DesktopIcons.Actions.CheckCircle, "Selected", tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                } else {
                    Box(Modifier.size(11.dp).border(1.4.dp, DesktopSecondary, CircleShape))
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        if (number != null) {
            Text(
                "$number",
                Modifier.width(28.dp),
                color = DesktopSecondary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(Modifier.width(12.dp))
        }
        DesktopArtwork(
            song.thumbnailUrl,
            Modifier.trackArtSize(52.dp, song.isVideo).clip(RoundedCornerShape(8.dp)),
            px = ROW_ART_PX,
            hoverMode = ArtworkHoverMode.DARKEN_AND_PLAY,
            hovered = rowHovered,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium,
                color = if (song.isNowPlaying(LocalNowPlaying.current.song)) DesktopForeground else DesktopForeground.copy(alpha = 0.75f),
            )
            Text(listOfNotNull(song.artist.takeIf(String::isNotBlank), song.viewCountText, song.durationText).joinToString(" · "), color = DesktopSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        song.sourceQuality?.let { quality ->
            val badge = quality.uppercase().takeIf { value ->
                value in setOf("LOSSLESS", "FLAC", "HI-RES", "HIRES", "HIGH", "320")
            }
            if (badge != null) {
                Text(
                    badge,
                    color = DesktopAccent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
        if (onToggleLike != null) {
            IconButton(onClick = { onToggleLike(song) }) { Icon(if (liked) BitChordIcons.HeartFilled else BitChordIcons.Heart, "Favorite", tint = if (liked) DesktopAccent else DesktopSecondary) }
        }
        if (onDownload != null) {
            if (downloadInProgress) {
                IconButton(onClick = { onDownload(song) }) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = DesktopAccent,
                        strokeWidth = 2.dp,
                    )
                }
            } else {
                IconButton(onClick = { if (!downloaded) onDownload(song) }) {
                    Icon(
                        imageVector = if (downloaded) BitChordIcons.Download else BitChordIcons.Download,
                        contentDescription = if (downloaded) "Downloaded" else "Download",
                        tint = if (downloaded) DesktopAccent else DesktopSecondary,
                    )
                }
            }
        }
        if (onAddToPlaylist != null) {
            IconButton(onClick = { onAddToPlaylist(song) }) {
                Icon(BitChordIcons.Plus, DesktopStrings["add_to_playlist", "Add to playlist"], tint = DesktopSecondary)
            }
        }
        if (rowHovered) DesktopPlaylistDragHandle(LocalDesktopSongDragModifier.current(song))
        // The same menu every other surface opens, so a row on a list page offers what a row on
        // the player does; the row itself plays.
        menu?.invoke(song)
    }
}

/** A page's box, inset from the shell's chrome. */
@Composable
private fun DesktopPageScaffold(contentPadding: PaddingValues, content: @Composable () -> Unit) {
    val direction = LocalLayoutDirection.current
    Box(
        Modifier.fillMaxSize().padding(
            start = contentPadding.calculateStartPadding(direction),
            end = contentPadding.calculateEndPadding(direction),
            top = contentPadding.calculateTopPadding(),
        ),
    ) {
        CompositionLocalProvider(
            LocalDesktopBottomInset provides contentPadding.calculateBottomPadding(),
        ) {
            content()
        }
    }
}

/** A scrollable's own padding, plus room to clear whatever floats over the page. */
@Composable
private fun pagePadding(
    start: Dp = 0.dp,
    top: Dp = 0.dp,
    end: Dp = 0.dp,
    bottom: Dp = 0.dp,
): PaddingValues = PaddingValues(
    start = start,
    top = top,
    end = end,
    bottom = bottom + LocalDesktopBottomInset.current,
)

@Composable
private fun SectionTitle(
    title: String,
    subtitle: String = "",
    gutter: Dp = DesktopPageGutter,
    /** An action belonging to this heading, drawn at the far end of it. */
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = gutter)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) Text(subtitle, color = DesktopSecondary, style = MaterialTheme.typography.bodyMedium)
        }
        trailing?.invoke()
    }
}

@Composable
private fun DesktopLoadingPage(label: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = DesktopAccent)
            Spacer(Modifier.height(14.dp))
            Text(label, color = DesktopSecondary)
        }
    }
}

@Composable
private fun DesktopErrorPage(message: String, onRetry: () -> Unit) {
    DesktopEmptyPage(DesktopIcons.Settings.Tune, "Something went wrong", message, onRetry, "Try again")
}

@Composable
private fun DesktopEmptyPage(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, message: String, onAction: (() -> Unit)? = null, actionLabel: String? = null) {
    Column(Modifier.fillMaxWidth().padding(56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = DesktopAccent, modifier = Modifier.size(42.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(message, color = DesktopSecondary, textAlign = TextAlign.Center)
        if (onAction != null && actionLabel != null) TextButton(onClick = onAction) { Text(actionLabel) }
    }
}

/** Material's slider with the step ticks and end-stop dot taken off, as Android draws them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DesktopBareSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = SliderDefaults.colors(
        thumbColor = DesktopAccent,
        activeTrackColor = DesktopAccent,
        inactiveTrackColor = DesktopAccent.copy(alpha = 0.24f),
    )
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        steps = steps,
        colors = colors,
        track = { state ->
            SliderDefaults.Track(
                sliderState = state,
                colors = colors,
                drawStopIndicator = null,
                drawTick = { _, _ -> },
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun DesktopActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(modifier.clip(CircleShape).background(DesktopAccent).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = DesktopOnAccent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = DesktopOnAccent, fontWeight = FontWeight.SemiBold)
    }
}

private fun SearchResult.key(): String = when (this) {
    is SearchResult.TopTrack -> "track:${song.videoId}"
    is SearchResult.Track -> "track:${song.videoId}"
    is SearchResult.Browse -> "browse:${item.browseId}"
}


private fun String.isUnknownArtist(): Boolean =
    trim().equals("unknown", ignoreCase = true) ||
        trim().equals("unknown artist", ignoreCase = true) ||
        trim().equals("unknown artist(s)", ignoreCase = true) ||
        isBlank()


private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1_000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun formatCollectionDuration(totalSeconds: Long): String {
    val minutes = totalSeconds / 60L
    return if (minutes < 60L) {
        "$minutes min"
    } else {
        "${minutes / 60L} hr ${minutes % 60L} min"
    }
}

internal fun formatSleepTimer(ms: Long): String = formatTime(ms)
