package ai.workis.jowi.ui.screens.partner

import androidx.compose.runtime.produceState
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import ai.workis.jowi.data.WorkisJson
import ai.workis.jowi.ui.components.ImageCache
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import ai.workis.jowi.ui.theme.readingStep
import ai.workis.jowi.ui.theme.WorkisSans
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import ai.workis.jowi.data.CatalogChoices
import ai.workis.jowi.data.CatalogSheetPage
import ai.workis.jowi.data.decodeSheetPage
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.ModalBottomSheet
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.workis.jowi.ui.theme.PaperWhite
import ai.workis.jowi.ui.theme.PaperInk
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.ui.theme.BeigeBg
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.compositeOver
import ai.workis.jowi.data.CatalogFamilyRow
import ai.workis.jowi.data.CatalogAttr
import ai.workis.jowi.data.CatalogIngestion
import ai.workis.jowi.data.CatalogBand
import ai.workis.jowi.data.CatalogLiveRow
import ai.workis.jowi.data.CatalogSearchPage
import ai.workis.jowi.data.CatalogPage
import ai.workis.jowi.data.WorkisUnit
import ai.workis.jowi.data.CatalogPlanSection
import ai.workis.jowi.data.CatalogWeb
import ai.workis.jowi.data.ScreenContext
import ai.workis.jowi.data.SimpleResult
import ai.workis.jowi.data.VisStyle
import ai.workis.jowi.data.vis
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.catalogImageUrl
import ai.workis.jowi.data.catalogSourceUrl
import ai.workis.jowi.data.GroupCardChoice
import ai.workis.jowi.data.GroupListRow
import ai.workis.jowi.data.GroupNode
import ai.workis.jowi.data.GroupPick
import ai.workis.jowi.data.GroupSuggestions
import ai.workis.jowi.data.GroupTarget
import ai.workis.jowi.data.GroupsAddBody
import ai.workis.jowi.data.GroupsHeadingsPage
import ai.workis.jowi.data.GroupProposeReply
import ai.workis.jowi.data.GroupSubject
import ai.workis.jowi.data.NewGroupName
import ai.workis.jowi.data.groupProposeRefusal
import ai.workis.jowi.ui.screens.console.GroupPropose
import ai.workis.jowi.data.decodeFamily
import ai.workis.jowi.data.jsonBody
import ai.workis.jowi.data.jsonError
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.AuthImage
import ai.workis.jowi.ui.components.ZoomThumb
import ai.workis.jowi.ui.components.ChangesWatch
import ai.workis.jowi.ui.components.FormRow
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.screens.console.GroupCardSheet
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.Beige
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import ai.workis.jowi.ui.theme.capitals

/**
 * Ürünler — the seller's catalogue (web /workis/panel/urunler/): three
 * segments (İnceleme bekliyor · Canlı katalog · Yükleme ve belgeler) over
 * `GET seller/catalog/`. Running uploads / web fetches re-fetch every 4 s.
 * Chips: an icon + two to four words, no emoji.
 */
class CatalogViewModel : ViewModel() {
    /** A coordinator / granted lead opens another seller's catalogue (`?seller=`); null = the seat's own. */
    var seller: String? = null
    /** The open tab (0 review · 1 live · 2 uploads) — kept here so the return from a product's page (ledger 208) lands on the tab it left. */
    var segment by mutableStateOf(0)
    var page by mutableStateOf<CatalogPage?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var note by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    private val lang get() = Graph.language.value

    val isBusyServerSide: Boolean
        get() = page?.ingestions.orEmpty().any { it.isRunning || it.webFetch?.status == "running" }

    fun load() {
        viewModelScope.launch {
            val (p, err) = partnerCall(lang) { Graph.api.catalog(seller) }
            if (p != null) {
                page = p; loadError = null
                p.vatRates?.let { CatalogChoices.vatRates = it }
                p.currencies?.let { CatalogChoices.currencies = it }
            } else if (page == null) loadError = err
        }
    }

    /** A review / upload act (default) forgets this tab's own live act (ledger 178): a publish makes live bands,
     *  and the `catalog` stamp that follows must read them. A live act ([live]) redraws what it touched itself. */
    private fun act(live: Boolean = false, after: () -> Unit = {}, block: suspend () -> Pair<Boolean, String?>) {
        busy = true; note = null
        viewModelScope.launch {
            val (ok, msg) = block()
            busy = false
            note = msg
            if (ok) { if (!live) forgetAct(); load(); after() }
        }
    }

    fun reject(id: String) = act {
        val (r, err) = partnerCall(lang) { Graph.api.catalogFamilyReject(id, seller) }
        (r?.success == true) to (r?.error ?: r?.message ?: err)
    }

    /** A withdrawal redraws the bands its family stands in (ledger 178) and the search, when one is shown.
     *  A refused withdrawal reads nothing again. */
    fun withdraw(familyId: String) = act(live = true, after = { redrawBands(bandsOfFamily(familyId)); researchIfAny() }) {
        val (r, err) = partnerCall(lang) { Graph.api.catalogFamilyWithdraw(familyId, seller) }
        (r?.success == true) to (r?.error ?: r?.message ?: err)
    }

    /**
     * Back from a family's preview (MarketRoot / ConsoleRoot): the counts again, and — the screen's change watch
     * starts a new baseline when it comes back, so a publish there would never be seen — the bands read whole
     * when a live count moved.
     */
    fun familyClosed() {
        forgetAct()
        val before = page?.counts
        viewModelScope.launch {
            val (p, _) = partnerCall(lang) { Graph.api.catalog(seller) }
            if (p == null) return@launch
            page = p
            if (before != null && (p.counts?.approved != before.approved || p.counts?.liveOffers != before.liveOffers)) reloadBands()
        }
    }

    // MARK: the live catalogue, read on demand (ledger 73; iOS WorkisCatalogBandsModel)

    /** The bands in TREE ORDER: every slice appended to the end, never re-sorted; a redraw puts a new band at its
     *  place in the tree (ledger 178). */
    var bands by mutableStateOf<List<CatalogBand>>(emptyList())
        private set
    var bandsLoading by mutableStateOf(false)
        private set
    var bandsDone by mutableStateOf(0)
        private set
    var bandsTotal by mutableStateOf(0)
        private set
    var bandsError by mutableStateOf<String?>(null)
        private set
    /** Open bands, by `CatalogBand.uid` (ledger 178: a band redrawn in place keeps its uid). */
    var openBands by mutableStateOf<Set<Long>>(emptySet())
        private set
    /** An open band's rows by uid (kept while it is open; a closed band's are dropped by `refreshOpen`). */
    val bandRows = mutableStateMapOf<Long, List<CatalogLiveRow>>()
    var rowsBusy by mutableStateOf<Set<Long>>(emptySet())
        private set
    private var bandsGen = 0
    private var bandsStarted = false
    /** The bands that were open when a full read began, by (group, family) — the new ones carry new uids — and
     *  their rows, drawn until the re-read answers. */
    private var keepOpen: Set<String> = emptySet()
    private var heldRows: Map<String, List<CatalogLiveRow>> = emptyMap()

    /** The first read, once per screen life; later reads go through `reloadBands()`. */
    fun startBands() { if (!bandsStarted) { bandsStarted = true; reloadBands() } }

    /**
     * `bands/?cursor=0&step=150`, then `cursor = next` until `next` is null. The first slice replaces what was
     * drawn (no blank flash on a reload); a band that was open stays open — found again by (group, family) as
     * its slice arrives, its old rows standing until they are read again once the last slice is in. A failed
     * slice stops with the sentence and keeps what arrived.
     */
    fun reloadBands() {
        if (!bandsStarted) return
        val gen = ++bandsGen
        val wasOpen = bands.filter { it.uid in openBands }
        keepOpen = keepOpen + wasOpen.map { it.key }
        heldRows = heldRows + wasOpen.mapNotNull { b -> bandRows[b.uid]?.let { b.key to it } }
        bandsError = null; bandsLoading = true; bandsDone = 0; bandsTotal = 0
        viewModelScope.launch {
            var cursor = 0
            var first = true
            while (true) {
                val (p, err) = partnerCall(lang) { Graph.api.catalogBands(cursor, 150, seller) }
                if (gen != bandsGen) return@launch
                if (p == null) { bandsError = err; break }
                val slice = p.bands.orEmpty()
                bands = if (first) slice else bands + slice
                first = false
                val present = bands.mapTo(HashSet()) { it.uid }
                val reopened = slice.filter { it.key in keepOpen }
                reopened.forEach { b -> if (bandRows[b.uid] == null) heldRows[b.key]?.let { bandRows[b.uid] = it } }
                openBands = openBands.filterTo(HashSet()) { it in present } + reopened.map { it.uid }
                bandsDone = p.done ?: bands.size
                bandsTotal = maxOf(p.total ?: 0, bandsDone)
                val next = p.next
                if (next == null || next <= cursor) break
                cursor = next
            }
            bandsLoading = false
            keepOpen = emptySet(); heldRows = emptyMap()
            val present = bands.mapTo(HashSet()) { it.uid }
            openBands = openBands.filterTo(HashSet()) { it in present }
            rowsBusy = rowsBusy.filterTo(HashSet()) { it in present }
            refreshOpen()
        }
    }

    /**
     * The bands an act touched, again and where they stand (ledger 178; Django note 2026-11-27):
     * `bands/?products=` with the product ids of their `src`, a band's products never split over two calls.
     * The same (group, family) keeps its place, its uid and its open state (its rows read again); one that did
     * not come back goes; a new one enters at its place in the tree. Read whole instead: the list is still
     * loading, nothing to ask, one band holds more than 60 products, a call failed, or a new band has the
     * (group, family) of one that was not asked for. An answer that comes after a newer full read began is dropped.
     */
    fun redrawBands(touched: List<CatalogBand>) {
        acted()
        if (!bandsStarted) return
        val parts = ai.workis.jowi.data.CatalogRedraw.redrawParts(touched)
        if (bandsLoading || parts == null) { reloadBands(); return }
        val old = touched.mapTo(HashSet()) { it.uid }
        val gen = bandsGen
        viewModelScope.launch {
            val got = ArrayList<CatalogBand>()
            for (part in parts) {
                val (r, _) = partnerCall(lang) { Graph.api.catalogBandsFor(part.joinToString(","), seller) }
                if (gen != bandsGen) return@launch
                if (r == null) { reloadBands(); return@launch }
                got += r.bands.orEmpty()
            }
            if (bandsLoading) { reloadBands(); return@launch }
            val now = ai.workis.jowi.data.CatalogRedraw.settled(bands, old, got) ?: run { reloadBands(); return@launch }
            val kept = now.mapTo(HashSet()) { it.uid }
            val left = old - kept
            bands = now
            openBands = openBands - left
            rowsBusy = rowsBusy - old
            left.forEach { bandRows.remove(it) }
            now.filter { it.uid in old }.forEach { b -> if (b.uid in openBands) readBand(b) else bandRows.remove(b.uid) }
        }
    }

    /** The bands a family's rows stand in (a search hit names only its family). */
    fun bandsOfFamily(familyId: String): List<CatalogBand> = bands.filter { b -> b.src.any { it.familyId == familyId } }

    /** First tap opens and reads (unless rows are already held); second tap closes. */
    fun toggleBand(band: CatalogBand) {
        val k = band.uid
        if (k in openBands) { openBands = openBands - k; keepOpen = keepOpen - band.key; return }
        openBands = openBands + k
        if (bandRows[k] == null) readBand(band)
    }

    /** Every OPEN band's rows again (after a cell edit, a stamp); a closed band's held rows are dropped so a reopen reads fresh. */
    fun refreshOpen() {
        bandRows.keys.filter { it !in openBands }.forEach { bandRows.remove(it) }
        bands.filter { it.uid in openBands }.forEach { readBand(it) }
    }

    private fun readBand(band: CatalogBand) {
        val k = band.uid
        if (k in rowsBusy) return
        rowsBusy = rowsBusy + k
        viewModelScope.launch {
            val (r, _) = partnerCall(lang) { Graph.api.catalogRows(band.srcQuery, seller) }
            // a band redrawn meanwhile names other rows: its own read answers for it
            if (bands.firstOrNull { it.uid == k }?.srcQuery != band.srcQuery) return@launch
            rowsBusy = rowsBusy - k
            if (r != null) bandRows[k] = r.rows.orEmpty()
        }
    }

    /** After a cell edit: the open bands and the shown search re-read. */
    fun refreshAfterEdit() { acted(); refreshOpen(); researchIfAny() }

    /**
     * A `catalog` change stamp: the counts always; the bands and the search only when the move is not this tab's
     * own (ledger 178) — an act here (edit, rate, withdrawal, move, proposal) moves the stamp too, and what it
     * touched is already redrawn. Cost: someone else's change inside those 30 s shows on the next full read.
     */
    fun catalogMoved() {
        load()
        if (!movedByUs) { reloadBands(); researchIfAny() }
    }

    /** When this tab last acted on the live catalogue (elapsed ms); null = not lately, or forgotten by a publish. */
    private var lastAct: Long? = null
    /** A stamp that moves within 30 s (one 20 s tick and its answer) of this tab's own act is ours. */
    val movedByUs: Boolean get() = lastAct?.let { android.os.SystemClock.elapsedRealtime() - it < 30_000 } ?: false
    fun acted() { lastAct = android.os.SystemClock.elapsedRealtime() }
    fun forgetAct() { lastAct = null }

    // MARK: a live band in Genel (ledger 177): its group card moves it, or proposes the missing group

