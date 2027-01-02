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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Console payloads — every field nullable (optional-decode discipline:
// several fields ship after the client; a deploy lights them up).

/** Accepts both 121 and "121" — the live API emits numeric ids. */
object FlexString : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        val json = decoder as? JsonDecoder ?: return decoder.decodeString()
        val el = json.decodeJsonElement()
        return (el as? JsonPrimitive)?.content ?: el.toString()
    }

    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)
}

/** An int that may arrive as 12, 12.0 or "12"; any other shape (object, array, words) reads null — the field blanks, never the page. */
object FlexInt : KSerializer<Int?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexInt", PrimitiveKind.INT)
    override fun deserialize(decoder: Decoder): Int? {
        val json = decoder as? JsonDecoder ?: return decoder.decodeInt()
        return flexInt(json.decodeJsonElement())
    }
    override fun serialize(encoder: Encoder, value: Int?) {
        if (value == null) encoder.encodeNull() else encoder.encodeInt(value)
    }
}

/** A bool that may arrive as true, 1 or "true"; any other shape reads null. */
object FlexBool : KSerializer<Boolean?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexBool", PrimitiveKind.BOOLEAN)
    override fun deserialize(decoder: Decoder): Boolean? {
        val json = decoder as? JsonDecoder ?: return decoder.decodeBoolean()
        return flexBool(json.decodeJsonElement())
    }
    override fun serialize(encoder: Encoder, value: Boolean?) {
        if (value == null) encoder.encodeNull() else encoder.encodeBoolean(value)
    }
}

/** 7, 7.0, "7", "7,0" → 7; anything else null (ledger 72: an int field accepts an integral float and a digit string). */
internal fun flexInt(el: JsonElement?): Int? {
    val p = el as? JsonPrimitive ?: return null
    if (p is JsonNull) return null
    return p.content.trim().toIntOrNull() ?: flexDouble(el)?.toInt()
}

/**
 * A number in any of the shapes the doors emit (ledger 72): a JSON number, "1250.50", "1.250,50",
 * "100,5", " 12 ", null, a missing key, an object, words → the value or null. With both marks the
 * LAST one is the decimal mark and the other a thousands separator; a lone comma is a decimal mark.
 */
internal fun flexDouble(el: JsonElement?): Double? {
    val p = el as? JsonPrimitive ?: return null
    if (p is JsonNull) return null
    var s = p.content.trim().replace(" ", "")
    if (s.isEmpty()) return null
    val lastDot = s.lastIndexOf('.')
    val lastComma = s.lastIndexOf(',')
    s = when {
        lastDot >= 0 && lastComma >= 0 ->
            if (lastComma > lastDot) s.replace(".", "").replace(',', '.') else s.replace(",", "")
        else -> s.replace(',', '.')
    }
    return s.toDoubleOrNull()
}

internal fun flexBool(el: JsonElement?): Boolean? {
    val p = el as? JsonPrimitive ?: return null
    if (p is JsonNull) return null
    return when (p.content.trim().lowercase()) { "true", "1" -> true; "false", "0", "" -> false; else -> null }
}

/** A string or a number as text; an object / array / null reads null. */
internal fun flexText(el: JsonElement?): String? {
    val p = el as? JsonPrimitive ?: return null
    if (p is JsonNull) return null
    return p.content
}

@Serializable
data class QuestionTopic(val topic: String? = null, val count: Int? = null)

@Serializable
data class UnansweredQuestion(
    @Serializable(with = FlexString::class) val id: String? = null,
    val q: String? = null,
    val days: Int? = null,
    val kind: String? = null, // "handoff" | "unmatched"
    /** What the row IS, as the server names it (ledger 190): "address-change" | "" | absent. */
    val tag: String? = null,
) {
    val isAddressChange: Boolean get() = AddressChange.isRequest(tag)
}

