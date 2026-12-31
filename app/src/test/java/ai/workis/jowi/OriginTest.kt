package ai.workis.jowi

import ai.workis.jowi.data.BuyAgainDirect
import ai.workis.jowi.data.PartnerOrder
import ai.workis.jowi.data.PurchaseListRow
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ledger 306: the origin is a field of its own; repeat purchases; the buy-again button's server words. */
class OriginTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun listRowOrigin() {
        val asked = json.decodeFromString(PurchaseListRow.serializer(), """
            {"id": 1, "title": "Tekrar alım — WPO-1 · tekrar 1", "origin": {"kind": "reorder", "text": "Tekrar alım · WPO-202612-B4F0D6",
             "sourceOrder": {"id": "b4f0", "po": "WPO-202612-B4F0D6"}, "parentListId": null, "asked": true, "waitsText": "Satıcının göndermesi bekleniyor"}}
        """.trimIndent())
        assertEquals("Tekrar alım · WPO-202612-B4F0D6 · Satıcının göndermesi bekleniyor", asked.origin?.line)
        assertEquals("b4f0", asked.origin?.sourceOrder?.id)
        val plain = json.decodeFromString(PurchaseListRow.serializer(), """{"id": 2, "origin": {"kind": "request", "text": "", "sourceOrder": null, "asked": false, "waitsText": "x"}}""")
        assertEquals("", plain.origin?.line)                       // a plain request draws no line
        assertNull(json.decodeFromString(PurchaseListRow.serializer(), """{"id": 3}""").origin)
        assertNull(json.decodeFromString(PurchaseListRow.serializer(), """{"id": 4, "origin": "reorder"}""").origin)
    }

    @Test
    fun orderOriginAndReorders() {
        val o = json.decodeFromString(PartnerOrder.serializer(), """
            {"id": "o1", "po": "WPO-1", "origin": {"kind": "phone", "text": "Telefonla alınan sipariş", "sourceOrder": null},
             "reorders": [{"listId": "l1", "at": "2026-12-26T08:45:57+00:00", "state": "quoting", "text": "Teklif aşamasında", "orders": []},
                          {"at": "x", "text": "listesiz"},
                          {"listId": "l2", "at": "", "state": "ordered", "text": "Sipariş verildi", "orders": [{"id": "e5", "po": "WPO-9"}, {"po": "kimliksiz"}]}]}
        """.trimIndent())
        assertEquals("Telefonla alınan sipariş", o.origin?.line)
        assertEquals(listOf("l1", "l2"), o.reorders?.map { it.listId })
        assertEquals(listOf("WPO-9"), o.reorders!![1].orders.map { it.po })
    }

    @Test
    fun buttonWords() {
        val d = json.decodeFromString(BuyAgainDirect.serializer(), """{"can": false, "ask": true, "askBinds": true, "mode": "ask_last", "actionText": "Son fiyat ve koşullarla iste"}""")
        assertEquals("Son fiyat ve koşullarla iste", d.actionWord("ask_last", "Satıcıya gönder"))
        assertEquals("Sipariş ver", d.actionWord("standing", "Sipariş ver"))   // not this button's state: the catalogue's words
        assertEquals("Satıcıya gönder", BuyAgainDirect().actionWord("ask_last", "Satıcıya gönder"))
    }
}
