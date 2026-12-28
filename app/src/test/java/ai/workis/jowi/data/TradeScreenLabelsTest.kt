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
}
