package ai.workis.jowi.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * A phone order on its card (ledger 310, Django `docs/ios_notes/2026-12-31_telefon_siparisi_karti.md`, rule
 * `workis/services/phone_order.py` › `card`): `order.phone`, null on every other order and for a carrier.
 * The buyer's three `can…` are a RIGHT, never a turn (`turn` is always false and is not read): no blue, no count.
 * The seller's `text` is the record of what the buyer did; `message` is the seller's own message, sent from
 * the seller's number. `url` is not opened by the app.
 */
data class PhoneCard(
    val state: String, val text: String,
    val canAccept: Boolean, val canDispute: Boolean, val canDeny: Boolean,
    val messageText: String, val whatsapp: String, val readyWarning: String,
) {
    /** The buyer still holds the right to answer. */
    val mine: Boolean get() = canAccept || canDispute || canDeny

    companion object {
        fun from(el: JsonElement?): PhoneCard? {
            val o = el as? JsonObject ?: return null
            fun JsonObject.word(k: String) = (this[k] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
            fun flag(k: String) = (o[k] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true
            val m = o["message"] as? JsonObject
            return PhoneCard(
                o.word("state"), o.word("text"), flag("canAccept"), flag("canDispute"), flag("canDeny"),
                m?.word("text").orEmpty(), m?.word("whatsapp").orEmpty(), o.word("readyWarning"),
            )
        }
    }
}

object PhoneCardTolerant : KSerializer<PhoneCard?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("PhoneCard", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): PhoneCard? = PhoneCard.from((decoder as? JsonDecoder)?.decodeJsonElement())
    override fun serialize(encoder: Encoder, value: PhoneCard?) = encoder.encodeNull()
}
