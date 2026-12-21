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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Transport quoted per job by the carriers (ledger 176, Django `services/transport.py`, note
 * 2026-12-14_tasima_teklifi). The carrier reads the requests it was asked — places, items and
 * quantities, never a price of the goods — and answers with its own price and vehicle(s); the
 * buyer accepts one quote on the order stage. While the server's switch is off every list here is
 * empty and nothing is drawn. MONEY HERE IS A JSON NUMBER (`WorkisMoney.text`).
 */

@Serializable
data class TransportBoard(
    @Serializable(with = TransportRequestsTolerant::class) val requests: List<TransportRequest>? = null,
    /** The form's options — the app keeps no vehicle list of its own. */
    @Serializable(with = TransportVehiclesTolerant::class) val vehicles: List<TransportVehicle>? = null,
    @Serializable(with = StringsTolerant::class) val currencies: List<String>? = null,
    /** Printed above the form as sent. */
    val exclusiveNote: String? = null,
    /** Ledger 188: the carrier's inner round with its own drivers, keyed by request id (a bad entry drops alone). */
    @Serializable(with = CrewRoundsTolerant::class) val crew: Map<String, CrewRound>? = null,
)

@Serializable
data class TransportVehicle(
    @Serializable(with = FlexString::class) val key: String? = null,
    val label: String? = null,
    val measures: String? = null,
)

@Serializable
data class TransportLine(
    val name: String? = null,
    @Serializable(with = FlexDouble::class) val qty: Double? = null,
    val unit: String? = null,
)

@Serializable
data class TransportPlace(
    val name: String? = null,
    val city: String? = null,
    val district: String? = null,
    val street: String? = null,
    @Serializable(with = TransportLinesTolerant::class) val lines: List<TransportLine>? = null,
    /** Ledger 196: what the SELLER said of this pickup's load on its quote — null when it said nothing (or sent junk). */
    @Serializable(with = TransportLoadTolerant::class) val load: TransportLoad? = null,
)

/**
 * Ledger 196 (Django `services/load_said.py`): a pickup's load as the seller stated it — its packaging sentence, the
 * stated figures as ONE ready line (`words`: "en büyük parça 1.00 × 1.50 × 1.50 m · 240 kg · 6 koli"), and the
 * vehicle hint for this pickup alone. Every word is the server's; the app only joins them.
 */
@Serializable
data class TransportLoad(
    val packaging: String? = null,
    val words: String? = null,
    val hint: String? = null,
    @Serializable(with = FlexString::class) val vehicle: String? = null,
) {
    /** "{words} · {packaging}" — only what was said; "" = no line. */
    val line: String get() = listOf(words.orEmpty(), packaging.orEmpty()).filter { it.isNotEmpty() }.joinToString(" · ")
}

/** Ledger 196: the hint for the WHOLE request (the largest of the vans its pickups ask for). A start, never a lock. */
@Serializable
data class TransportLoadHint(
    @Serializable(with = FlexString::class) val vehicle: String? = null,
    val hint: String? = null,
) {
    /** The sentence to draw, null when there is none. */
    val shown: String? get() = hint?.takeIf { it.isNotEmpty() }
}

@Serializable
data class TransportLeg(@Serializable(with = FlexString::class) val vehicle: String? = null, val note: String? = null)

/** The carrier's OWN quote on a request. */
@Serializable
data class TransportOwnQuote(
    @Serializable(with = FlexDouble::class) val price: Double? = null,
    val currency: String? = null,
    val priceWords: String? = null,
    val legs: List<TransportLeg>? = null,
    val vehicles: String? = null,
    @Serializable(with = FlexDouble::class) val combinedTotal: Double? = null,
    val note: String? = null,
    val status: String? = null,
)

/** A job this carrier already holds on the same route: it may say what the two cost together. */
@Serializable
data class TransportMate(
    val number: String? = null,
    val currency: String? = null,
    val aloneWords: String? = null,
    /** The mate's delivery day and this request's — both, or the days line is not drawn. */
    val day: String? = null,
    val myDay: String? = null,
)

