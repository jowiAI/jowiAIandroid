package ai.workis.jowi.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.text.NumberFormat
import java.util.Locale

// Partner seat (role 1) — the native marketplace, slice 1 (Django docs/WORKIS_PARTNER_API.md).
// camelCase; MONEY ON THIS SURFACE IS A JSON NUMBER (formatted with 2 fraction digits in the app
// locale — never parsed as a decimal string); lat/lng are strings; ids tolerant (FlexString).

// ---------- Firma ----------

@Serializable
data class CompanyInfo(
    @Serializable(with = FlexString::class) val id: String? = null,
    val name: String? = null,
    val shortName: String? = null,
    val displayShort: String? = null,
    /**
     * The storefront logo the quote PDF prints — an absolute PUBLIC URL
     * (`https://workis.ai/<slug>/gorsel/?k=<key>`, Django 2026-10-05); null for a
     * firm without one → the monogram. Cache by URL (the key changes on upload).
     */
    val logoUrl: String? = null,
    @Serializable(with = FlexString::class) val vkn: String? = null,
    val taxOffice: String? = null,
    val fullAddress: String? = null,
    val district: String? = null,
    val city: String? = null,
    @Serializable(with = FlexString::class) val postalCode: String? = null,
    val country: String? = null,
    val phone: String? = null,
    @Serializable(with = FlexString::class) val lat: String? = null,
    @Serializable(with = FlexString::class) val lng: String? = null,
    val locationSource: String? = null, // manual | geocode
    val status: String? = null,
)

@Serializable
data class CompanySeats(val buyer: Boolean? = null, val seller: Boolean? = null, val carrier: Boolean? = null)

@Serializable
data class RegionLead(
    val name: String? = null,
    val region: String? = null,
    /** The lead's Madde 11/3 declaration (firm names) and whether this seller is one of them. */
    val relatedFirms: List<String>? = null,
    val ownFirm: Boolean? = null,
) {
    /** "Armağan — İstanbul Avrupa" — the region once, even when the name already carries it. */
    val line: String get() {
        val n = name.orEmpty(); val r = region.orEmpty()
        return if (r.isEmpty() || n.contains(r)) n else "$n · $r"
    }
}

@Serializable
data class CompanyAutonomy(
    val outwardRoutine: Boolean? = null,
    val awardCapUsd: Double? = null,
    val autoReorder: Boolean? = null,
    val autoFund: Boolean? = null,
    val autoReleaseDays: Int? = null,
)

@Serializable
data class PartnerCompany(
    val company: CompanyInfo? = null,
    val readOnly: List<String>? = null,
    val seats: CompanySeats? = null,
    val hasTaxFile: Boolean? = null,
    val regionLead: RegionLead? = null,
    val autonomy: CompanyAutonomy? = null,
    /** `available:false` = no seller seat or no lead covers the firm. */
    val catalogHelper: CatalogHelper? = null,
    /** Ledger 108: what a seller's first order waits for; null = not a seller, nothing is drawn. */
    val sellerSetup: SellerSetup? = null,
    /** Ledger 163: the secured payment is OFF on the server — nothing is blocked, every order runs on open account;
     *  no sentence promises a block meanwhile (`securedPaymentOff()` chooses the words). */
    val securedPaymentOff: Boolean? = null,
    /** Ledger 164: the firm's ONE bank account whatever its role; `iban` comes masked. */
    val bankAccount: CompanyBankAccount? = null,
    /** Ledger 183: where the firm's selling side stands — nobody is asked a role at the application. */
    val selling: CompanySelling? = null,
) {
    val isBuyer get() = seats?.buyer == true
    val isSeller get() = seats?.seller == true
    val isCarrier get() = seats?.carrier == true
    /** Ledger 207: which sides the firm has on Workis, from its records — a STATE line, never a choice;
     *  null for a firm that only carries (no line is drawn). */
    val side: FirmSide? get() = when {
        isBuyer && isSeller -> FirmSide.BuyAndSell
        isSeller -> FirmSide.Sell
        isBuyer -> FirmSide.Buy
        else -> null
    }
    /** Ürünler stands on the panel of every firm that buys or sells; a carrier-only firm has none. */
    val showsProducts get() = isBuyer || isSeller
    val shortLabel get() = company?.displayShort ?: company?.shortName ?: company?.name ?: ""
}

enum class FirmSide { BuyAndSell, Sell, Buy }

/** "9 ürün incelemede" on the Ürünler door (ledger 209), or nothing. */
fun reviewBadge(n: Int?, word: String): String? = n?.takeIf { it > 0 }?.let { "$it $word" }

/**
 * `company/ → selling` (ledger 183, Django seller_side): `state` none · held · owed · asked · open;
 * `note` is the server's sentence ("" when open); `sells` = the seller screens exist (= `seats.seller`).
 */
@Serializable
data class CompanySelling(val state: String? = null, val sells: Boolean? = null, val note: String? = null) {
    /** "Satış da yapacağım" is offered only where no selling side exists. */
    val canStart get() = state == "none"
    /** The catalogue door stands on the card while the first publish is still owed. */
    val opensCatalog get() = state == "owed"
}

/** `company/ → bankAccount` (ledger 164) — the same record as `sellerSetup.iban/holder` on a seller. */
@Serializable
data class CompanyBankAccount(val iban: String? = null, val holder: String? = null)

/** One tariff: `words` is the server's sentence — no rate or fee is ever written in the app. */
@Serializable
data class TariffOption(val key: String? = null, val title: String? = null, val words: String? = null)

/** The plate's three facts, read from the file; `missing` = what the firm writes itself. `verified` is display only. */
@Serializable
data class PlateFacts(
    val office: String? = null,
    @Serializable(with = FlexString::class) val vkn: String? = null,
    @Serializable(with = FlexString::class) val code: String? = null,
    val missing: List<String>? = null,
    val verified: Boolean? = null,
)

/** `company/ → sellerSetup` (ledger 108). `iban` comes masked — the full number never returns. */
@Serializable
data class SellerSetup(
    val tariff: String? = null,
    val options: List<TariffOption>? = null,
    val iban: String? = null,
    val holder: String? = null,
    val plate: Boolean? = null,
    val plateFacts: PlateFacts? = null,
    val owed: List<String>? = null,
)

@Serializable
data class SellerSetupResult(val success: Boolean = false, val sellerSetup: SellerSetup? = null, val error: String? = null, val message: String? = null)

/** The 403 body of every partner route names the next door (seat_status). */
@Serializable
data class SeatApplication(
    @Serializable(with = FlexString::class) val id: String? = null,
    val company: String? = null,
    val role: String? = null,
    val stage: String? = null, // review | approval | approved | closed
    val createdAt: String? = null,
    /** The address on the application — when it differs from the sign-in, the seat goes THERE. */
    val filedWith: String? = null,
)

@Serializable
data class SeatVerdict(
    val success: Boolean? = null,
    val error: String? = null,
    val seat: String? = null, // "none" | "operator"
    /** Ledger 187: `"driver_seat"` = a driver's account — every trade door is closed to it. */
    val code: String? = null,
    val application: SeatApplication? = null,
    val applyUrl: String? = null,
    val emailConflict: Boolean? = null,
)

sealed interface PartnerSeatState {
    data object Unknown : PartnerSeatState
    data class Seat(val company: PartnerCompany) : PartnerSeatState
    data class None(val application: SeatApplication?, val applyUrl: String?, val emailConflict: Boolean) : PartnerSeatState
    data object Operator : PartnerSeatState
}

@Serializable
data class GeoProvince(val name: String? = null, val districts: List<String>? = null)

@Serializable
data class GeoProvinces(val provinces: List<GeoProvince>? = null)

@Serializable
data class CompanySaveResult(
    val success: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val city: String? = null,
    val district: String? = null,
    @Serializable(with = FlexString::class) val lat: String? = null,
    @Serializable(with = FlexString::class) val lng: String? = null,
)

@Serializable
data class AutonomyResult(val success: Boolean = false, val message: String? = null, val error: String? = null, val autonomy: CompanyAutonomy? = null)

// ---------- Purchase lists (buyer) ----------

@Serializable
data class PurchaseListRow(
    /** Ledger 306: where it came from — a field of its own, never read out of the name. */
    @Serializable(with = OriginTolerant::class) val origin: Origin? = null,
    @Serializable(with = FlexString::class) val id: String? = null,
    val title: String? = null,
    val status: String? = null, // draft | quoting | ordered | closed | withdrawn
    val stage: String? = null, // parsing | matching | compliance | checking | ready | error
    val source: String? = null,
    @Serializable(with = FlexString::class) val projectId: String? = null,
    val createdAt: String? = null,
    val nItems: Int? = null,
    val nMatched: Int? = null,
    val demo: Boolean? = null,
    val held: String? = null,
    val archived: Boolean? = null,
    /** An unsent DRAFT only — once sent the list is a record (no archive, no delete). */
    val canArchive: Boolean? = null,
    /** Stage `error`, or a working stage silent for 3 minutes. */
    val stuck: Boolean? = null,
    val canRetry: Boolean? = null,
    /** A new draft can be built from this list (ledger 88; today: a `withdrawn` request). */
    val canCopy: Boolean? = null,
    val stageSince: String? = null,
    /** The screens' own words ("teklif aşamasında" / "okunuyor") — drawn before the app's map. */
    val statusLabel: String? = null,
    val stageLabel: String? = null,
    /** 2026-10-04: a request out for quotes with nothing awarded may be taken back
     *  (`POST lists/{id}/withdraw/`, 409 otherwise); `withdrawn` once it was. The detail's
     *  `list` carries neither — read them from this row. */
    val canWithdraw: Boolean? = null,
    val withdrawn: Boolean? = null,
) {
    val isWorking get() = stage in PL_WORKING_STAGES
}

/** `checking` = Jowi's note — every built list polls through it (2026-10-09; purchase_list.WORKING_STAGES). */
val PL_WORKING_STAGES = setOf("parsing", "matching", "compliance", "checking")

@Serializable
data class PurchaseListIndex(val lists: List<PurchaseListRow>? = null)

