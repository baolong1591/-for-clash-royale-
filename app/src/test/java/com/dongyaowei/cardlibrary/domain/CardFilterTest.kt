package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import org.junit.Assert.assertEquals
import org.junit.Test

class CardFilterTest {
    private val short = ReportCard(
        "/card/lumberjack-ev1", "Lumberjack（狂暴樵夫）", Rarity.LEGENDARY,
        15, 18, 20, 2, 2, 65, 120000, 120000,
    )
    private val ready = short.copy(name = "Ice Wizard", level = 11, nextMissing = 0, missingToMax = 12, maxGold = 335000)
    private val enough = ready.copy(name = "Balloon", rarity = Rarity.EPIC, level = 14, missingToMax = 0, maxGold = 210000)
    private val maxed = enough.copy(name = "Witch", level = 16, maxGold = 0)
    private val all = listOf(ready, maxed, enough, short)

    @Test
    fun maxedCardsAreExcludedFromBothUpgradeFilters() {
        assertEquals(listOf(enough, ready), CardFilter(status = CardStatus.READY).applyTo(all, ""))
        assertEquals(listOf(enough), CardFilter(status = CardStatus.ENOUGH).applyTo(all, ""))
        assertEquals(listOf(short), CardFilter(status = CardStatus.SHORT).applyTo(all, ""))
    }

    @Test
    fun searchUsesBothNamesAndCombinesWithLevelAndRarity() {
        val filter = CardFilter(setOf(Rarity.LEGENDARY, Rarity.RARE), 15..15)
        assertEquals(listOf(short), filter.applyTo(all, " 樵夫 "))
        assertEquals(listOf(short), filter.applyTo(all, "JACK"))
        assertEquals(emptyList<ReportCard>(), filter.applyTo(all, "Ice"))
    }

    @Test
    fun progressUsesCollectedAndMissingCopiesWithStableTies() {
        val filter = CardFilter(sort = CardSort.PROGRESS)
        assertEquals(listOf(enough, maxed, short, ready), filter.applyTo(all, ""))
        assertEquals(listOf(maxed, short, enough, ready), filter.copy(sort = CardSort.GOLD, descending = false).applyTo(all, ""))
        assertEquals(listOf(ready, short, enough, maxed), filter.copy(sort = CardSort.MISSING).applyTo(all, ""))
    }
}
