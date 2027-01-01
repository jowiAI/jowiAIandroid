package ai.workis.jowi.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/*
 * "Tedarikçilerim" (ledgers 308 / 309; Django docs/ios_notes/2026-12-31_tedarikcilerim_api_bicimi.md): the buyer's
 * own list of firms. The firm's record is shared and single; the BOND (this buyer's list, its e-mail / phone / note
 * for the firm) is the buyer's own. Every door answers a raw JsonObject and is read by hand here — an odd shape
 * drops a field, never the page.
 */

/**
 * The firms a sentence named that are not on the buyer's list (ledger 312): `notInList[{name, action {kind:
 * "addSupplier", name}}]` on Jowi's answer and on a `quote-from` reading — no firm is born of a sentence, each
 * name is a door to "Tedarikçi ekle". An odd entry is skipped, a name once; any other shape = none.
 */
object NotInList {
    fun names(el: JsonElement?): List<String> =
        (el as? JsonArray).orEmpty().mapNotNull { ((it as? JsonObject)?.get("name") as? JsonPrimitive)?.takeIf { n -> n.isString }?.content?.trim()?.takeIf { n -> n.isNotEmpty() } }.distinct()
}

private fun JsonObject.word(k: String): String = (this[k] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
private fun JsonObject.flag(k: String): Boolean? = (this[k] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull
private fun JsonObject.obj(k: String): JsonObject? = this[k] as? JsonObject
/** A key as text or as a number ("23" | 23 | "vp:…"). */
private fun JsonObject.key(k: String): String = (this[k] as? JsonPrimitive)?.content.orEmpty()

data class Supplier(
    val key: String, val name: String, val legal: String, val taxNumber: String, val taxOffice: String,
    val email: String, val phone: String, val note: String,
    /** `plate` · `invoice` · `missing` · `member` — never a label; `docText` / `docShort` are printed. */
    val docState: String, val docText: String, val docShort: String,
    val canAsk: Boolean, val why: String,
    /** Where the buyer's LAST request to the firm stands, as the server says it. */
    val lastText: String, val lastShort: String,
    /** "4 sipariş · son 28.12", "" when none. */
    val ordersText: String,
    /** Only for a firm that is not a member; opened as sent. */
    val whatsapp: String,
) {
    val title: String get() = name.ifEmpty { legal }
    /** A member's requests go to its panel: no address is written for it. */
    val member: Boolean get() = docState == "member"
    val wantsPlate: Boolean get() = docState == "invoice" || docState == "missing"
    /** The row's ONE line: the orders given, else where the last request stands, else what the record lacks. */
    val under: String get() = listOf(ordersText, lastText, docText).firstOrNull { it.isNotEmpty() }.orEmpty()
    /** The row's label at the right: what the record lacks, else the last request's word. */
    val short: String get() = listOf(docShort, lastShort).firstOrNull { it.isNotEmpty() }.orEmpty()
    /** The row's lines under the name. */
    val rowLines: List<String> get() = listOf(under, if (canAsk) "" else why).filter { it.isNotEmpty() }
    /** The firm's own page prints every sentence. */
    val sentences: List<String> get() = listOf(ordersText, lastText, docText, if (canAsk) "" else why).filter { it.isNotEmpty() }

    companion object {
        fun from(e: JsonElement?): Supplier? {
            val o = e as? JsonObject ?: return null
            val key = o.key("key").takeIf { it.isNotEmpty() } ?: return null
            val doc = o.obj("doc"); val last = o.obj("last")
            return Supplier(
                key, o.word("name"), o.word("legal"), o.key("taxNumber"), o.word("taxOffice"),
                o.word("email"), o.word("phone"), o.word("note"),
                doc?.word("state").orEmpty(), doc?.word("text").orEmpty(), doc?.word("short").orEmpty(),
                o.flag("canAsk") ?: true, o.word("why"),
                last?.word("text").orEmpty(), last?.word("short").orEmpty(),
                o.obj("orders")?.word("text").orEmpty(),
                o.obj("message")?.word("whatsapp").orEmpty(),
            )
        }
    }
}

/** `GET suppliers/` → the rows in the server's order and the firm-wide default. */
data class SupplierBook(val rows: List<Supplier>, val only: Boolean) {
    companion object {
        fun from(o: JsonObject): SupplierBook = SupplierBook(
            (o["suppliers"] as? JsonArray).orEmpty().mapNotNull { Supplier.from(it) },
            o.obj("default")?.flag("only") ?: false,
        )
    }
}

/** What a write answers: the row as it now stands and the server's sentence. */
data class SupplierReply(val supplier: Supplier?, val notice: String) {
    companion object {
        fun from(o: JsonObject): SupplierReply = SupplierReply(Supplier.from(o["supplier"]), o.word("notice"))
    }
}

/**
 * The plate read BEFORE the save (`POST suppliers/read-plate/`): what stands on it, whether a record is held under
 * that number, and `reading` — the server's signed reading, sent back at the save in place of the file.
 */
data class PlateReading(
    val company: String, val taxNumber: String, val taxOffice: String,
    val held: Boolean, val listed: Boolean, val name: String, val reading: String,
) {
    companion object {
        /** No `reading` = no reading: the older save with the file stands. */
        fun from(o: JsonObject): PlateReading? {
            val reading = o.word("reading").takeIf { it.isNotEmpty() } ?: return null
            return PlateReading(o.word("company"), o.key("taxNumber"), o.word("taxOffice"), o.flag("held") ?: false, o.flag("listed") ?: false, o.word("name"), reading)
        }
    }
}

/** A firm on record, found by its tax number (exact) or — members only — by its name. */
data class SupplierHit(val key: String, val name: String, val listed: Boolean, val canAdd: Boolean) {
    /** A tap joins it only when the server says so and it is not on the list already. */
    val joins: Boolean get() = canAdd && !listed && key.isNotEmpty()

    companion object {
        fun rows(o: JsonObject): List<SupplierHit> = (o["firms"] as? JsonArray).orEmpty().mapNotNull {
            val f = it as? JsonObject ?: return@mapNotNull null
            SupplierHit(f.key("key"), f.word("name"), f.flag("listed") ?: false, f.flag("canAdd") ?: false)
        }
    }
}

object SupplierBodies {
    /** The search: ten or eleven digits and nothing else = a tax number, anything else = a name. */
    fun lookup(typed: String): JsonObject {
        val t = typed.trim()
        val number = t.all { it.isDigit() } && (t.length == 10 || t.length == 11)
        return jsonBody(if (number) "taxNumber" to t else "name" to t)
    }

    /** The buyer's own words for the firm ride along only when written. */
    private fun own(email: String, phone: String, note: String): Array<Pair<String, Any?>> = arrayOf(
        "email" to email.trim().takeIf { it.isNotEmpty() }, "phone" to phone.trim().takeIf { it.isNotEmpty() }, "note" to note.takeIf { it.isNotBlank() },
    )

    /** The save of a plate already read: the signed reading, never the file again, never the app's own words. */
    fun byReading(reading: String, email: String, phone: String, note: String): JsonObject =
        jsonBody("reading" to reading, *own(email, phone, note))

    /** An invoice's facts — no file is sent or kept. */
    fun byInvoice(company: String, taxNumber: String, taxOffice: String, invoiceNo: String, email: String, phone: String, note: String): JsonObject =
        jsonBody(
            "invoice" to jsonBody("company" to company.trim(), "taxNumber" to taxNumber.trim(), "taxOffice" to taxOffice.trim(), "invoiceNo" to invoiceNo.trim()),
            *own(email, phone, note),
        )

    /** The multipart save's text fields (the plate is its own part). */
    fun fields(email: String, phone: String, note: String): Map<String, String> =
        own(email, phone, note).mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
}

/** A door's 2xx that still says no (`success: false`) is a refusal with its sentence. */
fun supplierRefusal(o: JsonObject): String? =
    if (o.flag("success") == false) o.word("error").ifEmpty { o.word("message") } else null