/** `archive` / `unarchive` / `retry` / `withdraw` — a sent list answers 409 with the sentence to show. */
@Serializable
data class ListActionResult(val success: Boolean = false, val list: PurchaseListRow? = null, val stage: String? = null, val message: String? = null, val error: String? = null)

@Serializable
data class PLLabel(val short: String? = null, val long: String? = null, val city: String? = null, val district: String? = null, val hover: String? = null)

@Serializable
data class PLChatInvite(
    @Serializable(with = FlexString::class) val id: String? = null,
    val lbl: PLLabel? = null,
    val status: String? = null,
    val unread: Int? = null,
)

@Serializable
data class PLInfo(
    /** Ledger 306: where it came from — a field of its own, never read out of the name. */
    @Serializable(with = OriginTolerant::class) val origin: Origin? = null,
    @Serializable(with = FlexString::class) val id: String? = null,
    val title: String? = null,
    val status: String? = null,
    val stage: String? = null,
    val source: String? = null,
    /** Ledger 206: where the list came from in the SERVER's word ("Jowi", "vitrin"…; REQUESTED of Django) —
     *  printed as sent; the `source` code is never printed. Any other shape reads null. */
    @Serializable(with = SpecText::class) val sourceLabel: String? = null,
    /** Ledger 320: the line under the title ("taslak · 2 ürün · 3 firma") — the server's count and words, printed as sent. */
    @Serializable(with = SpecText::class) val headText: String? = null,
    @Serializable(with = FlexString::class) val projectId: String? = null,
    val createdAt: String? = null,
    val demo: Boolean? = null,
    val held: String? = null,
    @Serializable(with = FlexString::class) val rfqId: String? = null,
    /** false = a buyer seat: every catalogue price in the payload is null and none is drawn —
     *  the first number a buyer sees is a quote (lists_seat.py, 2026-10-03). Missing = true. */
    val prices: Boolean? = null,
    /** Jowi's re-read before the buyer sees the list — on every built list with ≥ 2 rows
     *  (2026-10-09; it was need-built lists only); null = no note. */
    val jowiNote: PLJowiNote? = null,
    /** How a need-built list was built (2026-10-06); null for any other list or when nothing is left to show. */
    @Serializable(with = PLProvenanceTolerant::class) val provenance: PLProvenance? = null,
    /** Jowi's stage counts + the server's sentence (2026-10-20, ledger 66); null = nothing to say. */
    val jowiSummary: PLJowiSummary? = null,
    /** The buyer's decision as recorded at the award (2026-10-29, ledger 79); buyer seat only; never edited. */
    val decisionNote: String? = null,
    /** The one door to a new request from the items the award left out (`requote-skipped`); closed once used. */
    val canRequoteSkipped: Boolean? = null,
    /** The list mixes urgent and non-urgent items. */
    val urgentMixed: Boolean? = null,
    /** The list this one was born from, and the lists that continue it (`requote-skipped`, both ways). */
    val parent: PLListLink? = null,
    val children: List<PLListLink>? = null,
    /** The ONE unit list (2026-11-10, ledger 84): `[{value, label}]`, label in Accept-Language — a row's
     *  `unit` is one of the values or ''. Never embedded in the app. A drifted shape reads as none. */
    @Serializable(with = WorkisUnitsTolerant::class) val units: List<WorkisUnit>? = null,
)

/** One entry of the server's ONE unit list (`list.units`, `seller/catalog/ → units`): `value` is
 *  stored and sent, `label` is the reader's word. */
@Serializable
data class WorkisUnit(val value: String? = null, val label: String? = null) {
    companion object {
        /** "kutu (12 adet)", "metre" — the label (else the value as stored) + what one unit holds. */
        fun text(value: String?, content: String? = null, units: List<WorkisUnit>?): String {
            val v = value.orEmpty()
            if (v.isEmpty()) return ""
            val word = units.orEmpty().firstOrNull { it.value == v }?.label?.takeIf { it.isNotEmpty() } ?: v
            val c = content.orEmpty().trim()
            return if (c.isEmpty()) word else "$word ($c)"
        }
    }
}

/** `units` read leniently: a list of `{value, label}`; entries without a value dropped; any other shape = null. */
object WorkisUnitsTolerant : KSerializer<List<WorkisUnit>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("WorkisUnits", PrimitiveKind.STRING)
    private fun text(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.trim().orEmpty()
    override fun deserialize(decoder: Decoder): List<WorkisUnit>? {
        val json = decoder as? JsonDecoder ?: return null
        val arr = json.decodeJsonElement() as? JsonArray ?: return null
        return arr.mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val v = text(o["value"]).takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            WorkisUnit(v, text(o["label"]).takeIf { it.isNotEmpty() })
        }
    }
    override fun serialize(encoder: Encoder, value: List<WorkisUnit>?) = encoder.encodeNull()
}

/** A list this one came from, or went on as (2026-10-29): `{id, title, status, kind}`. */
@Serializable
data class PLListLink(@Serializable(with = FlexString::class) val id: String? = null, val title: String? = null, val status: String? = null, val kind: String? = null)

/** `list.jowiSummary {waiting, better, fits, answered, added, line}` — `line` is the sentence the page shows. */
@Serializable
data class PLJowiSummary(
    val waiting: Int? = null,
    val better: Int? = null,
    val fits: Int? = null,
    val answered: Int? = null,
    val added: Int? = null,
    val line: String? = null,
)

/** A row's answer to "Ne için kullanacaksınız?" and Jowi's card for it (`items[].use`, 2026-10-20). */
data class PLUse(val text: String?, val card: PLUseCard?)

/** `use_card` (row_use.py): verdict fits | better | unsure; NO price anywhere on it. `switched`
 *  (2026-10-21, `row_use.rebind`): the row took the card's alternative — the server then says
 *  `verdict: fits`, `alternative: null` and names the move; the app never derives a switch. */
@Serializable
data class PLUseCard(
    val kind: String? = null,
    @Serializable(with = FlexString::class) val itemId: String? = null,
    val product: String? = null,
    val use: String? = null,
    val verdict: String? = null,
    val reason: String? = null,
    val alternative: PLUseAlternative? = null,
    val complements: List<PLUseComplement>? = null,
    val switched: PLUseSwitched? = null,
    /** The card of a row NO product names (ledger 127): nothing was judged, so `verdict` is never
     *  drawn on it; `specs` (at most 3) are what the supplier must know, answered through `spec/`. */
    @Serializable(with = FlexBool::class) val sourced: Boolean? = null,
    val specs: List<PLUseSpec>? = null,
)

/** One thing a supplier must know to quote the right product: `options` are trade values (may be
 *  empty — then only the line to write), `value` the buyer's answer ("" = none). */
@Serializable
data class PLUseSpec(
    val label: String? = null,
    val options: List<String>? = null,
    val why: String? = null,
    @Serializable(with = FlexString::class) val value: String? = null,
)

@Serializable
data class PLUseSwitched(val from: String? = null, val to: String? = null)

@Serializable
data class PLUseAlternative(
    @Serializable(with = FlexString::class) val cpid: String? = null,
    val name: String? = null,
    val seller: String? = null,
    @Serializable(with = FlexString::class) val sellerId: String? = null,
    val why: String? = null,
)

/** `role` needed | optional; `cpid`/`catalogueName`/`seller`/`sellerId` only when the catalogue carries it. */
@Serializable
data class PLUseComplement(
    val name: String? = null,
    val why: String? = null,
    val role: String? = null,
    val inCatalogue: Boolean? = null,
    @Serializable(with = FlexString::class) val cpid: String? = null,
    val catalogueName: String? = null,
    val seller: String? = null,
    @Serializable(with = FlexString::class) val sellerId: String? = null,
) {
    /** One complement on one card — the session's "added" memory keys on it. */
    val key get() = cpid?.takeIf { it.isNotEmpty() } ?: name.orEmpty()
}

/** `use` must never sink the list: anything but an object reads as null; a card that fails to
 *  decode leaves the text standing. */
object PLUseTolerant : KSerializer<PLUse?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("PLUse", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): PLUse? {
        val json = decoder as? JsonDecoder ?: return null
        val o = json.decodeJsonElement() as? JsonObject ?: return null
        val text = (o["text"] as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content?.trim().orEmpty()
        val card = (o["card"] as? JsonObject)?.let { runCatching { json.json.decodeFromJsonElement(PLUseCard.serializer(), it) }.getOrNull() }
        if (text.isEmpty() && card == null) return null
        return PLUse(text.ifEmpty { null }, card)
    }
    override fun serialize(encoder: Encoder, value: PLUse?) = encoder.encodeNull()
}

/**
 * `list.provenance {sentence, job, problem, qa[{question, answer, skipped, note}]}`
 * (lists_seat.py `provenance`): the buyer's sentence, Jowi's reading of the job, the problem,
 * the card's questions in order. `skipped` = the question was skipped; `note` = something the
 * buyer wrote that answered no question; `question: ""` = an older list kept only the answer.
 * Read-only history — never a price or a seller. `more` = the needs built into this draft
 * later (2026-10-09, the same shape, present only when there is one).
 */
data class PLProvenance(val sentence: String, val job: String, val problem: String, val qa: List<PLProvenanceQA>, val more: List<PLProvenance> = emptyList()) {
    val isEmpty get() = sentence.isEmpty() && job.isEmpty() && problem.isEmpty() && qa.isEmpty()
}

data class PLProvenanceQA(val question: String, val answer: String, val skipped: Boolean, val note: Boolean)

