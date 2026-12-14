package com.mmbazaar.admin.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminSearchTextTest {

    @Test
    fun normalizesUnicodeAndCaseConsistently() {
        assertEquals("watch", AdminSearchText.nfc("WATCH"))
        assertEquals("ঘড়ি", AdminSearchText.nfc("ঘড়ি"))
    }

    @Test
    fun expandsBengaliAndEnglishProductSynonyms() {
        val tokens = AdminSearchText.getSmartSearchTokens("watch")
        assertTrue(tokens.contains("watch"))
        assertTrue(tokens.contains("ঘড়ি"))
        assertTrue(tokens.contains("smartwatch"))
    }

    @Test
    fun returnsNoTokensForBlankSearch() {
        assertTrue(AdminSearchText.getSmartSearchTokens("   ").isEmpty())
    }
}