@Serializable
data class TransportRequest(
    @Serializable(with = FlexString::class) val id: String = "",
    val number: String? = null,
    val status: String? = null, // open | accepted
    val dueAt: String? = null,
    val route: String? = null,
    val pickups: List<TransportPlace>? = null,
    val dropoff: TransportPlace? = null,
    val quote: TransportOwnQuote? = null,
    val mate: TransportMate? = null,
    /** Ledger 196: the vehicle hint for the whole request; pre-fills an EMPTY form only ([TransportAnswer.suggest]). */
    @Serializable(with = TransportLoadHintTolerant::class) val loadHint: TransportLoadHint? = null,
) {
    val isOpen get() = status == "open"
}

/** `POST cargo/transport/{id}/quote/` → `{success, id}`; refusals `{error, code}` are read off the error body. */
@Serializable
data class TransportQuoteResult(val success: Boolean? = null, val message: String? = null, val error: String? = null)

/**
 * What the carrier's form sends, as typed. Numbers go as the wire's text ("1250.50"); the server
 * judges them. An earlier quote fills every field, the second vehicle and `combinedTotal` included.
 */
data class TransportAnswer(
    val price: String = "",
    val currency: String = "",
    val vehicle: String = "",
    val vehicle2: String = "",
    val note: String = "",
    val combined: String = "",
) {
    val ready: Boolean get() = WorkisMoney.wire(price).isNotEmpty() && vehicle.isNotEmpty()

    /**
     * Ledger 188: the inner round's taken answer fills the VEHICLE only — never the price (what the buyer reads is the
     * carrier's own number). `force` = "Bunu al" was just pressed; without it a vehicle already on the form stays. A
     * vehicle the form does not offer ([known]) is left out.
     */
    fun take(cost: CrewCost?, force: Boolean, known: List<String>): TransportAnswer {
        val v = cost?.vehicle?.takeIf { it.isNotEmpty() && it in known } ?: return this
        return if (force || vehicle.isEmpty()) copy(vehicle = v) else this
    }

    /**
     * Ledger 196: the seller's load hint pre-fills the vehicle of an EMPTY form — a start, never a lock: the picker
     * stays the carrier's. Applied AFTER [take], so an earlier quote's vehicle and "Bunu al" win. A vehicle the form
     * does not offer ([known]) is left out.
     */
    fun suggest(hint: TransportLoadHint?, known: List<String>): TransportAnswer {
        val v = hint?.vehicle?.takeIf { it.isNotEmpty() && it in known } ?: return this
        return if (vehicle.isEmpty()) copy(vehicle = v) else this
    }

    /** `{price, currency, legs[{vehicle, note?}], note, combinedTotal?}` — the iOS body, key for key. */
    fun body(r: TransportRequest): JsonObject {
        val old = r.quote?.legs.orEmpty()
        val legs = buildJsonArray {
            listOf(vehicle, vehicle2).forEachIndexed { i, v ->
                if (v.isEmpty()) return@forEachIndexed
                add(buildJsonObject {
                    put("vehicle", v)
                    // a note a leg already carries is kept while its vehicle stays the same
                    val n = old.getOrNull(i)?.takeIf { it.vehicle == v }?.note
                    if (!n.isNullOrEmpty()) put("note", n)
                })
            }
        }
        val c = WorkisMoney.wire(combined)
        return buildJsonObject {
            put("price", WorkisMoney.wire(price))
            put("currency", currency)
            put("legs", legs)
            put("note", note.trim())
            if (r.mate != null && c.isNotEmpty()) put("combinedTotal", c)
        }
    }

    companion object {
        /**
         * The amount as it will be read (ledger 179), for the eye before "Gönder": one mark is the decimal mark, so
         * "1.250" goes as 1,25. Rounded to the cent half up, as the server keeps it. null = nothing typed, or not a number.
         */
        fun readBack(typed: String, currency: String?): String? =
            WorkisMoney.wire(typed).toBigDecimalOrNull()
                ?.let { WorkisMoney.text(it.setScale(2, java.math.RoundingMode.HALF_UP).toDouble(), currency) }

        fun of(r: TransportRequest, currencies: List<String>): TransportAnswer {
            val q = r.quote
            val legs = q?.legs.orEmpty()
            return TransportAnswer(
                price = WorkisMoney.field(q?.price),
                currency = q?.currency?.takeIf { it.isNotEmpty() } ?: r.mate?.currency?.takeIf { it.isNotEmpty() } ?: currencies.firstOrNull().orEmpty(),
                vehicle = legs.firstOrNull()?.vehicle.orEmpty(),
                vehicle2 = legs.getOrNull(1)?.vehicle.orEmpty(),
                note = q?.note.orEmpty(),
                combined = WorkisMoney.field(q?.combinedTotal),
            )
        }
    }
}

