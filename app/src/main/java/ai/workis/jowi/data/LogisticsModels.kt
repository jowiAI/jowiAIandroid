package ai.workis.jowi.data

import kotlinx.serialization.Serializable

/**
 * "The missing doors, all at once" (API_CONTRACT · Django docs/WORKIS_PARTNER_API.md,
 * 2026-09-30): the menu badges, Cari (`ledger/`), Takvim (`calendar/`) and the
 * carrier seat (`cargo/`). Every door sits on the service the web page calls;
 * the app renders what comes back and never decides a state. Money here is a
 * JSON number (FlexDouble also takes a string); ids through FlexString.
 * §7.1: a carrier payload carries names, streets, phones and the carrier's OWN
 * fee — never the goods' prices.
 */

// --- badges (feed.badges — the web menu poll verbatim) ---

@Serializable
data class PartnerBadges(
    val ordersUnread: Int? = null,
    /** page tag → unread bubbles: panel · quotes · lists · kargo */
    val pages: Map<String, Int>? = null,
    /** invitation id → unread doorbells */
    val invUnread: Map<String, Int>? = null,
    /**
     * Ledger 256: the firm's newest BUSINESS move in the server's sentence — never a Jowi answer; null when nothing
     * was ever written. `GET badges/` only (`badges/seen/` answers without it).
     */
    val lastMove: LastMove? = null,
) {
    @Serializable
    data class LastMove(val at: String? = null, val text: String? = null)


    /** Ledger 223: the page to tell `badges/seen/` about — only while it has something unread, else null (no call). */
    fun unreadPage(page: String?): String? = page?.takeIf { (pages?.get(it) ?: 0) > 0 }

    /**
     * Ledger 261: what the Teklif istekleri door counts, split — the unread yazışma messages of the seller's
     * invitations (`invUnread` over the ids it holds) and what is left of `pages.quotes` (the page's own notices).
     */
    fun quotesSplit(invitationIds: List<String?>): Pair<Int, Int> {
        val msgs = invitationIds.sumOf { id -> id?.let { invUnread?.get(it) } ?: 0 }
        return msgs to maxOf(0, (pages?.get("quotes") ?: 0) - msgs)
    }
}

/** Ledger 256: a carrier's transport requests that wait on IT — still open and not priced yet. */
fun transportOwed(requests: List<TransportRequest>?): List<TransportRequest> =
    requests.orEmpty().filter { it.status == "open" && it.quote == null }

// --- Cari (ledger.serialize_sections) ---

@Serializable
data class LedgerReply(
    val accounts: List<LedgerAccount>? = null,
    /** Ledger 164: what Workis itself invoices this firm — sent only without a firm filter. */
    val workisFees: WorkisFees? = null,
)

/**
 * Workis's own invoices to the firm (ledger 164): subscription and service fee in one list.
 * `blocked` = the sentence a seller reads while an overdue fee invoice stops its NEW quotes;
 * `payInto` = the account Workis is paid into.
 */
@Serializable
data class WorkisFees(
    val invoices: List<WorkisFeeInvoice>? = null,
    val accrued: List<WorkisFeeAccrued>? = null,
    val blocked: String? = null,
    val payInto: String? = null,
)

@Serializable
data class WorkisFeeInvoice(
    @Serializable(with = FlexString::class) val id: String? = null,
    val kind: String? = null, // subscription | fee
    val number: String? = null,
    val period: String? = null,
    val issueDate: String? = null,
    val dueDate: String? = null,
    @Serializable(with = FlexDouble::class) val total: Double? = null,
    val currency: String? = null,
    val status: String? = null, // issued | paid
    val overdue: Boolean? = null,
    val officialNumber: String? = null,
)

@Serializable
data class WorkisFeeAccrued(val currency: String? = null, @Serializable(with = FlexDouble::class) val total: Double? = null)

