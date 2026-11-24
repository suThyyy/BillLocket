package com.billlocket.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchTextTest {
    @Test
    fun foldsCaseDiacriticsAndDStroke() {
        assertEquals("ca phe sua da", SearchText.normalize("Cà phê Sữa ĐÁ"))
        assertEquals("di cho", SearchText.normalize("Đi chợ"))
        assertEquals("an sang pho bo", SearchText.normalize("Ăn sáng phở bò"))
    }

    @Test
    fun punctuationBecomesSeparators() {
        assertEquals("grab 100k di lam", SearchText.normalize("  Grab (100k) - đi làm!! "))
        assertEquals("", SearchText.normalize(null))
        assertEquals("", SearchText.normalize("   "))
    }

    @Test
    fun matchQueryIsPrefixAndOfFoldedWords() {
        assertEquals("ca* phe*", SearchText.matchQuery("CÀ  phê"))
        assertEquals("100*", SearchText.matchQuery("100%"))
        assertNull(SearchText.matchQuery("%%% ---"))
        assertNull(SearchText.matchQuery(null))
    }

    @Test
    fun operatorsAndQuotesCannotLeakIntoMatch() {
        // Upper-case FTS operators become lower-case plain words; quotes/minus are stripped.
        assertEquals("cafe* or* tra*", SearchText.matchQuery("\"cafe\" OR -tra"))
    }
}
