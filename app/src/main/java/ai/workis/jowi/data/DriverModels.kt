package ai.workis.jowi.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * Ledger 187 — the carrier's DRIVERS (Django note 2026-12-19_surucu_koltugu.md; rules in
 * workis/services/carrier_seat.py + team_seat.py + crew_talk.py):
 *
 *  · the DRIVER SEAT — `auth/workspaces/` › `workis.scope == "driver"` (`WorkspacesStore.isDriver`).
 *    Every door but its route's answers 403 `driver_seat`, reads included; its one screen is
 *    `cargo/driver/` (who it is, the available ⇄ busy switch, its stops in order).
 *  · the carrier's own list — `cargo/drivers/` (add = an invitation to a driver seat, `self` =
 *    the admin drives too, retire = switched off, never deleted).
 *  · the carrier's INNER correspondence about one shipment — `cargo/shipments/{id}/crew/`: the
 *    firm's seats and that job's driver; never shown to the buyer or the seller; no delete, no edit.
 *
 * Nothing is collected about a driver beyond name, phone and the invitation's address.
 */

/** `carrier_seat._driver`. `state` is the server's word: invited · busy · available. Lists print `phoneMasked`. */
@Serializable
data class CargoDriver(
    @Serializable(with = FlexString::class) val id: String? = null,
    val name: String? = null,
    val phone: String? = null,
    val phoneMasked: String? = null,
    val email: String? = null,
    /** The account — matched against a vehicle's `driverUserIds` (read as strings there). */
    @Serializable(with = FlexString::class) val userId: String? = null,
    /** The person accepted with its own account — only then may it be given work. */
    val ready: Boolean? = null,
    val available: Boolean? = null,
    val state: String? = null,
    /** This row is the signed-in account's own. */
    val me: Boolean? = null,
    /**
     * Ledger 188 — what the admin needs to hand the invitation over ITSELF (`carrier_seat._invite_json`);
     * null once the driver accepted, and for every seat that does not manage the list. A malformed one reads null.
     */
    @Serializable(with = DriverInviteTolerant::class) val invite: DriverInvite? = null,
    /** Nobody accepted and the invitation is no longer alive: "invite again" (admin seat only). */
    @Serializable(with = FlexBool::class) val inviteGone: Boolean? = null,
) {
    /** May be written on a vehicle NOW — the server drops anybody else silently. */
    val assignable: Boolean get() = ready == true && available == true && !userId.isNullOrEmpty()
}

/**
 * `carrier_seat._invite_json`. Workis writes to nobody: the carrier's own WhatsApp (`waUrl`, "" when the
 * number could not be read) or the system share sheet (`text`) sends it.
 */
@Serializable
data class DriverInvite(
    val url: String? = null,
    val text: String? = null,
    val waUrl: String? = null,
    /** No address was written: whoever opens the link accepts with its own address. */
    @Serializable(with = FlexBool::class) val open: Boolean? = null,
    val expiresAt: String? = null,
)

/**
 * `GET cargo/driver/` — `runs` has the shape of `cargo/runs/`, its own only; each stop also carries `talk`.
 * Ledger 188: `asks` = what the firm asks THIS driver a price for (a bad row drops alone, Rotam stands);
 * `currencies` / `vehicles` = the answer form's options (Django 2026-12-20 "Ek") — absent = the form sends neither.
 * The same shape comes back from `POST cargo/driver/quotes/{id}/`.
 */
@Serializable
data class DriverHome(
    val driver: CargoDriver? = null,
    val carrier: String? = null,
    val runs: List<CargoRun>? = null,
    @Serializable(with = DriverAsksTolerant::class) val asks: List<DriverAsk>? = null,
    @Serializable(with = StringsTolerant::class) val currencies: List<String>? = null,
    @Serializable(with = TransportVehiclesTolerant::class) val vehicles: List<TransportVehicle>? = null,
)

/** `POST cargo/driver/ {available}` → the driver as the server now holds it. */
@Serializable
data class DriverReply(val success: Boolean? = null, val error: String? = null, val driver: CargoDriver? = null)

@Serializable
data class DriverAvailableBody(val available: Boolean)

/** `GET cargo/drivers/` — `consent` is the server's sentence; `canManage` = the admin seat. */
@Serializable
data class CargoDriversBoard(
    val drivers: List<CargoDriver>? = null,
    val consent: String? = null,
    val canManage: Boolean? = null,
)

/** `cargo/shipments/{id}/crew/` — one room per shipment; `note` is printed at its head as sent. */
@Serializable
data class CrewTalk(
    @Serializable(with = FlexString::class) val shipmentId: String? = null,
    val number: String? = null,
    val note: String? = null,
    val messages: List<CrewTurn>? = null,
)

