package ai.workis.jowi.ui.screens.partner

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.splitsTogether
import ai.workis.jowi.data.CarrierOption
import ai.workis.jowi.data.CarrierOptions
import ai.workis.jowi.data.DispatchBody
import ai.workis.jowi.data.OrderReadyBody
import ai.workis.jowi.data.OrderQuoting
import ai.workis.jowi.data.OrderBookAsk
import ai.workis.jowi.data.PartnerOrder
import ai.workis.jowi.data.ReviewBody
import ai.workis.jowi.data.ServiceLevelBody
import ai.workis.jowi.data.WORKIS_BASE_URL
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.orderedLevels
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.data.shortDate
import ai.workis.jowi.ui.components.ChangesWatch
import ai.workis.jowi.ui.components.FormRow
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.components.PaymentWebView
import ai.workis.jowi.ui.components.PdfViewerDialog
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.Beige
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import ai.workis.jowi.ui.theme.capitals

/**
 * Siparişler — one card per order per seat the firm holds (Django §5). The
 * client derives nothing: the escrow word, the terms badge and the contract
 * badge all arrive decided. A carrier card shows no amount at all (§7.1) —
 * never a zero.
 */
class OrdersViewModel : ViewModel() {
    var orders by mutableStateOf<List<PartnerOrder>?>(null)
        private set
    /** The buyer's lists in the quote stage (`GET orders/` `quoting[]`, 2026-10-03) — empty = no strip. */
    var quoting by mutableStateOf<List<OrderQuoting>>(emptyList())
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var note by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    /** 0 Aktif · 1 Tamamlananlar — kept here so it survives a visit to the stage. */
    var segment by mutableStateOf(0)
        private set
    private val lang get() = Graph.language.value

    val unreadTotal get() = orders.orEmpty().sumOf { it.unread ?: 0 }

    /**
     * Ledger 172: every order of the firm (`nActive` / `nDone`) — the cards stop at the newest 40
     * finished ones. Null on an older server: the cards are counted.
     */
    var nActive by mutableStateOf<Int?>(null)
        private set
    var nDone by mutableStateOf<Int?>(null)
        private set
    /** The Panel's Siparişler count (ledger 226): the orders still running — the server's `nActive`, else the cards not `done`. */
    val orderCount: Int? get() = ai.workis.jowi.data.activeOrderCount(nActive, orders)

    /** Tamamlananlar as rows (`orders/search/?tab=done`), and what a search found (no tab). */
    val doneBook = OrderBookPager("done", viewModelScope)
    val found = OrderBookPager(null, viewModelScope)
    /** The search that stands — empty = the segments; anything in it = the found rows only. */
    var ask by mutableStateOf(OrderBookAsk())
        private set
    /** The words in the field — sent only on submit, not per letter. */
    var typed by mutableStateOf("")
    /** Where the page stood when an order was opened from it — coming back keeps the place. */
    var scrollAt = 0

    fun selectSegment(i: Int) {
        segment = i
        if (i == 1 && !doneBook.loaded) doneBook.load(OrderBookAsk())
    }

    private fun standAsk(a: OrderBookAsk) {
        ask = a
        if (!a.isEmpty) found.load(a)
    }

    fun submitSearch() = standAsk(ask.copy(q = typed.trim()))

    /** The field's own ✕ (or an emptied field) clears the words at once; letters alone send nothing. */
    fun type(v: String) {
        typed = v
        if (v.isEmpty() && ask.q.isNotEmpty()) standAsk(ask.copy(q = ""))
    }

    /** Words typed and not yet sent go along with the filter. */
    fun applyFilters(a: OrderBookAsk) = standAsk(a.copy(q = typed.trim()))

    fun clearFilters() = standAsk(OrderBookAsk(q = ask.q))

    /** The firms and the sides come with any search answer; with no search yet, ask once. */
    fun readFilterChoices() { if (found.firms.isEmpty() && !found.loading) found.load(ask) }

    /** Opened from the Panel: no search left standing from an earlier visit. */
    fun fresh() { typed = ""; ask = OrderBookAsk(); scrollAt = 0 }

    /** Opened from Jowi's "Siparişlerde göster": the query's five fields fill the search and the filters. */
    fun openSearch(a: OrderBookAsk) { typed = a.q; scrollAt = 0; standAsk(a) }

