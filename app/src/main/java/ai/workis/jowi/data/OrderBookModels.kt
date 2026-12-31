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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Every order of the firm as ROWS (ledger 172, Django `order_book.py` · `buy_again.py` ·
 * `order_ask.py`, note 2026-12-16_siparis_arama): the Tamamlananlar list, the search,
 * "Tekrar al" and the orders Jowi found. The server matches, filters and decides whether a
 * row is an order or an order LINE (`mode`); the app draws what came.
 *
 * MONEY HERE IS A JSON NUMBER, in `order.currency`, printed as sent — never summed, never converted.
 */

@Serializable
data class OrderBookFirm(val key: String? = null, val short: String? = null, val hover: String? = null)

@Serializable
data class OrderBookOrder(
    @Serializable(with = FlexString::class) val id: String? = null,
    val po: String? = null,
    val at: String? = null,
    /** buyer | seller | carrier */
    val role: String? = null,
    val firm: OrderBookFirm? = null,
    /** null on a carrier's row — no amount is drawn then. */
    @Serializable(with = FlexDouble::class) val total: Double? = null,
    val currency: String? = null,
    @Serializable(with = FlexBool::class) val done: Boolean? = null,
    @Serializable(with = FlexBool::class) val cancelled: Boolean? = null,
    val shipment: String? = null,
)

@Serializable
data class OrderBookItem(
    @Serializable(with = FlexString::class) val id: String? = null,
    val name: String? = null,
    val sku: String? = null,
    @Serializable(with = FlexDouble::class) val qty: Double? = null,
    val unit: String? = null,
    /** Without VAT, in the ORDER's currency — never converted. */
    @Serializable(with = FlexDouble::class) val unitPrice: Double? = null,
    /** good | ok | bad — the buyer's own note; null otherwise. */
    val satisfaction: String? = null,
)

/** `item` present = the row is one order LINE; else the row is the order and `items` its lines. */
@Serializable
data class OrderBookRow(
    val order: OrderBookOrder? = null,
    val item: OrderBookItem? = null,
    val items: List<OrderBookItem>? = null,
    /** On a Jowi answer only: how many times it was bought, and whether "Tekrar al" stands. */
    @Serializable(with = FlexInt::class) val times: Int? = null,
    @Serializable(with = FlexBool::class) val canBuyAgain: Boolean? = null,
) {
    val orderId: String get() = order?.id.orEmpty()
    /** Order id + line id — the same order may come twice across two pages, never drawn twice. */
    val key: String get() = orderId + "/" + item?.id.orEmpty()
}

@Serializable
data class OrderBookFirmChoice(
    val key: String? = null,
    val name: String? = null,
    @Serializable(with = FlexInt::class) val n: Int? = null,
)

/** `GET orders/search/` — 30 rows a page; `nextOffset` null = the last page. */
@Serializable
data class OrderBookPage(
    val success: Boolean? = null,
    /** items | orders — the server's word. */
    val mode: String? = null,
    @Serializable(with = FlexInt::class) val total: Int? = null,
    @Serializable(with = FlexInt::class) val nextOffset: Int? = null,
    @Serializable(with = OrderBookRowsTolerant::class) val rows: List<OrderBookRow>? = null,
    @Serializable(with = OrderBookFirmsTolerant::class) val firms: List<OrderBookFirmChoice>? = null,
    @Serializable(with = StringsTolerant::class) val roles: List<String>? = null,
)

/**
 * What is asked — the same five fields on the search door and on Jowi's `orders.query`.
 * Days travel as "2026-12-16", both ends included.
 */
data class OrderBookAsk(
    val q: String = "",
    val firm: String = "",
    val from: String = "",
    val to: String = "",
    val role: String = "",
) {
    val hasFilters: Boolean get() = firm.isNotEmpty() || from.isNotEmpty() || to.isNotEmpty() || role.isNotEmpty()
    val isEmpty: Boolean get() = q.isBlank() && !hasFilters

    companion object {
        private val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT)

        /** A calendar day as the door writes it, whatever the device's calendar or language. */
        fun day(d: LocalDate): String = d.format(DAY)

        fun date(s: String): LocalDate? = runCatching { LocalDate.parse(s, DAY) }.getOrNull()
    }
}

