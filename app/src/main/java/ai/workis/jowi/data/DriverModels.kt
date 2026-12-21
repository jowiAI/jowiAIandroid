package ai.workis.jowi.data

import kotlinx.serialization.KSerializer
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

/** Ledger 199: a vehicle and its drivers show each other — matched by `vehicles[].driverUserIds` = `drivers[].userId`. */
object VehicleCrew {
    /** The drivers written on the vehicle, in the vehicle's own order; an account not in the drivers' list is left out — no name is made up. */
    fun of(v: CargoVehicle, drivers: List<CargoDriver>): List<CargoDriver> =
        v.driverUserIds.orEmpty().mapNotNull { id -> drivers.firstOrNull { !it.userId.isNullOrEmpty() && it.userId == id } }

    /** The plates a driver is written on, in the vehicles' order — a driver on none cannot be given a job. */
    fun plates(d: CargoDriver, vehicles: List<CargoVehicle>): List<String> {
        val uid = d.userId?.takeIf { it.isNotEmpty() } ?: return emptyList()
        return vehicles.filter { uid in it.driverUserIds.orEmpty() }.mapNotNull { it.plate }.filter { it.isNotEmpty() }
    }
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
 * Ledger 198: `offers` = the jobs the firm OFFERS this driver at its own price (a bad row drops alone, Rotam stands);
 * the inner price round's `asks` (ledger 188) is always empty since and is not read. The same shape comes back from
 * `POST cargo/driver/offers/{id}/`.
 */
@Serializable
data class DriverHome(
    val driver: CargoDriver? = null,
    val carrier: String? = null,
    val runs: List<CargoRun>? = null,
    @Serializable(with = DriverOffersTolerant::class) val offers: List<DriverOffer>? = null,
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

object DriverInviteTolerant : KSerializer<DriverInvite?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DriverInvite", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): DriverInvite? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(DriverInvite.serializer(), el) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: DriverInvite?) = encoder.encodeNull()
}
