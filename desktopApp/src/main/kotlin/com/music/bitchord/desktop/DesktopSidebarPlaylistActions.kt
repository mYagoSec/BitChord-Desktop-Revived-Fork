package com.music.bitchord.desktop

/** Builds only actions that are safe for the playlist identity represented by a sidebar row. */
internal fun desktopSidebarPlaylistMenuActions(
    remote: Boolean,
    canStartMix: Boolean = remote,
    playlistProgress: DesktopPlaylistDownloadProgress? = null,
    playlistStale: Boolean = false,
    onRemovePlaylistDownload: (() -> Unit)? = null,
    dispatch: (DesktopSidebarPlaylistAction) -> Unit,
): DesktopCollectionMenuActions = DesktopCollectionMenuActions(
    onShuffle = { dispatch(DesktopSidebarPlaylistAction.SHUFFLE) },
    onFind = null,
    onStartMix = if (canStartMix) {
        { dispatch(DesktopSidebarPlaylistAction.START_MIX) }
    } else {
        null
    },
    onPlayNext = { dispatch(DesktopSidebarPlaylistAction.PLAY_NEXT) },
    onAddToQueue = { dispatch(DesktopSidebarPlaylistAction.ADD_TO_QUEUE) },
    onDownloadAll = if (remote) {
        { dispatch(DesktopSidebarPlaylistAction.DOWNLOAD_ALL) }
    } else {
        null
    },
    onShare = if (remote) {
        { dispatch(DesktopSidebarPlaylistAction.SHARE) }
    } else {
        null
    },
    onExportJson = { dispatch(DesktopSidebarPlaylistAction.EXPORT_JSON) },
    onExportCsv = { dispatch(DesktopSidebarPlaylistAction.EXPORT_CSV) },
    playlistProgress = playlistProgress,
    playlistStale = playlistStale,
    onRemovePlaylistDownload = onRemovePlaylistDownload.takeIf { remote },
)