@Serializable
data class AskOrdersQuery(
    val q: String? = null,
    val firm: String? = null,
    val from: String? = null,
    val to: String? = null,
    val role: String? = null,
)

/** `orders` on a Jowi answer (`kind: "orders"`) and on its history row: at most three products. */
@Serializable
data class AskOrders(
    @Serializable(with = FlexBool::class) val exact: Boolean? = null,
    @Serializable(with = FlexInt::class) val total: Int? = null,
    /** null → no "Siparişlerde göster". */
    val query: AskOrdersQuery? = null,
    @Serializable(with = OrderBookRowsTolerant::class) val rows: List<OrderBookRow>? = null,
) {
    val ask: OrderBookAsk?
        get() = query?.let { OrderBookAsk(it.q.orEmpty(), it.firm.orEmpty(), it.from.orEmpty(), it.to.orEmpty(), it.role.orEmpty()) }

    companion object {
        /** The answer's opening sentence: its "- …" lines say the same rows the card draws. */
        fun head(answer: String): String = answer.indexOf("\n- ").let { if (it < 0) answer else answer.substring(0, it) }
    }
}

/** Anything but an object reads as null — the orders block must never sink an answer. */
object AskOrdersTolerant : KSerializer<AskOrders?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("AskOrders", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): AskOrders? {
        val json = decoder as? JsonDecoder ?: return null
        val el = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(AskOrders.serializer(), el) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: AskOrders?) = encoder.encodeNull()
}

/** One malformed row (or one without an order id) is dropped; the others stand. */
object OrderBookRowsTolerant : KSerializer<List<OrderBookRow>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("OrderBookRows", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<OrderBookRow>? {
        val json = decoder as? JsonDecoder ?: return null
        val arr = json.decodeJsonElement() as? JsonArray ?: return null
        return arr.mapNotNull { el ->
            runCatching { json.json.decodeFromJsonElement(OrderBookRow.serializer(), el) }.getOrNull()
                ?.takeIf { it.orderId.isNotEmpty() }
        }
    }
    override fun serialize(encoder: Encoder, value: List<OrderBookRow>?) = encoder.encodeNull()
}

object OrderBookFirmsTolerant : KSerializer<List<OrderBookFirmChoice>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("OrderBookFirms", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<OrderBookFirmChoice>? {
        val json = decoder as? JsonDecoder ?: return null
        val arr = json.decodeJsonElement() as? JsonArray ?: return null
        return arr.mapNotNull { el ->
            runCatching { json.json.decodeFromJsonElement(OrderBookFirmChoice.serializer(), el) }.getOrNull()
                ?.takeIf { !it.key.isNullOrEmpty() }
        }
    }
    override fun serialize(encoder: Encoder, value: List<OrderBookFirmChoice>?) = encoder.encodeNull()
}

// ---------- "Tekrar al" ----------

@Serializable
data class BuyAgainRow(
    @Serializable(with = FlexString::class) val lineId: String? = null,
    val name: String? = null,
    val sku: String? = null,
    @Serializable(with = FlexDouble::class) val qty: Double? = null,
    val unit: String? = null,
    /** Information only (without VAT) — the new price comes with the quotes. */
    @Serializable(with = FlexDouble::class) val lastUnitPrice: Double? = null,
    val currency: String? = null,
    val seller: String? = null,
    /** false → not in the catalogue now: said under the name BEFORE it is ticked. */
    @Serializable(with = FlexBool::class) val onSale: Boolean? = null,
    @Serializable(with = FlexBool::class) val ticked: Boolean? = null,
    /** The unit price of the seller's standing quote, without VAT; null = there is none (ledger 201). */
    @Serializable(with = FlexDouble::class) val nowUnitPrice: Double? = null,
    /** The most that price takes AT ONCE; information beside the price — the amount field is never limited. */
    @Serializable(with = FlexDouble::class) val maxQtyAtOnce: Double? = null,
    /**
     * The seller's LAST quote to this buyer for this product (ledger 237) — what a request sent with
     * `askBinds` stands on. `askUnitPrice` null = that quote did not price it: the seller writes the price.
     */
    @Serializable(with = FlexDouble::class) val askUnitPrice: Double? = null,
    val askCurrency: String? = null,
    @Serializable(with = FlexDouble::class) val askVatRate: Double? = null,
) {
    /** The last quote's currency when it names one, else the row's own. */
    val askMoneyCurrency: String? get() = askCurrency?.takeIf { it.isNotEmpty() } ?: currency

    /** The limit belongs to ordering at once: said only while that door is open. */
    fun maxAtOnce(canOrder: Boolean): Double? = maxQtyAtOnce.takeIf { canOrder }

    /** The standing quote's currency when the server names one, else the row's own. */
    fun nowCurrency(direct: String?): String? = direct?.takeIf { it.isNotEmpty() } ?: currency
}

