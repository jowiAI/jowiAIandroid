package ai.workis.jowi.ui.screens.partner

import androidx.compose.material.icons.filled.Add
import ai.workis.jowi.data.WorkisClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import ai.workis.jowi.ui.components.ModalBottomSheet
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import ai.workis.jowi.ui.theme.Text
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight as KeyboardArrowRightAuto
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import ai.workis.jowi.data.WorkisUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.BindBody
import ai.workis.jowi.data.ListRenameBody
import ai.workis.jowi.data.PLProvenance
import ai.workis.jowi.data.NoteBody
import ai.workis.jowi.data.PLCandidate
import ai.workis.jowi.data.PLItem
import ai.workis.jowi.data.PLSearchResult
import ai.workis.jowi.data.PLSendRow
import ai.workis.jowi.data.PLSuggestion
import ai.workis.jowi.data.PLUseAlternative
import ai.workis.jowi.data.PLUseCard
import ai.workis.jowi.data.PLUseComplement
import ai.workis.jowi.data.UseBody
import ai.workis.jowi.data.PLVariant
import ai.workis.jowi.data.PLVariantList
import ai.workis.jowi.data.PurchaseListDetail
import ai.workis.jowi.data.RequestQuotesBody
import ai.workis.jowi.data.WORKIS_BASE_URL
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.htmlToPlain
import ai.workis.jowi.data.jsonBody
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.ChangesWatch
import ai.workis.jowi.ui.components.PdfViewerDialog
import ai.workis.jowi.ui.components.WorkisMark
import ai.workis.jowi.ui.components.ZoomThumb
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.Beige
import ai.workis.jowi.ui.theme.BeigeBg
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.theme.WorkisIcons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.Locale
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.text.style.TextDecoration
import ai.workis.jowi.data.PLProposalItem
import ai.workis.jowi.data.PLProposalOption
import ai.workis.jowi.data.PLQuoteSheet
import ai.workis.jowi.ui.theme.Kiremit800
import ai.workis.jowi.ui.theme.PaperInk
import ai.workis.jowi.ui.theme.PaperWhite
import ai.workis.jowi.ui.theme.readingStep
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.math.abs
import ai.workis.jowi.ui.theme.capitals

class ListDetailViewModel : ViewModel() {
    var detail by mutableStateOf<PurchaseListDetail?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var note by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    var noteTick by mutableStateOf(false)
        private set
    private var tickJob: Job? = null
    private var id: String? = null
    private val lang get() = Graph.language.value

    /** `canWithdraw` as last read from `GET lists/` (null = not read yet) — the detail's `list`
     *  does not carry it (lists_seat.py:1174 vs the detail serializer). */
    var withdrawable by mutableStateOf<Boolean?>(null)
        private set
    var withdrawing by mutableStateOf(false)
        private set

    /** `canCopy` of this list's row (ledger 88) — not on the detail either; read with `withdrawable`. */
    var copyable by mutableStateOf(false)
        private set
    var copying by mutableStateOf(false)
        private set

    fun bind(listId: String) { if (id != listId) { id = listId; detail = null; withdrawable = null; copyable = false; load(); readWithdrawable() } }

