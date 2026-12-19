package com.music.bitchord.data.innertube

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaylistEditResponseTest {
    @Test
    fun recognizesTheLanguageIndependentAddAnywayCommand() {
        val response = Json.parseToJsonElement(
            """
            {
              "status": "STATUS_FAILED",
              "actions": [{
                "addToToastAction": {
                  "item": {
                    "notificationActionRenderer": {
                      "responseText": {
                        "runs": [{"text": "This track is already in the playlist"}]
                      },
                      "actionButton": {
                        "buttonRenderer": {
                          "command": {
                            "playlistEditEndpoint": {
                              "actions": [{
                                "action": "ACTION_ADD_VIDEO",
                                "addedVideoId": "video-1",
                                "dedupeOption": "DEDUPE_OPTION_SKIP"
                              }]
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }]
            }
            """.trimIndent(),
        ).jsonObject

        assertTrue(PlaylistEditResponse.offersAddAnyway(response))
        assertEquals(
            "This track is already in the playlist",
            PlaylistEditResponse.refusalText(response),
        )
    }

    @Test
    fun doesNotTreatAnOrdinaryRefusalAsADuplicate() {
        val response = Json.parseToJsonElement(
            """
            {
              "status": "STATUS_FAILED",
              "actions": [{
                "addToToastAction": {
                  "item": {
                    "notificationActionRenderer": {
                      "responseText": {
                        "runs": [{"text": "This playlist cannot be edited"}]
                      }
                    }
                  }
                }
              }]
            }
            """.trimIndent(),
        ).jsonObject

        assertFalse(PlaylistEditResponse.offersAddAnyway(response))
        assertEquals("This playlist cannot be edited", PlaylistEditResponse.refusalText(response))
    }

    @Test
    fun createsTheOverrideOnlyForAnExplicitAddAnywayRetry() {
        val normal = PlaylistEditResponse.addVideoAction("video-1")
        val anyway = PlaylistEditResponse.addVideoAction("video-1", addAnyway = true)

        assertEquals(null, normal["dedupeOption"])
        assertEquals(
            "DEDUPE_OPTION_SKIP",
            anyway["dedupeOption"]?.toString()?.trim('"'),
        )
    }

    @Test
    fun readsAddedPlaylistEntryIdsWithoutInventingMissingOnes() {
        val response = Json.parseToJsonElement(
            """
            {
              "playlistEditResults": [
                {
                  "playlistEditVideoAddedResultData": {
                    "videoId": "video-1",
                    "setVideoId": "entry-1"
                  }
                },
                {
                  "playlistEditVideoAddedResultData": {
                    "videoId": "video-2"
                  }
                }
              ]
            }
            """.trimIndent(),
        ).jsonObject

        assertEquals(mapOf("video-1" to "entry-1"), PlaylistEditResponse.addedEntries(response))
        assertEquals(listOf("video-1" to "entry-1"), PlaylistEditResponse.addedEntryList(response))
    }

    @Test
    fun preservesSeparateEntryIdsWhenTheSameVideoIsAddedTwice() {
        val response = Json.parseToJsonElement(
            """
            {
              "playlistEditResults": [
                {"playlistEditVideoAddedResultData":{"videoId":"same-video","setVideoId":"entry-one"}},
                {"playlistEditVideoAddedResultData":{"videoId":"same-video","setVideoId":"entry-two"}}
              ]
            }
            """.trimIndent(),
        ).jsonObject

        assertEquals(
            listOf("same-video" to "entry-one", "same-video" to "entry-two"),
            PlaylistEditResponse.addedEntryList(response),
        )
        assertEquals(mapOf("same-video" to "entry-two"), PlaylistEditResponse.addedEntries(response))
    }
}
