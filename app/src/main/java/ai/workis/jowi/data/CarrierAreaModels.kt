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

/** One day of a calendar pile: "2026-12-31", the jobs SHOWN on it, the events standing on it. */
data class CargoCalDay(val day: String, val load: Int, val events: List<CargoCalEvent>)

/**
 * The calendar's two piles (ledger 288). The split is `deliveredAt`, never the status word. A day's figure is
 * the jobs shown on it — not the server's `load`, which also counts delivered jobs.
 */
object CargoCalDays {
    private val tr = java.text.Collator.getInstance(java.util.Locale.forLanguageTag("tr"))

    /** Ledger 287: within a day by pickup district, delivery district, then shipment number (Turkish order). */
    private val byRoute = Comparator<CargoCalEvent> { a, b ->
        tr.compare(a.pickup?.district.orEmpty(), b.pickup?.district.orEmpty()).takeIf { it != 0 }
            ?: tr.compare(a.dropoff?.district.orEmpty(), b.dropoff?.district.orEmpty()).takeIf { it != 0 }
            ?: tr.compare(a.number.orEmpty(), b.number.orEmpty())
    }

    fun isDelivered(e: CargoCalEvent) = !e.deliveredAt.isNullOrEmpty()

    /** "Planlanan": the events without `deliveredAt` on their PROMISED day (`dayOf(at)`), oldest day first. */
    fun planned(c: CargoCalendar, dayOf: (String?) -> String?): List<CargoCalDay> =
        c.events.orEmpty().filter { !isDelivered(it) }
            .mapNotNull { e -> dayOf(e.at)?.let { it to e } }
            .groupBy({ it.first }, { it.second }).toSortedMap()
            .map { (day, es) -> CargoCalDay(day, es.size, es.sortedWith(byRoute)) }

    /**
     * "Teslim edilen": the events with `deliveredAt` on the DAY OF DELIVERY (`dayOf(deliveredAt)`, the reader's
     * clock), newest day first, newest job first (`momentOf`, the delivery's instant).
     */
    fun delivered(c: CargoCalendar, dayOf: (String?) -> String?, momentOf: (String?) -> Long): List<CargoCalDay> =
        c.events.orEmpty().filter(::isDelivered)
            .mapNotNull { e -> dayOf(e.deliveredAt)?.let { it to e } }
            .groupBy({ it.first }, { it.second }).toSortedMap(reverseOrder())
            .map { (day, es) -> CargoCalDay(day, es.size, es.sortedByDescending { momentOf(it.deliveredAt) }) }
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
