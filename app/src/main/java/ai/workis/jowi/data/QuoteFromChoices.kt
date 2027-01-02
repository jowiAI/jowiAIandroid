package ai.workis.jowi.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * "Kimden": a name several member firms fit is chosen among (ledger 243). The reading's `choices
 * [{said, firms[{key, name}]}]` are kept raw; a `key` arrives as text or as a number and is read as text.
 */
object QuoteFromChoices {
    data class Firm(val key: String, val name: String)

    private fun key(e: JsonElement?): String = (e as? JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content.orEmpty()

    /** Every firm to choose among, the server's order, a key once. Any other shape = none. */
    fun of(choices: JsonElement?): List<Firm> {
        val seen = HashSet<String>()
        val out = ArrayList<Firm>()
        for (c in (choices as? JsonArray).orEmpty()) {
            for (f in ((c as? JsonObject)?.get("firms") as? JsonArray).orEmpty()) {
                val o = f as? JsonObject ?: continue
                val k = key(o["key"])
                if (k.isNotEmpty() && seen.add(k)) out.add(Firm(k, (o["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()))
            }
        }
        return out
    }

    /**
     * The record that goes back on "Evet, böyle": as it came, plus the firms still on (`{key, name}`), five
     * firms at most in all, a key never twice; `only: true` only when the buyer said "yalnızca" and at least
     * one was added. With nothing to choose the record is untouched.
     */
    fun merged(record: JsonObject, choices: List<Firm>, unticked: Set<String>, saidOnly: Boolean): JsonObject {
        if (choices.isEmpty()) return record
        val firms = (record["firms"] as? JsonArray).orEmpty().toMutableList()
        val have = firms.mapNotNull { key((it as? JsonObject)?.get("key")).takeIf { k -> k.isNotEmpty() } }.toHashSet()
        var added = 0
        for (c in choices) {
            if (c.key in unticked || firms.size >= 5 || !have.add(c.key)) continue
            firms.add(buildJsonObject { put("key", c.key); put("name", c.name) }); added++
        }
        return JsonObject(record + ("firms" to JsonArray(firms)) + if (saidOnly && added > 0) mapOf("only" to JsonPrimitive(true)) else emptyMap())
    }
}

/**
 * Ledger 318: how many quotes a draft's request aims at — the stepper's number and its bounds, all the server's
 * (`quoteFrom.n`, `limits {nMin, nMax}`; no constant here). Null = not drawn: the list cannot be changed, a field
 * is missing or the bounds leave no room. `record` is what goes back, WHOLE: the new number with the firms and
 * "only them" as they came.
 */
data class QuoteCount(val n: Int, val min: Int, val max: Int) {
    companion object {
        private fun int(e: kotlinx.serialization.json.JsonElement?): Int? =
            (e as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content?.toIntOrNull()

        fun of(q: PLQuoteFrom?): QuoteCount? {
            if (q?.canChange != true) return null
            val lim = q.limits as? kotlinx.serialization.json.JsonObject ?: return null
            val lo = int(lim["nMin"]) ?: return null
            val hi = int(lim["nMax"]) ?: return null
            val n = int(q.n) ?: return null
            return if (lo < hi) QuoteCount(n, lo, hi) else null
        }

        fun record(q: PLQuoteFrom, n: Int): kotlinx.serialization.json.JsonObject = kotlinx.serialization.json.buildJsonObject {
            put("n", kotlinx.serialization.json.JsonPrimitive(n))
            put("firms", kotlinx.serialization.json.JsonArray((q.firms as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { f ->
                val o = f as? kotlinx.serialization.json.JsonObject ?: return@mapNotNull null
                val key = (o["key"] as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull } ?: return@mapNotNull null
                kotlinx.serialization.json.buildJsonObject {
                    put("key", kotlinx.serialization.json.JsonPrimitive(key.content)) // as text, as iOS sends it
                    put("name", kotlinx.serialization.json.JsonPrimitive((o["name"] as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content.orEmpty()))
                }
            }))
            put("only", kotlinx.serialization.json.JsonPrimitive((q.only as? kotlinx.serialization.json.JsonPrimitive)?.content == "true"))
        }
    }
}
