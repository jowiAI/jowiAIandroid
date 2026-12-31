package ai.workis.jowi.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

private fun JsonObject.word(k: String) = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content.orEmpty()

/** An order named by another record: its id and its number. */
data class OrderRef(val id: String, val po: String) {
    companion object {
        fun from(el: JsonElement?): OrderRef? {
            val o = el as? JsonObject ?: return null
            val id = o.word("id").takeIf { it.isNotEmpty() } ?: return null
            return OrderRef(id, o.word("po"))
        }
    }
}

/**
 * Where a list or an order came from (ledger 306, Django `docs/ios_notes/2026-12-31_koken_ve_kaynak_siparis.md`,
 * rule `workis/services/origin.py`): a field of its own — the app NEVER reads an origin out of a list's name.
 * `kind` request · phone · reorder · leftover; `text` is what is printed ("" for a plain request); `asked` = the
 * buyer asked with the last price and the seller has not sent yet → `waitsText` is printed after it.
 */
data class Origin(
    val kind: String, val text: String, val sourceOrder: OrderRef?, val parentListId: String, val asked: Boolean, val waitsText: String,
) {
    /** The one muted line: the origin's words, then what it waits for while asked. Empty = no line. */
    val line: String get() = listOf(text, if (asked) waitsText else "").filter { it.isNotEmpty() }.joinToString(" · ").takeIf { text.isNotEmpty() }.orEmpty()

    companion object {
        fun from(el: JsonElement?): Origin? {
            val o = el as? JsonObject ?: return null
            val asked = (o["asked"] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true
            return Origin(o.word("kind"), o.word("text"), OrderRef.from(o["sourceOrder"]), o.word("parentListId"), asked, o.word("waitsText"))
        }
    }
}

object OriginTolerant : KSerializer<Origin?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Origin", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): Origin? = Origin.from((decoder as? JsonDecoder)?.decodeJsonElement())
    override fun serialize(encoder: Encoder, value: Origin?) = encoder.encodeNull()
}

/** One repeat purchase made from an order (the buyer's seat): the list it lives on, the server's words, the orders born. */
data class Reorder(val listId: String, val at: String, val state: String, val text: String, val orders: List<OrderRef>)

object ReordersTolerant : KSerializer<List<Reorder>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Reorders", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<Reorder>? {
        val a = (decoder as? JsonDecoder)?.decodeJsonElement() as? JsonArray ?: return null
        return a.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val listId = o.word("listId").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            Reorder(listId, o.word("at"), o.word("state"), o.word("text"), (o["orders"] as? JsonArray).orEmpty().mapNotNull(OrderRef::from))
        }
    }
    override fun serialize(encoder: Encoder, value: List<Reorder>?) = encoder.encodeNull()
}
