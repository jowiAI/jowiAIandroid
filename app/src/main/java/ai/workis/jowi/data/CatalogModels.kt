package ai.workis.jowi.data

import kotlinx.serialization.KSerializer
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
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Seller catalogue — Django docs/WORKIS_PARTNER_API.md §4 (Phases A + B):
 * upload → review → approve, live offers, photos, the maker's web page,
 * teach. Shapes as observed on prod (2026-09-16) are tolerated here:
 * `ingestions[].log` (dicts) and `imageSize` (not a scalar) are simply not
 * declared; `live[].web` is a bare string; `variants[].row` is "" or an int;
 * `families/{id}/` comes wrapped in `{success, family:{…}}`.
 */

/** A number that may arrive as a JSON number, a decimal-as-string ("1250.50"), a locale string
 *  ("1.250,50" / "100,5"), null, or garbage → the value or null, never a decode failure (ledger 72). */
object FlexDouble : KSerializer<Double?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexDouble", PrimitiveKind.DOUBLE)
    override fun deserialize(decoder: Decoder): Double? {
        val json = decoder as? JsonDecoder ?: return decoder.decodeDouble()
        return flexDouble(json.decodeJsonElement())
    }
    override fun serialize(encoder: Encoder, value: Double?) {
        if (value == null) encoder.encodeNull() else encoder.encodeDouble(value)
    }
}

@Serializable
data class CatalogCounts(val proposed: Int? = null, val approved: Int? = null, val liveOffers: Int? = null)

@Serializable
data class CatalogPage(
    val counts: CatalogCounts? = null,
    val ingestions: List<CatalogIngestion>? = null,
    val families: List<CatalogFamilyRow>? = null,
    val live: List<CatalogLiveRow>? = null,
    val mode: String? = null,
    @Serializable(with = FlexString::class) val partnerId: String? = null,
    /** The ONE unit list (Django 2026-11-11, ledger 84) — the live row editor's Birim picker; absent on
     *  an older answer = the unit is shown, not editable. */
    @Serializable(with = WorkisUnitsTolerant::class) val units: List<WorkisUnit>? = null,
    /** The product's VAT rates (ledger 96): `value` a percent as a number, `label` in the reader's
     *  language. The app keeps no rate list of its own. */
    @Serializable(with = WorkisUnitsTolerant::class) val vatRates: List<WorkisUnit>? = null,
    /** The currencies a product may be priced in (ledger 96) — the pickers' only source. */
    @Serializable(with = StringsTolerant::class) val currencies: List<String>? = null,
)

/** A list of plain strings read leniently: blanks and non-strings dropped; any other shape = null. */
object StringsTolerant : KSerializer<List<String>?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("StringsTolerant", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): List<String>? {
        val json = decoder as? JsonDecoder ?: return null
        val arr = json.decodeJsonElement() as? kotlinx.serialization.json.JsonArray ?: return null
        return arr.mapNotNull { e ->
            (e as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }
        }
    }
    override fun serialize(encoder: Encoder, value: List<String>?) = encoder.encodeNull()
}

/**
 * The two lists of the last `GET seller/catalog/` (ledger 96), kept for the sheets that open
 * outside the catalogue screen (the family's code sheet). Empty until a catalogue answered —
 * a picker then only offers the value the row already carries.
 */
object CatalogChoices {
    @Volatile var vatRates: List<WorkisUnit> = emptyList()
    @Volatile var currencies: List<String> = emptyList()
}

@Serializable
data class CatalogWebFetch(
    val status: String? = null,
    @Serializable(with = FlexInt::class) val total: Int? = null,
    @Serializable(with = FlexInt::class) val done: Int? = null,
    @Serializable(with = FlexInt::class) val found: Int? = null,
    /** Minutes left of the background web run (Django 2026-11-01, ledger 81) — updated at every
     *  family, 0 when done. Printed as sent, never computed here. */
    @Serializable(with = FlexInt::class) val etaMinutes: Int? = null,
)

@Serializable
data class CatalogPageMapEntry(
    val page: Int? = null,
    val archetype: String? = null,
    val fams: Int? = null,
    val webOk: Int? = null,
    val webName: Int? = null,
    val webNone: Int? = null,
    val imgBad: Int? = null,
)

