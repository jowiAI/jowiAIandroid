package ai.workis.jowi.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ledger 198 — the shapes of Django `crew_offer.board` / `for_driver` / the 409 of `assign`, the three bodies, the
 * mate group; and (ledger 188, still standing) `carrier_seat._invite_json`.
 */
class CrewOfferTest {
    private val board = """{"success":true,"note":"Bu, firmanızın kendi işidir.","currencies":["TRY","USD","EUR"],"shipments":[
        {"id":"s1","number":"WSH-1","day":"2026-12-22","route":"Kepez → Muratpaşa","packages":4,"canOffer":true,
         "opensOn":"2026-12-21","early":"","plate":"","given":null,
         "offers":[{"id":"o1","driverId":"d1","driver":"Ali Kaya","state":"accepted","price":"900.00","currency":"TRY",
                    "priceWords":"900,00 TRY","note":"","replyNote":"sabah gelirim","vehicles":[{"id":"v1","plate":"07 ABC 123"},{"id":"v2","plate":"07 XY 9"}]},
                   {"id":"o2","driverId":"d2","driver":"Veli","state":"offered","price":"900.00","priceWords":"900,00 TRY","vehicles":[]},
                   {"id":"o3","driver":"Can","state":"declined"},{"id":"o4","state":"assigned"},{"id":"o5","state":"weird"}],
         "crew":[{"id":"d1","name":"Ali Kaya","vehicles":[{"id":"v1","plate":"07 ABC 123"}]},{"id":"d2","name":"Veli"}]},
        {"id":"s2","number":"WSH-2","day":"2026-12-28","route":"A → B","packages":1,"canOffer":false,"early":"… 27.12.2026 gününden itibaren …",
         "plate":"","given":null,"offers":[],"crew":[]},
        {"id":"s3","number":"WSH-3","day":"2026-12-22","route":"C → D","packages":2,"canOffer":false,"early":"","plate":"07 ABC 123",
         "given":{"id":"o9","driverId":"d1","driver":"Ali Kaya","state":"assigned","price":"800.00","currency":"TRY",
                  "priceWords":"800,00 TRY","note":"","replyNote":"","plate":"07 ABC 123"},"offers":[],"crew":[]},
        {"id":"s4","route":"E → F","canOffer":true,"crew":[],"plate":"34 OWN 1"},
        {"id":"s5","canOffer":false,"early":""}
    ]}"""

    private fun read(s: String) = WorkisJson.decodeFromString(CrewOfferBoard.serializer(), s)

    @Test fun theBoardReadsOffersCrewAndTheDoor() {
        val b = read(board)
        assertEquals("Bu, firmanızın kendi işidir.", b.note)
        assertEquals(listOf("TRY", "USD", "EUR"), b.currencies)
        val (s1, s2, s3, s4, s5) = b.shipments!!
        assertEquals(4, s1.packages)
        assertEquals(CrewOfferDoor.Offer, s1.door)
        assertEquals(listOf("d1", "d2"), s1.crew!!.map { it.id })
        val offers = s1.offers!!
        assertEquals(listOf("o1", "o2", "o3", "o4", "o5"), offers.map { it.id })
        assertEquals(
            listOf(CrewOfferState.Accepts, CrewOfferState.Waiting, CrewOfferState.Declines, CrewOfferState.Given, CrewOfferState.Waiting),
            offers.map { it.offerState },
        )
        assertEquals("900.00", offers[0].price)
        assertEquals("sabah gelirim", offers[0].replyNote)
        assertEquals(listOf("07 ABC 123", "07 XY 9"), offers[0].vehicles!!.map { it.shown })
        assertNull(s1.given)
        // too early: the sentence, no door
        assertEquals(CrewOfferDoor.Early, s2.door)
        assertEquals("… 27.12.2026 gününden itibaren …", s2.early)
        // given: the driver, its plate, its price — nothing else stands
        assertEquals("o9", s3.given?.id)
        assertEquals("Ali Kaya · 07 ABC 123", s3.givenLine)
        assertEquals("800,00 TRY", s3.given?.priceWords)
        assertEquals(CrewOfferDoor.None, s3.door)
        // may offer, nobody ready; the own plate stands
        assertEquals(CrewOfferDoor.NoCrew, s4.door)
        assertEquals("34 OWN 1", s4.plate)
        assertEquals(CrewOfferDoor.None, s5.door)
    }

