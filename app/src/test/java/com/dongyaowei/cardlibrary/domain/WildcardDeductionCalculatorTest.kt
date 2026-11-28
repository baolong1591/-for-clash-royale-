package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.PlayerProfile
import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.RaritySummary
import com.dongyaowei.cardlibrary.model.WildcardCounts
import org.junit.Assert.assertEquals
import org.junit.Test

class WildcardDeductionCalculatorTest {
    @Test
    fun zeroWildcardsDoesNotChangeGaps() {
        val report = report(commonMissing = 100, rareMissing = 20)
        val result = WildcardDeductionCalculator.calculate(report, WildcardCounts())

        assertEquals(120, result.totalMissingAfterDeduction)
    }

    @Test
    fun deductsEachRaritySeparately() {
        val report = report(commonMissing = 100, rareMissing = 20)
        val result = WildcardDeductionCalculator.calculate(
            report,
            WildcardCounts(common = 30, rare = 5),
        )

        assertEquals(70, result.summaries.first { it.rarity == Rarity.COMMON }.missingAfterDeduction)
        assertEquals(15, result.summaries.first { it.rarity == Rarity.RARE }.missingAfterDeduction)
        assertEquals(85, result.totalMissingAfterDeduction)
    }

    @Test
    fun deductionCannotMakeGapNegative() {
        val report = report(commonMissing = 10, rareMissing = 5)
        val result = WildcardDeductionCalculator.calculate(
            report,
            WildcardCounts(common = 100, rare = 50),
        )

        assertEquals(0, result.totalMissingAfterDeduction)
        assertEquals(100.0, result.overallProgressAfterDeduction, 0.001)
    }

    private fun report(commonMissing: Int, rareMissing: Int): PlayerReport {
        val missing = mapOf(
            Rarity.COMMON to commonMissing,
            Rarity.RARE to rareMissing,
            Rarity.EPIC to 0,
            Rarity.LEGENDARY to 0,
            Rarity.CHAMPION to 0,
        )
        return PlayerReport(
            profile = PlayerProfile("Player", "#ABC", 1000, "Clan"),
            cards = emptyList(),
            raritySummaries = Rarity.entries.map {
                RaritySummary(it, missing.getValue(it), 0.0)
            },
            totalMissing = commonMissing + rareMissing,
            maxLevelCount = 0,
            overallProgress = 0.0,
            queriedAtMillis = 1,
        )
    }
}
