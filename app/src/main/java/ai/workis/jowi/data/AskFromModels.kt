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

/**
 * Firms per product (ledger 302, Django `docs/ios_notes/2026-12-31_urun_basina_firma_api_bicimi.md`): whom ONE
 * row of a list is asked of. The list's "Kimden" is the default; a row may keep its own record (`own`). Every
 * state and reason is the server's — the app ticks and sends keys, nothing else. An older server sends none of it.
 */
data class AskFromFirm(
    /** `"<partner id>"` or `"vp:<record>"` — sent back as it came. */
    val key: String,
    val name: String,
    /** The buyer's own firm (named on the list) vs. one Jowi found for the row. */
    val mine: Boolean,
    val ticked: Boolean,
    /** Its catalogue carries the row; false + ticked = asked as written. */
    val carries: Boolean,
    val note: String,
    /** platform · email — the road the request takes, not a membership word. */
    val channel: String,
    val canAsk: Boolean,
    val why: String,
    /** "" on a draft; then waiting · quoted · declined · notAsked — `stateText` is what is printed. */
    val state: String,
    val stateText: String,
)

data class AskFrom(val own: Boolean, val firms: List<AskFromFirm>) {
    val ticked: List<AskFromFirm> get() = firms.filter { it.ticked }

    companion object {
        /** Lenient: anything but an object = none; a firm without a key is dropped, never the row. */
        fun from(el: JsonElement?): AskFrom? {
            val o = el as? JsonObject ?: return null
            fun JsonObject.word(k: String) = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content.orEmpty()
            fun JsonObject.flag(k: String, absent: Boolean) = (this[k] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull ?: absent
            val firms = (o["firms"] as? JsonArray).orEmpty().mapNotNull { f ->
                val j = f as? JsonObject ?: return@mapNotNull null
                val key = j.word("key").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                AskFromFirm(
                    key, j.word("name"), j.flag("mine", false), j.flag("ticked", false),
                    // not said = nothing to warn about: the firm carries the row and can be asked
                    j.flag("carries", true), j.word("note"), j.word("channel"), j.flag("canAsk", true), j.word("why"),
                    j.word("state"), j.word("stateText"),
                )
            }
            return AskFrom(o.flag("own", false), firms)
        }
    }
}

object AskFromTolerant : KSerializer<AskFrom?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("AskFrom", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): AskFrom? = AskFrom.from((decoder as? JsonDecoder)?.decodeJsonElement())
    override fun serialize(encoder: Encoder, value: AskFrom?) = encoder.encodeNull()
}

/**
 * `sendSummary` (ledgers 302 / 307): what the send will do in the server's sentence (`text`), whether it can go
 * (`ready`; absent = not said) and, while it cannot, what it still waits for (`blockers[].text`, as sent).
 */
data class SendSummary(val text: String, val ready: Boolean?, val blockers: List<String>) {
    /** Not ready, as the server says it. Absent = the older fields decide, the button stays open. */
    val blocked: Boolean get() = ready == false
    /** The foot's lines: the blockers while blocked and any are named, else the sentence. */
    val lines: List<String> get() = blockers.takeIf { blocked && it.isNotEmpty() } ?: listOf(text).filter { it.isNotEmpty() }
}

object SendSummaryTolerant : KSerializer<SendSummary?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("SendSummary", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): SendSummary? {
        val o = (decoder as? JsonDecoder)?.decodeJsonElement() as? JsonObject ?: return null
        fun JsonObject.text() = (this["text"] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
        val ready = (o["ready"] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull
        val blockers = (o["blockers"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.text()?.takeIf { w -> w.isNotEmpty() } }
        return SendSummary(o.text(), ready, blockers)
    }
    override fun serialize(encoder: Encoder, value: SendSummary?) = encoder.encodeNull()
}

/** `matrix.rows[].asked[]`: real bools in the sellers' order; anything else at a place = not said (null). */
object AskedTolerant : KSerializer<List<Boolean?>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Asked", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<Boolean?>? {
        val a = (decoder as? JsonDecoder)?.decodeJsonElement() as? JsonArray ?: return null
        return a.map { (it as? JsonPrimitive)?.takeIf { p -> !p.isString }?.booleanOrNull }
    }
    override fun serialize(encoder: Encoder, value: List<Boolean?>?) = encoder.encodeNull()
}

/** `matrix.rows[].emptyText[]` (ledger 303): the empty cell's words in the sellers' order, "" where a price stands;
 *  anything but text at a place = not said. The app never derives the word from `asked` and `state`. */
object EmptyTextTolerant : KSerializer<List<String>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("EmptyText", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<String>? {
        val a = (decoder as? JsonDecoder)?.decodeJsonElement() as? JsonArray ?: return null
        return a.map { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content.orEmpty() }
    }
    override fun serialize(encoder: Encoder, value: List<String>?) = encoder.encodeNull()
}
