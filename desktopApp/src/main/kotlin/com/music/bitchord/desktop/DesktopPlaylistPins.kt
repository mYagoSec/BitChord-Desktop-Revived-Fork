package com.music.bitchord.desktop

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * A playlist pin has an explicit owner. Legacy IDs intentionally have no owner until the
 * listener explicitly assigns the matching playlist while viewing an account.
 */
internal sealed interface DesktopPlaylistPin {
    data class Remote(val accountId: String, val browseId: String) : DesktopPlaylistPin
    data class Local(val localPlaylistId: String) : DesktopPlaylistPin
    data class UnassignedLegacy(val browseId: String) : DesktopPlaylistPin
}

internal data class DesktopPlaylistPinMigration(
    val pins: List<DesktopPlaylistPin>,
    val needsPersist: Boolean,
)

/** Pure storage and projection rules for the desktop sidebar's mixed playlist pins. */
internal object DesktopPlaylistPinStore {
    fun encode(pins: List<DesktopPlaylistPin>): String =
        pins.distinct().joinToString("\n", transform = ::encodePin)

    fun decode(encoded: String): List<DesktopPlaylistPin> =
        encoded.lineSequence()
            .map { it.removeSuffix("\r") }
            .filter(String::isNotBlank)
            .mapNotNull(::decodePin)
            .distinct()
            .toList()

    /**
     * Read the old unscoped newline list once. Keep every old ID as UnassignedLegacy; the legacy
     * preference itself is deliberately left untouched so a failed upgrade remains recoverable.
     */
    fun migrate(
        legacyRaw: String,
        typedRaw: String,
        migrationComplete: Boolean,
    ): DesktopPlaylistPinMigration {
        val current = decode(typedRaw)
        if (migrationComplete) return DesktopPlaylistPinMigration(current, needsPersist = false)

        val legacy = legacyRaw.lineSequence()
            .map { it.removeSuffix("\r") }
            .filter(String::isNotBlank)
            .map { DesktopPlaylistPin.UnassignedLegacy(it) }
            .toList()
        return DesktopPlaylistPinMigration((current + legacy).distinct(), needsPersist = true)
    }

    /** Remote pins are scoped to the account; local pins are device-local and remain available. */
    fun activePins(
        pins: List<DesktopPlaylistPin>,
        accountId: String?,
    ): List<DesktopPlaylistPin> = pins.filter { pin ->
        when (pin) {
            is DesktopPlaylistPin.Remote -> !accountId.isNullOrBlank() && pin.accountId == accountId
            is DesktopPlaylistPin.Local -> true
            is DesktopPlaylistPin.UnassignedLegacy -> false
        }
    }

    /** Compatibility projection consumed by shared Library/Home playlist ordering. */
    fun remoteBrowseIds(pins: List<DesktopPlaylistPin>, accountId: String?): List<String> =
        activePins(pins, accountId)
            .filterIsInstance<DesktopPlaylistPin.Remote>()
            .map(DesktopPlaylistPin.Remote::browseId)

    fun hasUnassignedLegacy(pins: List<DesktopPlaylistPin>, browseId: String): Boolean =
        pins.any { it is DesktopPlaylistPin.UnassignedLegacy && it.browseId == browseId }

    /**
     * Clicking Pin on a matching legacy playlist is an explicit assignment to [accountId].
     * The replacement stays in the legacy entry's position to preserve the old pin order.
     */
    fun toggleRemote(
        pins: List<DesktopPlaylistPin>,
        accountId: String,
        browseId: String,
    ): List<DesktopPlaylistPin> {
        if (accountId.isBlank() || browseId.isBlank()) return pins
        val target = DesktopPlaylistPin.Remote(accountId, browseId)
        if (target in pins) return pins.filterNot { it == target }

        val legacyIndex = pins.indexOfFirst {
            it is DesktopPlaylistPin.UnassignedLegacy && it.browseId == browseId
        }
        if (legacyIndex < 0) return (pins + target).distinct()

        return pins.toMutableList().apply { set(legacyIndex, target) }.distinct()
    }

    fun toggleLocal(
        pins: List<DesktopPlaylistPin>,
        localPlaylistId: String,
    ): List<DesktopPlaylistPin> {
        if (localPlaylistId.isBlank()) return pins
        val target = DesktopPlaylistPin.Local(localPlaylistId)
        return if (target in pins) pins.filterNot { it == target } else (pins + target).distinct()
    }

    private fun encodePin(pin: DesktopPlaylistPin): String = when (pin) {
        is DesktopPlaylistPin.Remote ->
            "r|${encodeValue(pin.accountId)}|${encodeValue(pin.browseId)}"
        is DesktopPlaylistPin.Local ->
            "l|${encodeValue(pin.localPlaylistId)}"
        is DesktopPlaylistPin.UnassignedLegacy ->
            "u|${encodeValue(pin.browseId)}"
    }

    private fun decodePin(line: String): DesktopPlaylistPin? {
        val fields = line.split('|')
        return when (fields.firstOrNull()) {
            "r" -> if (fields.size == 3) {
                val accountId = decodeValue(fields[1]) ?: return null
                val browseId = decodeValue(fields[2]) ?: return null
                if (accountId.isBlank() || browseId.isBlank()) null
                else DesktopPlaylistPin.Remote(accountId, browseId)
            } else null
            "l" -> if (fields.size == 2) {
                decodeValue(fields[1])
                    ?.takeIf(String::isNotBlank)
                    ?.let { DesktopPlaylistPin.Local(it) }
            } else null
            "u" -> if (fields.size == 2) {
                decodeValue(fields[1])
                    ?.takeIf(String::isNotBlank)
                    ?.let { DesktopPlaylistPin.UnassignedLegacy(it) }
            } else null
            else -> null
        }
    }

    private fun encodeValue(value: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodeValue(value: String): String? =
        runCatching {
            val bytes = Base64.getUrlDecoder().decode(value)
            val decoded = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
            decoded.takeIf { encodeValue(it) == value }
        }.getOrNull()


}
