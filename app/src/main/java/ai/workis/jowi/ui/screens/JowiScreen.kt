package ai.workis.jowi.ui.screens

import androidx.compose.material.icons.filled.Add
import ai.workis.jowi.data.WorkisClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.BorderStroke
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import ai.workis.jowi.data.AskLine
import ai.workis.jowi.ui.screens.expert.NoteBand
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.ApiResult
import ai.workis.jowi.data.AskBody
import ai.workis.jowi.data.AskLikeBody
import ai.workis.jowi.data.AskPreviewBody
import ai.workis.jowi.data.AskSeller
import ai.workis.jowi.data.AskNeed
import ai.workis.jowi.data.AskNeedAnswerBody
import ai.workis.jowi.data.AskNeedComponent
import ai.workis.jowi.data.AskNeedQuestion
import ai.workis.jowi.data.AskResponse
import ai.workis.jowi.data.AskDestination
import ai.workis.jowi.data.AskMemory
import ai.workis.jowi.data.AskMemoryChip
import ai.workis.jowi.data.AskNeedBuildBody
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.PaperWhite
import ai.workis.jowi.ui.theme.OnKiremitFill
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import ai.workis.jowi.data.absoluteWorkisUrl
import ai.workis.jowi.data.messageFromBody
import ai.workis.jowi.data.safeCall
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.data.statusMessage
import ai.workis.jowi.ui.components.openInApp
import ai.workis.jowi.ui.theme.Beige
import ai.workis.jowi.ui.theme.BeigeBg
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.data.AskNext
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.style.TextOverflow
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.data.AskOption
import ai.workis.jowi.data.ScreenContext
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import ai.workis.jowi.ui.components.JowiOptions
import ai.workis.jowi.ui.components.JowiWordmark
import androidx.compose.ui.draw.clip
import ai.workis.jowi.ui.components.AnswerText
import ai.workis.jowi.ui.components.ZoomThumb
import ai.workis.jowi.data.AskPick
import ai.workis.jowi.data.AskProduct
import ai.workis.jowi.data.AskProductSeller
import ai.workis.jowi.data.AskVariant
import ai.workis.jowi.data.WorkisMoney
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import kotlinx.serialization.json.JsonPrimitive
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import retrofit2.HttpException
import ai.workis.jowi.ui.theme.readingSize
import androidx.compose.foundation.layout.sizeIn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import ai.workis.jowi.ui.theme.capitals

/** A purchase request read by Jowi — the parsed line + the catalogue's sellers (price-blind). */
data class AskMatch(
    val item: String,
    val qty: String?,
    val unit: String?,
    val nProducts: Int?,
    val approximate: Boolean,
    val listStage: String?,
    val sellers: List<AskSeller>,
    /**
     * The pick list (2026-10-01): one row per product per seller. Empty on
     * history rows the server logged without it — the old shelf draws then.
     */
    val products: List<AskProductSeller> = emptyList(),
    /** One clarifying question with its chips (bare strings → `AskOption.label`). */
    val question: String? = null,
    val options: List<AskOption> = emptyList(),
    /** Where the picks go (ledger 54) — only a LIVE answer carries it; the session keeps it across reloads. */
    val destination: AskDestination? = null,
    /** The firm's own record with the product (ledger 54) — live answers only, like `destination`. */
    val memory: AskMemory? = null,
    /** Ledger 105: the server's "… itibarıyla yeniden eşleştirildi", as it came. */
    val refreshedWords: String? = null,
    /** The purpose the asker chose before the match (ledger 157) — sent back with the ticks; live answers only. */
    val use: String? = null,
    /** Ledger 167: the unit as the reader reads it ("pcs") — the title's word; `unit` is what goes back. */
    val unitLabel: String? = null,
) {
    /** "100 metre · yeşil emici spiral hortum" — `item` no longer carries the quantity. */
    val title: String
        get() {
            val measure = listOfNotNull(qty?.takeIf { it.isNotEmpty() }, (unitLabel?.takeIf { it.isNotEmpty() } ?: unit)?.takeIf { it.isNotEmpty() }).joinToString(" ")
            return listOf(measure, item).filter { it.isNotEmpty() }.joinToString(" · ")
        }
}

/**
 * A trailing full stop or a stray space is not a rewrite. A changed word, an
 * added "?" or "!", or a different case is.
 */
fun materiallyDifferent(typed: String, shown: String): Boolean {
    fun norm(s: String) = s.trim().trimEnd('.', ' ', '\u00A0')
    return norm(typed) != norm(shown)
}

/** ISO-8601 for a turn written right now, so live and history read alike. */
private fun nowStamp(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.ROOT).format(java.util.Date())

/** "HH:mm" under a turn; empty when the stamp is unreadable. */
fun clockOf(at: String?): String = WorkisClock.clock(at) // the reader's clock (ledger 104)

/** "18 Eylül 2026" — the faint separator when the day turns over. */
fun dayOf(at: String?): String {
    // the day on the reader's clock (ledger 104); a stamp without an offset keeps its own day
    val d = WorkisClock.zoned(at)?.toLocalDate()?.toString() ?: at.orEmpty().take(10)
    if (d.length != 10) return ""
    val parsed = runCatching {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).parse(d)
    }.getOrNull() ?: return ""
    val locale = if (ai.workis.jowi.Graph.language.value == "en") java.util.Locale.UK else java.util.Locale("tr", "TR")
    return java.text.SimpleDateFormat("d MMMM yyyy", locale).format(parsed)
}

/**
 * One line of the conversation — server history rows and the live turns
 * share this shape. The thread is the SERVER's (one AskThread per user,
 * shared with the web drawer); nothing is stored on device.
 */
data class JowiLine(
    val id: Long,
    val who: String, // user | jowi | expert | lead
    val text: String = "",
    val original: String? = null, // the typed text when Jowi rewrote it
    val href: String? = null,
    val match: AskMatch? = null,
    val source: String? = null,
    val surface: String? = null,
    val pending: Boolean = false,
    val error: String? = null, // guidance (null answer), never a red error
    val label: String? = null, // "🎓 Uzman doğrulamalı" | "Üretken model bilgisi"
    val handedOff: Boolean = false, // the team holds the question (2026-10-22) → "Ekibe iletildi" in the stamp's slot
    val kb: String? = null, // session key → thumbs
    val verdict: String? = null, // "thanks" | "already"
    val listId: String? = null, // a chat-born purchase list → "Listeyi aç"
    val notInList: List<String> = emptyList(), // named firms not on the buyer's list → "Tedarikçi ekle: name" (ledger 312), the live answer only
    val listWord: String? = null, // the server's word for that door (`targetText`, ledger 313); null = the catalogue's
    val next: AskNext? = null, // the step after a technical answer
    val scene: String? = null, // a launch scene answered (2026-09-27)
    val nextScene: String? = null, // the one after it — "Bir örnek daha"
    val accent: String? = null, // a notification card: "action" | "good" (2026-09-30)
    val question: String? = null, // the asker's text this reply answers
    val options: List<AskOption>? = null, // "which one do you mean?" (2026-09-17)
    val optionPicked: Boolean = false, // a tapped option closes the set
    val at: String? = null, // the turn's stamp; a live turn takes "now"
    /** "Teklif topla" on a match card: the spinner and the list stay on THAT card. */
    val collecting: Boolean = false,
    /** "Teklif topla" came back without a list: the sentence under the card (the server's, else the app's word). */
    val collectError: String? = null,
    // a written record is never deleted (2026-09-18): the server's row id and
    // whether this turn can still be WITHDRAWN into a stub in its place
    val serverId: String? = null,
    val canHide: Boolean = false,
    /** Ledger 105: the server marks the match rows the pull may match again. */
    val canRematch: Boolean = false,
    /** A withdrawn turn's stub: dashed trace where the question stood; "Geri getir" while `canUnhide`. */
    val hidden: Boolean = false,
    val trace: String? = null,
    val canUnhide: Boolean = false,
    /** The salesperson's card (`kind: "need"`, 2026-10-03) — re-drawn in place on each answer. */
    val need: AskNeed? = null,
    /** The buyer's answers to the card's questions, drawn as their bubbles above it. */
    val needAnswers: List<String> = emptyList(),
    val needBusy: Boolean = false,
    val needError: String? = null,
    /** This line's card moved under a later message (the main box changed it, 2026-10-06): its id, so its answers still count. */
    val needMovedId: String? = null,
    /** The card arrived by such a move: `text` is the main box's line ("Kartı güncelledim: …"), not the card's job line. */
    val needAmend: Boolean = false,
    /**
     * Asked with a photo (ledger 119). On the asker's line: the picture just sent (this session)
     * or the firm's own key of it (a history row). On a reply: it answers a photo (`photoAsked`),
     * that photo's key (sent back with the ticks; null when the server could not keep it), what
     * Jowi read it as, the server's word that it can be sourced, and the catalogue products.
     */
    val image: android.graphics.Bitmap? = null,
    val imageKey: String? = null,
    /** The asker's row is a pressed button ("Listeye ekle", ledger 122), not words they typed. */
    val act: String? = null,
    val photoAsked: Boolean = false,
    val photoKey: String? = null,
    val photoItem: String? = null,
    val canSource: Boolean = false,
    val suggestions: List<ai.workis.jowi.data.AskSuggestion> = emptyList(),
    /** The amount read with the item ("20", "çift") — goes back with "Listeye ekle" (ledger 127). */
    val sourceQty: String? = null,
    val sourceUnit: String? = null,
    /** The earlier purchases Jowi found (`kind: "orders"`, ledger 172) — live answer and history row alike. */
    val orders: ai.workis.jowi.data.AskOrders? = null,
)

/** The row's text for a photo sent without words — the server logs the same mark; it is never printed. */
const val PhotoMark = "📷"

/** What a photo answer carried beyond its text — kept for the session by the photo's key (older history rows lack it). */
private data class PhotoExtra(val item: String?, val canSource: Boolean, val suggestions: List<ai.workis.jowi.data.AskSuggestion>)

/**
 * What this session knows of a need card. The history row carries the card and its list since
 * 2026-10-05; this fills only what it lacks — the answers' bubbles, a list built just now, and
 * the job line the answer door re-wrote (`answer`; the row keeps the sentence it was logged with).
 */
private data class KeptNeed(val need: AskNeed, val answers: List<String>, val listId: String?, val text: String? = null)

class JowiViewModel : ViewModel() {
    val lines = mutableStateListOf<JowiLine>()
    var loaded by mutableStateOf(false)
        private set
    var previewing by mutableStateOf(false)
        private set
    /** A MATERIAL rewrite waits for the asker's choice (typed, reading). */
    var clarify by mutableStateOf<Pair<String, String>?>(null)
        private set

    /** A chat-born list opened from the thread — the native list detail as a cover. */
    var openList by mutableStateOf<String?>(null)
    /** Ledger 312: the name whose add sheet is open, with its line. */
    var addSupplier by mutableStateOf<Pair<Long, String>?>(null)
    fun supplierAdded(lineId: Long, name: String) {
        val i = lines.indexOfFirst { it.id == lineId }
        if (i >= 0) lines[i] = lines[i].copy(notInList = lines[i].notInList - name)
    }

    /** "Tekrar al" on an order card (ledger 172): the sheet over the thread; "Listeyi aç" → [openList]. */
    var buyAgain by mutableStateOf<ai.workis.jowi.ui.screens.partner.BuyAgainTarget?>(null)
    /** The reader has a Siparişler page (Pazar is a firm's): the card's order doors are drawn only then. */
    var ordersPage by mutableStateOf(false)

    /** Bumped whenever something lands at the BOTTOM — older pages prepend and must not scroll. */
    var scrollTick by mutableStateOf(0)
        private set
    /** A server sentence to show once (a 400's reason, "Sorunuz ekibe yeniden iletildi."). */
    var note by mutableStateOf<String?>(null)
    var noteRes by mutableStateOf<Int?>(null)

    // "Eski kayıtları yükle": the archive paged backwards until `nextBefore` is null
    var loadingOlder by mutableStateOf(false)
        private set
    var noOlder by mutableStateOf(false)
        private set
    private var nextBefore: String? = null

    /** The scope picker: "Genel" drops `ctxList`; a newly opened list starts scoped. */
    var scopeGeneral by mutableStateOf(false)
    var scopeFor: String? = null

    /**
     * The match card's pick list (2026-10-01): ticks and chosen variants per
     * product row, keyed by the card's text key + seller + product — `lines` is
     * rebuilt on every history reload (fresh ids), these survive it. Session
     * only: history rows carry no `products`. No entry = the server's default
     * (ticked, unticked when `approximate`; the variant `selectedSku`).
     */
    val pickTicks = mutableStateMapOf<String, Boolean>()
    /** The chosen variant SKU; "" = "leave it to the seller". */
    val pickSkus = mutableStateMapOf<String, String>()

