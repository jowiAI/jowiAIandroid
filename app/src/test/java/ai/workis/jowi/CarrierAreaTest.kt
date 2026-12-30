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
            """{"success":true,"calendar":{"today":"2026-12-30","capacity":null,"load":{"2027-01-01":4},
               "events":[{"number":"WSH-3","at":"2027-01-01T18:00:00+03:00","pickup":{"district":"Şişli"},"dropoff":{"district":"Adalar"}},
                         {"number":"WSH-2","at":"2027-01-01T18:00:00+03:00","pickup":{"district":"Çatalca"},"dropoff":{"district":"Fatih"}},
                         {"number":"WSH-1","at":"2027-01-01T18:00:00+03:00","pickup":{"district":"Çatalca"},"dropoff":{"district":"Beşiktaş"}},
                         {"number":"WSH-8","at":"2027-01-01T18:00:00+03:00","deliveredAt":"2026-12-29T10:00:00+03:00"},
                         {"number":"WSH-9","at":"2027-01-02T18:00:00+03:00","deliveredAt":"2026-12-30T09:00:00+03:00"},
                         {"number":"WSH-7","at":"2027-01-02T18:00:00+03:00","deliveredAt":"2026-12-30T16:00:00+03:00"}]}}""",
        ).calendar!!
        assertNull(c.capacity)
        val day = { at: String? -> at?.take(10) }
        // planned: only the undelivered, on the promised day, by route; the figure is the jobs shown, not the server's load
        val planned = CargoCalDays.planned(c, day)
        assertEquals(listOf("2027-01-01"), planned.map { it.day })
        assertEquals(3, planned[0].load)
        assertEquals(listOf("WSH-1", "WSH-2", "WSH-3"), planned[0].events.map { it.number })
        // delivered: by the day of delivery, newest day and newest job first
        val done = CargoCalDays.delivered(c, day) { it.orEmpty().substring(11, 13).toLong() }
        assertEquals(listOf("2026-12-30", "2026-12-29"), done.map { it.day })
        assertEquals(listOf("WSH-7", "WSH-9"), done[0].events.map { it.number })
    }
}
