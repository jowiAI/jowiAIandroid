package ai.workis.jowi

import ai.workis.jowi.data.Approvals
import ai.workis.jowi.data.OrderWaiting
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ledger 301: which rows of the Onaylar inbox belong to one order, and at which step they stand. */
class OrderWaitingTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val inbox = json.decodeFromString(Approvals.serializer(), """
        {"overdue": [{"orderId": "o1", "po": "WPO-1", "target": {"kind": "order", "id": "o1", "step": "cargo", "job": "delay", "lineId": ""}},
                     {"orderId": "o2", "po": "WPO-2"}],
         "objection": [{"lineId": 3, "name": "Eldiven", "po": "WPO-1", "reason": "Eksik", "target": {"kind": "order", "id": "o1", "step": "accept", "job": "objection", "lineId": 3}}],
         "returnDecision": [{"lineId": 4, "name": "Maske", "target": {"kind": "order", "id": "o2", "step": "account", "job": "return", "lineId": 4}}],
         "warranty": [{"lineId": 5, "name": "Pompa", "target": {"kind": "order", "id": "o1", "step": "", "job": "warranty", "lineId": 5}}],
         "inspection": [{"lineId": 6, "name": "Önlük", "target": {"kind": "order", "id": "o1", "step": "accept", "job": "lines", "lineId": 6}}],
         "returnOffer": [{"lineId": 7, "name": "Bone", "po": "WPO-1", "daysLeft": 11, "target": null, "turn": false},
                         {"lineId": 8, "name": "Galoş", "po": "WPO-9", "target": null},
                         {"lineId": 9, "name": "Tulum", "po": "WPO-1", "orderId": "o7", "target": null},
                         {"lineId": 10, "name": "Siperlik", "po": "", "orderId": "o2", "target": null}]}
    """.trimIndent())

    @Test
    fun rowsOfOneOrder() {
        val rows = OrderWaiting.rows(inbox, "o1", "WPO-1")
        assertEquals(listOf("overdue", "objection", "warranty", "returnOffer"), rows.map { it.kind })   // inspection is the page's own job
        assertEquals(listOf("overdue"), OrderWaiting.at(rows, "cargo").map { it.kind })
        assertEquals(listOf("objection"), OrderWaiting.at(rows, "accept").map { it.kind })
        assertEquals(listOf("warranty", "returnOffer"), OrderWaiting.unplaced(rows, listOf("terms", "cargo", "accept", "account")).map { it.kind })
        // a step the page does not draw: the row falls to the end, never off the screen
        assertEquals(listOf("objection", "warranty", "returnOffer"), OrderWaiting.unplaced(rows, listOf("cargo")).map { it.kind })
    }

    @Test
    fun nothingForAnotherOrderOrNoInbox() {
        assertEquals(listOf("returnDecision"), OrderWaiting.rows(inbox, "o2", "WPO-2").filter { it.kind != "overdue" && it.kind != "returnOffer" }.map { it.kind })
        // ledger 303: `orderId` decides when it is sent — the same number under another order is not this order's
        assertEquals(listOf("Siperlik"), OrderWaiting.rows(inbox, "o2", "WPO-2").filter { it.kind == "returnOffer" }.map { it.line?.name })
        assertEquals(0, OrderWaiting.rows(null, "o1", "WPO-1").size)
        assertEquals(0, OrderWaiting.rows(inbox, "o3", "").size)
    }
}
