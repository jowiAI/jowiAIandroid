package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ledgers 270 / 271: the carrier board's piles and groups, and what a scanned QR must be to count as a delivery code. */
class CargoPilesTest {
    private fun sh(id: String, status: String, label: String? = null) = CargoShipment(id = id, status = status, statusLabel = label)

    @Test
    fun closedParcelsLeaveTheHandPile() {
        val all = listOf(sh("1", "kuryede"), sh("2", "teslim"), sh("3", "iade"), sh("4", "iptal"), sh("5", "hazirlaniyor"))
        assertEquals(listOf("1", "5"), CargoPiles.active(all).map { it.id })
        assertEquals(listOf("2", "3", "4"), CargoPiles.finished(all).map { it.id })
    }

    @Test
    fun thePileWithWorkOpens() {
        assertEquals(CargoPiles.MINE, CargoPiles.opensOn(active = 2, open = 3))
        assertEquals(CargoPiles.OPEN, CargoPiles.opensOn(active = 0, open = 1))
        assertEquals(CargoPiles.MINE, CargoPiles.opensOn(active = 0, open = 0))
    }

    @Test
    fun groupsStandMostUrgentFirstUnderTheServersWord() {
        val g = CargoPiles.groups(
            listOf(sh("1", "hazirlaniyor", "hazırlanıyor"), sh("2", "yeni_durum"), sh("3", "teslim_edilemedi", "teslim edilemedi"),
                sh("4", "kuryede", "kuryede"), sh("5", "hazirlaniyor", "hazırlanıyor"), sh("6", "dagitimda", "dağıtımda")),
        )
        assertEquals(listOf("teslim_edilemedi", "dagitimda", "kuryede", "hazirlaniyor", "yeni_durum"), g.map { it.status })
        assertEquals(listOf("1", "5"), g[3].rows.map { it.id })
        assertEquals("hazırlanıyor", g[3].label)
        // no word sent: the code stands
        assertEquals("yeni_durum", g[4].label)
    }

    @Test
    fun aFailedDeliveryStandsAtTheThirdStation() {
        assertEquals(0, CargoPiles.station("hazirlaniyor"))
        assertEquals(2, CargoPiles.station("dagitimda"))
        assertEquals(2, CargoPiles.station("teslim_edilemedi"))
        assertEquals(4, CargoPiles.station("teslim"))
        assertNull(CargoPiles.station("iade"))
    }

    @Test
    fun theRoadLeadsToThePickupUntilTheParcelIsTaken() {
        val p = CargoParty(street = "Atatürk Cad. 5", district = "Kadıköy", city = "İstanbul")
        val d = CargoParty(street = "", district = "Beşiktaş", city = "İstanbul")
        assertEquals("Atatürk Cad. 5, Kadıköy, İstanbul", CargoPiles.address(CargoPiles.heading(CargoShipment(status = "hazirlaniyor", pickup = p, dropoff = d))))
        assertEquals("Beşiktaş, İstanbul", CargoPiles.address(CargoPiles.heading(CargoShipment(status = "kuryede", pickup = p, dropoff = d))))
        assertEquals("", CargoPiles.address(null))
    }

    @Test
    fun onlySixBareDigitsAreADeliveryCode() {
        assertEquals("048213", DeliveryCode.fromScan(" 048213\n"))
        assertNull(DeliveryCode.fromScan("WSH-202612-5534"))
        assertNull(DeliveryCode.fromScan("https://workis.ai/048213"))
        assertNull(DeliveryCode.fromScan("12345"))
        assertNull(DeliveryCode.fromScan("048 213"))
        assertNull(DeliveryCode.fromScan("٠٤٨٢١٣"))
        assertNull(DeliveryCode.fromScan(null))
        assertEquals("048 213", DeliveryCode.spaced("048213"))
        assertEquals("1234", DeliveryCode.spaced("1234"))
    }

    @Test
    fun theShipmentRowCarriesItsFeeAndDispatchList() {
        val s = WorkisJson.decodeFromString<CargoShipment>(
            """{"id":"7","status":"kuryede","fee":42.5,"currency":"USD","dispatchPdfUrl":"/api/v1/workis/shipments/7/dispatch-list/"}""",
        )
        assertEquals(42.5, s.fee!!, 0.0)
        assertEquals("USD", s.currency)
        assertEquals("/api/v1/workis/shipments/7/dispatch-list/", s.dispatchPdfUrl)
        assertNull(WorkisJson.decodeFromString<CargoShipment>("""{"id":"8","dispatchPdfUrl":null}""").dispatchPdfUrl)
    }
}