    fun load() {
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.orders() }
            if (r != null) {
                orders = r.orders.orEmpty(); quoting = r.quoting.orEmpty(); nActive = r.nActive; nDone = r.nDone; loadError = null
            } else if (orders == null) loadError = err
        }
        if (segment == 1) doneBook.load(OrderBookAsk())
        if (!ask.isEmpty) found.load(ask)
    }

    /**
     * One door at a time. The sentence lands in this screen's note — or, when a
     * caller passes `onResult` (the stage screen), with that caller instead.
     */
    private fun act(onResult: ((Boolean, String?) -> Unit)? = null, block: suspend () -> Pair<Boolean, String?>) {
        if (busy) return
        busy = true
        if (onResult == null) note = null
        viewModelScope.launch {
            val (ok, msg) = block()
            busy = false
            if (onResult == null) note = msg else onResult(ok, msg)
            if (ok) load()
        }
    }

    /**
     * Ledger 71: a `paymentUrl` beside `success` = the money is NOT held yet — the
     * sentence lands as before, `onPayPage` opens the PSP's page, and the re-read
     * waits for that page to close (the caller re-reads then). Absent = today's door.
     */
    fun fund(id: String, onPayPage: (String) -> Unit, onResult: ((Boolean, String?) -> Unit)? = null) {
        if (busy) return
        busy = true
        if (onResult == null) note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.orderFund(id) }
            val ok = r?.success == true
            val msg = r?.error ?: r?.message ?: err
            val page = r?.paymentUrl?.takeIf { ok && it.isNotBlank() }
            busy = false
            if (page != null) {
                if (onResult == null) note = msg else onResult(false, msg) // false: the caller's re-read waits for the page
                onPayPage(page)
            } else {
                if (onResult == null) note = msg else onResult(ok, msg)
                if (ok) load()
            }
        }
    }

    /** "Faturayı öde" (ledger 91): the server's message (or its refusal) is the sentence; a yes re-reads. */
    fun payInvoice(invoiceId: String, onResult: ((Boolean, String?) -> Unit)? = null) = act(onResult) {
        val (r, err) = partnerCall(lang) { Graph.api.invoicePay(invoiceId) }
        (r?.success == true) to (r?.error ?: r?.message ?: err)
    }

    fun lineReceived(lineId: String) = act {
        val (r, err) = partnerCall(lang) { Graph.api.orderLineReceived(lineId) }
        (r?.success == true) to (r?.error ?: r?.message ?: err)
    }

    // the line doors Onaylar already calls — the stage's `lines` job posts to the same ones,
    // and the server drops the system line into the order's yazışma itself
    private suspend fun simple(call: suspend () -> ai.workis.jowi.data.SimpleResult): Pair<Boolean, String?> {
        val (r, err) = partnerCall(lang, call)
        return (r?.success == true) to (r?.error ?: r?.message ?: err)
    }

    /** `onAsk` gets the confirm reply's satisfaction ask (ledger 54) — the caller draws it right under the confirmation. */
    fun lineConfirm(
        lineId: String,
        onAsk: ((ai.workis.jowi.data.SatisfactionAsk) -> Unit)? = null,
        onResult: ((Boolean, String?) -> Unit)? = null,
    ) = act(onResult) {
        val (r, err) = partnerCall(lang) { Graph.api.lineConfirm(lineId) }
        if (r?.success == true) r.satisfaction?.takeIf { !it.lineId.isNullOrEmpty() }?.let { onAsk?.invoke(it) }
        (r?.success == true) to (r?.error ?: r?.message ?: err)
    }

    fun lineObjection(lineId: String, reason: String, onResult: ((Boolean, String?) -> Unit)? = null) =
        act(onResult) { simple { Graph.api.lineObjection(lineId, ai.workis.jowi.data.jsonBody("reason" to reason)) } }

    fun lineObjectionWithdraw(lineId: String, onResult: ((Boolean, String?) -> Unit)? = null) =
        act(onResult) { simple { Graph.api.lineObjectionWithdraw(lineId) } }

    /** The seller's hand-over mark (`canMark`, 2026-10-05) — the buyer confirms after it; 404 / 400 carry the sentence. */
    fun lineMarkDelivered(lineId: String, onResult: ((Boolean, String?) -> Unit)? = null) =
        act(onResult) { simple { Graph.api.lineMarkDelivered(lineId) } }

    /**
     * The dispatch doors answer without `success`: a 2xx is the yes and its
     * `message` the note; a refusal is the server's sentence, kept in the sheet.
     */
    private suspend fun door(call: suspend () -> ai.workis.jowi.data.OrderDoorResult): Pair<Boolean, String?> {
        val (r, err) = partnerCall(lang) { call() }
        val ok = r != null && r.success != false
        return ok to (if (ok) r?.message else (r?.error ?: r?.message ?: err))
    }

    /** One door at a time from a sheet; `onResult(ok, sentence)` — ok closes the sheet and reloads. */
    private fun sheetDoor(onResult: (Boolean, String?) -> Unit, call: suspend () -> ai.workis.jowi.data.OrderDoorResult) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            val (ok, msg) = door(call)
            busy = false
            if (ok) { note = msg; load() }
            onResult(ok, msg)
        }
    }

    /** Seller: "Kargoya teslim" on `readyDate` ('YYYY-MM-DD'). */
    fun ready(id: String, readyDate: String?, onResult: (Boolean, String?) -> Unit) =
        sheetDoor(onResult) { Graph.api.orderReady(id, OrderReadyBody(readyDate)) }

    /**
     * Since 2026-10-02 this no longer writes the level: it STATES the cargo term as
     * the buyer's proposal (the seller confirms; under a contract in force it is an
     * amendment). The reply `{success, fee, message}` — `message` is the note.
     */
    fun serviceLevel(id: String, level: String, onResult: (Boolean, String?) -> Unit) =
        sheetDoor(onResult) { Graph.api.orderServiceLevel(id, ServiceLevelBody(level)) }

    fun dispatch(id: String, carrierId: String, level: String, onResult: (Boolean, String?) -> Unit) =
        sheetDoor(onResult) { Graph.api.orderDispatch(id, DispatchBody(carrierId, level)) }

    suspend fun carrierOptions(id: String): Pair<CarrierOptions?, String?> =
        partnerCall(lang) { Graph.api.orderCarrierOptions(id) }

    /** `savedWord` is the catalogue's "Your rating was saved." — the caller reads it. */
    fun review(shipmentId: String, rating: Int, comment: String, savedWord: String) = act {
        val (r, err) = partnerCall(lang) { Graph.api.shipmentReview(shipmentId, ReviewBody(rating, comment.ifBlank { null })) }
        (r?.success == true) to (if (r?.success == true) (r.message ?: savedWord) else (r?.error ?: err))
    }
}