    /** The card's choice → `bands/move/` with the band's products; `leftShared > 0` = some stayed (another seller
     *  offers them). The band is redrawn where it stands. [closed] whatever the answer. */
    var bandMoving by mutableStateOf(false)
        private set

    fun moveBand(band: CatalogBand, choice: GroupCardChoice, movedText: String, leftText: (Int) -> String, closed: () -> Unit) {
        val door = groupDoor
        if (door.busy || bandMoving) return
        bandMoving = true
        viewModelScope.launch {
            val (g, refused) = door.resolve(choice)
            if (g == null) { bandMoving = false; closed(); note = refused; return@launch }
            val body = JsonObject(mapOf("productIds" to JsonArray(band.productIds.map { JsonPrimitive(it) }), "groupId" to JsonPrimitive(g.first)))
            val (r, err) = partnerCall(lang) { Graph.api.catalogBandMove(body, seller) }
            bandMoving = false
            closed()
            if (r == null || (r["success"] as? JsonPrimitive)?.content == "false") { note = jsonError(r) ?: err; return@launch }
            val left = (r["leftShared"] as? JsonPrimitive)?.content?.toIntOrNull() ?: 0
            note = if (left > 0) leftText(left) else movedText
            load()
            redrawBands(listOf(band))
            researchIfAny()
        }
    }

    /** The band's proposal went on its products: the sentence, the counts, the band redrawn (it now carries the name). */
    fun bandProposed(band: CatalogBand, sentText: String) {
        note = sentText
        load()
        redrawBands(listOf(band))
    }

    // the one search box (rows, never bands)
    var query by mutableStateOf("")
        private set
    var searchResult by mutableStateOf<CatalogSearchPage?>(null)
        private set
    var searchError by mutableStateOf<String?>(null)
        private set
    var searching by mutableStateOf(false)
        private set
    private var searchJob: Job? = null
    private var searchGen = 0

    /** Typing: a search after a 350 ms pause; an empty box returns to the bands (nothing re-read). */
    fun typeQuery(q: String) { query = q; scheduleSearch(350) }
    fun submitQuery() = scheduleSearch(0)
    private fun researchIfAny() { if (query.isNotBlank()) scheduleSearch(0) }

    private fun scheduleSearch(delayMs: Long) {
        searchJob?.cancel()
        val gen = ++searchGen
        val q = query.trim()
        if (q.isEmpty()) { searchResult = null; searchError = null; searching = false; return }
        searchJob = viewModelScope.launch {
            delay(delayMs)
            searching = true
            val (p, err) = partnerCall(lang) { Graph.api.catalogSearch(q, seller) }
            if (gen != searchGen) return@launch
            searching = false
            searchError = if (p == null) err else null
            searchResult = p ?: CatalogSearchPage(rows = emptyList())
        }
    }

    // MARK: brand chips on the live tab (ledger 160) — the tab's own choice, never the review tab's, not persisted

    var liveBrand by mutableStateOf<String?>(null)

    /**
     * One chip per folded key, from the BANDS: labelled with the spelling most families use,
     * counted in families, in Turkish order; none unless there are two brands.
     */
    val brandChips: List<FilterChipSpec>
        get() {
            val n = HashMap<String, Int>()
            val spellings = HashMap<String, HashMap<String, Int>>()
            for (b in bands) {
                val name = b.brand.orEmpty().trim()
                if (name.isEmpty()) continue
                val k = ai.workis.jowi.data.catalogBrandKey(name)
                val nf = maxOf(b.nFamilies ?: 1, 1)
                n[k] = (n[k] ?: 0) + nf
                spellings.getOrPut(k) { HashMap() }.let { it[name] = (it[name] ?: 0) + nf }
            }
            if (n.size < 2) return emptyList()
            val tr = java.text.Collator.getInstance(java.util.Locale("tr", "TR"))
            return n.map { (k, count) ->
                val label = spellings[k].orEmpty().entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).firstOrNull()?.key ?: k
                FilterChipSpec(k, label, count)
            }.sortedWith { a, b -> tr.compare(a.name, b.name) }
        }

    /** The chosen brand, while a band still carries it (a withdrawal may have taken the last one). */
    val brandOn: String? get() = liveBrand?.takeIf { k -> brandChips.any { it.id == k } }
    val bandsInView: List<CatalogBand>
        get() = brandOn?.let { k -> bands.filter { ai.workis.jowi.data.catalogBrandKey(it.brand) == k } } ?: bands
    /** The search's rows under the same brand choice (by the row's `brand`). */
    val searchRows: List<CatalogLiveRow>
        get() {
            val rows = searchResult?.rows.orEmpty()
            return brandOn?.let { k -> rows.filter { ai.workis.jowi.data.catalogBrandKey(it.brand) == k } } ?: rows
        }

    // MARK: one rate on what is shown (ledger 159)

    /** What a dry run answered — the app asks with the SERVER's count, then sends the same body without `dry`. */
    class DiscountPlan(
        val value: String, val productIds: List<String>, val q: String?, val qProductIds: List<String>,
        val brand: String?, val result: ai.workis.jowi.data.CatalogDiscountResult,
    )
    var discountPlan by mutableStateOf<DiscountPlan?>(null)
    var discountBusy by mutableStateOf(false)
        private set

    /** The row stands where it would write something: the bands, or a search that found the word itself. */
    val discountOffered: Boolean
        get() = if (query.isBlank()) bandsInView.isNotEmpty() else searchResult?.near != true && searchRows.isNotEmpty()

    private suspend fun discountCall(value: String, productIds: List<String>, q: String?, qProductIds: List<String>, dry: Boolean): Pair<ai.workis.jowi.data.CatalogDiscountResult?, String?> {
        val body = kotlinx.serialization.json.buildJsonObject {
            put("value", kotlinx.serialization.json.JsonPrimitive(value))
            put("productIds", kotlinx.serialization.json.JsonArray(productIds.map { kotlinx.serialization.json.JsonPrimitive(it) }))
            if (!q.isNullOrEmpty()) {
                put("q", kotlinx.serialization.json.JsonPrimitive(q))
                put("qProductIds", kotlinx.serialization.json.JsonArray(qProductIds.map { kotlinx.serialization.json.JsonPrimitive(it) }))
            }
            if (dry) put("dry", kotlinx.serialization.json.JsonPrimitive(true))
        }
        val (r, err) = partnerCall(lang) { Graph.api.catalogDiscount(body, seller) }
        if (r == null) return null to err
        if ((r["success"] as? kotlinx.serialization.json.JsonPrimitive)?.content == "false") return null to (jsonError(r) ?: err)
        return ai.workis.jowi.data.catalogDiscountResult(r) to null
    }

    /** Dry run first: the server counts. The rate goes as typed ("35", "12,5", "%12") — untouched. */
    fun countDiscount(typed: String) {
        val value = typed.trim()
        if (value.isEmpty() || bandsLoading || discountBusy) return
        val seen = HashSet<String>()
        val ids = bandsInView.flatMap { b -> if (b.src.isEmpty()) listOf(b.productId) else b.src.map { it.productId } }
            .filterNotNull().filter { it.isNotEmpty() && seen.add(it) }
        // the app's search shows VARIANTS whose code or name carries the word, never whole
        // bands — so under a search every band goes as `qProductIds`
        val q = query.trim()
        val whole = if (q.isEmpty()) ids else emptyList()
        val part = if (q.isEmpty()) emptyList() else ids
        val brand = brandOn?.let { k -> brandChips.firstOrNull { it.id == k }?.name }
        discountBusy = true
        viewModelScope.launch {
            val (r, err) = discountCall(value, whole, q.ifEmpty { null }, part, dry = true)
            discountBusy = false
            if (r == null) note = err
            else discountPlan = DiscountPlan(value, whole, q.ifEmpty { null }, part, brand, r)
        }
    }

    /** The same body without `dry`; the rows on screen carry the rate, so the open bands and the search are read again. */
    fun writeDiscount(plan: DiscountPlan, done: (ai.workis.jowi.data.CatalogDiscountResult) -> String) {
        discountBusy = true
        viewModelScope.launch {
            val (r, err) = discountCall(plan.value, plan.productIds, plan.q, plan.qProductIds, dry = false)
            discountBusy = false
            if (r == null) note = err else { note = done(r); refreshAfterEdit() }
        }
    }

    /**
     * "Yalnızca bu siteden" per upload (ledger 169), kept here because the row is rebuilt on every
     * poll: what the field holds, and which rows have READ the server's `site`. The field's value
     * goes as `site` (trimmed, "" included — it takes the site off) only once that read answered;
     * before it, and from a stalled run's "Sürdür", the key is left out so the upload's site stands.
     * The app never parses the address; a 400 sentence lands on the note line.
     */
    val webSites = mutableStateMapOf<String, String>()
    private val webSiteRead = mutableSetOf<String>()
    private val webSiteAsking = mutableSetOf<String>()

    fun webFetch(ingestionId: String, resume: Boolean) = act {
        val site = if (!resume && ingestionId in webSiteRead) webSites[ingestionId].orEmpty().trim() else null
        val (r, err) = partnerCall(lang) { Graph.api.catalogIngestionWebStart(ingestionId, jsonBody("resume" to (if (resume) true else null), "site" to site), seller) }
        (r != null && r.success != false) to (r?.error ?: err)
    }

    /** The field starts with the upload's `site` from `GET ingestions/{id}/web/` — read once per row (ledger 169). */
    fun readWebSite(ingestionId: String) {
        if (ingestionId in webSiteRead || !webSiteAsking.add(ingestionId)) return
        viewModelScope.launch {
            val (r, _) = partnerCall(lang) { Graph.api.catalogIngestionWeb(ingestionId, seller) }
            webSiteAsking.remove(ingestionId)
            if (r == null || r.success == false) return@launch   // unread: a later appearance may ask again
            webSiteRead.add(ingestionId)
            val s = r.site.orEmpty()
            if (webSites[ingestionId].isNullOrEmpty() && s.isNotEmpty()) webSites[ingestionId] = s
        }
    }

    /**
     * The same file again never starts a second run: `resumed` → the note says the
     * existing row continues (no new row is waited for); `planned` → the row's
     * checklist waits for the section choice (2026-09-27). The list reloads either way.
     * Ledger 81: a spreadsheet price list (.xlsx .xlsm .xls .csv) goes through the same door —
     * the mime follows the file NAME's extension, never the picker; the answer's `message` (filled
     * for a sheet, "" for a PDF) is the server's sentence on how long the work takes and stays as
     * the note line with [mailNote] after it; `resumed` / `planned` keep their notes and win.
     */
    fun upload(bytes: ByteArray, name: String, kind: String, pages: String, brand: String, resumedNote: String, plannedNote: String, mailNote: String) = act {
        val fields = buildMap {
            if (kind != "auto") put("kind", kind.toRequestBody("text/plain".toMediaType()))
            if (pages.isNotBlank()) put("pages", pages.trim().toRequestBody("text/plain".toMediaType()))
            if (brand.isNotBlank()) put("brand", brand.trim().toRequestBody("text/plain".toMediaType()))
        }
        val mime = when (name.substringAfterLast('.', "").lowercase()) {
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "xlsm" -> "application/vnd.ms-excel.sheet.macroEnabled.12"
            "xls" -> "application/vnd.ms-excel"
            "csv" -> "text/csv"
            else -> "application/pdf"
        }
        val part = MultipartBody.Part.createFormData("file", name, bytes.toRequestBody(mime.toMediaType()))
        val (r, err) = partnerCall(lang) { Graph.api.catalogUpload(part, fields, seller) }
        if (r == null || r.success == false) false to (r?.error ?: r?.message ?: err)
        else true to when {
            r.resumed == true -> resumedNote
            r.planned == true -> plannedNote
            !r.message.isNullOrBlank() -> r.message + " " + mailNote
            else -> null
        }
    }

    /** The row whose run door is in flight — every door waits for it. */
    var doorBusy by mutableStateOf<String?>(null)
        private set
    /** The plan checklist's ticks, per document (the row is rebuilt on every poll). */
    val ticked = mutableStateMapOf<String, Set<Int>>()

    fun toggleSection(ingestionId: String, n: Int) {
        val s = ticked[ingestionId].orEmpty()
        ticked[ingestionId] = if (n in s) s - n else s + n
    }

    /** A run door: the list reloads on success; `words` turns a 409 code into a sentence, a server sentence stays as sent. */
    private fun door(id: String, words: (String?) -> String?, call: suspend () -> SimpleResult) {
        doorBusy = id; note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { call() }
            doorBusy = null
            if (r?.success == true) { ticked.remove(id); forgetAct(); load() } else note = words(r?.error ?: r?.message ?: err)
        }
    }

    fun resume(id: String, words: (String?) -> String?) = door(id, words) { Graph.api.catalogIngestionResume(id, seller) }
    fun cancel(id: String, words: (String?) -> String?) = door(id, words) { Graph.api.catalogIngestionCancel(id, seller) }
    fun delete(id: String, words: (String?) -> String?) = door(id, words) { Graph.api.catalogIngestionDelete(id, seller) }

    /** The ticked sections (numbers, not strings) or `{all: true}`. */
    fun readSections(id: String, all: Boolean, words: (String?) -> String?) = door(id, words) {
        // built by hand: jsonBody reads a JsonArray as a List and would send the numbers as strings
        val body = if (all) jsonBody("all" to true)
        else JsonObject(mapOf("sections" to JsonArray(ticked[id].orEmpty().sorted().map { JsonPrimitive(it) })))
        Graph.api.catalogIngestionSections(id, body, seller)
    }

    /** → the error sentence, or null when created. */
    suspend fun createFamily(name: String, brand: String, category: String, service: Boolean = false): String? {
        val (r, err) = partnerCall(lang) {
            // `service` only for a service (ledger 175): not said = goods — jsonBody drops the null
            Graph.api.catalogFamilyCreate(jsonBody("name" to name, "brand" to brand.ifBlank { null }, "category" to category.ifBlank { null }, "service" to (if (service) true else null)), seller)
        }
        if (r == null) return err
        val e = jsonError(r)
        if (r["family"] == null && e != null) return e
        forgetAct()
        load()
        return null
    }

    /** One live cell → the error sentence, or null. */
    suspend fun offerCell(offerId: String, field: String, value: Any): String? {
        val (r, err) = partnerCall(lang) { Graph.api.catalogOfferCell(offerId, jsonBody("field" to field, "value" to value), seller) }
        // a live edit moves the `catalog` stamp too: ours, not a reason to read everything (ledger 178)
        return if (r?.success == true) { acted(); null } else (r?.error ?: r?.message ?: err)
    }

    /** The group card on the waiting families (ledger 65): Jowi's picks, the rights, the names chosen here. */
    val groupDoor = FamilyGroupDoor(viewModelScope) { seller }

    /** A card's choice → the review cell; the band says what happened, the page reloads on a move. */
    fun chooseGroup(familyId: String, choice: GroupCardChoice, movedText: String, onClosed: () -> Unit) =
        groupDoor.choose(familyId, choice, movedText, post = { groupId ->
            val (r, err) = partnerCall(lang) { Graph.api.catalogFamilyCell(familyId, jsonBody("field" to "category", "value" to groupId), seller) }
            if (r != null && decodeFamily(r) != null) null else (jsonError(r) ?: err ?: "")
        }) { ok, msg ->
            onClosed()
            note = msg
            if (ok) { forgetAct(); load() }
        }

    /** "Uygun grup yok, böyle yayınla" from a row's card (ledger 171): the card is closed by the caller;
     *  category `none`, then approve/ — the sentence is the band, a success re-reads the page. */
    fun leaveGroup(familyId: String) =
        groupDoor.leave(familyId, post = {
            val (r, err) = partnerCall(lang) { Graph.api.catalogFamilyCell(familyId, jsonBody("field" to "category", "value" to "none"), seller) }
            if (r != null && decodeFamily(r) != null) null else (jsonError(r) ?: err ?: "")
        }) { ok, msg ->
            note = msg
            if (ok) { forgetAct(); load() }
        }

    /** "Öner ve yayınla" from a row's card (ledger 177): the name on the family, then approve/; the sentence is
     *  the band and the page is read again either way (a refused publish leaves the row with its proposal). */
    fun proposeGroup(familyId: String, sendLabel: String): GroupPropose? =
        groupDoor.proposeFamily(familyId, sendLabel, written = {}) { ok, msg ->
            note = msg
            forgetAct()
            load()
        }
}