@Serializable
data class ConsoleSummary(
    val newApplications: Int? = null,
    val awaitingApproval: Int? = null,
    val activePartners: Int? = null,
    val openQuestions: Int? = null,
    val openConversations: Int? = null,
    val oldestQuestionDays: Int? = null,
    val unansweredQuestions: List<UnansweredQuestion>? = null,
    val questionTopics: List<QuestionTopic>? = null,
    /** "Jowi answered" lane (2026-09-10): what Jowi answered in the window, by source and topic. */
    val jowiAnswered: JowiAnswered? = null,
    /** Seat activity over the window (2026-09-13): sign-ins + lists / quotes / orders — two Panel pills. */
    val activeSeats: ConsoleActiveSeats? = null,
    /** Approved expert accounts (2026-09-14): coordinator only, null for a lead → 🎓 pill. */
    val experts: Int? = null,
)

@Serializable
data class ConsoleActiveSeats(
    val days: Int? = null,
    val activeSeats: Int? = null,
    val totalSeats: Int? = null,
    val activePartners: Int? = null,
    val totalPartners: Int? = null,
    val lists: Int? = null,
    val quotes: Int? = null,
    val orders: Int? = null,
)

@Serializable
data class PartnerSeatActivity(val name: String? = null, val email: String? = null, val active: Boolean? = null, val lastLogin: String? = null)

/** Per-partner seat line on Ortaklar (2026-09-13). */
@Serializable
data class PartnerActivity(
    val seats: List<PartnerSeatActivity>? = null,
    val activeSeats: Int? = null,
    val lists: Int? = null,
    val quotes: Int? = null,
    val orders: Int? = null,
    val lastAt: String? = null,
)

// downOpen = 👎 nobody has closed yet (either lane); downReviewed = down − downOpen
// (confirmed or corrected). Shipped 2026-09-11; `down` stays as the fallback.
@Serializable
data class JowiSource(
    val source: String? = null,
    val label: String? = null,
    val count: Int? = null,
    val up: Int? = null,
    val down: Int? = null,
    val downOpen: Int? = null,
    val downReviewed: Int? = null,
)

@Serializable
data class JowiTopic(
    val topic: String? = null,
    val count: Int? = null,
    val up: Int? = null,
    val down: Int? = null,
    val downOpen: Int? = null,
    val downReviewed: Int? = null,
)

@Serializable
data class JowiAnswered(
    val days: Int? = null,
    val total: Int? = null,
    val sources: List<JowiSource>? = null,
    val topics: List<JowiTopic>? = null,
    val dislikedOpen: Int? = null, // experts' lane
    val reviewOpen: Int? = null, // staff lane
)

/** GET /workis/console/jowi-answered/ — the web Sorular page's second tab as rows; walls are the server's. */
@Serializable
data class JowiRowCompany(val short: String? = null, val seat: String? = null)

@Serializable
data class JowiRowReview(
    val outcome: String? = null, // corrected | confirmed
    val by: String? = null,
    val at: String? = null,
    val text: String? = null,
)

@Serializable
data class JowiAnsweredRow(
    @Serializable(with = FlexString::class) val id: String? = null,
    val askedAt: String? = null,
    val question: String? = null,
    val answerExcerpt: String? = null,
    val source: String? = null, // knowledge | knowledge+model | model | offtopic
    val label: String? = null,
    val topic: String? = null,
    val verdict: String? = null, // up | down | null
    val company: JowiRowCompany? = null,
    val review: JowiRowReview? = null,
    /** who still has to act on a 👎: "expert" | "staff" | null */
    val awaiting: String? = null,
    @Serializable(with = FlexString::class) val threadId: String? = null,
    @Serializable(with = FlexString::class) val messageId: String? = null,
)

@Serializable
data class JowiAnsweredLane(
    val days: Int? = null,
    val total: Int? = null,
    val closedCount: Int? = null,
    val sources: List<JowiSource>? = null,
    val topics: List<JowiTopic>? = null,
    val rows: List<JowiAnsweredRow>? = null,
)

