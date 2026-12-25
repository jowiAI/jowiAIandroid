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
}
