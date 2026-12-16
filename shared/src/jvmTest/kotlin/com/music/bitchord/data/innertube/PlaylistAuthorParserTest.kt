package com.music.bitchord.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaylistAuthorParserTest {
    private fun response(facepile: String = """"facepile": {}""") = Json.parseToJsonElement(
        """
        {
          "header": {
            "musicResponsiveHeaderRenderer": {
              "title": {"runs": [{"text": "Road trip"}]},
              $facepile
            }
          }
        }
        """.trimIndent(),
    )

    private fun ownerFacepile(
        command: String = """"browseEndpoint":{"browseId":"UCcreator123"}""",
    ) = """
        "facepile": {
          "avatarStackViewModel": {
            "text": {"content": "Matheus"},
            "avatars": [{
              "avatarViewModel": {
                "image": {
                  "sources": [
                    {"url": "https://images.example/avatar-48.jpg", "width": 48},
                    {"url": "https://images.example/avatar-128.jpg", "width": 128}
                  ]
                }
              }
            }],
            "rendererContext": {
              "commandContext": {
                "onTap": {
                  "innertubeCommand": {$command}
                }
              }
            }
          }
        }
    """.trimIndent()

    @Test
    fun parsesNameChannelIdentityAndLargestAvatarForASingleCreator() {
        val parsed = InnertubeParser.parseBrowseHeader(response(ownerFacepile()))

        assertEquals("Road trip", parsed?.title)
        assertEquals("Matheus", parsed?.authorName)
        assertEquals("UCcreator123", parsed?.authorBrowseId)
        assertEquals("https://images.example/avatar-128.jpg", parsed?.authorThumbnailUrl)
        assertFalse(parsed?.collaborative == true)
    }

    @Test
    fun doesNotMisidentifyAPlaylistCollaborationAsOneOwnersProfile() {
        val facepile = ownerFacepile(
            """"browseEndpoint":{"browseId":"UCcreator123"},
              "showEngagementPanelEndpoint":{"identifier":{"tag":"PAplaylist_collaborate"}}""",
        )
        val parsed = InnertubeParser.parseBrowseHeader(response(facepile))

        assertTrue(parsed?.collaborative == true)
        assertNull(parsed?.authorName)
        assertNull(parsed?.authorBrowseId)
        assertNull(parsed?.authorThumbnailUrl)
    }

    @Test
    fun leavesCreatorFieldsEmptyWhenTheHeaderHasNoFacepile() {
        val parsed = InnertubeParser.parseBrowseHeader(response())

        assertEquals("Road trip", parsed?.title)
        assertNull(parsed?.authorName)
        assertNull(parsed?.authorBrowseId)
        assertNull(parsed?.authorThumbnailUrl)
        assertFalse(parsed?.collaborative == true)
    }
}
