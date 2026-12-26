package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.*
import org.junit.Assert.*
import org.junit.Test

class GrowthTest {
    private fun report(day: Long, amount: Int, level: Int) = PlayerReportCalculator.build(
        PlayerProfile("Test", "#ABC", 0, ""),
        listOf(ReportCard("one", "One", Rarity.COMMON, level, 0, 0, 0, 100 - amount, amount, 0, 0)),
        day * DAY_MS,
    )

    @Test fun usesActualSpanAndRespectsWindow() {
        val rows = listOf(report(0, 5, 10), report(10, 30, 12), report(15, 40, 13))
        val stats = Growth(rows, 7)
        assertEquals(2, stats.samples.size)
        assertEquals(10, stats.gained[Rarity.COMMON])
        assertEquals(1, stats.upgrades)
        assertEquals(30, stats.collectionDays)
        assertNull(stats.maxDays)
        assertEquals(35, Growth(rows, 30).gained[Rarity.COMMON])
    }

    @Test fun avoidsForecastWithNoRate() {
        val first = report(0, 5, 10)
        assertNull(Growth(listOf(first), 0).collectionDays)
        assertNull(Growth(listOf(first, report(1, 5, 10)), 0).collectionDays)
        assertEquals(0, Growth(listOf(first, report(5, 100, 16)), 0).maxDays)
    }
}