@Serializable
data class LedgerAccount(
    val role: String? = null, // buyer | seller
    /**
     * The account's side in the server's words (ledger 224: "alıcı olarak" · "satıcı olarak" ·
     * "taşıyıcı olarak") — drawn as sent; `role` stays `seller` for a carrier's fee account, so the
     * label is never derived from it. Absent / empty → the app's own two words.
     */
    val roleLabel: String? = null,
    val counterparty: String? = null,
    @Serializable(with = FlexString::class) val accountId: String? = null,
    val currency: String? = null,
    @Serializable(with = FlexDouble::class) val balance: Double? = null,
    /** NOT a label (ledger 95): no word, badge or icon is drawn from it. */
    val virtual: Boolean? = null,
    /** The buyer may record a payment by hand on this account — what a "paid" door binds to,
     *  never `virtual`. This app has no such door on Cari yet. */
    val buyerRecordsPayment: Boolean? = null,
    val orders: List<LedgerOrderGroup>? = null,
    val openInvoices: List<LedgerOpenInvoice>? = null,
)

/** ONE row per order on screen; `rows` are its movements, record per line. */
@Serializable
data class LedgerOrderGroup(
    @Serializable(with = FlexString::class) val orderId: String? = null,
    val po: String? = null,
    val at: String? = null,
    val last: String? = null,
    val movements: Int? = null,
    @Serializable(with = FlexDouble::class) val invoiced: Double? = null,
    @Serializable(with = FlexDouble::class) val paid: Double? = null,
    @Serializable(with = FlexDouble::class) val balance: Double? = null,
    /** the server's words: "açık" / "vade 12.10.2026" / "kapandı" */
    val state: String? = null,
    val rows: List<LedgerRow>? = null,
)

@Serializable
data class LedgerRow(
    val at: String? = null,
    val type: String? = null,
    val typeLabel: String? = null,
    val note: String? = null,
    @Serializable(with = FlexDouble::class) val amount: Double? = null,
    @Serializable(with = FlexDouble::class) val balance: Double? = null,
    val extra: String? = null,
)

@Serializable
data class LedgerOpenInvoice(
    @Serializable(with = FlexString::class) val id: String? = null,
    val number: String? = null,
    @Serializable(with = FlexDouble::class) val total: Double? = null,
    val currency: String? = null,
    @Serializable(with = FlexString::class) val orderId: String? = null,
    val dueDate: String? = null,
    val overdue: Boolean? = null,
    val disputed: Boolean? = null,
    /** Ledger 164: the account the buyer pays into (buyer only), the issuer's own official number,
     *  and what THIS seat may do — the buttons are drawn from these flags, never derived. */
    val payee: String? = null,
    val officialNumber: String? = null,
    val canCollect: Boolean? = null,
    val canDeclarePaid: Boolean? = null,
    val canBindOfficial: Boolean? = null,
)

// --- Takvim (market.calendar_events) ---

@Serializable
data class CalendarBoard(
    val events: List<CalendarEvent>? = null,
    val orders: List<CalendarOrderOption>? = null,
)

/** The extendedProps are flattened onto the event; only the read-only fields are decoded. */
@Serializable
data class CalendarEvent(
    val title: String? = null,
    /** a bare date ('YYYY-MM-DD') or an ISO datetime */
    val start: String? = null,
    /** "#RRGGBB" — tints a dot, never carries the kind */
    val color: String? = null,
    val kind: String? = null, // delivery | quote | invoice | warranty | reminder
    val number: String? = null,
    val status: String? = null,
    val overdue: Boolean? = null,
)

@Serializable
data class CalendarOrderOption(@Serializable(with = FlexString::class) val id: String? = null, val label: String? = null)

// --- carrier seat (carrier_seat.board) ---

@Serializable
data class CargoBoard(
    val jobs: List<CargoJob>? = null,
    val shipments: List<CargoShipment>? = null,
    /** Ledger 233: shipments not delivered / returned / cancelled + the pool's takeable jobs — the server's count. */
    val openCount: Int? = null,
) {
    /** The Panel's "Kargo N": `openCount` as sent; an older server sends none → the pool's jobs. Never derived from `shipments`. */
    val panelCount: Int? get() = openCount ?: jobs?.size
}

