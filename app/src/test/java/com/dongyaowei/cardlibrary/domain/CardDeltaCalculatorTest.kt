package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.CardGain
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import org.junit.Assert.assertEquals
import org.junit.Test

class CardDeltaCalculatorTest {
    @Test
    fun keepsOnlyPositiveCumulativeGains() {
        val previous = listOf(
            card("/card/a", "A", 100),
            card("/card/b", "B", 50),
            card("/card/c", "C", 40),
        )
        val current = listOf(
            card("/card/a", "A", 130),
            card("/card/b", "B", 40),
            card("/card/c", "C", 40),
        )

        assertEquals(
            listOf(CardGain("/card/a", "A", 30)),
            CardDeltaCalculator.compare(previous, current),
        )
    }

    @Test
    fun includesNewCardsAndSortsByAmount() {
        val previous = listOf(card("/card/a", "A", 10))
        val current = listOf(
            card("/card/a", "A", 12),
            card("/card/new", "New", 7),
        )

        assertEquals(
            listOf(
                CardGain("/card/new", "New", 7),
                CardGain("/card/a", "A", 2),
            ),
            CardDeltaCalculator.compare(previous, current),
        )
    }

    @Test
    fun missingPreviousCardCountsAsNew() {
        assertEquals(
            listOf(CardGain("/card/a", "A", 100)),
            CardDeltaCalculator.compare(emptyList(), listOf(card("/card/a", "A", 100))),
        )
    }

    private fun card(href: String, name: String, totalCollected: Int) =
        ReportCard(
            href = href,
            name = name,
            rarity = Rarity.COMMON,
            level = 10,
            current = totalCollected,
            nextRequired = 1_000,
            nextMissing = 0,
            missingToMax = 0,
            totalCollected = totalCollected,
            nextGold = 15_000,
            maxGold = 350_000,
        )
}