    /**
     * Need cards whose "+ N kalem daha" was opened while a question is still open (web
     * 2026-10-18) — session state, survives history reloads.
     */
    val needUnfolded = mutableStateListOf<String>()
    /**
     * The need cards of this session by needId — their latest reading, the answers given and
     * the list built. `lines` is rebuilt on every history reload; this outlives it.
     */
    private val keptNeeds = HashMap<String, KeptNeed>()

    // ---- asking with a photo (ledger 119) ----
    /** The photo chosen and not sent yet — it waits above the ask field. */
    var staged by mutableStateOf<StagedPhoto?>(null)
    /** The picker's file could not be opened — the app's own sentence, nothing reached the server. */
    var photoUnreadable by mutableStateOf(false)
    /** Where a photo's request stands: "upload" until the last byte has left, then "reading". */
    var photoStage by mutableStateOf<String?>(null)
        private set
    private val photoExtras = HashMap<String, PhotoExtra>()

    fun stage(p: StagedPhoto?) { photoUnreadable = p == null; if (p != null) staged = p }

    /** The waiting photo goes out with the words, or alone — never through the compose-time rewrite. */
    fun sendStaged(typed: String) {
        val p = staged ?: return
        if (hasPending || clarify != null || previewing) return
        staged = null; photoUnreadable = false
        send(typed.trim(), null, photo = p)
    }

    /** What a `canSource` reply would source: what Jowi read the photo as, or a near-products card's item (ledger 121). */
    fun sourceItem(line: JowiLine): String? = (line.photoItem ?: line.match?.item)?.takeIf { it.isNotEmpty() }

    /**
     * A catalogue product under an identification answer ASKS (ledger 120): its name as a new
     * visible turn, `{q: name, hint: name}` — `hint` always reads as a product request — with no
     * list context; the match card comes back.
     */
    fun askSuggestion(name: String) {
        if (name.isEmpty() || hasPending) return
        send(name, null, hint = name, unscoped = true)
    }

    /**
     * "Listeye ekle" where no seller carries the item — under a photo answer, or as the second
     * action of a card of NEAR products: `{q: item, item, createList, photoKey?}`, no product
     * picked, a turn of its own.
     */
    fun sourceFromPhoto(line: JowiLine) {
        val item = sourceItem(line) ?: return
        if (hasPending) return
        send(item, null, createList = true, item = item, photoKey = line.photoKey, unscoped = true,
            qty = line.sourceQty, unit = line.sourceUnit)
    }

    /** That request was made (this session or an earlier one): the door is gone. */
    fun sourcedLater(line: JowiLine): Boolean {
        val i = lines.indexOfFirst { it.id == line.id }
        val item = sourceItem(line)
        return i >= 0 && lines.drop(i + 1).any { it.question == item && it.listId != null }
    }

    private var nextId = 1L
    private fun newId() = nextId++
    private val lang get() = Graph.language.value
    private val hasPending get() = lines.any { it.pending || it.needBusy }
    /** A turn or a need card's call is in flight — every door waits. */
    val busy get() = hasPending

    /** The page the asker came from; a seller's catalogue screens say "products". */
    private fun askPage(ctx: ScreenContext.Snapshot?): String =
        if (ctx?.screen?.startsWith("seller.product") == true) "products" else ScreenContext.page ?: "lists"

    /** The open list rides as `ctxList` while the scope stays on it. */
    private fun ctxList(): String? = if (scopeGeneral) null else ScreenContext.openListId

    /**
     * The screen the asker came from (ledger 246): while its name is the scope (no list open) and the
     * asker chose "Genel", the ask goes without `screen` / `state` / `visible`.
     */
    private fun screenCtx(): ScreenContext.Snapshot? =
        ScreenContext.current?.takeUnless { scopeGeneral && ScreenContext.openListId == null && it.title != null }

    /**
     * Which list (2026-10-02): asked from an open DRAFT list with the scope on it, the picks
     * join THAT list; anywhere else a new list named by the item (no `title`). A listId no
     * longer open silently becomes a new list server-side — `appended` says which.
     */
    private fun draftScope(): String? = ctxList()?.takeIf { ScreenContext.openListDraft }

    /** Server rows → lines; each reply remembers the question it answers ("Teklif topla" resends it). */
    private fun fromServer(
        rows: List<AskLine>,
        kept: Map<String, Pair<List<AskOption>, Boolean>> = emptyMap(),
        keptMatch: Map<String, Pair<AskMatch, Boolean>> = emptyMap(),
    ): List<JowiLine> {
        val out = ArrayList<JowiLine>(rows.size)
        var lastQ: String? = null
        var lastPhoto: String? = null
        rows.forEach { l ->
            // a withdrawn turn: a stub in its place, the answer rows folded into it
            if (l.hidden == true) {
                out += JowiLine(
                    id = newId(), who = "user", hidden = true, trace = l.trace?.takeIf { it.isNotEmpty() },
                    canUnhide = l.canUnhide == true, serverId = l.id, at = l.at,
                )
                return@forEach
            }
            val match = if (l.kind == "match") AskMatch(
                l.item.orEmpty(), l.qty, l.unit, l.nProducts, l.approximate == true, l.listStage, l.sellers.orEmpty(),
                products = l.products.orEmpty(), question = l.question, options = l.options.orEmpty(),
                refreshedWords = l.refreshedWords?.takeIf { it.isNotBlank() }, unitLabel = l.unitLabel,
            ) else null
            val isUser = l.who == "user"
            // the management's own line (`kind: "desk_notice"`, ledger 327): not an answer to the question above it
            val desk = l.kind == "desk_notice"
            var line = JowiLine(
                id = newId(), who = if (desk) "desk" else l.who ?: "jowi", text = l.text.orEmpty(),
                original = l.qOriginal, href = l.href?.takeIf { it.isNotEmpty() },
                match = match, source = l.source, surface = l.surface, label = l.label, kb = l.kb,
                handedOff = l.handedOff == true || l.source == "handoff",
                listId = l.listId?.takeIf { it.isNotEmpty() }, listWord = l.targetText?.takeIf { it.isNotBlank() }, next = l.next,
                scene = l.scene, nextScene = l.nextScene?.takeIf { it.isNotEmpty() }, accent = l.accent,
                question = if (isUser || desk) null else lastQ,
                at = l.at, serverId = l.id, canHide = l.canHide == true,
                canRematch = match != null && l.canRematch == true,
                imageKey = l.imageKey?.takeIf { isUser && it.isNotEmpty() },
                act = l.act?.takeIf { isUser && it.isNotEmpty() },
                orders = l.orders?.takeIf { !isUser },
            )
            // a reply under a photo question answers THAT photo; what the live answer carried
            // beyond its text is the row's when the server sends it, else this session's
            val photo = lastPhoto
            if (!isUser && photo != null) {
                line = line.copy(photoAsked = true, photoKey = photo)
                if (l.source == "photo") {
                    val e = photoExtras[photo]
                    line = line.copy(
                        photoItem = l.item?.takeIf { it.isNotEmpty() } ?: e?.item,
                        canSource = l.canSource ?: (e?.canSource == true),
                        suggestions = l.suggestions ?: e?.suggestions.orEmpty(),
                    )
                }
            }
            // a card of near products says whether its item may be sourced instead (ledger 121)
            if (!isUser && l.kind == "match") l.canSource?.let { line = line.copy(canSource = it) }
            // typed words no catalogue carries (`kind: "miss"`, ledger 127): the same offer as a
            // photo's — the server's `canSource` (false once a list was made), never the source
            if (!isUser && l.kind == "miss") line = line.copy(photoItem = l.item?.takeIf { it.isNotEmpty() }, canSource = l.canSource == true)
            if (!isUser && (l.kind == "miss" || l.kind == "photo")) line = line.copy(sourceQty = l.qty, sourceUnit = l.unit)
            if (!isUser) {
                val key = lastQ.orEmpty() + "\u001F" + l.text.orEmpty()
                kept[key]?.let { (opts, picked) ->
                    line = line.copy(options = opts, optionPicked = picked)
                }
                // the match's product rows are not in the history either: this
                // session's pick list stays on the card it came with
                if (match != null) keptMatch[key]?.let { (m, picked) ->
                    line = if (match.products.isEmpty()) line.copy(match = m.copy(refreshedWords = match.refreshedWords), optionPicked = picked)
                    // a live answer's destination / memory are not in the history row
                    else line.copy(match = match.copy(destination = match.destination ?: m.destination, memory = match.memory ?: m.memory, use = m.use))
                }
                // a need row: the card the row carries (nested `need`, jowi_history.py `row`)
                // and its list (`listId` / `builtListId`); this session's card fills only what
                // the row lacks (the row's id IS the needId — need.py `remember`)
                if (l.kind == "need") {
                    line = line.copy(
                        need = l.need,
                        listId = line.listId ?: l.builtListId?.takeIf { it.isNotEmpty() },
                    )
                    keptNeeds[l.needId ?: l.id.orEmpty()]?.let { k ->
                        // destination / memory ride only on live answers: the session's stay on the card
                        val card = line.need?.let { n -> n.copy(destination = n.destination ?: k.need.destination, memory = n.memory ?: k.need.memory) }
                        line = line.copy(
                            need = card ?: k.need, needAnswers = k.answers,
                            listId = line.listId ?: k.listId,
                            text = k.text?.takeIf { it.isNotEmpty() } ?: line.text,
                            canHide = if (k.listId != null) false else line.canHide,
                        )
                    }
                }
            }
            out += line
            if (isUser) { lastQ = l.text; lastPhoto = line.imageKey }
        }
        return out
    }

    var refreshing by mutableStateOf(false)
        private set

    /**
     * The pull (ledgers 103 / 105): the history is re-read; then the LAST row the server marks
     * `canRematch` is matched again against today's catalogue — one card a pull, a full match run,
     * the indicator stays until it ends — and the thread is read once more, since the row was
     * updated in place. A refusal is the server's sentence as the thread's note; the card stays.
     * The thread stays where the reader pulled it.
     */
    fun refresh() {
        if (hasPending || refreshing || rematching) return
        refreshing = true
        viewModelScope.launch {
            rematchRun(pulled = true, quiet = false)
            refreshing = false
        }
    }

    /** Never two runs at once — the pull's and the tab's share this. */
    private var rematching = false
    private var lastAutoRun = 0L

    private suspend fun rematchRun(pulled: Boolean, quiet: Boolean) {
        rematching = true
        try {
            readHistory(pulled)
            val row = lines.lastOrNull { it.canRematch && !it.serverId.isNullOrEmpty() }?.serverId
            if (row != null && !hasPending) {
                val (r, err) = partnerCall(lang) { Graph.api.askRematch(row) }
                if (r?.success == true) { if (!hasPending) readHistory(pulled) }
                // nobody asked for the tab's own run: its refusal is not printed, the card stays
                else if (!quiet) note = r?.error ?: r?.message ?: err
            }
        } finally { rematching = false }
    }

    /**
     * The tab appears (ledger 106): the pull's run by itself, quietly — at most one automatic run
     * a minute (the pull is not limited); inside the minute, or while a run is on, only the re-read.
     */
    fun appear() {
        if (hasPending) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (rematching || (lastAutoRun != 0L && now - lastAutoRun < 60_000)) { if (!rematching) reload(); return }
        lastAutoRun = now
        viewModelScope.launch { rematchRun(pulled = false, quiet = true) }
    }

    /** The server's thread replaces the local one — except mid-turn. */
    fun reload() {
        if (hasPending) return
        viewModelScope.launch { readHistory(pulled = false) }
    }

    private suspend fun readHistory(pulled: Boolean) {
        when (val r = safeCall(lang) { Graph.api.askHistory() }) {
            is ApiResult.Ok -> {
                // options are not in history rows: keep the ones this session
                // received on the reply they belong to. The clarify sentence
                // repeats, so the key carries the question it answers too.
                val kept = lines.filter { it.who != "user" && it.options != null }
                    .associate { cardKey(it) to (it.options!! to it.optionPicked) }
                val keptMatch = lines.filter { l -> l.who != "user" && l.match?.let { it.products.isNotEmpty() || it.destination != null || it.memory != null || it.use != null } == true }
                    .associate { cardKey(it) to (it.match!! to it.optionPicked) }
                lines.clear()
                nextBefore = null; noOlder = false
                lines += fromServer(r.value.lines.orEmpty(), kept, keptMatch)
                // the server keeps a "Teklif topla" resend as its own question +
                // answer pair; the card that bore the match carries the listId,
                // so the repeat pair is folded away
                val collected = HashMap<String, String>() // question → listId
                // (a need card's list is its own, built from the card — never a resend's)
                lines.forEach { l -> if (l.who != "user" && l.need == null) l.listId?.let { collected[l.question.orEmpty()] = it } }
                foldResends(collected)
                if (!pulled) scrollTick++
            }
            is ApiResult.Err -> Unit // an unreachable history is not an error screen
        }
        loaded = true
    }

