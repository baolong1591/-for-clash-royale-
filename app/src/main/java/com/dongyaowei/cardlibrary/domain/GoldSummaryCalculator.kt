package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard

data class RarityGoldSummary(
    val rarity: Rarity,
    val goldToMax: Int,
)

data class GoldSummary(
    val totalGoldToMax: Int,
    val raritySummaries: List<RarityGoldSummary>,
)

object GoldSummaryCalculator {
    fun calculate(cards: List<ReportCard>): GoldSummary {
        val byRarity = Rarity.entries.associateWith { rarity ->
            cards.filter { it.rarity == rarity }.sumOf { it.maxGold }
        }
        return GoldSummary(
            totalGoldToMax = cards.sumOf { it.maxGold },
            raritySummaries = Rarity.entries.map { rarity ->
                RarityGoldSummary(
                    rarity = rarity,
                    goldToMax = byRarity.getValue(rarity),
                )
            },
        )
    }
}