    /** `POST lists/{id}/copy/` (ledger 88): the new draft's id on success, the server's sentence on the note otherwise. */
    fun copyAsDraft(onOpen: (String) -> Unit) {
        val listId = id ?: return
        if (copying) return
        copying = true
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listCopy(listId) }
            copying = false
            val newId = r?.list?.id?.takeIf { r.success && it.isNotEmpty() }
            if (newId != null) onOpen(newId) else note = r?.error ?: r?.message ?: err
        }
    }

    /** This list's row from `GET lists/` (absent = archived, so nothing to withdraw). */
    fun readWithdrawable() {
        val listId = id ?: return
        viewModelScope.launch {
            val (r, _) = partnerCall(lang) { Graph.api.lists() }
            val row = r?.lists?.firstOrNull { it.id == listId }
            r?.lists?.let { withdrawable = row?.canWithdraw == true }
            // not among the open lists = archived (a withdrawn request is): its row is in the archive
            val mine = row ?: r?.let { partnerCall(lang) { Graph.api.lists(archived = 1) }.first?.lists?.firstOrNull { it.id == listId } }
            if (id == listId) copyable = mine?.canCopy == true
        }
    }

    /** `POST lists/{id}/withdraw/` → the sellers are told, the list is `withdrawn` and archived;
     *  a 409 shows the server's sentence. */
    fun withdraw() {
        val listId = id ?: return
        if (withdrawing) return
        withdrawing = true; note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listWithdraw(listId) }
            withdrawing = false
            if (r == null || !r.success) note = r?.error ?: r?.message ?: err
            load(); readWithdrawable()
        }
    }

    /** The name the bar shows while `rename/` is out (null = the detail's own title). */
    var pendingTitle by mutableStateOf<String?>(null)
        private set

    /** `POST lists/{id}/rename/ {title}` (draft/quoting, 2026-10-19) → re-read; a refusal
     *  (400 under two characters, 409 once ordered) is the screen note and the title falls back. */
    fun rename(title: String) {
        val listId = id ?: return
        if (pendingTitle != null) return
        pendingTitle = title; note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listRename(listId, ListRenameBody(title)) }
            if (r != null && r.success) reload() else note = r?.error ?: r?.message ?: err
            pendingTitle = null
        }
    }

    fun load() {
        val listId = id ?: return
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listDetail(listId) }
            if (r != null) landed(r) else error = err
        }
    }

    // ---------- the four stages (2026-10-29, ledger 79) ----------

    /** The stage the reader walked to; null = the list's current one. Forgotten whenever the
     *  current stage moves (a status change, the first quote, an award) — not on every read: the
     *  page polls while working and re-reads on changes/, and a reader on Talep stays there. */
    var shown by mutableStateOf<ListStage?>(null)
    private var lastCurrent: ListStage? = null
    /** Ledger 300: the step an answer of this page named (the award's `target`) — stood on at the next read, when it exists. */
    private var afterStep: String? = null
    private var lastStatus: String? = null

    /** The decision page's picks: itemId → "sellerId|sku", "-" = left out; absent = Jowi's pick. */
    var picks by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    /**
     * The buyer's reason (ledger 100). Opens with the note the server holds; else, while quoting,
     * with Jowi's sentence (once) and then FOLLOWS the selection — until the buyer types or a
     * saved note exists: from then on the words are the buyer's. A re-read never overwrites typing.
     */
    var decision by mutableStateOf("")
        private set
    private var decisionPrefilled = false
    /** The buyer typed in the field and it has not been saved as it stands. */
    private var decisionTyped by mutableStateOf(false)
    /** `list.decisionNote` as the server holds it; "" when none. */
    private var decisionServer by mutableStateOf("")
    private var decisionSaving = false
    /** What was typed is not saved yet → the dotted ring at the field's corner. */
    val decisionUnsaved get() = decisionTyped && decision.trim() != decisionServer
    /** The green check where the ring stood, ~1.6 s after a save. */
    var decisionTick by mutableStateOf(false)
        private set
    private var decisionTickJob: Job? = null
    private var reasonJob: Job? = null
    private var reasonSeq = 0

    fun typeDecision(text: String) { decision = text.take(1000); decisionTyped = true; reasonJob?.cancel() }

    /**
     * The field (or the screen) is left: what the buyer TYPED goes to `decision-note/` when it
     * differs from the server's note. Jowi's sentence is never saved by itself. Words typed
     * while a save is on its way stay and go with the next leave. Outlives the screen.
     */
    fun leaveDecision() {
        val listId = id ?: return
        val sent = decision.trim()
        if (!decisionTyped || decisionSaving) return
        if (sent == decisionServer) { decisionTyped = false; return }
        decisionSaving = true
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val (r, err) = partnerCall(lang) { Graph.api.listDecisionNote(listId, jsonBody("decisionNote" to sent)) }
            decisionSaving = false
            if (r?.success == true) {
                decisionServer = r.decisionNote?.trim() ?: sent
                if (decision.trim() == sent) decisionTyped = false
                decisionTickJob?.cancel(); decisionTick = true
                decisionTickJob = viewModelScope.launch { delay(1600); decisionTick = false }
            } else note = r?.error ?: r?.message ?: err
        }
    }

    /** A pick changed (quoting): after 350 ms ask for the sentence of the picks as they stand; only the LAST call writes. */
    private fun followSelection() {
        val listId = id ?: return
        val d = detail ?: return
        if (!d.isQuoting || decisionTyped || decisionServer.isNotEmpty()) return
        val items = d.proposal?.items.orEmpty()
        if (items.isEmpty()) return
        reasonJob?.cancel()
        val seq = ++reasonSeq
        reasonJob = viewModelScope.launch {
            delay(350)
            val (r, _) = partnerCall(lang) { Graph.api.listReason(listId, jsonBody("selections" to selectionsBody(items, picks))) }
            if (r?.success == true && seq == reasonSeq && !decisionTyped && decisionServer.isEmpty()) decision = r.reason.orEmpty()
        }
    }
    /** The note per winning seller, typed on the order letters sheet (keyed as the proposal names the seller). */
    var sellerNotes by mutableStateOf<Map<String, String>>(emptyMap())
    var placing by mutableStateOf(false)
        private set
    /** The award's refusal, shown on the letters sheet too (the screen note sits under it). */
    var placeError by mutableStateOf<String?>(null)
        private set

    /** Every answered read lands here: a moved stage or status forgets the walk and the picks. */
    /**
     * Ledger 308: a bound draft row's FULL variant list (`GET lists/items/{id}/variants/?cpid=`), keyed "itemId/cpid"
     * — the row's chip is a menu of it. `candidates[].variants` are only the variants fitting the asked size, so they
     * are never the menu. Read once per row with the page, for rows with `canChooseVariant` and `nVariants > 1`.
     */
    var variantLists by mutableStateOf<Map<String, List<PLVariant>>>(emptyMap())
        private set
    private val variantsAsked = mutableSetOf<String>()

    private fun readVariants(d: PurchaseListDetail) {
        if (!d.isDraft) return
        d.items.orEmpty().forEach { item ->
            val itemId = item.id ?: return@forEach
            val sel = item.selected ?: return@forEach
            val cpid = sel.cpid ?: return@forEach
            if (item.boundCpid == null || sel.canChooseVariant != true || (sel.nVariants ?: 0) <= 1) return@forEach
            val k = "$itemId/$cpid"
            if (!variantsAsked.add(k)) return@forEach
            viewModelScope.launch {
                val (r, _) = partnerCall(lang) { Graph.api.listItemVariants(itemId, cpid) }
                val rows = r?.variants
                if (rows != null) variantLists = variantLists + (k to rows) else variantsAsked.remove(k)
            }
        }
    }

    /** Ledger 309: amounts stepped on the cards and not yet answered by the server — shown at once. */
    var qtySteps by mutableStateOf<Map<String, Double>>(emptyMap())
        private set
    private val qtyWrites = mutableMapOf<String, Job>()

    /** A step shows at once; ONE write (`edit/ {qty}`) once the stepping has rested 0.7 s, then the list is read again. */
    fun stepQty(itemId: String, v: Double) {
        qtySteps = qtySteps + (itemId to v)
        qtyWrites[itemId]?.cancel()
        qtyWrites[itemId] = viewModelScope.launch {
            delay(700)
            val (r, err) = partnerCall(lang) { Graph.api.listItemEdit(itemId, jsonBody("qty" to WorkisMoney.qty(v))) }
            if (r == null || !r.success) note = r?.error ?: r?.message ?: err
            // the step stands until the fresh page is in — the old amount never flashes back
            val read = id?.let { listId -> partnerCall(lang) { Graph.api.listDetail(listId) }.first }
            qtySteps = qtySteps - itemId
            if (read != null) landed(read)
        }
    }

    /** Ledger 318: the quote count while the stepper is pressed (null = the server's). */
    var quoteN by mutableStateOf<Int?>(null)
        private set
    private var quoteWrite: Job? = null

    /** A step shows at once; after 0.7 s of rest the record goes back WHOLE, then the list is read again. A refusal is the note and the number returns. */
    fun stepQuotes(n: Int, q: ai.workis.jowi.data.PLQuoteFrom) {
        val listId = id ?: return
        quoteN = n
        quoteWrite?.cancel()
        quoteWrite = viewModelScope.launch {
            delay(700)
            val (r, err) = partnerCall(lang) { Graph.api.listQuoteFrom(listId, ai.workis.jowi.data.QuoteCount.record(q, n)) }
            if (r == null || r.success == false) note = r?.error ?: r?.message ?: err ?: ai.workis.jowi.data.statusMessage(-1, lang)
            val read = partnerCall(lang) { Graph.api.listDetail(listId) }.first
            quoteN = null
            if (read != null) landed(read)
        }
    }

    private fun landed(r: PurchaseListDetail) {
        val cur = currentStage(r)
        val status = r.list?.status
        if (detail != null && (cur != lastCurrent || status != lastStatus)) {
            shown = null
            if (status != lastStatus) picks = emptyMap()
        }
        lastCurrent = cur; lastStatus = status
        detail = r; error = null
        readVariants(r)
        afterStep?.let { step ->
            afterStep = null
            listStageOf(step)?.takeIf { exists(it, r) }?.let { shown = it }
        }
        // the field: the server's note when there is one; else, while quoting, Jowi's sentence once
        // (then it follows the selection); never over what the buyer is typing or a save on its way
        if (!decisionTyped && !decisionSaving) {
            decisionServer = r.list?.decisionNote?.trim().orEmpty()
            if (decisionServer.isNotEmpty()) decision = decisionServer
            else if (!r.isQuoting) decision = ""
            else if (!decisionPrefilled) {
                r.proposal?.reason?.takeIf { it.isNotBlank() }?.let { decision = it; decisionPrefilled = true }
            }
        }
    }

    fun pick(itemId: String, key: String) { picks = picks + (itemId to key); followSelection() }
    /** "Toplu seçim" and "hepsini bu satıcıdan al" (ledger 94): the whole selection at once; empty = Jowi's. */
    fun pickAll(all: Map<String, String>) { picks = all; followSelection() }

    /** The currency choice on its way to the server (ledger 93) — a re-read never overwrites it. */
    var currencyPending by mutableStateOf<String?>(null)
        private set

    /** Ledger 123, step one: Jowi reads the sentence — nothing is saved. A refusal is the server's sentence. */
    fun readQuoteFrom(text: String, onDone: (ai.workis.jowi.data.QuoteFromReading?, String?) -> Unit) {
        val listId = id ?: return
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listQuoteFrom(listId, jsonBody("text" to text)) }
            val reading = r?.reading?.takeIf { r.success != false }
            onDone(reading, if (reading == null) r?.error ?: r?.message ?: err ?: ai.workis.jowi.data.statusMessage(-1, lang) else null)
        }
    }

    /** Step two: the reading's record goes back untouched; then the list is read again. Null = done. */
    fun confirmQuoteFrom(record: kotlinx.serialization.json.JsonObject, onDone: (String?) -> Unit) {
        val listId = id ?: return
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listQuoteFrom(listId, record) }
            if (r == null || r.success == false) { onDone(r?.error ?: r?.message ?: err ?: ai.workis.jowi.data.statusMessage(-1, lang)); return@launch }
            val (d, _) = partnerCall(lang) { Graph.api.listDetail(listId) }
            if (d != null) landed(d)
            onDone(null)
        }
    }

    /** `POST lists/{id}/note/ {quoteCurrency}` — only that field; a refusal is the server's sentence and the re-read puts the picker back. */
    fun saveCurrency(value: String) {
        val listId = id ?: return
        if (currencyPending != null) return
        currencyPending = value
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listNote(listId, NoteBody(quoteCurrency = value)) }
            if (r?.success != true) note = r?.error ?: r?.message ?: err
            val (d, _) = partnerCall(lang) { Graph.api.listDetail(listId) }
            if (d != null) landed(d)
            currencyPending = null
        }
    }

    /**
     * The order letters' "Siparişleri ver": `selections` ({itemId: {seller_id, sku}} | {skip: true}),
     * `decisionNote` (trimmed, always sent — "" when the field is empty), `sellerNotes` ({sellerId: text}, empty ones
     * dropped). The server's sentence is the note; orders back = the sheet closes, the picks reset
     * and the page re-reads onto Sipariş.
     */
    fun placeOrders(selections: JsonObject, onPlaced: () -> Unit) {
        val listId = id ?: return
        if (placing) return
        placing = true; note = null; placeError = null
        val notes = sellerNotes.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }
        val body = jsonBody(
            "selections" to selections,
            // ALWAYS the field's words as they stand (Django 2026-11-16): "" = the buyer emptied it —
            // the order is born without a note and the saved one is cleared; a missing key would
            // keep the saved note instead
            "decisionNote" to decision.trim(),
            "sellerNotes" to notes.takeIf { it.isNotEmpty() }?.let { m -> JsonObject(m.mapValues { JsonPrimitive(it.value) }) },
        )
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listAwardSelections(listId, body) }
            placing = false
            note = r?.message ?: r?.error ?: err
            r?.target?.takeIf { it.kind == "list" && it.id == listId && it.step.isNotEmpty() }?.let { afterStep = it.step }
            if (r?.code == ai.workis.jowi.data.SeatApproval.SENT) {
                // ledger 188: a preparing seat's award waits for a full seat's yes — no order was
                // placed; the sheet closes onto the comparison with the server's sentence, the picks stay
                onPlaced()
            } else if (r != null && r.success != false && !r.orderIds.isNullOrEmpty()) {
                picks = emptyMap(); sellerNotes = emptyMap(); shown = null
                // the award carried the field's words: nothing is left to save, the re-read brings the note
                decisionTyped = false; reasonJob?.cancel()
                onPlaced()
            } else placeError = r?.error ?: r?.message ?: err
            load()
        }
    }

    /** `POST lists/{id}/requote-skipped/ {carry}` — the items left out become their own request;
     *  the server's sentence is the note and the child list appears under the header. */
    fun requoteSkipped(carry: Boolean) {
        val listId = id ?: return
        if (busy) return
        busy = true; note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listRequoteSkipped(listId, jsonBody("carry" to carry)) }
            busy = false
            note = r?.message ?: r?.error ?: err
            load()
        }
    }

    /** The buyer's "acele" on a draft's row: `POST lists/items/{id}/edit/ {urgent}`, then the re-read. */
    fun setUrgent(itemId: String, on: Boolean) {
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listItemEdit(itemId, jsonBody("urgent" to on)) }
            if (r == null || !r.success) note = r?.error ?: r?.message ?: err
            load()
        }
    }

    /** A row's quantity and unit (ledgers 83/84): `POST lists/items/{id}/edit/` with ONLY what
     *  changed — `qty` as typed (the server reads comma or point, clears on empty, refuses zero),
     *  `unit` = a value of `list.units`. A refusal hands the server's sentence back to the form
     *  (it stays there); a success re-reads and clears the screen note. */
    fun editAmount(itemId: String, qty: String?, unit: String?, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listItemEdit(itemId, jsonBody("qty" to qty, "unit" to unit)) }
            if (r == null || !r.success) { onDone(r?.error ?: r?.message ?: err ?: ""); return@launch }
            note = null
            onDone(null)
            load()
        }
    }

    private fun act(after: Boolean = true, call: suspend () -> Pair<Boolean, String?>) {
        busy = true
        viewModelScope.launch {
            val (ok, msg) = try { call() } catch (e: Exception) { false to (partnerCall<Unit>(lang) { throw e }.second) }
            busy = false
            if (!ok || msg != null) note = msg
            if (after) load()
        }
    }

    /** Re-read and hand the fresh detail back (a sheet reads its own row from it). */
    suspend fun reload(): PurchaseListDetail? {
        val listId = id ?: return null
        val (r, err) = partnerCall(lang) { Graph.api.listDetail(listId) }
        if (r != null) landed(r) else error = err
        return r
    }

    /** Ledgers 302 / 305: the row's own firms — the FULL list of ticked keys (null = `{reset: true}`, no control
     *  draws it now). A refusal's sentence goes back to the caller; a success re-reads the list. */
    fun setAskFrom(itemId: String, firms: List<String>?, onDone: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val body = if (firms == null) jsonBody("reset" to true)
            else jsonBody("firms" to kotlinx.serialization.json.JsonArray(firms.map { JsonPrimitive(it) }))
            val (r, err) = partnerCall(lang) { Graph.api.listItemAskFrom(itemId, body) }
            val ok = r?.success == true
            if (ok) load()
            onDone(ok, r?.error ?: r?.message?.takeIf { !ok } ?: err)
        }
    }

    fun deleteItem(itemId: String) = act { Graph.api.listItemDelete(itemId).let { it.success to (it.message ?: it.error) } }

    /**
     * A suggestion joins as a product row `{cpid, sellerId}` (2026-10-02). "Already on the
     * list." (400) → the note; `needs_variant` → that row opens on its variant list at once.
     */
    fun addSuggestion(s: PLSuggestion, onNeedsVariant: (PLItem, String) -> Unit) {
        addProductRow(s.cpid ?: return, s.sellerId, onNeedsVariant = onNeedsVariant)
    }

    /** A line of the add-item search (2026-10-05): `{cpid, sellerId, q}` + `sku` only when the
     *  line is ONE variant of a multi-variant family (the per-row search's rule). */
    fun addSearchResult(r: PLSearchResult, q: String, qty: String = "", onNeedsVariant: (PLItem, String) -> Unit) {
        val sku = if (r.resolved == true && (r.nVariants ?: 0) > 1) r.sku else null
        addProductRow(r.cpid ?: return, r.sellerId, sku, q, qty = qty, onNeedsVariant = onNeedsVariant)
    }

    /** `fromItem` = the row whose Jowi card added this one ("+ Ekle", 2026-10-20) — the stage
     *  then stays on that source row; any other add whose reply says `askUse` opens the stage
     *  on the new row (the variant sheet, when `needs_variant`, opens over it first). */
    private fun addProductRow(
        cpid: String, sellerId: String?, sku: String? = null, q: String? = null, fromItem: String? = null,
        qty: String? = null,
        onAdded: () -> Unit = {}, onNeedsVariant: (PLItem, String) -> Unit,
    ) {
        val listId = id ?: return
        if (busy) return
        busy = true
        viewModelScope.launch {
            // qty as typed (ledger 83): the server reads comma or point and refuses zero; NO unit
            // (ledger 84) — the server fills the seller's selling unit
            val body = jsonBody(
                "cpid" to cpid, "sellerId" to sellerId?.let { it.toIntOrNull() ?: it },
                "sku" to sku?.takeIf { it.isNotEmpty() }, "q" to q?.takeIf { it.isNotEmpty() },
                "fromItem" to fromItem?.takeIf { it.isNotEmpty() },
                "qty" to qty?.trim()?.takeIf { it.isNotEmpty() },
            )
            val (r, err) = partnerCall(lang) { Graph.api.listAddProduct(listId, body) }
            busy = false
            if (r?.success != true) { note = r?.error ?: r?.message ?: err; load(); return@launch }
            onAdded()
            if (fromItem == null && r.askUse == true) r.itemId?.let { showStage(it) }
            val fresh = reload()
            if (r.needsVariant == true) fresh?.items?.firstOrNull { it.id == r.itemId }?.let { onNeedsVariant(it, cpid) }
        }
    }
    /** A free-text row `{name, qty?, unit?}` — `qty` as typed (ledger 83; the server reads comma
     *  or point and answers a zero or a bad number with its sentence); `unit` = a value of
     *  `list.units`, picked, never typed (ledger 84). */
    fun addItem(name: String, qty: String?, unit: String, fromItem: String? = null, onDone: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) {
                Graph.api.listAddItem(id!!, jsonBody("name" to name, "qty" to qty?.trim()?.takeIf { it.isNotEmpty() }, "unit" to unit.ifBlank { null }, "fromItem" to fromItem?.takeIf { it.isNotEmpty() }))
            }
            val ok = r?.success == true
            onDone(ok, r?.message ?: r?.error ?: err)
            if (ok) {
                // a manual row never asks today (it binds nothing) — honoured all the same
                if (fromItem == null && r.askUse == true) r.itemId?.let { showStage(it) }
                load()
            }
        }
    }

    // ---------- Jowi's stage (2026-10-20, ledger 66) ----------

    /** The row the buyer put on the stage (a badge, an add that asks, an answer); null = Jowi's own pick. */
    var stageItemId by mutableStateOf<String?>(null)
        private set
    /** × / "Atla" / the summary line shut the stage; a badge or the summary line opens it again. */
    var stageClosed by mutableStateOf(false)
        private set
    /** The question's text line — a chip SETS it, only "Jowi'ye söyle" sends it. */
    var useDraft by mutableStateOf("")
    /** `use/` is out — the stage's slash breathes. */
    var useReading by mutableStateOf(false)
        private set
    /** Cards that landed from a `use/` or `bind/` reply before the re-read carries them on the row
     *  (by item id; an explicit null = the reply dropped the row's card, so the stale one goes too). */
    var stageCards by mutableStateOf<Map<String, PLUseCard?>>(emptyMap())
        private set
    /** "sourceItemId|complementKey" added from a card this session → "Eklendi". */
    var addedFromStage by mutableStateOf<Set<String>>(emptySet())
        private set
    /** The page scrolls to the stage once it is drawn (the stage clears it). */
    var stageScrollPending by mutableStateOf(false)

    fun cardOf(item: PLItem): PLUseCard? {
        val id = item.id
        return if (id != null && stageCards.containsKey(id)) stageCards[id] else item.use?.card
    }
    /** A reply's `card` (present or null) stands for the row until the next re-read carries it. */
    private fun freshCard(itemId: String, card: PLUseCard?) { stageCards = stageCards + (itemId to card) }

    /** The stage's row: the explicit one, else the first that asks, else the first `better` card. Drafts only
     *  (no bound check — after "Buna geç" the server itself says `fits` + `switched`, ledger 67). */
    fun stageItem(d: PurchaseListDetail): PLItem? {
        if (!d.isDraft || stageClosed) return null
        val items = d.items.orEmpty()
        stageItemId?.let { sid -> items.firstOrNull { it.id == sid }?.let { return it } }
        return items.firstOrNull { it.askUse == true }
            ?: items.firstOrNull { cardOf(it)?.verdict == "better" }
    }

    fun complementKey(itemId: String, c: PLUseComplement) = "$itemId|${c.key}"

    /** A badge tap or an add that asks: that row on the stage, scrolled to. */
    fun showStage(itemId: String) {
        if (stageItemId != itemId) useDraft = ""
        stageItemId = itemId; stageClosed = false; stageScrollPending = true
    }
    fun closeStage() { stageClosed = true; stageScrollPending = false }
    /** The summary line under a shut stage: Jowi picks the row again. */
    fun reopenStage() { stageClosed = false; stageItemId = null }

    /**
     * `POST lists/items/{id}/use/` — `{use}` (a real answer) or `{skip: true}` (blank text).
     * A card lands on the stage at once and the re-read then carries it on the row; a null card
     * on an answer → `nothing` as the screen note and the stage closes; a skip closes it.
     */
    fun answerUse(itemId: String, text: String?, nothing: String) {
        if (useReading) return
        val t = text?.trim().orEmpty()
        useReading = true; note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.listItemUse(itemId, if (t.isEmpty()) UseBody(skip = true) else UseBody(use = t)) }
            useReading = false
            if (r == null || !r.success) { note = r?.error ?: r?.message ?: err; load(); return@launch }
            val card = r.card
            when {
                t.isEmpty() -> closeStage()
                card == null -> { note = nothing; closeStage() }
                else -> { freshCard(itemId, card); stageItemId = itemId }
            }
            useDraft = ""
            load()
        }
    }

    /** One spec of a sourced row's card (ledger 127): the server writes it on the row ("Beden: 9 (L)")
     *  and answers the card as it now stands — drawn as it comes. A refusal (`unknown_spec`, `sent`)
     *  is a code, not a sentence: nothing is printed, the re-read shows where the row stands. */
    fun answerSpec(itemId: String, label: String, value: String) {
        if (label.isEmpty()) return
        viewModelScope.launch {
            val (r, _) = partnerCall(lang) {
                Graph.api.listItemSpec(itemId, kotlinx.serialization.json.buildJsonObject {
                    put("label", kotlinx.serialization.json.JsonPrimitive(label))
                    put("value", kotlinx.serialization.json.JsonPrimitive(value))
                })
            }
            if (r?.success == true && r.card != null) freshCard(itemId, r.card)
            load()
        }
    }

    /** "Buna geç": the bind door with the alternative's `cpid` + `sellerId`; the reply's `card`
     *  (`fits` + `switched`) is on the stage at once, then the re-read, then the variant rule as
     *  on any bind (the variant list opens when one must still be chosen). */
    fun switchTo(itemId: String, alt: PLUseAlternative, onNeedsVariant: (PLItem, String) -> Unit) {
        val cpid = alt.cpid?.takeIf { it.isNotEmpty() } ?: return
        if (busy) return
        busy = true; note = null
        viewModelScope.launch {
            val (ok, msg) = bindItem(itemId, cpid, sellerId = alt.sellerId)
            busy = false
            if (!ok) { note = msg; return@launch }
            stageItemId = itemId
            val row = reload()?.items?.firstOrNull { it.id == itemId } ?: return@launch
            val c = row.candidates?.firstOrNull { it.cpid == cpid }
            if (c != null && c.canChooseVariant == true && c.resolved != true) onNeedsVariant(row, cpid)
        }
    }

    /** "+ Ekle": a catalogue complement through the product door (`cpid`, `sellerId`, `fromItem`),
     *  a free one through the manual door (`{name, fromItem}`). The stage stays on the source row;
     *  the new row's own badge waits. */
    fun addComplement(fromItemId: String, c: PLUseComplement, onNeedsVariant: (PLItem, String) -> Unit) {
        val key = complementKey(fromItemId, c)
        if (key in addedFromStage) return
        stageItemId = fromItemId
        val cpid = c.cpid?.takeIf { it.isNotEmpty() }
        if (cpid != null) {
            addProductRow(cpid, c.sellerId, fromItem = fromItemId, onAdded = { addedFromStage = addedFromStage + key }, onNeedsVariant = onNeedsVariant)
        } else {
            val name = c.name?.trim().orEmpty().ifEmpty { return }
            addItem(name, null, "", fromItem = fromItemId) { ok, msg -> if (ok) addedFromStage = addedFromStage + key else note = msg }
        }
    }
    /** `{cpid}` selects, `{cpid: ""}` unselects, `+ sku` chooses the variant, a search pick adds `sellerId` + `q`. → (ok, the server's sentence).
     *  The reply's `card` (2026-10-21) is the row's use card after the bind — it takes the stage's
     *  place for the row at once (null drops a stale card) until the re-read carries it. */
    suspend fun bindItem(itemId: String, cpid: String?, sku: String? = null, sellerId: String? = null, q: String? = null): Pair<Boolean, String?> {
        val (r, err) = partnerCall(lang) {
            Graph.api.listItemBind(itemId, BindBody(cpid.orEmpty(), sku?.takeIf { it.isNotEmpty() }, sellerId?.takeIf { it.isNotEmpty() }, q?.takeIf { it.isNotEmpty() }))
        }
        if (r?.success == true) freshCard(itemId, r.card)
        return (r?.success == true) to (r?.error ?: r?.message ?: err)
    }
    suspend fun search(itemId: String, q: String): List<PLSearchResult> =
        partnerCall(lang) { Graph.api.listItemSearch(itemId, q) }.first?.results.orEmpty()
    /** `GET lists/search/?q=` — the catalogue search for a row not created yet. */
    suspend fun searchNew(q: String): List<PLSearchResult> =
        partnerCall(lang) { Graph.api.listsSearch(q) }.first?.results.orEmpty()
    suspend fun variants(itemId: String, cpid: String): Pair<PLVariantList?, String?> =
        partnerCall(lang) { Graph.api.listItemVariants(itemId, cpid) }

    /** Note + letter save on focus exit; the letter goes with <br> line breaks. */
    fun saveNote(noteText: String, letter: String) {
        val listId = id ?: return
        viewModelScope.launch {
            val l = letter.trim()
            val (r, err) = partnerCall(lang) { Graph.api.listNote(listId, NoteBody(noteText, if (l.isEmpty()) "" else l.replace("\n", "<br>"))) }
            if (r?.success == true) {
                tickJob?.cancel(); noteTick = true
                tickJob = launch { delay(1400); noteTick = false }
            } else note = r?.error ?: r?.message ?: err
        }
    }
    /**
     * The first matched row the request waits for: not `complete`, with candidates (a
     * free-text row never blocks). A `request-quotes/` 400 is the variant gate only when
     * such a row exists — the same 400 also means "nothing covers the list" (2026-10-03).
     */
    fun firstOpenRow(): PLItem? = detail?.items.orEmpty().firstOrNull { it.complete == false && !it.candidates.isNullOrEmpty() }

    /** The first row the gate waits for after the product/variant rows (ledgers 83/84) — every
     *  row counts, free text too: the first without a quantity, else the first without a unit. */
    fun firstAmountRow(): PLItem? = detail?.items.orEmpty().let { items ->
        items.firstOrNull { !hasQty(it) && it.id != null } ?: items.firstOrNull { !hasUnit(it) && it.id != null }
    }

    /** `onDone(ok, the server's sentence, the refusal's code)` — the code as sent ("" included), null when the key is absent (ledger 124). */
    fun requestQuotes(excluded: List<String>, sign: Boolean = false, onDone: (Boolean, String?, String?) -> Unit) {
        viewModelScope.launch {
            var code: String? = null
            val (r, err) = try {
                Graph.api.listRequestQuotes(id!!, RequestQuotesBody(excluded, sign = true.takeIf { sign })) to null
            } catch (e: retrofit2.HttpException) {
                val (said, c) = ai.workis.jowi.data.refusalFromBody(e, lang)
                code = c
                null to said
            } catch (e: java.io.IOException) {
                null to ai.workis.jowi.data.statusMessage(null, lang)
            } catch (e: Exception) {
                null to ai.workis.jowi.data.statusMessage(-1, lang)
            }
            val ok = r != null && r.success != false
            onDone(ok, r?.message ?: r?.error ?: err, r?.code ?: code)
            if (ok) { note = r?.message; load() }
        }
    }
    fun chase() = act { Graph.api.listChase(id!!).let { true to (it.message ?: it.error) } }
    fun rfqPdfUrl(sellerId: String?): String = WORKIS_BASE_URL + "workis/lists/$id/rfq-pdf/" + (sellerId?.let { "?seller=$it" } ?: "")
}

/** A row says how many: `qty` above zero (`null` = not written; Django note 2026-11-10). */
private fun hasQty(item: PLItem): Boolean = (item.qty ?: 0.0) > 0.0

/** A row says its unit: one of `list.units`, never '' (same note, §5 — ledger 84). */
private fun hasUnit(item: PLItem): Boolean = !item.unit.isNullOrBlank()

private data class SendGroup(val key: String, val rows: List<PLSendRow>)