@Composable
fun OrdersScreen(
    vm: OrdersViewModel,
    onBack: () -> Unit,
    onThread: (PartnerOrder) -> Unit,
    onContract: (PartnerOrder) -> Unit,
    onStage: (PartnerOrder) -> Unit,
    /** A quote-stage row opens its list (the compare and "Onayla" stay there). */
    onList: (String) -> Unit = {},
    /** The card's "Cari" row: the order's `cariFirm` key as it came (ledger 112). */
    onCari: (String) -> Unit = {},
    /** A row of Tamamlananlar or of a search opens its order's stage (ledger 172). */
    onOrder: (String) -> Unit = {},
) {
    val colors = WorkisTheme.colors
    val canTrade by Graph.workspaces.canTrade.collectAsState()
    var buyAgain by remember { mutableStateOf<BuyAgainTarget?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    val scroll = rememberScrollState(vm.scrollAt)
    DisposableEffect(Unit) { onDispose { vm.scrollAt = scroll.value } }
    var reviewFor by remember { mutableStateOf<PartnerOrder?>(null) }
    var confirmFund by remember { mutableStateOf<PartnerOrder?>(null) }
    // ledger 71: the PSP's card page the fund door answered — closing it re-reads
    var payPage by remember { mutableStateOf<String?>(null) }
    var readyFor by remember { mutableStateOf<PartnerOrder?>(null) }
    var cargoFor by remember { mutableStateOf<PartnerOrder?>(null) }
    /** A token-walled PDF door: (title, url, file name). */
    var pdfDoor by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    val jowiCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        ai.workis.jowi.data.ScreenContext.setPage("orders") // Jowi's page (2026-09-19)
        // ledger 239: what THIS screen draws, for Jowi
        ai.workis.jowi.data.ScreenContext.set(
            ai.workis.jowi.data.TradeScreenLabels.SCREEN, ai.workis.jowi.data.jsonBody("view" to "list"),
            ai.workis.jowi.data.TradeScreenLabels.orders(jowiCtx::getString),
            title = jowiCtx.getString(R.string.orders_screen_title),
        )
        vm.load()
    }
    ConsoleSub(stringResource(R.string.orders_screen_title), onBack, trailing = {
        if (vm.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
    }, onRefresh = { vm.load() }) {
        val orders = vm.orders
        Column(Modifier.fillMaxSize().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          // ledger 172: the search on top — sent on submit; the filters stay reachable beside it
          OrderSearchRow(vm, onFilters = { vm.readFilterChoices(); showFilters = true })
          if (!vm.ask.isEmpty) {
            // a search or a filter stands: the segments and the quote strip leave
            ChangesWatch("orders") { vm.load() }
            NoteBand(vm.note)
            FoundRows(vm, canTrade, onOrder) { buyAgain = it }
            Spacer(Modifier.height(30.dp))
          } else when {
            orders == null && vm.loadError != null -> Text(vm.loadError.orEmpty(), fontSize = 13.sp, color = colors.danger)
            orders == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // the other party moved an order (`changes/`, 2026-10-03), or a quote arrived on
                // a list in the quote stage (the strip) — one watcher, one re-read
                ChangesWatch("orders", "quotes") { vm.load() }
                NoteBand(vm.note)
                if (vm.quoting.isNotEmpty()) QuotingStrip(vm.quoting, onList)
                if (orders.isEmpty()) Text(stringResource(R.string.orders_empty), fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(4.dp))
                else {
                    // Aktif / Tamamlananlar — the split is the server's `done` (an older
                    // server sends none: every order then reads as active); the counts are
                    // `nActive` / `nDone` (ledger 172 — the cards stop at the newest 40 finished)
                    val doneCount = orders.count { it.done == true }
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf(
                            stringResource(R.string.order_seg_active) + " (${vm.nActive ?: (orders.size - doneCount)})",
                            stringResource(R.string.order_seg_done) + " (${vm.nDone ?: doneCount})",
                        ).forEachIndexed { i, label ->
                            SegmentedButton(
                                selected = vm.segment == i, onClick = { vm.selectSegment(i) },
                                shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = colors.surface, activeContentColor = colors.ink,
                                    inactiveContainerColor = colors.canvas, inactiveContentColor = colors.muted,
                                ),
                            ) { Text(label, fontSize = 13.sp) }
                        }
                    }
                }
                // the parts of one quote split by currency stand together (`split.orderIds`);
                // Tamamlananlar is a list of rows (ledger 172), "Aktif" keeps its cards
                val shown = if (vm.segment == 1) emptyList() else splitsTogether(orders.filter { it.done != true })
                if (orders.isNotEmpty() && vm.segment == 1) {
                    OrderBookList(vm.doneBook, stringResource(R.string.order_done_empty), canTrade, onOrder) { buyAgain = it }
                } else if (orders.isNotEmpty() && shown.isEmpty()) {
                    Text(stringResource(R.string.order_active_empty), fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(4.dp))
                }
                shown.forEach { o ->
                    // "Bölüm 1/2 · EUR" over each part of a split quote
                    OrderPartLabel(o, Modifier.padding(start = 4.dp, top = 4.dp))
                    OrderCard(
                        o, vm,
                        onStage = { onStage(o) },
                        onThread = { onThread(o) },
                        onContract = { onContract(o) },
                        onCari = onCari,
                        onFund = { confirmFund = o },
                        onReview = { reviewFor = o },
                        onReady = { readyFor = o },
                        onCargo = { cargoFor = o },
                        onPdf = { pdfDoor = it },
                    )
                }
                Spacer(Modifier.height(30.dp))
            }
          }
        }
    }
    if (showFilters) OrderFilterSheet(vm.found, vm.ask, onApply = { vm.applyFilters(it) }) { showFilters = false }
    buyAgain?.let { t -> BuyAgainSheet(t, onOpenList = onList, onOrdered = { vm.load() }) { buyAgain = null } }
    confirmFund?.let { o ->
        ConfirmDialog(stringResource(R.string.order_fund), fundQuestion(o), destructive = false, onDismiss = { confirmFund = null }) {
            o.id?.let { vm.fund(it, onPayPage = { u -> payPage = u }) }
        }
    }
    reviewFor?.let { o -> ReviewSheet(o, vm) { reviewFor = null } }
    readyFor?.let { o -> ReadySheet(o, vm.busy, sellerDelivers = o.deliveryMode == "satici_teslim", onReady = { day, done -> o.id?.let { vm.ready(it, day, done) } }) { readyFor = null } }
    cargoFor?.let { o -> CargoLevelSheet(o, vm) { cargoFor = null } }
    pdfDoor?.let { (title, url, file) -> PdfViewerDialog(title, url = url, fileName = file) { pdfDoor = null } }
    payPage?.let { u -> PaymentWebView(u) { payPage = null; vm.load() } }
}

/** The search field (sent on submit) and the filter button beside it — both stay while a search stands. */
@Composable
private fun OrderSearchRow(vm: OrdersViewModel, onFilters: () -> Unit) {
    val colors = WorkisTheme.colors
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        ai.workis.jowi.ui.components.OutlinedTextField(
            value = vm.typed, onValueChange = { vm.type(it) }, singleLine = true,
            placeholder = { Text(stringResource(R.string.ob_search_prompt), color = colors.faint, fontSize = 14.sp, maxLines = 1) },
            leadingIcon = { Icon(WorkisIcons.Search, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (vm.found.loading && !vm.ask.isEmpty) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.faint)
                else if (vm.typed.isNotEmpty()) Icon(
                    Icons.Filled.Close, contentDescription = stringResource(R.string.ob_clear), tint = colors.faint,
                    modifier = Modifier.size(18.dp).clickable { vm.type("") },
                )
            },
            shape = RoundedCornerShape(30.dp),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
                focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = Kiremit500,
            ),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { vm.submitSearch(); focus.clearFocus() }),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        val on = vm.ask.hasFilters
        androidx.compose.material3.IconButton(onClick = onFilters) {
            Box {
                Icon(WorkisIcons.Filter, contentDescription = stringResource(R.string.ob_filters), tint = if (on) colors.accentText else colors.muted, modifier = Modifier.size(24.dp))
                // a filter in force: a dot beside the icon, and the "clear filter" line under the count
                if (on) Box(Modifier.align(Alignment.TopEnd).size(7.dp).background(Kiremit500, CircleShape))
            }
        }
    }
}