@Serializable
data class CargoJob(
    @Serializable(with = FlexString::class) val orderId: String? = null,
    val serviceLevel: String? = null,
    val serviceLabel: String? = null,
    /** the carrier's OWN fee — the only money on the Kargo screen (§7.1) */
    @Serializable(with = FlexDouble::class) val fee: Double? = null,
    val currency: String? = null,
    val pickupDistrict: String? = null,
    val dropoffDistrict: String? = null,
    val ageMinutes: Int? = null,
    val dueAt: String? = null,
    val pickupAfter: String? = null,
    val dayLoad: Int? = null,
    val dayCapacity: Int? = null,
    val dayFull: Boolean? = null,
    val packages: Int? = null,
    // consolidation (2026-10-03, carrier_seat._job) — absent on an older server
    /** how many of this carrier's shipments driven that day stop in `fitWhere` */
    val fitN: Int? = null,
    val fitWhere: String? = null,
    /** same day + same dropoff district; `bundleCount` jobs share it (1 = alone) */
    val bundle: String? = null,
    val bundleCount: Int? = null,
    /** the fee a fitting ertesi-gün job pays (the carrier's OWN fee); null otherwise */
    @Serializable(with = FlexDouble::class) val feeConsolidated: Double? = null,
)

@Serializable
data class CargoParty(
    val name: String? = null,
    val company: String? = null,
    val street: String? = null,
    val district: String? = null,
    val city: String? = null,
    val phone: String? = null,
)

@Serializable
data class CargoShipment(
    @Serializable(with = FlexString::class) val id: String? = null,
    val number: String? = null,
    val status: String? = null,
    val statusLabel: String? = null,
    val serviceLevel: String? = null,
    /** the carrier's OWN fee — the only money on its screen (ledger 270) */
    @Serializable(with = FlexDouble::class) val fee: Double? = null,
    val currency: String? = null,
    /** the price-free dispatch list of an accepted job; null once cancelled or on an older server (ledger 270) */
    val dispatchPdfUrl: String? = null,
    val packages: Int? = null,
    val packageNote: String? = null,
    val promisedAt: String? = null,
    val pickedUpAt: String? = null,
    val trackingNo: String? = null,
    val pickup: CargoParty? = null,
    val dropoff: CargoParty? = null,
    @Serializable(with = FlexString::class) val orderId: String? = null,
    val canDeliver: Boolean? = null,
    val canDrop: Boolean? = null,
    /** the ONLY source of status buttons — the app keeps no table of hops */
    val nextStatuses: List<String>? = null,
    val labelUrl: String? = null,
    /** the order's PO number (2026-10-01) */
    val poNumber: String? = null,
    /** one next step (2026-10-01): scan · out · deliver · retry · null when done */
    val primaryAction: String? = null,
    /** behind "Daha fazla": deliver_now · photo · failed · return · drop · label; null = an older server (`received` is gone — ledger 89) */
    val moreActions: List<String>? = null,
    /** the pickup hop is still ahead and needs the label's code (ledger 89) */
    val pickupNeedsCode: Boolean? = null,
)

/**
 * The carrier board's three piles (ledger 270): what is in the carrier's hands · what it may take · what is over.
 * All from `GET cargo/` — the piles and the groups are the app's sorting of the rows the server sent.
 */
object CargoPiles {
    const val MINE = 0
    const val OPEN = 1
    const val DONE = 2
    private val closed = setOf("teslim", "iade", "iptal")
    /** The groups of "Sizde", most urgent first; a state this build does not know goes last. */
    private val urgency = listOf("teslim_edilemedi", "dagitimda", "kuryede", "hazirlaniyor")

    fun isClosed(sh: CargoShipment): Boolean = sh.status.orEmpty() in closed
    fun active(ships: List<CargoShipment>?): List<CargoShipment> = ships.orEmpty().filterNot(::isClosed)
    fun finished(ships: List<CargoShipment>?): List<CargoShipment> = ships.orEmpty().filter(::isClosed)

