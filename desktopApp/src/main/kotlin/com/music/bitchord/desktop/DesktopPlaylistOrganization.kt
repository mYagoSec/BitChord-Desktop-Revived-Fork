package com.music.bitchord.desktop

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Stable, account-safe identity for a playlist in local sidebar organization.
 * Remote IDs are scoped to the Google account; local IDs are device-local.
 */
@Serializable
internal sealed interface DesktopPlaylistOrganizationIdentity {
    @Serializable
    data class Remote(val accountId: String, val browseId: String) : DesktopPlaylistOrganizationIdentity

    @Serializable
    data class Local(val localPlaylistId: String) : DesktopPlaylistOrganizationIdentity
}

@Serializable
internal data class DesktopPlaylistFolder(
    val id: String,
    val name: String,
    val colorArgb: Long = DEFAULT_COLOR_ARGB,
    val collapsed: Boolean = false,
    /** Kept even when a playlist/account is missing, so organization can be recovered later. */
    val members: List<DesktopPlaylistOrganizationIdentity> = emptyList(),
) {
    companion object {
        const val DEFAULT_COLOR_ARGB: Long = 0xFF5688E8L
    }
}

@Serializable
internal enum class DesktopPlaylistSidebarSortMode(
    val label: String,
    val description: String,
) {
    PROVIDER_ORDER("YouTube order", "Keep the order returned by YouTube Music"),
    TITLE_ASC("A–Z", "Sort playlist names from A to Z"),
    TITLE_DESC("Z–A", "Sort playlist names from Z to A"),
    MANUAL("Manual", "Use the order you create by dragging playlists"),
}

@Serializable
internal data class DesktopPlaylistOrganization(
    val folders: List<DesktopPlaylistFolder> = emptyList(),
    /** Order of playlists that are not assigned to a folder. Missing IDs remain stored. */
    val unfiledOrder: List<DesktopPlaylistOrganizationIdentity> = emptyList(),
    /** Order of unpinned folders. Pinned folders use the shared typed pin order. */
    val folderOrder: List<String> = emptyList(),
    /** The default preserves the provider's sequence; manual order is opt-in. */
    val unfiledSortMode: DesktopPlaylistSidebarSortMode = DesktopPlaylistSidebarSortMode.PROVIDER_ORDER,
)

internal object DesktopPlaylistOrganizationStore {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(value: DesktopPlaylistOrganization): String =
        json.encodeToString(normalize(value))

    fun decode(raw: String): DesktopPlaylistOrganization =
        runCatching { json.decodeFromString<DesktopPlaylistOrganization>(raw) }
            .map(::normalize)
            .getOrDefault(DesktopPlaylistOrganization())

    fun normalize(value: DesktopPlaylistOrganization): DesktopPlaylistOrganization {
        val seenFolderIds = HashSet<String>()
        val folders = value.folders.mapNotNull { folder ->
            val id = folder.id.trim()
            val name = folder.name.trim()
            if (id.isBlank() || name.isBlank() || !seenFolderIds.add(id)) return@mapNotNull null
            folder.copy(
                id = id,
                name = name,
                members = folder.members.filter(::validIdentity).distinct(),
            )
        }
        // A playlist can belong to only one folder. Keep the first saved assignment.
        val seenMembers = HashSet<DesktopPlaylistOrganizationIdentity>()
        val uniqueFolders = folders.map { folder ->
            folder.copy(members = folder.members.filter(seenMembers::add))
        }
        val folderIds = uniqueFolders.mapTo(HashSet(), DesktopPlaylistFolder::id)
        return DesktopPlaylistOrganization(
            folders = uniqueFolders,
            unfiledOrder = value.unfiledOrder.filter(::validIdentity).distinct()
                .filterNot(seenMembers::contains),
            folderOrder = (value.folderOrder.filter { it in folderIds }.distinct() +
                uniqueFolders.map(DesktopPlaylistFolder::id).filterNot(value.folderOrder::contains)),
            unfiledSortMode = value.unfiledSortMode,
        )
    }

