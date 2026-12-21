package ai.workis.jowi.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * Ledger 198 — the job OFFERED to a driver (Django note 2026-12-21_surucuye_is_teklifi.md, rule
 * `workis/services/crew_offer.py`; iOS WorkisCrewOfferViews.swift). It replaced the inner price round of ledger 188.
 * The carrier prices the buyer alone; the day before the shipment is driven, or on the day, it offers the shipment
 * to its own ready drivers at ITS price, a driver accepts or declines, and the carrier gives the job to one that
 * accepted — the plate is bound to the shipment then.
 *
 * The app computes no rule: when a job may be offered (`canOffer`, `early`), to whom (`crew`) and which button stands
 * (`state`, `given`) are the server's. Money here is the wire's DECIMAL TEXT plus the server's `priceWords` — only
 * `priceWords` is printed.
 */

/** `GET cargo/offers/` — and the body every `POST cargo/shipments/{id}/offer/` answers with. */
@Serializable
data class CrewOfferBoard(
    /** The server's sentence about what this is; the offer sheet's footer, as sent. */
    val note: String? = null,
    @Serializable(with = StringsTolerant::class) val currencies: List<String>? = null,
    @Serializable(with = CrewOfferShipmentsTolerant::class) val shipments: List<CrewOfferShipment>? = null,
)

/** One of a driver's vehicles (`{id, plate}`) — the chooser of "İşi ver". */
@Serializable
data class CrewOfferPlate(
    @Serializable(with = FlexString::class) val id: String = "",
    val plate: String? = null,
) {
    /** What the chooser prints: the plate, else the id. */
    val shown: String get() = plate?.takeIf { it.isNotEmpty() } ?: id
}

/** One driver's row on a shipment (`crew_offer._row_json`). `state`: offered · accepted · declined · assigned. */
@Serializable
data class CrewOffer(
    @Serializable(with = FlexString::class) val id: String = "",
    @Serializable(with = FlexString::class) val driverId: String? = null,
    val driver: String? = null,
    val state: String? = null,
    @Serializable(with = FlexString::class) val price: String? = null,
    val currency: String? = null,
    val priceWords: String? = null,
    /** What the carrier wrote to the driver. */
    val note: String? = null,
    /** What the driver wrote back. */
    val replyNote: String? = null,
    /** The vehicles this driver stands on — more than one = the plate is asked at "İşi ver". */
    @Serializable(with = CrewOfferPlatesTolerant::class) val vehicles: List<CrewOfferPlate>? = null,
    /** Only on `given`: the plate bound to the shipment. */
    val plate: String? = null,
) {
    val offerState: CrewOfferState get() = CrewOfferState.of(state)
}

/** A driver the job may be offered to NOW (accepted its invitation and available). */
@Serializable
data class CrewOfferMember(
    @Serializable(with = FlexString::class) val id: String = "",
    val name: String? = null,
)

@Serializable
data class CrewOfferShipment(
    @Serializable(with = FlexString::class) val id: String = "",
    val number: String? = null,
    val day: String? = null,
    /** "Kepez → Muratpaşa" — the server's words. */
    val route: String? = null,
    @Serializable(with = FlexInt::class) val packages: Int? = null,
    /** The server's call; false with `early` filled = too early, the sentence says from when. */
    @Serializable(with = FlexBool::class) val canOffer: Boolean? = null,
    val opensOn: String? = null,
    val early: String? = null,
    /** Filled with `given` null = the carrier planned the route with its own vehicle. */
    val plate: String? = null,
    /** The job was given: only "İşi geri al" stands. Anything but a readable object reads null. */
    @Serializable(with = CrewOfferTolerant::class) val given: CrewOffer? = null,
    @Serializable(with = CrewOffersTolerant::class) val offers: List<CrewOffer>? = null,
    @Serializable(with = CrewOfferMembersTolerant::class) val crew: List<CrewOfferMember>? = null,
) {
    /** "{driver} · {plate}" of the given job — the given row's own plate, else the shipment's. */
    val givenLine: String?
        get() = given?.let { g ->
            listOf(g.driver.orEmpty(), g.plate?.takeIf { it.isNotEmpty() } ?: plate.orEmpty()).filter { it.isNotEmpty() }.joinToString(" · ")
        }

    /** What stands under the offers (never with `given`). */
    val door: CrewOfferDoor
        get() = when {
            given != null -> CrewOfferDoor.None
            canOffer == true -> if (crew.isNullOrEmpty()) CrewOfferDoor.NoCrew else CrewOfferDoor.Offer
            !early.isNullOrEmpty() -> CrewOfferDoor.Early
            else -> CrewOfferDoor.None
        }
}