/** One section of a big document's contents page (`status == "plan"`); `ingestionId` is set once it has its own row. */
@Serializable
data class CatalogPlanSection(
    val n: Int? = null,
    val title: String? = null,
    val cats: List<String>? = null,
    val pageFrom: Int? = null,
    val pageTo: Int? = null,
    val pages: Int? = null,
    @Serializable(with = FlexString::class) val ingestionId: String? = null,
)

@Serializable
data class CatalogIngestion(
    @Serializable(with = FlexString::class) val id: String? = null,
    /** The document's NAME (Django 2026-09-22) — never assembled from filename / kind / brandHint. */
    val label: String? = null,
    val filename: String? = null,
    val kind: String? = null,
    val status: String? = null, // created | running | review | failed | plan | queued | cancelled
    /** `status`, or `stalled` when a running row's heartbeat is > 3 min old (2026-09-27) — the label and the polling read THIS. */
    val effectiveStatus: String? = null,
    // which doors are open — the server's word, never derived from the status
    val canResume: Boolean? = null,
    val canCancel: Boolean? = null,
    val canDelete: Boolean? = null,
    val currentPage: Int? = null,
    val totalPages: Int? = null,
    val errorPages: Int? = null, // pages that failed — retried first on resume
    val heartbeatAt: String? = null,
    val runError: String? = null, // why a failed run failed (server-localized)
    /** A SECTION run of a big document: `parentId` = the document, `sectionTitle` = the row's name. */
    @Serializable(with = FlexString::class) val parentId: String? = null,
    val sectionTitle: String? = null,
    val plan: List<CatalogPlanSection>? = null,
    val brandHint: String? = null,
    val webFetch: CatalogWebFetch? = null,
    val pageMap: List<CatalogPageMapEntry>? = null,
) {
    /** `effectiveStatus` first, the raw status for a row from before the field existed. */
    val state: String get() = effectiveStatus?.takeIf { it.isNotEmpty() } ?: status.orEmpty()
    /** Pages are still being read (or wait their turn) — keep polling. */
    val isRunning get() = state == "created" || state == "running" || state == "queued"
    val isSection get() = !parentId.isNullOrEmpty()
}

@Serializable
data class CatalogWebImage(val url: String? = null, val key: String? = null)

/**
 * The maker's technical data sheet behind the page (Django 2026-11-01, ledger 81): the detail
 * carries `{url, pages, lang}`, the grid row a bare URL string, the ingestion's web list a bare
 * `true|false` (`flag`). `url` empty = no sheet (`confidence` "name" never searches one).
 */
data class CatalogDatasheet(val url: String? = null, val pages: Int? = null, val lang: String? = null, val flag: Boolean? = null)

/**
 * The maker's web page — a dict on rows and the detail, a bare string on the
 * live rows (a confidence word or a URL). `images` is a count on the row and a
 * list on the detail.
 */
@Serializable(with = CatalogWebSerializer::class)
data class CatalogWeb(
    val url: String? = null,
    val confidence: String? = null, // exact | name | none | ''
    val pasted: Boolean? = null,
    val images: Int? = null,
    val imageList: List<CatalogWebImage>? = null,
    val tableRows: Int? = null,
    val codesMatched: List<String>? = null,
    val table: List<List<String>>? = null,
    val datasheet: CatalogDatasheet? = null,
    // ledger 169: `site` = the one site page, photos and data sheet came from; `link` = the
    // PAGE link a person wrote (the link field starts with it). "" or absent when none.
    val site: String? = null,
    val link: String? = null,
)

