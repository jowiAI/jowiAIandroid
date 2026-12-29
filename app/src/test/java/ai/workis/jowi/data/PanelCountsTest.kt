package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PanelCountsTest {
    // ledger 261
    @Test fun theQuotesDoorSplitsMessagesFromThePagesOwnNotices() {
        val b = PartnerBadges(pages = mapOf("quotes" to 11), invUnread = mapOf("7" to 1, "8" to 9, "99" to 4))
        assertEquals(10 to 1, b.quotesSplit(listOf("7", "8", null)))
        assertEquals(0 to 11, b.quotesSplit(emptyList()))
        assertEquals(1 to 0, PartnerBadges(invUnread = mapOf("7" to 1)).quotesSplit(listOf("7")))
        assertEquals(0 to 0, PartnerBadges().quotesSplit(listOf("7")))
    }

    // ledger 256
    @Test fun theLastMoveIsTheServersAndAbsentOnSeen() {
        val b = WorkisJson.decodeFromString<PartnerBadges>("""{"pages":{"panel":1},"lastMove":{"at":"2026-12-29T13:19:00+03:00","text":"Sipariş açıldı"}}""")
        assertEquals("Sipariş açıldı", b.lastMove?.text)
        assertNull(WorkisJson.decodeFromString<PartnerBadges>("""{"pages":{},"lastMove":null}""").lastMove)
        assertNull(WorkisJson.decodeFromString<PartnerBadges>("""{"pages":{}}""").lastMove)
    }

    @Test fun anOpenUnpricedTransportRequestWaitsOnTheCarrier() {
        val rows = listOf(
            TransportRequest(id = "1", status = "open"),
            TransportRequest(id = "2", status = "open", quote = TransportOwnQuote()),
            TransportRequest(id = "3", status = "accepted"),
        )
        assertEquals(listOf("1"), transportOwed(rows).map { it.id })
        assertEquals(emptyList<TransportRequest>(), transportOwed(null))
    }

    // ledger 226
    @Test fun thePanelCountsTheRunningOrders() {
        assertEquals(0, activeOrderCount(0, listOf(PartnerOrder(done = true))))
        assertEquals(1, activeOrderCount(null, listOf(PartnerOrder(done = true), PartnerOrder(done = false))))
        assertEquals(1, activeOrderCount(null, listOf(PartnerOrder())))
        assertNull(activeOrderCount(null, null))
    }

    // ledger 223
    @Test fun aPageIsToldSeenOnlyWhileItHasSomethingUnread() {
        val b = PartnerBadges(pages = mapOf("quotes" to 2, "lists" to 0))
        assertEquals("quotes", b.unreadPage("quotes"))
        assertNull(b.unreadPage("lists"))
        assertNull(b.unreadPage("kargo"))
        assertNull(b.unreadPage(null))
        assertNull(PartnerBadges().unreadPage("panel"))
    }

    // ledger 214
    @Test fun theCargoChoicesSayTheFeeIsAQuote() {
        val c = WorkisJson.decodeFromString<TermChoiceCargo>("""{"mode":"workis_kargo","quoted":true,"levels":[]}""")
        assertEquals(true, c.quoted)
        assertNull(WorkisJson.decodeFromString<TermChoiceCargo>("""{"mode":"workis_kargo"}""").quoted)
    }

    // ledger 233
    @Test fun kargoCountIsTheServersOpenCount() {
        val b = WorkisJson.decodeFromString<CargoBoard>("""{"jobs":[{}],"shipments":[{},{},{}],"openCount":2}""")
        assertEquals(2, b.panelCount)
        assertEquals(0, WorkisJson.decodeFromString<CargoBoard>("""{"jobs":[{}],"openCount":0}""").panelCount)
        assertEquals(1, WorkisJson.decodeFromString<CargoBoard>("""{"jobs":[{}],"shipments":[{},{}]}""").panelCount)
        assertNull(CargoBoard().panelCount)
    }

    // ledger 234
    @Test fun aSellerDeliveredReadyGoesWithAnEmptyBody() {
        assertEquals("{}", WorkisJson.encodeToString(OrderReadyBody.serializer(), OrderReadyBody(null)))
        assertEquals("""{"readyDate":"2026-12-28"}""", WorkisJson.encodeToString(OrderReadyBody.serializer(), OrderReadyBody("2026-12-28")))
    }

    // ledger 236
    @Test fun theSendLineIsTheServersSentenceAlone() {
        assertEquals("Son fiyatla gider.", BuyAgainDirect(why = " Son fiyatla gider. ").sendLine("x"))
        assertEquals("x", BuyAgainDirect(why = "  ").sendLine("x"))
        assertEquals("x", BuyAgainDirect().sendLine("x"))
    }

    @Test fun theAmountStepsByOneAndNeverUnderOne() {
        assertEquals(WorkisMoney.field(4.0), buyAgainStepped(WorkisMoney.field(3.0), 1))
        assertEquals(WorkisMoney.field(1.0), buyAgainStepped(WorkisMoney.field(1.0), -1))
        assertEquals(WorkisMoney.field(1.0), buyAgainStepped("", 1))
        assertEquals("abc", buyAgainStepped("abc", 1))
    }
}