/** `canOffer` → the sheet's door, or "no ready driver"; too early → the server's sentence; else nothing. */
enum class CrewOfferDoor { Offer, NoCrew, Early, None }

/** A row's state, drawn with an icon and its word; an unknown word reads as waiting (iOS's default). */
enum class CrewOfferState {
    Waiting, Accepts, Declines, Given;

    companion object {
        fun of(state: String?): CrewOfferState = when (state) {
            "accepted" -> Accepts
            "declined" -> Declines
            "assigned" -> Given
            else -> Waiting
        }
    }
}

object CrewOfferBodies {
    /** `{action: "offer", drivers, price (wire text), currency?, note?}` — currency and note only when the form holds them. */
    fun offer(drivers: List<String>, price: String, currency: String, note: String): JsonObject = buildJsonObject {
        put("action", JsonPrimitive("offer"))
        put("drivers", JsonArray(drivers.map { JsonPrimitive(it) }))
        put("price", JsonPrimitive(WorkisMoney.wire(price)))
        if (currency.isNotEmpty()) put("currency", JsonPrimitive(currency))
        note.trim().takeIf { it.isNotEmpty() }?.let { put("note", JsonPrimitive(it)) }
    }

    /** `{action: "assign", id, vehicleId?}` — the plate only when it was chosen. */
    fun assign(offerId: String, vehicleId: String?): JsonObject = buildJsonObject {
        put("action", JsonPrimitive("assign"))
        put("id", JsonPrimitive(offerId))
        if (!vehicleId.isNullOrEmpty()) put("vehicleId", JsonPrimitive(vehicleId))
    }

    fun withdraw(): JsonObject = buildJsonObject { put("action", JsonPrimitive("withdraw")) }

    /** The driver's own word: `{accept: true, note?}` | `{decline: true, note?}`. */
    fun driverAnswer(accept: Boolean, note: String): JsonObject = buildJsonObject {
        put(if (accept) "accept" else "decline", JsonPrimitive(true))
        note.trim().takeIf { it.isNotEmpty() }?.let { put("note", JsonPrimitive(it)) }
    }

    /** "İşi ver": a driver on several vehicles is asked its plate first (the plates); on one or none → null, the post goes at once. */
    fun platesToAsk(o: CrewOffer): List<CrewOfferPlate>? = o.vehicles.orEmpty().takeIf { it.size > 1 }

    /** A refused `assign` (409 `which_vehicle`) carrying `vehicles[{id, plate}]` → the chooser's plates; anything else → empty. */
    fun platesIn(body: JsonObject?): List<CrewOfferPlate> {
        val arr = body?.get("vehicles") as? JsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            runCatching { WorkisJson.decodeFromJsonElement(CrewOfferPlate.serializer(), el) }.getOrNull()?.takeIf { it.id.isNotEmpty() }
        }
    }
}

/** A POST the server refused: its sentence, and the plates when it asks which vehicle. */
data class CrewOfferRefusal(val sentence: String, val plates: List<CrewOfferPlate> = emptyList())

// --- the driver's side ------------------------------------------------------------------------------------------

/** `cargo/driver/` › `offers[]` — a job the firm offers THIS driver at its own price (`crew_offer.for_driver`). */
@Serializable
data class DriverOffer(
    @Serializable(with = FlexString::class) val id: String = "",
    /** offered → yes or no · accepted → the firm gives the job; only "no" stands. */
    val state: String? = null,
    @Serializable(with = FlexString::class) val price: String? = null,
    val currency: String? = null,
    val priceWords: String? = null,
    val firmNote: String? = null,
    val replyNote: String? = null,
    /** The server's sentence at the head of the card. */
    val note: String? = null,
    @Serializable(with = DriverOfferFactsTolerant::class) val facts: DriverOfferFacts? = null,
) {
    val offered: Boolean get() = state == "offered"
    val accepted: Boolean get() = state == "accepted"
}

/**
 * Where from, where to (by DISTRICT), what, how much, which day (`crew_offer.facts`). No firm's name, no street, no
 * phone, no other price: the server sends none and the app fetches none.
 */