object CatalogWebSerializer : KSerializer<CatalogWeb> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CatalogWeb", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): CatalogWeb {
        val json = decoder as? JsonDecoder ?: return CatalogWeb(confidence = decoder.decodeString())
        return fromElement(json.decodeJsonElement())
    }

    fun fromElement(el: JsonElement): CatalogWeb {
        if (el is JsonPrimitive) {
            val s = el.content
            return if (s.startsWith("http")) CatalogWeb(url = s) else CatalogWeb(confidence = s.takeIf { it.isNotEmpty() && it != "null" })
        }
        val o = el as? JsonObject ?: return CatalogWeb()
        fun str(k: String) = (o[k] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
        fun int(k: String) = (o[k] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content?.toDoubleOrNull()?.toInt()
        val images = o["images"]
        return CatalogWeb(
            url = str("url"),
            confidence = str("confidence"),
            pasted = (o["pasted"] as? JsonPrimitive)?.booleanOrNull,
            images = (images as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content?.toDoubleOrNull()?.toInt()
                ?: (images as? JsonArray)?.size,
            imageList = (images as? JsonArray)?.mapNotNull { it as? JsonObject }?.map {
                CatalogWebImage(url = (it["url"] as? JsonPrimitive)?.content, key = (it["key"] as? JsonPrimitive)?.content)
            },
            tableRows = int("tableRows"),
            codesMatched = (o["codesMatched"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content },
            table = (o["table"] as? JsonArray)?.mapNotNull { row -> (row as? JsonArray)?.map { (it as? JsonPrimitive)?.content ?: it.toString() } },
            datasheet = datasheet(o["datasheet"]),
            site = str("site"),
            link = str("link"),
        )
    }

    /** `{url, pages, lang}` on the detail, a URL string on the grid row, a bool on the web list; anything else null. */
    private fun datasheet(el: JsonElement?): CatalogDatasheet? = when (el) {
        is JsonObject -> {
            fun str(k: String) = (el[k] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
            CatalogDatasheet(url = str("url"), pages = flexInt(el["pages"]), lang = str("lang"))
        }
        is JsonNull -> null
        is JsonPrimitive -> if (el.isString) CatalogDatasheet(url = el.content) else el.booleanOrNull?.let { CatalogDatasheet(flag = it) }
        else -> null
    }

    override fun serialize(encoder: Encoder, value: CatalogWeb) = encoder.encodeString(value.url ?: value.confidence.orEmpty())
}

/** One attribute of a variant (Django 2026-09-27: every attribute is shown, no filters). */
data class CatalogAttr(val label: String, val value: String)

/**
 * `live[].attrs` arrives as ready rows `[{label, value}]` in source order; the
 * family detail's `variants[].attrs` is still the raw dictionary (snake_case
 * keys, any scalar value) — read here as rows too, a snake_case key spaced
 * (`size_mm` → "size mm"), a page header kept as printed. kotlinx keeps a JSON
 * object's key order, so the dictionary keeps the server's order here (iOS
 * loses it and sorts). Anything else decodes to no rows.
 */
@Serializable(with = CatalogAttrsSerializer::class)
data class CatalogAttrs(val rows: List<CatalogAttr> = emptyList())

object CatalogAttrsSerializer : KSerializer<CatalogAttrs> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CatalogAttrs", PrimitiveKind.STRING)

    /** A value as printed: "15.2", "3X", "238x370x87"; a bool as ✓ / ✗. */
    private fun scalar(el: JsonElement?): String? {
        val p = el as? JsonPrimitive ?: return null
        if (p is JsonNull) return null
        if (!p.isString) {
            p.booleanOrNull?.let { return if (it) "✓" else "✗" }
            p.content.toDoubleOrNull()?.let { return WorkisMoney.qty(it) }
        }
        return p.content
    }

    override fun deserialize(decoder: Decoder): CatalogAttrs {
        val json = decoder as? JsonDecoder ?: return CatalogAttrs()
        val rows = when (val el = json.decodeJsonElement()) {
            is JsonArray -> el.mapNotNull { r ->
                val o = r as? JsonObject ?: return@mapNotNull null
                val l = scalar(o["label"])?.trim().orEmpty()
                val v = scalar(o["value"])?.trim().orEmpty()
                if (l.isEmpty() || v.isEmpty()) null else CatalogAttr(l, v)
            }
            is JsonObject -> el.mapNotNull { (k, raw) ->
                val key = k.trim()
                val v = scalar(raw)?.trim().orEmpty()
                if (key.isEmpty() || v.isEmpty()) return@mapNotNull null
                val isSnake = key.all { it.isLowerCase() || it.isDigit() || it == '_' }
                CatalogAttr(if (isSnake) key.replace('_', ' ') else key, v)
            }
            else -> emptyList()
        }
        return CatalogAttrs(rows)
    }

    override fun serialize(encoder: Encoder, value: CatalogAttrs) = encoder.encodeString(value.rows.joinToString { "${it.label}: ${it.value}" })
}

@Serializable
data class CatalogFamilyRow(
    @Serializable(with = FlexString::class) val id: String? = null,
    val name: String? = null,
    val code: String? = null,
    val page: Int? = null,
    @Serializable(with = FlexString::class) val ingestionId: String? = null,
    val brand: String? = null,
    val category: String? = null, // the catalogue's own section
    val structure: String? = null, // simple | matrix | kit
    val nVariants: Int? = null,
    val img: String? = null, // image key
    val imgQuality: String? = null, // ok | low | page | ''
    val imgSrc: String? = null, // web | catalog | upload | ''
    val web: CatalogWeb? = null,
    /** Variants whose price the sheet's own row corrected after the read (Django 2026-11-01, §4;
     *  ledger 81) — 0 for a PDF upload; N > 0 draws the beige chip on the row. */
    @Serializable(with = FlexInt::class) val priceFixed: Int? = null,
    /**
     * The Workis group the family lands in on approval (ledger 156). `found == false` = NO group
     * was found: `id` / `name` are only the fallback ("Genel") — never print that name.
     */
    val workisGroup: CatalogWorkisGroup? = null,
)

@Serializable
data class CatalogWorkisGroup(
    @Serializable(with = FlexString::class) val id: String? = null,
    val name: String? = null,
    @Serializable(with = FlexBool::class) val found: Boolean? = null,
    /** The group the seller PROPOSED (ledger 177) while the family still lands in Genel — a name, not a group:
     *  drawn "<name> · onay bekliyor" in the group's place. Empty = none. */
    val draft: String? = null,
)

@Serializable
data class CatalogLiveRow(
    @Serializable(with = FlexString::class) val offerId: String? = null,
    val sku: String? = null,
    val name: String? = null,
    @Serializable(with = FlexDouble::class) val price: Double? = null,
    val currency: String? = null,
    val leadTimeDays: Int? = null,
    @Serializable(with = FlexString::class) val stock: String? = null,
    val published: Boolean? = null,
    /** How the product is SOLD (2026-11-10, ledger 84): one of the unit list ("adet" by default),
     *  and what one unit holds when it is a package ("12 adet", "50 L"). */
    @Serializable(with = FlexString::class) val unit: String? = null,
    @Serializable(with = FlexString::class) val unitContent: String? = null,
    /** The product's own VAT rate, a percent (ledger 96; 20 by default). The price stays net. */
    @Serializable(with = FlexDouble::class) val vatRate: Double? = null,
    /** The seller's usual discount on this variant, a percent; null = no rate (ledger 160; `rows/`, `search/`, `live[]`). */
    @Serializable(with = FlexDouble::class) val discountPct: Double? = null,
    @Serializable(with = FlexString::class) val productId: String? = null,
    @Serializable(with = FlexString::class) val familyId: String? = null,
    val group: String? = null,
    val mainGroup: String? = null,
    val brand: String? = null,
    val img: String? = null,
    val imgQuality: String? = null,
    val imgSrc: String? = null,
    val web: CatalogWeb? = null,
    val webPasted: Boolean? = null,
    val attrs: CatalogAttrs? = null, // every attribute of the variant, ready rows (2026-09-27)
    /** A family with no code of its own whose codes are live under another family (2026-10-28):
     *  `name` is a NOTE SENTENCE, no price or stock — the note where the price goes, "Geri çek" the one action. */
    @Serializable(with = FlexBool::class) val placeholder: Boolean? = null,
)

/**
 * One band of the live catalogue (Django 2026-10-28, `serialize_band`): a family (or a handful
 * folded into one) with its count, picture and brand. Bands arrive in TREE ORDER in slices; the
 * rows behind a band are read only when it is opened (`rows/?src=`). Every field is lenient
 * (ledger 72): a drifted type blanks the field, never the slice — hence the hand decoder.
 */
@Serializable(with = CatalogBandSerializer::class)
data class CatalogBand(
    val group: String? = null,
    val family: String? = null,
    val n: Int? = null,
    val nFamilies: Int? = null,
    val brand: String? = null,
    val productId: String? = null,
    val familyId: String? = null,
    val img: String? = null,
    val imgQuality: String? = null,
    val imgSrc: String? = null,
    val tier: String? = null,
    val groupHint: String? = null,
    val mainGroup: String? = null,
    val mainGroupId: String? = null,
    val mainSector: String? = null,
    val mainParent: String? = null,
    /** The group the seller proposed for a product still in Genel (ledger 177); null / "" = none. */
    val groupDraft: String? = null,
    val web: String? = null,
    val webPasted: Boolean? = null,
    val webImages: Int? = null,
    val src: List<CatalogSrcPair> = emptyList(),
    /** This device's own handle (ledger 178): every decoded band gets a new one; a band redrawn in place keeps
     *  the one it replaced, and with it its open state and rows. Never sent. */
    val uid: Long = 0,
) {
    /** The ONE family behind the band (ledger 208), or null: a band joined from several has no single page to open. */
    val pageFamily: String?
        get() = (if (src.isEmpty()) listOf(familyId) else src.map { it.familyId })
            .filterNotNull().filter { it.isNotEmpty() }.toSet().singleOrNull()
    /** The `rows/?src=` argument: `productId:familyId` pairs, comma-joined (familyId may be empty). */
    val srcQuery: String get() = src.joinToString(",") { "${it.productId.orEmpty()}:${it.familyId.orEmpty()}" }
    /** One band = one (group, family) pair (ledger 178) — how a redrawn band finds the one that stands, and how
     *  an open band is found again after a full read. A band cut over two slices shares it; `uid` tells them apart. */
    val key: String get() = "${group.orEmpty()}\u001F${family.orEmpty()}"
    /** The product has no Workis group of its own (ledger 177): it stands in the sector's fallback `Genel` (the one
     *  group that keeps its name) — or in none. */
    val inGenel: Boolean get() = mainGroup.orEmpty() in GENEL_NAMES
    /** The band's products, once each, in `src` order (`productId` when `src` is empty). */
    val productIds: List<String>
        get() {
            val seen = HashSet<String>()
            return (if (src.isEmpty()) listOf(productId) else src.map { it.productId })
                .filterNotNull().filter { it.isNotEmpty() && seen.add(it) }
        }

    private companion object { val GENEL_NAMES = setOf("", "—", "Genel") }
}

private val bandUids = java.util.concurrent.atomic.AtomicLong(0)
/** A fresh device handle for a decoded band. */
fun nextBandUid(): Long = bandUids.incrementAndGet()

data class CatalogSrcPair(val productId: String? = null, val familyId: String? = null)

object CatalogBandSerializer : KSerializer<CatalogBand> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CatalogBand", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): CatalogBand {
        val json = decoder as? JsonDecoder ?: return CatalogBand()
        val o = json.decodeJsonElement() as? JsonObject ?: return CatalogBand()
        fun t(k: String) = flexText(o[k])
        return CatalogBand(
            group = t("group"), family = t("family"),
            n = flexInt(o["n"]), nFamilies = flexInt(o["nFamilies"]),
            brand = t("brand"), productId = t("productId"), familyId = t("familyId"),
            img = t("img"), imgQuality = t("imgQuality"), imgSrc = t("imgSrc"),
            tier = t("tier"), groupHint = t("groupHint"),
            mainGroup = t("mainGroup"), mainGroupId = t("mainGroupId"), mainSector = t("mainSector"), mainParent = t("mainParent"),
            groupDraft = t("groupDraft"),
            web = t("web"), webPasted = flexBool(o["webPasted"]), webImages = flexInt(o["webImages"]),
            src = (o["src"] as? JsonArray).orEmpty().mapNotNull { e ->
                (e as? JsonObject)?.let { CatalogSrcPair(flexText(it["productId"]), flexText(it["familyId"])) }
            },
            uid = nextBandUid(),
        )
    }
    override fun serialize(encoder: Encoder, value: CatalogBand) = encoder.encodeString(value.key)
}

/** `GET seller/catalog/bands/?cursor&step` → one slice; `next` null = the last one. */
@Serializable
data class CatalogBandsPage(
    val bands: List<CatalogBand>? = null,
    @Serializable(with = FlexInt::class) val next: Int? = null,
    @Serializable(with = FlexInt::class) val done: Int? = null,
    @Serializable(with = FlexInt::class) val total: Int? = null,
)

/** `GET seller/catalog/rows/?src=` → the rows of one opened band. */
@Serializable
data class CatalogRowsPage(val rows: List<CatalogLiveRow>? = null)

/** `GET seller/catalog/search/?q=` → rows, never bands; `near` = no exact match, the nearest; `more` = cut at `limit`. */
@Serializable
data class CatalogSearchPage(
    val rows: List<CatalogLiveRow>? = null,
    @Serializable(with = FlexBool::class) val more: Boolean? = null,
    @Serializable(with = FlexBool::class) val near: Boolean? = null,
    @Serializable(with = FlexInt::class) val limit: Int? = null,
)

@Serializable
data class CatalogSpecAttr(
    @Serializable(with = SpecText::class) val key: String? = null,
    @Serializable(with = SpecText::class) val label: String? = null,
    @Serializable(with = SpecText::class) val value: String? = null,
    @Serializable(with = SpecText::class) val unit: String? = null,
)

/**
 * A product attribute's text as it was read from the document (ledger 208): a string, or a bare
 * number for a price list's numeric column (`"value": 3`) — a whole number without decimals, any
 * other with a comma; a bool reads ✓ / —; null or another shape reads null, never sinks the page.
 */
object SpecText : KSerializer<String?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("SpecText", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): String? {
        val json = decoder as? JsonDecoder ?: return decoder.decodeString()
        return text(json.decodeJsonElement())
    }
    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }
    fun text(el: JsonElement?): String? {
        val p = el as? JsonPrimitive ?: return null
        if (p is JsonNull) return null
        if (p.isString) return p.content
        p.booleanOrNull?.let { return if (it) "✓" else "—" }
        p.content.toLongOrNull()?.let { return it.toString() }
        val d = p.content.toDoubleOrNull() ?: return p.content
        return if (d == Math.rint(d) && kotlin.math.abs(d) < 1e15) d.toLong().toString() else d.toString().replace('.', ',')
    }
}

