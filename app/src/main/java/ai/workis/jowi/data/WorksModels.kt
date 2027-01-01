package ai.workis.jowi.data

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/**
 * Alımlar / Satışlar in one reading (ledger 314, Django `docs/ios_notes/2027-01-01_alimlar_satislar_api_bicimi.md`,
 * rule `workis/services/works.py`): `GET works/?side=buy|sell&segment=&offset=&limit=` gathers the buyer's lists, the
 * order cards and the seller's quote requests into one page of cards. A card's words, strip and `target` are the
 * server's; the app prints them and derives nothing. Read by hand: an odd card is skipped, never the page.
 */
data class Work(
    val kind: String, // list · order · request
    val id: String,
    val title: String,
    val subtitle: String,
    /** "Taslak" · "Geri çekildi" · "Kaybedildi" · "Teklif verilmedi" · "" */
    val label: String,
    val originText: String,
    val steps: List<OrderStep>,
    val next: OrderNext?,
    /** The band's first word as sent ("Sizde"); "" = the catalogue's word for `next.who`. */
    val whoLabel: String,
    /** The order's own card (an `order` kind only) — the phone block reads it. */
    val order: PartnerOrder?,
    /** The `lists/` row as it is (a `list` kind only, ledger 315) — its swipes and copy row are drawn from `can…`. */
    val list: PurchaseListRow? = null,
) {
    val key: String get() = "$kind:$id"

    /** Where the card itself opens: its own page, at no particular step. */
    val door: WorkisTarget get() = WorkisTarget(kind = kind, id = id)

    /** Where the band leads: the server's target when a page stands behind it, else the card's own page. */
    val nextDoor: WorkisTarget get() = next?.target?.takeIf { it.opens } ?: door

    companion object {
        fun from(el: JsonElement?): Work? {
            val o = el as? JsonObject ?: return null
            val kind = o.word("kind")
            val id = o.word("id")
            if (kind.isEmpty() || id.isEmpty()) return null
            val nextEl = o["next"] as? JsonObject
            return Work(
                kind, id, o.word("title"), o.word("subtitle"), o.word("label"),
                (o["origin"] as? JsonObject)?.word("text").orEmpty(),
                (o["steps"] as? JsonArray)?.let { runCatching { WorkisJson.decodeFromJsonElement(ListSerializer(OrderStep.serializer()), it) }.getOrNull() }.orEmpty(),
                nextEl?.let { runCatching { WorkisJson.decodeFromJsonElement(OrderNext.serializer(), it) }.getOrNull() },
                nextEl?.word("whoLabel").orEmpty(),
                (o["order"] as? JsonObject)?.let { runCatching { WorkisJson.decodeFromJsonElement(PartnerOrder.serializer(), it) }.getOrNull() },
                (o["list"] as? JsonObject)?.let { runCatching { WorkisJson.decodeFromJsonElement(PurchaseListRow.serializer(), it) }.getOrNull() },
            )
        }
    }
}

data class WorksSegment(val key: String, val label: String, val count: Int) {
    /** "Teklifte · 8" — the server's word, the count only above zero. */
    val word: String get() = (label.ifEmpty { key }) + if (count > 0) " · $count" else ""
}

data class WorksPage(val segment: String, val segments: List<WorksSegment>, val items: List<Work>, val nextOffset: Int?) {
    /** The Panel door's words (ledger 315): the two OPEN segments in the server's labels, "Teklifte 8 · Siparişte 11"; a segment at 0 is left out, nothing open = null. */
    val doorLine: String?
        get() = segments.filter { it.key != "done" && it.count > 0 }.joinToString(" · ") { it.label.ifEmpty { it.key } + " " + it.count }.ifEmpty { null }

    companion object {
        fun from(o: JsonObject): WorksPage = WorksPage(
            o.word("segment"),
            (o["segments"] as? JsonArray).orEmpty().mapNotNull { e ->
                val s = e as? JsonObject ?: return@mapNotNull null
                val key = s.word("key").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                WorksSegment(key, s.word("label"), (s["count"] as? JsonPrimitive)?.intOrNull ?: 0)
            },
            (o["items"] as? JsonArray).orEmpty().mapNotNull(Work::from),
            (o["nextOffset"] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.intOrNull,
        )
    }
}

private fun JsonObject.word(k: String): String = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content.orEmpty()
