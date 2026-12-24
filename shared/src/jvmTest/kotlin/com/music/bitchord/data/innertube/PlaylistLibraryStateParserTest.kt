package com.music.bitchord.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class PlaylistLibraryStateParserTest {
    private fun publicPlaylist(saved: Boolean) = Json.parseToJsonElement(
        """
        {
          "header": {
            "musicResponsiveHeaderRenderer": {
              "title": {"runs": [{"text": "Community playlist"}]},
              "buttons": [
                {
                  "toggleButtonRenderer": {
                    "defaultIcon": {"iconType": "BOOKMARK_BORDER"},
                    "toggledIcon": {"iconType": "BOOKMARK"},
                    "isToggled": $saved
                  }
                },
                {
                  "musicPlayButtonRenderer": {
                    "playNavigationEndpoint": {
                      "watchEndpoint": {"playlistId": "VLPLcommunity123"}
                    }
                  }
                }
              ]
            }
          }
        }
        """.trimIndent(),
    )

    @Test
    fun `a public playlist can be saved without being owned by the active account`() {
        val state = InnertubeParser.parseLibraryState(publicPlaylist(saved = false))

        assertNotNull(state)
        assertEquals("VLPLcommunity123", state.playlistId)
        assertEquals(false, state.saved)
    }

    @Test
    fun `a public playlist reports its saved state for removal from the library`() {
        val state = InnertubeParser.parseLibraryState(publicPlaylist(saved = true))

        assertNotNull(state)
        assertEquals("VLPLcommunity123", state.playlistId)
        assertEquals(true, state.saved)
    }
}
