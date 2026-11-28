package com.dongyaowei.cardlibrary.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerReportSerializationTest {
    @Test
    fun decodesLegacyPayloadWithoutGainFields() {
        val legacy = """
            {
              "profile": {
                "name": "Legacy",
                "tag": "#ABC123",
                "personalBest": 1000,
                "clanName": "Clan"
              },
              "cards": [],
              "raritySummaries": [],
              "totalMissing": 0,
              "maxLevelCount": 0,
              "overallProgress": 100.0,
              "queriedAtMillis": 123
            }
        """.trimIndent()

        val report = Json.decodeFromString<PlayerReport>(legacy)

        assertEquals(emptyList<CardGain>(), report.cardGains)
        assertNull(report.comparedToQueriedAtMillis)
    }

    @Test
    fun persistsGainComparisonFields() {
        val report = PlayerReport(
            profile = PlayerProfile("Player", "#ABC123", 1000, "Clan"),
            cards = emptyList(),
            raritySummaries = emptyList(),
            totalMissing = 0,
            maxLevelCount = 0,
            overallProgress = 100.0,
            queriedAtMillis = 200,
            cardGains = listOf(CardGain("/card/a", "A", 12)),
            comparedToQueriedAtMillis = 100,
        )

        val encoded = Json.encodeToString(PlayerReport.serializer(), report)
        val decoded = Json.decodeFromString(PlayerReport.serializer(), encoded)

        assertEquals(report.cardGains, decoded.cardGains)
        assertEquals(100L, decoded.comparedToQueriedAtMillis)
        assertNull(decoded.totalPlayTimeHours)
        assertNull(decoded.totalGames)
    }
}
