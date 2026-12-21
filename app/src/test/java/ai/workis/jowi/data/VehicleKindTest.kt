package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ledgers 193 / 194 (iOS cfc0647, 78e46f6): the vehicle's type is the server's list; each type names its door. */
class VehicleKindTest {
    private val fallback = VehicleKind.FALLBACK.map { VehicleKind(it, it) }
    private fun reply(json: String) = WorkisJson.decodeFromString<CargoVehiclesReply>(json)

    @Test
    fun theListIsTheServersInItsOrderWithAndWithoutDoor() {
        val r = reply("""{"vehicles":[],"kinds":[{"key":"doblo","label":"Doblo","measures":"1.40 × 1.60 × 1.20 m","door":"1.20 × 1.15 m"},{"key":"motokurye","label":"Motokurye","measures":"","door":""},{"key":"maxi","label":"Maxi","measures":"1.5 × 2 × 1.3 m"}]}""")
        val o = VehicleKind.options(r.kinds, fallback, null, null)
        assertEquals(listOf("doblo", "motokurye", "maxi"), o.map { it.key })
        assertEquals("1.20 × 1.15 m", o[0].door)
        assertEquals("", o[1].door)
        assertNull(o[2].door)
        assertNull(VehicleKind.initial(r.kinds, null)) // a new vehicle starts with no type
    }

    @Test
    fun aRecordKeepsATypeThatIsNoLongerOnTheList() {
        val kinds = listOf(VehicleKind("doblo", "Doblo"))
        val o = VehicleKind.options(kinds, fallback, "panelvan", "Panelvan")
        assertEquals(listOf("panelvan", "doblo"), o.map { it.key })
        assertEquals("Panelvan", o[0].label)
        assertEquals("panelvan", VehicleKind.initial(kinds, "panelvan"))
        assertEquals(1, VehicleKind.options(kinds, fallback, "doblo", "x").size)
    }

    @Test
    fun withoutKindsTheFourWordsStandAndTheOldDefault() {
        val r = reply("""{"vehicles":[]}""")
        assertEquals(VehicleKind.FALLBACK, VehicleKind.options(r.kinds, fallback, null, null).map { it.key })
        assertEquals("panelvan", VehicleKind.initial(r.kinds, null))
    }
}
