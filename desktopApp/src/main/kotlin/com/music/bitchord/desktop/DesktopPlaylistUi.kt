package com.music.bitchord.desktop

import com.music.bitchord.desktop.icons.DesktopIcons

import com.music.bitchord.ui.screens.desktopTopScrollFade

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.PlaylistPrivacy
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UserPlaylist
import com.music.bitchord.ui.icons.BitChordIcons

private sealed interface DesktopPlaylistPickerSection {
    data class Destination(val identity: DesktopPlaylistOrganizationIdentity) : DesktopPlaylistPickerSection
    data class Folder(
        val folder: DesktopPlaylistFolder,
        val destinations: List<DesktopPlaylistOrganizationIdentity>,
    ) : DesktopPlaylistPickerSection
}

/** Where a track goes: pinned playlists, organized folders, or ordinary destinations. */
@Composable
internal fun DesktopPlaylistDialog(
    song: Song?,
    selectedSongs: List<Song> = emptyList(),
    accountPlaylists: List<UserPlaylist>,
    localPlaylists: List<DesktopPlaylist>,
    activeAccountId: String?,
    playlistPins: List<DesktopPlaylistPin>,
    organization: DesktopPlaylistOrganization,
    signedIn: Boolean,
    canUseAccount: Boolean,
    busy: Boolean,
    error: String?,
    onPickAccount: (UserPlaylist) -> Unit,
    onPickLocal: (DesktopPlaylist) -> Unit,
    onCreate: (String, PlaylistPrivacy) -> Unit,
    onDismiss: () -> Unit,
) {
    val hasSelection = song != null || selectedSongs.isNotEmpty()
    var creating by remember { mutableStateOf(!hasSelection) }
    var searchQuery by remember { mutableStateOf("") }
    val playlistListState = rememberLazyListState()
    val query = searchQuery.trim()

    val filteredAccount = remember(accountPlaylists, query, canUseAccount) {
        if (!canUseAccount) emptyList() else accountPlaylists
            .filter { query.isBlank() || it.title.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true) }
            .sortedBy { it.title.lowercase() }
    }
    val filteredLocal = remember(localPlaylists, query) {
        localPlaylists
            .filter { playlist ->
                query.isBlank() ||
                    playlist.title.contains(query, ignoreCase = true) ||
                    playlist.songs.any { it.artist.contains(query, ignoreCase = true) || it.title.contains(query, ignoreCase = true) }
            }
            .sortedBy { it.title.lowercase() }
    }

    val destinations = remember(filteredAccount, filteredLocal, activeAccountId) {
        buildMap<DesktopPlaylistOrganizationIdentity, Pair<String, String>> {
            val account = activeAccountId?.takeIf(String::isNotBlank)
            if (account != null) filteredAccount.forEach { playlist ->
                put(
                    DesktopPlaylistOrganizationIdentity.Remote(account, playlist.browseId),
                    playlist.title to playlist.subtitle,
                )
            }
            filteredLocal.forEach { playlist ->
                put(
                    DesktopPlaylistOrganizationIdentity.Local(playlist.id),
                    playlist.title to "${playlist.songs.size} songs",
                )
            }
        }
    }
    val destinationNames = remember(destinations) { destinations.mapValues { it.value.first } }
    val artworkByIdentity = remember(filteredAccount, filteredLocal, activeAccountId) {
        buildMap<DesktopPlaylistOrganizationIdentity, String?> {
            val account = activeAccountId?.takeIf(String::isNotBlank)
            if (account != null) filteredAccount.forEach { playlist ->
                put(DesktopPlaylistOrganizationIdentity.Remote(account, playlist.browseId), playlist.thumbnailUrl)
            }
            filteredLocal.forEach { playlist ->
                put(DesktopPlaylistOrganizationIdentity.Local(playlist.id), playlist.songs.firstOrNull()?.thumbnailUrl)
            }
        }
    }
    val activePins = remember(playlistPins, activeAccountId) {
        DesktopPlaylistPinStore.activePins(playlistPins, activeAccountId)
    }
    val individuallyPinned = remember(activePins) {
        activePins.mapNotNullTo(LinkedHashSet()) { pin ->
            when (pin) {
                is DesktopPlaylistPin.Remote ->
                    DesktopPlaylistOrganizationIdentity.Remote(pin.accountId, pin.browseId)
                is DesktopPlaylistPin.Local ->
                    DesktopPlaylistOrganizationIdentity.Local(pin.localPlaylistId)
                is DesktopPlaylistPin.Folder,
                is DesktopPlaylistPin.UnassignedLegacy -> null
            }
        }
    }
    val pinnedFolderIds = remember(activePins) {
        activePins.filterIsInstance<DesktopPlaylistPin.Folder>().mapTo(LinkedHashSet(), DesktopPlaylistPin.Folder::folderId)
    }
    val pinnedFolderMembers = remember(organization, pinnedFolderIds, destinations) {
        organization.folders
            .filter { it.id in pinnedFolderIds }
            .flatMapTo(LinkedHashSet()) { folder ->
                DesktopPlaylistOrganizationStore.orderedFolderMembers(folder, destinationNames)
            }
    }

    val pinnedSections = remember(activePins, organization, destinations, individuallyPinned, pinnedFolderIds) {
        val sections = mutableListOf<DesktopPlaylistPickerSection>()
        activePins.forEach { pin ->
            when (pin) {
                is DesktopPlaylistPin.Remote -> {
                    val identity = DesktopPlaylistOrganizationIdentity.Remote(pin.accountId, pin.browseId)
                    if (identity in destinations && identity !in pinnedFolderMembers) {
                        sections += DesktopPlaylistPickerSection.Destination(identity)
                    }
                }
                is DesktopPlaylistPin.Local -> {
                    val identity = DesktopPlaylistOrganizationIdentity.Local(pin.localPlaylistId)
                    if (identity in destinations && identity !in pinnedFolderMembers) {
                        sections += DesktopPlaylistPickerSection.Destination(identity)
                    }
                }
                is DesktopPlaylistPin.Folder -> {
                    val folder = organization.folders.firstOrNull { it.id == pin.folderId } ?: return@forEach
                    val members = DesktopPlaylistOrganizationStore.orderedFolderMembers(folder, destinationNames)
                    if (members.isNotEmpty()) sections += DesktopPlaylistPickerSection.Folder(folder, members)
                }
                is DesktopPlaylistPin.UnassignedLegacy -> Unit
            }
        }
        sections
    }

    val ordinaryFolderSections = remember(organization, pinnedFolderIds, destinations, individuallyPinned) {
        DesktopPlaylistOrganizationStore.orderedFolders(organization, pinnedFolderIds)
            .mapNotNull { folder ->
                val members = DesktopPlaylistOrganizationStore.orderedFolderMembers(folder, destinationNames)
                    .filterNot { it in individuallyPinned }
                members.takeIf { it.isNotEmpty() }?.let { DesktopPlaylistPickerSection.Folder(folder, it) }
            }
    }
    val unfiled = remember(organization, destinations, individuallyPinned) {
        DesktopPlaylistOrganizationStore.orderedUnfiled(organization, destinationNames)
            .filterNot { it in individuallyPinned }
    }
    val unfiledAccount = unfiled.filterIsInstance<DesktopPlaylistOrganizationIdentity.Remote>()
    val unfiledLocal = unfiled.filterIsInstance<DesktopPlaylistOrganizationIdentity.Local>()
    val hasAnyPlaylist = (canUseAccount && accountPlaylists.isNotEmpty()) || localPlaylists.isNotEmpty()
    val hasResults = pinnedSections.isNotEmpty() || ordinaryFolderSections.isNotEmpty() ||
        unfiledAccount.isNotEmpty() || unfiledLocal.isNotEmpty()

    fun pick(identity: DesktopPlaylistOrganizationIdentity) {
        when (identity) {
            is DesktopPlaylistOrganizationIdentity.Remote ->
                filteredAccount.firstOrNull { it.browseId == identity.browseId }?.let(onPickAccount)
            is DesktopPlaylistOrganizationIdentity.Local ->
                filteredLocal.firstOrNull { it.id == identity.localPlaylistId }?.let(onPickLocal)
        }
    }

    @Composable
    fun destination(identity: DesktopPlaylistOrganizationIdentity) {
        val details = destinations[identity] ?: return
        PlaylistDestinationAction(
            title = details.first,
            subtitle = details.second,
            artworkUrl = artworkByIdentity[identity],
            enabled = !busy,
        ) { pick(identity) }
    }

    DesktopDialogFrame(onDismiss = onDismiss) {
        if (creating) {
            NewPlaylistForm(
                onBack = if (!hasSelection) null else ({ creating = false }),
                signedIn = signedIn && canUseAccount,
                busy = busy,
                error = error,
                onCreate = onCreate,
            )
            return@DesktopDialogFrame
        }

        val subtitle = when {
            selectedSongs.size > 1 -> "${selectedSongs.size} selected songs"
            selectedSongs.size == 1 -> "${selectedSongs.first().title} — ${selectedSongs.first().artist}"
            song != null -> "${song.title} — ${song.artist}"
            else -> ""
        }
        DesktopDialogHeading("Add to playlist", subtitle)
        error?.let { DesktopDialogError(it) }
        DialogAction(BitChordIcons.Plus, "New playlist", enabled = !busy) { creating = true }

        if (signedIn && !canUseAccount) {
            Text(
                DesktopStrings["d_this_track_is_not_from_youtube_music_so_it_can_only_go_i", "This track is not from YouTube Music, so it can only go in a playlist kept here."],
                style = MaterialTheme.typography.bodySmall,
                color = DesktopSecondary,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
            )
        }

        if (hasAnyPlaylist) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DesktopForeground.copy(alpha = 0.07f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = DesktopForeground),
                    cursorBrush = SolidColor(DesktopAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (searchQuery.isBlank()) {
                            Text("Search playlists", color = DesktopSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                        inner()
                    },
                )
                if (searchQuery.isNotBlank()) {
                    TextButton(onClick = { searchQuery = "" }) {
                        Text("Clear", color = DesktopAccent)
                    }
                }
            }
        }

        when {
            busy && !hasAnyPlaylist -> Box(
                Modifier.fillMaxWidth().height(96.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = DesktopAccent, modifier = Modifier.size(22.dp))
            }
            !hasAnyPlaylist -> Text(
                when {
                    !signedIn -> "No playlists on this computer yet. Sign in to see the ones on your account."
                    !canUseAccount -> "No playlists on this computer yet. Make one and this track goes straight into it."
                    else -> "No playlists yet. Make one and this song goes straight into it."
                },
                style = MaterialTheme.typography.bodySmall,
                color = DesktopSecondary,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
            )
            !hasResults -> Text(
                "No playlists match “$query”.",
                style = MaterialTheme.typography.bodySmall,
                color = DesktopSecondary,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
            )
            else -> LazyColumn(
                state = playlistListState,
                modifier = Modifier.heightIn(max = 360.dp).desktopTopScrollFade(playlistListState),
            ) {
                if (pinnedSections.isNotEmpty()) {
                    item(key = "heading:pinned") { DesktopDialogSectionHeading("Fixadas") }
                    pinnedSections.forEach { section ->
                        when (section) {
                            is DesktopPlaylistPickerSection.Destination -> {
                                item(key = "pinned:${identityKey(section.identity)}") {
                                    destination(section.identity)
                                }
                            }
                            is DesktopPlaylistPickerSection.Folder -> {
                                item(key = "pinned-folder:${section.folder.id}") {
                                    FolderDestinationHeading(section.folder)
                                }
                                items(section.destinations, key = { "pinned-folder-item:${identityKey(it)}" }) {
                                    destination(it)
                                }
                            }
                        }
                    }
                }
                ordinaryFolderSections.forEach { section ->
                    item(key = "folder-heading:${section.folder.id}") {
                        FolderDestinationHeading(section.folder)
                    }
                    items(section.destinations, key = { "folder-item:${identityKey(it)}" }) {
                        destination(it)
                    }
                }
                if (unfiledAccount.isNotEmpty()) {
                    item(key = "heading:account") { DesktopDialogSectionHeading("On your account") }
                    items(unfiledAccount, key = { "account:${identityKey(it)}" }) {
                        destination(it)
                    }
                }
                if (unfiledLocal.isNotEmpty()) {
                    item(key = "heading:local") { DesktopDialogSectionHeading("On this computer") }
                    items(unfiledLocal, key = { "local:${identityKey(it)}" }) {
                        destination(it)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun FolderDestinationHeading(folder: DesktopPlaylistFolder) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(Color(folder.colorArgb)))
        Spacer(Modifier.width(9.dp))
        DesktopDialogSectionHeading(folder.name)
    }
}

private fun identityKey(identity: DesktopPlaylistOrganizationIdentity): String = when (identity) {
    is DesktopPlaylistOrganizationIdentity.Remote -> "r:${identity.accountId}:${identity.browseId}"
    is DesktopPlaylistOrganizationIdentity.Local -> "l:${identity.localPlaylistId}"
}

@Composable
private fun PlaylistDestinationAction(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(DesktopForeground.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                DesktopArtwork(artworkUrl, Modifier.fillMaxSize())
            } else {
                Icon(BitChordIcons.Queue, null, tint = DesktopSecondary, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = DesktopForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DesktopSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun DesktopPlaylistAddCheckFailureDialog(
    playlistTitle: String,
    reason: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    DesktopDialogFrame(onDismiss = onDismiss) {
        DesktopDialogHeading(
            "Couldn't check playlist",
            "BitChord couldn't verify which tracks are already in “$playlistTitle”. Nothing was added.",
        )
        DesktopDialogError(reason)
        DesktopDialogButtons(
            busy = false,
            confirmLabel = "Retry check",
            confirmEnabled = true,
            onConfirm = onRetry,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun DesktopPlaylistAddDuplicateDialog(
    playlistTitle: String,
    selectedCount: Int,
    alreadyPresentCount: Int,
    onChoice: (DesktopPlaylistDuplicateChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    val isSingle = selectedCount == 1
    DesktopDialogFrame(onDismiss = onDismiss) {
        DesktopDialogHeading(
            "Already in playlist",
            if (isSingle) {
                "This song is already in “$playlistTitle”. Do you want to add it again?"
            } else {
                "$alreadyPresentCount of the $selectedCount selected tracks are already in “$playlistTitle”."
            },
        )
        if (!isSingle) {
            Text(
                "Choose whether to keep the duplicates or add only the tracks that are not there yet.",
                style = MaterialTheme.typography.bodySmall,
                color = DesktopSecondary,
                modifier = Modifier.padding(horizontal = 22.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onDismiss) { Text("Cancel", color = DesktopSecondary) }
            if (!isSingle) {
                TextButton(onClick = { onChoice(DesktopPlaylistDuplicateChoice.ADD_ONLY_NEW) }) {
                    Text("Add only new", color = DesktopAccent)
                }
            }
            TextButton(onClick = { onChoice(DesktopPlaylistDuplicateChoice.ADD_ALL) }) {
                Text(if (isSingle) "Add again" else "Add all", color = DesktopAccent)
            }
        }
    }
}

/** Name and visibility, and nothing else. */
@Composable
private fun NewPlaylistForm(
    onBack: (() -> Unit)?,
    signedIn: Boolean,
    busy: Boolean,
    error: String?,
    onCreate: (String, PlaylistPrivacy) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf(PlaylistPrivacy.PRIVATE) }
    val focusRequester = remember { FocusRequester() }
    // The form exists to be typed into; opening it already focused saves the click that would
    // otherwise always follow.
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val submit = { if (name.isNotBlank() && !busy) onCreate(name.trim(), privacy) }

    Row(
        Modifier.fillMaxWidth().padding(start = if (onBack != null) 8.dp else 22.dp, end = 22.dp, top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        onBack?.let {
            IconButton(onClick = it) {
                Icon(DesktopIcons.Navigation.ArrowBack, DesktopStrings["back", "Back"], tint = DesktopForeground)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                DesktopStrings["new_playlist", "New playlist"],
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = DesktopForeground,
            )
            Text(
                if (signedIn) "Saved to your YouTube Music account" else "Saved on this computer",
                style = MaterialTheme.typography.bodySmall,
                color = DesktopSecondary,
            )
        }
    }
    error?.let { DesktopDialogError(it) }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 16.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(DesktopForeground.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (name.isEmpty()) {
                Text(DesktopStrings["playlist_name", "Playlist name"], style = MaterialTheme.typography.bodyLarge, color = DesktopSecondary)
            }
            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = DesktopForeground),
                cursorBrush = SolidColor(DesktopAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        }
        if (name.isNotEmpty()) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).clickable { name = "" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(DesktopIcons.Actions.Close, DesktopStrings["clear_name", "Clear name"], tint = DesktopSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }

    if (signedIn) {
        DesktopDialogSectionHeading("Who can see it")
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlaylistPrivacy.entries.forEach { option ->
                PrivacyPill(option.icon, option.label, option == privacy) { privacy = option }
            }
        }
    }

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) {
            CircularProgressIndicator(color = DesktopAccent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(12.dp))
        }
        TextButton(onClick = submit, enabled = name.isNotBlank() && !busy) {
            Text(DesktopStrings["create_playlist", "Create playlist"], color = if (name.isBlank() || busy) DesktopSecondary else DesktopAccent)
        }
    }
}

/** A name for something that already exists — renaming a playlist. */
@Composable
internal fun DesktopRenamePlaylistDialog(
    current: String,
    busy: Boolean,
    error: String?,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(current) { mutableStateOf(current) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val submit = { if (name.isNotBlank() && name.trim() != current && !busy) onRename(name.trim()) }

    DesktopDialogFrame(onDismiss = onDismiss) {
        DesktopDialogHeading("Rename playlist", current)
        error?.let { DesktopDialogError(it) }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 14.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(DesktopForeground.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = DesktopForeground),
                cursorBrush = SolidColor(DesktopAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        }
        DesktopDialogButtons(
            busy = busy,
            confirmLabel = DesktopStrings["rename", "Rename"],
            confirmEnabled = name.isNotBlank() && name.trim() != current,
            onConfirm = submit,
            onDismiss = onDismiss,
        )
    }
}

/** The one destructive playlist action, so the one that asks first. */
@Composable
internal fun DesktopDeletePlaylistDialog(
    title: String,
    busy: Boolean,
    error: String?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    DesktopDialogFrame(onDismiss = onDismiss) {
        DesktopDialogHeading(
            "Delete playlist",
            "“$title” will be removed from your YouTube Music account, on every " +
                "device. The songs in it are not deleted.",
        )
        error?.let { DesktopDialogError(it) }
        DesktopDialogButtons(
            busy = busy,
            confirmLabel = DesktopStrings["delete", "Delete"],
            confirmEnabled = true,
            onConfirm = onDelete,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun DialogAction(
    icon: ImageVector,
    label: String,
    subtitle: String = "",
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = DesktopForeground.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = DesktopForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DesktopSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PrivacyPill(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) DesktopAccent.copy(alpha = 0.22f) else DesktopForeground.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            null,
            tint = if (selected) DesktopAccent else DesktopSecondary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) DesktopForeground else DesktopSecondary,
        )
    }
}

private val PlaylistPrivacy.icon: ImageVector
    get() = when (this) {
        PlaylistPrivacy.PRIVATE -> DesktopIcons.Settings.Lock
        PlaylistPrivacy.UNLISTED -> DesktopIcons.Actions.Link
        PlaylistPrivacy.PUBLIC -> DesktopIcons.Settings.Language
    }
