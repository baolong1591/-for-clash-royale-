package com.dongyaowei.cardlibrary.scrape

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PageParserTest {
    private val parser = PageParser()

    @Test
    fun joinsLevelsAndUpgradesByHref() {
        val summary = parser.parseSummary(read("summary.json"))
        val levels = parser.parseLevels(read("levels.json"))
        val upgrades = parser.parseUpgrades(read("upgrades.json"))

        val payload = parser.join(summary, levels, upgrades)

        assertEquals("再化降水驻守", payload.summary.name)
        assertEquals(5, payload.levels.size)
        assertEquals(10, payload.levels[1].level)
        assertEquals(1, payload.levels[1].rarityId)
        assertEquals(11718, payload.upgrades[1].missingToMax)
    }

    @Test
    fun rejectsIncompleteUpgradeData() {
        val summary = parser.parseSummary(read("summary.json"))
        val levels = parser.parseLevels(read("levels.json"))
        val upgrades = parser.parseUpgrades(read("upgrades.json")).dropLast(1)

        assertThrows(PageParserException::class.java) {
            parser.join(summary, levels, upgrades)
        }
    }

    private fun read(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource(name)).readText()
}
