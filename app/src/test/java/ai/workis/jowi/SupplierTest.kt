package ai.workis.jowi

import ai.workis.jowi.data.PlateReading
import ai.workis.jowi.data.SupplierBodies
import ai.workis.jowi.data.SupplierBook
import ai.workis.jowi.data.SupplierHit
import ai.workis.jowi.data.SupplierReply
import ai.workis.jowi.data.supplierRefusal
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledgers 308 / 309: "Tedarikçilerim" is read by hand; an odd shape drops a field or a row, never the page. */
class SupplierTest {
    private fun obj(s: String) = Json.parseToJsonElement(s) as JsonObject

    @Test
    fun book() {
        val b = SupplierBook.from(obj("""
            {"suppliers": [
              {"key": "vp:6f1c", "name": "Örnek Hırdavat", "legal": "ÖRNEK LTD", "taxNumber": "1234567890", "email": "a@b.c",
               "doc": {"state": "invoice", "text": "Doğrulanmadı: vergi levhası bekleniyor", "short": "doğrulanmadı"},
               "canAsk": true, "last": {"state": "waiting", "text": "talep gitti · henüz yanıt yok", "short": "yanıt bekleniyor"},
               "orders": {"count": 4, "text": "4 sipariş · son 28.12"}, "message": {"whatsapp": "https://wa.me/90?text=x"}},
              {"key": 23, "name": "", "legal": "ÜYE A.Ş.", "doc": {"state": "member", "text": ""}, "canAsk": false, "why": "E-posta eksik",
               "last": {"state": "none", "text": "henüz talep gitmedi", "short": ""}, "orders": {"text": ""}},
              {"name": "anahtarsız"}, "bozuk"
            ], "default": {"only": true, "text": "Yalnız tedarikçilerim"}}
        """))
        assertTrue(b.only)
        assertEquals(listOf("vp:6f1c", "23"), b.rows.map { it.key })
        val a = b.rows[0]
        assertEquals("4 sipariş · son 28.12", a.under)          // the orders first
        assertEquals("doğrulanmadı", a.short)                    // what the record lacks before the request's word
        assertTrue(a.wantsPlate); assertFalse(a.member)
        assertEquals(3, a.sentences.size)
        val m = b.rows[1]
        assertEquals("ÜYE A.Ş.", m.title)
        assertEquals(listOf("henüz talep gitmedi", "E-posta eksik"), m.rowLines)
        assertEquals("", m.short)
        assertTrue(m.member); assertEquals("", m.whatsapp)
        assertFalse(SupplierBook.from(obj("{}")).only)
    }

    @Test
    fun readingAndHits() {
        val r = PlateReading.from(obj("""{"success": true, "company": "ÖRNEK", "taxNumber": 1234567890, "taxOffice": "Muratpaşa", "held": true, "name": "Örnek", "listed": false, "reading": "imza"}"""))!!
        assertEquals("1234567890", r.taxNumber); assertTrue(r.held); assertFalse(r.listed)
        assertNull(PlateReading.from(obj("""{"success": true, "company": "ÖRNEK"}""")))
        val hits = SupplierHit.rows(obj("""{"firms": [{"key": "23", "name": "B", "listed": true, "canAdd": true}, {"key": 7, "name": "C", "canAdd": true}, {"key": "", "name": "D", "canAdd": false}]}"""))
        assertEquals(listOf(false, true, false), hits.map { it.joins })
        assertEquals("7", hits[1].key)
    }

    @Test
    fun bodies() {
        assertEquals("""{"taxNumber":"1234567890"}""", SupplierBodies.lookup(" 1234567890 ").toString())
        assertEquals("""{"name":"mavi zeytin"}""", SupplierBodies.lookup("mavi zeytin").toString())
        assertEquals("""{"name":"123456789"}""", SupplierBodies.lookup("123456789").toString())
        assertEquals("""{"reading":"imza","phone":"0242"}""", SupplierBodies.byReading("imza", " ", "0242 ", "").toString())
        assertEquals(mapOf("email" to "a@b.c"), SupplierBodies.fields("a@b.c", "", " "))
        assertEquals("Zaten var", supplierRefusal(obj("""{"success": false, "error": "Zaten var"}""")))
        assertNull(supplierRefusal(obj("""{"success": true, "already": true}""")))
        assertEquals("Eklendi", SupplierReply.from(obj("""{"success": true, "notice": "Eklendi", "supplier": {"key": "9", "name": "Z"}}""")).let { it.notice.takeIf { _ -> it.supplier?.key == "9" } })
    }
}

/** Ledger 312: `notInList` on Jowi's answer and on a quote-from reading. */
class NotInListTest {
    @org.junit.Test fun names() {
        val el = kotlinx.serialization.json.Json.parseToJsonElement("""[{"name":"Ahmet Medikal","action":{"kind":"addSupplier","name":"Ahmet Medikal"}},7,{"name":""},{"x":1},{"name":" Ahmet Medikal "},{"name":"Bora"}]""")
        org.junit.Assert.assertEquals(listOf("Ahmet Medikal", "Bora"), ai.workis.jowi.data.NotInList.names(el))
        org.junit.Assert.assertEquals(emptyList<String>(), ai.workis.jowi.data.NotInList.names(null))
        org.junit.Assert.assertEquals(emptyList<String>(), ai.workis.jowi.data.NotInList.names(kotlinx.serialization.json.JsonPrimitive("x")))
    }
}
