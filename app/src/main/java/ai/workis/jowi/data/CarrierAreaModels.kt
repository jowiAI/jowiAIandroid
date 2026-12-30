package ai.workis.jowi.data

import kotlinx.serialization.Serializable

/**
 * The carrier's "Bölge ve filo" page beyond the fleet (ledger 280; Django
 * `docs/ios_notes/2026-12-30_kargocu_bolge_ve_filo.md`, rule `carrier_seat.py`): the service area (read and
 * write), the Workis tariff (read), the calendar, the ratings and the objection. The app keeps no list of
 * districts, works out no capacity and decides no objection window — it prints what came.
 */
@Serializable
data class CargoArea(
    val serviceArea: String? = null,
    val districts: List<String>? = null,
    val cities: List<String>? = null,
    /** The pick list — province → its districts (the server's one table). */
    val choices: Map<String, List<String>>? = null,
) {
    /**
     * The provinces drawn: the server's `cities`, then every province that holds a picked district although it
     * is not on that list — its section must still be drawn.
     */
    fun shownCities(): List<String> {
        val picked = districts.orEmpty().toSet()
        val out = cities.orEmpty().toMutableList()
        choices.orEmpty().forEach { (city, ds) -> if (city !in out && ds.any { it in picked }) out += city }
        return out
    }

    /** The districts sent: in the order the server lists them, province by province — the whole set. */
    fun ordered(cities: List<String>, picked: Set<String>): List<String> =
        cities.flatMap { c -> choices?.get(c).orEmpty().filter { it in picked } }
}

@Serializable
data class CargoAreaAnswer(val success: Boolean? = null, val area: CargoArea? = null, val message: String? = null, val error: String? = null)

@Serializable
data class CargoTariff(val currency: String? = null, val levels: List<CargoTariffLevel>? = null)

@Serializable
data class CargoTariffLevel(val level: String? = null, val label: String? = null, val fee: Double? = null)

@Serializable
data class CargoTariffAnswer(val success: Boolean? = null, val tariff: CargoTariff? = null)

@Serializable
data class CargoCalendar(
    val from: String? = null,
    val to: String? = null,
    val today: String? = null,
    /** null = no vehicle on record (a 0 would read "full" and is never sent). */
    val capacity: Int? = null,
    val load: Map<String, Int>? = null,
    val events: List<CargoCalEvent>? = null,
)

@Serializable
data class CargoCalEvent(
    val shipmentId: String? = null,
    val orderId: String? = null,
    val number: String? = null,
    /** The PROMISED delivery day (kept at 18:00 — its hour carries nothing). */
    val at: String? = null,
    /** Ledger 284: the real delivery time, null until delivered. */
    val deliveredAt: String? = null,
    val status: String? = null,
    val statusLabel: String? = null,
    val pickup: CargoCalPlace? = null,
    val dropoff: CargoCalPlace? = null,
    val fee: Double? = null,
    val currency: String? = null,
)

@Serializable
data class CargoCalPlace(val name: String? = null, val district: String? = null, val city: String? = null)

@Serializable
data class CargoCalendarAnswer(val success: Boolean? = null, val calendar: CargoCalendar? = null)

/** One day of the calendar: "2026-12-31", the shipments promised for it, the events standing on it. */
data class CargoCalDay(val day: String, val load: Int, val events: List<CargoCalEvent>)

object CargoCalDays {
    /**
     * The days that have load or events, oldest first. An event stands on the day `dayOf` gives it (the promised
     * moment on the reader's clock); a day's load is the server's count, else the events on it.
     */
    fun of(c: CargoCalendar, dayOf: (CargoCalEvent) -> String?): List<CargoCalDay> {
        val byDay = LinkedHashMap<String, MutableList<CargoCalEvent>>()
        c.events.orEmpty().forEach { e -> dayOf(e)?.let { byDay.getOrPut(it) { mutableListOf() } += e } }
        val keys = byDay.keys + c.load.orEmpty().filterValues { it > 0 }.keys
        return keys.sorted().map { k ->
            CargoCalDay(k, c.load?.get(k) ?: byDay[k]?.size ?: 0, byDay[k].orEmpty().sortedBy { it.at.orEmpty() })
        }
    }
}

@Serializable
data class CargoReviews(
    val count: Int? = null,
    val average: Double? = null,
    val recent: List<CargoReview>? = null,
    val dropsRecent: Int? = null,
    val dropWindowDays: Int? = null,
    val objectionDays: Int? = null,
)

@Serializable
data class CargoReview(
    val id: String? = null,
    val rating: Int? = null,
    val comment: String? = null,
    /** active · objected · removed */
    val status: String? = null,
    val shipmentNumber: String? = null,
    val at: String? = null,
    val canObject: Boolean? = null,
    val by: String? = null,
)

/** `GET cargo/reviews/` and the objection's answer `{status, reviews}`. */
@Serializable
data class CargoReviewsAnswer(
    val success: Boolean? = null, val reviews: CargoReviews? = null, val status: String? = null,
    val message: String? = null, val error: String? = null,
)