@Serializable
data class CatalogVariant(
    val code: String? = null,
    val label: String? = null,
    @Serializable(with = FlexDouble::class) val price: Double? = null,
    val currency: String? = null,
    val priceOnRequest: Boolean? = null,
    val kind: String? = null,
    @Serializable(with = FlexString::class) val row: String? = null, // "" or an int
    val attrs: CatalogAttrs? = null, // the raw dictionary today — see CatalogAttrs
)

@Serializable
data class CatalogKnowledge(val kind: String? = null, val textTr: String? = null, val textEn: String? = null)

@Serializable
data class CatalogMedia(
    @Serializable(with = FlexString::class) val id: String? = null,
    val kind: String? = null,
    val key: String? = null,
    val isPrimary: Boolean? = null,
    val note: String? = null,
    val externalUrl: String? = null,
)

@Serializable
data class CatalogFamilyDetail(
    @Serializable(with = FlexString::class) val id: String? = null,
    val name: String? = null,
    val brand: String? = null,
    val code: String? = null,
    val description: String? = null,
    /** The catalogue's own heading, as on the review row (not the Workis group). */
    val category: String? = null,
    val status: String? = null,
    @Serializable(with = FlexString::class) val productId: String? = null,
    /** Goods or a service (ledger 175) — cell field `service`; null = an older server, no choice drawn. */
    val service: Boolean? = null,
    val specAttrs: List<CatalogSpecAttr>? = null,
    val variants: List<CatalogVariant>? = null,
    val knowledge: List<CatalogKnowledge>? = null,
    val media: List<CatalogMedia>? = null,
    val web: CatalogWeb? = null,
    val imageKey: String? = null,
    val imageQuality: String? = null,
    /** The price check against the sheet (Django 2026-11-01, §4; ledger 81) — already applied on the server, the seller only looks. */
    val priceCheck: CatalogPriceCheck? = null,
    /**
     * The same codes are live under ANOTHER brand (ledger 154): nothing is overwritten or renamed until the
     * reader answers through the cell door — field `brandClash`, value `same` | `separate`. null = no question.
     */
    val brandClash: CatalogBrandClash? = null,
) {
    /** The hero (ledger 18): the PRIMARY row of `media[]` — the main photo lives there now, the
     *  one it replaced stays behind it — with `imageKey` only as the fallback. One slot, never two. */
    val heroKey: String? get() = media?.firstOrNull { it.isPrimary == true && !it.key.isNullOrEmpty() }?.key ?: imageKey

    val isLive get() = status == "approved" || !productId.isNullOrEmpty()
}