/** History must never sink the list: an odd shape reads as "nothing to show" (null). */
object PLProvenanceTolerant : KSerializer<PLProvenance?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("PLProvenance", PrimitiveKind.STRING)
    private fun text(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content?.trim().orEmpty()
    private fun flag(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content == "true"
    override fun deserialize(decoder: Decoder): PLProvenance? {
        val json = decoder as? JsonDecoder ?: return null
        val o = json.decodeJsonElement() as? JsonObject ?: return null
        val more = (o["more"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.let(::block) }
        return block(o)?.copy(more = more) ?: more.firstOrNull()?.copy(more = more.drop(1))
    }
    private fun block(o: JsonObject): PLProvenance? {
        val qa = (o["qa"] as? JsonArray).orEmpty().mapNotNull { r ->
            (r as? JsonObject)?.let { PLProvenanceQA(text(it["question"]), text(it["answer"]), flag(it["skipped"]), flag(it["note"])) }
        }
        return PLProvenance(text(o["sentence"]), text(o["job"]), text(o["problem"]), qa).takeIf { !it.isEmpty }
    }
    override fun serialize(encoder: Encoder, value: PLProvenance?) = encoder.encodeNull()
}

/** One finding of Jowi's note: `kind` missing · incompatible · quantity · standard · duplicate ·
 *  problem · note; `row` = the 1-based row it names (null = the list as a whole). */
@Serializable
data class PLNoteFinding(
    val kind: String? = null,
    @Serializable(with = FlexDouble::class) val row: Double? = null,
    val text: String? = null,
)

/** `list.jowiNote {at, summary, findings, language}` — no price, no seller in it. */
@Serializable
data class PLJowiNote(
    val at: String? = null,
    val summary: String? = null,
    val findings: List<PLNoteFinding>? = null,
    val language: String? = null,
)

@Serializable
data class PLVerdict(val req: String? = null, val verdict: String? = null, val evidence: String? = null)

@Serializable
data class PLCompliance(val meets: Int? = null, val fails: Int? = null, val unclear: Int? = null, val rows: List<PLVerdict>? = null)

@Serializable
data class PLCandidate(
    @Serializable(with = FlexString::class) val cpid: String? = null,
    val sku: String? = null,
    val name: String? = null,
    val seller: String? = null,
    val sellerHover: String? = null,
    @Serializable(with = FlexString::class) val sellerId: String? = null,
    val verified: Boolean? = null,
    val price: Double? = null,
    val currency: String? = null,
    val img: String? = null,
    val isBound: Boolean? = null,
    val compliance: PLCompliance? = null,
    // The asked size decides the VARIANT (Django variant_match, 2026-09-19). `sku` and
    // `price` are the fitting variant's when exactly one fits; an unresolved family
    // carries NO price — a family-level price was the 3/4" one shown for a 1" request.
    val variant: String? = null, // exact | single | none | ambiguous
    val variantName: String? = null,
    val variants: List<PLVariant>? = null,
    val nVariants: Int? = null,
    /** One variant stands for this candidate (single-variant product, a size fitting exactly
     *  one, or the reader's own choice) — then `variantName`/`sku`/`price` are that variant's. */
    val resolved: Boolean? = null,
    /** Several variants of a real seller's product: offer "Varyant seç" / "Varyantı değiştir"
     *  (`GET lists/items/{id}/variants/?cpid=`, 2026-10-02). */
    val canChooseVariant: Boolean? = null,
) {
    /** What the row names: the resolved variant, else the family. */
    val displayName get() = variantName?.takeIf { it.isNotEmpty() } ?: name ?: sku.orEmpty()
}

@Serializable
data class PLVariant(val sku: String? = null, val name: String? = null, @Serializable(with = FlexDouble::class) val price: Double? = null, val currency: String? = null)

/** `GET lists/items/{id}/variants/?cpid=` — that seller's variants of ONE candidate; `chosen` = the sku standing ("" when none). */
@Serializable
data class PLVariantList(
    val variants: List<PLVariant>? = null,
    val chosen: String? = null,
    /** false = a buyer seat, the prices are null (2026-10-03); missing = true. */
    val prices: Boolean? = null,
    /** All the product's variants (ledger 182); `variants` carries the first ones only. */
    @Serializable(with = FlexDouble::class) val nVariants: Double? = null,
) {
    /** (shown, all) when the product has more variants than were sent; null otherwise. */
    val variantsBeyond: Pair<Int, Int>?
        get() {
            val all = nVariants?.toInt() ?: return null
            val shown = variants.orEmpty().size
            return if (all > shown) shown to all else null
        }
}

@Serializable
data class PLItem(
    /** Ledger 302: whom THIS row is asked of (null on an older server). */
    @Serializable(with = AskFromTolerant::class) val askFrom: AskFrom? = null,
    @Serializable(with = FlexString::class) val id: String? = null,
    val n: Int? = null,
    val name: String? = null,
    val qty: Double? = null,
    val unit: String? = null,
    /** What ONE unit holds when the row stands on a packaged product ("12 adet", "50 L"); '' otherwise (ledger 84). */
    @Serializable(with = FlexString::class) val unitContent: String? = null,
    val requirements: List<String>? = null,
    val matchState: String? = null, // unmatched | candidates | bound
    @Serializable(with = FlexString::class) val boundCpid: String? = null,
    @Serializable(with = FlexString::class) val selectedCpid: String? = null,
    val candidates: List<PLCandidate>? = null,
    /** The row's tick: a selected product AND one variant stands for it. "Teklif iste"
     *  refuses until every matched row has it; a free-text row never blocks (2026-10-03). */
    val complete: Boolean? = null,
    /** Jowi's stage (2026-10-20): the row asks what it is for (drafts; once per row). */
    val askUse: Boolean? = null,
    /** No product names the row (ledger 127) — the question's words and the card differ. */
    @Serializable(with = FlexBool::class) val useSourced: Boolean? = null,
    /** Up to four application phrases from the product's facts — a tap fills the line, never sends. */
    val useChips: List<String>? = null,
    /** The answer and its card once given; null until then (decoded leniently). */
    @Serializable(with = PLUseTolerant::class) val use: PLUse? = null,
    /** The row came from another row's card ("+ Ekle") — "Jowi ekledi". */
    val jowiAdded: Boolean? = null,
    /** The buyer's "acele" on the row (2026-10-29): rides the RFQ letter and the seller's card; toggled with `lists/items/{id}/edit/ {urgent}` in a draft. */
    val urgent: Boolean? = null,
) {
    /** the bound candidate, else the top one (the web's `sel`) */
    val selected: PLCandidate?
        get() {
            val c = candidates ?: return null
            val cp = selectedCpid ?: boundCpid
            return c.firstOrNull { it.cpid == cp } ?: c.firstOrNull()
        }
}

@Serializable
data class PLSuggestion(
    @Serializable(with = FlexString::class) val cpid: String? = null,
    val name: String? = null,
    val seller: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    val because: String? = null,
    val lbl: PLLabel? = null,
    /** whose product — rides `POST lists/{id}/items/` as `sellerId` */
    @Serializable(with = FlexString::class) val sellerId: String? = null,
)

@Serializable
data class PLAssignment(
    @Serializable(with = FlexString::class) val itemId: String? = null,
    val itemName: String? = null,
    val seller: String? = null,
    val name: String? = null,
    val lbl: PLLabel? = null,
    val qty: Double? = null,
    val unit: String? = null,
    val unitPrice: Double? = null,
    val currency: String? = null,
    val amount: Double? = null,
    val fails: Int? = null,
    val recommended: Boolean? = null,
    val alternatives: Int? = null,
) {
    val sellerName get() = lbl?.short ?: seller ?: ""
}

@Serializable
data class PLSellerTotal(@Serializable(with = FlexString::class) val sellerId: String? = null, val lbl: PLLabel? = null, val currency: String? = null, val total: Double? = null)

@Serializable
data class PLUncovered(@Serializable(with = FlexString::class) val itemId: String? = null, val name: String? = null, val qty: Double? = null, val unit: String? = null, /** unticked at the award (2026-10-29) */ val skipped: Boolean? = null)

/**
 * One term of a quote's sheet (2026-09-30), in registry order — what the buyer reads next
 * to the price. `fromChat` = settled in the yazışma (kiremit frame); `conflict` = the sheet
 * and the yazışma disagree (warning). The proposal is passed through as computed, so the
 * snake_case spelling is read beside camelCase.
 */
@Serializable
data class PLQuoteTerm(
    val key: String? = null,
    val label: String? = null,
    @Serializable(with = FlexString::class) val text: String? = null,
    val fromChat: Boolean? = null,
    @SerialName("from_chat") val fromChatSnake: Boolean? = null,
    val conflict: Boolean? = null,
) {
    val isFromChat get() = (fromChat ?: fromChatSnake) == true
}

/** A quote's term sheet on the comparison — matched to a seller block through `sellerId`. */
@Serializable
data class PLQuoteSheet(
    @Serializable(with = FlexString::class) val id: String? = null,
    @Serializable(with = FlexString::class) val sellerId: String? = null,
    @SerialName("seller_id") @Serializable(with = FlexString::class) val sellerIdSnake: String? = null,
    val number: String? = null,
    /**
     * 2026-11-19 (ledger 112): the key of this firm's current account with the OTHER firm —
     * sent back as it came (`GET ledger/?firm=`), never parsed or built. null = no account yet
     * (always for a carrier): nothing is drawn.
     */
    @Serializable(with = FlexString::class) val cariFirm: String? = null,
    /** The server sends a BOOLEAN (coverage.py `bool(pdf_key)`) — a String here failed the whole list decode. */
    @Serializable(with = FlexBool::class) val pdf: Boolean? = null,
    val terms: List<PLQuoteTerm>? = null,
    // 2026-10-29: the sheet also carries the payment term, the lead time and the mode (both spellings)
    @Serializable(with = FlexInt::class) val vadeDays: Int? = null,
    @SerialName("vade_days") @Serializable(with = FlexInt::class) val vadeDaysSnake: Int? = null,
    @Serializable(with = FlexInt::class) val leadTimeDays: Int? = null,
    @SerialName("lead_time_days") @Serializable(with = FlexInt::class) val leadTimeDaysSnake: Int? = null,
    val deliveryMode: String? = null,
    @SerialName("delivery_mode") val deliveryModeSnake: String? = null,
    /** Ledger 300: the quote's last day ("yyyy-MM-dd", "" = none); whether choosing it can be the buyer's
     *  signature (absent = not said, an older server) and why not (`unbound` · `expired` · `off_panel`).
     *  `signs` is not a promise: the award's answer is final. */
    @Serializable(with = FlexString::class) val validUntil: String? = null,
    @Serializable(with = TurnTolerant::class) val signs: Boolean? = null,
    @Serializable(with = FlexString::class) val signWhy: String? = null,
) {
    val seller get() = sellerId ?: sellerIdSnake
    val vade get() = vadeDays ?: vadeDaysSnake
    val leadTime get() = leadTimeDays ?: leadTimeDaysSnake
    val mode get() = deliveryMode ?: deliveryModeSnake
}

/**
 * The decision page's rows (2026-10-29, ledger 79, coverage.py `items[]`): one item with every
 * seller's quoted option, Jowi's pick marked `recommended`; `carried` when the line came over
 * from an earlier list's still-valid quote (`requote-skipped`). Both spellings read; numbers lenient.
 */
@Serializable
data class PLProposalItem(
    @Serializable(with = FlexString::class) val itemId: String? = null,
    @SerialName("item_id") @Serializable(with = FlexString::class) val itemIdSnake: String? = null,
    val itemName: String? = null,
    @SerialName("item_name") val itemNameSnake: String? = null,
    @Serializable(with = FlexDouble::class) val qty: Double? = null,
    val unit: String? = null,
    val options: List<PLProposalOption>? = null,
) {
    val id get() = itemId ?: itemIdSnake
    val name get() = itemName ?: itemNameSnake
}

@Serializable
data class PLProposalOption(
    @Serializable(with = FlexString::class) val sellerId: String? = null,
    @SerialName("seller_id") @Serializable(with = FlexString::class) val sellerIdSnake: String? = null,
    val seller: String? = null,
    @Serializable(with = FlexString::class) val sku: String? = null,
    val name: String? = null,
    @Serializable(with = FlexString::class) val cpid: String? = null,
    @Serializable(with = FlexDouble::class) val unitPrice: Double? = null,
    @SerialName("unit_price") @Serializable(with = FlexDouble::class) val unitPriceSnake: Double? = null,
    val currency: String? = null,
    val deliveryMode: String? = null,
    @SerialName("delivery_mode") val deliveryModeSnake: String? = null,
    @Serializable(with = FlexInt::class) val fails: Int? = null,
    @Serializable(with = FlexDouble::class) val amount: Double? = null,
    val recommended: Boolean? = null,
    val carried: PLCarried? = null,
    /**
     * Ledger 94 (2026-11-12/14): `amount` is NET; the server's own VAT and gross of the line and its
     * rate (percent, null = the line carries none); in a matrix cell `lowest` (the lowest unit price
     * among the offers in ITS currency, only where two sellers compare) and `off` (priced in another
     * currency than the request named — never compared by number).
     */
    @Serializable(with = FlexDouble::class) val vat: Double? = null,
    @Serializable(with = FlexDouble::class) val gross: Double? = null,
    @Serializable(with = FlexDouble::class) val vatRate: Double? = null,
    @SerialName("vat_rate") @Serializable(with = FlexDouble::class) val vatRateSnake: Double? = null,
    @Serializable(with = FlexBool::class) val lowest: Boolean? = null,
    @Serializable(with = FlexBool::class) val off: Boolean? = null,
) {
    val seller_ get() = sellerId ?: sellerIdSnake
    val unit get() = unitPrice ?: unitPriceSnake
    val rate get() = vatRate ?: vatRateSnake
    /** The pick's value on `award/` `selections`: `{seller_id, sku}` — keyed "sellerId|sku" on the page. */
    val key get() = (seller_ ?: "") + "|" + (sku ?: "")
}

/** `carried {fromQuote, validUntil}` — a binding offer carried from the source list's quote. */
@Serializable
data class PLCarried(
    val fromQuote: String? = null,
    @SerialName("from_quote") val fromQuoteSnake: String? = null,
    val validUntil: String? = null,
    @SerialName("valid_until") val validUntilSnake: String? = null,
) {
    val quote get() = fromQuote ?: fromQuoteSnake
    val until get() = validUntil ?: validUntilSnake
}

/** `proposal.matrix` (ledger 94, Django compare.py) — passed through as computed, so its keys are snake_case. */
@Serializable
data class PLMatrixMoney(val currency: String? = null, @Serializable(with = FlexDouble::class) val total: Double? = null)

@Serializable
data class PLMatrixQuote(
    @Serializable(with = FlexString::class) val id: String? = null,
    val number: String? = null,
    @Serializable(with = FlexBool::class) val pdf: Boolean? = null,
)

/** One column: a QUOTE, widest first. `rows` = how many rows it quoted; `all` = the net of everything it quoted, per currency. */
@Serializable
data class PLMatrixSeller(
    @SerialName("seller_id") @Serializable(with = FlexString::class) val sellerIdSnake: String? = null,
    @Serializable(with = FlexString::class) val sellerId: String? = null,
    val lbl: PLLabel? = null,
    @Serializable(with = FlexInt::class) val rows: Int? = null,
    val quote: PLMatrixQuote? = null,
    val all: List<PLMatrixMoney>? = null,
    /** Ledger 302: quoted · waiting · declined and its words — a column is now every firm the request went to. */
    @Serializable(with = FlexString::class) val state: String? = null,
    @Serializable(with = FlexString::class) val stateText: String? = null,
) {
    val id get() = sellerIdSnake ?: sellerId ?: ""
}

/** One row of the request; `cells[i]` belongs to `sellers[i]`, [] = it did not quote. A row nobody quoted stays. */
@Serializable
data class PLMatrixRow(
    @SerialName("item_id") @Serializable(with = FlexString::class) val itemIdSnake: String? = null,
    @Serializable(with = FlexString::class) val itemId: String? = null,
    @SerialName("item_name") val itemNameSnake: String? = null,
    val itemName: String? = null,
    @Serializable(with = FlexDouble::class) val qty: Double? = null,
    val unit: String? = null,
    @Serializable(with = FlexBool::class) val quoted: Boolean? = null,
    val cells: List<List<PLProposalOption>>? = null,
    /** Ledger 302: in the sellers' order — was the row asked of that seller. */
    @Serializable(with = AskedTolerant::class) val asked: List<Boolean?>? = null,
    /** Ledger 303: the empty cell's words, in the sellers' order ("" where a price stands) — printed as sent. */
    @Serializable(with = EmptyTextTolerant::class) val emptyText: List<String>? = null,
) {
    val id get() = itemIdSnake ?: itemId ?: ""
    val name get() = itemNameSnake ?: itemName
    val isQuoted get() = quoted ?: cells.orEmpty().any { it.isNotEmpty() }
}

@Serializable
data class PLMatrixTermCell(
    @Serializable(with = FlexString::class) val text: String? = null,
    @Serializable(with = FlexBool::class) val conflict: Boolean? = null,
    @Serializable(with = FlexBool::class) val fromChat: Boolean? = null,
    @SerialName("from_chat") @Serializable(with = FlexBool::class) val fromChatSnake: Boolean? = null,
) {
    val isFromChat get() = (fromChat ?: fromChatSnake) == true
}

/** One term as a row; `cells[i]` belongs to `sellers[i]`, null = that quote says nothing. */
@Serializable
data class PLMatrixTerm(val key: String? = null, val label: String? = null, val cells: List<PLMatrixTermCell?>? = null)

/** `sellers` and `rows` are the matrix — without them it reads as "no matrix". */
@Serializable
data class PLMatrix(
    val sellers: List<PLMatrixSeller>,
    val rows: List<PLMatrixRow>,
    val terms: List<PLMatrixTerm>? = null,
)

/** An odd matrix shape decodes as null ("no matrix" — the rows are `proposal.items`) and never sinks the list. */
object PLMatrixTolerant : KSerializer<PLMatrix?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("PLMatrix", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): PLMatrix? {
        val json = decoder as? JsonDecoder ?: return null
        val o = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(PLMatrix.serializer(), o) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: PLMatrix?) = encoder.encodeNull()
}

@Serializable
data class PLProposal(
    val assignments: List<PLAssignment>? = null,
    val sellerTotals: List<PLSellerTotal>? = null,
    val totalsByCurrency: Map<String, Double>? = null,
    val uncovered: List<PLUncovered>? = null,
    val nQuotes: Int? = null,
    val quotes: List<PLQuoteSheet>? = null, // each quote's term sheet (2026-09-30)
    /** Jowi's reason for the recommended coverage — the server's sentence(s), localized (2026-10-29, decision.py); null below one quote and on an ordered list. */
    val reason: String? = null,
    /** Every item with every seller's option — the decision page's rows (2026-10-29). */
    val items: List<PLProposalItem>? = null,
    /** Ledger 94 (2026-11-13): the currency the request named ("" = free) and the server's sentence about prices that came in another one — printed as it arrives. */
    val askedCurrency: String? = null,
    val currencyNote: String? = null,
    /** Ledger 94 (2026-11-14): the comparison as a matrix — rows = the request, columns = the quotes. */
    @Serializable(with = PLMatrixTolerant::class) val matrix: PLMatrix? = null,
    /** Ledger 128 (2026-11-25, `quote_currency.own_rate`): the currency the figures are read in and the ones the buyer writes ITS OWN rate for; null = one currency. The rate stays on the device. */
    @Serializable(with = PLOwnRateTolerant::class) val ownRate: PLOwnRate? = null,
    /** Ledger 204: the request was asked of ONE seller — nothing to compare: no "pick all", the quote reads as the order to approve. */
    @Serializable(with = FlexBool::class) val single: Boolean? = null,
)

/** `proposal.ownRate {base, currencies}` — `currencies` never holds `base` or an empty code. */
data class PLOwnRate(val base: String, val currencies: List<String>)

/** An odd shape reads as "no rate asked" (null) and never sinks the list. */
object PLOwnRateTolerant : KSerializer<PLOwnRate?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("PLOwnRate", PrimitiveKind.STRING)
    private fun text(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content?.trim().orEmpty()
    override fun deserialize(decoder: Decoder): PLOwnRate? {
        val json = decoder as? JsonDecoder ?: return null
        val o = json.decodeJsonElement() as? JsonObject ?: return null
        val base = text(o["base"]).takeIf { it.isNotEmpty() } ?: return null
        val cur = (o["currencies"] as? JsonArray).orEmpty().map(::text).filter { it.isNotEmpty() && it != base }.distinct()
        return PLOwnRate(base, cur).takeIf { cur.isNotEmpty() }
    }
    override fun serialize(encoder: Encoder, value: PLOwnRate?) = encoder.encodeNull()
}

/**
 * `process` (ledger 128, Django `sourcing_sheet.for_buyer`): where the request stands, in counts —
 * the four stages (`state` done | now | next), every row's asked / quotes (`state` none | wait | ok),
 * the non-member firms as counts only (never a name). Every word is the server's; null = the list
 * is not out for quotes.
 */
data class PLProcess(
    val stages: List<PLProcessStage>,
    val rows: List<PLProcessRow>,
    val others: PLProcessOthers?,
    val target: Int?, val quotes: Int?, val asked: Int?, val searching: Int?,
)
data class PLProcessStage(val n: Int, val title: String, val words: String, val state: String)
data class PLProcessRow(val n: Int?, val id: String, val name: String, val qty: Double?, val unit: String, val asked: Int, val quotes: Int, val state: String, val words: String)
data class PLProcessOthers(val asked: Int, val quoted: Int, val declined: Int, val waiting: Int)

/** An odd shape reads as "nothing to draw" (null); a row or a stage that fails is dropped alone. */
object PLProcessTolerant : KSerializer<PLProcess?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("PLProcess", PrimitiveKind.STRING)
    private fun prim(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { it !is JsonNull }
    private fun text(e: JsonElement?) = prim(e)?.content?.trim().orEmpty()
    private fun num(e: JsonElement?) = prim(e)?.content?.toDoubleOrNull()?.takeIf { it.isFinite() }
    private fun int(e: JsonElement?) = num(e)?.toInt()
    override fun deserialize(decoder: Decoder): PLProcess? {
        val json = decoder as? JsonDecoder ?: return null
        val o = json.decodeJsonElement() as? JsonObject ?: return null
        val stages = (o["stages"] as? JsonArray).orEmpty().mapNotNull { e ->
            (e as? JsonObject)?.let { PLProcessStage(int(it["n"]) ?: 0, text(it["title"]), text(it["words"]), text(it["state"]).ifEmpty { "next" }) }
        }
        val rows = (o["rows"] as? JsonArray).orEmpty().mapIndexedNotNull { i, e ->
            (e as? JsonObject)?.let {
                PLProcessRow(
                    int(it["n"]), text(it["id"]).ifEmpty { "#$i" }, text(it["name"]), num(it["qty"]), text(it["unit"]),
                    int(it["asked"]) ?: 0, int(it["quotes"]) ?: 0, text(it["state"]), text(it["words"]),
                )
            }
        }
        val others = (o["others"] as? JsonObject)?.let {
            PLProcessOthers(int(it["asked"]) ?: 0, int(it["quoted"]) ?: 0, int(it["declined"]) ?: 0, int(it["waiting"]) ?: 0)
        }
        return PLProcess(stages, rows, others, int(o["target"]), int(o["quotes"]), int(o["asked"]), int(o["searching"]))
    }
    override fun serialize(encoder: Encoder, value: PLProcess?) = encoder.encodeNull()
}

@Serializable
data class PLRfqDoc(@Serializable(with = FlexString::class) val sellerId: String? = null, val lbl: PLLabel? = null, val number: String? = null, val stored: Boolean? = null)

@Serializable
data class PLSendRow(
    val g: String? = null,
    val seller: String? = null,
    val hover: String? = null,
    val channel: String? = null,
    val status: String? = null,
    val pdf: String? = null,
    val item: String? = null,
    val qty: Double? = null,
    val unit: String? = null,
    val nAlts: Int? = null,
    val alts: String? = null,
    @Serializable(with = FlexString::class) val inv: String? = null,
    val chased: Boolean? = null,
)

@Serializable
data class PLPendingSeller(val lbl: PLLabel? = null, @Serializable(with = FlexString::class) val invId: String? = null, val chased: Boolean? = null)

@Serializable
data class PLShipment(@Serializable(with = FlexString::class) val id: String? = null, val number: String? = null, val status: String? = null, val level: String? = null)

@Serializable
data class PLOrder(
    @Serializable(with = FlexString::class) val id: String? = null,
    val poNumber: String? = null,
    val total: Double? = null,
    val currency: String? = null,
    val escrow: String? = null,
    val lbl: PLLabel? = null,
    val deliveryMode: String? = null,
    val serviceLevel: String? = null,
    val dispatchState: String? = null,
    val hasPdf: Boolean? = null,
    val nLines: Int? = null,
    val shipment: PLShipment? = null,
    /** 2026-10-29: the buyer's own decision (buyer seat only) and the note to this seller. */
    val decisionNote: String? = null,
    val sellerNote: String? = null,
)

/** `POST lists/{id}/requote-skipped/ {carry}` → `{listId, invited, carried[], message}`; 400 + a sentence when the door is closed. */
@Serializable
data class RequoteResult(
    @Serializable(with = FlexString::class) val listId: String? = null,
    val invited: Int? = null,
    val carried: List<RequoteCarried>? = null,
    val message: String? = null,
    val error: String? = null,
)

@Serializable
data class RequoteCarried(@Serializable(with = FlexString::class) val sellerId: String? = null, val seller: String? = null, val number: String? = null)

@Serializable
data class PLVirtualInvite(
    @Serializable(with = FlexString::class) val invitationId: String? = null,
    val name: String? = null,
    val status: String? = null,
    val total: Double? = null,
    val vadeDays: Int? = null,
    val draft: Boolean? = null,
)

@Serializable
data class PLProject(@Serializable(with = FlexString::class) val id: String? = null, val name: String? = null, val isDefault: Boolean? = null)

/**
 * "Kimden teklif isteyelim?" (ledger 123, Django `docs/ios_notes/2026-11-24_kimden_teklif.md`):
 * `summary` is the list's line, `sentence` opens the field, `warning` only says, `canChange` only
 * on a draft. The record (`n`, `firms`, `only`) and `limits` are kept RAW and read only by `QuoteCount` (ledger 318).
 */
@Serializable
data class PLQuoteFrom(
    val sentence: String? = null,
    val summary: String? = null,
    val warning: String? = null,
    @Serializable(with = FlexBool::class) val canChange: Boolean? = null,
    val n: kotlinx.serialization.json.JsonElement? = null,
    val only: kotlinx.serialization.json.JsonElement? = null,
    val firms: kotlinx.serialization.json.JsonElement? = null,
    val limits: kotlinx.serialization.json.JsonElement? = null,
)

/** Jowi's reading of the buyer's sentence: `record` goes back AS IT CAME; a filled `ask` leaves nothing to confirm. */
@Serializable
data class QuoteFromReading(
    val record: kotlinx.serialization.json.JsonObject? = null,
    val summary: String? = null,
    val sentence: String? = null,
    val warning: String? = null,
    val ask: String? = null,
    /** Ledger 243: firms a written name fits (`QuoteFromChoices.of`), the server's sentence above them, "yalnızca" said. */
    val choices: kotlinx.serialization.json.JsonElement? = null,
    /** Ledger 312: named firms not on the buyer's list (`NotInList.names`), raw. */
    val notInList: kotlinx.serialization.json.JsonElement? = null,
    val choose: String? = null,
    @Serializable(with = FlexBool::class) val saidOnly: Boolean? = null,
)

@Serializable
data class QuoteFromResult(
    val success: Boolean? = null,
    val error: String? = null,
    val message: String? = null,
    val reading: QuoteFromReading? = null,
    val quoteFrom: PLQuoteFrom? = null,
)

/** `words` is read before sending; `last` is what is signed — both printed as sent. */
@Serializable
data class PLSingle(
    val seller: String? = null,
    val words: String? = null,
    @Serializable(with = LastQuoteTolerant::class) val last: LastQuote? = null,
)

object PLSingleTolerant : KSerializer<PLSingle?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("PLSingle", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): PLSingle? {
        val json = decoder as? JsonDecoder ?: return null
        val obj = json.decodeJsonElement() as? JsonObject ?: return null
        return runCatching { json.json.decodeFromJsonElement(PLSingle.serializer(), obj) }.getOrNull()
    }
    override fun serialize(encoder: Encoder, value: PLSingle?) = encoder.encodeNull()
}