    @Test fun junkRowsNeverSinkTheBoard() {
        val b = read("""{"currencies":"TRY","shipments":[{"id":{"x":1}},"junk",{"route":"no id"},
            {"id":7,"packages":"3","canOffer":"true","given":"weird","offers":[{"id":"o1","vehicles":"nope"},{"x":1},12],
             "crew":[{"name":"no id"},{"id":5,"name":"Ali"}]}]}""")
        assertNull(b.currencies)
        val s = b.shipments!!.single()
        assertEquals("7", s.id)
        assertEquals(3, s.packages)
        assertEquals(true, s.canOffer)
        assertNull(s.given)
        assertEquals(listOf("o1"), s.offers!!.map { it.id })
        assertNull(s.offers!!.single().vehicles)
        assertEquals(listOf("5"), s.crew!!.map { it.id })
        assertEquals(CrewOfferDoor.Offer, s.door)
        // a given row whose plate is empty falls back to the shipment's
        val g = read("""{"shipments":[{"id":"s","plate":"07 P 1","given":{"id":"o","driver":"Ali","plate":""}}]}""").shipments!!.single()
        assertEquals("Ali · 07 P 1", g.givenLine)
        assertTrue(read("""{"shipments":"none"}""").shipments == null)
    }

    @Test fun theThreeBodies() {
        val offer = CrewOfferBodies.offer(listOf("d1", "d2"), "1.250,50", "USD", "  sabah 9  ")
        assertEquals(JsonPrimitive("offer"), offer["action"])
        assertEquals(JsonArray(listOf(JsonPrimitive("d1"), JsonPrimitive("d2"))), offer["drivers"])
        assertEquals(JsonPrimitive("1250.50"), offer["price"])
        assertEquals(JsonPrimitive("USD"), offer["currency"])
        assertEquals(JsonPrimitive("sabah 9"), offer["note"])
        val bare = CrewOfferBodies.offer(listOf("d1"), "900", "", "   ")
        assertEquals(setOf("action", "drivers", "price"), bare.keys)

        val assign = CrewOfferBodies.assign("o1", null)
        assertEquals(setOf("action", "id"), assign.keys)
        assertEquals(JsonPrimitive("assign"), assign["action"])
        assertEquals(JsonPrimitive("o1"), assign["id"])
        assertEquals(JsonPrimitive("v2"), CrewOfferBodies.assign("o1", "v2")["vehicleId"])

        assertEquals(setOf("action"), CrewOfferBodies.withdraw().keys)
        assertEquals(JsonPrimitive("withdraw"), CrewOfferBodies.withdraw()["action"])
    }

    @Test fun theGiveAsksThePlateOnlyForSeveralVehicles() {
        val s1 = read(board).shipments!!.first()
        assertEquals(listOf("v1", "v2"), CrewOfferBodies.platesToAsk(s1.offers!![0])!!.map { it.id })
        assertNull(CrewOfferBodies.platesToAsk(s1.offers!![1]))
        assertNull(CrewOfferBodies.platesToAsk(CrewOffer(id = "x", vehicles = listOf(CrewOfferPlate("v1", "07 A 1")))))
        // the 409 of `assign` carries the plates
        val refused = WorkisJson.parseToJsonElement(
            """{"success":false,"error":"Bu sürücü birden çok araca yazılı.","vehicles":[{"id":"v1","plate":"07 A 1"},{"plate":"no id"},"x"]}""").jsonObject
        assertEquals(listOf("v1"), CrewOfferBodies.platesIn(refused).map { it.id })
        assertTrue(CrewOfferBodies.platesIn(WorkisJson.parseToJsonElement("""{"error":"x"}""").jsonObject).isEmpty())
        assertTrue(CrewOfferBodies.platesIn(null).isEmpty())
    }

