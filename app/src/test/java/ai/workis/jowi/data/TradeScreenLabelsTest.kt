package ai.workis.jowi.data

import ai.workis.jowi.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 239: the order screens tell Jowi what they draw. */
class TradeScreenLabelsTest {
    private val s: (Int) -> String = { "label-$it" }
    private fun labels(can: Boolean, ask: Boolean, binds: Boolean?) = TradeScreenLabels.buyAgain(s, can, ask, binds)

    @Test fun buyAgainNamesOnlyTheOpenDoors() {
        val signed = labels(false, true, true)
        assertEquals(VisStyle.PRIMARY, signed.first { it.label == s(R.string.buy_again_send_seller) }.style)
        assertTrue(signed.any { it.label == s(R.string.buy_again_new_price) })
        assertFalse(signed.any { it.label == s(R.string.buy_again_order_now) })
        val alone = labels(false, true, false)
        assertTrue(alone.any { it.label == s(R.string.buy_again_ask_seller) })
        assertFalse(alone.any { it.label == s(R.string.buy_again_send_seller) })
        val standing = labels(true, true, true)
        assertEquals(VisStyle.PRIMARY, standing.first { it.label == s(R.string.buy_again_order_now) }.style)
        assertTrue(standing.any { it.label == s(R.string.buy_again_ask_anyway) })
        assertFalse(standing.any { it.label == s(R.string.buy_again_send_seller) })
        // one tinted action at most, whatever the server opened
        listOf(signed, alone, standing, labels(false, false, null)).forEach { l -> assertTrue(l.count { it.style == VisStyle.PRIMARY } <= 1) }
    }

    @Test fun theScreensFitTheServersLimits() {
        listOf(TradeScreenLabels.orders(s), TradeScreenLabels.orderStage(s)).forEach { l ->
            assertTrue(l.isNotEmpty() && l.size <= 60)
            assertEquals(l.size, l.distinctBy { it.label }.size)
        }
    }

    @Test fun anOrderSnapshotNeverRidesAlongFromAnotherPage() {
        ScreenContext.setPage("orders")
        ScreenContext.set(TradeScreenLabels.SCREEN, jsonBody("view" to "order", "po" to "WPO-1"), TradeScreenLabels.orderStage(s))
        assertEquals("partner.orders", ScreenContext.current?.screen)
        assertEquals("\"WPO-1\"", ScreenContext.current?.state?.get("po").toString())
        ScreenContext.setPage("quotes")
        assertNull(ScreenContext.current)
        ScreenContext.clear()
    }

    @Test fun theQuotesPageNamesOnlyTheDoorsItDraws() {
        val bare = TradeScreenLabels.quotes(s, phone = false, standing = false).map { it.label }
        assertFalse(s(R.string.phone_order_title) in bare); assertFalse(s(R.string.standing_door) in bare)
        // ledger 258: the card's door is "Teklifi hazırla"; the two piles are named
        assertTrue(s(R.string.prepare_quote) in bare); assertFalse(s(R.string.send_quote) in bare)
        assertTrue(s(R.string.quotes_tab_waiting) in bare); assertTrue(s(R.string.quotes_tab_sent) in bare)
        val full = TradeScreenLabels.quotes(s, phone = true, standing = true).map { it.label }
        assertTrue(s(R.string.phone_order_title) in full); assertTrue(s(R.string.standing_door) in full)
    }

    @Test fun theQuoteFormHasOnePrimaryAndTheSwitchOnlyWhenOffered() {
        val off = TradeScreenLabels.quoteForm(s, standing = false)
        assertEquals(listOf(s(R.string.send_quote)), off.filter { it.style == VisStyle.PRIMARY }.map { it.label })
        assertFalse(off.any { it.label == s(R.string.standing_toggle) })
        val on = TradeScreenLabels.quoteForm(s, standing = true)
        assertTrue(on.any { it.label == s(R.string.standing_toggle) })
        assertTrue(on.size <= 60)
    }

    @Test fun aQuotesSnapshotNeverRidesAlongEither() {
        ScreenContext.setPage("quotes")
        ScreenContext.set(TradeScreenLabels.QUOTES, jsonBody("view" to "quote_form"), TradeScreenLabels.quoteForm(s, false))
        assertEquals("seller.quotes", ScreenContext.current?.screen)
        ScreenContext.setPage("lists")
        assertNull(ScreenContext.current)
        ScreenContext.clear()
    }

    @Test fun aListPageNamesItsStageAndOnePrimary() {
        val draft = TradeScreenLabels.listDetail(s, draft = true, quoting = false)
        assertEquals(listOf(s(R.string.request_quotes)), draft.filter { it.style == VisStyle.PRIMARY }.map { it.label })
        assertFalse(draft.any { it.label == s(R.string.award_action) })
        val quoting = TradeScreenLabels.listDetail(s, draft = false, quoting = true)
        assertEquals(listOf(s(R.string.award_action)), quoting.filter { it.style == VisStyle.PRIMARY }.map { it.label })
        assertFalse(quoting.any { it.label == s(R.string.request_quotes) })
        val done = TradeScreenLabels.listDetail(s, draft = false, quoting = false)
        assertTrue(done.none { it.style == VisStyle.PRIMARY })
        listOf(draft, quoting, done, TradeScreenLabels.lists(s)).forEach { assertTrue(it.size <= 60) }
    }

    @Test fun aClosedListScopesNothingAndTheTitleIsKept() {
        ScreenContext.openList("7", "Mutfak", draft = true)
        ScreenContext.set(TradeScreenLabels.LIST_DETAIL, jsonBody("status" to "draft"), TradeScreenLabels.listDetail(s, true, false))
        assertNull(ScreenContext.current?.title)
        ScreenContext.openList("7", "Mutfak", draft = true) // the same list read again keeps its snapshot
        assertEquals("buyer.list_detail", ScreenContext.current?.screen)
        ScreenContext.setPage("lists")
        assertNull(ScreenContext.openListId); assertNull(ScreenContext.current)
        ScreenContext.set(TradeScreenLabels.LISTS, visible = TradeScreenLabels.lists(s), title = "Satın alma listeleri")
        assertEquals("Satın alma listeleri", ScreenContext.current?.title)
        ScreenContext.openList("8", null)
        assertNull(ScreenContext.current)
        ScreenContext.clear()
    }

    @Test fun decisionMoneyAndCargoPagesDeclareNoPrimary() {
        listOf(TradeScreenLabels.approvals(s), TradeScreenLabels.ledger(s), TradeScreenLabels.cargo(s)).forEach { l ->
            assertTrue(l.isNotEmpty() && l.size <= 60)
            assertTrue(l.none { it.style == VisStyle.PRIMARY })
            assertEquals(l.size, l.distinctBy { it.label }.size)
        }
        ScreenContext.setPage("onaylar")
        ScreenContext.set(TradeScreenLabels.APPROVALS, visible = TradeScreenLabels.approvals(s), title = "Onaylar")
        assertEquals("onaylar", ScreenContext.page); assertEquals("Onaylar", ScreenContext.current?.title)
        ScreenContext.setPage("lists")
        assertNull(ScreenContext.current)
        ScreenContext.clear()
    }
}