/**
 * `POST families/{id}/approve/` → (published, the server's sentence, `code`). Ledger 171: a 409 with
 * `code: "group"` = no group found or chosen, nothing written; the error body is read once here.
 * Ledger 183: a 409 `code: "review"` (the firm's first publish is being looked at) opens NOTHING —
 * callers print the sentence where the door's error stands and the row stays as it stood.
 */
suspend fun approveCatalogFamily(id: String, seller: String?, lang: String): Triple<Boolean, String?, String?> =
    try {
        val r = Graph.api.catalogFamilyApprove(id, seller)
        Triple(r.success, if (r.success) r.message else r.error ?: r.message, null)
    } catch (e: retrofit2.HttpException) {
        val (said, code) = ai.workis.jowi.data.refusalFromBody(e, lang)
        Triple(false, said, code)
    } catch (e: java.io.IOException) {
        Triple(false, ai.workis.jowi.data.statusMessage(null, lang), null)
    } catch (e: Exception) {
        Triple(false, ai.workis.jowi.data.statusMessage(-1, lang), null)
    }

/**
 * The one group card's state on Ürünler's waiting families (ledger 65; iOS
 * `WorkisFamilyGroupModel`) — shared by the catalogue and the family screen.
 * `GET seller/catalog/group-suggestions/` (every waiting family once, or one family)
 * gives Jowi's picks and the groups the search may name; in console mode (a seller
 * param) `GET console/groups/headings/` adds the rights for "New group" — a refusal
 * there means no new group, silently. A pick moves via the review cell `category`.
 */
class FamilyGroupDoor(private val scope: CoroutineScope, private val sellerOf: () -> String?) {
    /** Keyed by family id: null = not read, `[]` = read and nothing fits. */
    var picks by mutableStateOf<Map<String, List<GroupPick>>?>(null)
        private set
    private var readingAll by mutableStateOf(false)
    private var inFlight by mutableStateOf<Set<String>>(emptySet())
    /** The seller door's groups (every active sector's main groups, the seller's own first). */
    private var sellerGroups by mutableStateOf<List<GroupListRow>>(emptyList())
    private var rights by mutableStateOf<GroupsHeadingsPage?>(null)
    private var rightsAsked = false
    private var readAll = false
    /** Family id → the group name chosen this session (the rows carry no Workis group yet). */
    val chosen = mutableStateMapOf<String, String>()
    var busy by mutableStateOf(false)
        private set
    private val lang get() = Graph.language.value

    private val isConsole get() = sellerOf() != null
    /** A seller's own seat (ledger 171): never makes a group — the card draws no "New group" and its own sentences. */
    val sellerSeat get() = !isConsole
    val canMakeNew get() = isConsole && rights?.canWrite == true
    val targets: List<GroupTarget> get() = if (isConsole) rights?.targets.orEmpty() else emptyList()
    /** The search's list (ledger 171): the console's when it was read and is not empty, else the
     *  groups the suggestions carry — a seller's seat cannot read the console's. */
    val groups: List<GroupListRow> get() {
        val console = if (isConsole) rights?.groups.orEmpty() else emptyList()
        return console.ifEmpty { sellerGroups }
    }
    fun reading(familyId: String) = picks?.get(familyId) == null && (readingAll || familyId in inFlight)

    private fun absorb(r: GroupSuggestions) {
        r.suggestions?.let { picks = picks.orEmpty() + it }
        r.groups?.takeIf { it.isNotEmpty() }?.let { sellerGroups = it }
    }

    /** Every waiting family at once — once per screen life; a failure leaves the picks unread. */
    fun loadAll() {
        if (readAll) return
        readAll = true; readingAll = true
        scope.launch {
            val (r, _) = partnerCall(lang) { Graph.api.catalogGroupSuggestions(seller = sellerOf()) }
            readingAll = false
            if (r != null && r.success != false) absorb(r)
        }
    }

    /** One family, when its card opens before the background read answered (or missed it). */
    fun loadOne(familyId: String) = loadOne(familyId, product = false)

    /** One LIVE product (ledger 177: the card of a band in Genel) — the picks keyed by the product id. */
    fun loadOneProduct(productId: String) = loadOne(productId, product = true)

    private fun loadOne(id: String, product: Boolean) {
        if (picks?.get(id) != null || id in inFlight) return
        inFlight = inFlight + id
        scope.launch {
            val (r, _) = partnerCall(lang) {
                if (product) Graph.api.catalogGroupSuggestions(product = id, seller = sellerOf())
                else Graph.api.catalogGroupSuggestions(family = id, seller = sellerOf())
            }
            inFlight = inFlight - id
            if (r != null && r.success != false) absorb(r)
        }
    }

    /** "New group" rights — console mode only, read lazily the first time a card opens. */
    fun loadRights() {
        if (!isConsole || rightsAsked) return
        rightsAsked = true
        scope.launch {
            val (r, _) = partnerCall(lang) { Graph.api.consoleGroupsHeadings() }
            if (r != null && r.success != false) rights = r
        }
    }

    /** Opening a card: the rights, and this family's picks if the background read has not given them. */
    fun open(familyId: String) { loadRights(); loadOne(familyId) }

    /**
     * Existing → the cell; New → `console/groups/add/`, the group found by name in the
     * answered page, then the cell. `post(groupId)` → the error sentence, or null.
     * `done(ok, sentence)` — the caller closes the card and shows the sentence.
     */
    fun choose(familyId: String, choice: GroupCardChoice, movedText: String, post: suspend (String) -> String?, done: (Boolean, String?) -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            val (g, refused) = resolve(choice)
            if (g == null) { busy = false; done(false, refused); return@launch }
            val (groupId, name) = g
            val err = post(groupId)
            busy = false
            if (err == null) { chosen[familyId] = name; done(true, movedText) } else done(false, err.ifEmpty { null })
        }
    }

    /** The card's choice → (groupId, name): Existing as chosen; New through `console/groups/add/` (no id comes
     *  back — found by name in the answered page). → (null, the sentence) on a refusal. */
    suspend fun resolve(choice: GroupCardChoice): Pair<Pair<String, String>?, String?> = when (choice) {
        is GroupCardChoice.Existing -> (choice.groupId to choice.name) to null
        is GroupCardChoice.New -> {
            val (page, err) = partnerCall(lang) {
                Graph.api.consoleGroupsAdd(GroupsAddBody(sector = choice.sectorSlug, name = choice.name.trim(), parentId = choice.parentId))
            }
            if (page == null || page.success == false) null to (page?.error ?: page?.message ?: err)
            else {
                val all = flatten(page.groups.orEmpty())
                val want = choice.name.trim().lowercase()
                val g = all.firstOrNull { it.name?.trim()?.lowercase() == want && it.parentId == choice.parentId }
                    ?: all.firstOrNull { it.name?.trim()?.lowercase() == want }
                if (g?.id == null) null to (page.message ?: page.error)
                else {
                    rightsAsked = false // the console's list now has one more group
                    (g.id to (g.name ?: choice.name.trim())) to null
                }
            }
        }
    }

    // MARK: the missing group, proposed (ledger 177)

    /** A seat that cannot make a group proposes its name: the seller's own seat, or a console seat whose rights
     *  were read and say `canWrite: false` (before that answer nothing is offered). */
    val mayPropose: Boolean get() = sellerSeat || rights?.canWrite == false

    /** Opening a live band's card: the rights, and the first product's picks. */
    fun openProduct(productId: String) { loadRights(); loadOneProduct(productId) }

    private fun newNames(subject: GroupSubject, done: (List<NewGroupName>) -> Unit) {
        scope.launch {
            val (r, _) = partnerCall(lang) {
                when (subject) {
                    is GroupSubject.Family -> Graph.api.catalogNewGroupNames(family = subject.id, seller = sellerOf())
                    is GroupSubject.Product -> Graph.api.catalogNewGroupNames(product = subject.id, seller = sellerOf())
                }
            }
            done(r?.newNames.orEmpty())
        }
    }

    /** One proposal through its door: the review cell `groupDraft` (waiting family) or `products/{id}/group-draft/`
     *  (live product). The refusal body is read ONCE: sentence, code and `groups` together. */
    private suspend fun proposeCall(subject: GroupSubject, name: String, sure: Boolean): GroupProposeReply =
        try {
            val r = when (subject) {
                is GroupSubject.Family -> Graph.api.catalogFamilyCell(
                    subject.id, jsonBody("field" to "groupDraft", "value" to name, "sure" to (if (sure) true else null)), sellerOf(),
                )
                is GroupSubject.Product -> Graph.api.catalogProductGroupDraft(
                    subject.id, jsonBody("name" to name, "sure" to (if (sure) true else null)), sellerOf(),
                )
            }
            if ((r["success"] as? JsonPrimitive)?.content == "false") GroupProposeReply.Refused(jsonError(r) ?: ai.workis.jowi.data.statusMessage(-1, lang), false, emptyList())
            else GroupProposeReply.Sent
        } catch (e: retrofit2.HttpException) {
            val f = ai.workis.jowi.data.refusalBody(e, lang)
            groupProposeRefusal(f.sentence, f.code, f.body)
        } catch (e: java.io.IOException) {
            GroupProposeReply.Refused(ai.workis.jowi.data.statusMessage(null, lang), false, emptyList())
        } catch (e: Exception) {
            GroupProposeReply.Refused(ai.workis.jowi.data.statusMessage(-1, lang), false, emptyList())
        }

    /**
     * "Öner ve yayınla" on a WAITING family: the name is written on the family and ONLY when that was written
     * approve/ goes. The card hears the first step (a refusal stays on the card); [published] answers the second
     * alone — a refusal there is its sentence, and the written proposal stays on the family. [written] = the name
     * as the cell took it (before approve/).
     */
    fun proposeFamily(familyId: String, sendLabel: String, written: (String) -> Unit, published: (Boolean, String?) -> Unit): GroupPropose? {
        if (!mayPropose) return null
        return GroupPropose(sendLabel, names = { newNames(GroupSubject.Family(familyId), it) }) { name, sure, done ->
            busy = true
            scope.launch {
                val reply = proposeCall(GroupSubject.Family(familyId), name, sure)
                if (reply !is GroupProposeReply.Sent) { busy = false; done(reply); return@launch }
                chosen.remove(familyId)   // the server unmarks a chosen group's id: the name now stands
                written(name)
                val (ok, said, _) = approveCatalogFamily(familyId, sellerOf(), lang)
                busy = false
                done(reply)
                published(ok, said)
            }
        }
    }

    /** "Grubu öner" on a live band: the name goes on each of its products; the first answer judges the name, a
     *  later product that cannot take it is passed over. [sent] after the last. */
    fun proposeProducts(ids: List<String>, sendLabel: String, sent: () -> Unit): GroupPropose? {
        val first = ids.firstOrNull() ?: return null
        if (!mayPropose) return null
        return GroupPropose(sendLabel, names = { newNames(GroupSubject.Product(first), it) }) { name, sure, done ->
            busy = true
            scope.launch {
                for ((i, id) in ids.withIndex()) {
                    val reply = proposeCall(GroupSubject.Product(id), name, sure)
                    if (i == 0 && reply is GroupProposeReply.Refused) { busy = false; done(reply); return@launch }
                }
                busy = false
                done(GroupProposeReply.Sent)
                sent()
            }
        }
    }

    /**
     * "Uygun grup yok, böyle yayınla" (ledger 171): `post()` writes category `none` (→ the error
     * sentence, or null) and ONLY when that was written approve/ goes at once. `done(published,
     * sentence)`; a 409 `group` here only prints its sentence — the card is not opened again.
     */
    fun leave(familyId: String, post: suspend () -> String?, done: (Boolean, String?) -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            val err = post()
            if (err != null) { busy = false; done(false, err.ifEmpty { null }); return@launch }
            val (ok, said, _) = approveCatalogFamily(familyId, sellerOf(), lang)
            busy = false
            done(ok, said)
        }
    }

    private fun flatten(nodes: List<GroupNode>): List<GroupNode> = nodes.flatMap { listOf(it) + flatten(it.children.orEmpty()) }
}

