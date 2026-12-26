package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.PlayerProfile
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import com.dongyaowei.cardlibrary.model.WildcardCounts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpgradePlannerTest {
    @Test
    fun tenMissingCardsCannotDisplayAsComplete() {
        val card = card("common", 15, missing = 10).copy(totalCollected = 833_990)
        val report = PlayerReportCalculator.build(PlayerProfile("Player", "#TAG", 0, ""), listOf(card), 0)
        val deduction = WildcardDeductionCalculator.calculate(report, WildcardCounts())
        assertEquals(834_000, deduction.collectionSize)
        assertEquals(10, deduction.totalMissingAfterDeduction)
        assertEquals("99.999%", progressLabel(deduction.overallProgressAfterDeduction, 10))
        assertTrue(progressBarValue(deduction.overallProgressAfterDeduction, 10) < 1f)

        val complete = WildcardDeductionCalculator.calculate(report, WildcardCounts(common = 10))
        assertEquals("100.0%", progressLabel(complete.overallProgressAfterDeduction, 0))
        assertEquals(1f, progressBarValue(complete.overallProgressAfterDeduction, 0), 0f)
    }

    @Test
    fun countStrategyMaySkipCheapestCardToMaxMoreCards() {
        val cards = listOf(card("cheap", 15, 2), card("first", 14, 1), card("second", 14, 1))
        val plan = UpgradePlanner.calculate(cards, 420_000, WildcardCounts(common = 2))
        assertEquals(setOf("first", "second"), plan.upgrades.map { it.href }.toSet())
        assertEquals(0, plan.goldLeft)
        assertEquals(0, plan.wildcardsLeft[Rarity.COMMON])
    }

    @Test
    fun priorityAndManualAllocationsUseOnlyMatchingWildcards() {
        val cards = listOf(card("cheap", 15, 2), card("first", 14, 1), card("second", 14, 1))
        val wildcards = WildcardCounts(common = 2, rare = 20)
        val prioritized = UpgradePlanner.calculate(cards, 420_000, wildcards, priority = setOf("cheap"))
        assertEquals(listOf("cheap"), prioritized.upgrades.map { it.href })
        assertEquals(20, prioritized.wildcardsLeft[Rarity.RARE])

        val reserved = UpgradePlanner.calculate(cards, 210_000, wildcards, manual = mapOf("cheap" to 1), priority = setOf("second"))
        assertEquals(listOf("second"), reserved.upgrades.map { it.href })
        assertEquals(mapOf("cheap" to 1, "second" to 1), reserved.allocated)
        assertEquals(0, reserved.wildcardsLeft[Rarity.COMMON])
    }

    private fun card(name: String, level: Int, missing: Int) =
        ReportCard(
            href = name,
            name = name,
            rarity = Rarity.COMMON,
            level = level,
            current = 0,
            nextRequired = missing,
            nextMissing = missing,
            missingToMax = missing,
            totalCollected = 0,
            nextGold = PlayerReportCalculator.nextGold(level),
            maxGold = PlayerReportCalculator.goldToMax(level),
        )
}