@Serializable
data class DriverOfferFacts(
    @Serializable(with = FlexString::class) val number: String? = null,
    val day: String? = null,
    @Serializable(with = TransportPlaceTolerant::class) val pickup: TransportPlace? = null,
    @Serializable(with = TransportPlaceTolerant::class) val dropoff: TransportPlace? = null,
    @Serializable(with = TransportLinesTolerant::class) val lines: List<TransportLine>? = null,
    @Serializable(with = FlexInt::class) val packages: Int? = null,
    /** "4 koli" — the server's words. */
    val packageNote: String? = null,
    /** `{packaging, words, hint, vehicle}` — may be null. */
    @Serializable(with = TransportLoadTolerant::class) val load: TransportLoad? = null,
) {
    /** The load's vehicle hint as ledger 196's line reads it; null when there is no sentence. */
    val loadHint: TransportLoadHint?
        get() = load?.let { l -> l.hint?.takeIf { it.isNotEmpty() }?.let { TransportLoadHint(vehicle = l.vehicle, hint = it) } }
}

/** "Kadıköy / İstanbul" — the district and the city, nothing finer. */
fun offerTown(p: TransportPlace?): String = listOfNotNull(p?.district, p?.city).filter { it.isNotEmpty() }.joinToString(" / ")

/** "Rulman 6205 · 40" */
fun offerLine(l: TransportLine): String {
    val qty = listOf(WorkisMoney.qty(l.qty), l.unit.orEmpty()).filter { it.isNotEmpty() }.joinToString(" ")
    return listOf(l.name.orEmpty(), qty).filter { it.isNotEmpty() }.joinToString(" · ")
}

// ---------- tolerant readers: one bad row drops alone, the board stands

private inline fun <T> rows(decoder: Decoder, one: (JsonDecoder, JsonElement) -> T?): List<T>? {
    val json = decoder as? JsonDecoder ?: return null
    val arr = json.decodeJsonElement() as? JsonArray ?: return null
    return arr.mapNotNull { el ->
        // the id must be a plain value: posts go to it
        if ((el as? JsonObject)?.get("id") !is JsonPrimitive) return@mapNotNull null
        runCatching { one(json, el) }.getOrNull()
    }
}

private fun String.isId() = isNotEmpty() && this != "null"

object CrewOfferShipmentsTolerant : KSerializer<List<CrewOfferShipment>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CrewOfferShipments", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<CrewOfferShipment>? = rows(decoder) { j, el ->
        j.json.decodeFromJsonElement(CrewOfferShipment.serializer(), el).takeIf { it.id.isId() }
    }
    override fun serialize(encoder: Encoder, value: List<CrewOfferShipment>?) = encoder.encodeNull()
}

object CrewOffersTolerant : KSerializer<List<CrewOffer>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CrewOffers", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<CrewOffer>? = rows(decoder) { j, el ->
        j.json.decodeFromJsonElement(CrewOffer.serializer(), el).takeIf { it.id.isId() }
    }
    override fun serialize(encoder: Encoder, value: List<CrewOffer>?) = encoder.encodeNull()
}

object CrewOfferMembersTolerant : KSerializer<List<CrewOfferMember>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CrewOfferMembers", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<CrewOfferMember>? = rows(decoder) { j, el ->
        j.json.decodeFromJsonElement(CrewOfferMember.serializer(), el).takeIf { it.id.isId() }
    }
    override fun serialize(encoder: Encoder, value: List<CrewOfferMember>?) = encoder.encodeNull()
}

object CrewOfferPlatesTolerant : KSerializer<List<CrewOfferPlate>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CrewOfferPlates", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<CrewOfferPlate>? = rows(decoder) { j, el ->
        j.json.decodeFromJsonElement(CrewOfferPlate.serializer(), el).takeIf { it.id.isId() }
    }
    override fun serialize(encoder: Encoder, value: List<CrewOfferPlate>?) = encoder.encodeNull()
}

/** `given` — null, absent or anything but a readable object with an id reads null. */
object CrewOfferTolerant : KSerializer<CrewOffer?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CrewOffer", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): CrewOffer? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(CrewOffer.serializer(), el) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: CrewOffer?) = encoder.encodeNull()
}

object DriverOffersTolerant : KSerializer<List<DriverOffer>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DriverOffers", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<DriverOffer>? = rows(decoder) { j, el ->
        j.json.decodeFromJsonElement(DriverOffer.serializer(), el).takeIf { it.id.isId() }
    }
    override fun serialize(encoder: Encoder, value: List<DriverOffer>?) = encoder.encodeNull()
}

object DriverOfferFactsTolerant : KSerializer<DriverOfferFacts?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DriverOfferFacts", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): DriverOfferFacts? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(DriverOfferFacts.serializer(), el) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: DriverOfferFacts?) = encoder.encodeNull()
}