/**
 * Ledger 174 (Django 2026-12-12, `app_review.py`): an application's pre-check — `state`
 * ready | desk | active | closed, `label` and `notes[]` already in words. Drawn as sent; the app
 * derives no verdict.
 */
data class AppReview(val state: String?, val label: String?, val notes: List<String>)

/** A malformed `review` must never sink the list or the page: anything but an object reads null,
 *  a non-string field reads empty, a note that is not a string is skipped. */
object AppReviewTolerant : KSerializer<AppReview?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("AppReview", PrimitiveKind.STRING)
    private fun text(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content?.trim()?.ifEmpty { null }
    override fun deserialize(decoder: Decoder): AppReview? {
        val json = decoder as? JsonDecoder ?: return null
        val o = json.decodeJsonElement() as? JsonObject ?: return null
        val notes = (o["notes"] as? JsonArray).orEmpty().mapNotNull { text(it) }
        return AppReview(text(o["state"]), text(o["label"]), notes)
    }
    override fun serialize(encoder: Encoder, value: AppReview?) = encoder.encodeNull()
}

@Serializable
data class ApplicationRow(
    @Serializable(with = FlexString::class) val applicationId: String? = null,
    val company: String? = null,
    val shortName: String? = null,
    @Serializable(with = FlexString::class) val vkn: String? = null,
    val city: String? = null,
    val role: String? = null,
    val email: String? = null,
    val confidence: Double? = null,
    val hasTaxFile: Boolean? = null,
    @Serializable(with = FlexString::class) val partnerId: String? = null,
    val partnerStatus: String? = null,
    val appliedAt: String? = null,
    val openChats: Int? = null,
    val openQuestions: Int? = null,
    @Serializable(with = AppReviewTolerant::class) val review: AppReview? = null,
)

@Serializable
data class ConsoleApplications(
    val leads: List<ApplicationRow>? = null,
    val pending: List<ApplicationRow>? = null,
    val approved: List<ApplicationRow>? = null,
)

/** GET applications/{id}/ — the shipped payload says `id`/`createdAt`; the
 *  contract's `applicationId`/`appliedAt` are accepted too so a rename on
 *  either side never blanks the screen. */
@Serializable
data class ApplicationDetail(
    @Serializable(with = FlexString::class) val applicationId: String? = null,
    @Serializable(with = FlexString::class) val id: String? = null,
    val company: String? = null,
    val shortName: String? = null,
    val email: String? = null,
    val sector: String? = null,
    val city: String? = null,
    @Serializable(with = FlexString::class) val taxNumber: String? = null,
    val taxOffice: String? = null,
    val entityType: String? = null,
    val address: String? = null,
    @Serializable(with = FlexString::class) val catalogFormats: String? = null,
    val confidence: Double? = null,
    val role: String? = null,
    val status: String? = null,
    val appliedAt: String? = null,
    val createdAt: String? = null,
    @Serializable(with = FlexString::class) val partnerId: String? = null,
    val partnerStatus: String? = null,
    /** false once approved — every field freezes (server 403s edits anyway). */
    val canEdit: Boolean? = null,
    val hasTaxFile: Boolean? = null,
    val agreement: AgreementAcceptance? = null,
    val priorQuestions: List<PriorQuestion>? = null,
    /** ledger 333: the firm's sides today (the Partnerler row's object, kept raw) and the server's words for role / status */
    val selling: JsonElement? = null,
    @Serializable(with = SpecText::class) val roleLabel: String? = null,
    @Serializable(with = SpecText::class) val statusLabel: String? = null,
    @Serializable(with = AppReviewTolerant::class) val review: AppReview? = null,
    /** Ledger 192: the address change that waits for the new address's yes; null / absent = none. */
    @Serializable(with = AddressPendingTolerant::class) val addressChange: AddressPending? = null,
) {
    val resolvedId: String? get() = applicationId ?: id
    val resolvedAppliedAt: String? get() = appliedAt ?: createdAt
}