@Serializable
data class PurchaseListDetail(
    val list: PLInfo? = null,
    val items: List<PLItem>? = null,
    val suggestions: List<PLSuggestion>? = null,
    val proposal: PLProposal? = null,
    val sellerTotals: List<PLSellerTotal>? = null,
    val rfqDocs: List<PLRfqDoc>? = null,
    val sendPreview: List<PLSendRow>? = null,
    /** Ledger 123: how many quotes and, if the buyer cares, from whom — every word the server's. */
    val quoteFrom: PLQuoteFrom? = null,
    /** Ledgers 302 / 307: what the send will do — or still waits for — in the server's sentences. */
    @Serializable(with = SendSummaryTolerant::class) val sendSummary: SendSummary? = null,
    /**
     * Ledger 238: the list goes to ONE member firm whose last quote to this buyer prices every row — the send
     * may be the buyer's signature. Null on most lists; anything but an object reads null.
     */
    @Serializable(with = PLSingleTolerant::class) val single: PLSingle? = null,
    /** Ledger 122: the `~uncovered` group's heading and sentence — the server's words (rows nobody sells are SENT too, Workis sources them). */
    val sourcingTitle: String? = null,
    val sourcingWords: String? = null,
    val sendStatusMode: Boolean? = null,
    val chatUnreadTotal: Int? = null,
    /** The buyer's "Satıcı yazışmaları" rows — one per invited seller. */
    val chatInvites: List<PLChatInvite>? = null,
    /**
     * The currency the request is quoted in (ledger 93, Django 6a6ec710) — at the TOP level, beside
     * `rfqNote`: "TRY" | "USD" | "EUR" | "" = the seller is free; null = an older server.
     * `quoteCurrencies` is the picker's one source; written on a draft only (`note/ {quoteCurrency}`).
     */
    val quoteCurrency: String? = null,
    val quoteCurrencies: List<WorkisUnit>? = null,
    val rfqNote: String? = null,
    val rfqLetter: String? = null,
    val rfqLetterDefault: String? = null,
    val pendingSellers: List<PLPendingSeller>? = null,
    /** Ledger 128: where the request stands (2026-11-25); null = not out for quotes, an odd shape reads as nothing to draw. */
    @Serializable(with = PLProcessTolerant::class) val process: PLProcess? = null,
    val orders: List<PLOrder>? = null,
    val virtualInvites: List<PLVirtualInvite>? = null,
    val projects: List<PLProject>? = null,
    val generalRequirements: List<String>? = null,
) {
    val isDraft get() = list?.status == "draft"
    val isQuoting get() = list?.status == "quoting"
    val isReady get() = (list?.stage ?: "ready") == "ready"
    val isWorking get() = list?.stage in PL_WORKING_STAGES
    /** Catalogue prices are drawn only when the server says so; a missing flag = true. */
    val showsPrices get() = list?.prices ?: true
}

