package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.PlayerProfile
import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.RaritySummary
import com.dongyaowei.cardlibrary.model.ReportCard

object PlayerReportCalculator {
    private val goldByLevel = mapOf(
        1 to 5,
        2 to 20,
        3 to 50,
        4 to 150,
        5 to 400,
        6 to 1_000,
        7 to 2_000,
        8 to 4_000,
        9 to 8_000,
        10 to 15_000,
        11 to 25_000,
        12 to 40_000,
        13 to 60_000,
        14 to 90_000,
        15 to 120_000,
    )

    fun nextGold(level: Int): Int = if (level >= 16) {
        0
    } else {
        goldByLevel[level] ?: error("Missing gold cost for level $level")
    }

    fun goldToMax(level: Int): Int = (level until 16).sumOf(::nextGold)

    fun progress(rarity: Rarity, missingToMax: Int): Double =
        ((rarity.maxTotal - missingToMax).toDouble() / rarity.maxTotal) * 100.0

    fun collectionSize(cards: List<ReportCard>): Int =
        cards.sumOf { it.totalCollected + it.missingToMax }

    fun percentage(total: Int, missing: Int): Double =
        if (total <= 0) 0.0 else (100.0 * (total - missing) / total).coerceIn(0.0, 100.0)

    fun build(
        profile: PlayerProfile,
        cards: List<ReportCard>,
        queriedAtMillis: Long,
    ): PlayerReport {
        val summaries = Rarity.entries.map { rarity ->
            val group = cards.filter { it.rarity == rarity }
            val missing = group.sumOf { it.missingToMax }
            RaritySummary(rarity, missing, percentage(collectionSize(group), missing))
        }
        val totalMissing = summaries.sumOf { it.missingToMax }
        val maxTotal = collectionSize(cards)
        return PlayerReport(
            profile = profile,
            cards = cards,
            raritySummaries = summaries,
            totalMissing = totalMissing,
            maxLevelCount = cards.count { it.level >= 16 },
            overallProgress = percentage(maxTotal, totalMissing),
            queriedAtMillis = queriedAtMillis,
        )
    }
}