@Serializable
data class AgreementAcceptance(
    val version: Int? = null,
    val kind: String? = null,
    val acceptedAt: String? = null,
    val ip: String? = null,
    val sha: String? = null,
    val signerName: String? = null,
    val signedPdfUrl: String? = null,
)

@Serializable
data class PriorQuestion(
    val at: String? = null,
    val q: String? = null,
    val tag: String? = null,
)

@Serializable
data class UpdateFieldBody(val field: String, val value: String)

@Serializable
data class ConsoleQuestion(
    @Serializable(with = FlexString::class) val id: String? = null,
    val q: String? = null,
    val days: Int? = null,
    val kind: String? = null,
    val visitor: String? = null,
    val hasEmail: Boolean? = null,
    val topic: String? = null,
    // clarification + translation (2026-09-09): `q` is the WORKING text (Jowi's accepted
    // reading); `qOriginal` the raw keystrokes when it differs; `qLocalized` the machine
    // translation into the expert's language (null until ready — the list never waits)
    val qOriginal: String? = null,
    val clarifiedByJowi: Boolean? = null,
    val qLocalized: String? = null,
    val qLang: String? = null,
    val localizedIsMachine: Boolean? = null,
    /**
     * The matched node as the server names it (ledger 190). "address-change" = a firm's admin seat
     * asked Jowi to move the account's address — one firm's own matter, never taught. `""` = an
     * ordinary question; absent on an older server. The text is never parsed for it.
     */
    val tag: String? = null,
    /**
     * The shortcut's data (ledger 215): present = an address request this seat may send. Null for an
     * ordinary question, a seat that may not, or an address already moved. `tag` still says what the
     * row is; an address is never dug out of `q`.
     */
    @Serializable(with = AddressAskTolerant::class) val addressChange: AddressAsk? = null,
) {
    val isAddressChange: Boolean get() = AddressChange.isRequest(tag)

    /** What the expert reads first; the original rides underneath. */
    val display: String get() = qLocalized?.takeIf { it.isNotEmpty() } ?: q.orEmpty()
}

@Serializable
data class ConsoleQuestions(val questions: List<ConsoleQuestion>? = null)

@Serializable
data class PartnerRow(
    @Serializable(with = FlexString::class) val id: String? = null,
    val name: String? = null,
    val shortName: String? = null,
    val status: String? = null,
    val city: String? = null,
    val sector: String? = null,
    val seat: String? = null, // "partner" | "virtual" | "expert"
    val openConversations: Int? = null,
    val openQuestions: Int? = null,
    val lastActivityDays: Int? = null,
    val activity: PartnerActivity? = null,
    /** The seller opened its catalogue to its lead (2026-09-15) → a line on the row. */
    val catalogHelper: PartnerCatalogHelper? = null,
    /** The firm's application (ledger 190, an int on the wire): the door to its detail screen. Absent on a virtual seller / an expert row. */
    @Serializable(with = FlexString::class) val applicationId: String? = null,
    /** Ledger 321: where the firm's selling stands, kept RAW and read by `ConsoleSelling.from` (null = no switch). */
    val selling: kotlinx.serialization.json.JsonElement? = null,
) {
    /**
     * The application row the detail screen opens with (ledger 190): what the Ortaklar row already
     * knows; the screen reads the rest. `partnerId` rides along, so no "create firm" is ever offered.
     * Null = no door (either id missing).
     */
    val applicationRow: ApplicationRow?
        get() {
            val app = applicationId?.takeIf { it.isNotEmpty() } ?: return null
            val pid = id?.takeIf { it.isNotEmpty() } ?: return null
            return ApplicationRow(
                applicationId = app, company = name, shortName = shortName, city = city,
                partnerId = pid, partnerStatus = status,
            )
        }
}

/**
 * Ledger 192 (`addressChange` on the application detail): a NOTE of a change that was asked and not
 * yet confirmed — the signed link is what moves the address. Nothing of it is kept by the app.
 */