/**
 * Can the order be placed again AT ONCE, at the seller's standing quote (ledger 201)? `can` is the
 * server's word — the app derives nothing and gates no seat.
 */
@Serializable
data class BuyAgainDirect(
    @Serializable(with = FlexBool::class) val can: Boolean? = null,
    val why: String? = null,
    val code: String? = null,
    val currency: String? = null,
    val seller: String? = null,
    val validUntil: String? = null,
    /** The same seller can be asked for its price again (ledger 203): binds nobody, so no question. */
    @Serializable(with = FlexBool::class) val ask: Boolean? = null,
    /**
     * Sending the request is the buyer's signature (ledger 237): true = two doors ("Satıcıya gönder" binds,
     * "Yeni fiyat iste" goes `fresh`); false = no last quote, one door that never binds; null = a server
     * before the field — ledger 236's one door.
     */
    @Serializable(with = FlexBool::class) val askBinds: Boolean? = null,
    /** The last quote the request stands on. */
    @Serializable(with = LastQuoteTolerant::class) val last: LastQuote? = null,
    /** Ledger 306: which state holds — `standing` (order now) · `ask_last` (send to the seller) · `ask_new` (ask a
     *  price) · `list` — and the server's words for its button. Absent on an older server. */
    val mode: String? = null,
    val actionText: String? = null,
) {
    /** The large button's words: the server's `actionText` when `mode` is the state that button stands for,
     *  else the catalogue's (an older server, or a mode this button is not). */
    fun actionWord(forMode: String, fallback: String): String = actionText?.trim()?.takeIf { mode == forMode && it.isNotEmpty() } ?: fallback

    /** Under "Satıcıdan fiyat iste": why it cannot be ordered at once (only when it cannot), then what asking does. */
    fun askLine(what: String): String = why?.takeIf { can != true && it.isNotEmpty() }?.let { "$it $what" } ?: what

    /** Ledger 236: what is read ABOVE "Satıcıya gönder" — the server's `why` alone, the app's line only while it says nothing. */
    fun sendLine(fallback: String): String = why?.trim()?.takeIf { it.isNotEmpty() } ?: fallback
}

/** The last quote a request stands on (`direct.last`, a one-firm list's `single.last`): printed as sent. */
@Serializable
data class LastQuote(
    val number: String? = null,
    val at: String? = null,
    val terms: List<LastQuoteTerm>? = null,
    val total: String? = null,
)

@Serializable
data class LastQuoteTerm(val key: String? = null, val label: String? = null, val text: String? = null)

/** Anything but an object that decodes is none — the sheet never sinks on it. */
object LastQuoteTolerant : KSerializer<LastQuote?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("LastQuote", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): LastQuote? {
        val json = decoder as? JsonDecoder ?: return null
        val obj = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(LastQuote.serializer(), obj) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: LastQuote?) = encoder.encodeNull()
}

/**
 * Ledger 237: the request's total as the quantities stand NOW — quantity × `askUnitPrice`, VAT by
 * `askVatRate`, one sum per currency in the rows' order, nothing converted. Null while nothing is chosen
 * or a chosen row has no price in the last quote: no total can be said then.
 */
fun buyAgainAskTotals(picked: List<Pair<BuyAgainRow, Double>>): List<Pair<String, Double>>? {
    if (picked.isEmpty()) return null
    val sums = LinkedHashMap<String, Double>()
    for ((row, qty) in picked) {
        val unit = row.askUnitPrice ?: return null
        val cur = row.askMoneyCurrency.orEmpty()
        sums[cur] = (sums[cur] ?: 0.0) + qty * unit * (1 + (row.askVatRate ?: 0.0) / 100)
    }
    return sums.map { (c, v) -> c to Math.round(v * 100) / 100.0 }
}

