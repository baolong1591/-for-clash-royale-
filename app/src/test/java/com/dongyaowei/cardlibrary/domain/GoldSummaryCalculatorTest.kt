package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import org.junit.Assert.assertEquals
import org.junit.Test

class GoldSummaryCalculatorTest {
    @Test
    fun sumsAllCardsAndGroupsByRarity() {
        val summary = GoldSummaryCalculator.calculate(
            listOf(
                card(Rarity.COMMON, 350_000),
                card(Rarity.COMMON, 120_000),
                card(Rarity.RARE, 210_000),
                card(Rarity.CHAMPION, 60_000),
            ),
        )

        assertEquals(740_000, summary.totalGoldToMax)
        assertEquals(
            470_000,
            summary.raritySummaries.first { it.rarity == Rarity.COMMON }.goldToMax,
        )
        assertEquals(
            210_000,
            summary.raritySummaries.first { it.rarity == Rarity.RARE }.goldToMax,
        )
        assertEquals(
            60_000,
            summary.raritySummaries.first { it.rarity == Rarity.CHAMPION }.goldToMax,
        )
    }

    @Test
    fun emptyCollectionHasZeroGold() {
        val summary = GoldSummaryCalculator.calculate(emptyList())

        assertEquals(0, summary.totalGoldToMax)
        assertEquals(5, summary.raritySummaries.size)
        assertEquals(0, summary.raritySummaries.sumOf { it.goldToMax })
    }

    private fun card(rarity: Rarity, maxGold: Int) = ReportCard(
        href = "/card/test-${rarity.id}-$maxGold",
        name = "Test",
        rarity = rarity,
        level = 10,
        current = 0,
        nextRequired = 0,
        nextMissing = 0,
        missingToMax = 0,
        totalCollected = 0,
        nextGold = 0,
        maxGold = maxGold,
    )
}