    fun createFolder(
        value: DesktopPlaylistOrganization,
        id: String,
        name: String,
        colorArgb: Long = DesktopPlaylistFolder.DEFAULT_COLOR_ARGB,
    ): DesktopPlaylistOrganization {
        val cleanId = id.trim()
        val cleanName = name.trim()
        if (cleanId.isBlank() || cleanName.isBlank() || value.folders.any { it.id == cleanId }) return value
        return normalize(
            value.copy(
                folders = value.folders + DesktopPlaylistFolder(cleanId, cleanName, colorArgb),
                folderOrder = value.folderOrder + cleanId,
            ),
        )
    }

    fun renameFolder(
        value: DesktopPlaylistOrganization,
        folderId: String,
        name: String,
    ): DesktopPlaylistOrganization {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return value
        return value.copy(folders = value.folders.map { folder ->
            if (folder.id == folderId) folder.copy(name = cleanName) else folder
        })
    }

    fun setFolderColor(
        value: DesktopPlaylistOrganization,
        folderId: String,
        colorArgb: Long,
    ): DesktopPlaylistOrganization =
        value.copy(folders = value.folders.map { folder ->
            if (folder.id == folderId) folder.copy(colorArgb = colorArgb) else folder
        })

    fun setFolderCollapsed(
        value: DesktopPlaylistOrganization,
        folderId: String,
        collapsed: Boolean,
    ): DesktopPlaylistOrganization =
        value.copy(folders = value.folders.map { folder ->
            if (folder.id == folderId) folder.copy(collapsed = collapsed) else folder
        })

    /** Delete only the folder; its playlists become ordinary unfiled entries. */
    fun deleteFolder(
        value: DesktopPlaylistOrganization,
        folderId: String,
    ): DesktopPlaylistOrganization {
        val folder = value.folders.firstOrNull { it.id == folderId } ?: return value
        return normalize(
            value.copy(
                folders = value.folders.filterNot { it.id == folderId },
                unfiledOrder = value.unfiledOrder + folder.members,
                folderOrder = value.folderOrder.filterNot { it == folderId },
            ),
        )
    }

    /**
     * Move a playlist into [folderId], or back to the unfiled list when null.
     * Any previous membership is removed without dropping the identity itself.
     */
    fun movePlaylist(
        value: DesktopPlaylistOrganization,
        identity: DesktopPlaylistOrganizationIdentity,
        folderId: String?,
        insertBefore: DesktopPlaylistOrganizationIdentity? = null,
    ): DesktopPlaylistOrganization {
        if (!validIdentity(identity)) return value
        if (folderId != null && value.folders.none { it.id == folderId }) return value
        val cleanedFolders = value.folders.map { folder ->
            folder.copy(members = folder.members.filterNot { it == identity })
        }
        val unfiled = value.unfiledOrder.filterNot { it == identity }.toMutableList()
        val updatedFolders = if (folderId == null) {
            if (
                insertBefore != null &&
                insertBefore != identity &&
                folderFor(value, insertBefore) == null &&
                insertBefore !in unfiled
            ) {
                unfiled.add(insertBefore)
            }
            val index = insertBefore?.let(unfiled::indexOf)?.takeIf { it >= 0 } ?: unfiled.size
            unfiled.add(index, identity)
            cleanedFolders
        } else {
            cleanedFolders.map { folder ->
                if (folder.id != folderId) folder else {
                    val members = folder.members.toMutableList()
                    val index = insertBefore?.let(members::indexOf)?.takeIf { it >= 0 } ?: members.size
                    members.add(index, identity)
                    folder.copy(members = members)
                }
            }
        }
        return normalize(value.copy(folders = updatedFolders, unfiledOrder = unfiled))
    }

