package ai.workis.jowi.data

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 196 — Django `services/load_said.py` shapes; ports iOS TransportTests' 2026-12-21 cases. */
class LoadSaidTest {
    private val loaded = """{"id": "r9", "status": "open", "route": "Tuzla → Kadıköy",
     "pickups": [{"name": "Örnek A", "city": "İstanbul", "district": "Tuzla", "lines": [],
                  "load": {"packaging": "Paletli, streçli", "words": "en büyük parça 1.00 × 1.50 × 1.50 m · 240 kg · 6 koli", "hint": "en az 8 m³ panelvan", "vehicle": "van_8"}},
                 {"name": "Örnek B", "city": "İstanbul", "district": "Pendik", "lines": [], "load": {"packaging": "Koli", "words": "", "hint": "", "vehicle": ""}},
                 {"name": "Örnek C", "city": "İstanbul", "district": "Kartal", "lines": [], "load": null}],
     "dropoff": {}, "loadHint": {"vehicle": "van_8", "hint": "en az 8 m³ panelvan"}}"""

    private fun request(s: String) = WorkisJson.decodeFromString(TransportRequest.serializer(), s)

    @Test fun aPickupCarriesWhatTheSellerSaidOfTheLoad() {
        val r = request(loaded)
        assertEquals("en büyük parça 1.00 × 1.50 × 1.50 m · 240 kg · 6 koli · Paletli, streçli", r.pickups!![0].load?.line)
        assertEquals("only what was said", "Koli", r.pickups!![1].load?.line)
        assertNull(r.pickups!![2].load)
        assertEquals("en az 8 m³ panelvan", r.loadHint?.shown)
        // a request of before the note has neither
        val old = request("""{"id":"r1","status":"open","pickups":[{"name":"A","lines":[]}]}""")
        assertNull(old.loadHint); assertNull(old.pickups!!.single().load)
    }

    @Test fun aBadLoadNeverSinksTheRequestOrTheBoard() {
        val board = WorkisJson.decodeFromString(TransportBoard.serializer(),
            """{"requests":[{"id":"r2","status":"open","pickups":[{"name":"A","lines":[],"load":"junk"},
               {"name":"B","lines":[],"load":{"words":{"x":1}}}],"loadHint":[1,2]}]}""")
        val r = board.requests!!.single()
        assertEquals("r2", r.id)
        assertNull(r.pickups!![0].load); assertNull(r.pickups!![1].load); assertNull(r.loadHint)
        assertNull("an empty hint draws nothing", TransportLoadHint(vehicle = "van_8", hint = "").shown)
    }

    @Test fun theHintStartsAnEmptyFormAndNeverReplacesAChoice() {
        val r = request(loaded)
        val a = TransportAnswer.of(r, listOf("TRY")).suggest(r.loadHint, listOf("doblo", "van_8"))
        assertEquals("van_8", a.vehicle)
        val b = a.copy(vehicle = "doblo").suggest(r.loadHint, listOf("doblo", "van_8"))
        assertEquals("the vehicle is the carrier's decision", "doblo", b.vehicle)
        val c = TransportAnswer.of(r, listOf("TRY")).suggest(r.loadHint, listOf("doblo"))
        assertEquals("a vehicle the form does not offer is left out", "", c.vehicle)
        // "Bunu al" wins: take first, then the hint finds the form no longer empty
        val d = TransportAnswer.of(r, listOf("TRY"))
            .take(CrewCost("doblo", "4200.00", "TRY"), force = true, known = listOf("doblo", "van_8"))
            .suggest(r.loadHint, listOf("doblo", "van_8"))
        assertEquals("doblo", d.vehicle)
        // an earlier quote's vehicle wins too
        val quoted = request("""{"id":"r3","status":"open","quote":{"legs":[{"vehicle":"doblo"}]},"loadHint":{"vehicle":"van_8","hint":"x"}}""")
        assertEquals("doblo", TransportAnswer.of(quoted, listOf("TRY")).suggest(quoted.loadHint, listOf("doblo", "van_8")).vehicle)
    }

    @Test fun theDriversFactsCarryTheSameLines() {
        val home = WorkisJson.decodeFromString(DriverHome.serializer(),
            """{"asks":[{"id":"a1","open":true,"facts":{"number":"TR-12","pickups":[{"city":"İstanbul","district":"Tuzla",
               "lines":[],"load":{"packaging":"","words":"240 kg","hint":"","vehicle":""}}],"dropoff":{"city":"İzmir"},
               "loadHint":{"vehicle":"van_8","hint":"en az 8 m³ panelvan"}}}]}""")
        val f = home.asks!!.single().facts!!
        assertEquals("240 kg", f.pickups!!.single().load?.line)
        assertEquals("en az 8 m³ panelvan", f.loadHint?.shown)
    }

    @Test fun theSellersLoadGoesAsTypedAndOnlyWhenWritten() {
        val all = QuoteLoad(pieceW = "1,00", pieceL = " 1,50 ", pieceH = "1.5", weightKg = "240", packages = "6").terms()
        assertEquals(mapOf("pieceW" to "1,00", "pieceL" to "1,50", "pieceH" to "1.5", "weightKg" to "240", "packages" to "6"), all)
        assertTrue(QuoteLoad(pieceW = "", pieceL = " ", pieceH = "", weightKg = "", packages = "").terms().isEmpty())
        assertEquals(mapOf("weightKg" to "240"), QuoteLoad(weightKg = "240 ").terms())
    }

    @Test fun theDraftRestoresEitherSpellingNumberOrText() {
        val snake = WorkisJson.parseToJsonElement(
            """{"packaging":"Koli","piece_w":"1,20","piece_l":1.5,"piece_h":"0.8","weight_kg":240,"packages":"6"}""").jsonObject
        assertEquals(QuoteLoad("1,20", "1.5", "0.8", "240", "6"), QuoteLoad.fromDraft(snake))
        val camel = WorkisJson.parseToJsonElement("""{"pieceW":"1","pieceL":"2","pieceH":"3","weightKg":"10.5","packages":2}""").jsonObject
        assertEquals(QuoteLoad("1", "2", "3", "10.5", "2"), QuoteLoad.fromDraft(camel))
        // a key the draft lacks (or null) keeps what the form holds
        val part = JsonObject(mapOf("packages" to JsonPrimitive("4")))
        assertEquals(QuoteLoad(weightKg = "99", packages = "4"), QuoteLoad.fromDraft(part, QuoteLoad(weightKg = "99")))
    }
}