private fun sendGroups(d: PurchaseListDetail): List<SendGroup> {
    val order = mutableListOf<String>()
    val map = mutableMapOf<String, MutableList<PLSendRow>>()
    for (r in d.sendPreview.orEmpty()) {
        val k = r.g.orEmpty()
        if (k !in map) { order += k; map[k] = mutableListOf() }
        map[k]!! += r
    }
    // sellers first, the uncovered group last (as on the web)
    return order.sortedBy { if (it == "~uncovered") 1 else 0 }.map { SendGroup(it, map[it].orEmpty()) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListDetailScreen(
    listId: String, onBack: () -> Unit, onThread: (String) -> Unit = {}, canWithdraw: Boolean = false, onOpenList: (String) -> Unit = {}, onCari: ((String) -> Unit)? = null,
    /** Ledger 299: the stage the row that led here named (`target.step`: list · request · quotes · orders) —
     *  the page opens on it once, when the list has reached it; otherwise on its current one. */
    opens: String = "",
) {
    val vm: ListDetailViewModel = viewModel(key = "list-$listId")
    var opened by remember(listId, opens) { mutableStateOf(false) }
    LaunchedEffect(vm.detail != null, opens) {
        val read = vm.detail ?: return@LaunchedEffect
        if (opened) return@LaunchedEffect
        opened = true
        val named = listStageOf(opens)
        if (named != null && exists(named, read)) vm.shown = named
    }
    val colors = WorkisTheme.colors
    LaunchedEffect(listId) { vm.bind(listId) }
    val d = vm.detail
    // Jowi's page + scope: "bu listede kaç kalem var?" is answered from THIS list (2026-09-19)
    LaunchedEffect(listId, d?.list?.title, d?.isDraft) { ai.workis.jowi.data.ScreenContext.openList(listId, d?.list?.title, d?.isDraft == true) }
    // ledger 247: what THIS list's page draws at its stage; the scope's name stays the list's (no title here)
    val jowiCtx = androidx.compose.ui.platform.LocalContext.current
    val jowiStatus = d?.list?.status
    LaunchedEffect(listId, jowiStatus) {
        if (jowiStatus == null) return@LaunchedEffect
        ai.workis.jowi.data.ScreenContext.openList(listId, d?.list?.title, d?.isDraft == true)
        ai.workis.jowi.data.ScreenContext.set(
            ai.workis.jowi.data.TradeScreenLabels.LIST_DETAIL, ai.workis.jowi.data.jsonBody("status" to jowiStatus),
            ai.workis.jowi.data.TradeScreenLabels.listDetail(jowiCtx::getString, jowiStatus == "draft", jowiStatus == "quoting"),
        )
    }
    var pickItem by remember { mutableStateOf<PLItem?>(null) }
    // open the pick sheet straight on this candidate's variant list (`needs_variant`)
    var pickVariantCpid by remember { mutableStateOf<String?>(null) }
    // the row "Teklif iste" was refused for — opened once the send sheet is gone
    var pendingPick by remember { mutableStateOf<PLItem?>(null) }
    // the row whose quantity and unit are being written (ledgers 83/84), and the one the send
    // gate named — opened once the send sheet is gone
    var qtyItem by remember { mutableStateOf<PLItem?>(null) }
    var pendingQty by remember { mutableStateOf<PLItem?>(null) }
    // an unsent note / letter in a field holds the changes/ re-read back (the pill waits)
    var typing by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showSend by remember { mutableStateOf(false) }
    // the order letters before the award (2026-10-29): one paper + one note per winning seller
    var showLetters by remember { mutableStateOf(false) }
    var requoteAsk by remember { mutableStateOf(false) }
    // (title, url) of the PDF on screen — a request letter or a quote
    var pdf by remember { mutableStateOf<Pair<String, String>?>(null) }
    val rfqTitle = stringResource(R.string.rfq_doc)
    val quoteTitle = stringResource(R.string.quote_doc)
    LaunchedEffect(d?.isWorking) { while (vm.detail?.isWorking == true) { delay(4_000); vm.load() } }
    LaunchedEffect(showSend, pendingPick) {
        val p = pendingPick
        if (!showSend && p != null) { delay(350); pendingPick = null; pickVariantCpid = null; pickItem = p }
    }
    LaunchedEffect(showSend, pendingQty) {
        val q = pendingQty
        if (!showSend && q != null) { delay(350); pendingQty = null; qtyItem = q }
    }

    // the web shows the pencil for draft and quoting only (panel_list_detail.html:185)
    val canRename = d != null && (d.isDraft || d.isQuoting)
    // ledger 242: the bar's one-line title was cut beside "Teklif iste" — then the page prints the name in full
    var titleCut by remember { mutableStateOf(false) }
    ConsoleSub(
        title = d?.list?.title ?: "",
        onBack = onBack,
        titleContent = { ListTitle(vm.pendingTitle ?: d?.list?.title.orEmpty(), editable = canRename, onRename = vm::rename) { titleCut = it } },
        // ledger 307: the page's one tinted action (request quotes) stands at the FOOT of a draft, under the
        // server's sentence of what the send will do — no longer in the bar
        // a pull re-reads the page — never under a reader who is typing (the watcher's own rule)
        onRefresh = { if (!typing) vm.load() },
    ) {
        // hoisted: Jowi's stage scrolls the page to itself (a badge tap, an add that asks)
        val pageScroll = rememberScrollState()
        Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(pageScroll).imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ChangesWatch("lists", "quotes", typing = typing) { vm.load() } // changes/ (2026-10-03)
            when {
                d != null -> {
                    Header(d, (vm.pendingTitle ?: d.list?.title).takeIf { titleCut })
                    ListLinks(d, onOpenList)
                    NoteBand(vm.note)
                    // a withdrawn request starts again as a new draft (ledger 88)
                    if (vm.copyable) CopyAsDraftButton(vm.copying) { vm.copyAsDraft(onOpenList) }
                    if (d.isWorking) Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.faint)
                        Spacer(Modifier.width(10.dp))
                        Text(listStageWord(d.list?.stage) ?: stringResource(R.string.processing), fontSize = 13.sp, color = colors.muted)
                    }
                    // Liste › Talep › Teklifler › Sipariş (ledger 79): one stage on screen, the
                    // strip and a horizontal swipe move only between the stages reached
                    val steps = listSteps(d)
                    val sel = vm.shown?.takeIf { exists(it, d) } ?: currentStage(d)
                    val reached = steps.filter { it.exists }.map { it.stage }
                    val walk by rememberUpdatedState { forward: Boolean ->
                        val i = reached.indexOf(sel)
                        val j = if (forward) i + 1 else i - 1
                        if (i >= 0 && j in reached.indices) vm.shown = reached[j]
                    }
                    StageWalk(steps, sel) { s -> if (exists(s, d)) vm.shown = s }
                    // the swipe: only a mostly-horizontal drag of ≥ 48 px counts. The detector
                    // starts after the HORIZONTAL slop, so a vertical drag goes to the page's
                    // scroll untouched; a child that takes the drag first (a row's urgent swipe,
                    // the suggestions' strip) consumes it and the walk never sees it.
                    Box(
                        Modifier.fillMaxWidth().pointerInput(listId) {
                            var start = Offset.Zero
                            var last = Offset.Zero
                            detectHorizontalDragGestures(
                                onDragStart = { start = it; last = it },
                                onDragEnd = {
                                    val dx = last.x - start.x
                                    val dy = last.y - start.y
                                    if (abs(dx) >= 48f && abs(dx) > abs(dy) * 1.5f) walk(dx < 0)
                                },
                                onHorizontalDrag = { change, _ -> last = change.position },
                            )
                        },
                    ) {
                        Crossfade(targetState = sel, label = "listStage") { stage ->
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                when (stage) {
                                    ListStage.List -> ItemsSegment(
                                        d, vm,
                                        onPick = { pickVariantCpid = null; pickItem = it },
                                        onAdd = { showAdd = true },
                                        onNeedsVariant = { row, cpid -> pickVariantCpid = cpid; pickItem = row },
                                        onTyping = { typing = it },
                                        pageScroll = pageScroll,
                                        onQty = { qtyItem = it },
                                    )
                                    ListStage.Request -> RequestPage(d, vm, withdrawable = vm.withdrawable ?: canWithdraw)
                                    ListStage.Quotes -> DecisionPage(
                                        d, vm,
                                        onAward = { showLetters = true },
                                        onQuotePdf = { url -> pdf = quoteTitle to url },
                                    )
                                    ListStage.Order -> OrderPage(d, vm, onRequote = { requoteAsk = true })
                                }
                                // under every stage once the request is out: the letters, then the tables
                                if (!d.isDraft) {
                                    RfqDocRows(d) { sellerId -> pdf = rfqTitle to vm.rfqPdfUrl(sellerId) }
                                    onCari?.let { CariRows(d, it) }
                                    ChatInvitesSection(d, onThread)
                                }
                            }
                        }
                    }
                }
                vm.error != null -> Text(vm.error.orEmpty(), color = colors.danger, fontSize = 13.sp)
                else -> Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) { WorkisMark(size = 26, breathing = true) }
            }
            Spacer(Modifier.height(30.dp))
        }
        if (d != null && d.isDraft && d.isReady && !d.items.isNullOrEmpty() && (vm.shown ?: ListStage.List) == ListStage.List) SendFoot(d.sendSummary) { showSend = true }
        }
    }

    pickItem?.let { item ->
        key(item.id) { CandidateSheet(item, d?.isDraft == true, vm, openVariantsFor = pickVariantCpid, prices = d?.showsPrices ?: true) { pickItem = null; pickVariantCpid = null } }
    }
    if (showAdd) AddItemSheet(vm, prices = d?.showsPrices ?: true, units = d?.list?.units.orEmpty(), onPick = { r, q, qty ->
        // a catalogue line, named and given its quantity (ledger 83), no unit — the server fills
        // the seller's (ledger 84): the sheet is gone; `needs_variant` opens that row's variant list
        showAdd = false
        vm.addSearchResult(r, q, qty) { row, cpid -> pickVariantCpid = cpid; pickItem = row }
    }) { showAdd = false }
    if (showSend && d != null) SendPreviewSheet(d, vm, onRefused = { msg, row ->
        // the gate's sentence names the rows (2026-10-03): it becomes the screen note and
        // the first open row opens once the send sheet is gone
        vm.note = msg; vm.shown = ListStage.List; pendingQty = null; pendingPick = row; showSend = false
    }, onNoQty = { msg, row ->
        // the quantity and unit gate (ledgers 83/84): no row waits for its product or variant,
        // so the first row without a quantity, else without a unit, opens its amount form
        vm.note = msg; vm.shown = ListStage.List; pendingQty = row; showSend = false
    }) { showSend = false }
    qtyItem?.let { item -> key(item.id) { RowAmountSheet(item, d?.list?.units.orEmpty(), vm) { qtyItem = null } } }
    pdf?.let { (title, url) -> PdfViewerDialog(title, url = url, fileName = if (title == rfqTitle) "talep-formu.pdf" else "teklif.pdf") { pdf = null } }
    if (showLetters && d != null) OrderLettersSheet(d, vm) { showLetters = false }
    if (requoteAsk) {
        // "Sipariş dışı kalanlarla yeni talep": carried quotes or a fresh round, or nothing
        AlertDialog(
            onDismissRequest = { requoteAsk = false },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.requote_skipped), color = colors.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(R.string.requote_hint), fontSize = 14.sp, lineHeight = 20.sp, color = colors.muted)
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                        TextButton(onClick = { requoteAsk = false; vm.requoteSkipped(carry = true) }) { Text(stringResource(R.string.requote_carry), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
                        TextButton(onClick = { requoteAsk = false; vm.requoteSkipped(carry = false) }) { Text(stringResource(R.string.requote_fresh), color = colors.accentText, fontWeight = FontWeight.Medium) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { requoteAsk = false }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
        )
    }
}

// ---------- the four stages ----------

enum class ListStage { List, Request, Quotes, Order }

/** The server's step word of a list target (ledgers 299 / 300). */
internal fun listStageOf(step: String?): ListStage? = when (step) {
    "list" -> ListStage.List; "request" -> ListStage.Request; "quotes" -> ListStage.Quotes; "orders" -> ListStage.Order; else -> null
}

internal fun nQuotes(d: PurchaseListDetail) = d.proposal?.nQuotes ?: 0
private fun isOrdered(d: PurchaseListDetail) = d.list?.status == "ordered"

/** ordered → Sipariş; draft → Liste; else Teklifler once a quote is in, Talep before. */
private fun currentStage(d: PurchaseListDetail): ListStage = when {
    isOrdered(d) -> ListStage.Order
    d.isDraft -> ListStage.List
    nQuotes(d) > 0 -> ListStage.Quotes
    else -> ListStage.Request
}

private fun exists(s: ListStage, d: PurchaseListDetail): Boolean = when (s) {
    ListStage.List -> true
    ListStage.Request -> !d.isDraft
    ListStage.Quotes -> !d.isDraft && (nQuotes(d) > 0 || isOrdered(d))
    ListStage.Order -> isOrdered(d)
}

private data class ListStep(val stage: ListStage, val state: String, val label: String, val exists: Boolean)

/** The strip's states, the order walk's words: done · now · wait. */
@Composable
private fun listSteps(d: PurchaseListDetail): List<ListStep> {
    val done = isOrdered(d)
    val n = nQuotes(d)
    return listOf(
        ListStep(ListStage.List, if (d.isDraft) "now" else "done", stringResource(R.string.stage_list), true),
        ListStep(ListStage.Request, if (d.isDraft) "wait" else if (n == 0 && !done) "now" else "done", stringResource(R.string.stage_request), exists(ListStage.Request, d)),
        ListStep(ListStage.Quotes, if (done) "done" else if (n > 0) "now" else "wait", stringResource(R.string.stage_quotes), exists(ListStage.Quotes, d)),
        ListStep(ListStage.Order, if (done) "now" else "wait", stringResource(if (done) R.string.ls_ordered else R.string.stage_order), done),
    )
}

/**
 * The strip in the seller card's grammar (QuotesScreen `InvitationWalk`): ✓ done · ● now ·
 * ○ not reached (55 %, not tappable) — a shape AND a word, never colour alone. The shown step
 * sits on a soft capsule.
 */
@Composable
private fun StageWalk(steps: List<ListStep>, selected: ListStage, onPick: (ListStage) -> Unit) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 1.dp),
    ) {
        steps.forEachIndexed { i, s ->
            if (i > 0) Text("›", fontSize = 11.sp, color = colors.faint)
            val isSel = s.stage == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSel) colors.ink.copy(alpha = 0.07f) else Color.Transparent, CircleShape)
                    .selectable(selected = isSel, enabled = s.exists, role = Role.Tab) { onPick(s.stage) }
                    .alpha(if (s.exists) 1f else 0.55f)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                StepGlyph(s.state, cut = colors.canvas)
                Spacer(Modifier.width(5.dp))
                Text(
                    s.label,
                    fontSize = 12.sp,
                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                    color = when { isSel -> colors.ink; s.exists -> colors.muted; else -> colors.faint },
                    maxLines = 1, softWrap = false,
                )
            }
        }
    }
}

/** Where this list came from and the lists that continue it (`requote-skipped`, both ways). */
@Composable
private fun ListLinks(d: PurchaseListDetail, onOpenList: (String) -> Unit) {
    val colors = WorkisTheme.colors
    val parent = d.list?.parent?.takeIf { !it.id.isNullOrEmpty() }
    val children = d.list?.children.orEmpty().filter { !it.id.isNullOrEmpty() }
    if (parent == null && children.isEmpty()) return
    val sourceWord = stringResource(R.string.source_list)
    val nextWord = stringResource(R.string.continued_in)
    SurfaceCard {
        (listOfNotNull(parent?.let { sourceWord to it }) + children.map { nextWord to it }).forEachIndexed { i, (word, l) ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { l.id?.let(onOpenList) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(if (l === parent) WorkisIcons.Undo else WorkisIcons.ArrowRightCircle, contentDescription = null, tint = colors.faint, modifier = Modifier.size(15.dp))
                Text(word, fontSize = 13.sp, color = colors.muted)
                Text(l.title.orEmpty(), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRightAuto, contentDescription = null, tint = colors.faint)
            }
        }
    }
}

/** The request letters as quiet rows under every non-draft stage: faint icon, muted words. */
@Composable
private fun RfqDocRows(d: PurchaseListDetail, onOpen: (String?) -> Unit) {
    val colors = WorkisTheme.colors
    val docs = d.rfqDocs.orEmpty()
    if (docs.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        docs.forEach { doc ->
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(doc.sellerId) }.padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(WorkisIcons.DocText, contentDescription = null, tint = colors.faint, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.rfq_doc), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.muted, maxLines = 1, softWrap = false)
                Text(
                    " · " + (doc.lbl?.short ?: doc.number).orEmpty(),
                    fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

/**
 * The buyer's current account with each quoting firm (`proposal.quotes[].cariFirm`, ledger 112):
 * one quiet row per firm the server names an account with; the key goes back as it came. No
 * account yet → no row, and nothing at all when no quote carries one.
 */
@Composable
private fun CariRows(d: PurchaseListDetail, onOpen: (String) -> Unit) {
    val colors = WorkisTheme.colors
    val rows = buildList<Pair<String, String>> {
        d.proposal?.quotes.orEmpty().forEach { q ->
            val f = q.cariFirm?.takeIf { it.isNotEmpty() } ?: return@forEach
            if (any { it.first == f }) return@forEach
            val name = d.proposal?.sellerTotals?.firstOrNull { it.sellerId != null && it.sellerId == q.seller }?.lbl?.short
            add(f to (name ?: q.number).orEmpty())
        }
    }
    if (rows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEach { (firm, name) ->
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(firm) }.padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(WorkisIcons.CreditCard, contentDescription = null, tint = colors.faint, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.cari_title), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.muted, maxLines = 1, softWrap = false)
                if (name.isNotEmpty()) Text(
                    " · $name", fontSize = 14.sp, color = colors.muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

@Composable
private fun Header(d: PurchaseListDetail, fullTitle: String? = null) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // the list's name in full, as typed — never recased, never cut (ledger 242); the bar keeps its title (rename lives there)
        fullTitle?.takeIf { it.isNotEmpty() }?.let {
            Text(it, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, color = colors.ink, modifier = Modifier.padding(bottom = 2.dp).semantics { heading() })
        }
        // ledger 320: where the list stands in one line, the server's own count — the app counts nothing
        d.list?.headText?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted) }
        // the strip says the status (2026-10-29): up here the tags, the web's meta line
        // ("19.10.2026 01:55 · Jowi") and, on the right, whose move it is — blue only when
        // it is the buyer's own (the rule on `WorkisColors.blue`)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (d.list?.demo == true) StatusPill(stringResource(R.string.demo_tag))
            if (d.list?.held != null) StatusPill(stringResource(R.string.held_tag), Beige)
            // ledger 206: the source is the SERVER's word (`sourceLabel`) or nothing — the `source` code is never printed
            // ledger 306: the origin's own words take the older source word's place when the server names one
            val meta = listOfNotNull(metaDate(d.list?.createdAt), d.list?.origin?.text?.takeIf { it.isNotEmpty() } ?: d.list?.sourceLabel).filter { it.isNotEmpty() }
            if (meta.isNotEmpty()) Text(meta.joinToString(" · "), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.weight(1f))
            when {
                isOrdered(d) -> d.orders.orEmpty().mapNotNull { it.poNumber?.takeIf { p -> p.isNotEmpty() } }.takeIf { it.isNotEmpty() }?.let {
                    Text(it.joinToString(" · "), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                d.isQuoting && nQuotes(d) > 0 -> Text(stringResource(R.string.awaiting_your_pick), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.blue, maxLines = 1, softWrap = false)
                d.isQuoting -> Text(stringResource(R.string.awaiting_quote), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.muted, maxLines = 1, softWrap = false)
            }
        }
        val project = d.projects?.firstOrNull { it.id == d.list?.projectId }?.name ?: d.projects?.firstOrNull { it.isDefault == true }?.name
        project?.let {
            Text("📁 " + stringResource(R.string.project_label) + ": $it", fontSize = 12.sp, color = colors.muted)
            Text(stringResource(R.string.project_hint), fontSize = 11.sp, lineHeight = 15.sp, color = colors.faint)
        }
    }
}

/** "2026-10-19T01:55:12+00:00" → "19.10.2026 04:55" in Istanbul — the reader's clock (ledger 104). */
private fun metaDate(iso: String?): String? = iso?.let(WorkisClock::stamp)

/**
 * The list's name in the bar (`POST lists/{id}/rename/`, 2026-10-19): tap-to-edit while the
 * list is a draft or out for quotes (a faint pencil says so), a plain title otherwise. Done or
 * focus loss commits a trimmed, non-empty, changed value; a refusal falls back to the title.
 */
@Composable
private fun RowScope.ListTitle(title: String, editable: Boolean, onRename: (String) -> Unit, onCut: (Boolean) -> Unit = {}) {
    val colors = WorkisTheme.colors
    var editing by remember { mutableStateOf(false) }
    LaunchedEffect(editable) { if (!editable) editing = false }
    if (!editable || !editing) {
        Row(
            Modifier.weight(1f).then(
                if (editable) Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.groups_rename)) { editing = true } else Modifier,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontSize = 22.sp, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, onTextLayout = { onCut(it.hasVisualOverflow) }, modifier = Modifier.weight(1f, fill = false))
            if (editable) {
                Spacer(Modifier.width(6.dp))
                Icon(WorkisIcons.Pencil, contentDescription = null, tint = colors.faint, modifier = Modifier.size(14.dp))
            }
        }
        return
    }
    var field by remember { mutableStateOf(TextFieldValue(title, selection = TextRange(title.length))) }
    val focus = remember { FocusRequester() }
    var hadFocus by remember { mutableStateOf(false) }
    fun commit() {
        if (!editing) return
        editing = false
        val want = field.text.trim()
        if (want.isNotEmpty() && want != title) onRename(want)
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        value = field,
        onValueChange = { field = it },
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp, color = colors.ink),
        cursorBrush = SolidColor(colors.accentText),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit() }),
        modifier = Modifier.weight(1f).focusRequester(focus).onFocusChanged {
            if (it.isFocused) hadFocus = true else if (hadFocus) commit()
        },
    )
}

