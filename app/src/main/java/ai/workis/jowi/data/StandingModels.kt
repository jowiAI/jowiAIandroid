package ai.workis.jowi.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate

/**
 * The quote form's part for a standing price permission (ledger 238; Django `standing_price.form`):
 * the sentence beside the switch, the last day that may be written, the per-order limit as a multiple
 * of the quoted quantity. The rule is the server's — the app only keeps the pickers inside what it said.
 */
@Serializable
data class StandingForm(
    val words: String? = null,
    val lastDay: String? = null,
    @Serializable(with = FlexInt::class) val times: Int? = null,
    @Serializable(with = FlexInt::class) val maxTimes: Int? = null,
) {
    val most: Int get() = maxOf(1, maxTimes ?: 3)
    /** What the stepper opens at: the server's `times`, kept inside 1 … `maxTimes`. */
    val opensAt: Int get() = minOf(maxOf(1, times ?: 3), most)

    /** Tomorrow … the server's last day (twelve months on when it says none); never ends before it starts. */
    fun range(today: LocalDate): Pair<LocalDate, LocalDate> {
        val first = today.plusDays(1)
        val last = lastDay?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() } ?: first.plusMonths(12)
        return first to maxOf(first, last)
    }

    /** The day the picker opens on: three months on, kept inside the range. */
    fun opensOn(today: LocalDate): LocalDate {
        val (first, last) = range(today)
        return today.plusMonths(3).coerceIn(first, last)
    }

    companion object {
        /** Anything but an object that decodes = no section. */
        fun from(el: JsonElement?): StandingForm? = (el as? JsonObject)?.let {
            runCatching { WorkisJson.decodeFromJsonElement(serializer(), it) }.getOrNull()
        }

        /** What rides on the quote when the seller ticked it; nothing otherwise. */
        fun body(on: Boolean, until: LocalDate, times: Int): Map<String, JsonElement> =
            if (!on) emptyMap() else mapOf(
                "standing" to JsonPrimitive(true), "standingUntil" to JsonPrimitive(until.toString()),
                "standingTimes" to JsonPrimitive(times),
            )
    }
}

/** A permission that stands now (`seller/standing/`). */
@Serializable
data class StandingPermission(
    @Serializable(with = FlexString::class) val quoteId: String? = null,
    val number: String? = null,
    val buyer: String? = null,
    val until: String? = null,
    val lines: List<StandingLine>? = null,
)

@Serializable
data class StandingLine(
    val sku: String? = null,
    val name: String? = null,
    @Serializable(with = FlexDouble::class) val unitPrice: Double? = null,
    val currency: String? = null,
    @Serializable(with = FlexDouble::class) val maxQty: Double? = null,
)

/** `GET seller/standing/` and the answer of `…/revoke/` (`permissions` + `message`; a refusal's `error`). */
@Serializable
data class StandingBoard(
    val success: Boolean? = null,
    val permissions: JsonElement? = null,
    val message: String? = null,
    val error: String? = null,
) {
    /** Row by row: one that does not decode or carries no `quoteId` is left out; not a list = null. */
    val rows: List<StandingPermission>? get() = (permissions as? JsonArray)?.mapNotNull { el ->
        runCatching { WorkisJson.decodeFromJsonElement(StandingPermission.serializer(), el) }.getOrNull()
            ?.takeIf { !it.quoteId.isNullOrEmpty() }
    }
}