/** `name` / `brand` = the live product, `newBrand` = this one, `prefix` = what the codes take if "separate". */
@Serializable
data class CatalogBrandClash(
    val name: String? = null,
    val brand: String? = null,
    val newBrand: String? = null,
    private val codes: List<kotlinx.serialization.json.JsonElement>? = null,
    val prefix: String? = null,
) {
    /** The clashing codes as text — a code may arrive as a number. */
    val codeList: List<String>
        get() = codes.orEmpty().mapNotNull { (it as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf { c -> c.isNotEmpty() && c != "null" } }
}

@Serializable
data class CatalogPriceCheck(val fixed: List<CatalogPriceFixed>? = null)

/** One corrected code: `sheet` = the price cell as written in the sheet, `was` = the reader's old value (null = "Workis asks"). */
@Serializable
data class CatalogPriceFixed(
    @Serializable(with = FlexString::class) val code: String? = null,
    @Serializable(with = FlexString::class) val sheet: String? = null,
    @Serializable(with = FlexDouble::class) val was: Double? = null,
)

/**
 * `GET source/{iid}/{page}/` on a SPREADSHEET upload (Django 2026-11-01, ledger 81): JSON
 * `{success, sheet: true, header[], rows[][]}` — the 30–40 row block the product came from.
 * Cells are strings; a number (or bool) is read as its text, null as "".
 */
data class CatalogSheetPage(val header: List<String>, val rows: List<List<String>>)

fun decodeSheetPage(o: JsonObject): CatalogSheetPage? {
    if (flexBool(o["sheet"]) != true) return null
    fun cell(e: JsonElement): String = when (e) {
        is JsonNull -> ""
        is JsonPrimitive -> e.content
        else -> e.toString()
    }
    val header = (o["header"] as? JsonArray)?.map(::cell).orEmpty()
    val rows = (o["rows"] as? JsonArray)?.mapNotNull { r -> (r as? JsonArray)?.map(::cell) }.orEmpty()
    return CatalogSheetPage(header, rows)
}

/** `{success, family:{…}}` on the preview and every cell response; a bare body is accepted too. */
fun decodeFamily(o: JsonObject): CatalogFamilyDetail? {
    val fam = o["family"] as? JsonObject
    return runCatching { WorkisJson.decodeFromJsonElement(CatalogFamilyDetail.serializer(), fam ?: o) }.getOrNull()
        ?.takeIf { fam != null || it.name != null || it.id != null }
}

fun jsonError(o: JsonObject?): String? =
    (o?.get("error") as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
        ?: (o?.get("message") as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content

@Serializable
data class CatalogWebProgressState(val status: String? = null, val total: Int? = null, val done: Int? = null, val found: Int? = null, val at: String? = null)

@Serializable
data class CatalogWebProgress(val success: Boolean? = null, val error: String? = null, val progress: CatalogWebProgressState? = null,
    val site: String? = null) // ledger 169: the upload's one site, "" when the search is open

@Serializable
data class CatalogTeachResult(val success: Boolean? = null, val error: String? = null, val count: Int? = null)

/**
 * `POST upload/` (2026-09-27): `resumed` = the same file (sha256) was uploaded
 * before and ITS run continues — no new row; `planned` = a multi-section
 * document waits for the section choice.
 */
@Serializable
data class CatalogUploadResult(
    val success: Boolean? = null,
    val error: String? = null,
    val message: String? = null,
    @Serializable(with = FlexString::class) val ingestionId: String? = null,
    val resumed: Boolean? = null,
    val planned: Boolean? = null,
)

/** GET console/catalog/sellers/ (Phase C, 2026-09-16): role 3 every seller with a seat, role 4 only the sellers with an active helper grant. */
@Serializable
data class CatalogSeller(
    @Serializable(with = FlexString::class) val partnerId: String? = null,
    val name: String? = null,
    val nProposed: Int? = null,
    val nOffers: Int? = null,
)

@Serializable
data class CatalogSellers(val success: Boolean? = null, val sellers: List<CatalogSeller>? = null)

/** GET company/ → `catalogHelper` (2026-09-15): the seller opens its catalogue to its field lead. */
@Serializable
data class CatalogHelper(
    val available: Boolean? = null,
    val lead: RegionLead? = null,
    val granted: Boolean? = null,
    val grantedAt: String? = null,
    val expiresAt: String? = null,
)

/** console/partners/ rows: the helper grant, when the seller opened its catalogue. */
@Serializable
data class PartnerCatalogHelper(
    val lead: String? = null,
    val since: String? = null,
    /** Ledger 173: open because nobody closed it — `since` is then the firm's own day, not a permission's, and is not printed. */
    @Serializable(with = FlexBool::class) val byDefault: Boolean? = null,
)

/** The step after a technical answer (2026-09-15): the purchasable thing in the pool or a gap. */
@Serializable
data class AskNext(
    val kind: String? = null, // "in_pool" | "gap"
    val item: String? = null,
    val sellers: Int? = null,
    val offers: Int? = null,
    val text: String? = null,
)

/** Every agreement payload's `signatures` block (2026-09-16): the two cards under the text. */
@Serializable
data class SignaturePlatform(val name: String? = null, val title: String? = null, val version: Int? = null, val signedAt: String? = null, val sha: String? = null)

@Serializable
data class SignatureAcceptance(val signerName: String? = null, val acceptedAt: String? = null, val ip: String? = null, val kind: String? = null, val version: Int? = null, val sha: String? = null)

@Serializable
data class SignatureParty(val label: String? = null, val acceptance: SignatureAcceptance? = null)

@Serializable
data class AgreementSignatures(val platform: SignaturePlatform? = null, val party: SignatureParty? = null)

/** "16.09.2026" from an ISO stamp — the paper's date grammar. */
fun shortDate(iso: String?): String {
    val ymd = iso.orEmpty().take(10).split("-")
    return if (ymd.size == 3) "${ymd[2]}.${ymd[1]}.${ymd[0]}" else ""
}

/** Catalogue image keys are percent-encoded on the query (`+` would read as a space). */
fun catalogImageUrl(key: String?, rendition: String = "thumb", seller: String? = null): String? {
    if (key.isNullOrEmpty()) return null
    val k = java.net.URLEncoder.encode(key, "UTF-8")
    return "$WORKIS_ORIGIN/api/v1/workis/image/?k=$k&r=$rendition" + (seller?.let { "&seller=$it" } ?: "")
}

fun catalogSourceUrl(ingestionId: String, page: Int, seller: String? = null): String =
    "$WORKIS_ORIGIN/api/v1/workis/seller/catalog/source/$ingestionId/$page/" + (seller?.let { "?seller=$it" } ?: "")

/**
 * One brand, many spellings → one key (ledger 160; the twin of the web's `brandKey` and Django's
 * `catalog_seat.brand_key`): İ/I and the Turkish letters fold, the legal tail (A.Ş., Ltd., Şti. …)
 * drops, then only a–z0–9 stay.
 */
fun catalogBrandKey(text: String?): String {
    var k = text.orEmpty().replace("İ", "i").replace("I", "ı").lowercase(java.util.Locale.ROOT)
    for ((a, b) in listOf("ı" to "i", "ş" to "s", "ç" to "c", "ğ" to "g", "ö" to "o", "ü" to "u", "â" to "a", "î" to "i", "û" to "u")) k = k.replace(a, b)
    // the combining dot a lower-cased "İ" may leave behind
    k = k.replace("\u0307", "")
    k = Regex("""(^|[^a-z0-9])(a\.?\s?s\.?|ltd\.?|sti\.?|san\.?|tic\.?|ve|inc\.?|gmbh|co\.?|srl|spa)(?![a-z0-9])""").replace(k) { it.groupValues[1] + " " }
    return k.replace(Regex("[^a-z0-9]+"), "")
}

/** `POST seller/catalog/discount/` (ledger 159) → the count, the rate as read, today's rates most common first (`pct` null = no rate). */
data class CatalogDiscountResult(val n: Int, val pct: Double, val was: List<Pair<Double?, Int>>)

fun catalogDiscountResult(o: JsonObject): CatalogDiscountResult {
    fun num(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.toDoubleOrNull()
    return CatalogDiscountResult(
        n = num(o["n"])?.toInt() ?: 0, pct = num(o["pct"]) ?: 0.0,
        was = (o["was"] as? JsonArray).orEmpty().mapNotNull { e -> (e as? JsonObject)?.let { num(it["pct"]) to (num(it["n"])?.toInt() ?: 0) } },
    )
}