// --- ledger 188: the carrier's INNER round (Django services/crew_quote.py) ---------------------------------------

/** Who may still be asked (a driver that accepted its seat and was not asked on this request yet). */
@Serializable
data class CrewMember(@Serializable(with = FlexString::class) val id: String = "", val name: String? = null)

/**
 * `cargo/transport/` › `crew[requestId]`: the answers in the SERVER's order (cheapest first, then who has not
 * answered), who may still be asked, and the sentence at the head of the section. The server sends an entry
 * for every open request — an empty one (`asks` and `crew` both empty) draws nothing.
 */
@Serializable
data class CrewRound(
    @Serializable(with = DriverAsksTolerant::class) val asks: List<DriverAsk>? = null,
    @Serializable(with = CrewMembersTolerant::class) val crew: List<CrewMember>? = null,
    val note: String? = null,
) {
    val isEmpty: Boolean get() = asks.isNullOrEmpty() && crew.isNullOrEmpty()
}

/**
 * What "Bunu al" hands the carrier's own form: the vehicle to pre-fill and the cost to show BESIDE the form.
 * `cost` is the wire's decimal text; it is never sent, never summed, never converted.
 */
data class CrewCost(val vehicle: String, val cost: String, val currency: String) {
    val amount: Double? get() = cost.toDoubleOrNull()

    companion object {
        /** The row already taken in a round, if any (the form opened later through "Teklif ver"). */
        fun chosenIn(round: CrewRound?): CrewCost? {
            val a = round?.asks?.firstOrNull { it.chosen == true } ?: return null
            val p = a.price?.takeIf { it.isNotEmpty() } ?: return null
            return CrewCost(a.vehicle.orEmpty(), p, a.currency.orEmpty())
        }
    }
}

/** `POST cargo/transport/{id}/crew/ {action: "choose", id}` → `{success, vehicle, cost, currency}` (`cost` a decimal string). */
@Serializable
data class CrewChooseReply(
    val success: Boolean? = null,
    val error: String? = null,
    val vehicle: String? = null,
    @Serializable(with = FlexString::class) val cost: String? = null,
    val currency: String? = null,
) {
    val taken: CrewCost? get() = cost?.takeIf { it.isNotEmpty() }?.let { CrewCost(vehicle.orEmpty(), it, currency.orEmpty()) }
}

object CrewRoundBodies {
    /** The carrier asks some of its drivers → the transport board again. */
    fun ask(drivers: List<String>): JsonObject = buildJsonObject {
        put("action", "ask")
        put("drivers", buildJsonArray { drivers.forEach { add(JsonPrimitive(it)) } })
    }

    /** The carrier takes one answer. NOTHING goes to the buyer. */
    fun choose(askId: String): JsonObject = buildJsonObject { put("action", "choose"); put("id", askId) }
}

/** One carrier's price for this buyer's transport; `priceWords` is what the buyer PAYS. */
@Serializable
data class TransportOffer(
    @Serializable(with = FlexString::class) val id: String = "",
    val carrier: String? = null,
    val vehicles: String? = null,
    @Serializable(with = FlexDouble::class) val price: Double? = null,
    val currency: String? = null,
    val priceWords: String? = null,
    val combined: Boolean? = null,
    val aloneWords: String? = null,
    val note: String? = null,
    val canAccept: Boolean? = null,
)

// ---------- tolerant readers: one bad row drops alone, the screen stands

private inline fun <T> tolerantRows(decoder: Decoder, one: (JsonDecoder, kotlinx.serialization.json.JsonElement) -> T?): List<T>? {
    val json = decoder as? JsonDecoder ?: return null
    val arr = json.decodeJsonElement() as? JsonArray ?: return null
    return arr.mapNotNull { runCatching { one(json, it) }.getOrNull() }
}