data class AddressPending(val new: String, val askedAt: String? = null, val expiresAt: String? = null) {
    /** The second insert of `account_email_pending`: "23.12.2026 20:47" on the device's clock. */
    val until: String get() = WorkisClock.stamp(expiresAt).ifEmpty { "—" }
}

/** Anything but an object with a non-empty `new` reads as no change — a bad value never sinks the detail. */
/** Ledger 215: `{applicationId, new}` on a Sorular row — both needed, the id a number or text; anything else reads null. */
data class AddressAsk(val applicationId: String, val new: String)

object AddressAskTolerant : KSerializer<AddressAsk?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("AddressAsk", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): AddressAsk? {
        val json = decoder as? JsonDecoder ?: return null
        val o = json.decodeJsonElement() as? JsonObject ?: return null
        val id = (o["applicationId"] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.trim()?.ifEmpty { null } ?: return null
        val new = (o["new"] as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content?.trim()?.ifEmpty { null } ?: return null
        return AddressAsk(id, new)
    }
    override fun serialize(encoder: Encoder, value: AddressAsk?) = encoder.encodeNull()
}

object AddressPendingTolerant : KSerializer<AddressPending?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("AddressPending", PrimitiveKind.STRING)
    private fun text(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content?.trim()?.ifEmpty { null }
    override fun deserialize(decoder: Decoder): AddressPending? {
        val json = decoder as? JsonDecoder ?: return null
        val o = json.decodeJsonElement() as? JsonObject ?: return null
        val new = text(o["new"]) ?: return null
        return AddressPending(new, text(o["askedAt"]), text(o["expiresAt"]))
    }
    override fun serialize(encoder: Encoder, value: AddressPending?) = encoder.encodeNull()
}

/**
 * The desk reaches an account's address change (ledger 190) — the small decisions, kept pure.
 * An account = a partner stands behind the application (the server's own `has_account`).
 */
object AddressChange {
    const val TAG = "address-change"

    /** The Sorular row is an address request — by its tag alone, never by its text. */
    fun isRequest(tag: String?): Boolean = tag == TAG

    /** "Jowi'ye öğret" arrives off on an address request (still switchable), on otherwise. */
    fun teachDefault(tag: String?): Boolean = !isRequest(tag)

    fun hasAccount(detailPartnerId: String?, rowPartnerId: String?): Boolean =
        !(detailPartnerId ?: rowPartnerId).isNullOrEmpty()

    /** The e-mail row: locked for every seat on an account, for a field lead otherwise (ledger 158). */
    fun emailLocked(hasAccount: Boolean, consoleSeat: String?): Boolean = hasAccount || consoleSeat == "lead"

    /** Cell exit saves the e-mail only without an account — an account's change is ASKED. */
    fun emailSavesOnExit(hasAccount: Boolean): Boolean = !hasAccount

    /** "Adres değişimi iste" — on an account, never for a field lead (the server 403s it). */
    fun mayAsk(hasAccount: Boolean, consoleSeat: String?): Boolean = hasAccount && consoleSeat != "lead"