    /** One archive page older than what is on screen, prepended; the scroll stays put. */
    fun loadOlder() {
        if (loadingOlder || noOlder) return
        loadingOlder = true
        viewModelScope.launch {
            when (val r = safeCall(lang) { Graph.api.askHistoryArchived(nextBefore) }) {
                is ApiResult.Ok -> {
                    val rows = fromServer(r.value.lines.orEmpty())
                    lines.addAll(0, rows)
                    nextBefore = r.value.nextBefore?.takeIf { it.isNotEmpty() }
                    if (nextBefore == null || rows.isEmpty()) noOlder = true
                }
                is ApiResult.Err -> note = r.message
            }
            loadingOlder = false
        }
    }

    /** "Arşivle": nothing is deleted — the open history closes into the archive and a new one starts. */
    fun archive() {
        viewModelScope.launch {
            val ok = runCatching { Graph.api.askHistoryArchive().success }.getOrDefault(false)
            if (ok) { lines.clear(); nextBefore = null; noOlder = false }
        }
    }

    /** "Soruyu geri çek": the turn becomes the returned stub IN PLACE — no reload. */
    fun hide(line: JowiLine) {
        val id = line.serverId ?: return
        viewModelScope.launch {
            try {
                val r = Graph.api.askHide(id)
                if (!r.success) { note = r.error; return@launch }
                val idx = lines.indexOfFirst { it.id == line.id }
                if (idx < 0) return@launch
                // the question and the answers under it, up to the next question
                var end = idx + 1
                while (end < lines.size && lines[end].who != "user") end++
                repeat(end - idx) { lines.removeAt(idx) }
                // an older server sends no stub: the turn simply leaves
                r.stub?.let { s ->
                    lines.add(idx, JowiLine(
                        id = newId(), who = "user", hidden = true, trace = s.trace?.takeIf { it.isNotEmpty() },
                        canUnhide = s.canUnhide == true, serverId = s.id ?: id, at = s.at ?: line.at,
                    ))
                }
            } catch (e: HttpException) {
                note = messageFromBody(e, lang)
            } catch (e: Exception) {
                note = statusMessage(null, lang)
            }
        }
    }

    /** "Geri getir": the stub becomes the returned rows; a re-opened hand-off says so. */
    fun unhide(line: JowiLine) {
        val id = line.serverId ?: return
        viewModelScope.launch {
            try {
                val r = Graph.api.askUnhide(id)
                if (!r.success) { note = r.error; return@launch }
                val idx = lines.indexOfFirst { it.id == line.id }
                if (idx < 0) return@launch
                val rows = fromServer(r.lines.orEmpty())
                lines.removeAt(idx)
                lines.addAll(idx, rows)
                if (r.lines.orEmpty().firstOrNull()?.handoffReopened == true) noteRes = R.string.ask_handoff_reopened
            } catch (e: HttpException) {
                note = messageFromBody(e, lang)
            } catch (e: Exception) {
                note = statusMessage(null, lang)
            }
        }
    }

    /** "Düzenlemeye dön": the typed text goes back to the field, nothing is sent. */
    fun backToEdit(): String? = clarify?.also { clarify = null }?.first

    /** Move a resend's `listId` onto the match card and drop the repeat pair. */
    private fun foldResends(collected: Map<String, String>) {
        if (collected.isEmpty()) return
        val drop = mutableSetOf<Long>()
        lines.forEachIndexed { i, l ->
            if (l.match == null) return@forEachIndexed
            val listId = collected[l.question.orEmpty()] ?: return@forEachIndexed
            // The folded pair is the turn that DID the work, and the server marks it
            // `canHide: false`. On this screen its question is the surviving one, so
            // the fold hands that word over too — otherwise a question standing above
            // a "Listeyi aç" card would offer "Soruyu geri çek", and withdrawing it
            // would un-fold the repeat right under the trace (3.37). Not a derivation:
            // both words are the server's; the fold only joins them.
            lines[i] = l.copy(listId = l.listId ?: listId, canHide = false)
            // the turn's question is the last user row above the card, not always i-1:
            // a turn can carry a worded answer before its match
            val u = (0 until i).lastOrNull { lines[it].who == "user" }
            if (u != null && lines[u].text == l.question) lines[u] = lines[u].copy(canHide = false)
            // the repeat is the LATER pair with the same question and no match
            lines.forEachIndexed { j, other ->
                if (j > i && other.question == l.question && other.match == null && other.listId == listId) {
                    drop += other.id
                    lines.getOrNull(j - 1)?.takeIf { it.who == "user" && it.text == l.question }?.let { drop += it.id }
                }
            }
        }
        if (drop.isNotEmpty()) lines.removeAll { it.id in drop }
    }

    /**
     * Contract rule: unchanged → send typed; changed but not material → send
     * Jowi's reading with the typed text alongside; material → ask first;
     * preview failure/timeout (10 s) → send typed.
     */
    fun submit(typed: String) {
        if (typed.isBlank() || clarify != null || previewing) return
        previewing = true
        viewModelScope.launch {
            val p = withTimeoutOrNull(10_000) {
                runCatching { Graph.api.askPreview(AskPreviewBody(typed)) }.getOrNull()
            }
            previewing = false
            val reading = p?.qClarified
            if (p?.changed != true || reading.isNullOrEmpty() || reading == typed) {
                send(typed, null)
            } else if (p.material == true) {
                clarify = typed to reading
            } else {
                send(reading, typed)
            }
        }
    }

    fun chooseReading() { clarify?.let { (typed, reading) -> clarify = null; send(reading, typed) } }
    fun chooseOwn() { clarify?.let { (typed, _) -> clarify = null; send(typed, null) } }

    /** "Teklif topla": the same question again with createList — the server opens the chat-born list (pool) or records the demand gap. */
    fun collectQuotes(line: JowiLine) {
        val q = line.question ?: lines.lastOrNull { it.who == "user" }?.text ?: return
        // a card born from a photo: `item` names the row, the list keeps the photo
        // never under a list's scope: with `ctxList` the server answers ABOUT that list and opens none
        if (line.photoAsked) send(line.match?.item?.takeIf { it.isNotEmpty() } ?: q, null, createList = true, item = line.match?.item, photoKey = line.photoKey, unscoped = true)
        else send(q, null, createList = true, unscoped = true)
    }

    /** "Teklif topla" on a match card: the same sentence again, but the answer
     *  stays on THAT card — no new pair is drawn. */
    fun collectQuotesOnCard(line: JowiLine) {
        var q = line.question ?: lines.lastOrNull { it.who == "user" }?.text ?: return
        // a card born from a photo (ledger 119): `item` names the list's row and `photoKey` lets the
        // list keep its photo; a photo sent without words has no `q` (the mark is the row's, not a question)
        val born = line.photoAsked
        if (born && q == PhotoMark) q = ""
        val id = line.id
        val idx = lines.indexOfFirst { it.id == id }
        if (idx < 0 || lines[idx].collecting) return
        // a card with product rows sends its TICKED rows as `picks` — the list is
        // created the web way at once (stage ready); nothing ticked, nothing to ask for
        val picks = line.match?.takeIf { it.products.isNotEmpty() }?.let { tickedPicks(line, it) }
        if (picks != null && picks.isEmpty()) return
        // the card says where its rows go (ledger 54): the chosen draft travels as `listId`,
        // a new list's name as `title`; without `destination` the open draft scope as before
        var into = if (picks != null) draftScope() else null
        var title: String? = null
        val d = line.match?.destination
        if (picks != null && d != null) {
            val key = matchKey(line)
            when (val p = destPick(key, d)) {
                is DestPick.Into -> into = p.id
                DestPick.New -> { into = null; title = destName(key, d).takeIf { it.isNotEmpty() } }
                null -> return // needsChoice: no draft tapped yet
            }
        }
        // a match that followed a chosen purpose (ledger 157): the ticks carry `item`, `use` and
        // `all`, so the row is born answered and never asks "ne için?" again
        val use = if (picks != null) line.match?.use?.takeIf { it.isNotEmpty() } else null
        lines[idx] = lines[idx].copy(collecting = true, collectError = null)
        viewModelScope.launch {
            val ctx = screenCtx()
            var refusal: String? = null
            val r = runCatching {
                Graph.api.ask(
                    AskBody(
                        // no `ctxList` (as iOS): under a list's scope the server answers ABOUT that
                        // list and never reaches the match — the picks opened nothing, silently.
                        // Where the rows go is `listId` / `title` below.
                        q = q, page = askPage(ctx), ctxList = null,
                        createList = true, screen = ctx?.screen, state = ctx?.state,
                        visible = ctx?.visible?.takeIf { it.isNotEmpty() }, seller = ctx?.seller,
                        picks = picks, listId = into, title = title,
                        item = if (born || use != null) line.match?.item?.takeIf { it.isNotEmpty() } else null,
                        photoKey = if (born) line.photoKey else null,
                        use = use, all = if (use != null) true else null,
                    ),
                )
            }.onFailure { e ->
                refusal = (e as? retrofit2.HttpException)?.let { ai.workis.jowi.data.serverSentence(it) }
            }.getOrNull()
            val at = lines.indexOfFirst { it.id == id }
            val opened = r?.listId?.takeIf { it.isNotEmpty() }
            if (at >= 0) {
                // the resend's turn did the work: the server says `canHide: false`, and
                // the card plus the question it stands under inherit it here too — the
                // same word the history read joins on (3.37)
                val sealed = opened != null && r.turn?.canHide != true
                lines[at] = lines[at].copy(
                    collecting = false,
                    listId = opened ?: lines[at].listId,
                    // no list came back: say so under the card — "" = the app's own word
                    collectError = if (opened != null) null else refusal ?: "",
                    canHide = if (sealed) false else lines[at].canHide,
                )
                if (sealed) {
                    val u = (0 until at).lastOrNull { lines[it].who == "user" }
                    if (u != null) lines[u] = lines[u].copy(canHide = false)
                }
            }
        }
    }

    // ---- the pick list (2026-10-01) ----

    /** The card's stable key — the same text key the kept options use. */
    private fun cardKey(line: JowiLine) = line.question.orEmpty() + "\u001F" + line.text

    fun rowKey(line: JowiLine, s: AskProductSeller, p: AskProduct) =
        cardKey(line) + "\u001F" + (s.partnerId ?: s.seller.orEmpty()) + "\u001F" + p.cpid.orEmpty()

    /** Rows arrive ticked; unticked when the judge called the result approximate. */
    fun isTicked(key: String, m: AskMatch) = pickTicks[key] ?: !m.approximate

    /** The chosen variant: the asker's pick, else what the request's size singled out. */
    fun pickedSku(key: String, p: AskProduct) = pickSkus[key] ?: p.selectedSku.orEmpty()

    fun tickedCount(line: JowiLine, m: AskMatch) =
        m.products.sumOf { s -> s.products.orEmpty().count { isTicked(rowKey(line, s, it), m) } }

    /** `picks: [{cpid, sellerId, sku ('' = the family), skus[], name}]`. */
    private fun tickedPicks(line: JowiLine, m: AskMatch): List<AskPick> = m.products.flatMap { s ->
        val sid = s.partnerId?.takeIf { it.isNotEmpty() } ?: return@flatMap emptyList()
        s.products.orEmpty().filter { isTicked(rowKey(line, s, it), m) }.map { p ->
            AskPick(
                cpid = p.cpid.orEmpty(),
                sellerId = sid.toLongOrNull()?.let { JsonPrimitive(it) } ?: JsonPrimitive(sid),
                sku = pickedSku(rowKey(line, s, p), p),
                skus = p.variants.orEmpty().mapNotNull { v -> v.sku?.takeIf { it.isNotEmpty() } },
                name = p.name.orEmpty(),
            )
        }
    }

    // ---- where a card's rows go / the firm's own record (ledger 54) ----

    /** The reader's destination per card ("need:<id>" / "match:<cardKey>") — session state, survives reloads. */
    val destPicks = mutableStateMapOf<String, DestPick>()
    /** A new list's name per card; no entry = `destination.default.title`. */
    val destNames = mutableStateMapOf<String, String>()
    /** The memory chip last tapped per match card (card key → chip id) — its frame marks it. */
    val memoryChipOn = mutableStateMapOf<String, String>()

    fun needKey(n: AskNeed) = "need:" + n.needId
    fun matchKey(line: JowiLine) = "match:" + cardKey(line)

    /** The reader's choice, else the server's default; null = `mode: "ask"` with nothing tapped. */
    fun destPick(key: String, d: AskDestination): DestPick? = destPicks[key] ?: when (d.default?.mode) {
        "into" -> d.default?.listId?.takeIf { it.isNotEmpty() }?.let { DestPick.Into(it) }
        "new" -> DestPick.New
        else -> null
    }

    fun destName(key: String, d: AskDestination): String = (destNames[key] ?: d.default?.title.orEmpty()).trim()

    /** True while the card's button must wait for a draft to be tapped. */
    fun destWaiting(key: String, d: AskDestination?) = d != null && destPick(key, d) == null