@Serializable
data class CrewTurn(
    @Serializable(with = FlexString::class) val id: String? = null,
    val text: String? = null,
    val at: String? = null,
    val authorName: String? = null,
    /** The driver wrote this turn (else a seat of the firm). */
    val driver: Boolean? = null,
    val mine: Boolean? = null,
)

@Serializable
data class CrewPostBody(val text: String)

object DriverBodies {
    /**
     * A NEW driver: name + phone; `email` only when written (ledger 188 — optional: without it no mail goes out and
     * the carrier hands the link over itself). `id` = a correction of name / phone.
     */
    fun driver(id: String?, name: String, phone: String, email: String?): JsonObject = buildJsonObject {
        put("name", JsonPrimitive(name)); put("phone", JsonPrimitive(phone))
        if (!id.isNullOrEmpty()) put("id", JsonPrimitive(id))
        else if (!email.isNullOrEmpty()) put("email", JsonPrimitive(email))
    }

    /** Ledger 188: a NEW invitation for a row whose own ran out (`inviteGone`) — the old link dies; the stored address stays. */
    fun reinvite(id: String, name: String, phone: String): JsonObject = buildJsonObject {
        put("id", JsonPrimitive(id)); put("invite", JsonPrimitive(true))
        put("name", JsonPrimitive(name)); put("phone", JsonPrimitive(phone))
    }

    /**
     * Ledger 188 — the driver's price: `price` always (the wire's text, judged by the server), `currency` /
     * `vehicle` (a KEY) only when the form holds them, `note` only when typed.
     */
    fun askAnswer(price: String, currency: String?, vehicle: String?, note: String): JsonObject = buildJsonObject {
        put("price", JsonPrimitive(WorkisMoney.wire(price)))
        if (!currency.isNullOrEmpty()) put("currency", JsonPrimitive(currency))
        if (!vehicle.isNullOrEmpty()) put("vehicle", JsonPrimitive(vehicle))
        note.trim().takeIf { it.isNotEmpty() }?.let { put("note", JsonPrimitive(it)) }
    }

    /** "Almıyorum". */
    fun askDecline(): JsonObject = buildJsonObject { put("decline", JsonPrimitive(true)) }

    /** The admin's own account becomes a driver — no invitation. */
    fun self(phone: String): JsonObject = buildJsonObject { put("self", JsonPrimitive(true)); put("phone", JsonPrimitive(phone)) }

    /**
     * `ownership` / `ownerName` only when the form holds them (a body without them keeps what is
     * stored); `ownerName` only for a contracted one. `driverUserIds` is always the whole list —
     * numbers when they read as numbers (the server takes `int()` of each).
     */
    fun vehicle(
        id: String?, plate: String, kind: String, capacityKg: Int?,
        ownership: String?, ownerName: String?, driverUserIds: List<String>?,
    ): JsonObject = buildJsonObject {
        put("plate", JsonPrimitive(plate)); put("kind", JsonPrimitive(kind))
        if (!id.isNullOrEmpty()) put("id", JsonPrimitive(id))
        capacityKg?.let { put("capacityKg", JsonPrimitive(it)) }
        if (!ownership.isNullOrEmpty()) {
            put("ownership", JsonPrimitive(ownership))
            if (ownership == "contracted") put("ownerName", JsonPrimitive(ownerName.orEmpty()))
        }
        driverUserIds?.let { ids -> put("driverUserIds", JsonArray(ids.map { s -> s.toLongOrNull()?.let { JsonPrimitive(it) } ?: JsonPrimitive(s) })) }
    }
}

/** "Mehmet Kaya · Sürücü · 19.12.2026 14:02" — every turn names its person. */
fun crewByline(name: String?, driver: Boolean, driverWord: String, at: String?): String {
    val who = name?.takeIf { it.isNotEmpty() } ?: "—"
    return listOfNotNull(who, if (driver) driverWord else null, at).filter { it.isNotEmpty() }.joinToString(" · ")
}

/** "Firmaya yaz" · "Firmaya yaz · 3" — the count is the server's `talk`. */
fun talkTitle(title: String, n: Int?): String = if (n != null && n > 0) "$title · $n" else title

// --- ledger 188: the carrier's INNER price round (Django services/crew_quote.py, note 2026-12-20_ic_fiyat_turu.md)

/**
 * One driver's row in a round (`crew_quote._ask_json`). Money here is the wire's DECIMAL TEXT (`price` "4200.00",
 * "" = none) — read through `FlexString`, never summed. On the DRIVER's screen the row also carries `facts`, `open`,
 * the server's sentence in `note` and its own words in `note_own`; on the carrier's board `note` is what the driver wrote.
 */