    /** Reorder an unfiled playlist by moving it immediately before [target]. */
    fun moveUnfiledBefore(
        value: DesktopPlaylistOrganization,
        identity: DesktopPlaylistOrganizationIdentity,
        target: DesktopPlaylistOrganizationIdentity,
    ): DesktopPlaylistOrganization {
        if (identity == target) return value
        if (folderFor(value, identity) != null || folderFor(value, target) != null) return value
        val current = value.unfiledOrder.filterNot { it == identity }.toMutableList()
        if (target !in current) current.add(target)
        val index = current.indexOf(target)
        if (index < 0) return value
        current.add(index, identity)
        return value.copy(unfiledOrder = current.distinct())
    }

    /** Reorder members within one folder by moving [identity] immediately before [target]. */
    fun moveFolderMemberBefore(
        value: DesktopPlaylistOrganization,
        folderId: String,
        identity: DesktopPlaylistOrganizationIdentity,
        target: DesktopPlaylistOrganizationIdentity,
    ): DesktopPlaylistOrganization {
        if (identity == target) return value
        return value.copy(folders = value.folders.map { folder ->
            if (folder.id != folderId) return@map folder
            val members = folder.members.toMutableList()
            if (identity !in members || target !in members) return@map folder
            members.remove(identity)
            val index = members.indexOf(target)
            if (index >= 0) members.add(index, identity)
            folder.copy(members = members)
        })
    }

    /** Reorder unpinned folders by moving [folderId] immediately before [targetFolderId]. */
    fun moveFolderBefore(
        value: DesktopPlaylistOrganization,
        folderId: String,
        targetFolderId: String,
    ): DesktopPlaylistOrganization {
        if (folderId == targetFolderId) return value
        val order = value.folderOrder.toMutableList()
        if (folderId !in order || targetFolderId !in order) return value
        order.remove(folderId)
        val index = order.indexOf(targetFolderId)
        if (index < 0) return value
        order.add(index, folderId)
        return value.copy(folderOrder = order)
    }

    fun folderFor(
        value: DesktopPlaylistOrganization,
        identity: DesktopPlaylistOrganizationIdentity,
    ): String? = value.folders.firstOrNull { identity in it.members }?.id

    /** Orders unfiled playlists using the selected view without mutating provider data. */
    fun orderedUnfiled(
        value: DesktopPlaylistOrganization,
        available: Map<DesktopPlaylistOrganizationIdentity, String>,
    ): List<DesktopPlaylistOrganizationIdentity> {
        val foldered = value.folders.flatMapTo(HashSet()) { it.members }
        // LinkedHashMap-backed input maps preserve the provider's original sequence.
        val providerOrder = available.keys.filterNot(foldered::contains)
        val saved = value.unfiledOrder.filter { it in providerOrder }.distinct()
        val savedSet = saved.toSet()
        return when (value.unfiledSortMode) {
            DesktopPlaylistSidebarSortMode.PROVIDER_ORDER -> providerOrder
            DesktopPlaylistSidebarSortMode.TITLE_ASC ->
                providerOrder.sortedBy { available[it].orEmpty().lowercase() }
            DesktopPlaylistSidebarSortMode.TITLE_DESC ->
                providerOrder.sortedByDescending { available[it].orEmpty().lowercase() }
            DesktopPlaylistSidebarSortMode.MANUAL ->
                saved + providerOrder.filterNot(savedSet::contains)
        }
    }

    /** Use the saved folder-member order; unavailable entries stay in storage but are not drawn. */
    fun orderedFolderMembers(
        folder: DesktopPlaylistFolder,
        available: Map<DesktopPlaylistOrganizationIdentity, String>,
    ): List<DesktopPlaylistOrganizationIdentity> =
        folder.members.filter { it in available }.distinct()