// ---------- Liste ----------

/** One row per invited seller — the buyer's door onto that seller's table. */
@Composable
private fun ChatInvitesSection(d: PurchaseListDetail, onThread: (String) -> Unit) {
    val colors = WorkisTheme.colors
    val invites = d.chatInvites.orEmpty().filter { !it.id.isNullOrEmpty() }
    if (invites.isEmpty()) return
    Spacer(Modifier.height(14.dp))
    FormSection(stringResource(R.string.chat_invites_title).capitals()) {
        invites.forEachIndexed { i, inv ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { inv.id?.let(onThread) }.padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Icon(WorkisIcons.Bubble, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(10.dp))
                Text(inv.lbl?.short ?: inv.lbl?.long.orEmpty(), fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                (inv.unread ?: 0).takeIf { it > 0 }?.let {
                    StatusPill("$it " + stringResource(R.string.order_unread), Kiremit500)
                    Spacer(Modifier.width(6.dp))
                }
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint)
            }
            if (i < invites.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(colors.border))
        }
    }
}

@Composable
private fun ItemsSegment(
    d: PurchaseListDetail, vm: ListDetailViewModel, onPick: (PLItem) -> Unit, onAdd: () -> Unit,
    onNeedsVariant: (PLItem, String) -> Unit, onTyping: (Boolean) -> Unit, pageScroll: ScrollState,
    onQty: (PLItem) -> Unit = {},
) {
    val colors = WorkisTheme.colors
    // the web's order: Jowi's note, then how the list was built, Jowi's stage, then the rows
    JowiNoteCard(d, onPick)
    ProvenanceCard(d)
    // Jowi's stage (ledger 66): one row at a time, drafts only — a section, never a sheet
    if (d.isDraft) JowiStage(d, vm.stageItem(d), vm, pageScroll, onNeedsVariant)
    if (d.isDraft) DraftCards(d, vm, onPick, onAdd, onQty)
    else SurfaceCard {
        d.items.orEmpty().forEachIndexed { i, item ->
            ItemRow(
                item, draft = false, prices = d.showsPrices, onClick = { onPick(item) }, onDelete = {},
                card = vm.cardOf(item), onBadge = { item.id?.let(vm::showStage) }, units = d.list?.units, vm = vm,
            )
            if (i < d.items.orEmpty().lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
        }
    }
    // the section's footer, under the frame
    Text(stringResource(R.string.list_rows_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
    val sug = d.suggestions.orEmpty()
    if (sug.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Eyebrow(stringResource(R.string.suggestions_title).capitals())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                sug.forEach { s -> SuggestionCard(s, d.isDraft, d.showsPrices) { vm.addSuggestion(s, onNeedsVariant) } }
            }
            Text(stringResource(R.string.suggestions_sub), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
    val reqs = d.generalRequirements.orEmpty()
    if (reqs.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Eyebrow(stringResource(R.string.requirements_title).capitals())
            SurfaceCard { reqs.forEach { Text("• $it", fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted) } }
        }
    }
    QuoteFromRow(d, vm)
    QuoteCurrencyRow(d, vm)
    if (d.isDraft) NoteLetterSection(d, vm, onTyping)
}

/**
 * "Kimden teklif isteyelim?" (ledger 123): the server's summary of how many quotes and from whom,
 * its warning under it. On a draft (`canChange`) the row opens the sentence form; otherwise it
 * only says. No ready-made 3 / 5 buttons (as iOS).
 */
@Composable
private fun QuoteFromRow(d: PurchaseListDetail, vm: ListDetailViewModel) {
    val colors = WorkisTheme.colors
    val q = d.quoteFrom ?: return
    val summary = q.summary?.takeIf { it.isNotEmpty() } ?: return
    val door = q.canChange == true
    var open by remember { mutableStateOf(false) }
    // ledger 125: 22 dp above the heading (the page's 14 + 8) — the rows' hint closes its card,
    // this heading starts its own section
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow(stringResource(R.string.quote_from_title).capitals())
        SurfaceCard(if (door) Modifier.clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button) { open = true } else Modifier) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(summary, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink, modifier = Modifier.weight(1f))
                // ledger 126: the row SAYS it can be changed — the word, not a chevron
                if (door) { Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.quote_from_change), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText) }
            }
        }
        // ledger 318: how many quotes the request aims at, between the server's bounds; the summary above is the server's answer
        ai.workis.jowi.data.QuoteCount.of(q)?.let { c ->
            val n = vm.quoteN ?: c.n
            val label = stringResource(R.string.quote_count_label)
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(label, fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                    Text("$n", fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
                    QtyStepper(label, n.toDouble(), min = c.min.toDouble(), max = c.max.toDouble(), word = "") { vm.stepQuotes(it.toInt(), q) }
                }
            }
        }
        q.warning?.takeIf { it.isNotEmpty() }?.let {
            Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
        }
        if (door) Text(stringResource(R.string.quote_from_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
    }
    if (open) QuoteFromDialog(q, vm) { open = false }
}

/**
 * The buyer tells Jowi in a sentence; Jowi says how it read it; the buyer confirms. This field
 * goes to `quote-from/` only, never to `ask/`. Nothing is saved until "Evet, böyle", and that is
 * open only while a reading without a question stands for the text now in the field.
 */
@Composable
private fun QuoteFromDialog(q: ai.workis.jowi.data.PLQuoteFrom, vm: ListDetailViewModel, onDismiss: () -> Unit) {
    val colors = WorkisTheme.colors
    var text by remember { mutableStateOf(q.sentence.orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reading by remember { mutableStateOf<ai.workis.jowi.data.QuoteFromReading?>(null) }
    var readText by remember { mutableStateOf("") }
    val shown = reading?.takeIf { readText == text }
    // ledger 243: a name several member firms fit — every firm starts on, the buyer turns off what it does not want
    var unticked by remember { mutableStateOf(setOf<String>()) }
    val choices = shown?.takeIf { it.ask.isNullOrEmpty() }?.let { ai.workis.jowi.data.QuoteFromChoices.of(it.choices) }.orEmpty()
    val record = shown?.takeIf { it.ask.isNullOrEmpty() }?.record
        ?.let { ai.workis.jowi.data.QuoteFromChoices.merged(it, choices, unticked, shown.saidOnly == true) }
    // ledger 312: a named firm not on the buyer's list is a door to "Tedarikçi ekle"; the sentence is read again after
    var adding by remember { mutableStateOf<String?>(null) }
    fun read() {
        val sent = text
        if (busy || sent.isBlank()) return
        busy = true; error = null
        vm.readQuoteFrom(sent) { r, msg -> busy = false; reading = r; readText = sent; unticked = emptySet(); error = msg }
    }
    val fc = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue)
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = colors.surface,
        title = { Text(stringResource(R.string.quote_from_title), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it; error = null },
                    minLines = 2, maxLines = 5, shape = RoundedCornerShape(14.dp), colors = fc, enabled = !busy,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp).readingStep(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = { read() }, enabled = !busy && text.isNotBlank(), border = BorderStroke(1.dp, colors.border)) {
                    Text(stringResource(R.string.use_tell), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (!busy && text.isNotBlank()) colors.ink else colors.faint)
                }
                error?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
                shown?.let { r ->
                    Eyebrow(stringResource(R.string.quote_from_understood).capitals())
                    val ask = r.ask.orEmpty()
                    if (ask.isNotEmpty()) Text(ask, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink)
                    else Text(r.summary.orEmpty(), fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                    r.warning?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint) }
                    ai.workis.jowi.data.NotInList.names(r.notInList).forEach { name ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(enabled = !busy, role = Role.Button) { adding = name },
                        ) {
                            Icon(androidx.compose.material.icons.Icons.Filled.Add, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.supplier_add) + ": " + name, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.accentText)
                        }
                    }
                    if (choices.isNotEmpty()) {
                        r.choose?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted) }
                        choices.forEach { c ->
                            val on = c.key !in unticked
                            Row(
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .toggleable(value = on, enabled = !busy, role = Role.Switch) { unticked = if (it) unticked - c.key else unticked + c.key },
                            ) {
                                Text(c.name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = on, onCheckedChange = null, enabled = !busy,
                                    colors = SwitchDefaults.colors(checkedTrackColor = SuccessGreen, checkedThumbColor = colors.surface),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (busy) CircularProgressIndicator(Modifier.padding(horizontal = 12.dp).size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
            else TextButton(onClick = {
                val rec = record ?: return@TextButton
                busy = true; error = null
                vm.confirmQuoteFrom(rec) { msg -> busy = false; if (msg == null) onDismiss() else error = msg }
            }, enabled = record != null) {
                Text(stringResource(R.string.quote_from_confirm), color = if (record != null) colors.accentText else colors.faint, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel), color = colors.muted) } },
    )
    adding?.let { name -> SupplierAddSheet(prefill = name, onDismiss = { adding = null }) { adding = null; read() } }
}

/**
 * The currency the request is quoted in (ledger 93): the draft chooses from the SERVER's choices
 * and the choice is written at once; a sent list only says it. Nothing is defaulted here — an
 * absent `quoteCurrency` (an older server) draws nothing.
 */
@Composable
private fun QuoteCurrencyRow(d: PurchaseListDetail, vm: ListDetailViewModel) {
    val colors = WorkisTheme.colors
    val cur = d.quoteCurrency ?: return
    val choices = d.quoteCurrencies.orEmpty().filter { it.value != null }
    fun word(v: String) = choices.firstOrNull { it.value == v }?.label?.takeIf { it.isNotEmpty() } ?: v
    if (d.isDraft && choices.isNotEmpty()) {
        val shown = vm.currencyPending ?: cur
        val saving = vm.currencyPending != null
        var open by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.quote_currency_label), fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                    Box {
                        Row(
                            Modifier.clip(RoundedCornerShape(10.dp)).clickable(enabled = !saving, role = Role.DropdownList) { open = true }.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (saving) { CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 2.dp, color = colors.faint); Spacer(Modifier.width(8.dp)) }
                            Text(word(shown), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (saving) colors.faint else colors.ink, maxLines = 1)
                            Spacer(Modifier.width(6.dp))
                            Text("⌄", color = colors.faint)
                        }
                        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
                            choices.forEach { c ->
                                val v = c.value.orEmpty()
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(word(v), color = colors.ink, fontWeight = if (v == shown) FontWeight.SemiBold else FontWeight.Normal) },
                                    onClick = { open = false; if (v != shown) vm.saveCurrency(v) },
                                )
                            }
                        }
                    }
                }
            }
            Text(stringResource(R.string.quote_currency_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
        }
    } else if (!d.isDraft) {
        val w = word(cur)
        if (w.isNotEmpty()) SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.quote_currency_label), fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                Text(w, fontSize = 14.sp, color = colors.muted, maxLines = 1)
            }
        }
    }
}

/**
 * How the list was built (2026-10-06, `list.provenance`): collapsed, above the rows — the
 * buyer's sentence, Jowi's reading of the job, the problem, then the card's questions in
 * order. Read-only history: the list is the truth after the build; no price, no seller.
 */
@Composable
private fun ProvenanceCard(d: PurchaseListDetail) {
    val colors = WorkisTheme.colors
    val p = d.list?.provenance ?: return
    var open by rememberSaveable(d.list.id) { mutableStateOf(false) }
    SurfaceCard {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.list_provenance_title), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp).rotate(if (open) 90f else 0f))
        }
        if (open) {
            ProvenanceBlock(p)
            // the needs built into this draft later (`more`), under the first block
            p.more.forEach { m ->
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                ProvenanceLabel(stringResource(R.string.provenance_later))
                ProvenanceBlock(m)
            }
        }
    }
}

/** The web's small labels over each part of the block ("Yazdığınız", "Jowi işi şöyle okudu"…). */
@Composable
private fun ProvenanceLabel(s: String) {
    val lang by Graph.language.collectAsState()
    Text(s.uppercase(Locale.forLanguageTag(lang)), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp, color = WorkisTheme.colors.faint)
}

/** One need's block, labelled as on the web: the buyer's sentence, the job, the problem, the questions answered. */
@Composable
private fun ProvenanceBlock(p: PLProvenance) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (p.sentence.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ProvenanceLabel(stringResource(R.string.provenance_you_wrote))
            Text("“${p.sentence}”", fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink)
        }
        if (p.job.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ProvenanceLabel(stringResource(R.string.provenance_job_read))
            Text(p.job, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
        }
        if (p.problem.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ProvenanceLabel(stringResource(R.string.provenance_behind))
            Text(p.problem, fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink)
        }
        if (p.qa.isNotEmpty()) ProvenanceLabel(stringResource(R.string.provenance_questions))
        p.qa.forEach { r ->
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // a note answered no question; an older list kept only the answer (question "")
                if (!r.note && r.question.isNotEmpty()) Text(r.question, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
                when {
                    r.note -> Text(stringResource(R.string.provenance_note) + ": " + r.answer, fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink)
                    r.skipped -> Text(stringResource(R.string.provenance_skipped), fontSize = 13.sp, fontStyle = FontStyle.Italic, color = colors.faint)
                    else -> Text(r.answer, fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink)
                }
            }
        }
    }
}

/**
 * Jowi's note (2026-10-03; on every built list with ≥ 2 rows since 2026-10-09, not only a
 * need-built one — drawn wherever present): the salesperson's re-read before the buyer sees the list — the
 * summary, then the findings with their kind in words (incompatible / problem in the warning
 * colour, the word always); a finding naming a row (1-based) opens that row as a tap on it
 * does. No price, no seller in it.
 */
@Composable
private fun JowiNoteCard(d: PurchaseListDetail, onPick: (PLItem) -> Unit) {
    val colors = WorkisTheme.colors
    val note = d.list?.jowiNote ?: return
    val summary = note.summary?.trim().orEmpty()
    val findings = note.findings.orEmpty().filter { !it.text.isNullOrBlank() }
    if (summary.isEmpty() && findings.isEmpty()) return
    val items = d.items.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // the web's title carries `at[:16]`
        val at = note.at
        val head = stringResource(R.string.jowi_note_title) + if (!at.isNullOrEmpty()) " · " + WorkisClock.stamp(at) else ""
        Eyebrow(head.capitals())
        // the web's card (ledger 64): a note has a beige frame — colour says what the block IS (information)
        SurfaceCard(border = Beige.copy(alpha = 0.6f), fill = BeigeBg.copy(alpha = 0.35f)) {
            if (summary.isNotEmpty()) Text(summary, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink)
            findings.forEach { f ->
                val n = f.row?.toInt()
                val row = n?.let { k -> items.firstOrNull { it.n == k } ?: items.getOrNull(k - 1) }
                val warn = f.kind == "problem" || f.kind == "incompatible"
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = row != null) { row?.let(onPick) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        noteKindWord(f.kind), fontSize = 11.sp, fontWeight = FontWeight.Medium,
                        color = if (warn) Beige else colors.muted,
                        modifier = Modifier.background(if (warn) BeigeBg else colors.ink.copy(alpha = 0.07f), CircleShape).padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (n != null) Text("$n", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint)
                        Text(f.text.orEmpty(), fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink)
                    }
                    if (row != null) Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun noteKindWord(kind: String?): String = stringResource(
    when (kind) {
        "missing" -> R.string.note_kind_missing
        "incompatible" -> R.string.note_kind_incompatible
        "quantity" -> R.string.note_kind_quantity
        "standard" -> R.string.note_kind_standard
        "duplicate" -> R.string.note_kind_duplicate
        "problem" -> R.string.note_kind_problem
        else -> R.string.note_kind_note
    },
)

/** `prices` false = a buyer seat (`list.prices`): no catalogue price, range or placeholder. */
/**
 * A draft as drawn (ledger 307, boards "Liste, seçim bekliyor" / "Liste, hazır"): the notes of what is still open
 * as a group of their own, then ONE card per product — no row number, no dot, no frame around the rows — then
 * the door to a new row. A sent list keeps its rows (`ItemRow`).
 */
@Composable
private fun DraftCards(d: PurchaseListDetail, vm: ListDetailViewModel, onPick: (PLItem) -> Unit, onAdd: () -> Unit, onQty: (PLItem) -> Unit) {
    val colors = WorkisTheme.colors
    val items = d.items.orEmpty()
    val notes = listOf(
        items.count { !it.candidates.isNullOrEmpty() && it.complete != true } to stringResource(R.string.list_open_rows),
        items.count { !hasQty(it) } to stringResource(R.string.list_rows_no_qty),
        items.count { !hasUnit(it) } to stringResource(R.string.list_rows_no_unit),
    ).filter { it.first > 0 }
    if (notes.isNotEmpty()) SurfaceCard {
        notes.forEach { (n, words) ->
            // the count leads in ink, the rest in the muted tone
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.ink, fontWeight = FontWeight.SemiBold)) { append("$n ") }
                    withStyle(SpanStyle(color = colors.muted)) { append(words) }
                },
                fontSize = 12.sp, lineHeight = 17.sp,
            )
        }
    }
    // "Sizde" stands beside ONE word on the page: the first row that waits for a choice
    val waits = items.firstOrNull { !it.candidates.isNullOrEmpty() && it.complete != true }?.id
    // "Sizin yazdığınız" only where the reader is the writer — a list born of a phone order or a repeat purchase
    // keeps the neutral "İstenen"
    val own = (d.list?.origin?.kind?.takeIf { it.isNotEmpty() } ?: "request") == "request"
    var deleting by remember { mutableStateOf<PLItem?>(null) }
    var addingSupplier by remember { mutableStateOf(false) }
    items.forEach { item ->
        // the buyer's "acele" is the leading swipe, deleting the trailing one (ledger 309: no "Sil" on the card);
        // neither dismisses — the card settles back, deleting asks first
        UrgentSwipe(urgent = item.urgent == true, enabled = item.id != null, onToggle = { item.id?.let { vm.setUrgent(it, item.urgent != true) } }, onDelete = { deleting = item }) {
            DraftCard(
                item, own = own, turn = item.id != null && item.id == waits, units = d.list?.units, vm = vm,
                onPick = { onPick(item) }, onQty = { if (item.id != null) onQty(item) }, onAddSupplier = { addingSupplier = true },
            )
        }
    }
    deleting?.let { item ->
        ConfirmDialog(
            title = stringResource(R.string.delete_item), message = item.selected?.name?.takeIf { it.isNotEmpty() } ?: item.name.orEmpty(), destructive = true,
            onDismiss = { deleting = null },
        ) { deleting = null; item.id?.let { vm.deleteItem(it) } }
    }
    // the board "Listede tedarikçiler": a firm not on the list enters from a card; the list is read again
    if (addingSupplier) SupplierAddSheet(onDismiss = { addingSupplier = false }) { notice ->
        addingSupplier = false
        vm.note = notice.takeIf { it.isNotEmpty() }
        vm.load()
    }
    Text("+ " + stringResource(R.string.add_item), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText, modifier = Modifier.clickable(onClick = onAdd).padding(horizontal = 4.dp, vertical = 6.dp))
}

