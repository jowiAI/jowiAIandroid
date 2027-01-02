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

/** Ledger 314: `works/` — the envelope, the segments, an odd card skipped. */
class ObjectionTest {
    @Test fun markRidesOnlyTheDraftsOwnWords() {
        val d = ai.workis.jowi.data.JowiDoor
        assertNull(d.takeObjection("x"))
        d.draft = "Satış askısına itiraz ediyorum: "; d.objecting = d.draft
        assertEquals("Satış askısına itiraz ediyorum: ", d.takeDraft()); assertNull(d.takeDraft())
        assertEquals(true, d.takeObjection("Satış askısına itiraz ediyorum: fiyatlar güncel"))
        assertNull(d.takeObjection("Satış askısına itiraz ediyorum: yine"))
        d.objecting = "Satış askısına itiraz ediyorum: "
        assertNull(d.takeObjection("eldiven var mı")); assertNull(d.objecting)
    }
}

class ApDoorTest {
    @Test fun place() {
        val T = ai.workis.jowi.data.WorkisTarget
        val d = ai.workis.jowi.data.ApDoor
        assertEquals("terms", d.place(ai.workis.jowi.data.WorkisTarget(kind = "order", id = "7", step = "terms"), "9")!!.step)
        assertEquals("order:9", d.place(ai.workis.jowi.data.WorkisTarget(kind = "jowi", id = "3"), "9")!!.let { it.kind + ":" + it.id })
        assertEquals("9", d.place(null, "9")!!.id)
        assertNull(d.place(null, "")); assertNull(d.place(null, null))
    }
}

class QuoteCountTest {
    private fun q(j: String) = ai.workis.jowi.data.WorkisJson.decodeFromString(ai.workis.jowi.data.PLQuoteFrom.serializer(), j)
    @Test fun drawnOnlyWithEverything() {
        val full = q("""{"summary":"3 teklif","canChange":true,"n":3,"only":true,"firms":[{"key":12,"name":"A"},{"name":"x"},{"key":"v:b","name":null}],"limits":{"nMin":1,"nMax":5,"nDefault":3}}""")
        assertEquals(ai.workis.jowi.data.QuoteCount(3, 1, 5), ai.workis.jowi.data.QuoteCount.of(full))
        assertEquals("""{"n":4,"firms":[{"key":"12","name":"A"},{"key":"v:b","name":""}],"only":true}""", ai.workis.jowi.data.QuoteCount.record(full, 4).toString())
        assertNull(ai.workis.jowi.data.QuoteCount.of(q("""{"canChange":false,"n":3,"limits":{"nMin":1,"nMax":5}}""")))
        assertNull(ai.workis.jowi.data.QuoteCount.of(q("""{"canChange":true,"n":3}""")))
        assertNull(ai.workis.jowi.data.QuoteCount.of(q("""{"canChange":true,"n":3,"limits":{"nMin":3,"nMax":3}}""")))
        assertNull(ai.workis.jowi.data.QuoteCount.of(q("""{"canChange":true,"limits":{"nMin":1,"nMax":5}}""")))
        assertEquals("""{"n":2,"firms":[],"only":false}""", ai.workis.jowi.data.QuoteCount.record(q("""{"canChange":true}"""), 2).toString())
    }
}