@Serializable
data class DriverAsk(
    @Serializable(with = FlexString::class) val id: String = "",
    @Serializable(with = FlexString::class) val driverId: String? = null,
    val driver: String? = null,
    /** asked · answered · declined · chosen */
    val state: String? = null,
    @Serializable(with = FlexBool::class) val chosen: Boolean? = null,
    @Serializable(with = FlexString::class) val price: String? = null,
    val currency: String? = null,
    val priceWords: String? = null,
    val vehicle: String? = null,
    val vehicleLabel: String? = null,
    val note: String? = null,
    @SerialName("note_own") val noteOwn: String? = null,
    val dueAt: String? = null,
    @Serializable(with = DriverAskFactsTolerant::class) val facts: DriverAskFacts? = null,
    @Serializable(with = FlexBool::class) val open: Boolean? = null,
) {
    val answered: Boolean get() = state == "answered" || state == "chosen"
    val declined: Boolean get() = state == "declined"
}

/**
 * Where from, where to, what, how much, which day — by DISTRICT (`crew_quote.facts`). No firm's name, no street,
 * no phone, no price of the goods: the server sends none and the app draws nothing else.
 */
@Serializable
data class DriverAskFacts(
    @Serializable(with = FlexString::class) val number: String? = null,
    val day: String? = null,
    @Serializable(with = TransportPlacesTolerant::class) val pickups: List<TransportPlace>? = null,
    @Serializable(with = TransportPlaceTolerant::class) val dropoff: TransportPlace? = null,
    /** Ledger 196: the request's vehicle hint, drawn as on Kargo; the driver's vehicle picker is NOT pre-filled by it. */
    @Serializable(with = TransportLoadHintTolerant::class) val loadHint: TransportLoadHint? = null,
)

/** "Kadıköy / İstanbul" — the district and the city, nothing finer. */
fun askTown(p: TransportPlace?): String = listOfNotNull(p?.district, p?.city).filter { it.isNotEmpty() }.joinToString(" / ")

/** "Seramik 60×60 · 120 m²" */
fun askLine(l: TransportLine): String {
    val qty = listOf(WorkisMoney.qty(l.qty), l.unit.orEmpty()).filter { it.isNotEmpty() }.joinToString(" ")
    return listOf(l.name.orEmpty(), qty).filter { it.isNotEmpty() }.joinToString(" · ")
}

/**
 * The answer form's starting values (iOS `WorkisDriverAskCard.init`): the price as an editable field, an answer's own
 * currency or else the list's first ("" when no list came — the server's default holds and the field shows
 * [DEFAULT_CURRENCY]), the answer's own vehicle, the driver's own words.
 */
data class DriverAskForm(val price: String, val currency: String, val vehicle: String, val note: String) {
    /** What is printed beside the price: never a number without its currency. */
    val shownCurrency: String get() = currency.ifEmpty { DEFAULT_CURRENCY }

    fun body(): JsonObject = DriverBodies.askAnswer(price, currency, vehicle, note)

    companion object {
        /** `crew_quote.answer`'s default when no currency is sent. */
        const val DEFAULT_CURRENCY = "TRY"

        fun of(a: DriverAsk, currencies: List<String>): DriverAskForm = DriverAskForm(
            price = WorkisMoney.field(a.price?.takeIf { it.isNotEmpty() }?.toDoubleOrNull()),
            currency = a.currency?.takeIf { it.isNotEmpty() } ?: currencies.firstOrNull().orEmpty(),
            vehicle = a.vehicle.orEmpty(),
            note = a.noteOwn.orEmpty(),
        )
    }
}

/** A list of asks read row by row: a row that cannot be read (or has no id) drops alone — Rotam never sinks. */
object DriverAsksTolerant : KSerializer<List<DriverAsk>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DriverAsks", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<DriverAsk>? {
        val json = decoder as? JsonDecoder ?: return null
        val arr = json.decodeJsonElement() as? JsonArray ?: return null
        return arr.mapNotNull { el ->
            // the id must be a plain value: the answer is posted to it
            if ((el as? JsonObject)?.get("id") !is JsonPrimitive) return@mapNotNull null
            runCatching { json.json.decodeFromJsonElement(DriverAsk.serializer(), el) }.getOrNull()?.takeIf { it.id.isNotEmpty() && it.id != "null" }
        }
    }
    override fun serialize(encoder: Encoder, value: List<DriverAsk>?) = encoder.encodeNull()
}

object DriverAskFactsTolerant : KSerializer<DriverAskFacts?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DriverAskFacts", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): DriverAskFacts? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(DriverAskFacts.serializer(), el) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: DriverAskFacts?) = encoder.encodeNull()
}

object DriverInviteTolerant : KSerializer<DriverInvite?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DriverInvite", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): DriverInvite? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(DriverInvite.serializer(), el) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: DriverInvite?) = encoder.encodeNull()
}