/** One product's card: the name and its amount; the reader's own words; the variant; the firms it is asked of. */
@Composable
private fun DraftCard(
    item: PLItem, own: Boolean, turn: Boolean, units: List<WorkisUnit>?, vm: ListDetailViewModel,
    onPick: () -> Unit, onQty: () -> Unit, onAddSupplier: () -> Unit,
) {
    val colors = WorkisTheme.colors
    val sel = item.selected
    val carried = !item.candidates.isNullOrEmpty()
    val stepped = item.id?.let { vm.qtySteps[it] }
    SurfaceCard(Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onPick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // a product's name only once one is chosen; till then the row's own words
            Text(
                (if (item.boundCpid != null) sel?.name?.takeIf { it.isNotEmpty() } else null) ?: item.name ?: "—",
                fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp, color = colors.ink, maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (item.urgent == true) { Spacer(Modifier.width(6.dp)); UrgentWord() }
            Spacer(Modifier.width(8.dp))
            // the amount is its own door (ledgers 83 / 84): what is written in ink, "adet?" / "birim?" in the accent
            val unitText = WorkisUnit.text(item.unit, item.unitContent, units)
            val qtyAsk = stringResource(R.string.qty_ask)
            val unitAsk = stringResource(R.string.unit_ask)
            Text(
                buildAnnotatedString {
                    if (hasQty(item)) withStyle(SpanStyle(color = colors.ink, fontFamily = WorkisMono)) { append(WorkisMoney.qty(stepped ?: item.qty)) }
                    else withStyle(SpanStyle(color = colors.accentText)) { append(qtyAsk) }
                    append(" ")
                    if (hasUnit(item)) withStyle(SpanStyle(color = colors.ink)) { append(unitText) }
                    else withStyle(SpanStyle(color = colors.accentText)) { append(unitAsk) }
                },
                fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 130.dp).clickable(role = Role.Button, onClick = onQty).padding(horizontal = 2.dp, vertical = 2.dp),
            )
            // the amount's own − / + (ledger 309): it changes the number — the unit is changed in the form the
            // words open. Only on a row that has an amount.
            val itemId = item.id
            if (itemId != null && hasQty(item)) {
                Spacer(Modifier.width(6.dp))
                QtyStepper(
                    name = (if (item.boundCpid != null) sel?.name?.takeIf { it.isNotEmpty() } else null) ?: item.name.orEmpty(),
                    value = stepped ?: item.qty ?: 1.0,
                ) { vm.stepQty(itemId, it) }
            }
        }
        // the words as typed, in quotes, then the requirements
        val typed = item.name.orEmpty().trim()
        val said = listOfNotNull(
            typed.takeIf { it.isNotEmpty() }?.let { stringResource(if (own) R.string.row_you_wrote else R.string.asked_label) + ": “$it”" },
        ) + item.requirements.orEmpty().filter { it.isNotEmpty() }
        if (said.isNotEmpty()) Text(said.joinToString(" · "), fontSize = 12.sp, lineHeight = 17.sp, color = colors.faint, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (carried) VariantChip(item, turn, vm, onPick) else SourcedLine()
        // Jowi's line (ledger 66): the badge — a door to the stage — and "Kullanım: …"
        JowiRowLine(item, vm.cardOf(item), true) { item.id?.let(vm::showStage) }
        item.askFrom?.takeIf { it.firms.isNotEmpty() }?.let {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            AskFromFirms(it, true, item.id, vm)
            Text(
                "+ " + stringResource(R.string.supplier_add), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText,
                modifier = Modifier.clickable(role = Role.Button, onClick = onAddSupplier).padding(vertical = 4.dp),
            )
        }
    }
}

/**
 * The amount's small − / + on a draft card (ledger 309; iOS draws the system stepper): one bordered capsule, two
 * keys, ±1 between 1 and 99 999. Read "<product>, Miktar ±1".
 */
@Composable
private fun QtyStepper(name: String, value: Double, min: Double = 1.0, max: Double = 99_999.0, word: String? = null, onStep: (Double) -> Unit) {
    val colors = WorkisTheme.colors
    val word = word ?: stringResource(R.string.qty_field)
    val shape = RoundedCornerShape(8.dp)
    @Composable
    fun key(sign: String, next: Double, enabled: Boolean) {
        Box(
            Modifier.size(width = 32.dp, height = 30.dp)
                .clickable(enabled = enabled, role = Role.Button) { onStep(next) }
                .semantics { contentDescription = listOf(name, word).filter { it.isNotEmpty() }.joinToString(", ") + " ${sign}1" },
            contentAlignment = Alignment.Center,
        ) { Text(sign, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = if (enabled) colors.ink else colors.faint) }
    }
    Row(Modifier.clip(shape).border(1.dp, colors.border, shape), verticalAlignment = Alignment.CenterVertically) {
        key("−", value - 1, value - 1 >= min)
        Box(Modifier.width(1.dp).height(18.dp).background(colors.border))
        key("+", value + 1, value + 1 <= max)
    }
}

/**
 * The row's variant, on the row (ledger 307): a small bordered control in the neutral tint — "Varyant <chosen> ⌄"
 * once the row is `complete`, else what is still to choose (`variant_pick` with a product bound, `product_pick`
 * without), with "Sizde" in blue before it on the FIRST waiting row only. A menu when the server sent more than
 * one of the bound product's `variants` with the row (a choice writes `bind` with the `sku`); else the door to the
 * candidates. The compliance chip stays at the line's end.
 */
@Composable
private fun VariantChip(item: PLItem, turn: Boolean, vm: ListDetailViewModel, onPick: () -> Unit) {
    val colors = WorkisTheme.colors
    val sel = item.selected
    val done = item.complete == true
    val word = if (done) sel?.displayName.orEmpty() else stringResource(if (item.boundCpid != null) R.string.variant_pick else R.string.product_pick)
    // the candidate's own `variants` are only those fitting the asked size: the menu is the row's FULL list (ledger 308)
    val choices = vm.variantLists["${item.id}/${sel?.cpid}"].orEmpty().filter { !it.sku.isNullOrEmpty() }
    val menu = sel != null && item.boundCpid != null && sel.canChooseVariant == true && choices.size > 1
    var open by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!done && turn) Text(stringResource(R.string.order_who_me), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.blue)
        Box(Modifier.weight(1f, fill = false)) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    .clickable(enabled = !busy, role = Role.Button) { if (menu) open = true else onPick() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (done) Text(stringResource(R.string.variant_label), fontSize = 13.sp, color = colors.muted)
                Text(word, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f, fill = false))
                Text("⌄", fontSize = 13.sp, color = colors.muted)
            }
            if (menu && sel != null) androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
                choices.forEach { v ->
                    val chosen = done && v.sku == sel.sku
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text((if (chosen) "✓ " else "") + (v.name?.takeIf { it.isNotEmpty() } ?: v.sku.orEmpty()), fontSize = 14.sp, fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal, color = colors.ink) },
                        onClick = {
                            open = false
                            val id = item.id
                            if (id != null && !chosen) {
                                busy = true
                                scope.launch {
                                    val (ok, msg) = vm.bindItem(id, sel.cpid, sku = v.sku)
                                    busy = false
                                    if (!ok) vm.note = msg
                                    vm.load()
                                }
                            }
                        },
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        ComplianceChip(sel?.compliance)
    }
}

/**
 * The foot of a draft (ledger 307): the server's sentence of what the send will do — or, while `ready` is false,
 * what it still waits for (`blockers`) — above the page's one primary action, closed while not ready.
 */
@Composable
private fun SendFoot(s: ai.workis.jowi.data.SendSummary?, onSend: () -> Unit) {
    val colors = WorkisTheme.colors
    val blocked = s?.blocked == true
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        s?.lines.orEmpty().forEach { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted, textAlign = TextAlign.Center) }
        Button(
            onClick = onSend, enabled = !blocked,
            colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text(stringResource(R.string.request_quotes), fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
    }
}

@Composable
private fun ItemRow(
    item: PLItem, draft: Boolean, prices: Boolean, onClick: () -> Unit, onDelete: () -> Unit, card: PLUseCard? = null, onBadge: () -> Unit = {}, onQty: () -> Unit = {}, units: List<WorkisUnit>? = null,
    vm: ListDetailViewModel? = null,
) {
    val colors = WorkisTheme.colors
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Text("${item.n ?: 0}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint, modifier = Modifier.width(24.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Same grammar as the seller's card (2026-09-19): the PRODUCT leads once
            // there is one — the variant I would be buying — and my own words follow
            // as "İstenen: …". With the generic name on top the row read as a family.
            val sel = item.selected
            Row(verticalAlignment = Alignment.Top) {
                // the web's dot: green = a seller catalogue carries the row, kiremit = Workis
                // sources it — the words under the name say the same (never colour alone)
                val carried = !item.candidates.isNullOrEmpty()
                val dotWords = stringResource(if (carried) R.string.matched_in_catalogs else R.string.row_free_text)
                Box(Modifier.padding(top = 7.dp, end = 7.dp).size(7.dp).background(if (carried) SuccessGreen else Kiremit500, CircleShape).semantics { contentDescription = dotWords })
                // on a draft the product (family) leads and the chosen VARIANT's name sits
                // under it once one stands for it (`resolved`, 2026-10-02)
                Text((if (draft) sel?.name?.takeIf { it.isNotEmpty() } else sel?.displayName) ?: item.name ?: "—", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = colors.ink, maxLines = 3, modifier = Modifier.weight(1f, fill = false))
                // "+3": the other candidates, while none is bound (the web's `n_cands-1`)
                val n = item.candidates?.size ?: 0
                if (draft && item.boundCpid == null && n > 1) {
                    Spacer(Modifier.width(6.dp))
                    Text("+${n - 1}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 20.sp, color = colors.faint)
                }
                Spacer(Modifier.weight(1f))
                // the buyer's "acele" (ledger 79): the WORD is the status, beige only tints it
                if (item.urgent == true) {
                    Spacer(Modifier.width(6.dp))
                    UrgentWord()
                }
                // the unit as the reader's word + what one unit holds: "kutu (12 adet)" (ledger 84)
                val unitText = WorkisUnit.text(item.unit, item.unitContent, units)
                if (draft) {
                    // a draft row's quantity and unit are ONE door (ledgers 83/84): what is written
                    // in ink, "adet?" / "birim?" in the accent for what is not — the send waits for both
                    Spacer(Modifier.width(6.dp))
                    val qtyAsk = stringResource(R.string.qty_ask)
                    val unitAsk = stringResource(R.string.unit_ask)
                    Text(
                        buildAnnotatedString {
                            if (hasQty(item)) withStyle(SpanStyle(color = colors.ink, fontFamily = WorkisMono)) { append(WorkisMoney.qty(item.qty)) }
                            else withStyle(SpanStyle(color = colors.accentText)) { append(qtyAsk) }
                            append(" ")
                            if (hasUnit(item)) withStyle(SpanStyle(color = colors.ink)) { append(unitText) }
                            else withStyle(SpanStyle(color = colors.accentText)) { append(unitAsk) }
                        },
                        fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textAlign = TextAlign.End,
                        modifier = Modifier.widthIn(max = 150.dp).clickable(role = Role.Button, onClick = onQty).padding(horizontal = 2.dp),
                    )
                } else if (item.qty != null || unitText.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        (WorkisMoney.qty(item.qty) + " " + unitText).trim(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink,
                        textAlign = TextAlign.End, modifier = Modifier.widthIn(max = 150.dp),
                    )
                }
            }
            if (draft && sel != null && sel.resolved == true) {
                sel.variantName?.takeIf { it.isNotEmpty() && it != sel.name }?.let {
                    Text(it, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            AskedLine(if (sel != null) item.name else null, item.requirements)
            // Jowi's line (ledger 66): the badge — a door to the stage — and "Kullanım: …"
            JowiRowLine(item, card, draft, onBadge)
            if (draft) {
                DraftRowState(item, prices)
            } else if (sel != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sel.sku?.takeIf { it.isNotEmpty() }?.let { Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)) }
                    Spacer(Modifier.weight(1f))
                    ComplianceChip(sel.compliance)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // the server's label carries the mark of a virtual seller ("/ NAME", 2026-10-19)
                    SellerLabel(sel)
                    Spacer(Modifier.weight(1f))
                    VariantPrice(sel, prices)
                }
            } else {
                SourcedLine()
            }
            item.askFrom?.takeIf { it.firms.isNotEmpty() }?.let { AskFromFirms(it, draft, item.id, vm) }
            if (draft) Text(stringResource(R.string.delete_item), fontSize = 11.sp, color = colors.danger, modifier = Modifier.clickable(onClick = onDelete))
        }
    }
}

/**
 * Whom this row is asked of (ledgers 302 / 305). A draft: ONE LINE PER FIRM under the product — a mark (ticked
 * circle in the accent | hollow circle, faint), the name, and under it in the muted tone the counterpart it carries
 * (`note`), `ask_from_as_written` when it carries none, `ask_from_by_mail` when the request goes by e-mail. A tap
 * writes AT ONCE the row's full list (`lists/items/{id}/ask-from/ {firms}`, keys in the server's order): the tick
 * moves immediately, the list is read again; a refusal (a row left with nobody) is the server's sentence on the
 * page's note and the tick returns. A firm that cannot be asked is not a control and shows `why`. The two
 * headings only when BOTH kinds stand on the row. A sent list: each asked firm with the server's state words.
 */