    @Test fun theDriverReadsItsOffers() {
        val home = WorkisJson.decodeFromString(DriverHome.serializer(),
            """{"success":true,"driver":{"id":7,"name":"Ali"},"carrier":"Hızlı","runs":[],"asks":[{"id":"old"}],"offers":[
               {"id":"o1","state":"offered","price":"900.00","currency":"TRY","priceWords":"900,00 TRY","firmNote":"sabah 9 alım",
                "replyNote":"","note":"Firmanız bu işi size bu fiyata teklif ediyor.",
                "facts":{"number":"WSH-1","day":"2026-12-22","pickup":{"city":"Antalya","district":"Kepez"},
                         "dropoff":{"city":"Antalya","district":"Muratpaşa"},"lines":[{"name":"Rulman 6205","qty":40}],
                         "packages":4,"packageNote":"4 koli",
                         "load":{"packaging":"Koli","words":"240 kg","hint":"en az 8 m³ panelvan","vehicle":"van_8"}}},
               {"id":"o2","state":"accepted","priceWords":"700,00 TRY","facts":{"number":"WSH-2","load":null}},
               {"id":{"x":1}},"junk",{"id":"o3","facts":"broken"}]}""")
        val offers = home.offers!!
        assertEquals(listOf("o1", "o2", "o3"), offers.map { it.id })
        val o1 = offers[0]
        assertTrue(o1.offered); assertFalse(o1.accepted)
        assertEquals("sabah 9 alım", o1.firmNote)
        val f = o1.facts!!
        assertEquals("Kepez / Antalya", offerTown(f.pickup))
        assertEquals("Muratpaşa / Antalya", offerTown(f.dropoff))
        assertEquals("Rulman 6205 · 40", offerLine(f.lines!!.single()))
        assertEquals(4, f.packages)
        assertEquals("4 koli", f.packageNote)
        assertEquals("240 kg · Koli", f.load?.line)
        assertEquals("en az 8 m³ panelvan", f.loadHint?.shown)
        assertEquals("van_8", f.loadHint?.vehicle)
        // facts.load null: no line, no hint
        val o2 = offers[1]
        assertTrue(o2.accepted); assertFalse(o2.offered)
        assertNull(o2.facts?.load); assertNull(o2.facts?.loadHint)
        assertNull(offers[2].facts)
        // an older home without offers stands
        assertNull(WorkisJson.decodeFromString(DriverHome.serializer(), """{"runs":[],"offers":"x"}""").offers)
    }

    @Test fun theDriversAnswer() {
        val yes = CrewOfferBodies.driverAnswer(true, "  tamam ")
        assertEquals(JsonPrimitive(true), yes["accept"])
        assertEquals(JsonPrimitive("tamam"), yes["note"])
        assertFalse(yes.containsKey("decline"))
        val no = CrewOfferBodies.driverAnswer(false, "")
        assertEquals(setOf("decline"), no.keys)
        assertEquals(JsonPrimitive(true), no["decline"])
    }

    @Test fun aGroupOfMatesSaysHowManyItHolds() {
        val r = WorkisJson.decodeFromString(TransportRequest.serializer(),
            """{"id":"r7","status":"open","mate":{"number":"WTT-A + WTT-B","alone":1600.0,"aloneWords":"1.600,00 TRY","currency":"TRY",
               "day":"2026-12-28","myDay":"2026-12-28","n":2,"members":[{"number":"WTT-A","alone":1000.0,"now":800.0,"nowWords":"800,00 TRY"}]}}""")
        assertTrue(r.mate!!.isGroup)
        assertEquals(2, r.mate!!.n)
        val one = WorkisJson.decodeFromString(TransportRequest.serializer(),
            """{"id":"r8","status":"open","mate":{"number":"WTT-A","aloneWords":"1.000,00 TRY","n":1}}""")
        assertFalse(one.mate!!.isGroup)
        val older = WorkisJson.decodeFromString(TransportRequest.serializer(), """{"id":"r9","mate":{"number":"WTT-A","n":"x"}}""")
        assertFalse("an older server (or junk): the sentence for two", older.mate!!.isGroup)
    }

    @Test fun transportBoardNoLongerReadsTheCrew() {
        val b = WorkisJson.decodeFromString(TransportBoard.serializer(),
            """{"requests":[{"id":"r1","status":"open"}],"crew":{"r1":{"asks":[],"crew":[],"note":""}}}""")
        assertEquals(listOf("r1"), b.requests!!.map { it.id })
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