@Serializable
data class PLSearchResult(
    @Serializable(with = FlexString::class) val cpid: String? = null,
    val sku: String? = null,
    val name: String? = null,
    val seller: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    val img: String? = null,
    val already: Boolean? = null,
    // 2026-10-02: the search line's keys are the service's own, SNAKE_CASE (returned raw).
    // `price` is set only when `resolved` (one variant stands); else the count + the range.
    // 2026-10-05 (views.py `_camel_twins`): the camelCase twins ride beside the snake keys —
    // both spellings are read, the camelCase one first.
    @SerialName("sellerId") @Serializable(with = FlexString::class) val sellerIdCamel: String? = null,
    @SerialName("seller_id") @Serializable(with = FlexString::class) val sellerIdSnake: String? = null,
    val resolved: Boolean? = null,
    val variant: String? = null,
    @SerialName("variantName") val variantNameCamel: String? = null,
    @SerialName("variant_name") val variantNameSnake: String? = null,
    @SerialName("nVariants") val nVariantsCamel: Int? = null,
    @SerialName("n_variants") val nVariantsSnake: Int? = null,
    @SerialName("priceFrom") @Serializable(with = FlexDouble::class) val priceFromCamel: Double? = null,
    @SerialName("price_from") @Serializable(with = FlexDouble::class) val priceFromSnake: Double? = null,
    @SerialName("priceTo") @Serializable(with = FlexDouble::class) val priceToCamel: Double? = null,
    @SerialName("price_to") @Serializable(with = FlexDouble::class) val priceToSnake: Double? = null,
) {
    val sellerId get() = sellerIdCamel ?: sellerIdSnake
    val variantName get() = variantNameCamel ?: variantNameSnake
    val nVariants get() = nVariantsCamel ?: nVariantsSnake
    val priceFrom get() = priceFromCamel ?: priceFromSnake
    val priceTo get() = priceToCamel ?: priceToSnake
}

