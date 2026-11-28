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
)

object WildcardDeductionCalculator {
    fun calculate(
        report: PlayerReport,
        wildcards: WildcardCounts,
    ): WildcardDeductionResult {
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
                    ((rarity.maxTotal - missingAfter).toDouble() / rarity.maxTotal) * 100.0,
            )
        }
        val totalMissing = summaries.sumOf { it.missingAfterDeduction }
        val maxTotal = Rarity.entries.sumOf { it.maxTotal }
        return WildcardDeductionResult(
            summaries = summaries,
            totalMissingAfterDeduction = totalMissing,
            overallProgressAfterDeduction =
                ((maxTotal - totalMissing).toDouble() / maxTotal) * 100.0,
        )
    }
}