@Composable
private fun AskFromFirms(a: ai.workis.jowi.data.AskFrom, draft: Boolean, itemId: String?, vm: ListDetailViewModel?) {
    val colors = WorkisTheme.colors
    if (!draft) {
        a.firms.filter { it.ticked || it.state.isNotEmpty() }.forEach { f ->
            Text(listOf(f.name, f.stateText).filter { it.isNotEmpty() }.joinToString(" · "), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        return
    }
    // the tap shown at once; the re-read (a new `a`) or a refusal puts the server's ticks back
    var local by remember(a) { mutableStateOf<Set<String>?>(null) }
    var busy by remember(a) { mutableStateOf(false) }
    val on = local ?: a.ticked.map { it.key }.toSet()
    val asWritten = stringResource(R.string.ask_from_as_written)
    val byMail = stringResource(R.string.ask_from_by_mail)
    val mine = a.firms.filter { it.mine }
    val found = a.firms.filter { !it.mine }
    val heads = mine.isNotEmpty() && found.isNotEmpty()
    @Composable
    fun group(head: String, firms: List<ai.workis.jowi.data.AskFromFirm>) {
        if (firms.isEmpty()) return
        if (heads) Text(head.capitals(), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.sp, color = colors.faint, modifier = Modifier.padding(top = 4.dp))
        firms.forEach { f ->
            val ticked = f.key in on
            val sub = if (!f.canAsk) listOfNotNull(f.why.takeIf { it.isNotEmpty() })
            else listOfNotNull(f.note.takeIf { it.isNotEmpty() }, asWritten.takeIf { !f.carries }, byMail.takeIf { f.channel == "email" })
            Row(
                Modifier.fillMaxWidth().heightIn(min = 36.dp).then(
                    if (f.canAsk && itemId != null && vm != null) Modifier.clickable(enabled = !busy, role = Role.Checkbox) {
                        val next = if (ticked) on - f.key else on + f.key
                        local = next; busy = true
                        vm.setAskFrom(itemId, a.firms.map { it.key }.filter { it in next }) { ok, msg ->
                            busy = false
                            if (!ok) { local = null; vm.note = msg }
                        }
                    } else Modifier,
                ).alpha(if (f.canAsk) 1f else 0.5f).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // the mark is drawn either way — a ticked circle | a hollow one — never the tick's absence alone
                if (ticked) Box(Modifier.size(19.dp).background(Kiremit400, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(WorkisIcons.Check, contentDescription = null, tint = OnKiremitFill, modifier = Modifier.size(11.dp))
                }
                else Box(Modifier.padding(horizontal = 1.5.dp).size(16.dp).border(1.2.dp, colors.faint, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(f.name, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
                if (sub.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(sub.joinToString(" · "), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, textAlign = TextAlign.End, modifier = Modifier.weight(1f, fill = false))
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth()) {
        group(stringResource(R.string.ask_from_mine), mine)
        group(stringResource(R.string.ask_from_found), found)
        if (on.isEmpty()) Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(WorkisIcons.Warning, contentDescription = null, tint = Beige, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(R.string.ask_from_none), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Beige)
        }
    }
}

/** "ACELE" — mono, beige on its soft tint, beside the quantity (the seller's card prints the same). */
@Composable
private fun UrgentWord() {
    val lang by Graph.language.collectAsState()
    Text(
        stringResource(R.string.urgent_word).uppercase(Locale.forLanguageTag(lang)),
        fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 1.sp, color = Beige, softWrap = false,
        modifier = Modifier.padding(top = 2.dp).background(BeigeBg, RoundedCornerShape(6.dp)).padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/**
 * A draft row's leading swipe (start → end) toggles "acele": the box settles back (never a
 * dismiss) and the list re-reads. The same toggle rides the row as an accessibility action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UrgentSwipe(urgent: Boolean, enabled: Boolean, onToggle: () -> Unit, onQty: (() -> Unit)? = null, onDelete: (() -> Unit)? = null, content: @Composable () -> Unit) {
    if (!enabled) { content(); return }
    val colors = WorkisTheme.colors
    val toggle by rememberUpdatedState(onToggle)
    // the trailing side: deleting where given (a draft card, ledger 309), else the amount
    val qty by rememberUpdatedState(onDelete ?: onQty)
    val deletes = onDelete != null
    val label = stringResource(if (urgent) R.string.not_urgent_action else R.string.urgent_action)
    val qtyLabel = stringResource(if (deletes) R.string.delete_item else R.string.qty_field)
    val state = rememberSwipeToDismissBoxState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        // the trailing swipe = "Miktar" (ledger 83), beside "Acele" as on iOS's swipe
        enableDismissFromEndToStart = onQty != null || onDelete != null,
        // never a dismiss: the row settles back, the server's re-read draws the word
        onDismiss = { v ->
            when (v) {
                SwipeToDismissBoxValue.StartToEnd -> toggle()
                SwipeToDismissBoxValue.EndToStart -> qty?.invoke()
                else -> Unit
            }
            scope.launch { state.reset() }
        },
        modifier = Modifier.semantics {
            customActions = listOfNotNull(
                CustomAccessibilityAction(label) { toggle(); true },
                qty?.let { q -> CustomAccessibilityAction(qtyLabel) { q(); true } },
            )
        },
        backgroundContent = {
            if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                Row(
                    Modifier.fillMaxSize().background(colors.ink.copy(alpha = 0.06f), RoundedCornerShape(10.dp)).padding(end = 14.dp),
                    horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(qtyLabel, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (deletes) colors.danger else colors.ink)
                    if (!deletes) {
                        Spacer(Modifier.width(8.dp))
                        Icon(WorkisIcons.Pencil, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxSize().background(BeigeBg, RoundedCornerShape(10.dp)).padding(start = 14.dp),
                    horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(WorkisIcons.Clock, contentDescription = null, tint = Beige, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Beige)
                }
            }
        },
    ) { Box(Modifier.fillMaxWidth().background(colors.surface)) { content() } }
}

/**
 * A draft row's quantity and unit (ledger 84 — replaces 83's one-field dialog): a decimal field
 * (focused when the row says no quantity) and the unit picked from the server's `list.units`,
 * never typed. "Tamam" posts ONLY what changed to `lists/items/{id}/edit/` — `qty` as typed, `unit`
 * = the value. A refusal stays IN the form as the server's sentence; a success closes and re-reads.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RowAmountSheet(item: PLItem, units: List<WorkisUnit>, vm: ListDetailViewModel, onDismiss: () -> Unit) {
    val colors = WorkisTheme.colors
    val hadQty = if (hasQty(item)) WorkisMoney.qty(item.qty) else ""
    val hadUnit = item.unit.orEmpty()
    var text by remember { mutableStateOf(hadQty) }
    var unit by remember { mutableStateOf(hadUnit) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (hadQty.isEmpty()) { delay(100); runCatching { focus.requestFocus() } } }
    val title = item.selected?.name?.takeIf { it.isNotEmpty() } ?: item.name.orEmpty()
    fun save() {
        if (busy) return
        val q = text.trim()
        val qtyOut = q.takeIf { it != hadQty }
        val unitOut = unit.takeIf { it != hadUnit }
        val id = item.id
        if (id == null || (qtyOut == null && unitOut == null)) { onDismiss(); return }
        busy = true; error = null
        vm.editAmount(id, qtyOut, unitOut) { msg -> busy = false; if (msg == null) onDismiss() else error = msg }
    }
    val fc = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue)
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = colors.surface,
        // ledger 241: the title is the short "Miktar"; the product's name is the first row, in full, never cut
        title = { Text(stringResource(R.string.qty_field), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (title.isNotEmpty()) Text(title, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
                OutlinedTextField(
                    value = text, onValueChange = { text = it; error = null },
                    placeholder = { Text(stringResource(R.string.qty_field), color = colors.faint) },
                    singleLine = true, shape = RoundedCornerShape(14.dp), colors = fc,
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 16.sp).readingStep(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                Eyebrow(stringResource(R.string.unit_field).capitals())
                UnitChips(units, unit, enabled = !busy) { unit = it; error = null }
                // what one unit holds, while the row keeps the unit it came with
                item.unitContent?.trim()?.takeIf { it.isNotEmpty() && unit == hadUnit }?.let {
                    Text(WorkisUnit.text(hadUnit, it, units), fontSize = 12.sp, color = colors.muted)
                }
                error?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
            }
        },
        confirmButton = {
            if (busy) CircularProgressIndicator(Modifier.padding(horizontal = 12.dp).size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
            else TextButton(onClick = { save() }) { Text(stringResource(R.string.done), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel), color = colors.muted) } },
    )
}

/**
 * The server's unit list as chips (ledger 84): one tap picks, the picked one carries a tick and
 * the ink border (never colour alone). A unit written before the list existed — not on it — stays
 * visible as its own chip until another is picked. Used by the row form; the list is never embedded.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UnitChips(units: List<WorkisUnit>, selected: String, enabled: Boolean = true, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    val all = buildList {
        if (selected.isNotEmpty() && units.none { it.value == selected }) add(WorkisUnit(selected, selected))
        addAll(units.filter { !it.value.isNullOrEmpty() })
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        all.forEach { u ->
            val v = u.value.orEmpty()
            val on = v == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .border(1.dp, if (on) colors.ink else colors.border, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .selectable(selected = on, enabled = enabled, role = Role.RadioButton) { if (!on) onPick(v) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                if (on) {
                    Icon(WorkisIcons.Check, contentDescription = null, tint = colors.ink, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                }
                Text(u.label?.takeIf { it.isNotEmpty() } ?: v, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = if (on) colors.ink else colors.muted)
            }
        }
    }
}

/**
 * A compact unit menu (ledger 84) — the add sheet's picker beside the quantity: the label of the
 * picked unit, or "birim?" in the accent while none is; the menu lists `list.units`.
 */
@Composable
private fun UnitMenu(units: List<WorkisUnit>, selected: String, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).border(1.dp, colors.border, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.DropdownList) { open = true }.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val word = if (selected.isEmpty()) stringResource(R.string.unit_ask) else WorkisUnit.text(selected, null, units)
            Text(word, fontSize = 15.sp, color = if (selected.isEmpty()) colors.accentText else colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("⌄", color = colors.faint)
        }
        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
            if (selected.isNotEmpty()) androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.unit_ask), color = colors.muted) },
                onClick = { open = false; onPick("") },
            )
            units.filter { !it.value.isNullOrEmpty() }.forEach { u ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(u.label?.takeIf { it.isNotEmpty() } ?: u.value.orEmpty(), color = colors.ink, fontWeight = if (u.value == selected) FontWeight.SemiBold else FontWeight.Normal) },
                    onClick = { open = false; onPick(u.value.orEmpty()) },
                )
            }
        }
    }
}

/**
 * A DRAFT row's words, from the server's flags only (Django note 2026-10-03): `complete` →
 * tick + price (or "fiyat teklifle gelir"; neither for a buyer seat — `prices` false);
 * selected but not complete → "varyant seçin"; candidates, none selected → "ürünü seçin";
 * no candidates → "Workis tedarikçi bulur". Icon + words — never the colour alone.
 */
@Composable
private fun DraftRowState(item: PLItem, prices: Boolean) {
    val colors = WorkisTheme.colors
    if (item.candidates.isNullOrEmpty()) {
        SourcedLine()
        return
    }
    val sel = item.selected
    val complete = item.complete == true
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        when {
            complete -> {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                val price = sel?.price
                // a buyer seat: the first number is a quote — no price, no placeholder
                if (!prices) Unit
                else if (price != null) Text(WorkisMoney.text(price, sel?.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.ink)
                else Text(stringResource(R.string.row_price_in_quote), fontSize = 12.sp, color = colors.muted)
            }
            item.boundCpid != null -> {
                Icon(WorkisIcons.Ruler, contentDescription = null, tint = Beige, modifier = Modifier.size(14.dp))
                Text(stringResource(R.string.row_choose_variant), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Beige)
            }
            else -> {
                Icon(WorkisIcons.HandTap, contentDescription = null, tint = Beige, modifier = Modifier.size(14.dp))
                Text(stringResource(R.string.row_choose_product), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Beige)
            }
        }
        Spacer(Modifier.weight(1f))
        if (complete) sel?.sku?.takeIf { it.isNotEmpty() }?.let {
            Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        }
        ComplianceChip(sel?.compliance)
    }
    sel?.let { SellerLabel(it) }
}

/**
 * No seller carries it: sourcing is the platform's backstage work — never "no match" (Django
 * note 2026-10-03 §N). The seller cell says "/ Workis", muted, as the web grid does since
 * 2026-10-19 (the API's row has no seller; the empty candidate list decides).
 */
@Composable
private fun SourcedLine() {
    val colors = WorkisTheme.colors
    val hint = stringResource(R.string.sourced_seller_hint)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(WorkisIcons.TextLeft, contentDescription = null, tint = colors.faint, modifier = Modifier.size(13.dp))
        Text(stringResource(R.string.row_free_text), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint)
        Spacer(Modifier.weight(1f))
        Text(stringResource(R.string.sourced_seller), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint, modifier = Modifier.semantics { contentDescription = hint })
    }
}

/** The seller as the server labels it — a virtual seller already carries "/ NAME" (2026-10-19);
 *  `sellerHover` is the spoken hint. */
@Composable
private fun SellerLabel(c: PLCandidate, fontSize: Int = 10) {
    val hover = c.sellerHover?.takeIf { it.isNotBlank() }
    val seller = c.seller.orEmpty()
    Text(
        seller, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = fontSize.sp, color = WorkisTheme.colors.faint,
        modifier = if (hover != null) Modifier.semantics { contentDescription = "$seller, $hover" } else Modifier,
    )
}

/** "İstenen: <generic name> · <demands>" — the buyer's own words, faint, under the product. */
@Composable
private fun AskedLine(generic: String?, requirements: List<String>?) {
    val asked = (listOf(generic) + requirements.orEmpty()).filterNotNull().filter { it.isNotEmpty() }
    if (asked.isEmpty()) return
    Text(
        stringResource(R.string.asked_label) + ": " + asked.joinToString(" · "),
        fontSize = 12.sp, lineHeight = 16.sp, color = WorkisTheme.colors.muted, maxLines = 3, overflow = TextOverflow.Ellipsis,
    )
}

/**
 * A candidate's price — or, while the asked size has not resolved to ONE variant, the
 * reason there is none. An unresolved family must never show a price: the first
 * variant's price stood in for the asked one (3/4" shown for 1", 2026-09-18).
 */
@Composable
private fun VariantPrice(c: PLCandidate, prices: Boolean) {
    val colors = WorkisTheme.colors
    when {
        prices && c.price != null -> Text(WorkisMoney.text(c.price, c.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.ink)
        c.variant == "none" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(WorkisIcons.QuestionCircle, contentDescription = null, tint = Beige, modifier = Modifier.size(12.dp))
            Text(stringResource(R.string.variant_none), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Beige, maxLines = 1, softWrap = false)
        }
        c.variant == "ambiguous" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(WorkisIcons.Warning, contentDescription = null, tint = Beige, modifier = Modifier.size(12.dp))
            Text(
                stringResource(R.string.variant_ambiguous) + " · ${c.nVariants ?: c.variants?.size ?: 0} " + stringResource(R.string.variants_word),
                fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Beige, maxLines = 1, softWrap = false,
            )
        }
        // prices come with the quotes — say nothing rather than a dash that reads as zero
        else -> Unit
    }
}

@Composable
private fun SuggestionCard(s: PLSuggestion, draft: Boolean, prices: Boolean, onAdd: () -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        Modifier.width(210.dp).background(colors.ink.copy(alpha = 0.05f), RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(s.name.orEmpty(), fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink, maxLines = 2)
        Text(s.lbl?.short ?: s.seller.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint)
        if (prices) Text(WorkisMoney.text(s.price, s.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
        s.because?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 11.sp, color = colors.faint, maxLines = 2) }
        if (draft) Text(stringResource(R.string.add_to_list), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.accentText, modifier = Modifier.clickable(onClick = onAdd).padding(top = 2.dp))
    }
}

