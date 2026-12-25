package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 201 (iOS 2cf55b1): "Tekrar al" ordered at once while the seller's quote stands. */
class BuyAgainDirectTest {
    @Test
    fun anOfferThatCanBeOrderedAtOnce() {
        val o = WorkisJson.decodeFromString<BuyAgainOffer>(
            """{"success": true, "orderId": "o1", "po": "PO-5", "at": "2026-11-02T09:00:00+00:00", "newTitle": "",
                "rows": [{"lineId": "l1", "name": "Rulman", "sku": "6204", "qty": 2.0, "unit": "adet", "lastUnitPrice": 10.0,
                          "nowUnitPrice": 12.5, "maxQtyAtOnce": 6.0, "currency": "USD", "seller": "Ahmet", "onSale": true, "ticked": true},
                         {"lineId": "l2", "name": "Conta", "qty": 1.0, "unit": "adet", "lastUnitPrice": 3.0,
                          "nowUnitPrice": null, "maxQtyAtOnce": null, "currency": "TRY", "onSale": false, "ticked": false}],
                "destination": {"default": {"mode": "new", "listId": null, "title": ""}, "drafts": [], "needsChoice": false},
                "direct": {"can": true, "why": "", "code": "", "currency": "TRY", "seller": "Ahmet Hırdavat",
                           "validUntil": "2027-01-20T00:00:00+03:00", "url": "/api/v1/workis/orders/o1/buy-again/order/",
                           "ask": true, "askUrl": "/x/"}}""",
        )
        assertTrue(o.canOrderNow)
        val r = o.rows!![0]
        assertEquals(12.5, r.nowUnitPrice!!, 0.0)
        assertEquals(6.0, r.maxAtOnce(o.canOrderNow)!!, 0.0)
        assertNull("the limit is ordering-at-once's", r.maxAtOnce(false))
        assertEquals("the quote's currency, not the old order's", "TRY", r.nowCurrency(o.direct?.currency))
        assertEquals("no currency said → the row's", "USD", r.nowCurrency(""))
        assertNull(o.rows!![1].nowUnitPrice); assertNull(o.rows!![1].maxQtyAtOnce)
        assertTrue("`ask` beside `can`", o.canAskSeller)
        assertEquals("2027-01-20T00:00:00+03:00", o.direct?.validUntil)
    }

    @Test
    fun theSellerIsAskedAgain() {
        fun direct(can: Boolean, ask: Boolean, why: String) =
            WorkisJson.decodeFromString<BuyAgainDirect>("""{"can": $can, "ask": $ask, "why": "$why", "code": "", "validUntil": null}""")
        val what = "Yalnız Ahmet firmasına sorulur."
        assertEquals("Geçerli teklif yok. $what", direct(false, true, "Geçerli teklif yok.").askLine(what))
        assertEquals("beside Sipariş ver nothing is explained", what, direct(true, true, "").askLine(what))
        assertEquals(what, direct(false, true, "").askLine(what))
        assertEquals(true, direct(false, true, "x").ask)
        val inv = WorkisJson.decodeFromString<SellerInvitation>("""{"id": 4, "reorderNote": "Form son teklifinizle dolu."}""")
        assertEquals("Form son teklifinizle dolu.", inv.reorderNote)
    }

    @Test
    fun anOlderServerOrAnOddShapeLeavesTheSheetAsItWas() {
        val old = WorkisJson.decodeFromString<BuyAgainOffer>("""{"rows": [], "po": "PO-1"}""")
        assertFalse(old.canOrderNow); assertFalse(old.canAskSeller); assertNull(old.direct)
        assertNull(WorkisJson.decodeFromString<BuyAgainOffer>("""{"rows": [], "direct": null}""").direct)
        assertNull(WorkisJson.decodeFromString<BuyAgainOffer>("""{"rows": [], "direct": "yes"}""").direct)
    }

    @Test
    fun theOrderBodyCarriesOnlyTheRows() {
        assertEquals(
            """{"rows":[{"lineId":"l1","qty":"2.5"}]}""",
            buyAgainOrderBody(listOf("l1" to "2.5")).toString(),
        )
    }
}
