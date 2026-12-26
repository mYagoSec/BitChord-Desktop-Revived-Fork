package com.music.bitchord.data.innertube

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/** The option YouTube Music's own Add anyway command includes in its edit endpoint. */
internal object PlaylistEditResponse {
    const val DEDUPE_OPTION_SKIP = "DEDUPE_OPTION_SKIP"

    fun addVideoAction(videoId: String, addAnyway: Boolean = false): JsonObject =
        buildJsonObject {
            put("action", "ACTION_ADD_VIDEO")
            put("addedVideoId", videoId)
            if (addAnyway) put("dedupeOption", DEDUPE_OPTION_SKIP)
        }

    /**
     * YouTube Music answers a duplicate add with a localized toast and an Add anyway button.
     * The button's nested edit command is language-independent, so use that instead of matching
     * translated response text.
     */
    fun offersAddAnyway(response: JsonObject): Boolean =
        containsAddAnywayAction(response, MAX_DEPTH)

    /** The account-language refusal text, when the response includes one. */
    fun refusalText(response: JsonObject): String? {
        val responseText = findFirst(response, "responseText", MAX_DEPTH)?.textValue()
        val dialogText = findFirst(response, "dialogMessages", MAX_DEPTH)?.textValue()
        return (responseText?.takeIf(String::isNotBlank) ?: dialogText)
            ?.trim()
            ?.trimEnd('.')
            ?.takeIf(String::isNotBlank)
    }

    /** Every returned playlist occurrence, retaining repeated video IDs as separate entries. */
    fun addedEntryList(response: JsonObject): List<Pair<String, String>> {
        val results = response["playlistEditResults"] as? JsonArray ?: return emptyList()
        return results.mapNotNull { result ->
            val added = (result as? JsonObject)
                ?.get("playlistEditVideoAddedResultData") as? JsonObject
                ?: return@mapNotNull null
            val videoId = (added["videoId"] as? JsonPrimitive)?.contentOrNull
                ?: return@mapNotNull null
            val setVideoId = (added["setVideoId"] as? JsonPrimitive)?.contentOrNull
                ?: return@mapNotNull null
            videoId to setVideoId
        }
    }

    /** Compatibility map for callers that do not need to distinguish duplicate occurrences. */
    fun addedEntries(response: JsonObject): Map<String, String> =
        addedEntryList(response).toMap()

    private fun containsAddAnywayAction(element: JsonElement, depth: Int): Boolean {
        if (depth <= 0) return false
        return when (element) {
            is JsonObject -> {
                val action = (element["action"] as? JsonPrimitive)?.contentOrNull
                val dedupe = (element["dedupeOption"] as? JsonPrimitive)?.contentOrNull
                (action == "ACTION_ADD_VIDEO" && dedupe == DEDUPE_OPTION_SKIP) ||
                    element.values.any { containsAddAnywayAction(it, depth - 1) }
            }
            is JsonArray -> element.any { containsAddAnywayAction(it, depth - 1) }
            else -> false
        }
    }

    private fun findFirst(element: JsonElement, key: String, depth: Int): JsonElement? {
        if (depth <= 0) return null
        return when (element) {
            is JsonObject -> element[key]
                ?: element.values.firstNotNullOfOrNull { findFirst(it, key, depth - 1) }
            is JsonArray -> element.firstNotNullOfOrNull { findFirst(it, key, depth - 1) }
            else -> null
        }
    }

    private fun JsonElement.textValue(): String? = when (this) {
        is JsonPrimitive -> if (isString) content else null
        is JsonObject -> {
            val simple = this["simpleText"]?.textValue()
            if (!simple.isNullOrBlank()) {
                simple
            } else {
                (this["runs"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonObject)?.get("text")?.textValue() }
                    ?.joinToString("")
                    ?.takeIf(String::isNotBlank)
            }
        }
        is JsonArray -> mapNotNull { it.textValue() }
            .joinToString(" ")
            .takeIf(String::isNotBlank)
    }

    private const val MAX_DEPTH = 32
}

internal class PlaylistEditRefusedException(
    val status: String,
    val response: JsonObject,
) : IllegalStateException(
    "YouTube Music refused the edit ($status)" +
        PlaylistEditResponse.refusalText(response)?.let { ": $it" }.orEmpty(),
)
