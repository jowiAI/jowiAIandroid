package ai.workis.jowi.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/*
 * The phone order (ledger 202, iOS d13346d; Django `services/phone_order.py`, note
 * 2026-12-25_telefon_siparisi.md): a seller opens the order itself for a customer that ordered
 * by phone. The order is born on the seller's declaration; Workis writes to nobody — the seller
 * sends the order's link from its own number (`message`).
 *
 *   GET  seller/phone-order/  → may this seat open one (`can` / `why` / `code`), the earlier
 *                               customers, the seller's standard terms
 *   POST seller/phone-order/  → the order(s), the words and the link to send
 *   POST seller/phone-order/{orderId}/correct/
 *                             → the seller corrects a figure its customer called wrong at the
 *                               order's link, or says the figures stand (`fixes[]`, ledger 205)
 *
 * The app derives no rule: `can` is the server's word, every refusal is its sentence.
 */

private fun words(e: JsonElement?): String? =
    (e as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content

data class PhoneOrderCustomer(val key: String, val name: String?, val city: String?) {
    /** "Yıldız İnşaat · Antalya" */
    val line: String get() = listOfNotNull(name, city).filter { it.isNotEmpty() }.joinToString(" · ")
}

/**
 * The seller's standard terms — what an empty field is filled from, shown in the form so the seller
 * reads what it declares. The term keys arrive as the server keeps them (snake_case); the camelCase
 * spelling is read too. A whole number however it was written: 3, 3.0, "3".
 */
data class PhoneOrderStandard(
    val leadTimeDays: Int? = null,
    val vadeDays: Int? = null,
    val packaging: String? = null,
    val warrantyMonths: Int? = null,
    val returnsText: String? = null,
) {
    companion object {
        fun from(raw: JsonElement?): PhoneOrderStandard? {
            val o = raw as? JsonObject ?: return null
            val t = o["terms"] as? JsonObject
            return PhoneOrderStandard(
                leadTimeDays = flexInt(o["leadTimeDays"]),
                vadeDays = flexInt(o["vadeDays"]),
                packaging = words(t?.get("packaging")),
                warrantyMonths = flexInt(t?.get("warranty_months")) ?: flexInt(t?.get("warrantyMonths")),
                returnsText = words(t?.get("returns_text")) ?: words(t?.get("returnsText")),
            )
        }
    }
}

/** `GET seller/phone-order/` — `customers` and `standard` are kept raw and read tolerantly. */
@Serializable
data class PhoneOrderForm(
    @Serializable(with = FlexBool::class) val can: Boolean? = null,
    /** Why not — shown in the door's place when `can` is false. */
    val why: String? = null,
    val code: String? = null,
    val customers: JsonElement? = null,
    val standard: JsonElement? = null,
    /**
     * Ledger 205: the seller's phone orders whose buyer said "a price or a quantity is wrong" — each
     * waits for a correction or for "the figures are right". Sent whatever `can` says; kept raw, an
     * odd shape reads as none and never hides the door.
     */
    val fixes: JsonElement? = null,
) {
    /** The server's order; a fix without its order's id is skipped. */
    val pendingFixes: List<PhoneOrderFix>
        get() = (fixes as? JsonArray).orEmpty().mapNotNull { PhoneOrderFix.from(it) }
    /** The server's order; a row without a key is skipped. */
    val customerRows: List<PhoneOrderCustomer>
        get() = (customers as? JsonArray).orEmpty().mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val key = (o["key"] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            PhoneOrderCustomer(key, words(o["name"]), words(o["city"]))
        }
    val standardTerms: PhoneOrderStandard? get() = PhoneOrderStandard.from(standard)
}

/** An id however it was written ("…", 12); empty, null or anything else = none. */
private fun idText(e: JsonElement?): String? =
    (e as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.takeIf { it.isNotEmpty() }

data class PhoneOrderFixLine(
    val id: String, val name: String?, val sku: String?, val unit: String?, val qty: Double?, val unitPrice: Double?,
)

/** One phone order its buyer objected to (`fixes[]`); `note` is what the buyer wrote at the link. */
data class PhoneOrderFix(
    val orderId: String, val poNumber: String?, val buyer: String?, val currency: String?, val note: String?,
    val lines: List<PhoneOrderFixLine>,
) {
    /**
     * The lines whose typed amount or price differs from the order's — only these are sent, a line
     * not named keeps its figures. Empty = nothing was changed. An emptied or unreadable field is a
     * change: it is sent and the server refuses it in its own words.
     */
    fun changed(qty: Map<String, String>, price: Map<String, String>): List<JsonObject> = lines.mapNotNull { l ->
        val q = WorkisMoney.wire(qty[l.id].orEmpty())
        val p = WorkisMoney.wire(price[l.id].orEmpty())
        val sameQty = q.toDoubleOrNull()?.let { kotlin.math.abs(it - (l.qty ?: 0.0)) < 0.00001 } ?: false
        val samePrice = p.toDoubleOrNull()?.let { kotlin.math.abs(it - (l.unitPrice ?: 0.0)) < 0.00001 } ?: false
        if (sameQty && samePrice) null
        else JsonObject(mapOf("id" to JsonPrimitive(l.id), "qty" to JsonPrimitive(q), "unitPrice" to JsonPrimitive(p)))
    }

    companion object {
        fun from(raw: JsonElement?): PhoneOrderFix? {
            val o = raw as? JsonObject ?: return null
            val orderId = idText(o["orderId"]) ?: return null
            val lines = (o["lines"] as? JsonArray).orEmpty().mapNotNull { el ->
                val l = el as? JsonObject ?: return@mapNotNull null
                val id = idText(l["id"]) ?: return@mapNotNull null
                PhoneOrderFixLine(id, words(l["name"]), idText(l["sku"]), words(l["unit"]), flexDouble(l["qty"]), flexDouble(l["unitPrice"]))
            }
            return PhoneOrderFix(orderId, idText(o["poNumber"]), words(o["buyer"]), words(o["currency"]), words(o["note"]), lines)
        }

        /** `lines` empty = "the figures are right"; the note goes trimmed, written or not. */
        fun body(lines: List<JsonObject>, note: String): JsonObject =
            JsonObject(mapOf("lines" to JsonArray(lines), "note" to JsonPrimitive(note.trim())))
    }
}

/** `POST seller/phone-order/{orderId}/correct/` — `said` is printed as sent; a refusal: `{code, error}` (400 / 409 / 404). */
@Serializable
data class PhoneOrderCorrected(val success: Boolean? = null, val said: String? = null, val error: String? = null)

/** The buyer's invoice facts, for a firm that is not an earlier customer. */
data class PhoneOrderFacts(
    val company: String = "", val taxNumber: String = "", val taxOffice: String = "", val address: String = "",
    val district: String = "", val city: String = "", val phone: String = "", val email: String = "",
) {
    /** Everything but the e-mail address is required (the invoice is issued with them). */
    val complete: Boolean
        get() = listOf(company, taxNumber, taxOffice, address, district, city, phone).all { it.isNotBlank() }
    val body: JsonObject
        get() = JsonObject(
            listOf(
                "company" to company, "taxNumber" to taxNumber, "taxOffice" to taxOffice, "address" to address,
                "district" to district, "city" to city, "phone" to phone, "email" to email,
            ).associate { (k, v) -> k to JsonPrimitive(v.trim()) },
        )
}

data class PhoneOrderLine(val sku: String, val name: String, val currency: String?, val qty: String = "1", val price: String = "") {
    val priced: Boolean get() = qty.isNotBlank() && price.isNotBlank()
}

/** What the seller declares (`POST seller/phone-order/`). */
data class PhoneOrderDraft(
    /** "" = not chosen yet · [NEW_FIRM] · an earlier customer's key ("b:…"). */
    val customer: String = "",
    val facts: PhoneOrderFacts = PhoneOrderFacts(),
    val lines: List<PhoneOrderLine> = emptyList(),
    val leadTime: String = "",
    val vade: Int = 0,
    val packaging: String = "",
    val warrantyMonths: String = "",
    val returnsText: String = "",
    val note: String = "",
) {
    /**
     * A buyer is named and every line has its amount and its price. The TERMS are not checked here:
     * an empty one is filled from the standard terms by the server, which says what is still missing.
     */
    val ready: Boolean
        get() = lines.isNotEmpty() && lines.all { it.priced } && when (customer) {
            "" -> false
            NEW_FIRM -> facts.complete
            else -> true
        }

    /**
     * Numbers travel as wire text (the dot); an empty term is not sent at all, so the standard one
     * stands. The delivery mode is never sent — it is always the seller's.
     */
    val body: JsonObject
        get() = buildJsonObject {
            fun whole(v: String): JsonPrimitive = v.toIntOrNull()?.let { JsonPrimitive(it) } ?: JsonPrimitive(v)
            put("buyer", if (customer == NEW_FIRM) facts.body else JsonObject(mapOf("key" to JsonPrimitive(customer))))
            put("lines", JsonArray(lines.map {
                JsonObject(mapOf(
                    "sku" to JsonPrimitive(it.sku),
                    "qty" to JsonPrimitive(WorkisMoney.wire(it.qty)),
                    "unitPrice" to JsonPrimitive(WorkisMoney.wire(it.price)),
                ))
            }))
            put("vadeDays", JsonPrimitive(vade))
            put("note", JsonPrimitive(note.trim()))
            leadTime.trim().takeIf { it.isNotEmpty() }?.let { put("leadTimeDays", whole(it)) }
            val terms = buildJsonObject {
                packaging.trim().takeIf { it.isNotEmpty() }?.let { put("packaging", JsonPrimitive(it)) }
                warrantyMonths.trim().takeIf { it.isNotEmpty() }?.let { put("warrantyMonths", whole(it)) }
                returnsText.trim().takeIf { it.isNotEmpty() }?.let { put("returnsText", JsonPrimitive(it)) }
            }
            if (terms.isNotEmpty()) put("terms", terms)
        }

    companion object {
        const val NEW_FIRM = "new"

        /** The form as the seller's standard terms open it; with no earlier customer it opens on the new firm. */
        fun opening(s: PhoneOrderStandard?, customers: List<PhoneOrderCustomer>) = PhoneOrderDraft(
            customer = if (customers.isEmpty()) NEW_FIRM else "",
            leadTime = s?.leadTimeDays?.toString().orEmpty(),
            vade = s?.vadeDays ?: 0,
            packaging = s?.packaging.orEmpty(),
            warrantyMonths = s?.warrantyMonths?.toString().orEmpty(),
            returnsText = s?.returnsText.orEmpty(),
        )

        /** The usual terms, plus the seller's standard one when it is none of them. */
        fun vadeChoices(current: Int): List<Int> {
            val usual = listOf(30, 45, 60, 90)
            return if (current > 0 && current !in usual) (usual + current).sorted() else usual
        }
    }
}

@Serializable
data class PhoneOrderBuyer(val name: String? = null, @Serializable(with = FlexBool::class) val born: Boolean? = null)

@Serializable
data class PhoneOrderMessage(val text: String? = null, val url: String? = null, val whatsapp: String? = null)

/** The order as it was opened — the words and the link the SELLER sends. A refusal: `{code, error}` (409 / 400). */
@Serializable
data class PhoneOrderOpened(
    val success: Boolean? = null,
    val poNumbers: List<String?>? = null,
    val buyer: PhoneOrderBuyer? = null,
    /** false = the order is open but its contract is not in force yet (the term cards are walked). */
    @Serializable(with = FlexBool::class) val signed: Boolean? = null,
    val message: PhoneOrderMessage? = null,
    /** The server's sentence for the result. */
    val said: String? = null,
    val error: String? = null,
)

/** `GET seller/offers/` — the seller's own published products; the price is without VAT. */
@Serializable
data class SellerOffer(
    @Serializable(with = FlexString::class) val sku: String? = null,
    val name: String? = null,
    @Serializable(with = FlexDouble::class) val price: Double? = null,
    val currency: String? = null,
)

@Serializable
data class SellerOffers(val offers: List<SellerOffer>? = null)