    /** The sheet's confirm: once the trimmed text carries an "@". */
    fun canSend(typed: String): Boolean = typed.trim().contains('@')
}

@Serializable
data class ConsolePartners(val partners: List<PartnerRow>? = null)

@Serializable
data class ConversationRow(
    @Serializable(with = FlexString::class) val id: String? = null,
    val partner: String? = null,
    val lastMessage: String? = null,
    val days: Int? = null,
    val open: Boolean? = null,
    val messageCount: Int? = null,
)

@Serializable
data class ConsoleConversations(val conversations: List<ConversationRow>? = null)

@Serializable
data class ConsoleMessage(
    val role: String? = null, // user | jowi | expert | lead
    val text: String? = null,
    val at: String? = null,
    val internal: Boolean? = null,
    val toWho: String? = null, // "partner" | "lead" | "expert" | null
)

@Serializable
data class ConversationDetail(
    val partner: String? = null, // "uzman" for an expert-seat thread
    /** "partner" | "expert" (2026-09-11) — expert threads open with the lane's wall; no internal notes there. */
    val seat: String? = null,
    val open: Boolean? = null,
    val canInternal: Boolean? = null,
    val messages: List<ConsoleMessage>? = null,
)

@Serializable
data class SimpleResult(
    val success: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val conversationId: String? = null,
)

@Serializable
data class DecisionNoteResult(val success: Boolean = false, val decisionNote: String? = null, val message: String? = null, val error: String? = null)

@Serializable
data class ReasonResult(val success: Boolean = false, val reason: String? = null, val message: String? = null, val error: String? = null)

@Serializable
data class AnswerBody(val answer: String, val teach: Boolean = true)

@Serializable
data class ReplyBody(val text: String, val internal: Boolean? = null)

@Serializable
data class StartConvBody(val text: String)

// ---------- Console → Kargo, the control tower (ledger 114; API_CONTRACT "AS SHIPPED") ----------

@Serializable
data class ConsoleCargo(
    val dormant: Boolean? = null,
    /** The coordinator, or a pilot holding Kargo; false for a field lead (ledger 115). */
    val canWrite: Boolean? = null,
    /** The consolidation numbers (USD), by key. */
    val rules: List<CargoNetRule>? = null,
    val tariff: List<CargoNetTariff>? = null,
    val broadcasts: List<CargoNetBroadcast>? = null,
    val shipments: List<CargoNetShipment>? = null,
    val carriers: List<CargoNetCarrier>? = null,
    val runs: List<CargoNetRun>? = null,
    val objections: List<CargoNetObjection>? = null,
    /** Ledger 200: the transport-quote switch, kept raw — read through [TransportSwitch.from]; absent = no card. */
    val transportQuotes: kotlinx.serialization.json.JsonElement? = null,
)

/**
 * The transport-quote switch of Konsol › Kargo (ledger 200, Django `2026-12-22_tasima_teklifi_anahtari.md`):
 * `off` = the fixed tariff · `trial` = trial buyers and trial carriers only · `on` = everyone.
 * `canSwitch` is the coordinator ITSELF only — the page's `canWrite` never stands in for it.
 */
data class TransportSwitch(
    val position: String,
    /** The positions that can be chosen, in the server's order. */
    val positions: List<String>,
    /** Ids of the carriers ticked "trial carrier"; matched to `carriers[]` by id. */
    val trialCarriers: Set<String>,
    val canSwitch: Boolean,
) {
    /** The rows: the server's list in its order; the current position is never missing from it. */
    val choices: List<String>
        get() = if (position.isNotEmpty() && position !in positions) listOf(position) + positions else positions

    companion object {
        /** The object as sent on the page or in a POST's answer; anything but an object reads null. */
        fun from(el: kotlinx.serialization.json.JsonElement?): TransportSwitch? {
            val o = el as? kotlinx.serialization.json.JsonObject ?: return null
            fun word(e: kotlinx.serialization.json.JsonElement?): String? =
                (e as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content
            fun words(key: String): List<String> =
                (o[key] as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { word(it)?.takeIf { w -> w.isNotEmpty() } }
            return TransportSwitch(
                position = word(o["position"]).orEmpty(),
                positions = words("positions"),
                trialCarriers = words("trialCarriers").toSet(),
                canSwitch = word(o["canSwitch"]) == "true",
            )
        }
    }
}

/** `POST console/cargo/transport-quotes/` → `{success, transportQuotes}` — the switch as it stands now. */
@Serializable
data class TransportSwitchResult(
    val success: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val transportQuotes: kotlinx.serialization.json.JsonElement? = null,
)

@Serializable
data class CargoNetRule(val key: String? = null, @Serializable(with = FlexDouble::class) val usd: Double? = null)

@Serializable
data class CargoNetTariff(val level: String? = null, @Serializable(with = FlexDouble::class) val feeUsd: Double? = null)

@Serializable
data class CargoNetBroadcast(
    @Serializable(with = FlexString::class) val orderId: String? = null,
    val buyer: String? = null,
    val pickup: String? = null,
    val dropoff: String? = null,
    val level: String? = null,
    @Serializable(with = FlexDouble::class) val feeUsd: Double? = null,
    @Serializable(with = FlexInt::class) val ageMin: Int? = null,
)

@Serializable
data class CargoNetShipment(
    @Serializable(with = FlexString::class) val id: String? = null,
    @Serializable(with = FlexString::class) val number: String? = null,
    val statusLabel: String? = null,
    val carrier: String? = null,
    val pickup: String? = null,
    val dropoff: String? = null,
    val level: String? = null,
    val promisedAt: String? = null,
)

@Serializable
data class CargoNetCarrier(
    @Serializable(with = FlexString::class) val id: String? = null,
    val short: String? = null,
    val company: String? = null,
    /** The Workis-fleet tick (ledger 115). */
    val ownFleet: Boolean? = null,
    val vehicles: List<CargoNetVehicle>? = null,
)

@Serializable
data class CargoNetVehicle(
    @Serializable(with = FlexString::class) val id: String? = null,
    @Serializable(with = FlexString::class) val plate: String? = null,
    val kindLabel: String? = null,
)

@Serializable
data class CargoNetRun(
    @Serializable(with = FlexString::class) val id: String? = null,
    @Serializable(with = FlexString::class) val plate: String? = null,
    val carrier: String? = null,
    @Serializable(with = FlexInt::class) val done: Int? = null,
    @Serializable(with = FlexInt::class) val stops: Int? = null,
    val aiNote: String? = null,
)

@Serializable
data class CargoNetObjection(
    @Serializable(with = FlexString::class) val id: String? = null,
    val carrier: String? = null,
    @Serializable(with = FlexInt::class) val rating: Int? = null,
    @Serializable(with = FlexString::class) val shipmentNumber: String? = null,
    val by: String? = null,
    val comment: String? = null,
    val objection: String? = null,
    val objectedAt: String? = null,
)

/** The three POSTs' answer: `{success, error?, message?, note?}` — `stops` is a LIST on plan and is not read. */
@Serializable
data class CargoNetResult(val success: Boolean = false, val error: String? = null, val message: String? = null, val note: String? = null)

/** A firm is known by its SHORT name (ledgers 227 / 228): heading = the server's `shortName`, the official
 *  `name` one small line under it — not drawn when the two are the same (Turkish case folded); no
 *  `shortName` → the official name is the heading. Returns (heading, line under it or null). */
fun firmNameLines(short: String?, name: String?): Pair<String, String?> {
    val n = name.orEmpty()
    val s = short.orEmpty().trim()
    if (s.isEmpty()) return n to null
    val tr = java.util.Locale.forLanguageTag("tr")
    val t = n.trim()
    val same = s.lowercase(tr) == t.lowercase(tr) || s.uppercase(tr) == t.uppercase(tr)
    return s to (if (same || t.isEmpty()) null else n)
}

/**
 * Ledger 321 (Django `2027-01-01_firmanin_taraflari_surgu.md`): a firm's selling as the desk sees it on its Ortaklar
 * row — `sells` is the switch's position, `text` the row's sentence (as sent, never taken apart), `objection` the
 * firm's pending objection to a suspension. Anything but an object = no switch.
 */
data class ConsoleSelling(val sells: Boolean, val text: String, val objectionText: String, val objectionAt: String) {
    companion object {
        private fun word(o: kotlinx.serialization.json.JsonObject, k: String): String =
            (o[k] as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content.orEmpty()

        fun from(el: kotlinx.serialization.json.JsonElement?): ConsoleSelling? {
            val o = el as? kotlinx.serialization.json.JsonObject ?: return null
            val ob = o["objection"] as? kotlinx.serialization.json.JsonObject
            return ConsoleSelling(word(o, "sells") == "true", word(o, "text"), ob?.let { word(it, "text") }.orEmpty(), ob?.let { word(it, "at") }.orEmpty())
        }
    }
}
