package ai.workis.jowi.data

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 195 (iOS f63238e): the coordinator's vehicle type table, `console/cargo/vehicle-types/`. */
class ConsoleVehicleTypesTest {
    private fun reply(json: String) = WorkisJson.decodeFromString<ConsoleVehicleTypes>(json)

    @Test
    fun theTableReadsATypeWithAndWithoutMeasures() {
        val page = reply(
            """{"success": true, "canWrite": true, "classes": ["motosiklet", "panelvan"], "types": [{"key": "moto", "tr": "Motokurye", "en": "Moto courier", "label": "Motokurye", "klass": "motosiklet", "on": true, "pos": 1, "w": null, "l": null, "h": null, "dw": null, "dh": null, "measures": "", "door": "", "volume": null}, {"key": "doblo", "tr": "Doblo panelvan", "en": "Doblo panel van", "label": "Doblo panelvan", "klass": "panelvan", "on": false, "pos": 2, "w": 1.4, "l": 1.6, "h": 1.2, "dw": 1.2, "dh": 1.15, "measures": "1.40 × 1.60 × 1.20 m", "door": "1.20 × 1.15 m", "volume": 2.69}]}""",
        )
        assertEquals(true, page.canWrite)
        assertEquals(listOf("motosiklet", "panelvan"), page.classes)
        val types = page.types!!
        assertEquals(2, types.size)
        assertNull(types[0].w)
        assertEquals(1.15, types[1].dh!!, 1e-9)
        assertFalse("a closed type stays in the table", types[1].open)
        assertTrue(types[0].open)
        // the row's lines
        assertEquals("", types[0].sizes("kapı"))
        assertNull(types[0].volumeText)
        assertEquals("1.40 × 1.60 × 1.20 m · kapı 1.20 × 1.15 m", types[1].sizes("kapı"))
        assertEquals("2.69 m³", types[1].volumeText)
    }

    @Test
    fun aSaveAnswerCarriesOnlyTheTypesAndOddShapesDoNotSinkIt() {
        val r = reply("""{"success": true, "types": [{"key": "x", "tr": "X", "pos": "3", "w": "1.5", "on": null, "measures": "1.5 × 2 × 1.3 m"}]}""")
        assertNull(r.canWrite)
        assertNull(r.classes)
        val t = r.types!!.single()
        assertEquals(3, t.pos)
        assertEquals(1.5, t.w!!, 1e-9)
        assertTrue("absent / null on reads open", t.open)
        assertEquals("X", t.name)
        assertEquals("1.5 × 2 × 1.3 m", t.sizes("door"))
    }

    @Test
    fun aSaveSendsTheMeasuresAsTypedAndAKeyOnlyForACorrection() {
        val new = ConsoleVehicleType.body(null, " 20 m³ panelvan ", "", "panelvan", 11, "1,85", "4,50", "2,20", "", "")
        assertNull("no key = a new type", new["key"])
        assertEquals(JsonPrimitive("20 m³ panelvan"), new["tr"])
        assertEquals(JsonPrimitive("1,85"), new["w"])
        assertEquals(JsonPrimitive(""), new["dw"])
        assertEquals(JsonPrimitive(""), new["en"])
        assertEquals(11, (new["pos"] as JsonPrimitive).int)
        val old = ConsoleVehicleType.body("doblo", "Doblo", "Doblo", "panelvan", 2, "1.40", "1.60", "1.20", "1.20", "1.15")
        assertEquals(JsonPrimitive("doblo"), old["key"])
        val open = ConsoleVehicleType.openBody("doblo", on = false)
        assertEquals(setOf("key", "on"), open.keys)
        assertEquals(JsonPrimitive(false), open["on"])
    }

    @Test
    fun thePlaceStepperAndTheSeededMeasures() {
        assertEquals(4, ConsoleVehicleType.places(3, isNew = true))
        assertEquals(3, ConsoleVehicleType.places(3, isNew = false))
        assertEquals(1, ConsoleVehicleType.places(0, isNew = false))
        assertEquals(4, ConsoleVehicleType.initialPos(null, 3))
        assertEquals(2, ConsoleVehicleType.initialPos(ConsoleVehicleType(key = "a", pos = 2), 3))
        assertEquals(3, ConsoleVehicleType.initialPos(ConsoleVehicleType(key = "a", pos = 9), 3))
        assertEquals("1.40", ConsoleVehicleType.seed(1.4))
        assertEquals("", ConsoleVehicleType.seed(null))
    }
}