@Composable
private fun NoteLetterSection(d: PurchaseListDetail, vm: ListDetailViewModel, onTyping: (Boolean) -> Unit) {
    val colors = WorkisTheme.colors
    var noteText by rememberSaveable(d.list?.id) { mutableStateOf(d.rfqNote.orEmpty()) }
    var letter by rememberSaveable(d.list?.id) { mutableStateOf(htmlToPlain(d.rfqLetter.orEmpty())) }
    var dirty by remember { mutableStateOf(false) }
    // a field in focus = the reader is writing: changes/ holds its re-read (the pill waits)
    var noteFocused by remember { mutableStateOf(false) }
    var letterFocused by remember { mutableStateOf(false) }
    LaunchedEffect(noteFocused, letterFocused) { onTyping(noteFocused || letterFocused) }
    DisposableEffect(Unit) { onDispose { onTyping(false) } }
    val fieldColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue)
    fun commit(onFocus: (Boolean) -> Unit) = Modifier.onFocusChanged {
        onFocus(it.isFocused)
        if (!it.isFocused && dirty) { dirty = false; vm.saveNote(noteText, letter) }
    }
    // ledger 125: the same 22 dp above this heading — the quote currency's explanation sat on it
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow(stringResource(R.string.note_title).capitals())
            if (vm.noteTick) { Spacer(Modifier.width(6.dp)); Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp)) }
        }
        OutlinedTextField(value = noteText, onValueChange = { noteText = it; dirty = true }, placeholder = { Text(stringResource(R.string.note_placeholder), color = colors.faint, fontSize = 14.sp) }, minLines = 2, maxLines = 6, shape = RoundedCornerShape(14.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth().then(commit { noteFocused = it }))
        OutlinedTextField(value = letter, onValueChange = { letter = it; dirty = true }, placeholder = { Text(stringResource(R.string.letter_title), color = colors.faint, fontSize = 14.sp) }, minLines = 3, maxLines = 12, shape = RoundedCornerShape(14.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth().then(commit { letterFocused = it }))
        Text(stringResource(R.string.letter_default_hint), fontSize = 12.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

// ---------- Talep ----------

/** The Talep stage: who was sent what and who answered; the request's own doors (chase, withdraw). */
@Composable
private fun RequestPage(d: PurchaseListDetail, vm: ListDetailViewModel, withdrawable: Boolean) {
    val colors = WorkisTheme.colors
    val groups = sendGroups(d)
    val invited = groups.count { it.key != "~uncovered" }
    // once a quote is in, the comparison is the subject (ledger 94): this block folds to who is
    // still awaited, and its button opens ONLY the sellers that have not quoted. The summary
    // still counts everyone.
    val folded = d.sendStatusMode == true && nQuotes(d) > 0
    val pending = d.pendingSellers.orEmpty()
    var showSilent by rememberSaveable { mutableStateOf(false) }
    // where the request stands (ledger 128): the Talep step read in detail, under the strip
    d.process?.let { ProcessSections(it, d.list?.units) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow(stringResource(R.string.send_preview_title).capitals())
        SurfaceCard {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$invited", fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = colors.ink)
                Text(stringResource(R.string.invited_word), fontSize = 13.sp, color = colors.muted)
                Text("·", color = colors.faint)
                Text("${d.proposal?.nQuotes ?: 0}", fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = colors.ink)
                Text(stringResource(R.string.quotes_in_word), fontSize = 13.sp, color = colors.muted)
            }
            if (folded && pending.isNotEmpty()) {
                Text(stringResource(R.string.quote_awaited_from) + ": " + pending.mapNotNull { it.lbl?.short }.joinToString(", "), fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink)
                // not a filled button — the stage's one fill is the award: accent text on the
                // accent-soft ground, a 1.5 dp frame
                Row(
                    Modifier.clip(CircleShape).background(colors.accentSoft).border(1.5.dp, colors.accentText, CircleShape)
                        .clickable(role = Role.Button) { showSilent = !showSilent }.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (showSilent) "⌃" else "⌄", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.accentText)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (showSilent) stringResource(R.string.hide_action) else stringResource(R.string.sellers_not_quoted) + " (${pending.size})",
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.accentText, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!d.pendingSellers.isNullOrEmpty() && d.isQuoting) {
                Text("🔔 " + stringResource(R.string.chase_silent), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText, modifier = Modifier.clickable(enabled = !vm.busy) { vm.chase() })
            }
        }
        Text(stringResource(R.string.send_preview_sub), fontSize = 12.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
    }
    val open = if (!folded) groups else groups.filter { g ->
        g.key == "~uncovered" || (showSilent && pending.isNotEmpty() && g.rows.firstOrNull()?.status != "quoted")
    }
    open.forEach { g -> SendGroupCard(g, d) }
    // the e-mail lane is backstage: a buyer seat (no catalogue prices) never sees it
    val vi = if (d.showsPrices) d.virtualInvites.orEmpty() else emptyList()
    if (vi.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow(stringResource(R.string.virtual_title).capitals())
        SurfaceCard {
            vi.forEach { v ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // the raw company name: the virtual mark is the slash (2026-10-19)
                    val vName = "/ " + v.name.orEmpty()
                    val vHint = stringResource(R.string.virtual_seller_hint)
                    Text(vName, fontSize = 13.sp, color = colors.ink, modifier = Modifier.weight(1f).semantics { contentDescription = "$vName, $vHint" })
                    Text(inviteStatusText(v.status), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint)
                    v.total?.let { Spacer(Modifier.width(8.dp)); Text(WorkisMoney.text(it, null), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.ink) }
                }
            }
        }
        Text(stringResource(R.string.virtual_sub), fontSize = 12.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
    }
    // a request out for quotes may be taken back (2026-10-04) — two presses, no system
    // dialog; the lists row's flag until this screen's own read answers
    if (withdrawable) WithdrawButton(busy = vm.withdrawing, onConfirm = vm::withdraw)
}

// ---------- Sipariş ----------

/** The Sipariş stage: the orders, the buyer's recorded decision, the one door on from here. */
@Composable
private fun OrderPage(d: PurchaseListDetail, vm: ListDetailViewModel, onRequote: () -> Unit) {
    val colors = WorkisTheme.colors
    val orders = d.orders.orEmpty()
    if (orders.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow(stringResource(R.string.orders_title).capitals())
        SurfaceCard {
            orders.forEach { o ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row { Text(o.poNumber ?: o.id.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink, modifier = Modifier.weight(1f)); Text(WorkisMoney.text(o.total, o.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink) }
                    Text(listOfNotNull(o.lbl?.short, o.escrow, o.shipment?.let { "🚚 ${it.number.orEmpty()} ${it.status.orEmpty()}" }).joinToString(" · "), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint)
                }
            }
        }
    }
    // the buyer's own reason — the SAME field as on the decision page, editable after the award
    // too and saved the same way (ledger 100); never a seller's to read
    if (d.list?.status == "ordered" || d.list?.status == "closed") {
        DecisionField(vm, stringResource(R.string.decision_stays_hint))
    }
    // the one door on: the items the award left out become their own request (bordered — the
    // page's fill stays with the award)
    if (d.list?.canRequoteSkipped == true) {
        OutlinedButton(
            onClick = onRequote, enabled = !vm.busy,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth().height(44.dp),
        ) {
            if (vm.busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.faint)
            else {
                Icon(WorkisIcons.Retry, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.requote_skipped), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SendGroupCard(g: SendGroup, d: PurchaseListDetail) {
    val colors = WorkisTheme.colors
    val uncovered = g.key == "~uncovered"
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val head = if (uncovered) (d.sourcingTitle?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.uncovered_group)) + " · ${g.rows.size}" else buildString {
            // `channel` is not printed (ledger 94): the buyer is shown no difference
            append(g.rows.firstOrNull()?.seller.orEmpty())
            if (d.sendStatusMode == true) {
                append(" · " + inviteStatusText(g.rows.firstOrNull()?.status))
                if (g.rows.firstOrNull()?.chased == true) append(" · " + stringResource(R.string.chased_tag))
            }
        }
        Eyebrow(head.capitals())
        SurfaceCard {
            g.rows.forEach { r -> SendRowLine(r, uncovered, d.list?.units) }
        }
        if (uncovered) Text(d.sourcingWords?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.uncovered_sub), fontSize = 12.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

/**
 * The PRODUCT leads (the variant this seller is asked for), the buyer's generic name
 * follows as "İstenen: …" — the same grammar as the list row and the seller's card.
 */
/** `sendPreview[].unit` is the STORED value: printed as the label of `list.units`, like the row (ledger 85). */
@Composable
private fun SendRowLine(r: PLSendRow, uncovered: Boolean, units: List<WorkisUnit>? = null) {
    val colors = WorkisTheme.colors
    val product = if (!uncovered) r.alts?.takeIf { it.isNotEmpty() } else null
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Text(product ?: r.item.orEmpty(), fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp, color = colors.ink, maxLines = 3, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            Text((WorkisMoney.qty(r.qty) + " " + WorkisUnit.text(r.unit, null, units)).trim(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.ink)
        }
        if (product != null) AskedLine(r.item, null)
    }
}

// ---------- Teklifler: the decision ----------

/** The item's chosen option: the buyer's pick, "-" = left out, absent = Jowi's (`recommended`). */
internal fun chosenOption(it: PLProposalItem, picks: Map<String, String>): PLProposalOption? {
    val opts = it.options.orEmpty()
    val p = picks[it.id.orEmpty()] ?: return opts.firstOrNull { o -> o.recommended == true } ?: opts.firstOrNull()
    if (p == "-") return null
    return opts.firstOrNull { o -> o.key == p }
}

/** The seller as the proposal names it — a partner id or `vp:<id>` (the `sellerNotes` key too). */
internal fun sellerKey(o: PLProposalOption): String = o.seller_?.takeIf { it.isNotEmpty() } ?: o.seller.orEmpty()

/** Sums per currency in the order met — one figure when the picks share a currency. */
private fun moneyLine(options: List<PLProposalOption>): String {
    val by = LinkedHashMap<String?, Double>()
    options.forEach { o -> by[o.currency] = (by[o.currency] ?: 0.0) + (o.amount ?: 0.0) }
    if (by.isEmpty()) return WorkisMoney.text(0.0, null)
    return by.entries.joinToString(" · ") { WorkisMoney.text(it.value, it.key) }
}

/** Every seller that quoted: its sum over the items it priced and how many it covers. */
internal data class Verdict(val sellerId: String, val seller: String, val sum: Double, val covered: Int, val currency: String?)

internal fun verdicts(items: List<PLProposalItem>): List<Verdict> {
    val acc = LinkedHashMap<String, Verdict>()
    items.forEach { it ->
        it.options.orEmpty().forEach { o ->
            val id = sellerKey(o)
            val v = acc[id] ?: Verdict(id, o.seller ?: id, 0.0, 0, o.currency)
            acc[id] = v.copy(sum = v.sum + (o.amount ?: 0.0), covered = v.covered + 1)
        }
    }
    return acc.values.toList()
}

/** `{itemId: {seller_id, sku}}` for every chosen item, `{skip: true}` for the ones left out. */
private fun selectionsBody(items: List<PLProposalItem>, picks: Map<String, String>): JsonObject = buildJsonObject {
    items.forEach { it ->
        val id = it.id ?: return@forEach
        val o = chosenOption(it, picks)
        if (o != null) put(id, buildJsonObject { put("seller_id", o.seller_.orEmpty()); put("sku", o.sku.orEmpty()) })
        else put(id, buildJsonObject { put("skip", true) })
    }
}

/**
 * The quote's facts on the order letter as one flowing line: lead time · the terms. The payment
 * line is the SERVER's term ("Güvenceli ödeme — …", ledger 94); the app's own `vadeDays` word
 * stands only on a sheet that carries no payment term (an older server).
 */
@Composable
private fun sheetFacts(sheet: PLQuoteSheet?): List<String> {
    if (sheet == null) return emptyList()
    val days = stringResource(R.string.vade_days_word)
    val lead = stringResource(R.string.lead_time_label)
    val advance = payWords(R.string.vade_advance, R.string.vade_on_delivery)
    val out = mutableListOf<String>()
    sheet.leadTime?.let { out += "$it $days $lead" }
    val terms = sheet.terms.orEmpty()
    if (terms.none { it.key == "payment" && !it.text.isNullOrEmpty() }) sheet.vade?.let { out += if (it == 0) advance else "$it $days" }
    terms.forEach { t -> t.text?.takeIf { it.isNotEmpty() }?.let { out += (t.label ?: t.key.orEmpty()) + ": " + it } }
    return out
}

// ---------- the order letters, before the award ----------

/** One winning seller's letter: its lines in item order. */
private data class Letter(val sellerId: String, val seller: String, val lines: List<Pair<PLProposalItem, PLProposalOption>>)

private fun letters(items: List<PLProposalItem>, picks: Map<String, String>): List<Letter> {
    val out = LinkedHashMap<String, Letter>()
    items.forEach { it ->
        val o = chosenOption(it, picks) ?: return@forEach
        val id = sellerKey(o)
        val l = out[id] ?: Letter(id, o.seller ?: id, emptyList())
        out[id] = l.copy(lines = l.lines + (it to o))
    }
    return out.values.toList()
}

/**
 * `WorkisOrderLettersSheet`: one paper per winning seller as the PDF will print it (white in
 * both schemes), and under each a note to THAT seller; "Siparişleri ver" places them all at
 * once (one award per request). The decision note never appears here — a seller never reads it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderLettersSheet(d: PurchaseListDetail, vm: ListDetailViewModel, onDismiss: () -> Unit) {
    val colors = WorkisTheme.colors
    val items = d.proposal?.items.orEmpty()
    val all = letters(items, vm.picks)
    val lang by Graph.language.collectAsState()
    val locale = Locale.forLanguageTag(lang)
    val fieldColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue)
    // choosing a quote is the buyer's signature (ledger 204) — asked once, before the post
    var asking by remember { mutableStateOf(false) }
    if (asking) {
        ConfirmDialog(
            stringResource(if (all.size > 1) R.string.place_orders else R.string.place_order),
            // ledger 300: the sentence promises a signature only where every chosen quote says the choice signs
            stringResource(if (ai.workis.jowi.data.awardSigns(d.proposal?.quotes, all.map { it.sellerId }) == false) R.string.award_confirm_plain else R.string.award_confirm),
            destructive = false, onDismiss = { asking = false },
        ) { vm.placeOrders(selectionsBody(items, vm.picks), onPlaced = onDismiss) }
    }
    ModalBottomSheet(onDismissRequest = { if (!vm.placing) onDismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = if (colors.isDark) colors.surface else colors.canvas) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            // the toolbar: ✕ · the one kiremit action; the title under it, large (ledger 219)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss, enabled = !vm.placing) { Icon(WorkisIcons.Cross, contentDescription = stringResource(R.string.cancel), tint = colors.muted, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { asking = true },
                    enabled = !vm.placing && all.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
                    modifier = Modifier.height(38.dp),
                ) {
                    if (vm.placing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = OnKiremitFill)
                    else Text(stringResource(if (all.size > 1) R.string.place_orders else R.string.place_order), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
            Text(
                if (all.size > 1) stringResource(R.string.order_letters) + " · ${all.size}" else stringResource(R.string.order_letter_title),
                fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = colors.ink, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
            )
            NoteBand(vm.placeError)
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                all.forEachIndexed { i, l ->
                    LetterPaper(l, i + 1, all.size, d.proposal?.quotes?.firstOrNull { it.seller == l.sellerId }, locale)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                        Text((stringResource(R.string.seller_note_label) + " · " + l.seller).uppercase(locale), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        OutlinedTextField(
                            value = vm.sellerNotes[l.sellerId].orEmpty(),
                            onValueChange = { t -> vm.sellerNotes = vm.sellerNotes + (l.sellerId to t.take(1000)) },
                            placeholder = { Text(stringResource(R.string.seller_note_placeholder), color = colors.faint, fontSize = 14.sp) },
                            minLines = 2, maxLines = 6, shape = RoundedCornerShape(14.dp), colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(stringResource(R.string.seller_note_hint), fontSize = 11.sp, lineHeight = 15.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }
                Text(stringResource(R.string.decision_stays_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

/** The letter as the PDF will print it: the title, the lines, the total, the quote's facts — read-only paper. */
@Composable
private fun LetterPaper(l: Letter, index: Int, of: Int, sheet: PLQuoteSheet?, locale: Locale) {
    val muted = PaperInk.copy(alpha = 0.65f)
    val title = buildString {
        append(stringResource(R.string.order_letter_title).uppercase(locale))
        if (of > 1) append(" $index/$of")
        append(" · ").append(l.seller)
        sheet?.number?.takeIf { it.isNotEmpty() }?.let { append(" · ").append(it) }
    }
    val facts = sheetFacts(sheet)
    Column(
        Modifier.fillMaxWidth().background(PaperWhite, RoundedCornerShape(10.dp)).border(1.dp, PaperInk.copy(alpha = 0.08f), RoundedCornerShape(10.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 1.sp, color = Kiremit800, maxLines = 2)
        // a letter in two currencies (ledger 269): each line's amount says its own
        val mixed = l.lines.map { it.second.currency.orEmpty() }.distinct().size > 1
        l.lines.forEach { (item, o) ->
            Row(verticalAlignment = Alignment.Top) {
                Text(o.name?.takeIf { it.isNotEmpty() } ?: item.name.orEmpty(), fontSize = 13.sp, lineHeight = 18.sp, color = PaperInk, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(WorkisMoney.text(o.amount, o.currency.takeIf { mixed }), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = PaperInk, softWrap = false)
                    Text(WorkisMoney.qty(item.qty) + " × " + WorkisMoney.text(o.unit, null), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = muted, softWrap = false)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(PaperInk.copy(alpha = 0.08f)))
        // the same three lines as the decision page's total box (ledger 268): the net, the VAT per rate — each
        // picked line's own `vat` / rate as the server sent them — and the order total; no rate = the one "Toplam"
        val sums = optionSums(l.lines.map { it.second })
        if (sums.none { it.vats.isNotEmpty() }) {
            PaperSum(stringResource(R.string.total_label), moneyLine(l.lines.map { it.second }), strong = true, muted = muted)
        } else sums.forEach { s ->
            if (s.vats.isEmpty()) PaperSum(stringResource(R.string.total_label), WorkisMoney.text(s.net, s.currency), strong = true, muted = muted)
            else {
                PaperSum(stringResource(R.string.goods_total_ex_vat), WorkisMoney.text(s.net, s.currency), strong = false, muted = muted)
                s.vats.forEach { (rate, amount) -> PaperSum(vatLine(rate), WorkisMoney.text(amount, s.currency), strong = false, muted = muted) }
                PaperSum(stringResource(R.string.order_total_inc_vat), WorkisMoney.text(s.gross, s.currency), strong = true, muted = muted)
            }
        }
        if (facts.isNotEmpty()) Text(facts.joinToString(" · "), fontSize = 11.sp, lineHeight = 15.sp, color = muted)
    }
}

/** One sum line of the order letter's paper (always the paper's own inks, light in both themes). */
@Composable
private fun PaperSum(label: String, value: String, strong: Boolean, muted: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal, color = if (strong) PaperInk else muted, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(6.dp))
        Text(value, fontFamily = WorkisMono, fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Medium, fontSize = if (strong) 14.sp else 12.sp, color = if (strong) PaperInk else muted, softWrap = false, maxLines = 1)
    }
}

// ---------- sheets ----------

/**
 * Candidates with a tick on the bound one, the judge's rows under each; tap binds; search
 * other products. On a draft the selected candidate carries the variant door when the server
 * offers a choice (`canChooseVariant`); the variant list replaces the sheet's content (the
 * iOS sheet pushes it) and "Geri" returns to the candidates. `prices` = the list's flag —
 * false (a buyer seat): no catalogue price anywhere here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CandidateSheet(item: PLItem, draft: Boolean, vm: ListDetailViewModel, openVariantsFor: String? = null, prices: Boolean = true, onDismiss: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PLSearchResult>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    // the row as the server last answered — re-read after a family bind
    var row by remember { mutableStateOf(item) }
    // the candidate whose variants are shown: (cpid, family name)
    var variantsOf by remember {
        mutableStateOf(openVariantsFor?.let { cp -> cp to (item.candidates?.firstOrNull { it.cpid == cp }?.name ?: item.name.orEmpty()) })
    }
    val itemId = item.id ?: return
    fun close() { vm.load(); onDismiss() }
    /** After a bind: when the selected family still needs its variant (fresh row:
     *  `canChooseVariant`, not `resolved`) the variant list opens at once; else the sheet closes. */
    suspend fun afterBind(cpid: String?) {
        if (!draft || cpid.isNullOrEmpty()) { busy = false; close(); return }
        val fresh = vm.reload()?.items?.firstOrNull { it.id == itemId }
        val c = fresh?.candidates?.firstOrNull { it.cpid == cpid }
        busy = false
        if (fresh == null || c == null || c.canChooseVariant != true || c.resolved == true) { onDismiss(); return }
        row = fresh; results = emptyList(); variantsOf = cpid to c.name.orEmpty()
    }
    fun bind(cpid: String?) {
        if (busy) return
        busy = true; error = null
        scope.launch {
            val (ok, msg) = vm.bindItem(itemId, cpid)
            if (ok) afterBind(cpid) else { busy = false; error = msg }
        }
    }
    /** A search line joins the row: `{cpid, sellerId, q}` + `sku` only when the line is ONE
     *  variant of a multi-variant family (Django note 2026-10-03). */
    fun pick(r: PLSearchResult) {
        val cpid = r.cpid ?: return
        if (busy) return
        busy = true; error = null
        val sku = if (r.resolved == true && (r.nVariants ?: 0) > 1) r.sku else null
        scope.launch {
            val (ok, msg) = vm.bindItem(itemId, cpid, sku = sku, sellerId = r.sellerId, q = query.trim())
            if (ok) afterBind(cpid) else { busy = false; error = msg }
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val target = variantsOf
            if (target != null) {
                VariantPicker(itemId, target.first, target.second, vm, prices, onBack = { variantsOf = null }) { close() }
                Spacer(Modifier.height(30.dp))
                return@Column
            }
            Text(row.name.orEmpty(), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
            row.requirements.orEmpty().forEach { Text("• $it", fontSize = 12.sp, color = colors.muted) }
            error?.let { Text(it, color = colors.danger, fontSize = 13.sp) }
            Eyebrow(stringResource(R.string.candidates_title).capitals())
            // ledger 306: one line per PRODUCT — the server sends the same product once per seller (the same `cpid`);
            // who is asked stands on the row (ledger 305)
            val seenCp = HashSet<String>()
            val cands = row.candidates.orEmpty().filter { c -> c.cpid.isNullOrEmpty() || seenCp.add(c.cpid) }
            if (cands.isEmpty()) Text(stringResource(R.string.row_free_text), fontSize = 13.sp, color = colors.faint)
            cands.forEach { c ->
                CandidateRow(c, bound = c.isBound == true || c.cpid == row.boundCpid, prices = prices) { c.cpid?.let { bind(it) } }
                // the selected candidate's variant door — the server says whether there is a
                // choice; draft lists only (a sku after the send is refused)
                val cp = c.cpid
                if (draft && cp != null && c.canChooseVariant == true && cp == row.selected?.cpid) {
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = !busy) { variantsOf = cp to c.name.orEmpty() }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(WorkisIcons.Ruler, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(16.dp))
                        Text(stringResource(if (c.resolved == true) R.string.variant_change else R.string.variant_choose), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint)
                    }
                }
            }
            if (row.boundCpid != null) Text(stringResource(R.string.unbind_action), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.accentText, modifier = Modifier.clickable { bind(null) })
            Text(stringResource(R.string.candidates_sub), fontSize = 12.sp, color = colors.faint)
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text(stringResource(R.string.search_products), color = colors.faint, fontSize = 14.sp) },
                shape = RoundedCornerShape(30.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { val q = query.trim(); if (q.length >= 2) scope.launch { results = vm.search(itemId, q) } }),
                modifier = Modifier.fillMaxWidth(),
            )
            results.forEach { r -> SearchLine(r, prices) { pick(r) } }
            if (busy) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.faint) }
            Spacer(Modifier.height(30.dp))
        }
    }
}

/**
 * A search line inside a row: ONE price only when one variant stands for it (`resolved`);
 * else "n varyant · from–to currency" — the first variant's price is somebody else's price.
 * A buyer seat (`prices` false) reads neither the price nor the range, only the count.
 */
@Composable
private fun SearchLine(r: PLSearchResult, prices: Boolean, onPick: () -> Unit) {
    val colors = WorkisTheme.colors
    val variantsWord = stringResource(R.string.variants_word)
    Row(Modifier.fillMaxWidth().clickable(onClick = onPick).padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
    // the picture only enlarges (ledger 153); the line is still picked by its row
    r.img?.takeIf { it.isNotEmpty() }?.let {
        ZoomThumb(it, r.name ?: r.sku.orEmpty(), Modifier.size(44.dp))
        Spacer(Modifier.width(10.dp))
    }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(r.name ?: r.sku.orEmpty(), fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink)
        if (r.resolved == true) r.variantName?.takeIf { it.isNotEmpty() && it != r.name }?.let { Text(it, fontSize = 12.sp, color = colors.muted) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.seller.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint, modifier = Modifier.weight(1f))
            if (r.resolved == true) {
                r.price?.takeIf { prices }?.let { Text(WorkisMoney.text(it, r.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.ink) }
            } else {
                val range = buildString {
                    append("${r.nVariants ?: 0} ").append(variantsWord)
                    r.priceFrom?.takeIf { prices }?.let { from ->
                        val to = r.priceTo
                        if (to != null && to != from) append(" · ").append(WorkisMoney.text(from, null)).append("–").append(WorkisMoney.text(to, r.currency))
                        else append(" · ").append(WorkisMoney.text(from, r.currency))
                    }
                }
                Text(range, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
            }
        }
    }
    }
}

/**
 * One candidate's variants (`GET lists/items/{id}/variants/?cpid=`); the standing one
 * (`chosen`) wears a solid kiremit border — selection, never a tinted fill. A tap posts
 * `bind {cpid, sku}` and the list re-reads. `prices` = the list's flag; the door answers its
 * own (`prices`), which wins — false: no price and no "fiyat teklifle gelir".
 */
@Composable
private fun VariantPicker(itemId: String, cpid: String, title: String, vm: ListDetailViewModel, prices: Boolean, onBack: () -> Unit, onChosen: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<PLVariant>?>(null) }
    var chosen by remember { mutableStateOf("") }
    var serverPrices by remember { mutableStateOf<Boolean?>(null) }
    var beyond by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var busySku by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(itemId, cpid) {
        val (list, err) = vm.variants(itemId, cpid)
        if (list != null) { rows = list.variants.orEmpty(); chosen = list.chosen.orEmpty(); serverPrices = list.prices; beyond = list.variantsBeyond } else error = err
    }
    Row(Modifier.clickable(onClick = onBack).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.back), fontSize = 14.sp, color = colors.accentText)
    }
    Text(stringResource(R.string.variant_choose), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = colors.ink)
    if (title.isNotEmpty()) Eyebrow(title.capitals())
    error?.let { Text(it, color = colors.danger, fontSize = 13.sp) }
    val list = rows
    when {
        list == null && error == null -> Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) { WorkisMark(size = 22, breathing = true) }
        list != null && list.isEmpty() -> Text(stringResource(R.string.variants_empty), fontSize = 13.sp, color = colors.faint)
        list != null -> list.forEach { v ->
            val isChosen = chosen.isNotEmpty() && v.sku == chosen
            Row(
                Modifier.fillMaxWidth()
                    .border(2.dp, if (isChosen) Kiremit500 else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable(enabled = busySku == null && !v.sku.isNullOrEmpty()) {
                        val sku = v.sku ?: return@clickable
                        busySku = sku; error = null
                        scope.launch {
                            val (ok, msg) = vm.bindItem(itemId, cpid, sku = sku)
                            busySku = null
                            if (ok) { chosen = sku; onChosen() } else error = msg
                        }
                    }
                    .semantics { selected = isChosen }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(v.name ?: v.sku.orEmpty(), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                    v.sku?.takeIf { it.isNotEmpty() }?.let { Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint) }
                }
                Spacer(Modifier.width(6.dp))
                when {
                    busySku != null && busySku == v.sku -> CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.faint)
                    !(serverPrices ?: prices) -> Unit
                    v.price != null -> Text(WorkisMoney.text(v.price, v.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
                    else -> Text(stringResource(R.string.row_price_in_quote), fontSize = 12.sp, color = colors.muted)
                }
            }
        }
    }
    // a long series (ledger 182): the panel holds the first ones only — say so
    beyond?.takeIf { list != null }?.let { (shown, all) ->
        Text("${WorkisMoney.count(shown)} / ${WorkisMoney.count(all)} " + stringResource(R.string.variants_word), fontSize = 11.sp, color = colors.faint)
    }
}