@Serializable
data class PLSearchResults(val results: List<PLSearchResult>? = null)

@Serializable
data class ListCreated(@Serializable(with = FlexString::class) val id: String? = null, @Serializable(with = FlexString::class) val listId: String? = null, val success: Boolean? = null, val message: String? = null, val error: String? = null)

/** `{cpid}` selects the family, `+ sku` chooses the VARIANT (draft only), `{cpid: ""}` unselects;
 *  a search pick adds `sellerId` + `q`. Nulls are not encoded (`explicitNulls = false`). */
@Serializable
data class BindBody(val cpid: String, val sku: String? = null, val sellerId: String? = null, val q: String? = null)

/** `POST lists/{id}/items/` answer — raw keys: `needs_variant` → open that row's variant list. */
@Serializable
data class ListItemAdded(
    val success: Boolean = false,
    val matched: Int? = null,
    @SerialName("item_id") @Serializable(with = FlexString::class) val itemId: String? = null,
    @SerialName("needs_variant") val needsVariant: Boolean? = null,
    /** The new row asks what it is for (2026-10-20) — `askUse` alone; `ask_use` is the web door's key (ledger 67). */
    val askUse: Boolean? = null,
    val message: String? = null,
    val error: String? = null,
)

/** `POST lists/items/{id}/bind/` answer (2026-10-21): `card` = the row's use card AFTER the bind —
 *  "Buna geç" to the card's alternative makes it `fits` + `switched`; another product makes Jowi
 *  read the use again (a new card, or null when it has none). Decoded like the `use/` reply's. */
@Serializable
data class BindReply(
    val success: Boolean = false,
    val matchState: String? = null,
    val card: PLUseCard? = null,
    val error: String? = null,
    val message: String? = null,
)

/** `POST lists/items/{id}/use/` — `{use}` answers, `{skip: true}` closes the question for good. */
@Serializable
data class UseBody(val use: String? = null, val skip: Boolean? = null)

/** `{success, card | null}` — a null card on an answer = Jowi found nothing to say. */
@Serializable
data class UseReply(val success: Boolean = false, val card: PLUseCard? = null, val error: String? = null, val message: String? = null)

/** `POST lists/{id}/rename/ {title}` — draft or quoting only; 400 under two characters, 409 once ordered. */
@Serializable
data class ListRenameBody(val title: String)

/** `lists/{id}/note/`: the note and the letter, or ONLY `quoteCurrency` (ledger 93) — nulls are not sent. */
@Serializable
data class NoteBody(val note: String? = null, val letter: String? = null, val quoteCurrency: String? = null)

@Serializable
data class RequestQuotesBody(
    val excluded: List<String>,
    /** Ledger 238: true ONLY on "Satıcıya gönder" of a one-firm list — the send is the buyer's word; null is not encoded. */
    val sign: Boolean? = null,
)

@Serializable
data class RequestQuotesResult(
    val success: Boolean? = null, val held: Boolean? = null, val invited: Int? = null, val message: String? = null, val error: String? = null,
    /** Ledger 124: why the send was refused — `row_incomplete` opens the row, anything else is only said; null = no key (older server). */
    val code: String? = null,
)

@Serializable
data class AwardResult(
    val success: Boolean? = null, val orderIds: List<@Serializable(with = FlexString::class) String>? = null, val message: String? = null, val error: String? = null,
    /** Ledger 188: `sent_for_approval` (202) = a preparing seat's award waits for a full seat's yes — no `orderIds`, nothing placed. */
    val code: String? = null,
    /** Ledger 300: where the reader stands next — the list's orders once they are born, its quotes while a
     *  preparing seat's send waits. */
    @Serializable(with = WorkisTargetTolerant::class) val target: WorkisTarget? = null,
)

/**
 * Ledger 300 — does this selection sign? true = every chosen seller's quote says `signs`; false = one of them
 * says it does not; null = the server did not say for one of them (or nothing is chosen): the wording stays
 * what it was. This only words the button; the award's answer is what counts.
 */
fun awardSigns(quotes: List<PLQuoteSheet>?, sellers: Collection<String>): Boolean? {
    if (sellers.isEmpty()) return null
    var all = true
    for (id in sellers.toSet()) {
        val s = quotes?.firstOrNull { it.seller == id }?.signs ?: return null
        if (!s) all = false
    }
    return all
}

// ---------- Seller quotes ----------

@Serializable
data class InvBuyer(val short: String? = null, val city: String? = null, val hover: String? = null)

/**
 * `listPrice` (2026-09-30) = the seller's own catalogue price for this candidate — it
 * pre-fills an EMPTY unit price on a single-candidate item, never on alternatives.
 * `discountPct` (2026-10-01) = the seller's usual rate on it, a percentage (12 = 12 %).
 */
@Serializable
data class SellerProduct(
    val sku: String? = null, val name: String? = null,
    @Serializable(with = FlexDouble::class) val listPrice: Double? = null, @Serializable(with = FlexDouble::class) val discountPct: Double? = null,
    /** Ledger 92 (Django 6a6ec710, 72bfdf39): the row's currency — the request's, or on a free request the product's own. */
    val currency: String? = null,
    /** The catalogue price in ANOTHER currency as words ("12,50 EUR") — a reference only; `listPrice` is null then, nothing pre-fills. */
    val otherPrice: String? = null,
    /** A percentage (20), null when the product carries none. Prices are always WITHOUT VAT. */
    @Serializable(with = FlexDouble::class) val vatRate: Double? = null,
    /** Ledger 109: the product was born priceless from a request — the seller says its rate on this line. */
    val askVat: Boolean? = null,
)

/**
 * The terms born with the quote (2026-09-30), frozen at award for both seats.
 * `warrantyMonths` 0 = "garanti yok", null = not stated; empty `returnsText` = platform standard.
 * The sent quote echoes them AS STORED — snake_case (`warranty_months`) on Django today
 * (`_serialize_quote` passes `metadata.terms` through) — so both spellings are read.
 */
@Serializable
data class QuoteTerms(
    val packaging: String? = null,
    @SerialName("warrantyMonths") @Serializable(with = FlexString::class) private val monthsCamel: String? = null,
    @SerialName("warranty_months") @Serializable(with = FlexString::class) private val monthsSnake: String? = null,
    @SerialName("warrantyText") private val warrantyTextCamel: String? = null,
    @SerialName("warranty_text") private val warrantyTextSnake: String? = null,
    @SerialName("returnsText") private val returnsTextCamel: String? = null,
    @SerialName("returns_text") private val returnsTextSnake: String? = null,
) {
    val warrantyMonths: Int? get() = (monthsCamel ?: monthsSnake)?.trim()?.toIntOrNull()
    val warrantyText: String? get() = warrantyTextCamel ?: warrantyTextSnake
    val returnsText: String? get() = returnsTextCamel ?: returnsTextSnake
}

