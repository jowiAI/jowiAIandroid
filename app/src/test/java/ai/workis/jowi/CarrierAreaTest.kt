package ai.workis.jowi

import ai.workis.jowi.data.CargoArea
import ai.workis.jowi.data.CargoCalDays
import ai.workis.jowi.data.CargoCalendarAnswer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ledger 280: the service area's set and the calendar's days — pure rules, the server's shapes. */
class CarrierAreaTest {
    private val json = Json { ignoreUnknownKeys = true }

    private val area = CargoArea(
        serviceArea = "Avrupa", districts = listOf("Çatalca", "Çankaya"), cities = listOf("İstanbul"),
        choices = mapOf("İstanbul" to listOf("Adalar", "Arnavutköy", "Çatalca"), "Ankara" to listOf("Çankaya", "Mamak"), "İzmir" to listOf("Bornova")),
    )

    @Test fun aProvinceWithAPickedDistrictIsDrawnThoughNotListed() {
        assertEquals(listOf("İstanbul", "Ankara"), area.shownCities())
    }

    @Test fun theDistrictsGoInTheServersOrderProvinceByProvince() {
        val picked = setOf("Çatalca", "Adalar", "Mamak", "Bornova")
        assertEquals(listOf("Adalar", "Çatalca", "Mamak"), area.ordered(listOf("İstanbul", "Ankara"), picked))
    }

    @Test fun theCalendarsDaysCarryTheServersLoadAndANullCapacity() {
        val c = json.decodeFromString<CargoCalendarAnswer>(
            """{"success":true,"calendar":{"today":"2026-12-30","capacity":null,"load":{"2026-12-31":2,"2026-12-29":0},
               "events":[{"shipmentId":"a","number":"WSH-1","at":"2027-01-01T15:00:00+00:00","fee":350.0,"currency":"TRY"},
                         {"shipmentId":"b","number":"WSH-2","at":"2027-01-01T09:00:00+00:00"}]}}""",
        ).calendar!!
        assertNull(c.capacity)
        val days = CargoCalDays.of(c) { it.at?.take(10) }
        assertEquals(listOf("2026-12-31", "2027-01-01"), days.map { it.day })
        assertEquals(listOf(2, 2), days.map { it.load })
        assertEquals(listOf("WSH-2", "WSH-1"), days[1].events.map { it.number })
    }
}
