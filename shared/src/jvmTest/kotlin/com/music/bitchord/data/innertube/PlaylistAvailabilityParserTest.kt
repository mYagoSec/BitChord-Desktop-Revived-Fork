package com.music.bitchord.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaylistAvailabilityParserTest {
    private fun response(row: String) =
        """
        {
          "contents": {
            "twoColumnBrowseResultsRenderer": {
              "secondaryContents": {
                "musicPlaylistShelfRenderer": {
                  "contents": [
                    {"musicResponsiveListItemRenderer": $row}
                  ]
                }
              }
            }
          }
        }
        """.trimIndent()

    private fun row(extra: String = "") =
        """
        {
          "flexColumns": [
            {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"A track"}]}}},
            {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"An artist"}]}}}
          ],
          $extra
          "playlistItemData":{"playlistSetVideoId":"entry-1","videoId":"video-1"}
        }
        """.trimIndent()

    @Test
    fun playablePlaylistTrackRemainsAvailable() {
        val parsed = InnertubeParser.parsePlaylistShelf(
            Json.parseToJsonElement(response(row())),
        )!!.songs.single()

        assertEquals("video-1", parsed.videoId)
        assertEquals("entry-1", parsed.setVideoId)
        assertTrue(parsed.isAvailable)
    }

    @Test
    fun greyedOutPlaylistTrackIsRetainedAndUsesItsRemovalIds() {
        val unavailableRow = """
            {
              "flexColumns": [
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Unavailable track"}]}}},
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Unknown artist"}]}}}
              ],
              "musicItemRendererDisplayPolicy":"MUSIC_ITEM_RENDERER_DISPLAY_POLICY_GREY_OUT",
              "menu":{"menuRenderer":{"items":[
                {"menuServiceItemRenderer":{"serviceEndpoint":{"playlistEditEndpoint":{
                  "actions":[
                    {"action":"ACTION_REMOVE_VIDEO","setVideoId":"removed-entry","removedVideoId":"removed-video"}
                  ]
                }}}}
              ]}}
            }
        """.trimIndent()

        val parsed = InnertubeParser.parsePlaylistShelf(
            Json.parseToJsonElement(response(unavailableRow)),
        )!!.songs.single()

        assertEquals("removed-video", parsed.videoId)
        assertEquals("removed-entry", parsed.setVideoId)
        assertFalse(parsed.isAvailable)
        assertEquals("Unavailable track", parsed.title)
    }

    @Test
    fun ordinaryRowsAreNotMarkedUnavailableWhenThePolicyIsAbsent() {
        val parsed = InnertubeParser.parsePlaylistShelf(
            Json.parseToJsonElement(response(row())),
        )!!.songs.single()

        assertTrue(parsed.isAvailable)
    }

    @Test
    fun unrelatedRemovalMenuItemsAreNotUsedAsPlaylistEntryIds() {
        val ordinaryRow = row(
            """
            "menu":{"menuRenderer":{"items":[
              {"menuServiceItemRenderer":{"serviceEndpoint":{"feedbackEndpoint":{"feedbackToken":"not-a-playlist-edit"}}}}
            ]}},
            """.trimIndent(),
        )
        val parsed = InnertubeParser.parsePlaylistShelf(
            Json.parseToJsonElement(response(ordinaryRow)),
        )!!.songs.single()

        assertEquals("entry-1", parsed.setVideoId)
        assertEquals("video-1", parsed.videoId)
        assertTrue(parsed.isAvailable)
    }
    @Test
    fun viewCountExtractionKeepsViewsSeparateFromPlaysAndTrackTotals() {
        assertEquals(
            "2.4M views",
            InnertubeParser.parseTrackViewCount(listOf("Artist", "2.4M views", "3:18")),
        )
        assertEquals(null, InnertubeParser.parseTrackViewCount(listOf("Artist", "1.2M plays", "3:18")))
        assertEquals(null, InnertubeParser.parseTrackViewCount(listOf("Artist", "12 songs", "3:18")))
        assertEquals(null, InnertubeParser.parseTrackViewCount(listOf("50 Cent", "3:18")))
    }

}