    /** `seller` → only that seller's rows · `all` → every row · `except` → every row but that seller's. Nothing is sent. */
    fun applyChip(c: AskMemoryChip, m: AskMatch, line: JowiLine) {
        val pid = c.action?.partnerId?.takeIf { it.isNotEmpty() } ?: c.partnerId
        m.products.forEach { s ->
            val sid = s.partnerId
            val tick = when (c.action?.select) {
                "seller" -> sid != null && sid == pid
                "except" -> sid == null || sid != pid
                else -> true
            }
            s.products.orEmpty().forEach { p -> pickTicks[rowKey(line, s, p)] = tick }
        }
        memoryChipOn[matchKey(line)] = chipId(c)
    }

    /**
     * A chip under the match's one question: the SAME request again with
     * `hint: <chip>`, as a new turn (the API door does not read `hint` yet —
     * requested 2026-10-01; the app sends it as told).
     */
    fun refine(line: JowiLine, chip: AskOption) {
        var q = line.question?.takeIf { it.isNotEmpty() } ?: return
        // a card born from a photo: the picture is not sent again and its words may only point
        // at it ("bundan") — what Jowi read it as is the request the chip narrows; the photo's
        // key rides along so the next card still carries it
        val item = line.match?.item?.takeIf { line.photoAsked && it.isNotEmpty() }
        if (item != null) q = item
        val idx = lines.indexOfFirst { it.id == line.id }
        if (idx >= 0) lines[idx] = lines[idx].copy(optionPicked = true)
        send(q, null, hint = chip.label, photoKey = if (item != null) line.photoKey else null)
    }

    /** The newest answer on screen (a withdrawn stub does not count). */
    fun isLastReply(line: JowiLine) = lines.lastOrNull { it.who != "user" && !it.hidden }?.id == line.id

    /**
     * The open need card's question on the newest reply — the main field answers it (2026-10-06:
     * the server moves the card under the typed message) and its placeholder names it (the web's
     * `syncAsk`, 2026-10-18).
     */
    val openNeedQuestion: AskNeedQuestion?
        get() = lines.lastOrNull { it.who != "user" && !it.hidden }
            ?.takeIf { it.listId == null && !it.needBusy }
            ?.need?.question?.takeIf { it.text.isNotEmpty() }

    /**
     * `ctxNeed` / `chipList`: what a "which list?" chip named (2026-10-06) — its card, or its list,
     * `"none"` sent literally (= a general question). The chip's list wins over the scope picker.
     */
    fun send(
        q: String, original: String?, createList: Boolean = false, hint: String? = null,
        ctxNeed: String? = null, chipList: String? = null,
        item: String? = null, photoKey: String? = null, unscoped: Boolean = false, photo: StagedPhoto? = null,
        qty: String? = null, unit: String? = null,
        use: String? = null, all: Boolean = false,
    ) {
        val now = nowStamp()
        val userId = newId()
        // a photo sent alone: the row is its picture (the server logs the same mark for it)
        val shown = if (photo != null && q.isEmpty()) PhotoMark else q
        lines += JowiLine(id = userId, who = "user", text = shown, original = original?.takeIf { it != q }, at = now, image = photo?.image,
            // a `createList` call without ticks is a button, as the server will log it
            act = if (createList) "add_to_list" else null)
        val pendingId = newId()
        lines += JowiLine(id = pendingId, who = "jowi", pending = true, question = shown, at = now, photoAsked = photo != null || photoKey != null)
        if (photo != null) photoStage = "upload"
        scrollTick++
        viewModelScope.launch {
            val i = { lines.indexOfFirst { it.id == pendingId } }
            try {
                // where the user is (2026-09-17): the server resolves "bu ürün" /
                // "sağ üstteki düğme" against the snapshot the screens wrote
                val ctx = screenCtx()
                // ledger 316: an objection's mark rides this one ask, and is dropped whatever is asked
                val objects = ai.workis.jowi.data.JowiDoor.takeObjection(q)
                val r = if (photo != null) {
                    // multipart: `image` + the same fields as form values. A photo is a product ask
                    // wherever it is sent from — no list / need context travels with it
                    val text = "text/plain".toMediaType()
                    val fields = buildMap {
                        put("q", q.toRequestBody(text))
                        put("page", askPage(ctx).toRequestBody(text))
                        ctx?.screen?.let { put("screen", it.toRequestBody(text)) }
                    }
                    val body = PhotoBody(photo.jpeg) {
                        viewModelScope.launch { if (photoStage == "upload") photoStage = "reading" }
                    }
                    Graph.api.askPhoto(MultipartBody.Part.createFormData("image", "photo.jpg", body), fields)
                } else Graph.api.ask(
                    AskBody(
                        q = q, qOriginal = original?.takeIf { it != q },
                        page = askPage(ctx), ctxList = if (unscoped) null else chipList?.takeIf { it.isNotEmpty() } ?: ctxList(),
                        ctxNeed = ctxNeed?.takeIf { it.isNotEmpty() }, ctxObject = objects,
                        createList = if (createList) true else null,
                        screen = ctx?.screen, state = ctx?.state, visible = ctx?.visible?.takeIf { it.isNotEmpty() },
                        seller = ctx?.seller, hint = hint?.takeIf { it.isNotEmpty() },
                        item = item?.takeIf { it.isNotEmpty() }, photoKey = photoKey?.takeIf { it.isNotEmpty() },
                        // the amount goes back as it came — a number when it reads as one
                        qty = qty?.takeIf { createList && it.isNotEmpty() }?.let {
                            it.toIntOrNull()?.let(::JsonPrimitive) ?: it.toDoubleOrNull()?.let(::JsonPrimitive) ?: JsonPrimitive(it)
                        },
                        unit = unit?.takeIf { createList && it.isNotEmpty() },
                        // the answer to Jowi's one question (ledger 157)
                        use = use?.takeIf { it.isNotEmpty() }, all = if (all) true else null,
                    ),
                )
                if (photo != null) photoStage = null
                val match = if (r.kind == "match") AskMatch(
                    r.item.orEmpty(), r.qty, r.unit, r.nProducts, r.approximate == true, r.listStage, r.sellers.orEmpty(),
                    products = r.products.orEmpty(), question = r.question, options = r.options.orEmpty(),
                    destination = r.destination, memory = r.memory, use = r.use, unitLabel = r.unitLabel,
                ) else null
                // `kind: "ask"` (ledger 157): the answers, then the door past the question — one
                // set of chips; an empty set still marks the turn (no source stamp under it)
                val asked = if (r.kind == "ask") r.askOptions.orEmpty().map { it.copy(all = true) } +
                    listOfNotNull(r.showAll?.copy(all = true, quiet = true)) else null
                val guidance = if (r.answer == null) {
                    r.message?.takeIf { it.isNotEmpty() }
                        ?: if (lang == "en") "Couldn't answer that — try rephrasing." else "Buna cevap veremedim — farklı sorabilirsin."
                } else null
                val idx = i(); if (idx >= 0) lines[idx] = lines[idx].copy(
                    pending = false, text = r.answer.orEmpty(), error = guidance,
                    source = r.source, surface = r.surface, match = match, label = r.label, kb = r.kb,
                    handedOff = r.handedOff == true || r.source == "handoff",
                    listId = r.listId?.takeIf { it.isNotEmpty() }, listWord = r.targetText?.takeIf { it.isNotBlank() }, next = r.next,
                    notInList = ai.workis.jowi.data.NotInList.names(r.notInList),
                    scene = r.scene, nextScene = r.nextScene?.takeIf { it.isNotEmpty() },
                    // a match's chips belong to its card (AskMatch.options), not the clarify set
                    options = asked ?: r.options?.takeIf { it.isNotEmpty() && r.kind != "match" },
                    serverId = r.turn?.answerIds?.firstOrNull(),
                    need = r.need,
                    // a follow-up of a photo card (chip, "Listeye ekle") keeps the key it was sent with
                    photoKey = r.photoKey?.takeIf { it.isNotEmpty() } ?: photoKey?.takeIf { it.isNotEmpty() },
                    photoItem = r.item?.takeIf { (r.source == "photo" || r.kind == "miss") && it.isNotEmpty() },
                    // the button is drawn from `canSource`, whatever the source (ledger 127)
                    canSource = r.canSource == true,
                    sourceQty = r.qty, sourceUnit = r.unit,
                    suggestions = r.suggestions.orEmpty(),
                    orders = r.orders,
                )
                r.photoKey?.takeIf { it.isNotEmpty() }?.let { k ->
                    if (photo != null) lines.indexOfFirst { it.id == userId }.takeIf { it >= 0 }?.let { u -> lines[u] = lines[u].copy(imageKey = k) }
                    if (r.source == "photo") photoExtras[k] = PhotoExtra(r.item, r.canSource == true, r.suggestions.orEmpty())
                }
                r.need?.let { n ->
                    // the main box moved an open card (`source: "need"` + `updated`, 2026-10-06):
                    // the SAME card (its needId) is re-drawn here, under this message — never a
                    // second card. The earlier line keeps its text and its answer bubbles, gives
                    // up the card (and the error that stood on it).
                    val here = i()
                    var moved = false
                    lines.indices.filter { it != here && lines[it].need?.needId == n.needId }.forEach { j ->
                        moved = true
                        if (here >= 0 && lines[here].needError == null) lines[here] = lines[here].copy(needError = lines[j].needError)
                        lines[j] = lines[j].copy(need = null, needMovedId = n.needId, needError = null)
                    }
                    // a fresh card starts bare; a known one keeps its answers and its job line
                    val prev = keptNeeds[n.needId]
                    if (prev != null && (n.destination == null || n.memory == null)) {
                        val keep = n.copy(destination = n.destination ?: prev.need.destination, memory = n.memory ?: prev.need.memory)
                        if (here >= 0) lines[here] = lines[here].copy(need = keep)
                    }
                    if (moved || prev != null) {
                        if (here >= 0) lines[here] = lines[here].copy(needAmend = true)
                        keptNeeds[n.needId] = KeptNeed(if (here >= 0) lines[here].need ?: n else n, needAnswersOf(n.needId), prev?.listId, prev?.text)
                    } else {
                        keptNeeds[n.needId] = KeptNeed(n, emptyList(), null)
                    }
                }
                // the row ids ride in the answer (2026-09-19): "Soruyu geri çek"
                // works the moment the reply lands, no history re-read
                r.turn?.let { t ->
                    val u = lines.indexOfFirst { it.id == userId }
                    if (u >= 0) lines[u] = lines[u].copy(serverId = t.questionId, canHide = t.canHide == true)
                }
                scrollTick++
            } catch (e: HttpException) {
                // a refused photo (400 `code: "photo"`) carries its sentence in `error` — as it came
                if (photo != null) photoStage = null
                val idx = i(); if (idx >= 0) lines[idx] = lines[idx].copy(pending = false, error = messageFromBody(e, lang))
            } catch (e: Exception) {
                if (photo != null) photoStage = null
                val idx = i(); if (idx >= 0) lines[idx] = lines[idx].copy(pending = false, error = statusMessage(null, lang))
            }
        }
    }

    /**
     * A tapped option asks its precise follow-up with the same screen context;
     * the open-ended one (`q == null`) hands the field back to the asker.
     */
    fun pick(line: JowiLine, option: AskOption): Boolean {
        val idx = lines.indexOfFirst { it.id == line.id }
        if (idx >= 0) lines[idx] = lines[idx].copy(optionPicked = true)
        val q = option.q
        if (q.isNullOrEmpty()) return false
        // "which list?" chips (2026-10-06): `need` → `ctxNeed`, `ctxList` → `ctxList`,
        // "none" sent literally (views.py `_ctx_need`, `list_pick`); a clarify chip carries neither
        // …and the answers to a general request's one question carry `use` + `all` (ledger 157)
        send(q, null, ctxNeed = option.need, chipList = option.ctxList, use = option.use, all = option.all)
        return true
    }

    // ---- the need card (2026-10-03) ----

    /**
     * A chip, the typed text or "Atla" → `ask/need/{id}/answer/`; the reply is the same card
     * re-read IN PLACE, the buyer's answer standing above it (or, once the list exists, the
     * list — the door answers `kind: "list"` then).
     */
    fun answerNeed(line: JowiLine, value: String? = null, skip: Boolean = false, skipWord: String = "") {
        val idx = lines.indexOfFirst { it.id == line.id }
        if (idx < 0 || hasPending) return
        val n = lines[idx].need ?: return
        val q = n.question ?: return
        val shown = if (skip) skipWord else value?.trim().orEmpty()
        if (!skip && shown.isEmpty()) return
        lines[idx] = lines[idx].copy(needBusy = true, needError = null)
        viewModelScope.launch {
            val r = needCall { Graph.api.askNeedAnswer(n.needId, AskNeedAnswerBody(q.key, if (skip) null else shown, if (skip) true else null)) }
            val j = lines.indexOfFirst { it.id == line.id }
            if (j < 0) return@launch
            val res = r.first
            if (res == null) { lines[j] = lines[j].copy(needBusy = false, needError = r.second); return@launch }
            lines[j] = lines[j].copy(needBusy = false, needAnswers = lines[j].needAnswers + shown)
            // the answer door's card may come without destination / memory — the card keeps its own
            val old = lines[j].need
            val fresh = res.need?.let { f -> f.copy(destination = f.destination ?: old?.destination, memory = f.memory ?: old?.memory) }
            val lid = res.listId?.takeIf { it.isNotEmpty() }
            when {
                // the job line rides beside the card (api views.py `need_answer` → `answer`)
                fresh != null -> lines[j] = res.answer?.takeIf { it.isNotEmpty() }
                    ?.let { lines[j].copy(need = fresh, text = it, needAmend = false) }
                    ?: lines[j].copy(need = fresh)
                res.kind == "list" && lid != null -> landNeedList(j, lid)
            }
            keepNeed(lines[j])
            if (isLastReply(lines[j])) scrollTick++
        }
    }

