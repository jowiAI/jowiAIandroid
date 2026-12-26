package ai.workis.jowi.data

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 202 (iOS d13346d): the phone order — the form's answer, what the declaration sends, the opened order. */
class PhoneOrderTest {
    private fun form(json: String) = WorkisJson.decodeFromString<PhoneOrderForm>(json)

    @Test
    fun theFormOpensWithTheStandardTerms() {
        val f = form(
            """{"success": true, "can": true, "why": "", "code": "",
                "customers": [{"key": "b:1", "name": "Yıldız İnşaat", "city": "Antalya", "hover": "…"}, {"name": "no key"}, 7],
                "standard": {"leadTimeDays": 3, "vadeDays": "45", "terms": {"packaging": "koli", "warranty_months": 24.0}},
                "deliveryMode": "satici_teslim"}""",
        )
        assertEquals(1, f.customerRows.size)
        assertEquals("Yıldız İnşaat · Antalya", f.customerRows.first().line)
        val d = PhoneOrderDraft.opening(f.standardTerms, f.customerRows)
        assertEquals("3", d.leadTime); assertEquals(45, d.vade)
        assertEquals("koli", d.packaging); assertEquals("24", d.warrantyMonths)
        assertEquals("with earlier customers one is CHOSEN, never assumed", "", d.customer)
        assertEquals(listOf(30, 45, 60, 90), PhoneOrderDraft.vadeChoices(45))
        assertEquals(listOf(15, 30, 45, 60, 90), PhoneOrderDraft.vadeChoices(15))
    }

    @Test
    fun aClosedDoorSaysWhyAndAnOddShapeIsRead() {
        val f = form("""{"can": false, "why": "Güvenceli ödeme açık.", "code": "payment", "customers": [], "standard": {"leadTimeDays": null, "vadeDays": null, "terms": {}}}""")
        assertEquals(false, f.can); assertEquals("Güvenceli ödeme açık.", f.why)
        val d = PhoneOrderDraft.opening(f.standardTerms, f.customerRows)
        assertEquals("no earlier customer: the facts are asked at once", PhoneOrderDraft.NEW_FIRM, d.customer)
        assertEquals("", d.leadTime); assertEquals("", d.warrantyMonths)
        val odd = form("""{"can": true, "customers": "none", "standard": []}""")
        assertTrue(odd.customerRows.isEmpty()); assertNull(odd.standardTerms)
    }

    @Test
    fun anEarlierCustomersBody() {
        assertFalse(PhoneOrderDraft().ready)
        val d = PhoneOrderDraft(
            customer = "b:1", lines = listOf(PhoneOrderLine("K-1", "Vana", "TRY", qty = "2", price = "12,5")),
            leadTime = "3", vade = 30, packaging = " koli ", warrantyMonths = "24",
        )
        assertTrue(d.ready)
        val b = d.body
        assertEquals(JsonObject(mapOf("key" to JsonPrimitive("b:1"))), b["buyer"])
        val line = b["lines"]!!.jsonArray.first().jsonObject
        assertEquals(JsonPrimitive("K-1"), line["sku"]); assertEquals(JsonPrimitive("2"), line["qty"])
        assertEquals("the wire's decimal mark is the dot", JsonPrimitive("12.5"), line["unitPrice"])
        assertEquals(JsonPrimitive(3), b["leadTimeDays"]); assertEquals(JsonPrimitive(30), b["vadeDays"])
        val terms = b["terms"]!!.jsonObject
        assertEquals(JsonPrimitive("koli"), terms["packaging"]); assertEquals(JsonPrimitive(24), terms["warrantyMonths"])
        assertNull("an empty term is not sent — the standard one stands", terms["returnsText"])
        assertNull("the delivery is always the seller's", b["deliveryMode"])
    }

