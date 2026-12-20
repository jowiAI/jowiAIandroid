package ai.workis.jowi.data

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 188 — the shapes of Django `crew_quote._ask_json` / `board` / `for_driver` and `carrier_seat._invite_json`. */
class CrewRoundTest {
    private val ask = """{"id":"a1","driverId":"d1","driver":"Ali","state":"answered","chosen":false,"price":"4200.00",
        "currency":"TRY","priceWords":"4.200,00 TRY","vehicle":"van","vehicleLabel":"Panelvan","note":"",
        "dueAt":"2026-12-20T18:00:00+03:00","note_own":"yarın sabah","open":true,"facts":{"number":"TR-12","day":"2026-12-21",
        "pickups":[{"city":"İstanbul","district":"Kadıköy","lines":[{"name":"Seramik","qty":"120","unit":"m²"}]}],
        "dropoff":{"city":"İzmir","district":"Bornova"}}}"""

    @Test fun driverHomeReadsAsksAndOptions() {
        val home = WorkisJson.decodeFromString(DriverHome.serializer(),
            """{"success":true,"driver":{"id":"7","name":"Ali"},"runs":[],"asks":[$ask],"currencies":["TRY","USD","EUR"],
               "vehicles":[{"key":"van","label":"Panelvan"}]}""")
        val a = home.asks!!.single()
        assertEquals("a1", a.id)
        assertEquals("4200.00", a.price)
        assertEquals("yarın sabah", a.noteOwn)
        assertTrue(a.answered)
        assertEquals("TR-12", a.facts?.number)
        assertEquals("Kadıköy / İstanbul", askTown(a.facts?.pickups?.single()))
        assertEquals("Seramik · 120 m²", askLine(a.facts!!.pickups!!.single().lines!!.single()))
        assertEquals("Bornova / İzmir", askTown(a.facts?.dropoff))
        assertEquals(listOf("TRY", "USD", "EUR"), home.currencies)
        assertEquals("van", home.vehicles?.single()?.key)
    }

    @Test fun aBadAskNeverSinksTheHome() {
        val home = WorkisJson.decodeFromString(DriverHome.serializer(),
            """{"driver":{"id":7,"name":"Ali"},"runs":[],"asks":[{"id":{"x":1}},"junk",{"state":"asked"},$ask,
               {"id":"a2","facts":"broken","open":"true"}],"vehicles":"nope"}""")
        assertEquals(listOf("a1", "a2"), home.asks!!.map { it.id })
        assertNull(home.asks!![1].facts)
        assertEquals(true, home.asks!![1].open)
        assertNull(home.vehicles)
        assertEquals("7", home.driver?.id)
    }

    @Test fun askFormFallbackAndBody() {
        val fresh = DriverAsk(id = "a", state = "asked", price = "", currency = "", open = true)
        val f = DriverAskForm.of(fresh, emptyList())
        assertEquals("", f.currency)
        assertEquals("TRY", f.shownCurrency)
        val body = f.copy(price = "1.250,50").body()
        assertEquals(JsonPrimitive("1250.50"), body["price"])
        assertFalse(body.containsKey("currency"))
        assertFalse(body.containsKey("vehicle"))
        assertFalse(body.containsKey("note"))
        // a list was sent: the first is picked; an answer keeps its own
        assertEquals("TRY", DriverAskForm.of(fresh, listOf("TRY", "USD")).currency)
        assertEquals("USD", DriverAskForm.of(fresh.copy(currency = "USD"), listOf("TRY", "USD")).currency)
        val full = DriverAskForm("100", "EUR", "van", " not ").body()
        assertEquals(JsonPrimitive("EUR"), full["currency"])
        assertEquals(JsonPrimitive("van"), full["vehicle"])
        assertEquals(JsonPrimitive("not"), full["note"])
        assertEquals(JsonPrimitive(true), DriverBodies.askDecline()["decline"])
    }

    @Test fun transportBoardReadsTheCrewMap() {
        val b = WorkisJson.decodeFromString(TransportBoard.serializer(),
            """{"requests":[{"id":"r1","status":"open"}],"crew":{"r1":{"asks":[$ask,{"id":"a3","driver":"Veli","state":"chosen",
               "chosen":true,"price":"3900.00","currency":"TRY","vehicle":"truck"}],"crew":[{"id":"d9","name":"Can"},{"name":"x"}],
               "note":"İç tur."},"r2":{"asks":[],"crew":[],"note":""},"r3":"junk"}}""")
        val r1 = b.crew!!["r1"]!!
        assertEquals(2, r1.asks!!.size)
        assertEquals(listOf("d9"), r1.crew!!.map { it.id })
        assertFalse(r1.isEmpty)
        assertTrue(b.crew!!["r2"]!!.isEmpty)
        assertNull(b.crew!!["r3"])
        assertEquals(CrewCost("truck", "3900.00", "TRY"), CrewCost.chosenIn(r1))
        assertNull(CrewCost.chosenIn(b.crew!!["r2"]))
    }

    @Test fun takingFillsTheVehicleOnly() {
        val cost = CrewCost("truck", "3900.00", "TRY")
        val known = listOf("van", "truck")
        val empty = TransportAnswer(price = "")
        assertEquals("truck", empty.take(cost, force = false, known = known).vehicle)
        assertEquals("", empty.take(cost, force = false, known = known).price)
        val held = TransportAnswer(vehicle = "van")
        assertEquals("van", held.take(cost, force = false, known = known).vehicle)
        assertEquals("truck", held.take(cost, force = true, known = known).vehicle)
        assertEquals("van", held.take(CrewCost("ship", "1", "TRY"), force = true, known = known).vehicle)
        val reply = WorkisJson.decodeFromString(CrewChooseReply.serializer(), """{"success":true,"vehicle":"truck","cost":"3900.00","currency":"TRY"}""")
        assertEquals(cost, reply.taken)
        assertEquals(3900.0, reply.taken!!.amount!!, 0.0)
        val ask = CrewRoundBodies.ask(listOf("d1", "d2"))
        assertEquals(JsonPrimitive("ask"), ask["action"])
        assertEquals(2, ask["drivers"]!!.jsonArray.size)
    }

    @Test fun driverRowReadsItsInvitation() {
        val board = WorkisJson.decodeFromString(CargoDriversBoard.serializer(),
            """{"drivers":[{"id":"1","name":"Ali","phone":"0555","state":"invited","userId":null,"inviteGone":false,
               "invite":{"url":"https://workis.ai/workis/panel/davet/u/","text":"Davet","waUrl":"","open":true,"expiresAt":"2026-12-27"}},
               {"id":"2","name":"Veli","state":"invited","invite":null,"inviteGone":true},
               {"id":"3","name":"Can","state":"busy","userId":44,"invite":"weird"}],"canManage":true}""")
        val (a, b, c) = board.drivers!!
        assertEquals("Davet", a.invite?.text)
        assertEquals("", a.invite?.waUrl)
        assertEquals(true, a.invite?.open)
        assertEquals(true, b.inviteGone)
        assertNull(b.invite)
        assertNull(c.invite)
        assertEquals("44", c.userId)
        val again = DriverBodies.reinvite("2", "Veli", "0555")
        assertEquals(JsonPrimitive(true), again["invite"])
        assertEquals(setOf("id", "invite", "name", "phone"), again.keys)
        assertFalse(DriverBodies.driver(null, "A", "1", "").containsKey("email"))
    }
}