    /**
     * "Listeyi kur" → `ask/need/{id}/build/` → `{kind: "list", listId, …}`; the card then does
     * what a `createList` card does: "Listeyi aç" (the list detail polls itself to `ready`).
     */
    fun buildNeed(line: JowiLine) {
        val idx = lines.indexOfFirst { it.id == line.id }
        if (idx < 0 || hasPending) return
        val n = lines[idx].need ?: return
        // where the rows go (ledger 54): the chosen draft (`into`) or the new list's name; an
        // empty name is not sent (the server's default then)
        val body = n.destination?.let { d ->
            val key = needKey(n)
            when (val p = destPick(key, d)) {
                is DestPick.Into -> AskNeedBuildBody(into = p.id)
                DestPick.New -> destName(key, d).takeIf { it.isNotEmpty() }?.let { AskNeedBuildBody(newTitle = it) } ?: AskNeedBuildBody()
                null -> return // needsChoice: no draft tapped yet
            }
        } ?: AskNeedBuildBody()
        lines[idx] = lines[idx].copy(needBusy = true, needError = null)
        viewModelScope.launch {
            val r = needCall { Graph.api.askNeedBuild(n.needId, body) }
            val j = lines.indexOfFirst { it.id == line.id }
            if (j < 0) return@launch
            val lid = r.first?.takeIf { it.kind == "list" }?.listId?.takeIf { it.isNotEmpty() }
            if (lid == null) {
                lines[j] = lines[j].copy(needBusy = false, needError = r.second ?: statusMessage(null, lang))
                return@launch
            }
            lines[j] = lines[j].copy(needBusy = false)
            landNeedList(j, lid)
            keepNeed(lines[j])
            if (isLastReply(lines[j])) scrollTick++
        }
    }

    /** One need door: the answer, or the server's sentence why not (a 400's `error`, else the status line). */
    private suspend fun needCall(call: suspend () -> AskResponse): Pair<AskResponse?, String?> =
        try {
            val r = call()
            if (r.success) r to null else null to (r.message ?: statusMessage(null, lang))
        } catch (e: HttpException) {
            null to messageFromBody(e, lang)
        } catch (e: Exception) {
            null to statusMessage(null, lang)
        }

    /**
     * The card's list exists: its question and footer go, "Listeyi aç" takes over, and the
     * turn did work — neither it nor the question above it can be withdrawn any more.
     */
    private fun landNeedList(j: Int, listId: String) {
        val l = lines[j]
        lines[j] = l.copy(listId = listId, need = l.need?.copy(question = null), canHide = false)
        val u = (0 until j).lastOrNull { lines[it].who == "user" }
        if (u != null) lines[u] = lines[u].copy(canHide = false)
    }

    private fun keepNeed(l: JowiLine) {
        val n = l.need ?: return
        // a card the main box moved: the main box's line is not the card's text, and the answers
        // given where it stood before still belong to it (a reload puts it back on its own row)
        val text = if (l.needAmend) keptNeeds[n.needId]?.text else l.text
        keptNeeds[n.needId] = KeptNeed(n, needAnswersOf(n.needId), l.listId, text)
    }

    /** Every answer given to that card on screen, wherever it stood — in order. */
    private fun needAnswersOf(needId: String): List<String> =
        lines.filter { it.who != "user" && (it.need?.needId ?: it.needMovedId) == needId }.flatMap { it.needAnswers }

    /** 👍 / 👎 — first verdict wins; a 👎 opens a review on the expert side. */
    fun rate(line: JowiLine, up: Boolean) {
        val kb = line.kb ?: return
        viewModelScope.launch {
            val r = runCatching { Graph.api.askLike(AskLikeBody(kb, if (up) "up" else "down")) }.getOrNull() ?: return@launch
            if (!r.success) return@launch
            val idx = lines.indexOfFirst { it.id == line.id }
            if (idx >= 0) lines[idx] = lines[idx].copy(verdict = if (r.rated == false) "already" else "thanks")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun JowiScreen(photo: Boolean = false, ordersPage: Boolean = false, vm: JowiViewModel = viewModel()) {
    val colors = WorkisTheme.colors
    SideEffect { vm.ordersPage = ordersPage }
    vm.buyAgain?.let { t ->
        ai.workis.jowi.ui.screens.partner.BuyAgainSheet(t, onOpenList = { vm.openList = it }) { vm.buyAgain = null }
    }
    // the list's "Cari" row (ledger 112): the account with that firm over the list, back = the list
    var cariFirm by rememberSaveable { mutableStateOf<String?>(null) }
    cariFirm?.let { firm ->
        androidx.activity.compose.BackHandler { cariFirm = null }
        val ledgerVm: ai.workis.jowi.ui.screens.partner.LedgerViewModel = viewModel()
        ai.workis.jowi.ui.screens.partner.LedgerScreen(ledgerVm, firm, onBack = { cariFirm = null })
        return
    }
    vm.addSupplier?.let { (lineId, name) ->
        ai.workis.jowi.ui.screens.partner.SupplierAddSheet(prefill = name, onDismiss = { vm.addSupplier = null }) { vm.addSupplier = null; vm.supplierAdded(lineId, name) }
    }
    vm.openList?.let { id ->
        // Android's back closes the list, back to the thread (not out of the tab)
        // closing it also takes it off Jowi's scope: a list that is no longer on screen must not
        // stand as the thread's "<list> | Genel" and ride with the next question
        val close = { vm.openList = null; ScreenContext.closeList() }
        androidx.activity.compose.BackHandler { close() }
        ai.workis.jowi.ui.screens.partner.ListDetailScreen(id, onBack = close, onOpenList = { vm.openList = it }, onCari = { cariFirm = it })
        return
    }
    // a value, not a bare string: an example or a clarify "back" lands with the
    // cursor at its end, ready to edit
    var question by remember { mutableStateOf(TextFieldValue("")) }
    fun putQuestion(text: String) { question = TextFieldValue(text, TextRange(text.length)) }
    val askFocus = remember { FocusRequester() }
    var askArchive by remember { mutableStateOf(false) }
    val listState: LazyListState = rememberLazyListState()
    LaunchedEffect(Unit) { vm.appear() }
    // keep the newest turn in view: a new line, the clarify card, or the answer
    // replacing the spinner — every one bumps the tick; an older page prepends
    // and leaves the scroll alone. The target is the trailing spacer, which
    // always clears the ask field
    /**
     * The newest turn stays at the bottom, the way the web drawer does it.
     *
     * One pass is not enough, and that is what left an answer below the fold:
     * the bubble is measured only AFTER the text replaces the spinner, so a
     * scroll started at that moment aims at a list that is still short and
     * lands above the new content. The keyboard does the same from the other
     * side — it shrinks the viewport without the list being told. So: scroll,
     * let the frame settle, and if anything is still below, go again.
     */
    // the answer replaces the spinner without changing the row count, so the
    // growing text is a key of its own
    val lastText = vm.lines.lastOrNull()?.text
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(vm.scrollTick, vm.clarify, lastText, imeVisible) {
        if (vm.lines.isEmpty()) return@LaunchedEffect
        repeat(3) {
            listState.animateScrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
            if (!listState.canScrollForward) return@LaunchedEffect
            withFrameNanos { }
        }
    }
    // the list open on the Pazar tab, if any: the standard scope picker
    // [ <list> | Genel ] — "Genel" drops ctxList; no list, no picker
    val openListId = ScreenContext.openListId
    val openListTitle = ScreenContext.openListTitle
    // no list open: the SCREEN the asker came from is the scope (ledger 246) — the tab hides that screen,
    // so its name is the only sign of what Jowi knows. A newly arrived one starts scoped.
    // a sheet opened ON this tab closed through its Jowi door (ledger 252): the tab does not appear again, so the scope is read here
    val askedFromSheet by ai.workis.jowi.data.JowiDoor.open.collectAsState()
    // words another page left for the field ("İtiraz et", ledger 316): they stand there, the firm sends them
    LaunchedEffect(askedFromSheet) {
        ai.workis.jowi.data.JowiDoor.takeDraft()?.let { question = TextFieldValue(it, androidx.compose.ui.text.TextRange(it.length)) }
    }
    val screenTitle = remember(askedFromSheet, openListId, ScreenContext.current) { if (openListId == null) ScreenContext.current?.title else null }
    val scopeKey = openListId ?: screenTitle
    LaunchedEffect(scopeKey) {
        if (scopeKey != vm.scopeFor) { vm.scopeFor = scopeKey; vm.scopeGeneral = false }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .padding(horizontal = 20.dp)
            .imePadding(),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Jowi", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        if (scopeKey != null) {
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(false, true).forEachIndexed { i, general ->
                    SegmentedButton(
                        selected = vm.scopeGeneral == general,
                        onClick = { vm.scopeGeneral = general },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Kiremit500.copy(alpha = 0.12f), activeContentColor = colors.ink,
                            inactiveContainerColor = colors.surface, inactiveContentColor = colors.muted,
                            activeBorderColor = colors.border, inactiveBorderColor = colors.border,
                        ),
                    ) {
                        Text(
                            if (general) stringResource(R.string.jowi_scope_general) else if (openListId == null) screenTitle.orEmpty() else openListTitle ?: stringResource(R.string.jowi_scope_this_list),
                            fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        NoteBand(vm.note ?: vm.noteRes?.let { stringResource(it) })

        // ledger 103: the system pull re-reads the server's thread (never while a reply is on its way)
        PullToRefreshBox(isRefreshing = vm.refreshing, onRefresh = vm::refresh, modifier = Modifier.weight(1f)) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // the top of the history: the archive door and the way back into it —
                // nothing is deleted, the record moves and can be read again
                if (vm.loaded) {
                    item(key = "history-top") {
                      Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Jowi's letterhead over a running thread (the empty tab draws it
                        // large): still, never a background; nothing until the image lands
                        if (vm.lines.isNotEmpty()) JowiWordmark(40.dp, Modifier.padding(top = 6.dp, bottom = 6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            when {
                                vm.loadingOlder -> CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 1.5.dp, color = colors.faint)
                                vm.noOlder -> Text(stringResource(R.string.jowi_no_older), fontSize = 12.sp, color = colors.faint)
                                else -> Text(
                                    stringResource(R.string.jowi_load_older), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.accentText,
                                    modifier = Modifier.clickable { vm.loadOlder() }.padding(vertical = 4.dp),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            if (vm.lines.any { !it.pending }) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { askArchive = true }.padding(vertical = 4.dp),
                                ) {
                                    Icon(WorkisIcons.Archive, contentDescription = null, tint = colors.muted, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(stringResource(R.string.jowi_clear), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.muted)
                                }
                            }
                        }
                      }
                    }
                }
                if (vm.lines.isEmpty() && vm.clarify == null && !vm.previewing && vm.loaded) {
                    item(key = "empty") {
                        JowiEmptyState { example -> putQuestion(example); askFocus.requestFocus() }
                    }
                }
                itemsIndexed(vm.lines, key = { _, l -> l.id }) { i, line ->
                    // a faint date line whenever the day turns over
                    val day = dayOf(line.at)
                    val prevDay = vm.lines.getOrNull(i - 1)?.let { dayOf(it.at) }
                    if (day.isNotEmpty() && day != prevDay) {
                        Text(
                            day, fontFamily = WorkisMono, fontSize = 10.sp, color = colors.faint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        )
                    }
                    when {
                        line.hidden -> WithdrawnStub(line, vm)
                        line.who == "user" && line.act != null -> ActTrace(line)
                        line.who == "user" -> UserBubble(line, vm)
                        // the need card is re-drawn IN PLACE on each answer: the buyer's
                        // answers stand as their bubbles above the card's latest reading
                        line.needAnswers.isNotEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            line.needAnswers.forEach { NeedAnswerBubble(it) }
                            ReplyBubble(line, vm) { askFocus.requestFocus() }
                        }
                        else -> ReplyBubble(line, vm) { askFocus.requestFocus() }
                    }
                }
                vm.clarify?.let { (typed, reading) ->
                    item { ClarifyCard(typed, reading, vm) { back -> putQuestion(back); askFocus.requestFocus() } }
                }
                if (vm.previewing || (!vm.loaded && vm.lines.isEmpty())) {
                    item { Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Kiremit500) } }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }

        // ledger 119: the chosen photo waits above the field; a file that could not be opened says so
        if (photo) {
            if (vm.photoUnreadable) { PhotoNote(stringResource(R.string.jowi_photo_unreadable)); Spacer(Modifier.height(8.dp)) }
            vm.staged?.let { p ->
                StagedPhotoCard(
                    p, busy = vm.busy || vm.clarify != null || vm.previewing,
                    onRemove = { vm.staged = null },
                    onSend = { val q = question.text; question = TextFieldValue(""); vm.sendStaged(q) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                placeholder = {
                    val open = vm.openNeedQuestion
                    Text(
                        if (open != null) "${open.text} — " + stringResource(R.string.need_type_here) else stringResource(R.string.jowi_prompt),
                        color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                },
                // the photo door: a "+" inside the field, at its leading edge (buying seats only)
                leadingIcon = if (photo) { { PhotoDoor(enabled = !vm.busy, onStaged = vm::stage) } } else null,
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue,
                ),
                modifier = Modifier.weight(1f).focusRequester(askFocus),
            )
            // a waiting photo goes with the words (or alone) and skips the compose-time rewrite
            val waiting = photo && vm.staged != null
            val canSend = (question.text.isNotBlank() || (waiting && !vm.busy)) && vm.clarify == null && !vm.previewing
            IconButton(onClick = {
                val q = question.text.trim(); question = TextFieldValue("")
                if (waiting) vm.sendStaged(q) else vm.submit(q)
            }, enabled = canSend) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.send), tint = if (canSend) Kiremit500 else colors.faint)
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    // archiving is not deleting — a neutral confirm, never the danger colour
    if (askArchive) {
        AlertDialog(
            onDismissRequest = { askArchive = false },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.jowi_clear), color = colors.ink) },
            text = { Text(stringResource(R.string.jowi_clear_confirm), fontSize = 14.sp, lineHeight = 20.sp, color = colors.muted) },
            confirmButton = {
                TextButton(onClick = { askArchive = false; vm.archive() }) {
                    Text(stringResource(R.string.jowi_clear), color = colors.accentText, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { askArchive = false }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
        )
    }
}

/**
 * An empty thread (artifact "Workis Panel Masası", 2026-10-05): Jowi's wordmark
 * writing itself (a server image — absent until it lands), one hint, three
 * examples. An example goes into the ask field, open to edit; the asker sends it.
 * No tinted action here — the send arrow stays the screen's one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JowiEmptyState(onExample: (String) -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 60.dp, bottom = 20.dp),
    ) {
        JowiWordmark(72.dp, write = true)
        Text(
            stringResource(R.string.jowi_empty_hint),
            fontSize = 15.sp, lineHeight = 22.sp, color = colors.muted, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 240.dp), // ~26 ch
        )
        // the three examples wrap as a centred row of capsules, as the mock draws them
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp, start = 8.dp, end = 8.dp),
        ) {
            listOf(R.string.jowi_example1, R.string.jowi_example2, R.string.jowi_example3).forEach { res ->
                val example = stringResource(res)
                Text(
                    example,
                    fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.muted, textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(1.dp, colors.border, CircleShape)
                        .clickable { onExample(example) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

/**
 * A withdrawn turn, where the question stood: right-aligned, dashed frame, the
 * server's trace in italics, "Geri getir" beside it while `canUnhide`. The
 * WhatsApp "deleted" idiom with the two differences that are the point — the
 * content is not deleted, and here it can come back.
 */
@Composable
private fun WithdrawnStub(line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    val dash = colors.faint
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .drawBehind {
                    drawRoundRect(
                        color = dash, cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))),
                    )
                }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                line.trace ?: stringResource(R.string.jowi_withdrawn_trace),
                fontSize = 13.sp, lineHeight = 18.sp, fontStyle = FontStyle.Italic, color = colors.muted,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (line.canUnhide) {
                Spacer(Modifier.width(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { vm.unhide(line) }) {
                    Icon(WorkisIcons.Undo, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.jowi_bring_back), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.accentText)
                }
            }
        }
    }
}

