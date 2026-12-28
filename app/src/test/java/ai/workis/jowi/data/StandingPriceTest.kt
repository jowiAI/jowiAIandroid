package ai.workis.jowi.data

import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Ledgers 237 / 238: what a request stands on, the one-firm list, the standing price permission. */
class StandingPriceTest {
    private val offer = WorkisJson.decodeFromString<BuyAgainOffer>(
        """
        {"po": "WPO-1", "at": "2026-12-28", "rows": [
          {"lineId": "a", "name": "A", "qty": 10, "unit": "kutu", "lastUnitPrice": 140, "currency": "TRY", "onSale": true, "ticked": true,
           "askUnitPrice": 142, "askCurrency": "TRY", "askVatRate": 10},
          {"lineId": "b", "name": "B", "qty": 2, "unit": "adet", "currency": "USD", "onSale": true, "ticked": true,
           "askUnitPrice": 5, "askCurrency": "USD", "askVatRate": 20},
          {"lineId": "c", "name": "C", "qty": 1, "onSale": true, "ticked": false, "askUnitPrice": null}],
         "direct": {"can": false, "ask": true, "askBinds": true, "why": "x", "code": "ask",
                    "last": {"number": "WTT-1", "at": "2026-12-26", "total": "1.562,00 TRY",
                             "terms": [{"key": "delivery", "label": "Teslim", "text": "3 gün"}]}}}
        """,
    )

    @Test fun theRequestStandsOnTheLastQuote() {
        val rows = offer.rows!!
        assertEquals(true, offer.direct?.askBinds)
        assertEquals("3 gün", offer.direct?.last?.terms?.first()?.text)
        val t = buyAgainAskTotals(listOf(rows[0] to 10.0, rows[1] to 2.0))!!
        assertEquals(2, t.size) // one sum per currency, nothing converted
        assertEquals("TRY", t[0].first); assertEquals(1562.0, t[0].second, 0.001)
        assertEquals(12.0, t[1].second, 0.001)
        assertNull(buyAgainAskTotals(listOf(rows[0] to 10.0, rows[2] to 1.0))) // an unpriced row: no total is said
        assertNull(buyAgainAskTotals(emptyList()))
    }

    @Test fun freshRidesOnlyOnANewPrice() {
        assertNull(buyAgainOrderBody(listOf("a" to "1"))["fresh"])
        assertEquals(JsonPrimitive(true), buyAgainOrderBody(listOf("a" to "1"), fresh = true)["fresh"])
    }

    @Test fun anOlderServerSaysNothingAboutBinding() {
        val old = WorkisJson.decodeFromString<BuyAgainOffer>("""{"rows": [], "direct": {"can": false, "ask": true, "last": "x"}}""")
        assertNull(old.direct?.askBinds); assertNull(old.direct?.last)
    }

    @Test fun signRidesOnlyOnSatıcıyaGönder() {
        assertEquals("""{"excluded":[]}""", WorkisJson.encodeToString(RequestQuotesBody.serializer(), RequestQuotesBody(emptyList())))
        assertEquals("""{"excluded":["x"],"sign":true}""", WorkisJson.encodeToString(RequestQuotesBody.serializer(), RequestQuotesBody(listOf("x"), sign = true)))
    }

    @Test fun aListForOneFirmDecodes() {
        val d = WorkisJson.decodeFromString<PurchaseListDetail>(
            """{"single": {"seller": "B", "words": "Göndermek imzanızdır.", "last": {"number": "WTK-1", "at": "2026-12-28", "total": "781,00 TRY",
              "terms": [{"key": "delivery_date", "label": "Teslim süresi", "text": "3 gün"}],
              "prices": [{"itemId": "1", "unitPrice": 142, "currency": "TRY", "vatRate": 10}]}}}""",
        )
        assertEquals("Teslim süresi", d.single?.last?.terms?.first()?.label)
        assertEquals("781,00 TRY", d.single?.last?.total)
        assertNull(WorkisJson.decodeFromString<PurchaseListDetail>("""{"single": null}""").single)
        assertNull(WorkisJson.decodeFromString<PurchaseListDetail>("""{"single": []}""").single)
    }

    @Test fun nothingRidesUnlessTheSwitchIsOn() {
        assertTrue(StandingForm.body(false, LocalDate.of(2027, 6, 30), 3).isEmpty())
        val b = StandingForm.body(true, LocalDate.of(2027, 6, 30), 2)
        assertEquals(JsonPrimitive(true), b["standing"])
        assertEquals(JsonPrimitive("2027-06-30"), b["standingUntil"])
        assertEquals(JsonPrimitive(2), b["standingTimes"])
    }

    @Test fun theFormKeepsThePickersInsideWhatTheServerSaid() {
        val today = LocalDate.of(2026, 12, 28)
        val f = StandingForm(lastDay = "2027-12-28", times = 3, maxTimes = 5)
        assertEquals(LocalDate.of(2026, 12, 29) to LocalDate.of(2027, 12, 28), f.range(today))
        assertEquals(LocalDate.of(2027, 3, 28), f.opensOn(today))
        assertEquals(3, f.opensAt)
        // a last day already past: the range never ends before it starts
        val past = StandingForm(lastDay = "2000-01-01", times = 9, maxTimes = 2)
        assertEquals(past.range(today).first, past.range(today).second)
        assertEquals(LocalDate.of(2026, 12, 29), past.opensOn(today))
        assertEquals(2, past.opensAt)
    }

    @Test fun theInvitationsAnswerCarriesTheFormAndTheCount() {
        val r = WorkisJson.decodeFromString<SellerInvitations>(
            """{"invitations": [], "standing": {"words": "w", "lastDay": "2027-12-28", "maxMonths": 12, "times": 3, "maxTimes": 5},
               "standingPrices": [{"quoteId": "9f1c"}, {"quoteId": 7}]}""",
        )
        assertEquals("w", r.standingForm?.words); assertEquals(2, r.standingCount)
        val old = WorkisJson.decodeFromString<SellerInvitations>("""{"invitations": [], "standing": "x"}""")
        assertNull(old.standingForm); assertEquals(0, old.standingCount)
    }

    @Test fun aPermissionRowDecodes() {
        val b = WorkisJson.decodeFromString<StandingBoard>(
            """{"permissions": [{"quoteId": "9f1c", "number": "WTK-1", "buyer": "Mavi Zeytin A", "until": "2027-06-30", "times": 3,
               "lines": [{"sku": "S1", "name": "Eldiven", "unitPrice": 142, "currency": "TRY", "maxQty": 15}], "revokeUrl": "/x/"}, {"number": "no id"}],
               "message": "Geri alındı."}""",
        )
        assertEquals(1, b.rows?.size)
        assertEquals(15.0, b.rows?.first()?.lines?.first()?.maxQty ?: 0.0, 0.001)
        assertNull(StandingBoard().rows)
        assertFalse(b.rows.isNullOrEmpty())
    }
}