/**
 * `requirements` = the buyer's demands for THIS item ("1 inç", "yeşil"); `alts` are the
 * FITTING VARIANTS once the size resolved, otherwise the family (2026-09-19).
 */
@Serializable
data class InvListItem(
    val itemName: String? = null,
    @Serializable(with = FlexDouble::class) val qty: Double? = null,
    val unit: String? = null,
    val alts: List<SellerProduct>? = null,
    val requirements: List<String>? = null,
    /** What the buyer said the row is for (ledger 69, Django slice 3): '' when unanswered. */
    val use: String? = null,
    /** The buyer's "acele" on the row (2026-10-29): "ACELE" beside the quantity. */
    val urgent: Boolean? = null,
)

/** `listPrice` + `discountPct` echo what the line was priced against (2026-10-01). */
@Serializable
data class QuoteLine(
    val sku: String? = null,
    val name: String? = null,
    @Serializable(with = FlexDouble::class) val qty: Double? = null,
    @Serializable(with = FlexDouble::class) val unitPrice: Double? = null,
    @Serializable(with = FlexDouble::class) val amount: Double? = null,
    @Serializable(with = FlexDouble::class) val listPrice: Double? = null,
    @Serializable(with = FlexDouble::class) val discountPct: Double? = null,
    val currency: String? = null,
    @Serializable(with = FlexDouble::class) val vatRate: Double? = null,
)

/** One VAT group of a sent quote: `rate` is a percentage, `amount` the VAT on that rate's lines. */
@Serializable
data class QuoteVat(
    @Serializable(with = FlexDouble::class) val rate: Double? = null,
    @Serializable(with = FlexDouble::class) val amount: Double? = null,
)

/** One currency of a sent quote (ledger 92): `total` WITHOUT VAT, one `vat` group per rate, `gross` WITH VAT. Currencies are never summed. */
@Serializable
data class QuoteTotal(
    val currency: String? = null,
    @Serializable(with = FlexDouble::class) val total: Double? = null,
    val vat: List<QuoteVat>? = null,
    @Serializable(with = FlexDouble::class) val gross: Double? = null,
)

/** Decodes to null instead of failing the invitation when `totals` is not the expected shape. */
object QuoteTotalsTolerant : KSerializer<List<QuoteTotal>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("QuoteTotals", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<QuoteTotal>? {
        val json = decoder as? JsonDecoder ?: return null
        val arr = json.decodeJsonElement() as? JsonArray ?: return null
        return arr.mapNotNull { el -> runCatching { json.json.decodeFromJsonElement(QuoteTotal.serializer(), el) }.getOrNull() }
    }
    override fun serialize(encoder: Encoder, value: List<QuoteTotal>?) {}
}

@Serializable
data class SellerQuote(
    @Serializable(with = FlexString::class) val id: String? = null,
    val number: String? = null,
    val createdAt: String? = null,
    val offerSku: String? = null,
    val offerName: String? = null,
    @Serializable(with = FlexDouble::class) val price: Double? = null,
    val currency: String? = null,
    @Serializable(with = FlexInt::class) val leadTimeDays: Int? = null,
    val validUntil: String? = null,
    @Serializable(with = FlexInt::class) val vadeDays: Int? = null,
    val deliveryMode: String? = null,
    val note: String? = null,
    val letter: String? = null,
    val lines: List<QuoteLine>? = null,
    @Serializable(with = FlexDouble::class) val total: Double? = null,
    val pdfUrl: String? = null,
    val terms: QuoteTerms? = null, // echoes what was sent (2026-09-30)
    /** Ledger 197: the server's ready sentences of the sent terms, in its order — printed instead of [terms] when filled. */
    @Serializable(with = TermsWordsTolerant::class) val termsWords: List<String>? = null,
    /** Per currency (ledger 92); `currency` above is "" on a quote in several currencies. */
    @Serializable(with = QuoteTotalsTolerant::class) val totals: List<QuoteTotal>? = null,
)

@Serializable
data class InvShipment(@Serializable(with = FlexString::class) val id: String? = null, val number: String? = null, val status: String? = null, val statusLabel: String? = null, val promisedAt: String? = null, val labelUrl: String? = null)

/** The payment term in force — "vade" runs on open account, nothing is ever blocked. */
@Serializable
data class SellerPayment(val mode: String? = null, @Serializable(with = FlexInt::class) val days: Int? = null) // "vade" | "escrow" | ""

@Serializable
data class SellerOrder(
    @Serializable(with = FlexString::class) val id: String? = null,
    val payment: SellerPayment? = null,
    val poNumber: String? = null,
    val poPdfUrl: String? = null,
    @Serializable(with = FlexDouble::class) val total: Double? = null,
    val currency: String? = null,
    val escrowState: String? = null,
    val escrowStateLabel: String? = null,
    val deliveryMode: String? = null,
    val dispatch: String? = null,
    val chatUrl: String? = null,
    val shipment: InvShipment? = null,
    val lines: List<SellerOrderLine>? = null, // canMarkDelivered (2026-10-01) — data/OrderModels.kt
    /** The buyer's note to THIS seller, as the order letter prints it (2026-10-29): "Alıcı notu: …". */
    val buyerNote: String? = null,
    /** Ledger 294: the lines an invoice ends with and the server's one sentence when the order is another sum than the quote ("" = none). */
    val totalRows: List<OrderTotalRow>? = null,
    val quoteGap: String? = null,
)

@Serializable
data class SellerInvitation(
    @Serializable(with = FlexString::class) val id: String? = null,
    val status: String? = null, // invited | viewed | quoted | declined | withdrawn
    val statusLabel: String? = null,
    val createdAt: String? = null,
    @Serializable(with = FlexString::class) val rfqId: String? = null,
    val rfqStatus: String? = null, // open | comparing | awarded
    @Serializable(with = FlexString::class) val caseId: String? = null,
    val caseTitle: String? = null,
    /** Ledger 264: the request's own number as its document prints it ("WTL-202612-265359") — requested of Django, null until sent. */
    val rfqNumber: String? = null,
    /** Ledger 235: the order's word as the server says it ("" without an order · "Sipariş kazanıldı" · "Telefon siparişi"). */
    val wonLabel: String? = null,
    /** An order the seller opened itself (ledger 202) — read, no separate section is drawn for it. */
    @Serializable(with = FlexBool::class) val phoneOrder: Boolean? = null,
    val request: String? = null,
    val buyer: InvBuyer? = null,
    /**
     * 2026-11-19 (ledger 112): the key of this firm's current account with the OTHER firm —
     * sent back as it came (`GET ledger/?firm=`), never parsed or built. null = no account yet
     * (always for a carrier): nothing is drawn.
     */
    @Serializable(with = FlexString::class) val cariFirm: String? = null,
    @Serializable(with = FlexDouble::class) val qty: Double? = null,
    val interpreted: String? = null,
    val imageUrl: String? = null,
    val isListRfq: Boolean? = null,
    val shortlist: List<SellerProduct>? = null,
    val listItems: List<InvListItem>? = null,
    /** The request's own delivery term (the list's project site, else the buyer's address; 2026-09-30). */
    val deliveryPlace: String? = null,
    val defaultLetter: String? = null,
    val rfqPdfUrl: String? = null,
    val quote: SellerQuote? = null,
    val order: SellerOrder? = null,
    val lost: Boolean? = null,
    /** The request says the currency (ledger 92): "TRY" | "USD" | "EUR", or "" = the seller is free and
     *  every line carries its own (`currencies` feeds the per-line picker). */
    val quoteCurrency: String? = null,
    val currencies: List<String>? = null,
    /** The server's sentence for the seller, printed above the prices as sent. */
    /** Ledger 203: the buyer asked this seller AGAIN from an earlier order — one sentence, printed above the form as sent. */
    /** Ledger 204: the unsent form as the page carries it, kept RAW — read only through [standardSeed]. */
    val draft: kotlinx.serialization.json.JsonElement? = null,
    val reorderNote: String? = null,
    /** Ledger 327: why this seller may not quote now (its selling is suspended) — the server's sentence; empty or absent = it may. */
    @Serializable(with = SpecText::class) val whyNoQuote: String? = null,
    val currencyNote: String? = null,
    /** Ledger 109: the rates an `askVat` line picks from — `[{value, label}]`; no fixed list in the app. */
    @Serializable(with = WorkisUnitsTolerant::class) val vatRates: List<WorkisUnit>? = null,
) {
    /** `withdrawn` (2026-10-04, lists_seat.py:116 / quotes_seat.py:299): the buyer took the request
     *  back — closed, no quote form; a quote already given stays on the record. */
    val isWithdrawn get() = status == "withdrawn"
    val isOpen get() = !isWithdrawn && (status == "invited" || status == "viewed")
    /** Ledger 327: open AND the seller may answer it (`whyNoQuote` empty) — the only state that is the seller's move. */
    val mayQuote get() = isOpen && whyNoQuote.isNullOrBlank()
}

@Serializable
data class SellerInvitations(
    val invitations: List<SellerInvitation>? = null,
    /** Ledger 204: what sending MEANS — one sentence printed as sent on top of the quote form; "" = nothing. */
    val signNotice: String? = null,
    /** Whether the seller has ever said its standard terms — decides how the "keep as my standard" switch opens. */
    @Serializable(with = FlexBool::class) val hasStandardTerms: Boolean? = null,
    /** Ledger 238: the quote form's part for a standing price permission; kept RAW — an odd shape = no section. */
    val standing: kotlinx.serialization.json.JsonElement? = null,
    /** The permissions that stand now — only the door's count is read here (`seller/standing/` is the page). */
    val standingPrices: kotlinx.serialization.json.JsonElement? = null,
) {
    val standingForm: StandingForm? get() = StandingForm.from(standing)
    val standingCount: Int get() = (standingPrices as? kotlinx.serialization.json.JsonArray)?.size ?: 0
}

/**
 * Ledger 204: the invitation's `draft` is read for ONE thing — a draft marked `standard: true` is the
 * seller's standard terms, seeding a form nothing was typed in yet (Django `quote_standard.seed`).
 * A typed draft comes from `quote/draft/` as before; an odd shape reads as "no seed".
 */
