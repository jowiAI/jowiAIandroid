package ai.workis.jowi

import ai.workis.jowi.data.OrderStageResult
import ai.workis.jowi.data.TransportBoard
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 297: the buyer's transport job and the carrier's request decode with the bargaining fields — and without them. */
class TransportBargainTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun stageJobWithQuotes() {
        val r = json.decodeFromString(OrderStageResult.serializer(), """
            {"success": true, "order": {"id": 12, "job": {"kind": "transport", "requestId": "7", "number": "WTT-1",
              "route": "Tuzla → Gebze", "dueAt": null, "asked": 3, "quotes": [
               {"id": 41, "carrier": "K Lojistik", "vehicles": "Panelvan", "price": 800.0, "currency": "TRY",
                "priceWords": "800,00 TRY", "combined": false, "aloneWords": "", "note": "", "canAccept": true,
                "canAsk": false, "canDecline": true, "asked": true, "declined": false,
                "talk": [{"at": "2026-12-30T10:00:00+03:00", "by": "buyer", "kind": "ask", "text": "", "words": "Alıcı indirim istedi"}, {"at": "x"}]},
               {"id": 42, "carrier": "Eski sunucu", "vehicles": "", "price": 900, "currency": "TRY", "priceWords": "900,00 TRY", "canAccept": true}
              ]}}}
        """.trimIndent())
        val job = r.order?.job!!
        assertEquals("transport", job.kind)
        assertEquals(2, job.quotes?.size)
        val q = job.quotes!![0]
        assertTrue(q.asked == true && q.canDecline == true && q.canAsk == false)
        assertEquals(listOf("Alıcı indirim istedi"), q.talk?.map { it.words })   // a line without words is dropped
        assertEquals(null, job.quotes!![1].talk)
    }

    @Test
    fun carrierRequestAsked() {
        val b = json.decodeFromString(TransportBoard.serializer(), """
            {"requests": [{"id": 7, "number": "WTT-1", "status": "open", "asked": true,
              "quote": {"price": 800, "currency": "TRY", "status": "sent"}, "talk": [{"at": "", "words": "Alıcı indirim istedi"}]}]}
        """.trimIndent())
        val req = b.requests!!.single()
        assertTrue(req.asked == true && req.isOpen)
        assertEquals(1, req.talk?.size)
    }
}
