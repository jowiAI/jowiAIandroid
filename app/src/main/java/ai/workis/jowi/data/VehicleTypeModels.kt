package ai.workis.jowi.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import java.util.Locale

/**
 * Konsol › Kargo › Araç tipleri (ledger 195, iOS f63238e; Django `services/vehicles.py`):
 * `GET|POST console/cargo/vehicle-types/`. The ONE vehicle table under the coordinator's hand — a
 * carrier chooses its vehicle's type from these rows. A type is never deleted: it is closed and can
 * be opened again. Who may write is `canWrite` (never the role). A POST's 2xx answers `{success,
 * types}` (no `classes` / `canWrite` — the page keeps the ones it read).
 */
@Serializable
data class ConsoleVehicleTypes(
    val success: Boolean? = null,
    val types: List<ConsoleVehicleType>? = null,
    /** The load classes a type may be counted as (`motosiklet`, `panelvan`, `kamyonet`, `kamyon`). */
    @Serializable(with = StringsTolerant::class) val classes: List<String>? = null,
    val canWrite: Boolean? = null,
)

/** One type: measures in metres (a number or null), `measures` / `door` the server's ready words ("" without). */
@Serializable
data class ConsoleVehicleType(
    @Serializable(with = FlexString::class) val key: String? = null,
    val tr: String? = null,
    val en: String? = null,
    /** The name in the reader's language. */
    val label: String? = null,
    val klass: String? = null,
    /** false = a closed type. */
    @Serializable(with = FlexBool::class) val on: Boolean? = null,
    /** Its place in the list, 1 = first. */
    @Serializable(with = FlexInt::class) val pos: Int? = null,
    @Serializable(with = FlexDouble::class) val w: Double? = null,
    @Serializable(with = FlexDouble::class) val l: Double? = null,
    @Serializable(with = FlexDouble::class) val h: Double? = null,
    @Serializable(with = FlexDouble::class) val dw: Double? = null,
    @Serializable(with = FlexDouble::class) val dh: Double? = null,
    val measures: String? = null,
    val door: String? = null,
    @Serializable(with = FlexDouble::class) val volume: Double? = null,
) {
    val open: Boolean get() = on != false

    /** The row's name: `label`, else `tr`, else the key. */
    val name: String get() = label?.takeIf { it.isNotEmpty() } ?: tr?.takeIf { it.isNotEmpty() } ?: key.orEmpty()

    /** The line under the name: `measures` and (non-empty) "<doorWord> <door>", joined with " · ", as sent. */
    fun sizes(doorWord: String): String =
        listOfNotNull(measures?.takeIf { it.isNotEmpty() }, door?.takeIf { it.isNotEmpty() }?.let { "$doorWord $it" })
            .joinToString(" · ")

    /** "2.69 m³" — iOS's `String(format: "%.2f m³")`, a point whatever the language; null without a volume. */
    val volumeText: String? get() = volume?.let { String.format(Locale.ROOT, "%.2f m³", it) }

    companion object {
        /** A measure seeds its field with two decimals the way iOS does (`%.2f`, a point); none = "". */
        fun seed(d: Double?): String = d?.let { String.format(Locale.ROOT, "%.2f", it) } ?: ""

        /** The last place a type can take: the count for a correction, one more for a new type (never below 1). */
        fun places(count: Int, isNew: Boolean): Int = maxOf(1, if (isNew) count + 1 else count)

        /** Where the place stepper starts: a new type at the end, a correction at its own place (clamped). */
        fun initialPos(type: ConsoleVehicleType?, count: Int): Int {
            val last = places(count, type == null)
            return if (type == null) last else (type.pos ?: 1).coerceIn(1, last)
        }

        /**
         * The body of a save: no `key` = a new type. Names trimmed; the measures go AS TYPED (trimmed — the
         * server reads "1,40"); an empty one is "" and says "no measure".
         */
        fun body(
            key: String?, tr: String, en: String, klass: String, pos: Int,
            w: String, l: String, h: String, dw: String, dh: String,
        ): JsonObject = jsonBody(
            "key" to key?.takeIf { it.isNotEmpty() },
            "tr" to tr.trim(), "en" to en.trim(), "klass" to klass, "pos" to pos,
            "w" to w.trim(), "l" to l.trim(), "h" to h.trim(), "dw" to dw.trim(), "dh" to dh.trim(),
        )

        /** Close a type or open it again. */
        fun openBody(key: String, on: Boolean): JsonObject = jsonBody("key" to key, "on" to on)
    }
}
