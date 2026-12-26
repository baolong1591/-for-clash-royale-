package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.WildcardCounts

data class DeductedRaritySummary(
    val rarity: Rarity,
    val originalMissing: Int,
    val wildcardCount: Int,
    val missingAfterDeduction: Int,
    val progressAfterDeduction: Double,
)

data class WildcardDeductionResult(
    val summaries: List<DeductedRaritySummary>,
    val totalMissingAfterDeduction: Int,
    val overallProgressAfterDeduction: Double,
    val collectionSize: Int,
)

object WildcardDeductionCalculator {
    fun calculate(
        report: PlayerReport,
        wildcards: WildcardCounts,
    ): WildcardDeductionResult {
        val totals = report.cards.groupBy { it.rarity }.mapValues { PlayerReportCalculator.collectionSize(it.value) }
        val summaries = Rarity.entries.map { rarity ->
            val originalMissing = report.raritySummaries
                .first { it.rarity == rarity }
                .missingToMax
            val wildcardCount = wildcards.forRarity(rarity).coerceAtLeast(0)
            val missingAfter = (originalMissing - wildcardCount).coerceAtLeast(0)
            DeductedRaritySummary(
                rarity = rarity,
                originalMissing = originalMissing,
                wildcardCount = wildcardCount,
                missingAfterDeduction = missingAfter,
                progressAfterDeduction =
                    PlayerReportCalculator.percentage(totals[rarity] ?: rarity.maxTotal, missingAfter),
            )
        }
        val totalMissing = summaries.sumOf { it.missingAfterDeduction }
        val maxTotal = if (totals.isEmpty()) Rarity.entries.sumOf { it.maxTotal } else totals.values.sum()
        return WildcardDeductionResult(
            summaries = summaries,
            totalMissingAfterDeduction = totalMissing,
            overallProgressAfterDeduction =
                PlayerReportCalculator.percentage(maxTotal, totalMissing),
            collectionSize = maxTotal,
        )
    }
}
