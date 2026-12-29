package ai.workis.jowi.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// ledger 267
class QuoteLineGuardTest {
    @Test fun aDiscountOfAHundredOrMoreOrBelowZeroIsRefused() {
        assertTrue(QuoteLineGuard.badDiscount("100")); assertTrue(QuoteLineGuard.badDiscount("950"))
        assertTrue(QuoteLineGuard.badDiscount("-5")); assertTrue(QuoteLineGuard.badDiscount(" 100,0 "))
        assertFalse(QuoteLineGuard.badDiscount("99,9")); assertFalse(QuoteLineGuard.badDiscount("0"))
        assertFalse(QuoteLineGuard.badDiscount("")); assertFalse(QuoteLineGuard.badDiscount(null))
        assertFalse(QuoteLineGuard.badDiscount("abc"))
    }

    @Test fun aLineTheServerWouldDropIsBad() {
        assertFalse(QuoteLineGuard.badLine("865.25", "5"))
        assertTrue(QuoteLineGuard.badLine("0", "5")); assertTrue(QuoteLineGuard.badLine("-8075", "5"))
        assertTrue(QuoteLineGuard.badLine("865.25", "0")); assertTrue(QuoteLineGuard.badLine("12 TL", "5"))
        assertTrue(QuoteLineGuard.badLine(null, "5")); assertTrue(QuoteLineGuard.badLine("1", null))
    }
}
