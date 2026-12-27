package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledgers 206–209: the firm's side and who gets Ürünler, the review badge, a numeric attribute, a band's one family. */
class FirmSideTest {
    private fun firm(seats: String, selling: String = "null") =
        WorkisJson.decodeFromString<PartnerCompany>("""{"company": {}, "seats": $seats, "selling": $selling}""")

    @Test
    fun theSideIsReadFromTheSeats() {
        assertEquals(FirmSide.BuyAndSell, firm("""{"buyer": true, "seller": true, "carrier": false}""").side)
        assertEquals(FirmSide.Sell, firm("""{"buyer": false, "seller": true, "carrier": false}""").side)
        assertEquals(FirmSide.Buy, firm("""{"buyer": true, "seller": false, "carrier": false}""").side)
        val carrier = firm("""{"buyer": false, "seller": false, "carrier": true}""")
        assertNull("a firm that only carries has no line", carrier.side)
        assertFalse(carrier.showsProducts)
        assertTrue(firm("""{"buyer": true, "seller": false, "carrier": true}""").showsProducts)
    }

    @Test
    fun sellingStartsOnlyFromNone() {
        assertEquals(true, firm("""{"buyer": true}""", """{"state": "none", "sells": false, "note": "x"}""").selling?.canStart)
        assertEquals(false, firm("""{"buyer": true}""", """{"state": "held", "sells": false, "note": "x"}""").selling?.canStart)
    }

    @Test
    fun theReviewBadge() {
        assertEquals("3 ürün incelemede", reviewBadge(3, "ürün incelemede"))
        assertNull(reviewBadge(0, "ürün incelemede")); assertNull(reviewBadge(null, "ürün incelemede"))
    }

    @Test
    fun aNumberIsReadAsText() {
        val a = WorkisJson.decodeFromString<List<CatalogSpecAttr>>(
            """[{"key": "katman", "label": "Katman", "value": 3, "unit": ""}, {"key": "g", "value": 2.5}, {"key": "renk", "value": "Mavi"},
                {"key": "x", "value": null}, {"key": 7, "value": 4.0}, {"key": "b", "value": true}, {"key": "o", "value": {"a": 1}}]""",
        )
        assertEquals(listOf("3", "2,5", "Mavi", null, "4", "✓", null), a.map { it.value })
        assertEquals("7", a[4].key)
    }

    @Test
    fun aListsSourceIsTheServersWordOrNothing() {
        assertEquals("Jowi", WorkisJson.decodeFromString<PLInfo>("""{"id": 1, "source": "chat", "sourceLabel": "Jowi"}""").sourceLabel)
        assertNull(WorkisJson.decodeFromString<PLInfo>("""{"id": 1, "source": "chat"}""").sourceLabel)
        assertNull(WorkisJson.decodeFromString<PLInfo>("""{"id": 1, "sourceLabel": null}""").sourceLabel)
    }

    @Test
    fun aBandOfOneFamilyHasAPage() {
        fun band(json: String) = WorkisJson.decodeFromString(CatalogBandSerializer, json)
        assertEquals("f1", band("""{"familyId": "f1", "src": [{"productId": "p1", "familyId": "f1"}, {"productId": "p2", "familyId": "f1"}]}""").pageFamily)
        assertNull(band("""{"src": [{"productId": "p1", "familyId": "f1"}, {"productId": "p2", "familyId": "f2"}]}""").pageFamily)
        assertEquals("f9", band("""{"familyId": "f9"}""").pageFamily)
        assertNull(band("""{"src": [{"productId": "p1", "familyId": ""}]}""").pageFamily)
    }

    @Test
    fun aSettledLastTurnHidesTheHomePageMove() {
        fun rows(json: String) = WorkisJson.decodeFromString<AskHistory>(json).lines.orEmpty()
        assertTrue(lastTurnSettled(rows("""{"lines": [{"id": 1, "who": "user", "text": "a", "settled": true}, {"id": 2, "who": "jowi", "text": "b", "settled": true}]}""")))
        // an earlier settled turn says nothing about the last one; absent = false
        assertFalse(lastTurnSettled(rows("""{"lines": [{"id": 1, "text": "a", "settled": true}, {"id": 2, "text": "b"}]}""")))
        assertFalse(lastTurnSettled(rows("""{"lines": [{"id": 1, "text": "a", "settled": false}]}""")))
        assertFalse(lastTurnSettled(emptyList()))
    }
}
