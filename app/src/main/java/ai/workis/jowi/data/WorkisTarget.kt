package ai.workis.jowi.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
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
 * Where a waiting row leads (ledger 299, Django `docs/ios_notes/2026-12-31_hedef_alani_target.md`,
 * one rule file `workis/services/target.py`): the server names the job and the step where the move
 * is made. The app never derives the place from a state code, a card kind or a sentence.
 *
 * kind  order (the order's page) · list (the list page) · request (the SELLER's invitation)
 *       · jowi (a message of the firm's Jowi history)
 * step  order: terms · contract · payment · cargo · accept · account
 *       list / request: list · request · quotes · orders
 *       "" = the page opens, no step is chosen
 */
@Serializable(with = WorkisTargetTolerant::class)
data class WorkisTarget(
    val kind: String = "",
    val id: String = "",
    val step: String = "",
    val job: String = "",
    val lineId: String = "",
) {
    /** A page of this app stands behind the target. A `jowi` target is a message on the Jowi tab —
     *  a tab, not a page that is opened over another; its row is answered where it stands. */
    val opens: Boolean get() = id.isNotEmpty() && (kind == "order" || kind == "list" || kind == "request")

    companion object {
        /** Lenient: an odd field never costs the row that carries it; anything but an object = none. */
        fun from(el: JsonElement?): WorkisTarget? {
            val o = el as? JsonObject ?: return null
            fun word(key: String) = (o[key] as? JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content.orEmpty()
            return WorkisTarget(word("kind"), word("id"), word("step"), word("job"), word("lineId"))
        }
    }
}

object WorkisTargetTolerant : KSerializer<WorkisTarget?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("WorkisTarget", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): WorkisTarget? {
        val json = decoder as? JsonDecoder ?: return null
        return WorkisTarget.from(json.decodeJsonElement())
    }
    override fun serialize(encoder: Encoder, value: WorkisTarget?) = encoder.encodeNull()
}

/** `turn` beside a target: a real bool, or absent — any other shape reads as absent. */
object TurnTolerant : KSerializer<Boolean?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Turn", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): Boolean? {
        val json = decoder as? JsonDecoder ?: return null
        return (json.decodeJsonElement() as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull
    }
    override fun serialize(encoder: Encoder, value: Boolean?) = encoder.encodeNull()
}

/** Ledger 317: where an Onaylar row leads — its `target` when that opens a page, else the order itself from the row's `orderId`; neither = no door. */
object ApDoor {
    fun place(target: WorkisTarget?, orderId: String?): WorkisTarget? =
        target?.takeIf { it.opens } ?: orderId?.takeIf { it.isNotEmpty() }?.let { WorkisTarget(kind = "order", id = it) }
}

/**
 * Ledger 319: every order-bound row of `approvals/` as ONE group of doors, in the old sections' order (fund · overdue ·
 * inspection · objection · returnDecision · warranty · returnOffer). Drawn so only when EVERY row carries a `text`
 * (`sentences`); an older server keeps ledger 317's sections.
 */
data class ApDoorRow(val id: String, val text: String, val po: String, val name: String, val stepLabel: String, val turn: Boolean?, val place: WorkisTarget?) {
    companion object {
        fun of(d: Approvals): List<ApDoorRow> = buildList {
            d.fund.orEmpty().filter { it.canFund != false }.forEach {
                add(ApDoorRow("fund." + it.orderId.orEmpty(), it.text.orEmpty(), it.po.orEmpty(), "", it.stepLabel.orEmpty(), it.turn, ApDoor.place(it.target, it.orderId)))
            }
            d.overdue.orEmpty().forEach {
                add(ApDoorRow("overdue." + it.orderId.orEmpty(), it.text.orEmpty(), it.po.orEmpty(), "", it.stepLabel.orEmpty(), it.turn, ApDoor.place(it.target, it.orderId)))
            }
            listOf("inspection" to d.inspection, "objection" to d.objection, "returnDecision" to d.returnDecision, "warranty" to d.warranty, "returnOffer" to d.returnOffer).forEach { (kind, rows) ->
                rows.orEmpty().forEach {
                    add(ApDoorRow(kind + "." + it.lineId.orEmpty(), it.text.orEmpty(), it.po.orEmpty(), it.name.orEmpty(), it.stepLabel.orEmpty(), it.turn, ApDoor.place(it.target, it.orderId)))
                }
            }
        }

        /** The rows when the one group is drawn; null = the sections by kind. */
        fun sentences(d: Approvals): List<ApDoorRow>? = of(d).takeIf { rows -> rows.isNotEmpty() && rows.all { it.text.isNotBlank() } }
    }
}