    @Test
    fun aNewFirmNeedsEveryFactButTheEmail() {
        val facts = PhoneOrderFacts(
            company = "Yıldız İnşaat Ltd", taxNumber = "1234567890", taxOffice = "Muratpaşa",
            address = "Sanayi Cad. 4", district = "Kepez", city = "", phone = "0532 111 22 33", email = "",
        )
        var d = PhoneOrderDraft(customer = PhoneOrderDraft.NEW_FIRM, facts = facts, lines = listOf(PhoneOrderLine("K-1", "Vana", null, qty = "1", price = "10")))
        assertFalse("the city is missing", d.ready)
        d = d.copy(facts = facts.copy(city = "Antalya"))
        assertTrue(d.ready)
        val buyer = d.body["buyer"]!!.jsonObject
        assertEquals(JsonPrimitive("1234567890"), buyer["taxNumber"]); assertEquals(JsonPrimitive(""), buyer["email"])
        assertNull(buyer["key"])
        assertNull(d.body["leadTimeDays"]); assertNull("nothing typed: the server fills or says what is missing", d.body["terms"])
        assertFalse("a line without its price", d.copy(lines = d.lines.map { it.copy(price = " ") }).ready)
    }

    @Test
    fun theOpenedOrder() {
        val o = WorkisJson.decodeFromString<PhoneOrderOpened>(
            """{"success": true, "orderIds": ["o1"], "poNumbers": ["WPO-202612-AB12CD"],
                "buyer": {"name": "Yıldız İnşaat", "born": true}, "signed": false,
                "message": {"text": "Merhaba…", "url": "https://workis.ai/siparis-teyit/x/", "whatsapp": "https://wa.me/905321112233?text=Merhaba"},
                "ordersUrl": "/workis/panel/siparisler/", "said": "Sipariş açıldı."}""",
        )
        assertEquals(listOf("WPO-202612-AB12CD"), o.poNumbers); assertEquals(false, o.signed)
        assertEquals(true, o.buyer?.born); assertEquals("Sipariş açıldı.", o.said)
        assertTrue(o.message?.whatsapp.orEmpty().startsWith("https://"))
    }

    // Ledger 205 (iOS 6cb2ff6): the seller's correction of a phone order its buyer objected to.
    @Test
    fun theSellersCorrectionSendsOnlyWhatChanged() {
        val f = form(
            """{"can": false, "why": "x", "code": "payment", "customers": [], "standard": {},
                "fixes": [{"orderId": "o1", "poNumber": "WPO-1", "buyer": "Yıldız", "currency": "TRY", "note": "fiyat 10 olacaktı",
                           "lines": [{"id": "l1", "name": "Vana", "sku": "K-1", "qty": 2, "unit": "adet", "unitPrice": 12.5},
                                     {"id": "l2", "name": "Conta", "sku": "K-2", "qty": 5, "unit": "adet", "unitPrice": 3}]}]}""",
        )
        val fix = f.pendingFixes.single() // the fixes come whatever `can` says
        assertEquals("fiyat 10 olacaktı", fix.note)
        val qty = mutableMapOf("l1" to "2", "l2" to "5")
        val price = mutableMapOf("l1" to "12,5", "l2" to "3")
        assertTrue("as the order stands: the figures are right", fix.changed(qty, price).isEmpty())
        price["l1"] = "10"
        assertEquals(
            listOf(JsonObject(mapOf("id" to JsonPrimitive("l1"), "qty" to JsonPrimitive("2"), "unitPrice" to JsonPrimitive("10")))),
            fix.changed(qty, price),
        )
        qty["l2"] = ""
        assertEquals("an emptied amount is sent — the server refuses it in its words", 2, fix.changed(qty, price).size)
        val body = PhoneOrderFix.body(emptyList(), "  tamam ")
        assertTrue(body["lines"]!!.jsonArray.isEmpty()); assertEquals(JsonPrimitive("tamam"), body["note"])
    }

    @Test
    fun oddFixesNeverSinkTheForm() {
        val f = form("""{"can": true, "why": "", "code": "", "customers": [], "standard": {}, "fixes": "none"}""")
        assertEquals(true, f.can); assertTrue(f.pendingFixes.isEmpty())
        assertTrue(form("""{"can": true}""").pendingFixes.isEmpty())
        val g = form("""{"can": true, "fixes": [7, {"poNumber": "no order"}, {"orderId": 12, "lines": [{"name": "no id"}, {"id": 3, "qty": "2", "unitPrice": "1,5"}]}]}""")
        assertEquals("12", g.pendingFixes.single().orderId)
        assertEquals(1.5, g.pendingFixes.single().lines.single().unitPrice!!, 0.0)
    }
}