// MARK: - chips (the web's table, 2026-09-16)

data class ChipSpec(val icon: ImageVector, val text: String, val tint: Color)

@Composable
fun webChip(w: CatalogWeb?, pasted: Boolean? = null): ChipSpec? {
    val colors = WorkisTheme.colors
    if (w == null) return null
    val isPasted = w.pasted ?: pasted ?: false
    return when (w.confidence) {
        "exact" -> {
            val noPhoto = w.images == 0 || (w.imageList != null && w.imageList.isEmpty())
            ChipSpec(WorkisIcons.Globe, stringResource(if (noPhoto) R.string.chip_web_no_photo else R.string.chip_web_verified), SuccessGreen)
        }
        "name" -> if (isPasted) ChipSpec(WorkisIcons.Link, stringResource(R.string.chip_web_link_confirmed), SuccessGreen)
        else ChipSpec(WorkisIcons.Globe, stringResource(R.string.chip_web_name), colors.muted)
        "none" -> ChipSpec(WorkisIcons.QuestionCircle, stringResource(R.string.chip_page_not_found), colors.faint)
        else -> null
    }
}

@Composable
fun photoChip(src: String?, quality: String?): ChipSpec? {
    val colors = WorkisTheme.colors
    return when {
        quality == "low" -> ChipSpec(WorkisIcons.Photo, stringResource(R.string.chip_low_res), Beige)
        quality == "page" -> ChipSpec(WorkisIcons.DocText, stringResource(R.string.chip_page_image), Beige)
        src == "web" -> ChipSpec(WorkisIcons.Camera, stringResource(R.string.chip_photo_web), colors.muted)
        src == "catalog" -> ChipSpec(WorkisIcons.Camera, stringResource(R.string.chip_photo_catalog), colors.muted)
        src == "upload" -> ChipSpec(WorkisIcons.Camera, stringResource(R.string.chip_photo_upload), colors.muted)
        else -> null
    }
}

/** Chip: icon + two to four words (the web's rule). */
@Composable
fun WorkisChip(spec: ChipSpec) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.background(colors.ink.copy(alpha = 0.06f), CircleShape).padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Icon(spec.icon, contentDescription = null, tint = spec.tint, modifier = Modifier.size(10.dp))
        Spacer(Modifier.width(4.dp))
        Text(spec.text, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = spec.tint, maxLines = 1)
    }
}

/** The web's per-status label (`panel_products.html`), keyed by `effectiveStatus`. */
@Composable
fun ingestionStatusText(s: String?): String = when (s) {
    "created", "queued" -> stringResource(R.string.ing_created)
    "running" -> stringResource(R.string.ing_running)
    "stalled" -> stringResource(R.string.ing_stalled)
    "cancelled" -> stringResource(R.string.ing_cancelled)
    "plan" -> stringResource(R.string.ing_plan)
    "review" -> stringResource(R.string.ing_review)
    "failed" -> stringResource(R.string.ing_failed)
    else -> s.orEmpty()
}

/** The first non-empty text — server strings arrive as "" more often than null. */
private fun firstNonEmpty(vararg s: String?): String = s.firstOrNull { !it.isNullOrEmpty() }.orEmpty()

/** A variant's attributes as small `label: value` lines, in the order given — all of them, never filters (2026-09-27). */
@Composable
fun AttrLines(rows: List<CatalogAttr>) {
    val colors = WorkisTheme.colors
    Column(Modifier.padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        rows.forEach { a ->
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.faint)) { append("${a.label}: ") }
                    withStyle(SpanStyle(color = colors.ink)) { append(a.value) }
                },
                fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// MARK: - Ürünler

