package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class DeckCostTest {
    @Test fun sharedInventoryIsDeductedOncePerRarity() {
        val card = ReportCard("a", "A", Rarity.COMMON, 15, 0, 10, 10, 10, 90, 120000, 120000)
        val cards = List(8) { card.copy(href = it.toString(), rarity = if (it == 0) Rarity.RARE else Rarity.COMMON) }
        val cost = DeckCost(cards, WildcardCounts(common = 50, rare = 100), 100000)
        assertEquals(20, cost.missing)
        assertEquals(860000, cost.goldGap)
        assertEquals(97.5, cost.progress, .001)
    }
}