    fun orderedFolders(
        value: DesktopPlaylistOrganization,
        excluded: Set<String> = emptySet(),
    ): List<DesktopPlaylistFolder> {
        val byId = value.folders.associateBy(DesktopPlaylistFolder::id)
        val ordered = value.folderOrder.mapNotNull(byId::get)
        return ordered.filterNot { it.id in excluded } +
            value.folders.filter { it.id !in excluded && it.id !in value.folderOrder }
    }

    private fun validIdentity(identity: DesktopPlaylistOrganizationIdentity): Boolean =
        when (identity) {
            is DesktopPlaylistOrganizationIdentity.Remote ->
                identity.accountId.isNotBlank() && identity.browseId.isNotBlank()
            is DesktopPlaylistOrganizationIdentity.Local -> identity.localPlaylistId.isNotBlank()
        }
}

/** Persistent local organization; it never edits the remote or local playlist contents. */
internal object DesktopPlaylistOrganizationState {
    private const val KEY = "playlist_organization_v1"
    private val persistence = DesktopPersistence()
    private val _value = MutableStateFlow(
        DesktopPlaylistOrganizationStore.decode(persistence.string(KEY, "")),
    )
    val value: StateFlow<DesktopPlaylistOrganization> = _value

    private fun update(transform: (DesktopPlaylistOrganization) -> DesktopPlaylistOrganization) {
        val next = DesktopPlaylistOrganizationStore.normalize(transform(_value.value))
        if (next == _value.value) return
        persistence.saveString(KEY, DesktopPlaylistOrganizationStore.encode(next))
        _value.value = next
    }

    fun createFolder(name: String, colorArgb: Long = DesktopPlaylistFolder.DEFAULT_COLOR_ARGB): String? {
        val id = UUID.randomUUID().toString()
        val before = _value.value
        update { DesktopPlaylistOrganizationStore.createFolder(it, id, name, colorArgb) }
        return id.takeIf { _value.value != before }
    }

    fun renameFolder(folderId: String, name: String) =
        update { DesktopPlaylistOrganizationStore.renameFolder(it, folderId, name) }

    fun setFolderColor(folderId: String, colorArgb: Long) =
        update { DesktopPlaylistOrganizationStore.setFolderColor(it, folderId, colorArgb) }

    fun setFolderCollapsed(folderId: String, collapsed: Boolean) =
        update { DesktopPlaylistOrganizationStore.setFolderCollapsed(it, folderId, collapsed) }

    fun deleteFolder(folderId: String) =
        update { DesktopPlaylistOrganizationStore.deleteFolder(it, folderId) }

    fun movePlaylist(
        identity: DesktopPlaylistOrganizationIdentity,
        folderId: String?,
        insertBefore: DesktopPlaylistOrganizationIdentity? = null,
    ) = update { DesktopPlaylistOrganizationStore.movePlaylist(it, identity, folderId, insertBefore) }

    fun moveUnfiledBefore(identity: DesktopPlaylistOrganizationIdentity, target: DesktopPlaylistOrganizationIdentity) =
        update { DesktopPlaylistOrganizationStore.moveUnfiledBefore(it, identity, target) }

    fun moveFolderMemberBefore(
        folderId: String,
        identity: DesktopPlaylistOrganizationIdentity,
        target: DesktopPlaylistOrganizationIdentity,
    ) = update { DesktopPlaylistOrganizationStore.moveFolderMemberBefore(it, folderId, identity, target) }

    fun moveFolderBefore(folderId: String, targetFolderId: String) =
        update { DesktopPlaylistOrganizationStore.moveFolderBefore(it, folderId, targetFolderId) }

    fun setUnfiledSortMode(mode: DesktopPlaylistSidebarSortMode) =
        update { it.copy(unfiledSortMode = mode) }
}

/** The native drag payload contains only a random token; identities remain in this process. */
internal sealed interface DesktopPlaylistOrganizationDragItem {
    data class Playlist(val identity: DesktopPlaylistOrganizationIdentity) : DesktopPlaylistOrganizationDragItem
    data class Folder(val folderId: String) : DesktopPlaylistOrganizationDragItem
}