@Composable
fun CatalogScreen(vm: CatalogViewModel, onBack: () -> Unit, onOpenFamily: (String, FamilyGroupSeed) -> Unit) {
    val colors = WorkisTheme.colors
    var segment by vm::segment
    LaunchedEffect(Unit) { vm.load() }
    // uploads still extracting (or a web fetch still running) refresh every 4 s
    LaunchedEffect(vm.isBusyServerSide) {
        while (vm.isBusyServerSide) { delay(4_000); vm.load() }
    }
    // Jowi's screen context: the open tab and the labels this screen draws
    PublishCatalogContext(vm, segment)
    ConsoleSub(stringResource(R.string.catalog_title), onBack, trailing = {
        if (vm.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
    }) {
        val page = vm.page
        when {
            page == null && vm.loadError != null -> Text(vm.loadError.orEmpty(), fontSize = 13.sp, color = colors.danger)
            page == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // the catalogue moved on the server (a `catalog` stamp): counts, bands, open rows, search (ledger 73)
                ChangesWatch("catalog") { vm.catalogMoved() }
                // min 78dp, the three share the tallest — a two-line caption no longer cuts (ledger 57)
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CountTile(page.counts?.proposed ?: 0, stringResource(R.string.catalog_proposed), Modifier.weight(1f))
                    CountTile(page.counts?.approved ?: 0, stringResource(R.string.catalog_approved), Modifier.weight(1f))
                    CountTile(page.counts?.liveOffers ?: 0, stringResource(R.string.catalog_live_offers), Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                NoteBand(vm.note)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val segs = listOf(stringResource(R.string.seg_review), stringResource(R.string.seg_live), stringResource(R.string.seg_uploads))
                    segs.forEachIndexed { i, label ->
                        SegmentedButton(
                            selected = segment == i,
                            onClick = { segment = i },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = segs.size),
                            colors = SegmentedButtonDefaults.colors(activeContainerColor = colors.surface, activeContentColor = colors.ink, inactiveContainerColor = colors.canvas, inactiveContentColor = colors.muted),
                        ) { Text(label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                when (segment) {
                    0 -> ReviewSections(page, vm, onOpenFamily)
                    1 -> LiveSections(vm, onOpenFamily)
                    else -> UploadSections(page, vm)
                }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

/**
 * Writes `seller.products` on appear, on segment change and when data lands
 * (Django "Ask Jowi — where the user is", 2026-09-17): the tab, the tiles,
 * the segment names and the actions / chips the open tab actually draws.
 */
@Composable
private fun PublishCatalogContext(vm: CatalogViewModel, segment: Int) {
    val tab = when (segment) { 0 -> "review"; 1 -> "live"; else -> "uploads" }
    val labels = buildList {
        add(vis(stringResource(R.string.catalog_proposed))); add(vis(stringResource(R.string.catalog_approved))); add(vis(stringResource(R.string.catalog_live_offers)))
        add(vis(stringResource(R.string.seg_review), VisStyle.SECONDARY)); add(vis(stringResource(R.string.seg_live), VisStyle.SECONDARY)); add(vis(stringResource(R.string.seg_uploads), VisStyle.SECONDARY))
        when (segment) {
            0 -> {
                add(vis(stringResource(R.string.reject_family), VisStyle.DESTRUCTIVE))
                add(vis(stringResource(R.string.groups_word), VisStyle.SECONDARY))
                add(vis(stringResource(R.string.source_page))); add(vis(stringResource(R.string.variants_word), VisStyle.CHIP))
                vm.page?.families.orEmpty().forEach { f ->
                    webChip(f.web)?.let { add(vis(it.text, VisStyle.CHIP)) }
                    photoChip(f.imgSrc, f.imgQuality)?.let { add(vis(it.text, VisStyle.CHIP)) }
                    f.priceFixed?.takeIf { it > 0 }?.let { add(vis("$it " + stringResource(R.string.price_fixed_chip), VisStyle.CHIP)) }
                }
            }
            1 -> {
                add(vis(stringResource(R.string.search_products)))
                add(vis(stringResource(R.string.discount_shown), VisStyle.SECONDARY))
                add(vis(stringResource(R.string.edit_row), VisStyle.SECONDARY)); add(vis(stringResource(R.string.withdraw_family), VisStyle.SECONDARY))
                add(vis(stringResource(R.string.unit_price_field))); add(vis(stringResource(R.string.lead_time_field)))
                add(vis(stringResource(R.string.stock_label))); add(vis(stringResource(R.string.published_label)))
            }
            else -> {
                add(vis(stringResource(R.string.upload_title))); add(vis(stringResource(R.string.upload_kind)))
                add(vis(stringResource(R.string.upload_pages))); add(vis(stringResource(R.string.upload_brand)))
                add(vis(stringResource(R.string.upload_action), VisStyle.SECONDARY)); add(vis(stringResource(R.string.new_product), VisStyle.SECONDARY))
                add(vis(stringResource(R.string.ingestions_title)))
                add(vis(stringResource(R.string.web_fetch_start), VisStyle.SECONDARY)); add(vis(stringResource(R.string.web_fetch_resume), VisStyle.SECONDARY))
                add(vis(stringResource(R.string.source_page)))
                add(vis(stringResource(R.string.ing_resume), VisStyle.SECONDARY)); add(vis(stringResource(R.string.ing_cancel), VisStyle.SECONDARY))
                add(vis(stringResource(R.string.ing_delete), VisStyle.DESTRUCTIVE))
                add(vis(stringResource(R.string.ing_read_selected), VisStyle.SECONDARY)); add(vis(stringResource(R.string.ing_read_all), VisStyle.SECONDARY))
            }
        }
    }
    LaunchedEffect(tab, labels, vm.seller) {
        ScreenContext.set("seller.products", jsonBody("tab" to tab), labels, vm.seller)
    }
}

@Composable
private fun CountTile(n: Int, label: String, modifier: Modifier) {
    val colors = WorkisTheme.colors
    Column(modifier.heightIn(min = 78.dp).fillMaxHeight().background(colors.ink.copy(alpha = 0.06f), RoundedCornerShape(12.dp)).padding(10.dp)) {
        Text(WorkisMoney.count(n), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = colors.ink)
        Text(label, fontSize = 11.sp, lineHeight = 14.sp, color = colors.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.sp,
        color = WorkisTheme.colors.faint, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
    )
}

/**
 * A row that reveals one destructive action on a trailing swipe; the swipe snaps back and asks first.
 * `leadingLabel` + `onLeading` add a leading (start-to-end) action with the grid glyph — the group card (ledger 65).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeRow(
    actionLabel: String, actionTint: Color, onAction: () -> Unit,
    leadingLabel: String? = null, onLeading: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val action by rememberUpdatedState(onAction)
    val leading by rememberUpdatedState(onLeading)
    val state = rememberSwipeToDismissBoxState(confirmValueChange = { v ->
        if (v == SwipeToDismissBoxValue.EndToStart) action()
        if (v == SwipeToDismissBoxValue.StartToEnd) leading?.invoke()
        false
    })
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = onLeading != null,
        backgroundContent = {
            if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd && leadingLabel != null) {
                Row(
                    Modifier.fillMaxSize().background(Kiremit500.copy(alpha = 0.16f)).padding(start = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(WorkisIcons.Grid, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(leadingLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Kiremit500)
                }
            } else {
                Box(Modifier.fillMaxSize().background(actionTint.copy(alpha = 0.18f)).padding(end = 16.dp), contentAlignment = Alignment.CenterEnd) {
                    Text(actionLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = actionTint)
                }
            }
        },
    ) { content() }
}

// MARK: - İnceleme bekliyor

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReviewSections(page: CatalogPage, vm: CatalogViewModel, onOpenFamily: (String, FamilyGroupSeed) -> Unit) {
    val colors = WorkisTheme.colors
    var rejectTarget by remember { mutableStateOf<CatalogFamilyRow?>(null) }
    var cardFamily by remember { mutableStateOf<CatalogFamilyRow?>(null) }
    val door = vm.groupDoor
    // Jowi's picks for every waiting family — read once in the background (ledger 65)
    val hasWaiting = page.families.orEmpty().isNotEmpty()
    LaunchedEffect(hasWaiting) { if (hasWaiting) door.loadAll() }
    val openCard: (CatalogFamilyRow) -> Unit = { f -> f.id?.let { door.open(it); cardFamily = f } }
    // the detail carries no Workis group (ledger 171): the row's goes along — the group chosen here, else
    // the server's; `found == false` = "Grup seçin" there and the fallback's name is never handed over
    val openFamily: (CatalogFamilyRow) -> Unit = { f ->
        f.id?.let { id ->
            val chosen = door.chosen[id]
            val missing = chosen == null && f.workisGroup?.found == false
            onOpenFamily(id, FamilyGroupSeed(name = chosen ?: f.workisGroup?.name?.takeIf { !missing }, missing = missing, draft = f.workisGroup?.draft?.takeIf { it.isNotEmpty() }))
        }
    }
    val groupsWord = stringResource(R.string.groups_word)
    val jowiFirstHint = stringResource(R.string.groups_jowi_first)
    // Two filters that COMBINE (ledger 19) — chips, not tabs: the list groups by
    // category, so a second catalogue reads as one list and a brand that appears in
    // two documents stays one brand. A row is drawn only when there is something to
    // choose; each count is the family count under the OTHER filter.
    var docFilter by remember { mutableStateOf<String?>(null) }
    var brandFilter by remember { mutableStateOf<String?>(null) }
    val families = page.families.orEmpty()
    fun matches(f: CatalogFamilyRow, doc: String?, brand: String?) =
        (doc == null || f.ingestionId == doc) && (brand == null || f.brand == brand)
    val docChips: List<FilterChipSpec> = run {
        val order = families.mapNotNull { it.ingestionId?.takeIf { id -> id.isNotEmpty() } }.distinct()
        if (order.size < 2) emptyList() else {
            // the document's NAME is the server's `label` — never assembled here
            val names = page.ingestions.orEmpty().associate { it.id.orEmpty() to firstNonEmpty(it.label, it.filename, it.id) }
            order.map { id -> FilterChipSpec(id, names[id] ?: id, families.count { it.ingestionId == id && matches(it, null, brandFilter) }) }
        }
    }
    val brandChips: List<FilterChipSpec> = run {
        val order = families.mapNotNull { it.brand?.takeIf { b -> b.isNotEmpty() } }.distinct()
        if (order.size < 2) emptyList()
        else order.map { b -> FilterChipSpec(b, b, families.count { it.brand == b && matches(it, docFilter, null) }) }
    }
    val groups = families.filter { matches(it, docFilter, brandFilter) }.groupBy { it.category?.takeIf { c -> c.isNotEmpty() } ?: "—" }
    Text(stringResource(R.string.review_sub), fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
    Spacer(Modifier.height(6.dp))
    if (docChips.isNotEmpty()) FilterChipRow(stringResource(R.string.filter_document), docChips, docFilter) { docFilter = it }
    if (brandChips.isNotEmpty()) FilterChipRow(stringResource(R.string.brand_field), brandChips, brandFilter) { brandFilter = it }
    if (groups.isEmpty()) Text(stringResource(R.string.review_empty), fontSize = 13.sp, color = colors.faint, modifier = Modifier.padding(4.dp))
    groups.forEach { (cat, rows) ->
        SectionHeader("${cat.capitals()} · ${rows.size}")
        SurfaceCard {
            rows.forEachIndexed { i, f ->
                SwipeRow(stringResource(R.string.reject_family), colors.danger, { rejectTarget = f }, leadingLabel = groupsWord, onLeading = { openCard(f) }) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth().background(colors.surface)
                            .combinedClickable(onClick = { openFamily(f) }, onLongClick = { openCard(f) }, onLongClickLabel = groupsWord)
                            .padding(vertical = 8.dp),
                    ) {
                        AuthImage(catalogImageUrl(f.img, "thumb", vm.seller), Modifier.size(44.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(f.name ?: f.code ?: "—", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            // chips scroll rather than truncate ("web doğr…" read wrong)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                webChip(f.web)?.let { WorkisChip(it) }
                                photoChip(f.imgSrc, f.imgQuality)?.let { WorkisChip(it) }
                                f.nVariants?.let { WorkisChip(ChipSpec(WorkisIcons.Table, "$it " + stringResource(R.string.variants_word), colors.muted)) }
                                // prices the sheet's own row corrected (ledger 81, §4): beige = attention, as the low-res chip
                                f.priceFixed?.takeIf { it > 0 }?.let { WorkisChip(ChipSpec(WorkisIcons.Tag, "$it " + stringResource(R.string.price_fixed_chip), Beige)) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                f.code?.takeIf { it.isNotEmpty() }?.let { Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)) }
                                f.page?.let { Text(stringResource(R.string.source_page) + " $it", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint) }
                            }
                            // the group chosen here this session; else the server's word (ledger 156): no group
                            // found → said so (the fallback's name is never printed) and the line opens the card;
                            // a found group by its name; else Jowi's first pick as a hint of the card
                            val group = f.workisGroup
                            val chosen = f.id?.let { door.chosen[it] }
                            val first = f.id?.let { door.picks?.get(it) }?.firstOrNull()?.name?.takeIf { it.isNotEmpty() }
                            val draft = group?.draft?.takeIf { it.isNotEmpty() }
                            if (chosen != null) {
                                Text(
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(color = colors.faint)) { append("$groupsWord: ") }
                                        withStyle(SpanStyle(color = SuccessGreen, fontWeight = FontWeight.SemiBold)) { append(chosen) }
                                    },
                                    fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            } else if (draft != null) {
                                // the group the seller proposed (ledger 177): a name, waiting — in the group's place
                                GroupWaitingLine(draft)
                            } else if (group != null && group.found == false) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button) { openCard(f) },
                                ) {
                                    Icon(WorkisIcons.Warning, contentDescription = null, tint = colors.beige, modifier = Modifier.size(14.dp))
                                    Text(stringResource(R.string.group_not_found), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.beige, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            } else if (!group?.name.isNullOrEmpty()) {
                                Text(
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(color = colors.faint)) { append("$groupsWord: ") }
                                        withStyle(SpanStyle(color = colors.ink, fontWeight = FontWeight.SemiBold)) { append(group?.name.orEmpty()) }
                                    },
                                    fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            } else if (first != null) {
                                Text(
                                    "Jowi: $first", fontSize = 12.sp, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.semantics { contentDescription = "Jowi: $first · $jowiFirstHint" },
                                )
                            }
                        }
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint)
                    }
                }
                if (i < rows.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    rejectTarget?.let { f ->
        ConfirmDialog(stringResource(R.string.reject_family), stringResource(R.string.reject_confirm), destructive = true, onDismiss = { rejectTarget = null }) {
            f.id?.let { vm.reject(it) }
        }
    }
    cardFamily?.let { f ->
        val id = f.id.orEmpty()
        val moved = stringResource(R.string.groups_moved)
        GroupCardSheet(
            title = f.name ?: f.code ?: "—",
            picks = door.picks?.get(id), reading = door.reading(id), forProduct = true,
            canMakeNew = door.canMakeNew, targets = door.targets,
            suggestedName = f.category?.takeIf { it.isNotBlank() && it != "—" } ?: f.name.orEmpty(),
            homeSectorSlug = null, groups = door.groups, busy = door.busy,
            onChoose = { choice -> vm.chooseGroup(id, choice, moved) { cardFamily = null } },
            onDismiss = { cardFamily = null },
            // every row here is a waiting family (ledger 171)
            onLeave = { cardFamily = null; vm.leaveGroup(id) },
            sellerSeat = door.sellerSeat,
            propose = vm.proposeGroup(id, stringResource(R.string.group_propose_publish)),
        )
    }
}

/** "<name> · onay bekliyor" with the hourglass (ledger 177): the proposed group, in the group's place. */
@Composable
internal fun GroupWaitingLine(name: String, modifier: Modifier = Modifier) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = modifier) {
        Icon(WorkisIcons.Hourglass, contentDescription = null, tint = colors.beige, modifier = Modifier.size(14.dp))
        Text("$name · ${stringResource(R.string.group_waiting)}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.beige, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

data class FilterChipSpec(val id: String, val name: String, val count: Int)

/**
 * One filter row (ledger 19). No filter by default; tapping the chosen chip clears it.
 * A selected chip is a solid kiremit BORDER — this app's selection grammar, a tinted
 * fill belongs to the one primary action per screen — and a chip whose count is 0
 * is disabled rather than leading to an empty list.
 */
@Composable
private fun FilterChipRow(title: String, chips: List<FilterChipSpec>, selection: String?, onSelect: (String?) -> Unit) {
    val colors = WorkisTheme.colors
    SectionHeader(title.capitals())
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { chip ->
            val on = selection == chip.id
            val enabled = on || chip.count > 0
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .background(colors.surface, RoundedCornerShape(50))
                    .border(if (on) 2.dp else 1.dp, if (on) Kiremit400 else colors.border, RoundedCornerShape(50))
                    .clickable(enabled = enabled) { onSelect(if (on) null else chip.id) }
                    .semantics { contentDescription = "$title: ${chip.name}, ${chip.count}"; if (on) selected = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .alpha(if (enabled) 1f else 0.45f),
            ) {
                Text(chip.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${chip.count}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
fun ConfirmDialog(title: String, message: String, destructive: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = WorkisTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(title, color = colors.ink) },
        text = { Text(message, color = colors.muted) },
        confirmButton = { TextButton(onClick = { onDismiss(); onConfirm() }) { Text(title, color = if (destructive) colors.danger else colors.accentText, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.muted) } },
    )
}

// MARK: - Canlı katalog

/**
 * The live catalogue read on demand (ledger 73): one search box over everything, then the
 * band headings in slices (tree order, appended), a band's rows when it is opened. A search
 * replaces the bands with a flat row list; an empty box returns to them.
 */
@Composable
private fun LiveSections(vm: CatalogViewModel, onOpenFamily: (String, FamilyGroupSeed) -> Unit) {
    val colors = WorkisTheme.colors
    var editTarget by remember { mutableStateOf<CatalogLiveRow?>(null) }
    var withdrawTarget by remember { mutableStateOf<CatalogLiveRow?>(null) }
    // the group card of a band whose products still sit in Genel (ledger 177)
    var cardBand by remember { mutableStateOf<CatalogBand?>(null) }
    LaunchedEffect(Unit) { vm.startBands() }
    Text(stringResource(R.string.live_sub), fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = vm.query, onValueChange = { vm.typeQuery(it) }, singleLine = true,
        placeholder = { Text(stringResource(R.string.search_products), color = colors.faint, fontSize = 14.sp) },
        leadingIcon = { Icon(WorkisIcons.Search, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp)) },
        trailingIcon = {
            if (vm.searching) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.faint)
            else if (vm.query.isNotEmpty()) Icon(
                Icons.Filled.Close, contentDescription = stringResource(R.string.cancel), tint = colors.faint,
                modifier = Modifier.size(18.dp).clickable { vm.typeQuery("") },
            )
        },
        shape = RoundedCornerShape(30.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { vm.submitQuery() }),
        modifier = Modifier.fillMaxWidth(),
    )
    // one rate on what the tab shows (ledger 159): typed, counted by the server (dry), asked with that count, written
    var askDiscount by remember { mutableStateOf(false) }
    var discountValue by remember { mutableStateOf("") }
    val waitWords = stringResource(R.string.discount_shown_wait)
    if (vm.discountOffered) Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(enabled = !vm.discountBusy) {
            // half a catalogue would be called "all of it"
            if (vm.bandsLoading) vm.note = waitWords else { discountValue = ""; askDiscount = true }
        }.padding(horizontal = 4.dp, vertical = 12.dp),
    ) {
        Icon(WorkisIcons.Percent, contentDescription = null, tint = if (vm.discountBusy) colors.faint else colors.accentText, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.discount_shown), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (vm.discountBusy) colors.faint else colors.accentText, modifier = Modifier.weight(1f))
        if (vm.discountBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.faint)
    }
    Spacer(Modifier.height(10.dp))
    // brand chips (ledger 160): the live tab's own choice, built from the bands
    val brandChips = vm.brandChips
    if (brandChips.isNotEmpty()) FilterChipRow(stringResource(R.string.brand_field), brandChips, vm.brandOn) { vm.liveBrand = it }
    if (askDiscount) AlertDialog(
        onDismissRequest = { askDiscount = false },
        containerColor = colors.surface,
        title = { Text(stringResource(R.string.discount_shown), color = colors.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.discount_shown_ask), color = colors.muted)
                OutlinedTextField(
                    value = discountValue, onValueChange = { discountValue = it }, singleLine = true,
                    placeholder = { Text("35", color = colors.faint) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { askDiscount = false; vm.countDiscount(discountValue) }) { Text(stringResource(R.string.done), color = colors.accentText, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = { askDiscount = false }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
    )
    vm.discountPlan?.let { plan ->
        val r = plan.result
        val noneWord = stringResource(R.string.discount_shown_none)
        val was = r.was.take(4).joinToString(", ") { (p, n) -> "${p?.let(::discountPc) ?: noneWord} (${WorkisMoney.count(n)})" } + if (r.was.size > 4) ", …" else ""
        // the scope: "<brand> · “<word>”", either part alone, or the whole catalogue
        val named = listOfNotNull(plan.brand, plan.q?.let { "“$it”" }).joinToString(" · ")
        val message = named.ifEmpty { stringResource(R.string.discount_shown_all) } + "\n" +
            "${WorkisMoney.count(r.n)} ${stringResource(R.string.variants_word)} → ${discountPc(r.pct)}\n" +
            "${stringResource(R.string.discount_shown_today)} $was\n\n" + stringResource(R.string.discount_shown_confirm)
        val doneWord = stringResource(R.string.discount_shown_done)
        AlertDialog(
            onDismissRequest = { vm.discountPlan = null },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.discount_shown), color = colors.ink) },
            text = { Text(message, color = colors.muted) },
            confirmButton = {
                TextButton(onClick = { vm.discountPlan = null; vm.writeDiscount(plan) { "${WorkisMoney.count(it.n)} $doneWord · ${discountPc(it.pct)}" } }) {
                    Text(stringResource(R.string.discount_shown_write), color = colors.accentText, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { vm.discountPlan = null }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
        )
    }
    val onEdit: (CatalogLiveRow) -> Unit = { editTarget = it }
    val onWithdraw: (CatalogLiveRow) -> Unit = { withdrawTarget = it }
    if (vm.query.isNotBlank()) {
        val res = vm.searchResult
        if (res != null) {
            val rows = vm.searchRows
            if (res.near == true) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                Icon(WorkisIcons.Search, contentDescription = null, tint = Beige, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.search_near), fontSize = 12.sp, color = Beige)
            }
            vm.searchError?.let { Text(it, fontSize = 13.sp, color = colors.danger, modifier = Modifier.padding(4.dp)) }
            if (rows.isEmpty() && vm.searchError == null) Text(stringResource(R.string.search_no_results), fontSize = 13.sp, color = colors.faint, modifier = Modifier.padding(4.dp))
            if (rows.isNotEmpty()) SurfaceCard {
                rows.forEachIndexed { i, r ->
                    LiveOfferRow(r, vm, onEdit, onWithdraw)
                    if (i < rows.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                }
            }
            if (res.more == true) Text(
                stringResource(R.string.search_more) + " · " + (res.limit ?: rows.size),
                fontSize = 12.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
    } else {
        BandSections(vm, onEdit, onWithdraw, onOpenFamily) { b -> b.productIds.firstOrNull()?.let { vm.groupDoor.openProduct(it) }; cardBand = b }
    }
    cardBand?.let { b -> LiveGroupCard(vm, b) { cardBand = null } }
    withdrawTarget?.let { r ->
        ConfirmDialog(stringResource(R.string.withdraw_family), stringResource(R.string.withdraw_confirm), destructive = true, onDismiss = { withdrawTarget = null }) {
            r.familyId?.let { vm.withdraw(it) }
        }
    }
    editTarget?.let { r ->
        OfferEditSheet(r, vm) { editTarget = null }
    }
}

/** "%35", "%12,5" — a rate in the app locale, two decimals at most. */
private fun discountPc(v: Double): String = "%" + java.text.NumberFormat.getNumberInstance(
    if (Graph.language.value == "en") java.util.Locale.US else java.util.Locale("tr", "TR"),
).apply { minimumFractionDigits = 0; maximumFractionDigits = 2 }.format(v)

/** Consecutive bands of one group share ONE heading `GROUP · Σn` (the web groups by `group`). */
@Composable
private fun BandSections(vm: CatalogViewModel, onEdit: (CatalogLiveRow) -> Unit, onWithdraw: (CatalogLiveRow) -> Unit, onOpenFamily: (String, FamilyGroupSeed) -> Unit, onGroup: (CatalogBand) -> Unit) {
    val colors = WorkisTheme.colors
    val bands = vm.bandsInView
    val groups = remember(bands) {
        val out = mutableListOf<Pair<String, MutableList<CatalogBand>>>()
        for (b in bands) {
            val k = firstNonEmpty(b.group, b.mainGroup).ifEmpty { "—" }
            if (out.lastOrNull()?.first == k) out.last().second.add(b) else out.add(k to mutableListOf(b))
        }
        out
    }
    if (bands.isEmpty()) {
        val err = vm.bandsError
        if (err != null) Text(err, fontSize = 13.sp, color = colors.danger, modifier = Modifier.padding(4.dp))
        else if (!vm.bandsLoading) Text(stringResource(R.string.live_empty), fontSize = 13.sp, color = colors.faint, modifier = Modifier.padding(4.dp))
    }
    groups.forEach { (g, list) ->
        val main = list.firstOrNull()?.mainGroup?.takeIf { it.isNotEmpty() && it != g }
        SectionHeader("${g.capitals()} · ${list.sumOf { it.n ?: 0 }}" + (main?.let { " · $it" } ?: ""))
        SurfaceCard {
            list.forEachIndexed { i, b ->
                val open = b.uid in vm.openBands
                // an OPEN family stands on the band ground and its products on the table ground
                // under it — the comparison's pair (ledger 98); a closed family keeps the card's row
                val bandGround = BeigeBg.copy(alpha = if (colors.isDark) 1f else 0.5f)
                val rowsGround = if (colors.isDark) colors.tableGround else BeigeBg.copy(alpha = 0.16f).compositeOver(colors.surface)
                Column {
                BandRow(
                    b, open, vm.seller,
                    if (open) Modifier.openGround(bandGround, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)) else Modifier,
                ) { vm.toggleBand(b) }
                // still in Genel (ledger 177): the proposed name while it waits, else the way to a group — a row of
                // its own (inside the band's row the tap opened the band instead)
                if (b.inGenel && b.productIds.isNotEmpty()) BandGroupRow(b) { onGroup(b) }
                if (open) {
                    val rows = vm.bandRows[b.uid]
                    Column(Modifier.openGround(rowsGround, RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)).padding(start = 50.dp)) {
                        // the product's own page (ledger 208): photo, gallery, description — only for a band of ONE family
                        b.pageFamily?.let { fid ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button) { onOpenFamily(fid, FamilyGroupSeed()) }.padding(vertical = 10.dp),
                            ) {
                                Icon(WorkisIcons.Photo, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.product_page), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
                                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp))
                            }
                        }
                        when {
                            rows == null && b.uid in vm.rowsBusy -> Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.faint)
                            }
                            rows != null && rows.isEmpty() -> Text(stringResource(R.string.live_empty), fontSize = 12.sp, color = colors.faint, modifier = Modifier.padding(vertical = 6.dp))
                            rows != null -> rows.forEach { r ->
                                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                                LiveOfferRow(r, vm, onEdit, onWithdraw, ground = rowsGround)
                            }
                        }
                    }
                }
                }
                if (i < list.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    if (bands.isNotEmpty()) vm.bandsError?.let { Text(it, fontSize = 13.sp, color = colors.danger, modifier = Modifier.padding(4.dp)) }
    if (vm.bandsLoading) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.faint)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.bands_loading), fontSize = 12.sp, color = colors.faint)
        if (vm.bandsTotal > 0) {
            Spacer(Modifier.width(8.dp))
            Text("${vm.bandsDone}/${vm.bandsTotal}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint)
        }
    }
}

/**
 * The ground of an opened row / of what it opened: drawn [OPEN_BLEED] wider than the content on
 * both sides (inside the card's own padding), so the texts keep their place.
 */
private val OPEN_BLEED = 8.dp
private fun Modifier.openGround(color: Color, shape: androidx.compose.ui.graphics.Shape): Modifier = this
    .layout { m, c ->
        val px = OPEN_BLEED.roundToPx()
        val p = m.measure(if (c.hasBoundedWidth) c.copy(maxWidth = c.maxWidth + 2 * px) else c)
        layout((p.width - 2 * px).coerceAtLeast(0), p.height) { p.place(-px, 0) }
    }
    .background(color, shape)
    .padding(horizontal = OPEN_BLEED)

/** Under a band in Genel (ledger 177): "<name> · onay bekliyor" while a proposal waits, else "Grup bulunamadı";
 *  either opens the band's group card. */
@Composable
private fun BandGroupRow(b: CatalogBand, onTap: () -> Unit) {
    val colors = WorkisTheme.colors
    val draft = b.groupDraft.orEmpty()
    val mod = Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onTap).padding(start = 50.dp, top = 2.dp, bottom = 8.dp)
    if (draft.isNotEmpty()) GroupWaitingLine(draft, mod)
    else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = mod) {
        Icon(WorkisIcons.Warning, contentDescription = null, tint = colors.beige, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.group_not_found), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.beige, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The group card of a live band in Genel (ledger 177; new for live products): Jowi's picks for its first product,
 * the search, "New group" where the seat may make one, else the proposal. A choice posts `bands/move/` with the
 * band's products; the proposal goes on each of them. Either redraws the band where it stands (ledger 178).
 */
@Composable
private fun LiveGroupCard(vm: CatalogViewModel, b: CatalogBand, onClose: () -> Unit) {
    val door = vm.groupDoor
    val context = LocalContext.current
    val first = b.productIds.firstOrNull().orEmpty()
    val moved = stringResource(R.string.groups_moved)
    val sentText = stringResource(R.string.group_propose_sent)
    val heading = if (b.mainGroup.orEmpty() != b.group.orEmpty()) b.group.orEmpty().takeIf { it != "—" }.orEmpty() else ""
    GroupCardSheet(
        title = firstNonEmpty(b.family, b.group).ifEmpty { "—" },
        picks = door.picks?.get(first), reading = door.reading(first), forProduct = true,
        canMakeNew = door.canMakeNew, targets = door.targets,
        suggestedName = heading,
        homeSectorSlug = null, groups = door.groups, busy = door.busy || vm.bandMoving,
        onChoose = { choice -> vm.moveBand(b, choice, moved, { n -> context.getString(R.string.group_left_shared, n) }, onClose) },
        onDismiss = onClose,
        sellerSeat = door.sellerSeat,
        propose = door.proposeProducts(b.productIds, stringResource(R.string.group_propose_send)) { vm.bandProposed(b, sentText) },
        noFitText = if (door.mayPropose) stringResource(R.string.group_no_fit_live) else null,
        noMatchText = if (door.mayPropose) stringResource(R.string.group_no_match_live) else null,
    )
}

/** One band: thumb, family name, brand · n products · n families; tap opens / closes. */
@Composable
private fun BandRow(b: CatalogBand, open: Boolean, seller: String?, modifier: Modifier = Modifier, onTap: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().clickable(onClick = onTap).padding(vertical = 8.dp)
            .semantics { if (open) selected = true },
    ) {
        // two taps on one row (ledger 209): the picture opens large, the rest opens the band
        ZoomThumb(b.img, firstNonEmpty(b.family, b.group), Modifier.size(40.dp), seller = seller)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(firstNonEmpty(b.family, b.group).ifEmpty { "—" }, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(
                    b.brand?.takeIf { it.isNotEmpty() },
                    "${b.n ?: 0} " + stringResource(R.string.products_word),
                    b.nFamilies?.takeIf { it > 1 }?.let { "· $it " + stringResource(R.string.families_word) },
                ).joinToString(" "),
                fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            if (open) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowRight,
            contentDescription = null, tint = colors.faint,
        )
    }
}

/**
 * One live offer row — a band's row and a search hit alike. Tap = the edit sheet; swipe =
 * withdraw when the row has a family. A `placeholder` row prints its note sentence where the
 * name and price go, no stock/lead line, and opens nothing — withdrawing is its one action.
 */
@Composable
private fun LiveOfferRow(r: CatalogLiveRow, vm: CatalogViewModel, onEdit: (CatalogLiveRow) -> Unit, onWithdraw: (CatalogLiveRow) -> Unit, ground: Color? = null) {
    val colors = WorkisTheme.colors
    val placeholder = r.placeholder == true
    val row: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth().background(ground ?: colors.surface)
                .then(if (placeholder) Modifier else Modifier.clickable { onEdit(r) })
                .padding(vertical = 8.dp),
        ) {
            // its own button (ledger 209): the picture opens large, the name edits; no photo = no tap
            ZoomThumb(r.img, r.name ?: r.sku.orEmpty(), Modifier.size(40.dp), seller = vm.seller)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (placeholder) {
                    Text(r.name.orEmpty(), fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
                    r.sku?.takeIf { it.isNotEmpty() }?.let {
                        Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(r.name ?: r.sku ?: "—", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (r.published == false) colors.faint else colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        Text(WorkisMoney.text(r.price, r.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
                    }
                    Text(
                        listOfNotNull(
                            r.sku,
                            // the price beside it stays net: only the rate is said (ledger 96)
                            r.vatRate?.let { "· " + vatLine(it) },
                            r.leadTimeDays?.let { "· $it " + stringResource(R.string.vade_days_word) + " " + stringResource(R.string.lead_time_short) },
                            r.stock?.takeIf { it.isNotEmpty() && it != "0" }?.let { "· " + stringResource(R.string.stock_label) + " $it" },
                            // the seller's usual rate on the row (ledger 160)
                            r.discountPct?.let { "· " + stringResource(R.string.discount_pct_field) + WorkisMoney.field(it) },
                            if (r.published == false) "· " + stringResource(R.string.published_label).lowercase() + ": ✗" else null,
                        ).joinToString(" "),
                        fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    r.attrs?.rows?.takeIf { it.isNotEmpty() }?.let { AttrLines(it) }
                }
            }
        }
    }
    if (r.familyId != null) SwipeRow(stringResource(R.string.withdraw_family), Beige, { onWithdraw(r) }) { row() } else row()
}

/** Live offer cells: price · discount % · currency · name · lead time · stock · visible — currency/toggle at once, text cells on Done. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfferEditSheet(row: CatalogLiveRow, vm: CatalogViewModel, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // shown with the app language's decimal mark, sent with the wire's (ledger 99)
    var price by remember { mutableStateOf(WorkisMoney.field(row.price)) }
    // the seller's usual rate (`field: discountPct`): the live row carries it (ledger 160) — the field
    // starts with it and is sent only when changed; an empty field is never sent — it would clear the rate
    var discount by remember { mutableStateOf(WorkisMoney.field(row.discountPct)) }
    var currency by remember { mutableStateOf(row.currency ?: "TRY") }
    var name by remember { mutableStateOf(row.name.orEmpty()) }
    var leadTime by remember { mutableStateOf(row.leadTimeDays?.toString().orEmpty()) }
    var stock by remember { mutableStateOf(row.stock.orEmpty()) }
    var published by remember { mutableStateOf(row.published ?: true) }
    // how the product is SOLD (ledger 84): the unit from the ONE list (`GET seller/catalog/ → units`),
    // saved at once on a pick; what one unit holds, saved with "Tamam" (≤ 48 characters)
    var unit by remember { mutableStateOf(row.unit.orEmpty()) }
    var unitContent by remember { mutableStateOf(row.unitContent.orEmpty()) }
    val units = vm.page?.units.orEmpty()
    // the currency and the VAT rate come from the server's two lists (ledger 96), never from one
    // the app keeps; without a list the cell only says its value
    val currencies = vm.page?.currencies ?: CatalogChoices.currencies
    val vatRates = vm.page?.vatRates ?: CatalogChoices.vatRates
    var vatRate by remember { mutableStateOf(row.vatRate ?: 20.0) }
    var busy by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val id = row.offerId.orEmpty()
    // a cell saved at once (currency, visible) re-reads the open bands when the sheet is swiped away
    var savedAtOnce by remember { mutableStateOf(false) }
    fun saveNow(field: String, value: Any) {
        scope.launch {
            busy = true; errorText = vm.offerCell(id, field, value); busy = false
            if (errorText == null) savedAtOnce = true
            // ledger 183: a publish the server held (409 `review` — the firm's first publish is being looked
            // at — or `group`) leaves the row where it stood; the sentence says why, nothing opens
            else if (field == "published") published = row.published ?: true
        }
    }
    ModalBottomSheet(onDismissRequest = { if (savedAtOnce) vm.refreshAfterEdit(); onClose() }, containerColor = colors.surface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.edit_row), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink, modifier = Modifier.weight(1f))
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
                else TextButton(onClick = {
                    scope.launch {
                        busy = true
                        val pending = buildList<Pair<String, Any>> {
                            if (WorkisMoney.changed(price, row.price)) add("price" to WorkisMoney.wire(price))
                            discount.trim().takeIf { it.isNotEmpty() && WorkisMoney.changed(it, row.discountPct) }?.let { add("discountPct" to WorkisMoney.wire(it)) }
                            if (name != row.name.orEmpty()) add("displayName" to name)
                            if (leadTime != row.leadTimeDays?.toString().orEmpty()) add("leadTimeDays" to leadTime)
                            if (stock != row.stock.orEmpty()) add("stock" to stock)
                            if (unitContent != row.unitContent.orEmpty()) add("unitContent" to unitContent)
                        }
                        var first: String? = null
                        for ((f, v) in pending) { val e = vm.offerCell(id, f, v); if (e != null && first == null) first = e }
                        busy = false
                        if (first != null) errorText = first else { vm.load(); vm.refreshAfterEdit(); onClose() }
                    }
                }) { Text(stringResource(R.string.done), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            }
            Text(row.sku.orEmpty(), fontFamily = WorkisMono, fontSize = 11.sp, color = colors.faint)
            FormSection(null) {
                FormRow(stringResource(R.string.unit_price_field), price, { price = it }, {}, false, placeholder = "—", mono = true, keyboardType = KeyboardType.Decimal)
                FormRow(stringResource(R.string.discount_pct_field), discount, { discount = it }, {}, false, placeholder = "—", mono = true, keyboardType = KeyboardType.Decimal)
                if (currencies.isEmpty()) {
                    ValueRow("CUR", currency)
                } else {
                    // a value the row carries that is not on the list stays an extra choice
                    PickerRowSimple("CUR", currency, (if (currency in currencies) emptyList() else listOf(currency)) + currencies) {
                        if (it != currency) { currency = it; saveNow("currency", it) }
                    }
                }
                val rateText: (Double) -> String = { v -> vatRates.firstOrNull { it.value?.toDoubleOrNull() == v }?.label?.takeIf { it.isNotEmpty() } ?: "%${WorkisMoney.pct(v)}" }
                if (vatRates.isEmpty()) {
                    row.vatRate?.let { ValueRow(stringResource(R.string.vat_word), rateText(it)) }
                } else {
                    val values = vatRates.mapNotNull { it.value?.toDoubleOrNull() }
                    val all = (if (vatRate in values) emptyList() else listOf(vatRate)) + values
                    PickerRowSimple(stringResource(R.string.vat_word), rateText(vatRate), all.map(rateText)) { picked ->
                        val v = all.firstOrNull { rateText(it) == picked }
                        if (v != null && v != vatRate) {
                            vatRate = v
                            saveNow("vatRate", if (v % 1.0 == 0.0) v.toInt() else v)
                        }
                    }
                }
                FormRow(stringResource(R.string.product_name), name, { name = it }, {}, false, stacked = true, maxLines = 3)
                FormRow(stringResource(R.string.lead_time_field), leadTime, { leadTime = it }, {}, false, placeholder = "—", mono = true, keyboardType = KeyboardType.Number)
                FormRow(stringResource(R.string.stock_label).replaceFirstChar { it.toString().capitals() }, stock, { stock = it }, {}, false, placeholder = "—", mono = true, keyboardType = KeyboardType.Number)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text(stringResource(R.string.published_label), fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                    Switch(checked = published, onCheckedChange = { published = it; saveNow("published", it) }, colors = SwitchDefaults.colors(checkedTrackColor = colors.blue))
                }
            }
            // how the product is sold (ledger 84): the unit picked from the server's list, never
            // typed — with no list (an older answer) it is shown, not editable
            FormSection(null) {
                if (units.isEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.unit_field), fontSize = 14.sp, color = colors.muted)
                        Spacer(Modifier.weight(1f))
                        Text(unit.ifEmpty { "—" }, fontSize = 14.sp, color = colors.ink)
                    }
                } else {
                    UnitPickerRow(stringResource(R.string.unit_field), unit, units) { v -> if (v != unit) { unit = v; saveNow("unit", v) } }
                }
                FormRow(stringResource(R.string.unit_content_field), unitContent, { unitContent = it.take(48) }, {}, false, placeholder = "—")
            }
            Text(stringResource(R.string.unit_content_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
            errorText?.let { Text(it, fontSize = 13.sp, color = colors.danger) }
        }
    }
}

/** The live row's Birim (ledger 84): the label of the stored value; the menu lists the server's units.
 *  A value not on the list (written before it) stays shown as it is stored until another is picked. */
@Composable
private fun UnitPickerRow(label: String, value: String, units: List<WorkisUnit>, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.DropdownList) { open = true }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 14.sp, color = colors.muted)
            Spacer(Modifier.weight(1f))
            Text(WorkisUnit.text(value, null, units).ifEmpty { "—" }, fontSize = 14.sp, color = colors.accentText)
            Text(" ⌄", color = colors.faint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            units.filter { !it.value.isNullOrEmpty() }.forEach { u ->
                DropdownMenuItem(
                    text = { Text(u.label?.takeIf { it.isNotEmpty() } ?: u.value.orEmpty(), fontWeight = if (u.value == value) FontWeight.SemiBold else FontWeight.Normal) },
                    onClick = { open = false; onPick(u.value.orEmpty()) },
                )
            }
        }
        Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(colors.border).align(Alignment.BottomStart))
    }
}

/** A cell that only says its value — no list to pick from came. */
@Composable
private fun ValueRow(label: String, value: String) {
    val colors = WorkisTheme.colors
    Box {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 14.sp, color = colors.muted)
            Spacer(Modifier.weight(1f))
            Text(value.ifEmpty { "—" }, fontSize = 14.sp, color = colors.ink)
        }
        Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(colors.border).align(Alignment.BottomStart))
    }
}