object TransportRequestsTolerant : KSerializer<List<TransportRequest>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TransportRequests", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<TransportRequest>? = tolerantRows(decoder) { j, el ->
        j.json.decodeFromJsonElement(TransportRequest.serializer(), el).takeIf { it.id.isNotEmpty() }
    }
    override fun serialize(encoder: Encoder, value: List<TransportRequest>?) = encoder.encodeNull()
}

object TransportVehiclesTolerant : KSerializer<List<TransportVehicle>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TransportVehicles", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<TransportVehicle>? = tolerantRows(decoder) { j, el ->
        j.json.decodeFromJsonElement(TransportVehicle.serializer(), el).takeIf { !it.key.isNullOrEmpty() }
    }
    override fun serialize(encoder: Encoder, value: List<TransportVehicle>?) = encoder.encodeNull()
}

object TransportLinesTolerant : KSerializer<List<TransportLine>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TransportLines", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<TransportLine>? = tolerantRows(decoder) { j, el ->
        j.json.decodeFromJsonElement(TransportLine.serializer(), el)
    }
    override fun serialize(encoder: Encoder, value: List<TransportLine>?) = encoder.encodeNull()
}

object TransportOffersTolerant : KSerializer<List<TransportOffer>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TransportOffers", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<TransportOffer>? = tolerantRows(decoder) { j, el ->
        j.json.decodeFromJsonElement(TransportOffer.serializer(), el).takeIf { it.id.isNotEmpty() }
    }
    override fun serialize(encoder: Encoder, value: List<TransportOffer>?) = encoder.encodeNull()
}

object TransportPlacesTolerant : KSerializer<List<TransportPlace>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TransportPlaces", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<TransportPlace>? = tolerantRows(decoder) { j, el ->
        j.json.decodeFromJsonElement(TransportPlace.serializer(), el)
    }
    override fun serialize(encoder: Encoder, value: List<TransportPlace>?) = encoder.encodeNull()
}

object TransportPlaceTolerant : KSerializer<TransportPlace?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TransportPlace", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): TransportPlace? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(TransportPlace.serializer(), el) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: TransportPlace?) = encoder.encodeNull()
}

/** Ledger 196: `load` — anything but a readable object reads null; a bad load never sinks its place or request. */
object TransportLoadTolerant : KSerializer<TransportLoad?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TransportLoad", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): TransportLoad? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(TransportLoad.serializer(), el) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: TransportLoad?) = encoder.encodeNull()
}

/** Ledger 196: `loadHint` (on a request and on a driver's facts) — the same tolerance. */
object TransportLoadHintTolerant : KSerializer<TransportLoadHint?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TransportLoadHint", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): TransportLoadHint? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(TransportLoadHint.serializer(), el) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: TransportLoadHint?) = encoder.encodeNull()
}

object CrewMembersTolerant : KSerializer<List<CrewMember>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CrewMembers", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<CrewMember>? = tolerantRows(decoder) { j, el ->
        j.json.decodeFromJsonElement(CrewMember.serializer(), el).takeIf { it.id.isNotEmpty() }
    }
    override fun serialize(encoder: Encoder, value: List<CrewMember>?) = encoder.encodeNull()
}

/** `crew {<requestId>: {asks, crew, note}}` — entry by entry; anything but an object reads null, a bad entry drops alone. */
object CrewRoundsTolerant : KSerializer<Map<String, CrewRound>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CrewRounds", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): Map<String, CrewRound>? {
        val json = decoder as? JsonDecoder ?: return null
        val obj = json.decodeJsonElement() as? JsonObject ?: return null
        return obj.mapNotNull { (k, v) ->
            runCatching { json.json.decodeFromJsonElement(CrewRound.serializer(), v) }.getOrNull()?.let { k to it }
        }.toMap()
    }
    override fun serialize(encoder: Encoder, value: Map<String, CrewRound>?) = encoder.encodeNull()
}

/** The stage's `job`: anything but a readable object reads as null — an unknown or malformed job never sinks the stage. */
object OrderJobTolerant : KSerializer<OrderJob?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("OrderJob", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): OrderJob? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(OrderJob.serializer(), el) }.getOrNull()
            // the kind alone still says which step this is
            ?: (el["kind"] as? JsonPrimitive)?.takeIf { it.isString }?.let { OrderJob(kind = it.content) }
    }
    override fun serialize(encoder: Encoder, value: OrderJob?) = encoder.encodeNull()
}
