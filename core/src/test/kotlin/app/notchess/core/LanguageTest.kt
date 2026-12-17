package app.notchess.core

import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageTest {
    @Test
    fun numbersAreWrittenTheLocalWay() {
        assertEquals("1275", Language.ENGLISH.formatNumber(1275))
        assertEquals("28,752", Language.ENGLISH.formatNumber(28_752))
        assertEquals("−40", Language.ENGLISH.formatNumber(-40))
        assertEquals("1\u00A0275", Language.FRENCH.formatNumber(1275))
        assertEquals("28\u00A0752", Language.FRENCH.formatNumber(28_752))
    }

    @Test
    fun unknownCodesFallBackToEnglish() {
        assertEquals(Language.ENGLISH, Language.fromCode(null))
        assertEquals(Language.ENGLISH, Language.fromCode("de"))
        assertEquals(Language.FRENCH, Language.fromCode("fr"))
    }
}
