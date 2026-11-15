package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.Rarity
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerReportCalculatorTest {
    @Test
    fun levelTenToSixteenCosts350000() {
        assertEquals(350_000, PlayerReportCalculator.goldToMax(10))
    }

    @Test
    fun nextGoldMatchesCurrentLevel() {
        assertEquals(150, PlayerReportCalculator.nextGold(4))
        assertEquals(15_000, PlayerReportCalculator.nextGold(10))
        assertEquals(120_000, PlayerReportCalculator.nextGold(15))
        assertEquals(0, PlayerReportCalculator.nextGold(16))
    }

    @Test
    fun lowLevelCardCanReachSixteen() {
        assertEquals(365_550, PlayerReportCalculator.goldToMax(4))
    }

    @Test
    fun rarityProgressUsesKnownWebTotal() {
        val progress = PlayerReportCalculator.progress(Rarity.COMMON, 102_874)
        assertEquals(85.1, progress, 0.1)
    }
}