class ApDoorRowTest {
    private fun inbox(j: String) = ai.workis.jowi.data.WorkisJson.decodeFromString(ai.workis.jowi.data.Approvals.serializer(), j)
    @Test fun oneGroupOnlyWhenEveryRowSpeaks() {
        val d = inbox("""{"fund":[{"orderId":7,"po":"WPO-7","text":"Ödemeyi bloke edin.","stepLabel":"Ödeme","turn":true,"target":{"kind":"order","id":7,"step":"payment"}},
            {"orderId":8,"canFund":false,"text":"x"}],
          "returnOffer":[{"lineId":3,"orderId":"9","po":"WPO-9","name":"Eldiven","text":"İade hakkınız sürüyor: 12 gün kaldı.","stepLabel":"İade hakkı","turn":false}],
          "inspection":[{"lineId":2,"orderId":"9","text":"Teslim alındı."}]}""")
        val rows = ai.workis.jowi.data.ApDoorRow.sentences(d)!!
        assertEquals(listOf("fund.7", "inspection.2", "returnOffer.3"), rows.map { it.id })
        assertEquals("payment", rows[0].place!!.step); assertEquals("9", rows[2].place!!.id); assertEquals(false, rows[2].turn)
        assertNull(ai.workis.jowi.data.ApDoorRow.sentences(inbox("""{"fund":[{"orderId":7,"text":"a"}],"overdue":[{"orderId":8}]}""")))
        assertNull(ai.workis.jowi.data.ApDoorRow.sentences(inbox("""{"award":[{"title":"x"}]}""")))
    }
    @Test fun headText() {
        val l = ai.workis.jowi.data.WorkisJson.decodeFromString(ai.workis.jowi.data.PurchaseListDetail.serializer(), """{"list":{"id":1,"headText":"taslak · 2 ürün · 3 firma"}}""")
        assertEquals("taslak · 2 ürün · 3 firma", l.list!!.headText)
    }
}

class ConsoleSellingTest {
    @Test fun row() {
        val rows = ai.workis.jowi.data.WorkisJson.decodeFromString(ai.workis.jowi.data.ConsolePartners.serializer(),
            """{"partners":[{"id":7,"name":"A","selling":{"state":"paused","sells":false,"text":"Satış askıda","waits":false,"objection":{"text":"Fiyatlar güncel","at":"2027-01-02T08:00:00Z"}}},
               {"id":8,"selling":{"sells":true,"text":"Satıyor","objection":null}},{"id":9,"selling":null},{"id":10,"selling":"x"}]}""").partners!!
        val a = ai.workis.jowi.data.ConsoleSelling.from(rows[0].selling)!!
        assertEquals(false, a.sells); assertEquals("Satış askıda", a.text); assertEquals("Fiyatlar güncel", a.objectionText)
        val b = ai.workis.jowi.data.ConsoleSelling.from(rows[1].selling)!!
        assertEquals(true, b.sells); assertEquals("", b.objectionText)
        assertNull(ai.workis.jowi.data.ConsoleSelling.from(rows[2].selling)); assertNull(ai.workis.jowi.data.ConsoleSelling.from(rows[3].selling))
    }
}

class AppDetailSidesTest {
    private fun d(j: String) = ai.workis.jowi.data.WorkisJson.decodeFromString(ai.workis.jowi.data.ApplicationDetail.serializer(), j)
    @Test fun sidesAndLabels() {
        val a = d("""{"id":5,"role":"buyer","status":"active","selling":{"sells":true,"text":"Satış tarafı açık"},"roleLabel":"Alıcı","statusLabel":"Aktif"}""")
        assertEquals(true, ai.workis.jowi.data.ConsoleSelling.from(a.selling)!!.sells); assertEquals("Aktif", a.statusLabel)
        val b = d("""{"id":6,"role":"carrier","selling":null,"roleLabel":"Kargocu"}""")
        assertNull(ai.workis.jowi.data.ConsoleSelling.from(b.selling)); assertEquals("Kargocu", b.roleLabel)
        val c = d("""{"id":7,"role":"buyer","status":"new"}""")
        assertNull(ai.workis.jowi.data.ConsoleSelling.from(c.selling)); assertNull(c.roleLabel); assertNull(c.statusLabel)
    }
}

class WhyNoQuoteTest {
    private fun inv(j: String) = ai.workis.jowi.data.WorkisJson.decodeFromString(ai.workis.jowi.data.SellerInvitation.serializer(), j)
    @Test fun aSuspendedSellerIsNotAsked() {
        val a = inv("""{"id":1,"status":"invited","whyNoQuote":"Satışınız askıda: şu an teklif gönderemezsiniz."}""")
        assertEquals(true, a.isOpen); assertEquals(false, a.mayQuote)
        assertEquals(true, inv("""{"id":2,"status":"viewed","whyNoQuote":""}""").mayQuote)
        assertEquals(true, inv("""{"id":3,"status":"invited"}""").mayQuote)
        assertEquals(false, inv("""{"id":4,"status":"withdrawn"}""").mayQuote)
    }
}

