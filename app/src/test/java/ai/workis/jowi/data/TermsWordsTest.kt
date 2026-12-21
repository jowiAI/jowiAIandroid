package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ledger 197 (iOS 8aceab9): the sent quote prints the server's term sentences; anything else falls back to `terms`. */
class TermsWordsTest {
    private fun q(json: String) = WorkisJson.decodeFromString<SellerQuote>(json)

    @Test
    fun theTextsInTheServersOrderWithoutLabels() {
        val w = q("""{"termsWords":[{"key":"packaging","label":"Ambalaj","text":"Palet"},{"key":"x","label":"Boş","text":" "},{"key":"load","label":"Yük","text":"en büyük parça 1.00 × 1.50 × 1.50 m · 240 kg"}]}""").termsWords
        assertEquals(listOf("Palet", "en büyük parça 1.00 × 1.50 × 1.50 m · 240 kg"), w)
    }

    @Test
    fun absentEmptyOrAnotherShapeReadsNull() {
        assertNull(q("""{}""").termsWords)
        assertNull(q("""{"termsWords":null}""").termsWords)
        assertNull(q("""{"termsWords":[]}""").termsWords)
        assertNull(q("""{"termsWords":"Palet"}""").termsWords)
        assertNull(q("""{"termsWords":["Palet", 3, {"label":"x"}]}""").termsWords)
    }
}