/** What a search found: one line with the count (by `mode`), the rows, "clear filter" while one stands. */
@Composable
private fun FoundRows(vm: OrdersViewModel, canTrade: Boolean, onOrder: (String) -> Unit, onBuyAgain: (BuyAgainTarget) -> Unit) {
    val colors = WorkisTheme.colors
    val book = vm.found
    val clear = @Composable {
        Text(
            stringResource(R.string.clear_filter), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText,
            modifier = Modifier.clickable { vm.clearFilters() }.padding(horizontal = 4.dp, vertical = 4.dp),
        )
    }
    if (book.loaded && book.error == null && book.rows.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                WorkisMoney.count(book.total) + " " + stringResource(if (book.mode == "items") R.string.ob_found_items else R.string.ob_found_orders),
                fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (vm.ask.hasFilters) clear()
        }
    }
    OrderBookList(book, stringResource(R.string.ob_nothing), canTrade, onOrder, onBuyAgain)
    if (vm.ask.hasFilters && book.loaded && book.rows.isEmpty()) clear()
}

/**
 * Teklif aşaması — the buyer's lists with requests out, above the active orders. The
 * strip only pulls the buyer to the list; compare and "Onayla" stay there. The counts
 * as sent; `badge` (new quotes + unread quote-stage yazışma) as a number, never a dot.
 */
