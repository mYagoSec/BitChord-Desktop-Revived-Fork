package com.music.bitchord.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PlaylistShelfContinuationParserTest {
    @Test
    fun playlistShelfFallsBackToResponseContinuationWhenTokenIsOutsideShelf() {
        val response = Json.parseToJsonElement(
            """
            {
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "secondaryContents": {
                    "musicPlaylistShelfRenderer": { "contents": [] },
                    "continuationItemRenderer": {
                      "continuationEndpoint": {
                        "continuationCommand": { "token": "playlist-next-page" }
                      }
                    }
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val page = InnertubeParser.parsePlaylistShelf(response)

        assertNotNull(page)
        assertEquals("playlist-next-page", page.continuation)
    }

    @Test
    fun playlistShelfPrefersDirectContinuationWhenSuggestionsHasItsOwnRefreshToken() {
        val response = Json.parseToJsonElement(
            """
            {
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "secondaryContents": {
                    "musicPlaylistShelfRenderer": { "contents": [] },
                    "continuationItemRenderer": {
                      "continuationEndpoint": {
                        "continuationCommand": { "token": "playlist-next-page" }
                      }
                    },
                    "musicShelfRenderer": {
                      "title": { "runs": [{ "text": "Suggestions" }] },
                      "contents": [
                        {
                          "continuationItemRenderer": {
                            "continuationEndpoint": {
                              "continuationCommand": { "token": "suggestions-refresh" }
                            }
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val page = InnertubeParser.parsePlaylistShelf(response)

        assertNotNull(page)
        assertEquals("playlist-next-page", page.continuation)
    }

    @Test
    fun playlistShelfDoesNotBorrowSuggestionsContinuation() {
        val response = Json.parseToJsonElement(
            """
            {
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "secondaryContents": {
                    "musicPlaylistShelfRenderer": { "contents": [] },
                    "musicShelfRenderer": {
                      "title": { "runs": [{ "text": "Suggestions" }] },
                      "contents": [
                        {
                          "continuationItemRenderer": {
                            "continuationEndpoint": {
                              "continuationCommand": { "token": "suggestions-refresh" }
                            }
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
            """.trimIndent(),
        )

        val page = InnertubeParser.parsePlaylistShelf(response)

        assertNotNull(page)
        assertNull(page.continuation)
    }
}
