package com.dongyaowei.cardlibrary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTagTest {
    @Test
    fun normalizesHashAndCase() {
        assertEquals("#UY0JLG9L0", CardTag.normalize("uy0jlg9l0"))
    }

    @Test
    fun rejectsInvalidCharacters() {
        assertTrue(CardTag.validate("UY0JLG9LO").isFailure)
    }

    @Test
    fun validatesKnownTag() {
        assertEquals("#UY0JLG9L0", CardTag.validate("UY0JLG9L0").getOrThrow())
    }
}