@Composable
private fun QuotingStrip(rows: List<OrderQuoting>, onList: (String) -> Unit) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow(stringResource(R.string.orders_quoting_title).capitals())
        SurfaceCard {
            val came = stringResource(R.string.quoting_came)
            val waiting = stringResource(R.string.quoting_waiting)
            rows.forEachIndexed { i, q ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable(enabled = !q.listId.isNullOrEmpty()) { q.listId?.let(onList) }
                        .padding(vertical = 4.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            q.title.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.ink,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${q.nQuoted ?: 0} / ${q.nInvited ?: 0} $came · ${q.nPending ?: 0} $waiting",
                            fontSize = 13.sp, color = colors.muted,
                        )
                    }
                    (q.badge ?: 0).takeIf { it > 0 }?.let {
                        Badge(containerColor = Kiremit500, contentColor = OnKiremitFill) { Text("$it", fontSize = 10.sp) }
                        Spacer(Modifier.width(6.dp))
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderCard(
    o: PartnerOrder,
    vm: OrdersViewModel,
    onStage: () -> Unit,
    onThread: () -> Unit,
    onContract: () -> Unit,
    onCari: (String) -> Unit,
    onFund: () -> Unit,
    onReview: () -> Unit,
    onReady: () -> Unit,
    onCargo: () -> Unit,
    onPdf: (Triple<String, String, String>) -> Unit,
) {
    val colors = WorkisTheme.colors
    SurfaceCard {
        Row(verticalAlignment = Alignment.Top) {
            // the title row is the door to the order's stage (2026-10-02)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).clickable(enabled = !o.id.isNullOrEmpty(), onClick = onStage),
            ) {
                Column(Modifier.weight(1f, fill = false)) {
                    Text(o.po.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
                    Text(
                        stringResource(
                            when (o.role) {
                                "seller" -> R.string.order_role_seller
                                "carrier" -> R.string.order_role_carrier
                                else -> R.string.order_role_buyer
                            },
                        ) + (o.at?.let(WorkisClock::day)?.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""),
                        fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.order_stage_title),
                    tint = colors.faint, modifier = Modifier.size(18.dp),
                )
            }
            // a carrier card carries no amount at all — never a zero
            if (o.isCarrier) {
                Text(stringResource(R.string.order_no_money_for_carrier), fontSize = 11.sp, lineHeight = 15.sp, color = colors.faint, modifier = Modifier.weight(1f))
            } else {
                Text(WorkisMoney.text(o.total, o.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
            }
        }
        // the server's VAT and cargo sentences under the total (ledger 91) — never on a carrier card
        // the part label stands over the card here (the parts of one quote are neighbours)
        if (!o.isCarrier) OrderMoneyWords(o, part = false)
        // the payment word is a legal fact and is NEVER cut: it takes its own
        // line under the amount rather than an ellipsis beside it (seen on a
        // narrow screen as "Güvenceli ödeme yok (açık hes…", 2026-09-19)
        if (!o.isCarrier) {
            o.escrowLabel?.takeIf { it.isNotEmpty() }?.let {
                Text(
                    it,
                    fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp,
                    color = colors.muted, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        // the parties, as the server names them
        Text(
            listOfNotNull(
                o.buyer?.short?.takeIf { it.isNotEmpty() },
                o.seller?.short?.takeIf { it.isNotEmpty() },
                o.shipment?.carrier?.short?.takeIf { it.isNotEmpty() },
            ).joinToString(" → "),
            fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        OrderOriginLine(o)
        // a phone order: the buyer's right / the seller's record and message (ledger 310)
        PhoneCardBlock(o) { vm.load() }
        OrderNoteRows(o)
        // one order card, as the web's (2026-09-30): how it ships, how many lines
        val mode = o.deliveryMode?.takeIf { it.isNotEmpty() }
        val nLines = o.nLines ?: 0
        // side by side when both fit whole, else one under the other (ledger 57)
        if (mode != null || nLines > 0) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                mode?.let { dm ->
                    WorkisChip(
                        ChipSpec(
                            WorkisIcons.ShippingBox,
                            listOfNotNull(
                                stringResource(if (dm == "satici_teslim") R.string.delivery_seller else R.string.delivery_workis),
                                o.serviceLevel?.takeIf { it.isNotEmpty() }?.let { cargoLevelWord(it) },
                            ).joinToString(" · "),
                            colors.muted,
                        ),
                    )
                }
                if (nLines > 0) WorkisChip(ChipSpec(WorkisIcons.Checklist, "$nLines " + stringResource(R.string.order_lines_word), colors.muted))
            }
        }
        o.shipment?.let { s ->
            // `promised` is the agreed delivery date (18:00 that day, 2026-10-02) — drawn as sent
            Text(
                listOfNotNull(
                    s.statusLabel?.takeIf { it.isNotEmpty() },
                    s.promised?.let(WorkisClock::day)?.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.order_promised) + " $it" },
                    s.trackingNo?.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.order_tracking) + " $it" },
                ).joinToString(" · "),
                fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp, color = colors.faint,
            )
            // who carries it (ledger 187): plate · vehicle · the driver's name; the phone arrives
            // for the buyer only, between the pickup and the delivery — the dialler, no permission
            s.driver?.let { d -> d.line?.let { line -> OrderDriverLines(d, line) } }
            // the receiver's delivery code (Senaryo 4.25), read to the carrier at
            // the door — it arrives on the receiver's card only, so it is drawn
            // wherever it arrives and never derived
            s.code?.let { code -> DeliveryCodeRow(code, Modifier.padding(top = 2.dp)) }
        }
        // the virtual supplier's lines (an off-platform order's, buyer only) — "Teslim aldım" per
        // line, drawn ONLY while the server opens it (`canReceive`, ledger 174); `received` draws the tick
        o.vlines.orEmpty().forEach { l ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(
                    listOfNotNull(l.label, l.qty?.let { "× ${WorkisMoney.qty(it)}" }).joinToString(" "),
                    fontSize = 13.sp, color = colors.ink, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (l.received == true) {
                    Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                } else if (l.canReceive == true) {
                    Text(
                        stringResource(R.string.order_line_received), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.accentText,
                        modifier = Modifier.clickable(enabled = !vm.busy) { l.id?.let { vm.lineReceived(it) } },
                    )
                }
            }
        }
        // where the order stands (the server's walk) and THE one sentence under it
        o.steps?.takeIf { it.isNotEmpty() }?.let { OrderWalk(it) }
        // the band is the door to the order's page, where the step's own doors live
        o.next?.let { OrderNextLine(it, onOpen = onStage.takeIf { !o.id.isNullOrEmpty() }) }
        // why a step is not on offer — the server's sentences stay INSIDE the card, above the rows
        if (o.canReady != true) o.readyHint?.takeIf { it.isNotEmpty() }?.let {
            Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
        }
        // Ledger 276: the seat's links and the doors are ONE group of identical rows — the links first, then
        // Yazışma / Sözleşme / Cari — parted by a hairline that starts at the text's leading edge.
        val rows = mutableListOf<@Composable () -> Unit>()
        // Seller: "Kargoya teslim" opens the job to the carrier pool — ONLY on the server's `canReady`
        if (o.canReady == true) rows += {
            // ledger 234: the seller delivers itself — no carrier is called, the step only tells the buyer
            CardDoorRow(WorkisIcons.ShippingBox, stringResource(if (o.deliveryMode == "satici_teslim") R.string.order_ready_seller else R.string.order_ready_action), enabled = !vm.busy, onClick = onReady)
        }
        // Buyer: the cargo level (and the manual carrier pick) until dispatch starts
        if (o.canPickCargo == true) rows += {
            CardDoorRow(WorkisIcons.Clock, stringResource(R.string.cargo_level_action), enabled = !vm.busy, onClick = onCargo)
        }
        val poTitle = stringResource(R.string.order_po_form_pdf)
        if (o.poPdf == true && !o.id.isNullOrEmpty()) rows += {
            CardDoorRow(WorkisIcons.DocText, poTitle) {
                onPdf(Triple(poTitle, WORKIS_BASE_URL + "workis/orders/${o.id}/po-pdf/", (o.po?.takeIf { it.isNotEmpty() } ?: "siparis") + ".pdf"))
            }
        }
        // The label: the seller prints it, the buyer may read it. The carrier's
        // own labels live on its Kargo screen, so its card skips the door.
        val labelTitle = stringResource(R.string.shipment_label_pdf)
        val shipmentId = o.shipment?.id?.takeIf { it.isNotEmpty() }
        if (!o.isCarrier && shipmentId != null) rows += {
            CardDoorRow(WorkisIcons.Printer, labelTitle) {
                onPdf(Triple(labelTitle, WORKIS_BASE_URL + "workis/shipments/$shipmentId/label/", (o.shipment.number?.takeIf { it.isNotEmpty() } ?: "etiket") + ".pdf"))
            }
        }
        if (o.canReview == true && o.myRating == null && o.shipment?.id != null) rows += {
            CardDoorRow(Icons.Outlined.Star, stringResource(R.string.order_rate_carrier), onClick = onReview)
        }
        // Each state stands under the door it belongs to — the unread count on
        // the correspondence row, the terms under it, the contract's standing
        // under its own row. In the card's corner they said nothing about
        // where to go (user finding, 2026-09-19).
        rows += {
            // unread is a NOTICE, not an error: a bare Badge takes the scheme's
            // error red (and an `onError` the chart never maps). The mark colour
            // carries it, with the AA pairing the ramp prescribes.
            CardDoorRow(WorkisIcons.Bubble, stringResource(R.string.thread_open), badge = o.unread ?: 0, onClick = onThread)
            o.terms?.let { t ->
                val ok = t.ok ?: 0
                val total = t.total ?: 0
                // the ONE term asked of this seat now ("Teslim tarihi · 2/7 · belirtin"),
                // else "5/7 koşul kesinleşti" — settled / total, in words
                val asked = currentTermLine(t.current)
                DoorStateLine(
                    asked ?: ("$ok/$total " + stringResource(R.string.order_terms_settled)),
                    if (asked == null && total > 0 && ok >= total) SuccessGreen else Beige,
                )
            }
        }
        // the contract door carries its own standing; a carrier signs nothing
        if (!o.isCarrier) rows += {
            CardDoorRow(WorkisIcons.DocText, stringResource(R.string.contract_open), onClick = onContract)
            val c = o.contract
            DoorStateLine(
                when {
                    c == null -> stringResource(R.string.order_contract_after_terms)
                    c.status == "accepted" -> stringResource(R.string.order_contract_accepted)
                    else -> stringResource(R.string.order_contract_draft) + " · v${c.version ?: 1}"
                },
                if (c?.status == "accepted") SuccessGreen else colors.faint,
            )
        }
        // this firm's current account with the other firm of the order (`cariFirm`,
        // ledger 112) — drawn only when the server names one; the key goes back as it came
        o.cariFirm?.takeIf { it.isNotEmpty() }?.let { firm ->
            rows += {
                CardDoorRow(WorkisIcons.CreditCard, stringResource(R.string.cari_title)) { onCari(firm) }
                (if (o.role == "buyer") o.seller?.short else o.buyer?.short)?.takeIf { it.isNotEmpty() }?.let { DoorStateLine(it, colors.faint) }
            }
        }
        Column {
            rows.forEachIndexed { i, row ->
                if (i > 0) Box(Modifier.padding(start = 24.dp).fillMaxWidth().height(1.dp).background(colors.border))
                row()
            }
        }
        // why the block is not on offer — the server's sentence, never ours
        o.fundHint?.takeIf { it.isNotEmpty() }?.let {
            Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
        }
        // the one tinted action a card may carry: escrow the total. The settled
        // payment term decides, not the escrow word — a missing flag is a shut
        // door (a vade order was offering "Ödemeyi blokla" on 2026-09-19).
        if (o.canFund == true && !o.isCarrier) {
            androidx.compose.material3.Button(
                onClick = onFund,
                enabled = !vm.busy,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.order_fund), fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

/** 1–5 stars and an optional comment — the buyer or the seller rates once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewSheet(order: PartnerOrder, vm: OrdersViewModel, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    var rating by remember { mutableStateOf(5) }
    var comment by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onClose, containerColor = colors.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.order_rate_carrier), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink, modifier = Modifier.weight(1f))
                val savedWord = stringResource(R.string.order_rating_saved)
                TextButton(onClick = {
                    order.shipment?.id?.let { vm.review(it, rating, comment, savedWord) }
                    onClose()
                }) { Text(stringResource(R.string.done), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { n ->
                    Text(
                        if (n <= rating) "★" else "☆",
                        fontSize = 28.sp, color = if (n <= rating) Beige else colors.faint,
                        modifier = Modifier.clickable { rating = n }.padding(horizontal = 2.dp),
                    )
                }
            }
            FormSection(null) {
                FormRow("", comment, { comment = it }, {}, false, placeholder = stringResource(R.string.order_comment), stacked = true, minLines = 2, maxLines = 5, keyboardType = KeyboardType.Text)
            }
        }
    }
}

/** The state a door carries, under its row at the text's leading edge (one line). */
@Composable
private fun DoorStateLine(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = color,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 24.dp, bottom = 6.dp),
    )
}

/**
 * A door of the orders card (ledger 274): the quotes page's row (ledger 265) — accent icon, 14 medium ink, a chevron at
 * the far end, 6dp above and below. The seat's steps, the documents and Yazışma / Sözleşme / Cari are all this row.
 */
@Composable
private fun CardDoorRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, enabled: Boolean = true, badge: Int = 0, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
        if (badge > 0) {
            Badge(containerColor = Kiremit500, contentColor = OnKiremitFill) { Text("$badge", fontSize = 10.sp) }
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp))
    }
}

