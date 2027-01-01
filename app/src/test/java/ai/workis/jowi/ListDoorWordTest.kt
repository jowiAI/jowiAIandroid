package ai.workis.jowi

import ai.workis.jowi.data.AskHistory
import ai.workis.jowi.data.AskResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ledger 313: `targetText` beside `listId` on the `ask/` answer and on a history row. */
class ListDoorWordTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

    @Test fun answer() {
        val r = json.decodeFromString<AskResponse>("""{"success":true,"answer":"Liste açıldı.","listId":41,"targetText":"Listeyi aç","target":{"kind":"list","id":41}}""")
        assertEquals("41", r.listId)
        assertEquals("Listeyi aç", r.targetText)
        assertNull(json.decodeFromString<AskResponse>("""{"success":true,"answer":"x","listId":"41"}""").targetText)
    }

    @Test fun historyRow() {
        val h = json.decodeFromString<AskHistory>("""{"success":true,"lines":[{"id":7,"who":"jowi","text":"x","listId":"41","targetText":"Open the list"},{"id":8,"who":"jowi","text":"y"}]}""")
        assertEquals("Open the list", h.lines!![0].targetText)
        assertNull(h.lines!![1].targetText)
    }
}

/** Ledger 310: `order.phone`, both seats; anything but an object = no block. */
class PhoneCardTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }
    private fun order(phone: String) = json.decodeFromString<ai.workis.jowi.data.PartnerOrder>("""{"id":5,"po":"WPO-1","role":"buyer","phone":$phone}""").phone

    @Test fun buyer() {
        val p = order("""{"state":"told","text":"Kontrol edin.","at":"2026-12-26T08:44:58+00:00","canAccept":true,"canDispute":true,"canDeny":true,"turn":false,"url":"https://workis.ai/x/"}""")!!
        assertEquals("told", p.state); assertEquals(true, p.mine); assertEquals("", p.whatsapp)
    }

    @Test fun seller() {
        val p = order("""{"state":"seen","text":"Alıcı: bağlantı açıldı","message":{"text":"m","url":"u","whatsapp":"https://wa.me/90?text=m"},"readyWarning":""}""")!!
        assertEquals(false, p.mine); assertEquals("m", p.messageText); assertEquals("https://wa.me/90?text=m", p.whatsapp); assertEquals("", p.readyWarning)
    }

    @Test fun none() { assertNull(order("null")); assertNull(order("\"x\"")); assertNull(order("[]")) }
}
