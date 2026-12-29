package ai.workis.jowi.data

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Ledger 196 (Django `services/load_said.py`, iOS `WorkisQuoteComposer.loadTerms`): the load the seller states on its
 * quote beside the packaging — the largest piece (width × length × height, metres), the total weight (kg) and the
 * number of parcels. All optional, never part of the Send guard; the server reads "1,20" too and judges the values
 * (a refusal is its 400 sentence).
 */
data class QuoteLoad(
    val pieceW: String = "",
    val pieceL: String = "",
    val pieceH: String = "",
    val weightKg: String = "",
    val packages: String = "",
) {
    /** Only the filled ones, trimmed and AS TYPED, under the wire's camelCase keys — they go inside `terms`. */
    fun terms(): Map<String, String> = buildMap {
        listOf("pieceW" to pieceW, "pieceL" to pieceL, "pieceH" to pieceH, "weightKg" to weightKg, "packages" to packages)
            .forEach { (k, v) -> v.trim().takeIf { it.isNotEmpty() }?.let { put(k, it) } }
    }

    companion object {
        /**
         * The draft's `terms` → the fields. The server echoes them as stored (`piece_w` …), the app's own spelling
         * (`pieceW` …) is read too; a number or a string, shown as it came. A key the draft lacks keeps [base]'s value.
         */
        fun fromDraft(terms: JsonObject, base: QuoteLoad = QuoteLoad()): QuoteLoad = QuoteLoad(
            pieceW = terms.said("piece_w", "pieceW") ?: base.pieceW,
            pieceL = terms.said("piece_l", "pieceL") ?: base.pieceL,
            pieceH = terms.said("piece_h", "pieceH") ?: base.pieceH,
            weightKg = terms.said("weight_kg", "weightKg") ?: base.weightKg,
            packages = terms.said("packages") ?: base.packages,
        )

        private fun JsonObject.said(vararg keys: String): String? {
            for (k in keys) {
                val v = this[k] as? JsonPrimitive ?: continue
                if (v is JsonNull) continue
                v.content.takeIf { it.isNotEmpty() }?.let { return it }
            }
            return null
        }
    }
}

/**
 * Ledger 267: what the quote form refuses BEFORE sending. The server drops in silence any line whose quantity or
 * unit price does not read above zero and then answers "pick one of your products" — the wrong thing named.
 */
object QuoteLineGuard {
    /** 100 % or more (or below 0) is not a discount: it would make a price of zero or below. Unreadable / empty = not judged here. */
    fun badDiscount(text: String?): Boolean {
        val pct = WorkisMoney.parse(text?.trim()) ?: return false
        return pct >= java.math.BigDecimal(100) || pct.signum() < 0
    }

    /** A priced line as it would leave (wire texts): its unit price or quantity does not read above zero. */
    fun badLine(unitPrice: String?, qty: String?): Boolean =
        (unitPrice?.toBigDecimalOrNull()?.signum() ?: 0) <= 0 || (qty?.toBigDecimalOrNull()?.signum() ?: 0) <= 0
}