/** A small accent link (sheets, the order's page) — the orders CARD draws [CardDoorRow] instead. */
@Composable
internal fun OrderDoorRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick)) {
        Icon(icon, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.accentText)
    }
}

/** The service-level code in words (`shipping.SERVICE_LABELS`); an unknown code as the server sent it. */
@Composable
private fun cargoLevelWord(code: String): String = when (code) {
    "acil45" -> stringResource(R.string.cargo_level_acil45)
    "ayni_gun" -> stringResource(R.string.cargo_level_ayni_gun)
    "ertesi_gun" -> stringResource(R.string.cargo_level_ertesi_gun)
    else -> code
}

/** The sheet's title row: the title, then a spinner while a door is in flight. */
@Composable
private fun SheetTitle(title: String, busy: Boolean, trailing: @Composable () -> Unit = {}) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink, modifier = Modifier.weight(1f))
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500) else trailing()
    }
}

/**
 * Seller: "Kargoya teslim" — the ready day (today … +30 days), then the job
 * opens to the carrier pool. The reply's `message` becomes the screen note; a
 * refusal stays in the sheet in the server's words. From the stage's `ready`
 * job (2026-10-02) it also carries the agreed delivery date, the last day the
 * goods can be handed to cargo and still arrive on it, and whether that passed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadySheet(
    order: PartnerOrder,
    busy: Boolean,
    deliveryDate: String? = null,
    handover: String? = null,
    handoverOk: Boolean? = null,
    /** Ledger 234: the seller delivers the goods itself — no ready day, no hand-over rows, no carrier hint; the body is empty. */
    sellerDelivers: Boolean = false,
    /** ('YYYY-MM-DD' | null for a seller-delivered order, result) — the door; `result(ok, sentence)` closes the sheet on ok. */
    onReady: (String?, (Boolean, String?) -> Unit) -> Unit,
    onClose: () -> Unit,
) {
    val colors = WorkisTheme.colors
    val today = remember { LocalDate.now() }
    val last = remember { today.plusDays(30) }
    var day by remember { mutableStateOf(today) }
    var picking by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val failWord = stringResource(R.string.st_error)
    ModalBottomSheet(onDismissRequest = onClose, containerColor = colors.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SheetTitle(stringResource(if (sellerDelivers) R.string.order_ready_seller_title else R.string.order_ready_action), busy) {
                TextButton(onClick = {
                    if (order.id == null) return@TextButton
                    errorText = null
                    // 'YYYY-MM-DD', the calendar day as picked
                    onReady(if (sellerDelivers) null else day.toString()) { ok, msg -> if (ok) onClose() else errorText = msg ?: failWord }
                }) { Text(stringResource(if (sellerDelivers) R.string.order_ready_seller_confirm else R.string.order_ready_action), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            }
            Text(order.po.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
            if (sellerDelivers) FormSection(null) {
                Text(stringResource(R.string.delivery_seller), fontSize = 14.sp, color = colors.ink, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp))
            } else FormSection(null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) { picking = true }.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Icon(WorkisIcons.Calendar, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.order_ready_date), fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                    Text(WorkisClock.day(day.toString()), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.accentText)
                }
                deliveryDate?.takeIf { it.isNotEmpty() }?.let {
                    StageFact(stringResource(R.string.stage_delivery_date), WorkisClock.day(it), Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                }
                handover?.takeIf { it.isNotEmpty() }?.let {
                    StageFact(stringResource(R.string.stage_handover), WorkisClock.day(it), Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                }
            }
            if (!sellerDelivers && !handover.isNullOrEmpty() && handoverOk == false) HandoverLate()
            if (!sellerDelivers) Text(stringResource(R.string.order_ready_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
            errorText?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
        }
    }
    if (picking) {
        // the picker speaks UTC midnights; the day is a calendar day, so UTC both ways
        val state = rememberDatePickerState(
            initialSelectedDateMillis = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !d.isBefore(today) && !d.isAfter(last)
                }
                override fun isSelectableYear(year: Int): Boolean = year in today.year..last.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { day = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    picking = false
                }) { Text(stringResource(R.string.done), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
        ) { DatePicker(state) }
    }
}

/**
 * Buyer: the cargo level (`service-level/`) from the platform tariff, and —
 * the fallback path, secondary — the carrier picked by hand (`dispatch/`).
 * Money is neutral here: fees in mono ink (a JSON number → WorkisMoney), no
 * coloured control. A refusal stays in the sheet in the server's words.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CargoLevelSheet(order: PartnerOrder, vm: OrdersViewModel, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    var data by remember { mutableStateOf<CarrierOptions?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var manualOpen by remember { mutableStateOf(false) }
    var carrierId by remember { mutableStateOf<String?>(null) }
    var manualLevel by remember { mutableStateOf("") }
    val failWord = stringResource(R.string.st_error)
    val id = order.id.orEmpty()
    LaunchedEffect(id) {
        val (r, err) = vm.carrierOptions(id)
        if (r != null) data = r else loadError = err ?: failWord
    }
    val done: (Boolean, String?) -> Unit = { ok, msg -> if (ok) onClose() else errorText = msg ?: failWord }

    ModalBottomSheet(onDismissRequest = onClose, containerColor = colors.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTitle(stringResource(R.string.cargo_level_action), vm.busy)
            val d = data
            when {
                d != null -> {
                    Text(
                        "${d.pickupDistrict?.takeIf { it.isNotEmpty() } ?: "—"} → ${d.dropoffDistrict?.takeIf { it.isNotEmpty() } ?: "—"}",
                        fontSize = 14.sp, color = colors.ink,
                    )
                    errorText?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
                    // the tariff: the first option that states a level carries it
                    val options = d.options.orEmpty()
                    val seen = linkedMapOf<String, Pair<Double, String?>>()
                    options.forEach { o -> o.fees.forEach { (k, v) -> if (k !in seen) seen[k] = v to o.currency } }
                    FormSection(stringResource(R.string.cargo_levels_header)) {
                        if (seen.isEmpty()) {
                            Text(stringResource(R.string.cargo_no_carriers), fontSize = 13.sp, color = colors.muted, modifier = Modifier.padding(14.dp))
                        }
                        orderedLevels(seen.keys).forEach { code ->
                            val (fee, cur) = seen.getValue(code)
                            LevelRow(cargoLevelWord(code), WorkisMoney.text(fee, cur), current = order.serviceLevel == code, enabled = !vm.busy) {
                                errorText = null
                                vm.serviceLevel(id, code, done)
                            }
                        }
                    }
                    Text(stringResource(R.string.cargo_levels_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
                    if (options.isNotEmpty()) {
                        FormSection(stringResource(R.string.cargo_carriers_header)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable { manualOpen = !manualOpen }.padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(stringResource(R.string.cargo_pick_carrier), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
                                Text(if (manualOpen) "▴" else "▾", fontSize = 13.sp, color = colors.faint)
                            }
                            if (manualOpen) {
                                options.forEach { o ->
                                    CarrierRow(o, picked = carrierId != null && carrierId == o.carrierId) {
                                        carrierId = o.carrierId; manualLevel = ""
                                    }
                                }
                                val chosen = options.firstOrNull { carrierId != null && it.carrierId == carrierId }
                                val fees = chosen?.fees.orEmpty()
                                if (chosen != null && fees.isNotEmpty()) {
                                    orderedLevels(fees.keys).forEach { code ->
                                        LevelRow(
                                            cargoLevelWord(code), WorkisMoney.text(fees.getValue(code), chosen.currency),
                                            current = manualLevel == code, enabled = !vm.busy,
                                        ) { manualLevel = code }
                                    }
                                    TextButton(
                                        onClick = {
                                            val cid = carrierId ?: return@TextButton
                                            errorText = null
                                            vm.dispatch(id, cid, manualLevel, done)
                                        },
                                        enabled = manualLevel.isNotEmpty() && !vm.busy,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    ) {
                                        Text(
                                            stringResource(R.string.cargo_dispatch_action), fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                            color = if (manualLevel.isNotEmpty() && !vm.busy) colors.accentText else colors.faint,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                loadError != null -> Text(loadError.orEmpty(), fontSize = 13.sp, color = colors.danger)
                else -> Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
                }
            }
        }
    }
}

/** A tariff row: level words · fee in mono ink · a check on the one in force (a glyph, not a colour). */
@Composable
private fun LevelRow(word: String, fee: String, current: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(word, fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
        Text(fee, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
        if (current) {
            Spacer(Modifier.width(8.dp))
            Icon(WorkisIcons.Check, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
        }
    }
}

/** short · city · rating · n reviews — the carrier as the buyer picks it. */
@Composable
private fun CarrierRow(o: CarrierOption, picked: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(o.short?.takeIf { it.isNotEmpty() } ?: "—", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink)
            val rating = o.rating?.let { "★ " + String.format(java.util.Locale.ROOT, "%.1f", it) + " · ${o.nReviews ?: 0} " + stringResource(R.string.cargo_reviews_word) }
            val line = listOfNotNull(o.city?.takeIf { it.isNotEmpty() }, rating).joinToString(" · ")
            if (line.isNotEmpty()) Text(line, fontSize = 12.sp, color = colors.muted)
        }
        if (picked) Icon(WorkisIcons.Check, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
    }
}

/**
 * Ledger 79 (2026-10-29): the buyer's note to the seller (both seats) and, on the buyer's own
 * seat, the decision as recorded at the award — the written record, never edited. The server
 * leaves `decisionNote` empty for the seller and the carrier, so it is drawn whenever present.
 */
/**
 * Ledger 306: where the order came from, the server's words under the number / parties — muted, nothing for a plain
 * request. With `onSource` (the order's page) and a `sourceOrder`, the line is the door to that order.
 */
@Composable
internal fun OrderOriginLine(o: PartnerOrder, onSource: ((String) -> Unit)? = null) {
    val colors = WorkisTheme.colors
    val origin = o.origin ?: return
    val text = origin.text.takeIf { it.isNotEmpty() } ?: return
    val source = origin.sourceOrder?.takeIf { onSource != null }
    if (source == null) { Text(text, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted); return }
    Row(Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button) { onSource?.invoke(source.id) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, modifier = Modifier.weight(1f, fill = false))
        Spacer(Modifier.width(4.dp))
        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun OrderNoteRows(o: PartnerOrder) {
    val colors = WorkisTheme.colors
    o.sellerNote?.trim()?.takeIf { it.isNotEmpty() }?.let {
        OrderNoteRow(WorkisIcons.Bubble, stringResource(R.string.buyer_note_label) + ": " + it, colors.muted)
    }
    o.decisionNote?.trim()?.takeIf { it.isNotEmpty() }?.let {
        OrderNoteRow(WorkisIcons.Check, stringResource(R.string.decision_note_label) + ": " + it, colors.faint)
    }
}

@Composable
private fun OrderNoteRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.padding(top = 1.dp).size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 12.sp, lineHeight = 16.sp, color = color)
    }
}

/** Ledger 187: "plate · vehicle · name" with a truck, and "Sürücüyü ara · number" when `phone` arrives. */
@Composable
private fun OrderDriverLines(d: ai.workis.jowi.data.OrderDriver, line: String) {
    val colors = WorkisTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val label = stringResource(R.string.order_driver)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 2.dp).semantics(mergeDescendants = true) { contentDescription = "$label: $line" },
    ) {
        Icon(WorkisIcons.Truck, contentDescription = null, tint = colors.muted, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(line, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.ink)
    }
    val phone = d.phone?.takeIf { it.isNotEmpty() } ?: return
    val number = d.dialable ?: return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clickable {
                runCatching {
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:$number")))
                }
            }
            .padding(vertical = 4.dp),
    ) {
        Icon(WorkisIcons.Phone, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.order_driver_call), fontSize = 13.sp, color = colors.accentText)
        Text(" · ", fontSize = 13.sp, color = colors.faint)
        Text(phone, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.accentText)
    }
}