class WorksTest {
    @Test fun page() {
        val o = Json.parseToJsonElement("""{"success":true,"side":"buy","segment":"ordered",
          "segments":[{"key":"quoting","label":"Teklifte","count":3,"turn":1},{"key":"ordered","label":"Siparişte","count":0},{"label":"x"}],
          "items":[
            {"kind":"order","id":17,"title":"WPO-1","subtitle":"Liste · Satıcı · 10,00 TRY","label":"","origin":{"kind":"phone","text":"Telefonla alınan sipariş"},
             "steps":[{"key":"terms","label":"Koşullar","state":"now"}],
             "next":{"who":"me","whoLabel":"Sizde","text":"Kabul edin.","turn":true,"target":{"kind":"order","id":17,"step":"terms","job":"transport","lineId":null}},
             "order":{"id":17,"po":"WPO-1","role":"buyer","phone":{"state":"told","text":"Kontrol edin.","canAccept":true}}},
            {"kind":"list","id":"9","title":"Eldiven","label":"Taslak","next":{"who":"me","text":"","turn":false,"target":{"kind":"list","id":"9","step":"list"}}},
            {"kind":"request"}, 5
          ],"nextOffset":20}""") as kotlinx.serialization.json.JsonObject
        val p = ai.workis.jowi.data.WorksPage.from(o)
        assertEquals("ordered", p.segment); assertEquals(20, p.nextOffset)
        assertEquals(listOf("Teklifte · 3", "Siparişte"), p.segments.map { it.word })
        assertEquals(2, p.items.size)
        val a = p.items[0]
        assertEquals("order:17", a.key); assertEquals("Sizde", a.whoLabel); assertEquals("Telefonla alınan sipariş", a.originText)
        assertEquals(true, a.next!!.mine); assertEquals("terms", a.nextDoor.step); assertEquals("", a.door.step)
        assertEquals(true, a.order!!.phone!!.mine); assertEquals("now", a.steps[0].state)
        assertEquals("Taslak", p.items[1].label); assertEquals(false, p.items[1].next!!.mine)
    }

    @Test fun doorLineAndListRow() {
        val p = ai.workis.jowi.data.WorksPage.from(Json.parseToJsonElement("""{"segment":"quoting",
          "segments":[{"key":"quoting","label":"Teklifte","count":8},{"key":"ordered","label":"Siparişte","count":11},{"key":"done","label":"Biten","count":40}],
          "items":[{"kind":"list","id":9,"title":"Eldiven","list":{"id":9,"title":"Eldiven","status":"draft","canArchive":true,"canCopy":false}},
                   {"kind":"list","id":10,"title":"x","list":"odd"}]}""") as kotlinx.serialization.json.JsonObject)
        assertEquals("Teklifte 8 · Siparişte 11", p.doorLine)
        assertEquals(true, p.items[0].list!!.canArchive); assertEquals("9", p.items[0].list!!.id)
        assertNull(p.items[1].list)
        val q = ai.workis.jowi.data.WorksPage.from(Json.parseToJsonElement("""{"segments":[{"key":"quoting","label":"Teklifte","count":0},{"key":"done","label":"Biten","count":3}]}""") as kotlinx.serialization.json.JsonObject)
        assertNull(q.doorLine)
    }

    @Test fun lastPage() {
        val p = ai.workis.jowi.data.WorksPage.from(Json.parseToJsonElement("""{"segment":"done","items":[],"nextOffset":null}""") as kotlinx.serialization.json.JsonObject)
        assertNull(p.nextOffset); assertEquals(0, p.items.size)
    }
}
