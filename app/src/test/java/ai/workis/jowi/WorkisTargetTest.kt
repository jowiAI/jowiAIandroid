package ai.workis.jowi

import ai.workis.jowi.data.Approvals
import ai.workis.jowi.data.OrderNext
import ai.workis.jowi.data.SeatApprovals
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 299: `target` / `turn` decode on every row that carries them — and an odd shape never costs the row. */
class WorkisTargetTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun orderNext() {
        val n = json.decodeFromString(OrderNext.serializer(), """
            {"who": "me", "text": "Taşıma teklifleri geldi", "step": "terms", "job": "transport", "action": "",
             "target": {"kind": "order", "id": "7c1e", "step": "terms", "job": "transport", "lineId": ""}, "turn": true}
        """.trimIndent())
        assertEquals("order", n.target?.kind)
        assertEquals("terms", n.target?.step)
        assertTrue(n.target!!.opens && n.mine)
    }

    @Test
    fun turnWinsOverWhoAndOlderServerFallsBack() {
        val right = json.decodeFromString(OrderNext.serializer(), """{"who": "me", "text": "x", "target": null, "turn": false}""")
        assertFalse(right.mine)
        assertNull(right.target)
        val old = json.decodeFromString(OrderNext.serializer(), """{"who": "me", "text": "x"}""")
        assertTrue(old.mine)
        val odd = json.decodeFromString(OrderNext.serializer(), """{"who": "seller", "text": "x", "target": "order", "turn": "yes"}""")
        assertNull(odd.target)
        assertFalse(odd.mine)
    }

    @Test
    fun approvalsRows() {
        val a = json.decodeFromString(Approvals.serializer(), """
            {"award": [{"listId": 5, "title": "Maske", "target": {"kind": "list", "id": 5, "step": "quotes", "job": "award", "lineId": ""}, "turn": true}],
             "outward": [{"mid": 9, "po": "WPO-1", "target": "order", "draft": "…", "goto": {"kind": "jowi", "id": 9, "step": "", "job": "", "lineId": ""}, "turn": true}],
             "inspection": [{"lineId": 3, "name": "Eldiven", "target": {"kind": "order", "id": "ab", "step": "accept", "job": "lines", "lineId": 3}, "turn": true}],
             "returnOffer": [{"lineId": 4, "name": "Maske", "target": null, "turn": false}]}
        """.trimIndent())
        assertEquals("5", a.award!![0].target?.id)            // a numeric id reads as text
        assertEquals("order", a.outward!![0].target)          // the word it always was
        assertFalse(a.outward!![0].goto!!.opens)              // a jowi target has no page
        assertEquals("3", a.inspection!![0].target?.lineId)
        assertNull(a.returnOffer!![0].target)
        assertEquals(false, a.returnOffer!![0].turn)
    }

    @Test
    fun seatRow() {
        val s = json.decodeFromString(SeatApprovals.serializer(), """
            {"waiting": [{"id": 1, "act": "quote_send", "objectId": 77,
              "target": {"kind": "request", "id": "inv-1", "step": "quotes", "job": "send", "lineId": ""}, "turn": true}]}
        """.trimIndent())
        val t = s.waiting!![0].target!!
        assertTrue(t.opens)
        assertEquals("request", t.kind)
    }
}