/**
 * The receiver's delivery code — key icon · "Teslim kodu" · the digits in mono, selectable. ONE row
 * for the orders card and the order page (ledger 225: size 20 there, under the `cargo` step).
 * Ledger 271: a round QR door at its end — the second way to hand the code over.
 */
@Composable
internal fun DeliveryCodeRow(code: String, modifier: Modifier = Modifier, size: Int = 15) {
    val colors = WorkisTheme.colors
    var showing by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(WorkisIcons.Key, contentDescription = null, tint = colors.muted, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.order_delivery_code) + ":", fontSize = 12.sp, color = colors.muted)
        Spacer(Modifier.width(6.dp))
        SelectionContainer {
            // ledger 230: Plex Mono's digits look like the sans's — medium weight and wide spacing make it read as a code
            Text(code, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = size.sp, letterSpacing = (if (size >= 20) 4 else 2).sp, color = colors.ink)
        }
        Spacer(Modifier.weight(1f))
        androidx.compose.material3.IconButton(onClick = { showing = true }, modifier = Modifier.size(40.dp).border(1.dp, colors.border, CircleShape)) {
            Icon(WorkisIcons.Qr, contentDescription = stringResource(R.string.delivery_code_show_qr), tint = colors.ink, modifier = Modifier.size(19.dp))
        }
    }
    if (showing) DeliveryCodeSheet(code) { showing = false }
}

