package com.dongyaowei.cardlibrary.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CardNameFormatterTest {
    @Test
    fun formatsRegularCardInEnglishThenChinese() {
        assertEquals("Knight（骑士）", CardNameFormatter.displayName("Knight"))
    }

    @Test
    fun formatsEvolutionFromBaseCard() {
        assertEquals(
            "Mega Knight Evolution（超级骑士进化）",
            CardNameFormatter.displayName("Mega Knight Evolution"),
        )
    }

    @Test
    fun formatsHeroFromBaseCard() {
        assertEquals(
            "Hero Bowler（英雄巨石投手）",
            CardNameFormatter.displayName("Hero Bowler"),
        )
    }

    @Test
    fun preservesUnknownAndAlreadyLocalizedNames() {
        assertEquals("Unknown", CardNameFormatter.displayName("Unknown"))
        assertEquals("Knight（骑士）", CardNameFormatter.displayName("Knight（骑士）"))
    }
}