    /** Not chosen yet: "Sizde", or "Açık işler" when nothing is in hand and something is open. */
    fun opensOn(active: Int, open: Int): Int = if (active == 0 && open > 0) OPEN else MINE

    data class Group(val status: String, val label: String, val rows: List<CargoShipment>)

    /** "Sizde" by where each parcel stands — the heading is the server's `statusLabel` (the code when absent). */
    fun groups(active: List<CargoShipment>): List<Group> =
        active.groupBy { it.status.orEmpty() }
            .map { (st, rows) -> Group(st, rows.first().statusLabel?.takeIf { it.isNotEmpty() } ?: st, rows) }
            .sortedBy { g -> urgency.indexOf(g.status).let { if (it < 0) urgency.size else it } }

    /** The four stations of a parcel's road; a failed delivery stands at "Dağıtımda", a delivered one is past the last. */
    fun station(status: String?): Int? = when (status) {
        "hazirlaniyor" -> 0
        "kuryede" -> 1
        "dagitimda", "teslim_edilemedi" -> 2
        "teslim" -> 4
        else -> null
    }

    /** Where the courier is headed next: the seller's door until the parcel is picked up. */
    fun heading(sh: CargoShipment): CargoParty? = if (sh.status == "hazirlaniyor") sh.pickup else sh.dropoff

    /** The address as written, for the maps app; empty = no directions door. */
    fun address(p: CargoParty?): String =
        listOfNotNull(p?.street, p?.district, p?.city).filter { it.isNotEmpty() }.joinToString(", ")
}

/**
 * The delivery code as a QR (ledger 271): the QR holds the six digits and NOTHING else on both platforms, so a
 * scan posts the same `otp` a typed code does.
 */
object DeliveryCode {
    /** What the camera read → the code, or null for anything that is not exactly six digits (a parcel label, a link). */
    fun fromScan(value: String?): String? =
        value?.trim()?.takeIf { v -> v.length == 6 && v.all { it in '0'..'9' } }

    /** "000 000" for reading aloud; another length as it came. */
    fun spaced(code: String): String = if (code.length == 6) code.take(3) + " " + code.drop(3) else code
}

@Serializable
data class CargoScanReply(val shipment: CargoShipment? = null)

/** accept · status · drop · deliver — the reply's `message` is the note; a refusal's `error` the server's sentence. */
@Serializable
data class CargoActionResult(
    val success: Boolean? = null,
    val error: String? = null,
    val message: String? = null,
    val shipment: CargoShipment? = null,
)

@Serializable
/** `status: "kuryede"` (the pickup) is refused without `code` — the label's code as the courier read or typed it; `via` = camera | typed (ledger 89). */
data class CargoStatusBody(val status: String, val note: String? = null, val code: String? = null, val via: String? = null)

@Serializable
data class CargoDropBody(val reason: String? = null)

@Serializable
data class CargoDeliverBody(val otp: String)

// --- vehicles + runs (2026-10-03, slice 5 — carrier_seat._vehicle / _run). Plain fleet data, no money. ---

@Serializable
data class CargoVehicle(
    @Serializable(with = FlexString::class) val id: String? = null,
    val plate: String? = null,
    val kind: String? = null, // motosiklet | panelvan | kamyonet | kamyon
    val kindLabel: String? = null,
    val capacityKg: Int? = null,
    @Serializable(with = FlexDouble::class) val capacityM3: Double? = null,
    val koliCapacity: Int? = null,
    /** The drivers written on this vehicle — account ids of `cargo/drivers/` rows, read as strings whatever the JSON holds. */
    val driverUserIds: List<@Serializable(with = FlexString::class) String>? = null,
    /** Ledger 187: `own` | `contracted`; `ownerName` = the name on a contracted vehicle's registration (declared, no paper). */
    val ownership: String? = null,
    val ownerName: String? = null,
    val isActive: Boolean? = null,
)

@Serializable
data class CargoVehiclesReply(
    val vehicles: List<CargoVehicle>? = null,
    /** Ledger 193: the server's one table of vehicle types, in its order; absent on an older server. */
    val kinds: List<VehicleKind>? = null,
)

