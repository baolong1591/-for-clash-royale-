package com.dongyaowei.cardlibrary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayTimeParserTest {
    @Test
    fun convertsChineseWeeksDaysAndHours() {
        assertEquals(324.0, PlayTimeParser.toHours("1周 6日 12时")!!, 0.001)
    }

    @Test
    fun convertsEnglishUnits() {
        assertEquals(324.0, PlayTimeParser.toHours("1w 6d 12h")!!, 0.001)
    }

    @Test
    fun includesMinutesAsFractionOfHour() {
        assertEquals(8.85, PlayTimeParser.toHours("8时 51分")!!, 0.001)
    }

    @Test
    fun missingTextReturnsNull() {
        assertNull(PlayTimeParser.toHours(""))
    }

    @Test
    fun parsesGamesWithThousandsSeparator() {
        assertEquals(6317, PlayTimeParser.parseGames("6,317"))
    }
}