@Composable
fun PickerRowSimple(label: String, value: String, options: List<String>, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.fillMaxWidth().clickable { open = true }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 14.sp, color = colors.muted)
            Spacer(Modifier.weight(1f))
            Text(value.ifEmpty { "—" }, fontSize = 14.sp, color = colors.accentText)
            Text(" ⌄", color = colors.faint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { o -> DropdownMenuItem(text = { Text(o) }, onClick = { open = false; onPick(o) }) }
        }
        Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(colors.border).align(Alignment.BottomStart))
    }
}

// MARK: - Yükleme ve belgeler

/** A PDF or a spreadsheet price list (ledger 81) — the picker's filter only; the upload's mime follows the name's extension. */
private val UPLOAD_MIMES = arrayOf(
    "application/pdf",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.ms-excel.sheet.macroEnabled.12",
    "application/vnd.ms-excel",
    "text/csv",
    "text/comma-separated-values",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UploadSections(page: CatalogPage, vm: CatalogViewModel) {
    val colors = WorkisTheme.colors
    val context = LocalContext.current
    var kind by remember { mutableStateOf("auto") }
    var pages by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var showNew by remember { mutableStateOf(false) }
    var sourceUrl by remember { mutableStateOf<String?>(null) }
    val kinds = listOf(
        "auto" to stringResource(R.string.kind_auto), "price_list" to stringResource(R.string.kind_price_list),
        "catalog" to stringResource(R.string.kind_catalog), "mixed" to stringResource(R.string.kind_mixed),
        "flyer" to stringResource(R.string.kind_flyer), "manual" to stringResource(R.string.kind_manual),
        "spare_parts_list" to stringResource(R.string.kind_spare_parts), "certificate" to stringResource(R.string.kind_certificate),
    )
    val resumedNote = stringResource(R.string.upload_resumed)
    val plannedNote = stringResource(R.string.upload_planned)
    val mailNote = stringResource(R.string.upload_mail_note)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
        var name = "katalog.pdf"
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) name = c.getString(idx) ?: name
        }
        vm.upload(bytes, name, kind, pages, brand, resumedNote, plannedNote, mailNote)
    }

    SectionHeader(stringResource(R.string.upload_title).capitals())
    FormSection(null) {
        val kindLabel = kinds.firstOrNull { it.first == kind }?.second ?: kind
        var open by remember { mutableStateOf(false) }
        Box {
            Row(Modifier.fillMaxWidth().clickable { open = true }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.upload_kind), fontSize = 14.sp, color = colors.ink)
                Spacer(Modifier.weight(1f))
                Text(kindLabel, fontSize = 14.sp, color = colors.accentText)
                Text(" ⌄", color = colors.faint)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                kinds.forEach { (v, l) -> DropdownMenuItem(text = { Text(l) }, onClick = { open = false; kind = v }) }
            }
        }
        Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(colors.border))
        FormRow("", pages, { pages = it }, {}, false, placeholder = stringResource(R.string.upload_pages), mono = true, stacked = true)
        FormRow("", brand, { brand = it }, {}, false, placeholder = stringResource(R.string.upload_brand), stacked = true)
        Row(
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().clickable(enabled = !vm.busy) { picker.launch(UPLOAD_MIMES) }.padding(vertical = 12.dp),
        ) {
            if (vm.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
            else {
                Icon(WorkisIcons.DocPlus, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.upload_action), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.accentText)
            }
        }
        Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(colors.border))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { showNew = true }.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Icon(Icons.Filled.AddCircle, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.new_product), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.accentText)
        }
    }
    Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.upload_sub), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint)
        // a product rule, not an error (ledger 18): two documents holding the same
        // products, both approved, put that product in the live catalogue twice —
        // Django's known gap, the "price changed" diff review is not written yet
        Text(stringResource(R.string.upload_one_doc_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint)
    }

    val all = page.ingestions.orEmpty()
    // as on the web: a planned document stays on the list while a section is still
    // to be chosen; once every section has its own row the sections stand for it
    val ings = all.filter { ing ->
        val plan = ing.plan.orEmpty()
        ing.state != "plan" || plan.isEmpty() || plan.any { it.ingestionId.isNullOrEmpty() }
    }
    var deleteTarget by remember { mutableStateOf<CatalogIngestion?>(null) }
    if (ings.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        SectionHeader(stringResource(R.string.ingestions_title).capitals())
        SurfaceCard {
            ings.forEachIndexed { i, ing ->
                val parent = ing.parentId?.takeIf { it.isNotEmpty() }?.let { pid -> all.firstOrNull { it.id == pid } }
                IngestionRow(ing, parent, vm, onDelete = { deleteTarget = ing }) { p -> ing.id?.let { sourceUrl = catalogSourceUrl(it, p, vm.seller) } }
                if (i < ings.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            }
        }
    }

    // a document goes with its sections and its unapproved families — the server
    // refuses while it runs or when approved families came from it (its sentence is shown)
    deleteTarget?.let { ing ->
        val words = doorWords()
        ConfirmDialog(stringResource(R.string.ing_delete), stringResource(R.string.ing_delete_confirm), destructive = true, onDismiss = { deleteTarget = null }) {
            ing.id?.let { vm.delete(it, words) }
        }
    }
    if (showNew) NewProductSheet(vm) { showNew = false }
    sourceUrl?.let { SourcePageDialog(it, stringResource(R.string.source_page)) { sourceUrl = null } }
}