/** Ledger 236: the amount field one step on, never under 1; what cannot be read is left as typed (empty → 1). */
fun buyAgainStepped(typed: String, by: Int): String {
    val v = WorkisMoney.wire(typed).toDoubleOrNull() ?: return if (typed.isBlank()) WorkisMoney.field(1.0) else typed
    return WorkisMoney.field(maxOf(1.0, v + by))
}

/** `direct` read tolerantly: anything but an object, or an object that does not decode, is none. */
object BuyAgainDirectTolerant : KSerializer<BuyAgainDirect?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("BuyAgainDirect", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): BuyAgainDirect? {
        val json = decoder as? JsonDecoder ?: return null
        val obj = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(BuyAgainDirect.serializer(), obj) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: BuyAgainDirect?) = encoder.encodeNull()
}

/** `GET orders/{id}/buy-again/?line=` — `destination` is the need/match card's shape. */
@Serializable
data class BuyAgainOffer(
    val success: Boolean? = null,
    @Serializable(with = FlexString::class) val orderId: String? = null,
    val po: String? = null,
    val at: String? = null,
    @Serializable(with = BuyAgainRowsTolerant::class) val rows: List<BuyAgainRow>? = null,
    @Serializable(with = AskDestinationTolerant::class) val destination: AskDestination? = null,
    val newTitle: String? = null,
    /** Absent (an older server) → the sheet is what it was. */
    @Serializable(with = BuyAgainDirectTolerant::class) val direct: BuyAgainDirect? = null,
) {
    val canOrderNow: Boolean get() = direct?.can == true
    val canAskSeller: Boolean get() = direct?.ask == true
}

object BuyAgainRowsTolerant : KSerializer<List<BuyAgainRow>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("BuyAgainRows", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<BuyAgainRow>? {
        val json = decoder as? JsonDecoder ?: return null
        val arr = json.decodeJsonElement() as? JsonArray ?: return null
        return arr.mapNotNull { el ->
            runCatching { json.json.decodeFromJsonElement(BuyAgainRow.serializer(), el) }.getOrNull()
                ?.takeIf { !it.lineId.isNullOrEmpty() }
        }
    }
    override fun serialize(encoder: Encoder, value: List<BuyAgainRow>?) = encoder.encodeNull()
}

/**
 * `POST orders/{id}/buy-again/` → `{listId, title, listUrl, added, byName, refused[], message}`;
 * a refusal `{code, error}` (non-2xx). `message` already names every refused row.
 */
@Serializable
data class BuyAgainResult(
    val success: Boolean? = null,
    @Serializable(with = FlexString::class) val listId: String? = null,
    val title: String? = null,
    val message: String? = null,
    val error: String? = null,
    val code: String? = null,
)

/**
 * `POST orders/{id}/buy-again/order/` → `{orderIds[], listId, ordersUrl, message}`; a 409
 * `{code: direct|quantity|award, error}` — the sentence is printed as sent.
 */
@Serializable
data class BuyAgainOrdered(
    val success: Boolean? = null,
    val message: String? = null,
    val error: String? = null,
    val code: String? = null,
)

/** The ticked rows ordered at once: `{rows[{lineId, qty}]}`, `qty` as the wire's number text. */
internal fun buyAgainOrderBody(rows: List<Pair<String, String>>, fresh: Boolean = false): JsonObject =
    kotlinx.serialization.json.buildJsonObject {
        put("rows", JsonArray(rows.map { (id, qty) -> JsonObject(mapOf("lineId" to JsonPrimitive(id), "qty" to JsonPrimitive(qty))) }))
        // ledger 237: "Yeni fiyat iste" — nothing is signed, the quote always comes back
        if (fresh) put("fresh", JsonPrimitive(true))
    }

/** Exactly one of `into` / `newTitle`; `qty` as the wire's number text. */
internal fun buyAgainBody(rows: List<Pair<String, String>>, into: String?, newTitle: String): JsonObject =
    kotlinx.serialization.json.buildJsonObject {
        put("rows", JsonArray(rows.map { (id, qty) -> JsonObject(mapOf("lineId" to JsonPrimitive(id), "qty" to JsonPrimitive(qty))) }))
        if (into != null) put("into", JsonPrimitive(into)) else put("newTitle", JsonPrimitive(newTitle))
    }