@Composable
private fun CandidateRow(c: PLCandidate, bound: Boolean, prices: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
    // the picture only enlarges (ledger 153); the row still binds
    c.img?.takeIf { it.isNotEmpty() }?.let {
        ZoomThumb(it, c.displayName, Modifier.size(44.dp))
        Spacer(Modifier.width(10.dp))
    }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(c.displayName, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink, modifier = Modifier.weight(1f))
            if (bound) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
        }
        // ledger 290: seller · code · chip and the PRICE on one line; a warning ("Ölçü belirtin · n varyant",
        // "Varyant yok") is a sentence and stands on its own line under it, whole
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SellerLabel(c)
            c.sku?.takeIf { it.isNotEmpty() }?.let { Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint) }
            ComplianceChip(c.compliance)
            if (prices && c.price != null) VariantPrice(c, prices)
        }
        if (!(prices && c.price != null)) VariantPrice(c, prices)
        // several variants fit the asked size: name them, each with its own price
        c.variants?.takeIf { c.variant == "exact" && it.size > 1 }?.forEach { v ->
            Row(verticalAlignment = Alignment.Top) {
                Text(v.name ?: v.sku.orEmpty(), fontSize = 12.sp, color = colors.muted, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                v.price?.takeIf { prices }?.let { Spacer(Modifier.width(6.dp)); Text(WorkisMoney.text(it, v.currency), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.ink) }
            }
        }
        c.compliance?.rows.orEmpty().forEach { v ->
            Column(Modifier.padding(top = 2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(when (v.verdict) { "meets" -> "✓"; "fails" -> "✗"; else -> "?" }, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = when (v.verdict) { "meets" -> SuccessGreen; "fails" -> colors.danger; else -> colors.faint })
                    Text(v.req.orEmpty(), fontSize = 12.sp, color = colors.muted)
                }
                v.evidence?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 11.sp, color = colors.faint, modifier = Modifier.padding(start = 16.dp)) }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddItemSheet(vm: ListDetailViewModel, prices: Boolean, units: List<WorkisUnit>, onPick: (PLSearchResult, String, String) -> Unit, onDismiss: () -> Unit) {
    val colors = WorkisTheme.colors
    var name by remember { mutableStateOf("") }
    // the catalogue line chosen (ledger 83): it names the row, the quantity field takes the
    // focus, and the request goes on "Ekle" — with a number or without (never required here)
    var picked by remember { mutableStateOf<PLSearchResult?>(null) }
    val nameFocus = remember { FocusRequester() }
    val qtyFocus = remember { FocusRequester() }
    // `GET lists/search/?q=` as the name is typed (2026-10-05): 300 ms, two characters at least
    var results by remember { mutableStateOf<List<PLSearchResult>>(emptyList()) }
    val typed = name.trim()
    LaunchedEffect(typed) {
        if (typed.length < 2) { results = emptyList(); return@LaunchedEffect }
        delay(300)
        results = vm.searchNew(typed)
    }
    LaunchedEffect(picked) {
        // the field the focus goes to appears/disappears with the pick: let it compose first
        delay(50)
        runCatching { if (picked != null) qtyFocus.requestFocus() }
    }
    var qty by remember { mutableStateOf("") }
    // a typed row's unit — a value of `list.units`, "" = none picked (ledger 84; not required here,
    // the send gate asks for it)
    var unit by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun submit() {
        if (busy || vm.busy) return
        val p = picked
        // a catalogue line: the caller posts it once this sheet is gone — no unit, the server
        // fills the seller's selling unit (ledger 84)
        if (p != null) { onPick(p, typed, qty.trim()); return }
        if (name.isBlank()) return
        busy = true
        vm.addItem(name.trim(), qty.trim(), unit) { ok, msg -> busy = false; if (ok) onDismiss() else error = msg }
    }
    val fc = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.add_item), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = colors.ink)
            val p = picked
            if (p != null) {
                // the line stands in the name place; × undoes the pick
                Row(
                    Modifier.fillMaxWidth().border(1.dp, colors.border, RoundedCornerShape(14.dp)).padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) { SearchLine(p, prices) {} }
                    IconButton(onClick = { picked = null; runCatching { nameFocus.requestFocus() } }) {
                        Icon(WorkisIcons.Cross, contentDescription = stringResource(R.string.cancel), tint = colors.faint, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                OutlinedTextField(
                    value = name, onValueChange = { name = it }, placeholder = { Text(stringResource(R.string.item_name), color = colors.faint) },
                    singleLine = true, shape = RoundedCornerShape(14.dp), colors = fc,
                    // the IME's next on a typed name moves to the quantity (ledger 83)
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { runCatching { qtyFocus.requestFocus() } }),
                    modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
                )
            }
            if (results.isNotEmpty() && p == null) {
                Eyebrow(stringResource(R.string.add_item_from_catalogue).capitals())
                results.forEach { r -> SearchLine(r, prices) { if (!busy && !vm.busy) { picked = r; error = null } } }
                // the manual row stays the fallback below the catalogue lines
                Eyebrow(stringResource(R.string.add_item_manual).capitals())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = qty, onValueChange = { qty = it }, placeholder = { Text(stringResource(R.string.qty_field), color = colors.faint) }, singleLine = true, shape = RoundedCornerShape(14.dp), colors = fc, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f).focusRequester(qtyFocus))
                // a catalogue line brings its own unit; a typed row picks one from the list — never typed
                if (p == null && units.isNotEmpty()) UnitMenu(units, unit, Modifier.weight(1f)) { unit = it; error = null }
            }
            error?.let { Text(it, color = colors.danger, fontSize = 13.sp) }
            Row { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.muted) }; Spacer(Modifier.weight(1f))
                Button(onClick = { submit() }, enabled = (picked != null || name.isNotBlank()) && !busy, colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill), modifier = Modifier.height(44.dp)) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnKiremitFill) else Text(stringResource(R.string.add_item), fontWeight = FontWeight.SemiBold)
                } }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * A list for ONE firm at its last price (ledger 238): the last quote's number, terms and total as the server
 * wrote them, its sentence, then one large "Satıcıya gönder" (the sheet's fill) and a bordered "Yeni fiyat iste".
 */
@Composable
private fun SingleDoors(s: ai.workis.jowi.data.PLSingle, busy: Boolean, onSign: () -> Unit, onFresh: () -> Unit) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        s.last?.let { last ->
            LastQuoteLines(last)
            last.total?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.ink) }
        }
        Text(s.words.orEmpty(), fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink)
        Button(
            onClick = onSign, enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill, disabledContainerColor = colors.border, disabledContentColor = colors.faint),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.faint)
            else Text(stringResource(R.string.buy_again_send_seller), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        androidx.compose.material3.OutlinedButton(onClick = onFresh, enabled = !busy, modifier = Modifier.fillMaxWidth().height(44.dp)) {
            Text(stringResource(R.string.buy_again_new_price), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (busy) colors.faint else colors.ink)
        }
        Text(stringResource(R.string.buy_again_new_price_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

/** What a request stands on: "Gönderdiğiniz: … teklifi (day)" and the last quote's terms, label / text as sent. */
@Composable
internal fun LastQuoteLines(last: ai.workis.jowi.data.LastQuote) {
    val colors = WorkisTheme.colors
    Text(
        stringResource(R.string.buy_again_what_you_send, last.number.orEmpty(), last.at?.let { ai.workis.jowi.data.WorkisClock.day(it) }.orEmpty()),
        fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.muted,
    )
    last.terms.orEmpty().forEach { term ->
        Row(verticalAlignment = Alignment.Top) {
            Text(term.label.orEmpty(), fontSize = 14.sp, color = colors.muted)
            Spacer(Modifier.width(12.dp))
            Text(term.text.orEmpty(), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.ink, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
    }
}

/** "Teklif iste" — who receives what: seller sections with Skip/Send per seller, the uncovered group last. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SendPreviewSheet(d: PurchaseListDetail, vm: ListDetailViewModel, onRefused: (String?, PLItem) -> Unit, onNoQty: (String?, PLItem) -> Unit, onDismiss: () -> Unit) {
    val colors = WorkisTheme.colors
    val groups = remember(d) { sendGroups(d) }
    var excluded by remember { mutableStateOf(setOf<String>()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // ledger 205: what a firm a seller declared by phone still owes before its own first request
    // (the refusal's `code`: "agreement" | "plate") — the door to it is drawn under the server's sentence
    var owed by remember { mutableStateOf<String?>(null) }
    var showAgreement by remember { mutableStateOf(false) }
    var showCompany by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // ledger 122: rows nobody sells go out too (Workis sources them) — closed only when nothing
    // at all is left to ask for; what is missing the server refuses with its own sentence
    val canSend = groups.any { it.key !in excluded }
    // ledger 238: the list goes to one firm at its last price — two doors instead of "Gönder"
    val single = d.single?.takeIf { !it.words.isNullOrEmpty() }
    var signing by remember { mutableStateOf(false) }
    fun send(sign: Boolean) {
        if (busy) return
        busy = true; owed = null
        vm.requestQuotes(excluded.toList(), sign) { ok, msg, code ->
            busy = false
            if (!ok && (code == "agreement" || code == "plate")) owed = code
            // ledger 124: the refusal's `code` says where its sentence belongs —
            // `row_incomplete` → the list page, the first open row opens; any other
            // code → printed here, the sheet stays; no key (older server) → the old guess
            val rowGate = code == null || code == "row_incomplete"
            // a matched row that is not complete = the variant gate (2026-10-03)
            val open = if (ok || !rowGate) null else vm.firstOpenRow()
            // else the quantity gate (ledger 83): the first row without a quantity
            val noQty = if (ok || !rowGate || open != null) null else vm.firstAmountRow()
            when {
                ok -> onDismiss()
                open != null -> onRefused(msg, open)
                noQty != null -> onNoQty(msg, noQty)
                else -> error = msg
            }
        }
    }
    // sending is signing: the server's sentence once more, as the question
    if (signing && single != null) ConfirmDialog(
        stringResource(R.string.buy_again_send_seller), single.words.orEmpty(),
        destructive = false, onDismiss = { signing = false },
    ) { signing = false; send(true) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.send_preview_title), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = colors.ink)
            Text(stringResource(R.string.send_preview_sub), fontSize = 13.sp, color = colors.muted)
            // what the buyer asked for — how many quotes, from whom (the server's line, ledger 123)
            d.quoteFrom?.summary?.takeIf { it.isNotEmpty() }?.let { s ->
                Row(verticalAlignment = Alignment.Top) {
                    Text(stringResource(R.string.quote_from_title), fontSize = 13.sp, color = colors.muted)
                    Spacer(Modifier.width(12.dp))
                    Text(s, fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
            }
            error?.let { Text(it, color = colors.danger, fontSize = 13.sp) }
            when (owed) {
                // the membership agreement, accepted once: the existing `agreement/pending/` paper
                "agreement" -> OrderDoorRow(WorkisIcons.DocText, stringResource(R.string.entry_open_agreement)) {
                    scope.launch { Graph.auth.refreshAgreementPending() }
                    showAgreement = true
                }
                // the tax plate is uploaded on the Firma page
                "plate" -> OrderDoorRow(WorkisIcons.Building, stringResource(R.string.entry_open_company)) { showCompany = true }
            }
            groups.forEach { g ->
                val uncovered = g.key == "~uncovered"
                val off = g.key in excluded
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (uncovered) (d.sourcingTitle?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.uncovered_group)) + " · ${g.rows.size}" else g.rows.firstOrNull()?.seller.orEmpty(),
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f),
                        )
                        if (!uncovered) Text(stringResource(if (off) R.string.send_action else R.string.exclude_seller), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.accentText, modifier = Modifier.clickable { excluded = if (off) excluded - g.key else excluded + g.key })
                    }
                    Column(Modifier.alpha(if (off) 0.4f else 1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        g.rows.forEach { r -> SendRowLine(r, uncovered, d.list?.units) }
                    }
                    if (uncovered) Text(d.sourcingWords?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.uncovered_sub), fontSize = 12.sp, color = colors.faint)
                }
            }
            if (single != null) {
                // ledger 238: one firm at its last price — what is signed, the server's sentence, then two doors
                SingleDoors(single, busy, onSign = { signing = true }, onFresh = { send(false) })
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.cancel), color = colors.muted) }
            } else Row { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.muted) }; Spacer(Modifier.weight(1f))
                Button(onClick = { send(false) }, enabled = canSend && !busy, colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill), modifier = Modifier.height(44.dp)) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnKiremitFill) else Text(stringResource(R.string.send_action), fontWeight = FontWeight.SemiBold)
                } }
            Spacer(Modifier.height(30.dp))
        }
    }
    // both open OVER the sheet, which stays as it was (ledger 205)
    val whole = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    if (showAgreement) androidx.compose.ui.window.Dialog(onDismissRequest = { showAgreement = false }, properties = whole) {
        ai.workis.jowi.ui.screens.AgreementReacceptScreen(onClose = { showAgreement = false }, vm = viewModel(key = "entry-agreement"))
    }
    if (showCompany) androidx.compose.ui.window.Dialog(onDismissRequest = { showCompany = false }, properties = whole) {
        ai.workis.jowi.ui.screens.console.ConsoleSub(stringResource(R.string.company_title), { showCompany = false }) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(8.dp)); CompanySections(CompanyMode.Company); Spacer(Modifier.height(30.dp))
            }
        }
    }
}