fun standardSeed(draft: kotlinx.serialization.json.JsonElement?): JsonObject? =
    (draft as? JsonObject)?.takeIf { (it["standard"] as? JsonPrimitive)?.let { p -> !p.isString && p.content == "true" } == true }

@Serializable
data class QuoteSubmitResult(
    val success: Boolean = false, val message: String? = null, val error: String? = null,
    /** Ledger 188: `sent_for_approval` (202) = kept for a full seat's yes, nothing went to the buyer; the sentence is printed all the same. */
    val code: String? = null,
)

@Serializable
data class PolishResult(val suggestion: String? = null, val error: String? = null)

// ---------- Money (JSON numbers on this surface) ----------

object WorkisMoney {
    private fun fmt(): NumberFormat = NumberFormat.getNumberInstance(
        if (ai.workis.jowi.Graph.language.value == "en") Locale.US else Locale("tr", "TR"),
    ).apply { minimumFractionDigits = 2; maximumFractionDigits = 2 }

    /** "4.000,00 USD" in the app language's locale. */
    fun text(value: Double?, currency: String?): String {
        if (value == null) return "—"
        val n = fmt().format(value)
        return if (currency.isNullOrEmpty()) n else "$n $currency"
    }

    fun qty(value: Double?): String {
        if (value == null) return ""
        return if (value == Math.rint(value)) value.toLong().toString() else value.toString()
    }

    private fun appLocale(): Locale = if (ai.workis.jowi.Graph.language.value == "en") Locale.US else Locale("tr", "TR")

    /**
     * A number pre-filled into an EDITABLE field (ledger 99): the in-app language's decimal mark
     * ("865,25" tr · "865.25" en), no grouping, only the decimals it has (four at most).
     */
    fun field(value: Double?): String {
        if (value == null) return ""
        val f = NumberFormat.getNumberInstance(appLocale()).apply { isGroupingUsed = false; minimumFractionDigits = 0; maximumFractionDigits = 4 }
        return f.format(value)
    }

    /**
     * What was typed in a number field, as the wire's number text ("865.25"). The decimal key of
     * the pad follows the DEVICE's region, so both marks are read: with both in the text the LAST
     * one is the decimal mark and the other grouping; one mark once is the decimal mark; one mark
     * repeated is grouping. Anything else goes as typed — the server refuses it in its own words.
     */
    fun wire(typed: String): String {
        var s = typed.filterNot { it.isWhitespace() }
        val commas = s.count { it == ',' }
        val dots = s.count { it == '.' }
        when {
            commas > 0 && dots > 0 -> {
                val decimal = if (s.lastIndexOf(',') > s.lastIndexOf('.')) ',' else '.'
                s = s.filterNot { it == (if (decimal == ',') '.' else ',') }.replace(decimal, '.')
            }
            commas == 1 -> s = s.replace(',', '.')
            commas > 1 -> s = s.filterNot { it == ',' }
            dots > 1 -> s = s.filterNot { it == '.' }
        }
        return s
    }
    fun number(typed: String): Double? = wire(typed).takeIf { t -> t.isNotEmpty() && t.all { it.isDigit() || it == '.' || it == '-' } }?.toDoubleOrNull()

    /** An untouched field is not a change: compared as numbers, not as text. */
    fun changed(typed: String, original: Double?): Boolean {
        if (typed.trim() == field(original)) return false
        val n = number(typed)
        return n == null || n != original
    }

    /** A count with the app language's grouping: "25.315" in Turkish, "25,315" in English. */
    fun count(n: Int): String = NumberFormat.getIntegerInstance(appLocale()).format(n)

    /** A percentage figure (12.5 = 12,5 %) in the app locale, one decimal at most: "12", "5,5". */
    fun pct(value: Double?): String {
        if (value == null) return ""
        val f = NumberFormat.getNumberInstance(
            if (ai.workis.jowi.Graph.language.value == "en") Locale.US else Locale("tr", "TR"),
        ).apply { minimumFractionDigits = 0; maximumFractionDigits = 1 }
        return f.format(java.math.BigDecimal.valueOf(value).setScale(1, java.math.RoundingMode.HALF_UP))
    }

    /**
     * A typed amount with either decimal mark ("1.234,50", "1234.5", "12,5") → BigDecimal, read
     * by [wire]'s rule (both marks → the last is the decimal; one mark once → decimal; repeated →
     * grouping). Null when not a number.
     */
    fun parse(text: String?): java.math.BigDecimal? = wire(text.orEmpty()).takeIf { it.isNotEmpty() }?.toBigDecimalOrNull()

    /** A BigDecimal as an EDITABLE field shows it (ledgers 99/101): [plain], with the app language's decimal mark. */
    fun shown(value: java.math.BigDecimal): String = plain(value).let { if (appLocale() == Locale.US) it else it.replace('.', ',') }

    /** A wire number text (a saved draft's "865.25") as the field shows it; anything else as it is. */
    fun shownWire(text: String): String = text.toBigDecimalOrNull()?.let { shown(it) } ?: text

    /** A BigDecimal as the plain figure a field holds: "88.5", "100" (no exponent, no trailing zeros). */
    fun plain(value: java.math.BigDecimal): String =
        value.stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }.toPlainString()
}

/** Strips the sanitized HTML of the RFQ letter into readable lines. */
fun htmlToPlain(html: String): String =
    html.replace("<br>", "\n").replace("<br/>", "\n").replace("<br />", "\n")
        .replace("</p>", "\n").replace("</li>", "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
        .trim()

typealias JsonBody = JsonObject

/**
 * Ledger 104: every stamp is printed on the READER's clock. An ISO stamp is parsed to an instant
 * and formatted in the device's time zone — never cut out of the string (that prints UTC digits).
 * A bare date (`2026-11-20`: a validity, a due date, a promised day) has no clock and keeps its
 * day. What will not parse is printed as it came. A SENTENCE the server wrote is never re-formatted.
 */
object WorkisClock {
    private val stampFmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
    private val dayFmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")

    /** The instant on the device's clock; null for a bare date, a stamp without an offset, or junk. */
    fun zoned(iso: String?): java.time.ZonedDateTime? {
        if (iso == null || iso.length <= 10) return null
        return runCatching {
            java.time.OffsetDateTime.parse(iso.trim()).atZoneSameInstant(java.time.ZoneId.systemDefault())
        }.getOrNull()
    }

    private fun bare(iso: String): String? =
        runCatching { java.time.LocalDate.parse(iso.trim().take(10)).format(dayFmt) }.getOrNull()

    /** "17.11.2026 11:59" — a stamp with a time; a bare date prints its day. */
    fun stamp(iso: String?): String {
        if (iso.isNullOrEmpty()) return ""
        zoned(iso)?.let { return it.format(stampFmt) }
        // no offset: the digits are all there is — the same day and clock, in the house grammar
        runCatching { return java.time.LocalDateTime.parse(iso.trim()).format(stampFmt) }
        return if (iso.trim().length == 10) bare(iso) ?: iso else iso
    }

    /** "17.11.2026" — the day on the device's clock (near midnight the UTC day is another day). */
    fun day(iso: String?): String {
        if (iso.isNullOrEmpty()) return ""
        zoned(iso)?.let { return it.format(dayFmt) }
        return bare(iso) ?: iso
    }

    /** "11:59" on the device's clock; "" when the stamp carries no readable time. */
    fun clock(iso: String?): String {
        zoned(iso)?.let { return it.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) }
        val t = iso.orEmpty()
        val i = t.indexOf('T')
        return if (i > 0 && t.length >= i + 6) t.substring(i + 1, i + 6) else ""
    }
}

/**
 * Ledger 174 (Django 2026-12-14, `my_agreements.py`): one acceptance of the firm. `latest` = the
 * firm's newest acceptance of that agreement (an absent one reads true); `current` = the version in
 * force is the one this acceptance signed. `pdfUrl` is a token-auth path — fetched by the app and
 * shown inside it, never handed to a browser.
 */
@Serializable
data class MyAgreement(
    @Serializable(with = FlexString::class) val id: String? = null,
    val key: String? = null,
    val title: String? = null,
    @Serializable(with = FlexString::class) val version: String? = null,
    val acceptedAt: String? = null,
    val signer: String? = null,
    val kind: String? = null,
    @Serializable(with = FlexBool::class) val current: Boolean? = null,
    @Serializable(with = FlexBool::class) val latest: Boolean? = null,
    val pdfUrl: String? = null,
) {
    val isLatest get() = latest ?: true
    val isCurrent get() = current == true
}

@Serializable
data class MyAgreements(
    val success: Boolean? = null,
    val error: String? = null,
    val agreements: List<MyAgreement>? = null,
)


/**
 * Ledger 197: `quote.termsWords[{key, label, text}]` → the non-empty `text`s in the server's order (labels are not
 * printed). Absent, empty or another shape reads null — the line built from `terms` then stands.
 */
object TermsWordsTolerant : kotlinx.serialization.KSerializer<List<String>?> {
    override val descriptor: kotlinx.serialization.descriptors.SerialDescriptor =
        kotlinx.serialization.descriptors.PrimitiveSerialDescriptor("TermsWords", kotlinx.serialization.descriptors.PrimitiveKind.STRING)
    override fun deserialize(decoder: kotlinx.serialization.encoding.Decoder): List<String>? {
        val json = decoder as? kotlinx.serialization.json.JsonDecoder ?: return null
        val rows = json.decodeJsonElement() as? kotlinx.serialization.json.JsonArray ?: return null
        return rows.mapNotNull { row ->
            val t = (row as? kotlinx.serialization.json.JsonObject)?.get("text") as? kotlinx.serialization.json.JsonPrimitive
            t?.takeIf { it.isString }?.content?.trim()?.ifEmpty { null }
        }.ifEmpty { null }
    }
    override fun serialize(encoder: kotlinx.serialization.encoding.Encoder, value: List<String>?) = encoder.encodeNull()
}