/**
 * The receiver's delivery code, large (ledger 271): a QR for the carrier's camera and the six digits to say
 * aloud. The QR holds the six digits and NOTHING else — typed or scanned, the carrier's phone sends the same
 * thing to the same door. The paper is white in both themes (a camera reads it) and the window is at full
 * brightness while the sheet stands.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeliveryCodeSheet(code: String, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    val qr = remember(code) { ai.workis.jowi.ui.screens.qrBitmap(code) }
    val title = stringResource(R.string.delivery_code_title)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colors.surface) {
        ai.workis.jowi.ui.screens.FullBrightness()
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink)
            Column(
                Modifier.fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(20.dp))
                    .border(1.dp, androidx.compose.ui.graphics.Color(0x14000000), RoundedCornerShape(20.dp))
                    .padding(vertical = 26.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (qr != null) androidx.compose.foundation.Image(
                    qr, contentDescription = title,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.None, // crisp modules, no smoothing
                    modifier = Modifier.size(220.dp),
                )
                SelectionContainer {
                    Text(
                        ai.workis.jowi.data.DeliveryCode.spaced(code), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 40.sp,
                        letterSpacing = 4.sp, color = androidx.compose.ui.graphics.Color(0xFF141414), maxLines = 1,
                    )
                }
                Text(
                    stringResource(R.string.delivery_code_say_or_show), fontSize = 13.sp, lineHeight = 18.sp,
                    color = androidx.compose.ui.graphics.Color(0xFF595959), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            Row(
                Modifier.fillMaxWidth().background(colors.canvas, RoundedCornerShape(16.dp)).border(1.dp, colors.border, RoundedCornerShape(16.dp)).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(WorkisIcons.Warning, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.delivery_code_warn), fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink)
            }
        }
    }
}