/**
 * A pressed button's row ("Listeye ekle", ledger 122): a small trace on the asker's side — what
 * was pressed and for what — never a bubble, since nothing was typed. No menu.
 */
@Composable
private fun ActTrace(line: JowiLine) {
    val colors = WorkisTheme.colors
    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth().padding(start = 48.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(WorkisIcons.DocPlus, contentDescription = null, tint = colors.muted, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                stringResource(R.string.add_to_list) + " · " + line.text,
                fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        clockOf(line.at).takeIf { it.isNotEmpty() }?.let {
            Text(it, fontFamily = WorkisMono, fontSize = 9.sp, color = colors.faint)
        }
    }
}

/**
 * The asker's line, right-aligned: ink text, the seat hue as a thin kiremit
 * OUTLINE with a whisper of fill. A long press offers "Soruyu geri çek" — only
 * while the server says the turn did nothing (`canHide`); otherwise no menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserBubble(line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    val showTypedLabel = stringResource(R.string.clarify_show_typed)
    var menu by remember(line.id) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    leadingIcon = { Icon(WorkisIcons.Undo, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(16.dp)) },
                    text = { Text(stringResource(R.string.jowi_hide_turn), color = colors.ink, fontSize = 14.sp) },
                    onClick = { menu = false; vm.hide(line) },
                )
            }
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .background(Kiremit500.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                .border(1.dp, Kiremit500.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .combinedClickable(enabled = line.canHide && line.serverId != null, onClick = {}, onLongClick = { menu = true })
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            // asked with a photo: the picture, then the words — a photo sent alone is the whole
            // row (its mark is not printed)
            val photoLabel = stringResource(R.string.jowi_photo_label)
            val pictured = line.image != null || line.imageKey != null
            // the picture only enlarges (ledger 153); a long press on it still opens the turn's menu
            val hideMenu: (() -> Unit)? = if (line.canHide && line.serverId != null) ({ menu = true }) else null
            line.image?.let { b ->
                ZoomThumb(
                    line.imageKey, photoLabel, corner = 12.dp, local = b, onLongClick = hideMenu,
                    modifier = Modifier.sizeIn(maxWidth = 190.dp, maxHeight = 190.dp),
                )
            } ?: line.imageKey?.let { k ->
                ZoomThumb(k, photoLabel, rendition = "card", corner = 12.dp, onLongClick = hideMenu, modifier = Modifier.size(190.dp))
            }
            if (pictured) Spacer(Modifier.height(6.dp))
            if (!(pictured && line.text == PhotoMark))
            Text(line.text, fontSize = 15.sp, lineHeight = 21.sp, color = colors.ink, textAlign = TextAlign.End)
            // Jowi rewrote the question: the record hides behind a keyboard glyph
            // rather than a second permanent line. A monogram would say WHO wrote
            // it — that is kept for the three-seat tables.
            var showTyped by remember(line.id) { mutableStateOf(false) }
            val typed = line.original?.takeIf { materiallyDifferent(it, line.text) }
            if (typed != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        Modifier
                            .size(width = 44.dp, height = 30.dp)
                            .clickable { showTyped = !showTyped }
                            .semantics { contentDescription = showTypedLabel },
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Icon(WorkisIcons.Keyboard, contentDescription = null, tint = if (showTyped) colors.accentText else colors.faint, modifier = Modifier.size(16.dp))
                    }
                }
                if (showTyped) {
                    Text(
                        stringResource(R.string.clarify_you_wrote) + " · " + typed,
                        fontFamily = WorkisMono, fontSize = 10.sp, lineHeight = 15.sp, color = colors.faint, textAlign = TextAlign.End,
                    )
                }
            }
            clockOf(line.at).takeIf { it.isNotEmpty() }?.let {
                Text(it, fontFamily = WorkisMono, fontSize = 9.sp, color = colors.faint, textAlign = TextAlign.End)
            }
        }
        }
    }
}

/** Jowi's (or a human's) reply on a scheme-adaptive card with the slash as the mark; a null answer is guidance — the beige note idiom. */
@Composable
private fun ReplyBubble(line: JowiLine, vm: JowiViewModel, onFocusAsk: () -> Unit) {
    val colors = WorkisTheme.colors
    val context = LocalContext.current
    val guidance = line.error != null && !line.pending
    Row(Modifier.fillMaxWidth().padding(end = 32.dp), verticalAlignment = Alignment.Top) {
        Text("/", fontFamily = WorkisMono, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Kiremit500, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.width(8.dp))
        // a notification card is painted apart from the bubbles (2026-09-30):
        // `action` in the kiremit tint, `good` (a closed loop) in the status green
        val fill = when {
            guidance -> BeigeBg
            line.accent == "action" -> Kiremit500.copy(alpha = 0.08f)
            line.accent == "good" -> SuccessGreen.copy(alpha = 0.10f)
            else -> colors.ink.copy(alpha = 0.06f)
        }
        val frame = when (line.accent) {
            "action" -> Kiremit500.copy(alpha = 0.55f)
            "good" -> SuccessGreen.copy(alpha = 0.6f)
            else -> colors.border
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .background(fill, RoundedCornerShape(18.dp))
                .border(1.dp, frame, RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (line.accent == "action") {
                // a request to act on (a quote request) — tagged, so the card is
                // told apart from the answers by its words too, not its tint alone
                Text(
                    stringResource(R.string.quote_request_tag).capitals(),
                    fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp,
                    color = colors.accentText,
                )
            }
            // ledger 327: the desk's line stands alone under the word "Workis" — muted, not the expert badge
            if (line.who == "desk") Text("Workis", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.muted)
            if (line.who == "expert" || line.who == "lead") {
                // a human answered in the thread — the badge follows the seat
                Text(
                    if (line.who == "expert") "🎓 " + stringResource(R.string.role_expert) else "📍 " + stringResource(R.string.role_lead),
                    fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp,
                    color = if (line.who == "expert") colors.blue else colors.accentText,
                )
            }
            when {
                // a photo's two waits are told apart: the upload, then the reading (4–8 s)
                line.pending && line.photoAsked && vm.photoStage != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(if (vm.photoStage == "upload") R.string.jowi_photo_uploading else R.string.jowi_photo_reading),
                        fontSize = 13.sp, color = colors.muted,
                    )
                }
                line.pending -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
                line.error != null -> Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = Beige, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(line.error, fontSize = 14.sp, lineHeight = 20.sp, color = Beige)
                }
                else -> {
                    // the server writes **bold**, numbered steps, bullets and (on a
                    // long answer) a title line — the md_lite grammar (2026-09-27);
                    // never the asterisks (2026-09-17)
                    // an order answer repeats its rows as "- …" lines: the card draws those (ledger 172)
                    val orders = line.orders?.takeIf { !it.rows.isNullOrEmpty() }
                    AnswerText(if (orders != null) ai.workis.jowi.data.AskOrders.head(line.text) else line.text, color = colors.ink, fontSize = 15.sp, lineHeight = 22.sp)
                    orders?.let { OrdersFound(it, vm) }
                    line.need?.let { NeedCard(it, line, vm) }
                    line.match?.takeIf { it.sellers.isNotEmpty() || it.products.isNotEmpty() }?.let { MatchCard(it, line, vm) }
                    // an identification answer's catalogue products (ledger 119): a tap ASKS for
                    // that product (ledger 120) — its name as a new turn, the match card comes back
                    if (line.suggestions.isNotEmpty()) {
                        Text(
                            stringResource(R.string.jowi_photo_suggestions).capitals(),
                            fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp,
                            color = colors.faint, modifier = Modifier.padding(top = 2.dp),
                        )
                        line.suggestions.forEach { s ->
                            val name = s.name.orEmpty()
                            // the picture is its OWN door (it only enlarges, ledger 153); the words ask
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                ZoomThumb(s.imageKey, name, Modifier.size(40.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).clickable(enabled = name.isNotEmpty() && !vm.busy) { vm.askSuggestion(name) }.padding(start = 10.dp, top = 2.dp, bottom = 2.dp),
                                ) {
                                    Column {
                                        Text(name, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                                        s.seller?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, color = colors.faint) }
                                    }
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    // no seller carries what the photo shows — the server's word (`canSource`)
                    // …under a photo answer, and as the SECOND action of a card of near products
                    // (ledger 121): there it is ink and medium — the ticks' "Teklif topla" keeps the accent
                    if (line.canSource && vm.sourceItem(line) != null && line.listId == null && !vm.sourcedLater(line)) {
                        val busy = vm.busy
                        val onCard = line.match != null
                        val tint = if (busy) colors.faint else if (onCard) colors.ink else colors.accentText
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(enabled = !busy) { vm.sourceFromPhoto(line) }.padding(vertical = 4.dp),
                        ) {
                            Icon(WorkisIcons.DocPlus, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(if (onCard) R.string.jowi_source_to_list else R.string.add_to_list),
                                fontSize = 13.sp, lineHeight = 18.sp, fontWeight = if (onCard) FontWeight.Medium else FontWeight.SemiBold, color = tint,
                            )
                        }
                    }
                    // the last answer named firms that are not on the buyer's list: each is a door to
                    // "Tedarikçi ekle" (ledger 312) — gone once added, and at the next question
                    if (vm.isLastReply(line)) line.notInList.forEach { name ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { vm.addSupplier = line.id to name }.padding(vertical = 4.dp),
                        ) {
                            Icon(androidx.compose.material.icons.Icons.Filled.Add, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.supplier_add) + ": " + name, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.accentText)
                        }
                    }
                    // the chat-born list opens natively; else the step after a technical answer
                    val listId = line.listId
                    if (listId != null && line.match == null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { vm.openList = listId }.padding(vertical = 4.dp),
                        ) {
                            Icon(WorkisIcons.Checklist, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(line.listWord ?: stringResource(R.string.open_list), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.accentText)
                        }
                    } else if (!line.next?.text.isNullOrEmpty()) {
                        NextCard(line.next!!, line, vm)
                    } else if (line.nextScene != null && vm.isLastReply(line)) {
                        // a launch scene with one after it: the phrase goes out as the
                        // next question and the server continues from THIS scene in
                        // the thread context — so only the latest scene offers it
                        val busy = vm.lines.any { it.pending }
                        val more = stringResource(R.string.jowi_more_example)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(enabled = !busy) { vm.send(more, null) }.padding(vertical = 4.dp),
                        ) {
                            Icon(WorkisIcons.ArrowRightCircle, contentDescription = null, tint = if (busy) colors.faint else colors.accentText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(more, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (busy) colors.faint else colors.accentText)
                        }
                    }
                    line.href?.let { href ->
                        Text(
                            "↗ " + stringResource(R.string.jowi_open_link),
                            fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.blue,
                            modifier = Modifier.clickable { openInApp(context, absoluteWorkisUrl(href)) },
                        )
                    }
                    line.options?.takeIf { it.isNotEmpty() }?.let { opts ->
                        JowiOptions(opts, line.optionPicked, enabled = vm.lines.none { it.pending }) { o ->
                            if (!vm.pick(line, o)) onFocusAsk()
                        }
                    }
                    // the stamp: verified-by-expert vs generative — text, never colour alone.
                    // A "which one do you mean?" turn has no provenance to stamp.
                    val label = line.label
                    // the competitor-price wall says itself: a lock and the sentence,
                    // no provenance line and no thumbs (2026-09-18)
                    if (line.source == "wall") {
                        Text(
                            "🔒 " + stringResource(R.string.ask_answer_source_wall),
                            fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint,
                        )
                    } else if (line.handedOff) {
                        // no layer could answer (2026-10-22): the team holds the question — said
                        // under the bubble so the hand-off is seen, not guessed; icon + words, never colour alone
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(WorkisIcons.People, contentDescription = null, tint = colors.muted, modifier = Modifier.size(14.dp))
                            Text(stringResource(R.string.ask_handed_off), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.muted)
                        }
                    } else if (line.source == "clarify" || line.options != null || line.need != null) Unit
                    else if (!label.isNullOrEmpty()) {
                        Text(label, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 0.5.sp, color = colors.muted)
                    } else if (line.source != null && line.surface != null) {
                        Text(
                            stringResource(
                                when {
                                    line.surface == "expert" -> R.string.ask_answer_source_knowledge
                                    line.surface == "console" -> R.string.ask_answer_source_console
                                    line.source == "page" -> R.string.ask_answer_source_page
                                    else -> R.string.ask_answer_source_chain
                                },
                            ),
                            fontSize = 12.sp, color = colors.faint,
                        )
                    }
                    if (line.kb != null && line.source != "wall") Thumbs(line, vm)
                    clockOf(line.at).takeIf { it.isNotEmpty() }?.let {
                        Text(it, fontFamily = WorkisMono, fontSize = 9.sp, color = colors.faint)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Thumbs(line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    val verdict = line.verdict
    if (verdict != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(if (verdict == "already") R.string.thumbs_already else R.string.thumbs_thanks), fontSize = 12.sp, color = SuccessGreen)
        }
    } else {
        // side by side when both fit, else one under the other — a word is never cut or broken (ledger 257)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
            ThumbButton("👍 " + stringResource(R.string.thumbs_up), stringResource(R.string.thumbs_up_full)) { vm.rate(line, true) }
            ThumbButton("👎 " + stringResource(R.string.thumbs_down), stringResource(R.string.thumbs_down_full)) { vm.rate(line, false) }
        }
    }
    @Suppress("UNUSED_VARIABLE") val unused = colors
}

