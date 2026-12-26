package com.music.bitchord.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaylistTrackCountParserTest {
    private fun response(secondSubtitle: String?) = Json.parseToJsonElement(
        """
        {
          "header": {
            "musicResponsiveHeaderRenderer": {
              "title": {"runs": [{"text": "Playlist"}]},
              ${secondSubtitle?.let { "\"secondSubtitle\": { \"runs\": [{ \"text\": \"${it}\" }] }," }.orEmpty()}
              "thumbnail": {}
            }
          }
        }
        """.trimIndent(),
    )

    @Test
    fun parsesExactCountsWithThousandsSeparators() {
        assertEquals(1234, InnertubeParser.parseBrowseHeader(response("1,234 songs"))?.trackCount)
        assertEquals(9876, InnertubeParser.parseBrowseHeader(response("9.876 tracks"))?.trackCount)
    }

    @Test
    fun parsesPortugueseCountLabels() {
        assertEquals(42, InnertubeParser.parseBrowseHeader(response("42 músicas"))?.trackCount)
        assertEquals(15, InnertubeParser.parseBrowseHeader(response("15 faixas"))?.trackCount)
    }

    @Test
    fun doesNotTreatCompactRoundedCountsAsExact() {
        assertNull(InnertubeParser.parseBrowseHeader(response("1.2K songs"))?.trackCount)
    }

    @Test
    fun joinsFragmentedRunsBeforeParsingExactCount() {
        val fragmented = Json.parseToJsonElement(
            """
            {
              "header": {
                "musicResponsiveHeaderRenderer": {
                  "title": {"runs": [{"text": "Playlist"}]},
                  "secondSubtitle": {
                    "runs": [{"text": "1"}, {"text": ",234"}, {"text": " songs"}]
                  },
                  "thumbnail": {}
                }
              }
            }
            """.trimIndent(),
        )
        assertEquals(1234, InnertubeParser.parseBrowseHeader(fragmented)?.trackCount)
    }

    @Test
    fun acceptsExactCountFromSubtitleWhenSecondSubtitleIsAbsent() {
        val alternate = Json.parseToJsonElement(
            """
            {
              "header": {
                "musicResponsiveHeaderRenderer": {
                  "title": {"runs": [{"text": "Playlist"}]},
                  "subtitle": {"runs": [{"text": "56"}, {"text": " faixas"}]},
                  "thumbnail": {}
                }
              }
            }
            """.trimIndent(),
        )
        assertEquals(56, InnertubeParser.parseBrowseHeader(alternate)?.trackCount)
    }

    @Test
    fun leavesCountUnknownWhenSecondSubtitleHasNoTrackTotal() {
        assertNull(InnertubeParser.parseBrowseHeader(response("Private playlist"))?.trackCount)
        assertNull(InnertubeParser.parseBrowseHeader(response(null))?.trackCount)
    }
}
