package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPlaylistPinsTest {
    @Test
    fun `typed pins round trip and preserve mixed ordering`() {
        val pins = listOf(
            DesktopPlaylistPin.Remote("account-a", "VLremote-one"),
            DesktopPlaylistPin.Local("local-one"),
            DesktopPlaylistPin.Remote("account-b", "VLremote-two"),
            DesktopPlaylistPin.UnassignedLegacy("VLlegacy"),
        )

        assertEquals(pins, DesktopPlaylistPinStore.decode(DesktopPlaylistPinStore.encode(pins)))
    }

    @Test
    fun `legacy ids migrate as unassigned and remain excluded from active account pins`() {
        val migration = DesktopPlaylistPinStore.migrate(
            legacyRaw = "VLold-one\nVLold-two\nVLold-one\n",
            typedRaw = "",
            migrationComplete = false,
        )

        assertTrue(migration.needsPersist)
        assertEquals(
            listOf(
                DesktopPlaylistPin.UnassignedLegacy("VLold-one"),
                DesktopPlaylistPin.UnassignedLegacy("VLold-two"),
            ),
            migration.pins,
        )
        assertEquals(emptyList(), DesktopPlaylistPinStore.activePins(migration.pins, "account-a"))
        assertEquals(emptyList(), DesktopPlaylistPinStore.remoteBrowseIds(migration.pins, "account-a"))
        assertTrue(DesktopPlaylistPinStore.hasUnassignedLegacy(migration.pins, "VLold-one"))
    }

    @Test
    fun `migration merges existing typed pins without discarding old ids`() {
        val typed = listOf(
            DesktopPlaylistPin.Local("local-one"),
            DesktopPlaylistPin.Remote("account-a", "VLcurrent"),
        )
        val migration = DesktopPlaylistPinStore.migrate(
            legacyRaw = "VLlegacy",
            typedRaw = DesktopPlaylistPinStore.encode(typed),
            migrationComplete = false,
        )

        assertEquals(
            typed + DesktopPlaylistPin.UnassignedLegacy("VLlegacy"),
            migration.pins,
        )
        assertTrue(migration.needsPersist)
    }

    @Test
    fun `completed migration does not reimport the preserved legacy preference`() {
        val typed = listOf(DesktopPlaylistPin.Local("local-one"))

        val migration = DesktopPlaylistPinStore.migrate(
            legacyRaw = "VLlegacy",
            typedRaw = DesktopPlaylistPinStore.encode(typed),
            migrationComplete = true,
        )

        assertEquals(typed, migration.pins)
        assertFalse(migration.needsPersist)
    }

    @Test
    fun `remote pins are isolated by account while local pins keep their mixed order`() {
        val pins = listOf(
            DesktopPlaylistPin.Remote("account-a", "VL-a-one"),
            DesktopPlaylistPin.Local("local-one"),
            DesktopPlaylistPin.Remote("account-b", "VL-b"),
            DesktopPlaylistPin.Remote("account-a", "VL-a-two"),
            DesktopPlaylistPin.Local("local-two"),
        )

        assertEquals(
            listOf(
                DesktopPlaylistPin.Remote("account-a", "VL-a-one"),
                DesktopPlaylistPin.Local("local-one"),
                DesktopPlaylistPin.Remote("account-a", "VL-a-two"),
                DesktopPlaylistPin.Local("local-two"),
            ),
            DesktopPlaylistPinStore.activePins(pins, "account-a"),
        )
        assertEquals(
            listOf("VL-a-one", "VL-a-two"),
            DesktopPlaylistPinStore.remoteBrowseIds(pins, "account-a"),
        )
        assertEquals(
            listOf("VL-b"),
            DesktopPlaylistPinStore.remoteBrowseIds(pins, "account-b"),
        )
        assertEquals(
            listOf(DesktopPlaylistPin.Local("local-one"), DesktopPlaylistPin.Local("local-two")),
            DesktopPlaylistPinStore.activePins(pins, null),
        )
    }

    @Test
    fun `clicking a legacy pin explicitly assigns it to the selected account in place`() {
        val pins = listOf(
            DesktopPlaylistPin.Remote("account-a", "VLexisting"),
            DesktopPlaylistPin.UnassignedLegacy("VLlegacy"),
            DesktopPlaylistPin.Local("local-one"),
        )

        val assigned = DesktopPlaylistPinStore.toggleRemote(pins, "account-b", "VLlegacy")

        assertEquals(
            listOf(
                DesktopPlaylistPin.Remote("account-a", "VLexisting"),
                DesktopPlaylistPin.Remote("account-b", "VLlegacy"),
                DesktopPlaylistPin.Local("local-one"),
            ),
            assigned,
        )
        assertFalse(assigned.any { it is DesktopPlaylistPin.UnassignedLegacy })
    }

    @Test
    fun `remote pin toggles are account scoped and reject empty identities`() {
        val initial = listOf(DesktopPlaylistPin.Remote("account-a", "VLplaylist"))

        assertEquals(
            initial,
            DesktopPlaylistPinStore.toggleRemote(initial, "", "VLother"),
        )
        assertEquals(
            initial,
            DesktopPlaylistPinStore.toggleRemote(initial, "account-a", ""),
        )
        val accountBPins = DesktopPlaylistPinStore.toggleRemote(initial, "account-b", "VLplaylist")
        assertEquals(
            initial + DesktopPlaylistPin.Remote("account-b", "VLplaylist"),
            accountBPins,
        )
        assertEquals(listOf("VLplaylist"), DesktopPlaylistPinStore.remoteBrowseIds(accountBPins, "account-a"))
        assertEquals(listOf("VLplaylist"), DesktopPlaylistPinStore.remoteBrowseIds(accountBPins, "account-b"))
        assertEquals(
            listOf(DesktopPlaylistPin.Remote("account-b", "VLplaylist")),
            DesktopPlaylistPinStore.toggleRemote(accountBPins, "account-a", "VLplaylist"),
        )
    }

    @Test
    fun `local pins toggle by local playlist id only`() {
        val pins = listOf(DesktopPlaylistPin.Remote("account-a", "VLplaylist"))

        val pinned = DesktopPlaylistPinStore.toggleLocal(pins, "local-id")
        assertEquals(pins + DesktopPlaylistPin.Local("local-id"), pinned)
        assertEquals(pins, DesktopPlaylistPinStore.toggleLocal(pinned, "local-id"))
        assertEquals(pins, DesktopPlaylistPinStore.toggleLocal(pins, ""))
    }

    @Test
    fun `malformed typed entries are ignored and duplicate identities collapse`() {
        val valid = DesktopPlaylistPin.Remote("account-a", "VLplaylist")
        val encoded = listOf(
            DesktopPlaylistPinStore.encode(listOf(valid)),
            // Valid Base64 alphabet, but malformed UTF-8 bytes; never accept replacement characters as IDs.
            "r|not-base64|not-base64",
            "r|%%%|%%%",
            "l|",
            DesktopPlaylistPinStore.encode(listOf(valid)),
        ).joinToString("\n")

        assertEquals(listOf(valid), DesktopPlaylistPinStore.decode(encoded))
    }

    @Test
    fun `missing remote ids remain stored for later recovery`() {
        val pins = listOf(DesktopPlaylistPin.Remote("account-a", "VLtemporarily-missing"))

        assertEquals(pins, DesktopPlaylistPinStore.decode(DesktopPlaylistPinStore.encode(pins)))
        assertEquals(
            listOf("VLtemporarily-missing"),
            DesktopPlaylistPinStore.remoteBrowseIds(pins, "account-a"),
        )
    }
    @Test
    fun `folder pins round trip and stay in the mixed order`() {
        val pins = listOf(
            DesktopPlaylistPin.Remote("account-a", "VLone"),
            DesktopPlaylistPin.Folder("folder-one"),
            DesktopPlaylistPin.Local("local-one"),
        )

        assertEquals(pins, DesktopPlaylistPinStore.decode(DesktopPlaylistPinStore.encode(pins)))
        assertEquals(pins, DesktopPlaylistPinStore.activePins(pins, "account-a"))
    }

    @Test
    fun `reordering active pins preserves other accounts in their original slots`() {
        val accountAOne = DesktopPlaylistPin.Remote("account-a", "VLone")
        val accountB = DesktopPlaylistPin.Remote("account-b", "VLother")
        val folder = DesktopPlaylistPin.Folder("folder-one")
        val accountATwo = DesktopPlaylistPin.Remote("account-a", "VLtwo")
        val original = listOf(accountAOne, accountB, folder, accountATwo)

        val reordered = DesktopPlaylistPinStore.moveActivePinBefore(
            original,
            "account-a",
            accountATwo,
            accountAOne,
        )

        assertEquals(listOf(accountATwo, accountB, accountAOne, folder), reordered)
        assertEquals(listOf("VLtwo", "VLone"), DesktopPlaylistPinStore.remoteBrowseIds(reordered, "account-a"))
    }

    @Test
    fun `folder pin toggles without modifying playlist pins`() {
        val remote = DesktopPlaylistPin.Remote("account-a", "VLone")
        val initial = listOf(remote)
        val pinned = DesktopPlaylistPinStore.toggleFolder(initial, "folder-one")

        assertEquals(listOf(remote, DesktopPlaylistPin.Folder("folder-one")), pinned)
        assertEquals(initial, DesktopPlaylistPinStore.toggleFolder(pinned, "folder-one"))
        assertEquals(initial, DesktopPlaylistPinStore.toggleFolder(initial, ""))
    }

}