@Composable
private fun ThumbButton(label: String, description: String, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Text(
        label,
        fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.muted, maxLines = 1, softWrap = false,
        modifier = Modifier
            .border(1.dp, colors.border, CircleShape)
            .clickable(onClickLabel = description, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

/**
 * The two-reading card — the asker decides which text becomes the record.
 * Each choice IS its text (2026-09-19): a small capsule label on the right,
 * the sentence that would go out under it on the left; tapping either sends
 * that text. No pair of coloured buttons — the screen's one tinted action is
 * the send button. The third way, "Düzenlemeye dön", hands the typed text back
 * to the field so the writer can fix their own slip.
 */
@Composable
private fun ClarifyCard(typed: String, reading: String, vm: JowiViewModel, onBackToEdit: (String) -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        Modifier.fillMaxWidth().background(BeigeBg, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.clarify_title), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.sp, color = Beige)
        // Jowi's reading: the "/" capsule in kiremit text, the sentence in ink
        Column(Modifier.fillMaxWidth().clickable { vm.chooseReading() }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ClarifyCapsule(stringResource(R.string.clarify_jowi_suggests), Kiremit500, slash = true)
            }
            Text(reading, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp, color = colors.ink)
        }
        // the writer's own words: keyboard capsule, the sentence in light beige
        Column(Modifier.fillMaxWidth().clickable { vm.chooseOwn() }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ClarifyCapsule(stringResource(R.string.clarify_your_words), Beige, icon = WorkisIcons.Keyboard)
            }
            Text(typed, fontSize = 15.sp, lineHeight = 21.sp, color = Beige)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Beige.copy(alpha = 0.25f)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(Modifier.clickable { onBackToEdit(vm.backToEdit() ?: typed) }) {
                ClarifyCapsule(stringResource(R.string.clarify_back_to_edit), Beige, icon = WorkisIcons.Pencil)
            }
        }
    }
}

/** A small capsule label on the beige ground: thin light-beige edge, never a filled colour ("selected"). */
@Composable
private fun ClarifyCapsule(label: String, tint: androidx.compose.ui.graphics.Color, slash: Boolean = false, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.border(1.dp, Beige.copy(alpha = 0.45f), CircleShape).padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        if (slash) {
            Text("/", fontFamily = WorkisMono, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = tint)
            Spacer(Modifier.width(5.dp))
        }
        icon?.let {
            Icon(it, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(label, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 0.5.sp, color = tint)
    }
}

/**
 * The earlier purchases Jowi found (ledger 172), at most three: a row opens its order, "Tekrar al"
 * under it (`canBuyAgain` — the server's word — and `canTrade`), and the whole finding on
 * Siparişler with the query filled in (`query` null → no button). Without a Siparişler page (a
 * console, an expert, a seatless account) the rows are read only — no door that leads nowhere.
 */
@Composable
private fun OrdersFound(o: ai.workis.jowi.data.AskOrders, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    val canTrade by Graph.workspaces.canTrade.collectAsState()
    val door = ai.workis.jowi.ui.screens.partner.OrderBookDoor.open
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        o.rows.orEmpty().take(3).forEach { r ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            ai.workis.jowi.ui.screens.partner.OrderBookRowView(
                r,
                if (vm.ordersPage) Modifier.clickable { door.value = ai.workis.jowi.ui.screens.partner.OrderBookOpen.Stage(r.orderId) } else Modifier,
            )
            if (r.canBuyAgain == true && canTrade) {
                ai.workis.jowi.ui.screens.partner.BuyAgainDoor {
                    vm.buyAgain = ai.workis.jowi.ui.screens.partner.BuyAgainTarget(r.orderId, r.item?.id?.takeIf { it.isNotEmpty() })
                }
            }
        }
        val ask = o.ask
        if (ask != null && vm.ordersPage) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            ai.workis.jowi.ui.screens.partner.OrderDoorRow(
                WorkisIcons.DocText,
                stringResource(R.string.ob_show_in_orders) + " (" + ai.workis.jowi.data.WorkisMoney.count(o.total ?: o.rows.orEmpty().size) + ")",
            ) { door.value = ai.workis.jowi.ui.screens.partner.OrderBookOpen.Search(ask) }
        }
    }
}

/** The step after a technical answer (2026-09-15): the server's line + one action. In the pool → "N satıcıda M ürün"; a gap → the demand is recorded. */
@Composable
private fun NextCard(n: AskNext, line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    val busy = vm.lines.any { it.pending }
    Column(
        Modifier.fillMaxWidth().padding(top = 2.dp).background(colors.ink.copy(alpha = 0.05f), RoundedCornerShape(12.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (n.kind == "gap") WorkisIcons.QuestionCircle else WorkisIcons.ShippingBox, contentDescription = null, tint = colors.faint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(n.item.orEmpty().capitals(), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp, color = colors.faint, maxLines = 1)
        }
        Text(n.text.orEmpty(), fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(enabled = !busy) { vm.collectQuotes(line) },
        ) {
            Icon(WorkisIcons.Sparkle, contentDescription = null, tint = if (busy) colors.faint else colors.accentText, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.collect_quotes), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (busy) colors.faint else colors.accentText)
        }
    }
}

/** The buyer's answer to a need question — the asker's bubble grammar, no menu (it is not a turn). */
@Composable
private fun NeedAnswerBubble(text: String) {
    val colors = WorkisTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text(
            text, fontSize = 15.sp, lineHeight = 21.sp, color = colors.ink, textAlign = TextAlign.End,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .background(Kiremit500.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                .border(1.dp, Kiremit500.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

/**
 * The salesperson's card (`kind: "need"`, 2026-10-03; the web `needCard` is the model): the
 * job, the problem behind it, the components with their role, ONE question, and "Listeyi kur"
 * always. No price, no seller, no catalogue verdict anywhere on it.
 */
@Composable
private fun NeedCard(n: AskNeed, line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    // the web's order (2026-10-18): the job, the problem, the recollection, the open question
    // FIRST, then the components — folded to the core rows while a question is open — and the
    // button with "N soru kaldı" beside it
    val open = line.listId == null && !line.needBusy && n.question != null
    val folded = open && n.needId !in vm.needUnfolded
    val shown = if (folded) n.components.filter { it.role == "core" } else n.components
    val hidden = if (folded) n.components.filter { it.role != "core" } else emptyList()
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (n.job.isNotEmpty()) {
            Text(n.job, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp, color = colors.ink)
        }
        if (n.problem.isNotEmpty()) {
            Text(stringResource(R.string.need_problem) + ": " + n.problem, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink)
        }
        // N.2: a courtesy recollection — faint and italic, never a problem or a fact to act on
        if (n.recall.isNotEmpty()) {
            Text(stringResource(R.string.need_recall) + ": " + n.recall, fontSize = 13.sp, lineHeight = 18.sp, fontStyle = FontStyle.Italic, color = colors.faint)
        }
        // the firm's own record of the core item (ledger 54) — under the recollection
        NeedMemoryLine(n.memory)
        if (open) n.question?.let { NeedQuestion(it, n, line, vm) }
        if (shown.isNotEmpty() || hidden.isNotEmpty()) {
            Column {
                shown.forEach { NeedComponentRow(it) }
                if (hidden.isNotEmpty()) {
                    Text(
                        "+ ${hidden.size} " + stringResource(R.string.need_more_items) + ": " + hidden.joinToString(", ") { it.name.orEmpty() },
                        fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().clickable { if (n.needId !in vm.needUnfolded) vm.needUnfolded += n.needId }.padding(vertical = 8.dp),
                    )
                }
            }
        }
        // the list exists: "Listeyi aç" (ReplyBubble) takes over; question and footer go
        if (line.listId == null) {
            if (line.needBusy) {
                CircularProgressIndicator(Modifier.size(16.dp).padding(vertical = 2.dp), strokeWidth = 2.dp, color = Kiremit500)
            } else {
                // where the rows go (ledger 54) — one line above the button
                n.destination?.let { DestinationLine(it, vm.needKey(n), prefill = "", vm = vm) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeedBuildButton(n, line, vm)
                    if (n.questionsLeft > 1) {
                        Text("${n.questionsLeft} " + stringResource(R.string.need_questions_left), fontSize = 12.sp, color = colors.faint)
                    }
                }
            }
            line.needError?.let {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = Beige, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = Beige)
                }
            }
        }
    }
}

/**
 * A component row: the role chip (the word always; `fix` in the warning idiom), the name, the
 * quantity when known, the attributes, and why it is on the card.
 */
@Composable
private fun NeedComponentRow(c: AskNeedComponent) {
    val colors = WorkisTheme.colors
    // the web's role tag (_feed.html): uppercase mono — core in the accent, needed green,
    // optional faint, fix in the warning idiom; the words carry the meaning, not the colour
    val tint = when (c.role) {
        "core" -> colors.accentText
        "optional" -> colors.faint
        "fix" -> Beige
        else -> SuccessGreen
    }
    val role = stringResource(
        when (c.role) {
            "core" -> R.string.need_role_core
            "optional" -> R.string.need_role_optional
            "fix" -> R.string.need_role_fix
            else -> R.string.need_role_needed
        },
    )
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                role.uppercase(if (ai.workis.jowi.Graph.language.value == "en") java.util.Locale.UK else java.util.Locale.forLanguageTag("tr")),
                fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp, color = tint,
            )
            Spacer(Modifier.width(8.dp))
            Text(c.name.orEmpty(), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = colors.ink, modifier = Modifier.weight(1f))
            c.qty?.let { q ->
                Spacer(Modifier.width(6.dp))
                Text(
                    listOf(WorkisMoney.qty(q), c.unitLabel?.takeIf { it.isNotEmpty() } ?: c.unit.orEmpty()).filter { it.isNotEmpty() }.joinToString(" "),
                    fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.ink,
                )
            }
        }
        c.attributeTexts.takeIf { it.isNotEmpty() }?.let {
            Text(it.joinToString(" · "), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
        }
        c.why?.takeIf { it.isNotEmpty() }?.let {
            Text(it, fontSize = 11.sp, lineHeight = 15.sp, color = colors.faint)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.ink.copy(alpha = 0.08f)))
}