/** A run door's 409 code becomes our words; anything else (the delete refusal) is shown as the server sent it. */
@Composable
private fun doorWords(): (String?) -> String? {
    val notResumable = stringResource(R.string.ing_not_resumable)
    val notRunning = stringResource(R.string.ing_not_running)
    return { code -> when (code) { "not_resumable" -> notResumable; "not_running" -> notRunning; else -> code } }
}

@Composable
private fun IngestionRow(ing: CatalogIngestion, parent: CatalogIngestion?, vm: CatalogViewModel, onDelete: () -> Unit, onPage: (Int) -> Unit) {
    val colors = WorkisTheme.colors
    val state = ing.state
    val words = doorWords()
    // a section run is named by its title; the document it belongs to goes on the
    // small line where a whole document shows its kind
    val name = if (ing.isSection) firstNonEmpty(ing.sectionTitle, ing.label, ing.id) else firstNonEmpty(ing.label, ing.filename, ing.id)
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Text(name, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            if (ing.isRunning) { CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp, color = colors.faint); Spacer(Modifier.width(6.dp)) }
            Text(
                ingestionStatusText(state), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp,
                color = when (state) { "review" -> SuccessGreen; "failed" -> colors.danger; "stalled", "cancelled" -> Beige; else -> colors.faint },
            )
        }
        Text(
            listOfNotNull(
                if (parent != null) firstNonEmpty(parent.label, parent.filename) else ing.kind?.takeIf { it.isNotEmpty() },
                if (ing.currentPage != null && ing.totalPages != null) "· " + stringResource(R.string.page_word) + " ${ing.currentPage}/${ing.totalPages}" else null,
                if (!ing.isSection) ing.brandHint?.takeIf { it.isNotEmpty() }?.let { "· $it" } else null,
            ).filter { it.isNotEmpty() }.joinToString(" "),
            fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint,
        )
        // why it stopped, and what a resume retries first — in words, the colour above is never the only sign
        if (state == "failed") ing.runError?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.danger) }
        if (state == "stalled" && (ing.errorPages ?: 0) > 0) Text("${ing.errorPages} " + stringResource(R.string.ing_stalled_retry), fontSize = 12.sp, color = Beige)
        val plan = ing.plan.orEmpty()
        if (state == "plan" && plan.isNotEmpty() && ing.id != null) PlanChecklist(ing.id, plan, vm, words)
        // the doors: open when the server's flag says so — never read off the status
        if (ing.canResume == true || ing.canCancel == true || ing.canDelete == true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val id = ing.id.orEmpty()
                if (ing.canResume == true) DoorButton(stringResource(R.string.ing_resume), Icons.Filled.PlayArrow, vm.doorBusy == null) { vm.resume(id, words) }
                if (ing.canCancel == true) DoorButton(stringResource(R.string.ing_cancel), WorkisIcons.Cross, vm.doorBusy == null) { vm.cancel(id, words) }
                if (ing.canDelete == true) DoorButton(stringResource(R.string.ing_delete), Icons.Filled.Delete, vm.doorBusy == null, destructive = true, onClick = onDelete)
                if (vm.doorBusy == ing.id) CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp, color = colors.faint)
            }
        }
        val wf = ing.webFetch
        if (wf != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(WorkisIcons.Globe, contentDescription = null, tint = colors.faint, modifier = Modifier.size(11.dp))
                // `done` first, `found` for older rows; the minutes left are the server's number (ledger 81) — never computed here
                val eta = wf.etaMinutes?.takeIf { wf.status == "running" && it > 0 }
                Text(
                    "${wf.done ?: wf.found ?: 0}/${wf.total ?: 0} " + stringResource(R.string.web_fetch_title) +
                        (eta?.let { " · ≈ $it " + stringResource(R.string.minutes_short) } ?: ""),
                    fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint,
                )
                if (wf.status == "running") CircularProgressIndicator(Modifier.size(10.dp), strokeWidth = 1.5.dp, color = colors.faint)
                if (wf.status == "stalled") {
                    Text("· " + stringResource(R.string.web_fetch_stalled), fontFamily = WorkisMono, fontSize = 10.sp, color = Beige)
                    Text(stringResource(R.string.web_fetch_resume), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.accentText, modifier = Modifier.clickable { ing.id?.let { vm.webFetch(it, resume = true) } })
                }
            }
        }
        // the bulk search and its one site (ledger 169): field + button on a document in review whose run is
        // neither running nor stalled — also after a finished run, so the search can run again inside a site.
        // A stalled run keeps its own "Sürdür" above, which leaves `site` out
        val ingId = ing.id
        if (state == "review" && ingId != null && wf?.status != "running" && wf?.status != "stalled") {
            LaunchedEffect(ingId) { vm.readWebSite(ingId) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val siteText = vm.webSites[ingId].orEmpty()
                androidx.compose.foundation.text.BasicTextField(
                    value = siteText, onValueChange = { vm.webSites[ingId] = it }, singleLine = true,
                    textStyle = TextStyle(fontFamily = WorkisSans, fontSize = 12.sp, color = colors.ink).readingStep(),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.blue),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Uri, autoCorrectEnabled = false,
                        capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.None, imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (siteText.isEmpty()) Text(stringResource(R.string.web_site_field), fontSize = 12.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            inner()
                        }
                    },
                )
                Text(stringResource(R.string.web_fetch_start), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.accentText, modifier = Modifier.clickable { vm.webFetch(ingId, resume = false) })
            }
        }
        // the page map as a horizontal strip — each chip opens the source page
        val map = ing.pageMap.orEmpty()
        if (map.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                map.forEach { m ->
                    val filled = (m.fams ?: 0) > 0
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(colors.ink.copy(alpha = if (filled) 0.09f else 0.04f), RoundedCornerShape(8.dp))
                            .clickable { m.page?.let(onPage) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text("${m.page ?: 0}", fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = if (filled) colors.ink else colors.faint)
                        Text(m.archetype.orEmpty().take(8), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 8.sp, color = if (filled) colors.ink else colors.faint)
                    }
                }
            }
        }
    }
}