/**
 * One vehicle type of `cargo/vehicles/` › `kinds` (ledgers 193 / 194). `measures` (load space) and `door`
 * (door opening) are the server's ready sentences — printed as sent, "" or absent = none.
 */
@Serializable
data class VehicleKind(
    val key: String? = null,
    val label: String? = null,
    val measures: String? = null,
    val door: String? = null,
) {
    companion object {
        /** The four old words — the list only for a reply without `kinds`; labels are the app's. */
        val FALLBACK = listOf("motosiklet", "panelvan", "kamyonet", "kamyon")

        /**
         * The picker's rows: the server's `kinds` (rows with a key, its order), else [fallback]. A record
         * whose `kind` is not among them (a closed type, the general `panelvan`) gets a row of its own
         * FIRST with its own `kindLabel` — opening and saving a record never changes its type.
         */
        fun options(kinds: List<VehicleKind>?, fallback: List<VehicleKind>, recordKind: String?, recordLabel: String?): List<VehicleKind> {
            val sent = kinds.orEmpty().filter { !it.key.isNullOrEmpty() }
            val base = sent.ifEmpty { fallback }
            val own = recordKind?.takeIf { it.isNotEmpty() } ?: return base
            if (base.any { it.key == own }) return base
            return listOf(VehicleKind(own, recordLabel?.takeIf { it.isNotBlank() } ?: own)) + base
        }

        /** A new vehicle starts with no type on the server's list; the fallback list keeps the old default. */
        fun initial(kinds: List<VehicleKind>?, recordKind: String?): String? =
            recordKind?.takeIf { it.isNotEmpty() }
                ?: if (kinds.orEmpty().any { !it.key.isNullOrEmpty() }) null else "panelvan"
    }
}

// the vehicle's body (add or correct) is built by `DriverBodies.vehicle` (ledger 187)

/** One vehicle's run for one day. */
@Serializable
data class CargoRun(
    @Serializable(with = FlexString::class) val id: String? = null,
    val runDate: String? = null,
    val day: String? = null, // today | tomorrow
    @Serializable(with = FlexString::class) val vehicleId: String? = null,
    val plate: String? = null,
    val status: String? = null, // planned | active | done
    val driverUserId: Int? = null,
    val mine: Boolean? = null,
    val note: String? = null,
    val doneCount: Int? = null,
    val stops: List<CargoStop>? = null,
)

@Serializable
data class CargoStop(
    val seq: Int? = null,
    val kind: String? = null, // pickup | dropoff
    @Serializable(with = FlexString::class) val shipmentId: String? = null,
    val number: String? = null,
    val place: String? = null,
    val district: String? = null,
    val street: String? = null,
    val serviceLevel: String? = null,
    /** "HH:MM" or "" */
    val deadline: String? = null,
    /** Ledger 106: "14:00" | "14:00 (Türkiye saati)" — the PLACE's clock, never converted. */
    val deadlineWords: String? = null,
    val late: Boolean? = null,
    val packages: Int? = null,
    /** ISO when ticked, null otherwise */
    val doneAt: String? = null,
    /** Ledger 187: turns in the carrier's inner correspondence — sent on the driver's own screen only. */
    val talk: Int? = null,
)

@Serializable
data class CargoRunsReply(val runs: List<CargoRun>? = null)

/** `vehicleId` = a vehicle's id or "all"; `day` = today | tomorrow. */
@Serializable
data class CargoPlanBody(val vehicleId: String, val day: String)

/** Re-planning replaces that day's runs; `leftOut` names the shipments that did not fit. */
@Serializable
data class CargoPlanReply(
    val runs: List<CargoRun>? = null,
    val leftOut: List<@Serializable(with = FlexString::class) String>? = null,
)

@Serializable
/** `kind: "pickup"` is refused without `code` (ledger 89) — never the shipment's own number filled in by the app. */
data class CargoStopBody(val shipmentId: String, val kind: String, val code: String? = null, val via: String? = null)

@Serializable
data class CargoStopReply(val runStatus: String? = null, val shipmentStatus: String? = null)