/**
 * The card's ONE question: the text, why it is asked, the chips and "Atla". A typed answer goes
 * through the main field (its placeholder names the question); the card's own line went with
 * the web's (2026-10-18).
 */
@Composable
private fun NeedQuestion(q: AskNeedQuestion, n: AskNeed, line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    val live = !vm.busy
    val skipWord = stringResource(R.string.need_skip)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 2.dp)) {
        Text(q.text, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.ink)
        if (q.why.isNotEmpty()) Text(q.why, fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint)
        // a chip IS the answer (`q` = its own words, so no open-ended pencil)
        JowiOptions(q.options.map { AskOption(it, it) }, picked = false, enabled = live) { o ->
            vm.answerNeed(line, value = o.label)
        }
        Text(
            skipWord, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (live) colors.muted else colors.faint,
            modifier = Modifier.clickable(enabled = live) { vm.answerNeed(line, skip = true, skipWord = skipWord) }.padding(vertical = 4.dp),
        )
    }
}

/**
 * "Listeyi kur" — always on the card; THE filled kiremit action once no question is open, on
 * the newest reply only (one tinted action per screen); otherwise the quiet card-door idiom.
 */
@Composable
private fun NeedBuildButton(n: AskNeed, line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    // needsChoice: the button waits until a draft is tapped
    val live = !vm.busy && !vm.destWaiting(vm.needKey(n), n.destination)
    val label = stringResource(if (n.question == null) R.string.need_build else R.string.need_build_now)
    if (n.question == null && vm.isLastReply(line)) {
        Button(
            onClick = { vm.buildNeed(line) },
            enabled = live,
            colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill, disabledContainerColor = colors.surface, disabledContentColor = colors.faint),
            modifier = Modifier.height(40.dp),
        ) {
            Icon(WorkisIcons.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    } else {
        // plain while a question is open (iOS `WorkisGlassButton(tint: muted)`): outlined, un-tinted
        OutlinedButton(
            onClick = { vm.buildNeed(line) },
            enabled = live,
            border = BorderStroke(1.dp, colors.border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.muted, disabledContentColor = colors.faint),
            modifier = Modifier.height(40.dp),
        ) {
            Icon(WorkisIcons.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

/** Purchase request read by Jowi: the parsed line, then the sellers with their offer count — price-blind here. */
@Composable
private fun MatchCard(m: AskMatch, line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // the firm's own record (ledger 54) above the card's reading; its chips tick the rows
        m.memory?.let { MatchMemoryBlock(it, m, line, vm) }
        // no exact match is said in words, in the beige idiom — never "N matches"
        if (m.approximate) {
            Text(
                stringResource(R.string.match_approx_header),
                fontSize = 13.sp, lineHeight = 18.sp, color = Beige,
                modifier = Modifier.fillMaxWidth().background(BeigeBg, RoundedCornerShape(10.dp)).padding(10.dp),
            )
        } else {
            Text(stringResource(R.string.match_header).capitals(), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp, color = colors.faint)
        }
        Text(m.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = colors.ink)
        // ledger 105: the server's sentence, as it came — the app re-formats nothing
        m.refreshedWords?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint) }
        if (m.products.isNotEmpty()) PickList(m, line, vm)
        else m.sellers.take(5).forEach { s ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp).semantics { contentDescription = listOfNotNull(s.name, s.city).joinToString(" · ") },
                ) {
                    // the row draws the SHORT name; the long trading title cut off
                    // the name takes all the room the city and the count leave (it used to share it with an
                    // empty spacer and was cut to "Mavi Z…"); two lines before it is ever cut
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Text(s.rowName.ifEmpty { "?" }, fontSize = 14.sp, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        s.city?.takeIf { it.isNotEmpty() }?.let {
                            Spacer(Modifier.width(8.dp))
                            Text(it, fontSize = 12.sp, color = colors.faint, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    // a catalogue row is a PRODUCT; a quote is what the seller sends back
                    Text("${s.offers?.size ?: 0} " + stringResource(R.string.match_offers), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
                }
                // the products ride a shelf that runs to the bubble's edge, so the
                // next card peeks and the scroll is obvious; no prices here
                s.offers?.takeIf { it.isNotEmpty() }?.let { offers ->
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        offers.forEach { o ->
                            Column(
                                Modifier
                                    .size(width = 168.dp, height = 92.dp)
                                    .background(colors.ink.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                            ) {
                                Text(o.name.orEmpty(), fontSize = 12.sp, lineHeight = 16.sp, color = colors.ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.weight(1f))
                                o.sku?.takeIf { it.isNotEmpty() }?.let {
                                    Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.ink.copy(alpha = 0.08f)))
            }
        }
        // the card has its own door: the same sentence again with createList,
        // but the answer lands HERE — no second pair is drawn
        val listId = line.listId
        when {
            listId != null -> Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { vm.openList = listId }.padding(vertical = 4.dp),
            ) {
                Icon(WorkisIcons.Checklist, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(line.listWord ?: stringResource(R.string.open_list), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.accentText)
            }
            line.collecting -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = Kiremit500)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.collect_quotes), fontSize = 13.sp, color = colors.faint)
            }
            else -> {
                // where the picks go (ledger 54) — one line above the door
                val dest = m.destination?.takeIf { m.products.isNotEmpty() }
                dest?.let { DestinationLine(it, vm.matchKey(line), prefill = "", vm = vm) }
                // a pick list with nothing ticked has nothing to ask for; needsChoice waits for a draft
                val live = vm.lines.none { it.pending } && (m.products.isEmpty() || vm.tickedCount(line, m) > 0) &&
                    !vm.destWaiting(vm.matchKey(line), dest)
                // the card's ONE act (ledgers 210 / 211): full width, its own block; the fill only
                // on the newest reply — an older card keeps the same button bordered
                val label: @Composable () -> Unit = {
                    Icon(WorkisIcons.Sparkle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.collect_quotes), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                val buttonModifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(44.dp)
                if (vm.isLastReply(line)) {
                    Button(
                        onClick = { vm.collectQuotesOnCard(line) }, enabled = live, modifier = buttonModifier,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = PaperWhite),
                    ) { label() }
                } else {
                    OutlinedButton(
                        onClick = { vm.collectQuotesOnCard(line) }, enabled = live, modifier = buttonModifier,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.muted),
                    ) { label() }
                }
                line.collectError?.let { e ->
                    Text(e.ifEmpty { stringResource(R.string.st_error) }, fontSize = 12.sp, lineHeight = 16.sp, color = colors.danger)
                }
            }
        }
    }
}

/**
 * The pick list (2026-10-01): the one question with its chips, then per seller
 * ONE row per product — a tick, the photo, the name, the price range and, with
 * more than one variant, the variant picker. Prices are JSON numbers here.
 */
@Composable
private fun PickList(m: AskMatch, line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    val q = m.question
    if (!q.isNullOrEmpty() && m.options.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 2.dp)) {
            Text(q, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink)
            // a chip is the SAME request again with `hint` — never a follow-up of its own
            JowiOptions(
                m.options.map { it.copy(q = it.label) }, line.optionPicked,
                enabled = vm.lines.none { it.pending } && line.question != null,
            ) { o -> vm.refine(line, o) }
        }
    }
    m.products.forEach { s ->
        val sid = s.partnerId
        val row = m.sellers.firstOrNull { sid != null && it.partnerId == sid }
        val items = s.products.orEmpty()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp).semantics { contentDescription = listOfNotNull(row?.name ?: s.seller, row?.city).joinToString(" · ") },
            ) {
                // the name takes all the room the city and the count leave; two lines before it is ever cut
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text((row?.rowName ?: s.seller.orEmpty()).ifEmpty { "?" }, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    row?.city?.takeIf { it.isNotEmpty() }?.let {
                        Spacer(Modifier.width(8.dp))
                        Text(it, fontSize = 12.sp, color = colors.faint, maxLines = 1)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text("${items.size} " + stringResource(R.string.match_offers), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
            }
            items.forEach { p -> PickRow(p, s, m, line, vm) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.ink.copy(alpha = 0.08f)))
        }
    }
}

@Composable
private fun PickRow(p: AskProduct, s: AskProductSeller, m: AskMatch, line: JowiLine, vm: JowiViewModel) {
    val colors = WorkisTheme.colors
    val key = vm.rowKey(line, s, p)
    val ticked = vm.isTicked(key, m)
    val sku = vm.pickedSku(key, p)
    val variants = p.variants.orEmpty()
    val variant = if (variants.size == 1) variants.first() else variants.firstOrNull { sku.isNotEmpty() && it.sku == sku }
    // the list is made (or being made): the picks are settled
    val locked = line.listId != null || line.collecting
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        // the tick says itself to TalkBack: the product's name + checked state
        Checkbox(
            checked = ticked,
            onCheckedChange = { vm.pickTicks[key] = it },
            enabled = !locked,
            colors = CheckboxDefaults.colors(checkedColor = Kiremit500, uncheckedColor = colors.faint),
            modifier = Modifier.size(28.dp).semantics { contentDescription = p.name.orEmpty() },
        )
        Spacer(Modifier.width(8.dp))
        p.img?.takeIf { it.isNotEmpty() }?.let {
            // the picture only enlarges (ledger 153) — it never ticks the row
            ZoomThumb(it, p.name.orEmpty(), Modifier.size(44.dp))
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(p.name.orEmpty(), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.ink)
            // no price at the pick step (ledger 211): a list-price range is not this purchase's price
            if (variants.size > 1) VariantPicker(variants, sku, enabled = !locked) { vm.pickSkus[key] = it }
            // a long series (ledger 181): the picker holds the first ones only — say so
            p.variantsBeyond?.let { (shown, all) ->
                Text("${WorkisMoney.count(shown)} / ${WorkisMoney.count(all)} " + stringResource(R.string.variants_word), fontSize = 11.sp, color = colors.faint)
            }
            variant?.attrRows?.takeIf { it.isNotEmpty() }?.forEach { (label, value) ->
                // label faint, value ink — the catalogue's attribute idiom
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = colors.faint)) { append("$label: ") }
                        withStyle(SpanStyle(color = colors.ink)) { append(value) }
                    },
                    fontSize = 11.sp, lineHeight = 15.sp,
                )
            }
        }
    }
}

/** "Seçin — ya da satıcıya bırakın" until a variant is chosen; "" sends the family. */
@Composable
private fun VariantPicker(variants: List<AskVariant>, sku: String, enabled: Boolean, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    var open by remember { mutableStateOf(false) }
    val chosen = variants.firstOrNull { sku.isNotEmpty() && it.sku == sku }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                .clickable(enabled = enabled) { open = true }
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                chosen?.let { variantText(it) } ?: stringResource(R.string.match_variant_unset),
                // wraps with its real height (ledger 248): a long variant is read whole, the card measures what it draws
                fontSize = 13.sp, lineHeight = 18.sp, color = if (chosen != null) colors.ink else colors.muted,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(6.dp))
            Text("▾", fontSize = 12.sp, color = colors.faint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.match_variant_unset), fontSize = 14.sp, color = colors.muted) },
                onClick = { open = false; onPick("") },
            )
            variants.filter { !it.sku.isNullOrEmpty() }.forEach { v ->
                DropdownMenuItem(
                    text = { Text(variantText(v), fontSize = 14.sp, color = colors.ink) },
                    onClick = { open = false; onPick(v.sku.orEmpty()) },
                )
            }
        }
    }
}

/** The label (the sku when empty) and nothing else — no price on the pick card (ledger 213). */
private fun variantText(v: AskVariant): String = v.label?.takeIf { it.isNotEmpty() } ?: v.sku.orEmpty()