/**
 * The contents page as a checklist (`status: plan`, 2026-09-27): tick sections and
 * read them — each becomes its own row under this document and runs in turn. A
 * section that already has a row is drawn done, not tickable.
 */
@Composable
private fun PlanChecklist(id: String, plan: List<CatalogPlanSection>, vm: CatalogViewModel, words: (String?) -> String?) {
    val colors = WorkisTheme.colors
    val sel = vm.ticked[id].orEmpty()
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        plan.forEach { sec ->
            val n = sec.n ?: 0
            val taken = !sec.ingestionId.isNullOrEmpty()
            val on = taken || n in sel
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth().clickable(enabled = !taken && vm.doorBusy == null) { vm.toggleSection(id, n) },
            ) {
                if (on) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = if (taken) colors.faint else colors.accentText, modifier = Modifier.size(18.dp))
                else Box(Modifier.size(18.dp).padding(1.5.dp).border(1.5.dp, colors.faint, CircleShape))
                Spacer(Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(firstNonEmpty(sec.title, "$n"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (taken) colors.faint else colors.ink)
                    val meta = listOfNotNull(
                        sec.cats?.filter { it.isNotEmpty() }?.takeIf { it.isNotEmpty() }?.joinToString(" · "),
                        if (sec.pageFrom != null && sec.pageTo != null) stringResource(R.string.page_word) + " ${sec.pageFrom}–${sec.pageTo}" else null,
                        sec.pages?.let { "· $it " + stringResource(R.string.ing_pages_word) },
                    )
                    if (meta.isNotEmpty()) Text(meta.joinToString(" "), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            DoorButton(stringResource(R.string.ing_read_selected), WorkisIcons.Checklist, vm.doorBusy == null && sel.isNotEmpty()) { vm.readSections(id, all = false, words) }
            DoorButton(stringResource(R.string.ing_read_all), WorkisIcons.Book, vm.doorBusy == null) { vm.readSections(id, all = true, words) }
        }
    }
}

/** A run door: icon + words, an accent link (destructive = danger); faint while another door is in flight. */
@Composable
private fun DoorButton(title: String, icon: ImageVector, enabled: Boolean, destructive: Boolean = false, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    val tint = if (!enabled) colors.faint else if (destructive) colors.danger else colors.accentText
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(enabled = enabled, onClick = onClick).padding(vertical = 4.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tint)
    }
}

/** What the source URL answered: still loading, an image (cached for [AuthImage]), or a sheet's row block. */
private sealed interface SourceBody {
    data object Loading : SourceBody
    data object Image : SourceBody
    data class Sheet(val page: CatalogSheetPage) : SourceBody
}

/**
 * The source behind a product (side-by-side verification) — also the full-size family image.
 * Ledger 81: one raw GET, the Content-Type decides — a JPEG for a PDF upload (cached, drawn by
 * [AuthImage]); JSON `{sheet: true, header, rows}` for a spreadsheet upload → the row block as a
 * table that scrolls both ways, titled `sheetRowsTitle`.
 */
@Composable
fun SourcePageDialog(url: String, title: String, onDismiss: () -> Unit) {
    val body by produceState<SourceBody>(if (ImageCache.has(url)) SourceBody.Image else SourceBody.Loading, url) {
        if (value != SourceBody.Loading) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val r = Graph.api.catalogSourcePage(url)
                val b = r.body() ?: return@runCatching null
                val type = (b.contentType()?.toString() ?: r.headers()["Content-Type"]).orEmpty().lowercase()
                val bytes = b.use { it.bytes() }
                if (type.contains("json")) {
                    (WorkisJson.parseToJsonElement(bytes.decodeToString()) as? JsonObject)?.let(::decodeSheetPage)?.let { SourceBody.Sheet(it) }
                } else {
                    ImageCache.store(url, bytes); null
                }
            }.getOrNull() ?: SourceBody.Image
        }
    }
    val current = body
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(PaperWhite)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = PaperInk, fontWeight = FontWeight.SemiBold) }
                Text(
                    if (current is SourceBody.Sheet) stringResource(R.string.sheet_rows_title) else title,
                    fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = PaperInk, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            when (current) {
                SourceBody.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = PaperInk.copy(alpha = 0.4f))
                }
                SourceBody.Image -> Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)) {
                    AuthImage(url, Modifier.fillMaxWidth().aspectRatio(0.7f), corner = 0.dp)
                }
                is SourceBody.Sheet -> SheetRowsTable(current.page)
            }
        }
    }
}

/**
 * The sheet's row block: header semibold muted, cells mono 11 ink, one line each, a faint hairline
 * between rows; a column is as wide as its longest cell, capped at 160dp (the cell ellipsizes).
 */
@Composable
private fun SheetRowsTable(p: CatalogSheetPage) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val headStyle = TextStyle(fontFamily = WorkisSans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp).readingStep()
    val cellStyle = TextStyle(fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp).readingStep()
    val nCols = maxOf(p.header.size, p.rows.maxOfOrNull { it.size } ?: 0)
    val widths = remember(p, density, measurer) {
        (0 until nCols).map { c ->
            val head = p.header.getOrNull(c)?.let { measurer.measure(it, headStyle, maxLines = 1).size.width } ?: 0
            val cell = p.rows.maxOfOrNull { r -> r.getOrNull(c)?.takeIf { it.isNotEmpty() }?.let { measurer.measure(it, cellStyle, maxLines = 1).size.width } ?: 0 } ?: 0
            with(density) { maxOf(head, cell).toDp() + 2.dp }.coerceIn(24.dp, 160.dp)
        }
    }
    val muted = PaperInk.copy(alpha = 0.6f)
    val hairline = PaperInk.copy(alpha = 0.08f)
    @Composable
    fun line(cells: List<String>, header: Boolean) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .drawBehind { drawLine(hairline, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx()) }
                .padding(vertical = 6.dp),
        ) {
            for (c in 0 until nCols) {
                val text = cells.getOrNull(c).orEmpty()
                if (header) Text(text, fontFamily = WorkisSans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(widths[c]))
                else Text(text, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = PaperInk, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(widths[c]))
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (p.header.isNotEmpty()) line(p.header, header = true)
        p.rows.forEach { line(it, header = false) }
    }
}

/** Goods or a service (ledger 175) — "Yeni ürün" and a waiting product's preview. The caller owns the value:
 *  on the preview it is the server's, a tap only posts; the hint stands while a service is chosen. */
@Composable
internal fun KindPicker(service: Boolean, enabled: Boolean, onPick: (Boolean) -> Unit) {
    val colors = WorkisTheme.colors
    val kindLabel = stringResource(R.string.kind_label)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().semantics { contentDescription = kindLabel }) {
            listOf(false to R.string.kind_goods, true to R.string.kind_service).forEachIndexed { i, (v, label) ->
                SegmentedButton(
                    selected = service == v,
                    // the standing choice posts nothing
                    onClick = { if (v != service) onPick(v) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                    colors = SegmentedButtonDefaults.colors(activeContainerColor = colors.surface, activeContentColor = colors.ink, inactiveContainerColor = colors.canvas, inactiveContentColor = colors.muted),
                ) { Text(stringResource(label), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        if (service) Text(stringResource(R.string.kind_service_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewProductSheet(vm: CatalogViewModel, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var service by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(onDismissRequest = onClose, containerColor = colors.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.new_product), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink, modifier = Modifier.weight(1f))
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
                else TextButton(enabled = name.isNotBlank(), onClick = {
                    scope.launch {
                        busy = true
                        val e = vm.createFamily(name.trim(), brand, category, service)
                        busy = false
                        if (e == null) onClose() else errorText = e
                    }
                }) { Text(stringResource(R.string.create), color = if (name.isBlank()) colors.faint else colors.accentText, fontWeight = FontWeight.SemiBold) }
            }
            KindPicker(service, enabled = !busy) { service = it }
            FormSection(null) {
                FormRow("", name, { name = it }, {}, false, placeholder = stringResource(R.string.product_name), stacked = true)
                FormRow("", brand, { brand = it }, {}, false, placeholder = stringResource(R.string.brand_field), stacked = true)
                FormRow("", category, { category = it }, {}, false, placeholder = stringResource(R.string.category_field), stacked = true)
            }
            Text(errorText ?: stringResource(R.string.new_product_sub), fontSize = 12.sp, lineHeight = 16.sp, color = if (errorText == null) colors.faint else colors.danger)
        }
    }
}
