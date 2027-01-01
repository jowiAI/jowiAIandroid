package ai.workis.jowi.ui.screens.partner

import ai.workis.jowi.ui.theme.readingStep
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.rememberCoroutineScope
import ai.workis.jowi.ui.components.OutlinedTextField
import ai.workis.jowi.data.WorkisClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.ModalBottomSheet
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.OrderCurrentTerm
import ai.workis.jowi.data.OrderJob
import ai.workis.jowi.data.OrderJobLine
import ai.workis.jowi.data.OrderNext
import ai.workis.jowi.data.OrderStep
import ai.workis.jowi.data.PartnerOrder
import ai.workis.jowi.data.TransportOffer
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.data.shortDate
import ai.workis.jowi.ui.components.ChangesWatch
import ai.workis.jowi.ui.components.FormRow
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.components.PaymentWebView
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.Beige
import ai.workis.jowi.ui.theme.BeigeBg
import androidx.compose.foundation.shape.RoundedCornerShape
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import ai.workis.jowi.ui.theme.capitals

/**
 * Sipariş — ONE order as the web stage draws it (`GET orders/{id}/stage/`, Django
 * `order_seat.stage_for`, doc `WORKIS_ORDER_STAGE.md`, 2026-10-02). The walk on
 * top, then each step with its line, its note and its dated movements; under the
 * live step, the job it asks of this seat, posted to the door that already holds
 * the rule (the doors live on `OrdersViewModel`). The app draws the server's
 * sentence and flags — it never derives a step.
 */
class OrderStageViewModel : ViewModel() {
    var order by mutableStateOf<PartnerOrder?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var note by mutableStateOf<String?>(null)
    /** The satisfaction ask a line confirmation carried — drawn right under the confirmation (ledger 54). */
    var ask by mutableStateOf<ai.workis.jowi.data.SatisfactionAsk?>(null)
    val ticks = SatisfactionTicks()

    fun satisfaction(lineId: String, value: String, note: String, reason: String?) =
        ticks.post(viewModelScope, lineId, value, note, reason)

    /** Ledger 176: the buyer's transport acceptance is in flight. */
    var busy by mutableStateOf(false)
        private set

    /**
     * The buyer accepts one transport quote; it becomes the order's cargo term. Accepted or refused
     * (409 `closed`), the sentence is the note and the stage is read again — the server alone knows
     * where the order stands now.
     */
    fun acceptTransport(orderId: String, requestId: String, quoteId: String) {
        if (busy || requestId.isEmpty() || quoteId.isEmpty()) return
        busy = true; note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.transportQuoteAccept(requestId, quoteId) }
            busy = false
            note = if (r?.success == false) r.error ?: err else r?.message ?: err
            load(orderId)
        }
    }

    /** Ledger 297: "İndirim iste" (`ask`) / "Reddet" (`decline`) on one transport quote; the sentence is the note, the stage is read again. */
    fun sayTransport(orderId: String, requestId: String, quoteId: String, act: String, said: String) {
        if (busy || requestId.isEmpty() || quoteId.isEmpty()) return
        busy = true; note = null
        viewModelScope.launch {
            val body = ai.workis.jowi.data.jsonBody("note" to said.trim().take(400).ifEmpty { null })
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.transportQuoteSay(requestId, quoteId, act, body) }
            busy = false
            note = if (r?.success == false) r.error ?: err else r?.message ?: err
            load(orderId)
        }
    }

    fun load(id: String) {
        viewModelScope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.orderStage(id) }
            val o = r?.order
            // a 404 (missing, or not this firm's order) arrives as the server's sentence
            if (o != null) { order = o; loadError = null } else if (order == null) loadError = r?.error ?: err
        }
    }
}

@Composable
fun OrderStageScreen(
    orderId: String,
    doors: OrdersViewModel,
    onBack: () -> Unit,
    onThread: (PartnerOrder) -> Unit,
    onContract: (PartnerOrder) -> Unit,
    onCari: (String) -> Unit = {},
    /** "Listeyi aç" after "Tekrar al" (ledger 172). */
    onOpenList: (String) -> Unit = {},
    /** Ledger 306: the source order of a repeat purchase — the origin line's door. */
    onOpenOrder: (String) -> Unit = {},
    /** Ledger 299: the step the row that led here named (`target.step`) — the page scrolls to it once. */
    focusStep: String = "",
    /** Ledger 301: the line the row named (`target.lineId`) — once the inbox has it, the page scrolls to its waiting row. */
    focusLine: String = "",
) {
    // what waits on this order in the Onaylar inbox — the same view model as Onaylar's, so the same forms and doors
    val inboxVm: ApprovalsViewModel = viewModel()
    var pageCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var lineTop by remember(orderId, focusLine) { mutableStateOf<Int?>(null) }
    var lineFocused by remember(orderId, focusLine) { mutableStateOf(false) }
    val vm: OrderStageViewModel = viewModel(key = "stage-$orderId")
    val stageScroll = rememberScrollState()
    var focusTop by remember(orderId, focusStep) { mutableStateOf<Int?>(null) }
    var focused by remember(orderId, focusStep) { mutableStateOf(false) }
    val focusLead = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.roundToPx() }
    LaunchedEffect(focusTop) {
        val top = focusTop ?: return@LaunchedEffect
        if (focused) return@LaunchedEffect
        // let the page settle, then the step's own heading stays in sight under the bar
        kotlinx.coroutines.delay(350)
        focused = true
        stageScroll.animateScrollTo((top - focusLead).coerceAtLeast(0))
    }
    val canTrade by ai.workis.jowi.Graph.workspaces.canTrade.collectAsState()
    var buyAgain by remember { mutableStateOf<BuyAgainTarget?>(null) }
    // ledger 254: "taşıyıcıyı siz seçin" — the list card's sheet, here too
    var cargoPick by remember { mutableStateOf<PartnerOrder?>(null) }
    val colors = WorkisTheme.colors
    var confirmFund by remember { mutableStateOf(false) }
    // ledger 71: the PSP's card page the fund door answered — closing it re-reads
    var payPage by remember { mutableStateOf<String?>(null) }
    var readyOpen by remember { mutableStateOf(false) }
    // "Faturayı öde" waits for the confirmation (ledger 91)
    var payAsk by remember { mutableStateOf<OrderJob?>(null) }
    // ledger 255: the job whose "Tahsil ettim" waits for its optional receipt no
    var collectAsk by remember { mutableStateOf<OrderJob?>(null) }
    var collectRef by remember { mutableStateOf("") }
    var collecting by remember { mutableStateOf(false) }
    val collectScope = rememberCoroutineScope()
    var lineConfirm by remember { mutableStateOf<OrderJobLine?>(null) }
    // the line whose "Teslim ettim" waits for the confirmation (2026-10-05)
    var lineMark by remember { mutableStateOf<OrderJobLine?>(null) }
    var objectionFor by remember { mutableStateOf<OrderJobLine?>(null) }
    // the transport quote whose acceptance waits for the confirmation (ledger 176)
    var transportAsk by remember { mutableStateOf<TransportOffer?>(null) }
    // ledger 297: the quote being bargained and the door pressed ("ask" | "decline")
    var transportSay by remember { mutableStateOf<Pair<TransportOffer, String>?>(null) }
    LaunchedEffect(orderId) { ai.workis.jowi.data.ScreenContext.setPage("orders"); vm.load(orderId); inboxVm.load() }
    // an answer given from a waiting row: the server's sentence is this page's note, the page reads again
    var inboxWasBusy by remember { mutableStateOf(false) }
    LaunchedEffect(inboxVm.busy) {
        if (inboxWasBusy && !inboxVm.busy) { vm.note = inboxVm.note; vm.load(orderId) }
        inboxWasBusy = inboxVm.busy
    }
    LaunchedEffect(lineTop) {
        val top = lineTop ?: return@LaunchedEffect
        if (lineFocused) return@LaunchedEffect
        kotlinx.coroutines.delay(500)
        lineFocused = true
        stageScroll.animateScrollTo((top - stageScroll.viewportSize / 3).coerceAtLeast(0))
    }
    // ledger 239: one order is open — its number rides as state, its controls as labels
    val jowiCtx = androidx.compose.ui.platform.LocalContext.current
    val jowiPo = vm.order?.po.orEmpty()
    LaunchedEffect(orderId, jowiPo) {
        ai.workis.jowi.data.ScreenContext.set(
            ai.workis.jowi.data.TradeScreenLabels.SCREEN, ai.workis.jowi.data.jsonBody("view" to "order", "po" to jowiPo.ifEmpty { null }),
            ai.workis.jowi.data.TradeScreenLabels.orderStage(jowiCtx::getString),
            title = jowiPo.ifEmpty { jowiCtx.getString(R.string.orders_screen_title) },
        )
    }
    /** A door's answer: the sentence is this screen's note; a yes re-reads the stage. */
    val after: (Boolean, String?) -> Unit = { ok, msg -> vm.note = msg; if (ok) vm.load(orderId) }
    val o = vm.order

    ConsoleSub(o?.po?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.order_stage_title), onBack, trailing = {
        if (doors.busy || vm.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
    }, onRefresh = { vm.load(orderId); inboxVm.load() }) {
        when {
            o == null && vm.loadError != null -> Text(vm.loadError.orEmpty(), fontSize = 13.sp, color = colors.danger)
            o == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> Column(Modifier.fillMaxSize().verticalScroll(stageScroll).onGloballyPositioned { pageCoords = it }, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // the other party moved an order (`changes/`, 2026-10-03)
                ChangesWatch(scope = "orders") { vm.load(orderId); inboxVm.load() }
                NoteBand(vm.note)
                vm.ask?.let { a ->
                    val id = a.lineId.orEmpty()
                    SatisfactionCard(
                        a, stringResource(R.string.satisfaction_private),
                        busy = vm.ticks.busy[id] == true,
                        chosen = vm.ticks.chosen[id],
                        thanks = vm.ticks.thanks[id],
                        error = vm.ticks.error[id],
                    ) { value, note, reason -> vm.satisfaction(id, value, note, reason) }
                }
                StageHead(o, onOpenOrder) { vm.load(orderId) }
                val steps = o.steps.orEmpty()
                val job = o.job
                val jobView: @Composable (OrderJob) -> Unit = { j ->
                    JobView(
                        j, o, busy = doors.busy || vm.busy,
                        onTerms = { onThread(o) },
                        onContract = { onContract(o) },
                        onFund = { confirmFund = true },
                        onPay = { payAsk = j },
                        onCollect = { collectRef = ""; collectAsk = j },
                        onReady = { readyOpen = true },
                        onConfirmLine = { lineConfirm = it },
                        onMarkLine = { lineMark = it },
                        onObject = { objectionFor = it },
                        onWithdraw = { l -> l.id?.let { doors.lineObjectionWithdraw(it, after) } },
                        onAcceptTransport = { transportAsk = it },
                        onSayTransport = { q, act -> transportSay = q to act },
                    )
                }
                // the job sits under the live step; with none marked live, it leads. Ledger 231: the carriers'
                // transport offers ALWAYS lead — right under the head's "Sizde" sentence, never under the live step
                val leads = job != null && (job.kind == "transport" || steps.none { it.state == "now" })
                // ledger 301: the inbox's rows of THIS order, at the step the server names
                val waiting = ai.workis.jowi.data.OrderWaiting.rows(inboxVm.data, orderId, o.po)
                val waitPlaced: (String, androidx.compose.ui.layout.LayoutCoordinates) -> Unit = { id, c ->
                    if (!lineFocused && focusLine.isNotEmpty() && id == focusLine && c.isAttached) pageCoords?.takeIf { it.isAttached }?.let { page ->
                        val y = page.localPositionOf(c, androidx.compose.ui.geometry.Offset.Zero).y.toInt()
                        if (lineTop != y) lineTop = y
                    }
                }
                if (job != null && leads) SurfaceCard { jobView(job) }
                steps.forEach { s ->
                    Column(
                        if (!focused && focusStep.isNotEmpty() && s.key == focusStep) Modifier.onGloballyPositioned { c ->
                            // its place in the page's own column (the scroll moves the column, not its children)
                            val y = c.positionInParent().y.toInt()
                            if (focusTop != y) focusTop = y
                        } else Modifier,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                            StepGlyph(s.state, cut = colors.canvas)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                (s.label?.takeIf { it.isNotEmpty() } ?: s.key.orEmpty()).capitals(),
                                fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.sp,
                                color = if (s.state == "now") colors.ink else colors.faint,
                            )
                        }
                        val live = s.state == "now" && job != null && !leads
                        // the receiver's delivery code, where the step's sentence asks for it (ledger 225):
                        // sent to the receiver alone and only while the parcel is on its way
                        val code = if (s.key == "cargo") o.shipment?.code else null
                        // the server names the control (`next.action`, ledger 254): the sentence says "taşıyıcıyı siz
                        // seçin" and the door stood on the orders list only
                        val pick = s.key == "cargo" && o.next?.action == "cargo_pick"
                        val waitHere = ai.workis.jowi.data.OrderWaiting.at(waiting, s.key)
                        if (live || stepHasBody(s) || code != null || pick || waitHere.isNotEmpty()) {
                            SurfaceCard {
                                StepBody(s)
                                code?.let { DeliveryCodeRow(it, size = 20) }
                                if (live && job != null) jobView(job)
                                if (pick) OrderDoorRow(WorkisIcons.ShippingBox, stringResource(R.string.cargo_pick_carrier), enabled = !doors.busy) { cargoPick = o }
                                // what waits on this step, under its movements and its job
                                OrderWaitingRows(waitHere, inboxVm, waitPlaced)
                            }
                        }
                    }
                }
                // rows the server gives no step (a warranty claim, the return right) or a step this page does not draw
                val loose = ai.workis.jowi.data.OrderWaiting.unplaced(waiting, steps.mapNotNull { it.key })
                if (loose.isNotEmpty()) SurfaceCard { OrderWaitingRows(loose, inboxVm, waitPlaced) }
                // ledger 306: the repeat purchases made from this order — the server's words, the day and the orders
                // born under them; each row is the door to that list
                o.reorders?.takeIf { it.isNotEmpty() }?.let { reorders ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(R.string.reorders_title).capitals(),
                            fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.sp, color = colors.faint,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        SurfaceCard {
                            reorders.forEachIndexed { i, r ->
                                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                                Row(Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button) { onOpenList(r.listId) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (r.text.isNotEmpty()) Text(r.text, fontSize = 14.sp, lineHeight = 19.sp, color = colors.ink)
                                        val under = (listOf(ai.workis.jowi.data.WorkisClock.day(r.at)) + r.orders.map { it.po }).filter { it.isNotEmpty() }
                                        if (under.isNotEmpty()) Text(under.joinToString(" · "), fontFamily = WorkisMono, fontSize = 11.sp, color = colors.muted)
                                    }
                                    Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                // the order's two papers, as on the card
                SurfaceCard {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.weight(1f)) { OrderDoorRow(WorkisIcons.Bubble, stringResource(R.string.thread_open)) { onThread(o) } }
                        (o.unread ?: 0).takeIf { it > 0 }?.let {
                            Badge(containerColor = Kiremit500, contentColor = OnKiremitFill) { Text("$it", fontSize = 10.sp) }
                        }
                    }
                    // a carrier signs nothing
                    if (!o.isCarrier) OrderDoorRow(WorkisIcons.DocText, stringResource(R.string.contract_open)) { onContract(o) }
                    // the account with the other firm of the order (`cariFirm`, ledger 112)
                    o.cariFirm?.takeIf { it.isNotEmpty() }?.let { firm ->
                        OrderDoorRow(WorkisIcons.CreditCard, stringResource(R.string.cari_title)) { onCari(firm) }
                    }
                    // a finished order can be bought again, as on the list (ledger 172)
                    if (o.done == true && o.role == "buyer" && canTrade && !o.id.isNullOrEmpty()) {
                        BuyAgainDoor { buyAgain = BuyAgainTarget(o.id) }
                    }
                }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
    if (confirmFund) {
        ConfirmDialog(stringResource(R.string.order_fund), fundQuestion(o), destructive = false, onDismiss = { confirmFund = false }) {
            doors.fund(orderId, onPayPage = { u -> payPage = u }, onResult = after)
        }
    }
    payAsk?.let { j ->
        // the question, then which invoice: "number · total" — both as the job carries them
        val which = listOfNotNull(j.number, j.total?.let { WorkisMoney.text(it, j.currency) }).filter { it.isNotEmpty() }.joinToString(" · ")
        ConfirmDialog(
            stringResource(R.string.invoice_pay),
            listOf(stringResource(R.string.invoice_pay_confirm), which).filter { it.isNotEmpty() }.joinToString("\n"),
            destructive = false, onDismiss = { payAsk = null },
        ) { j.invoiceId?.let { doors.payInvoice(it, after) } }
    }
    collectAsk?.let { j ->
        // Cari's own question: the invoice number, an optional receipt no, then `invoices/{id}/collected/ {ref?}`
        AlertDialog(
            onDismissRequest = { collectAsk = null },
            title = { Text(stringResource(R.string.cari_collected), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    j.number?.takeIf { it.isNotEmpty() }?.let { Text(it, fontFamily = WorkisMono, fontSize = 12.sp, color = colors.muted) }
                    OutlinedTextField(
                        collectRef, { collectRef = it }, singleLine = true,
                        placeholder = { Text(stringResource(R.string.cari_ref_hint), fontSize = 14.sp, color = colors.faint) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = colors.ink).readingStep(),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.accentText, unfocusedBorderColor = colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = j.invoiceId.orEmpty(); val ref = collectRef.trim()
                    collectAsk = null
                    if (id.isEmpty() || collecting) return@TextButton
                    collecting = true
                    collectScope.launch {
                        val (r, err) = partnerCall(Graph.language.value) {
                            Graph.api.invoiceAction(id, "collected", ai.workis.jowi.data.jsonBody("ref" to ref.takeIf { it.isNotEmpty() }))
                        }
                        collecting = false
                        vm.note = (if (r?.success == true) r.message else r?.error ?: r?.message)?.takeIf { it.isNotEmpty() } ?: err
                        vm.load(orderId)
                    }
                }) { Text(stringResource(R.string.done), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { collectAsk = null }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
            containerColor = colors.surface,
        )
    }
    payPage?.let { u -> PaymentWebView(u) { payPage = null; doors.load(); vm.load(orderId) } }
    buyAgain?.let { t -> BuyAgainSheet(t, onOpenList = onOpenList, onOrdered = { vm.load(orderId) }) { buyAgain = null } }
    cargoPick?.let { o -> CargoLevelSheet(o, doors) { cargoPick = null; vm.load(orderId) } }
    lineConfirm?.let { l ->
        // on open account nothing is released — the invoice simply runs
        ConfirmDialog(
            stringResource(R.string.ap_confirm_delivery),
            if (l.openAccount == true) stringResource(R.string.ap_confirm_delivery_open_account) else payWords(R.string.ap_confirm_delivery_confirm, R.string.ap_confirm_delivery_open_account),
            destructive = false,
            onDismiss = { lineConfirm = null },
        ) { l.id?.let { doors.lineConfirm(it, onAsk = { a -> vm.ask = a }, onResult = after) } }
    }
    lineMark?.let { l ->
        // the seller's hand-over mark: the server's `message` (or its refusal) becomes the note;
        // a service is "given" (ledger 175) — its question names no money, so no payWords variant
        val service = l.service == true
        ConfirmDialog(
            stringResource(if (service) R.string.line_mark_service else R.string.line_mark_delivered),
            if (service) stringResource(R.string.line_mark_service_confirm)
            else payWords(R.string.line_mark_delivered_confirm, R.string.line_mark_delivered_confirm_open),
            destructive = false,
            onDismiss = { lineMark = null },
        ) { l.id?.let { doors.lineMarkDelivered(it, after) } }
    }
    transportAsk?.let { q ->
        ConfirmDialog(stringResource(R.string.transport_accept), transportAcceptQuestion(q), destructive = false, onDismiss = { transportAsk = null }) {
            vm.order?.job?.requestId?.let { vm.acceptTransport(orderId, it, q.id) }
        }
    }
    transportSay?.let { (q, act) ->
        val decline = act == "decline"
        TransportSayDialog(
            title = stringResource(if (decline) R.string.transport_decline else R.string.transport_ask_lower),
            message = transportSayMessage(q, decline),
            confirm = stringResource(if (decline) R.string.transport_decline else R.string.send_action),
            destructive = decline, onDismiss = { transportSay = null },
        ) { said -> vm.order?.job?.requestId?.let { vm.sayTransport(orderId, it, q.id, act, said) } }
    }
    objectionFor?.let { l ->
        ObjectionSheet(onSend = { reason -> l.id?.let { doors.lineObjection(it, reason, after) } }) { objectionFor = null }
    }
    val ready = o
    if (readyOpen && ready != null) {
        ReadySheet(
            ready, doors.busy,
            deliveryDate = ready.job?.deliveryDate,
            handover = ready.job?.handover,
            handoverOk = ready.job?.handoverOk,
            sellerDelivers = ready.job?.sellerDelivers == true,
            onReady = { day, done -> doors.ready(orderId, day) { ok, msg -> done(ok, msg); if (ok) after(true, msg) } },
        ) { readyOpen = false }
    }
}

// ---------- head: PO, role, parties, money, the walk, the sentence

@Composable
private fun StageHead(o: PartnerOrder, onSource: (String) -> Unit, onPhone: () -> Unit) {
    val colors = WorkisTheme.colors
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(o.po.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
            StatusPill(
                stringResource(
                    when (o.role) {
                        "seller" -> R.string.order_role_seller
                        "carrier" -> R.string.order_role_carrier
                        else -> R.string.order_role_buyer
                    },
                ),
            )
        }
        val names = listOfNotNull(o.buyer?.short, o.seller?.short).filter { it.isNotEmpty() }
        if (names.isNotEmpty()) Text(names.joinToString(" · "), fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink, maxLines = 2)
        OrderOriginLine(o, onSource)
        PhoneCardBlock(o, page = true, onChange = onPhone)
        OrderNoteRows(o)
        // §7.1: a carrier moves the goods and never sees the money
        if (o.isCarrier) {
            Text(stringResource(R.string.order_no_money_for_carrier), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint)
        } else {
            Text(WorkisMoney.text(o.total, o.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink)
            OrderMoneyWords(o)
            o.escrowLabel?.takeIf { it.isNotEmpty() }?.let { WorkisChip(ChipSpec(WorkisIcons.Lock, it, colors.muted)) }
        }
        o.steps?.takeIf { it.isNotEmpty() }?.let { OrderWalk(it) }
        o.next?.let { OrderNextLine(it) }
    }
}

/**
 * The server's money sentences, printed as sent (ledger 91): a split order's part
 * ("Bölüm 1/2 · EUR"), the VAT lines under the total, the cargo fee blocked beside it.
 * Two amounts, never summed; an empty sentence draws nothing.
 */
@Composable
internal fun OrderMoneyWords(o: PartnerOrder, part: Boolean = true) {
    val colors = WorkisTheme.colors
    if (part) OrderPartLabel(o)
    o.vatWords?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
    o.cargoWords?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
}

/** "Bölüm 1/2 · EUR" — only on a part of a quote split by currency; nothing otherwise. */
@Composable
internal fun OrderPartLabel(o: PartnerOrder, modifier: Modifier = Modifier) {
    val part = o.split?.part
    val of = o.split?.of
    if (part == null || of == null || of <= 1) return
    Text(
        "${stringResource(R.string.order_part)} $part/$of" + (o.currency?.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""),
        fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = WorkisTheme.colors.muted,
        modifier = modifier,
    )
}

/**
 * What the block confirmation says (ledger 95): the server's sentence as sent and nothing else.
 * Only when it is empty (an older server) the app's own short question, then the server's two
 * sentences under it — never summed.
 */
@Composable
internal fun fundQuestion(question: String?, vatWords: String?, cargoWords: String?): String {
    question?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    return listOfNotNull(stringResource(R.string.order_fund_confirm), vatWords, cargoWords).filter { it.isNotEmpty() }.joinToString("\n\n")
}

@Composable
internal fun fundQuestion(o: PartnerOrder?): String = fundQuestion(o?.fundQuestion, o?.vatWords, o?.cargoWords)

// ---------- one step: its line, its note, its dated movements

private fun stepHasBody(s: OrderStep) =
    !s.line.isNullOrEmpty() || !s.note.isNullOrEmpty() || s.rows.orEmpty().isNotEmpty()

@Composable
private fun StepBody(s: OrderStep) {
    val colors = WorkisTheme.colors
    s.line?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 14.sp, lineHeight = 19.sp, color = colors.ink) }
    s.note?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
    s.rows.orEmpty().forEach { r ->
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                stageWhen(r.at).takeIf { it.isNotEmpty() }?.let {
                    Text(it, fontFamily = WorkisMono, fontSize = 10.sp, color = colors.faint)
                }
                Text(r.text.orEmpty(), fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink)
            }
            r.value?.takeIf { it.isNotEmpty() }?.let {
                Spacer(Modifier.width(8.dp))
                Text(
                    it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.ink,
                    textAlign = TextAlign.End, modifier = Modifier.weight(0.8f, fill = false),
                )
            }
        }
    }
}

// ---------- the job of the live step

@Composable
private fun JobView(
    job: OrderJob,
    o: PartnerOrder,
    busy: Boolean,
    onTerms: () -> Unit,
    onContract: () -> Unit,
    onFund: () -> Unit,
    onPay: () -> Unit,
    onCollect: () -> Unit,
    onReady: () -> Unit,
    onConfirmLine: (OrderJobLine) -> Unit,
    onMarkLine: (OrderJobLine) -> Unit,
    onObject: (OrderJobLine) -> Unit,
    onWithdraw: (OrderJobLine) -> Unit,
    onAcceptTransport: (TransportOffer) -> Unit,
    onSayTransport: (TransportOffer, String) -> Unit,
) {
    val colors = WorkisTheme.colors
    when (job.kind) {
        // term cards are confirmed in the order's yazışma, where they stand as cards
        "terms" -> StageDoor(WorkisIcons.Clipboard, stringResource(R.string.stage_job_terms), termsSub(job, o), accent = true, onClick = onTerms)
        "contract" -> StageDoor(
            WorkisIcons.DocText, stringResource(R.string.stage_job_contract),
            // what comes first, in the server's words, when this seat cannot sign yet
            job.signHint?.takeIf { job.canAccept != true && it.isNotEmpty() },
            accent = job.canAccept == true, onClick = onContract,
        )
        // the screen's one tinted action: escrow the total
        "fund" -> Button(
            onClick = onFund, enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.order_fund), fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        "ready" -> {
            job.deliveryDate?.takeIf { it.isNotEmpty() }?.let { StageFact(stringResource(R.string.stage_delivery_date), WorkisClock.day(it)) }
            job.handover?.takeIf { it.isNotEmpty() }?.let {
                StageFact(stringResource(R.string.stage_handover), WorkisClock.day(it))
                if (job.handoverOk == false) HandoverLate()
            }
            // ledger 234: a seller-delivered order's step tells the buyer — no carrier, no ready day
            OrderDoorRow(WorkisIcons.ShippingBox, stringResource(if (job.sellerDelivers == true) R.string.order_ready_seller else R.string.order_ready_action), enabled = !busy, onClick = onReady)
        }
        // the carriers' quotes for this buyer's transport (ledger 176)
        "transport" -> TransportOffers(job, busy, onAcceptTransport, onSayTransport)
        "lines" -> job.lines.orEmpty().forEach { l -> LineJob(l, busy, onConfirmLine, onMarkLine, onObject, onWithdraw) }
        // the invoice's facts. `collect` adds "Tahsil ettim" under them (ledger 255);
        // `pay` (ledger 91) adds its button under them — an open objection holds it, and the
        // sentence stands where the button would
        "collect", "pay" -> {
            job.number?.takeIf { it.isNotEmpty() }?.let { StageFact(stringResource(R.string.stage_invoice), it) }
            job.total?.let { StageFact(stringResource(R.string.total_label), WorkisMoney.text(it, job.currency)) }
            job.due?.takeIf { it.isNotEmpty() }?.let { StageFact(stringResource(R.string.cari_due), WorkisClock.day(it)) }
            if (job.suspended == true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(WorkisIcons.Clock, contentDescription = null, tint = Beige, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.stage_collect_suspended), fontSize = 12.sp, lineHeight = 16.sp, color = Beige)
                }
            } else if (job.kind == "pay" && job.invoiceId != null) {
                OrderDoorRow(WorkisIcons.CreditCard, stringResource(R.string.invoice_pay), enabled = !busy, onClick = onPay)
            } else if (job.kind == "collect" && !job.invoiceId.isNullOrEmpty()) {
                // the seller records the collection where the sentence asks for it (ledger 255; the door stood on
                // Cari only). The server sends this job to the seller alone — nothing derived
                OrderDoorRow(WorkisIcons.CheckCircle, stringResource(R.string.cari_collected), enabled = !busy, onClick = onCollect)
            }
        }
        else -> Unit
    }
}

/**
 * "Teslim tarihi · 2/7" — the term named by the card's `terms.current`: the job
 * carries only its KEY.
 */
private fun termsSub(job: OrderJob, o: PartnerOrder): String? {
    val cur = o.terms?.current
    val label = cur?.label?.takeIf { job.current == null || cur.key == job.current }
    val parts = mutableListOf<String>()
    label?.takeIf { it.isNotEmpty() }?.let(parts::add)
    val i = job.i ?: cur?.i
    val n = job.n ?: cur?.n
    if (i != null && n != null && i > 0 && n > 0) parts += "$i/$n"
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

/** One line of the `lines` job: the seller's hand-over mark / confirm / object / withdraw by the flags. */
@Composable
private fun LineJob(
    l: OrderJobLine,
    busy: Boolean,
    onConfirm: (OrderJobLine) -> Unit,
    onMark: (OrderJobLine) -> Unit,
    onObject: (OrderJobLine) -> Unit,
    onWithdraw: (OrderJobLine) -> Unit,
) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            listOfNotNull(l.name?.takeIf { it.isNotEmpty() }, l.qty?.let { "× ${WorkisMoney.qty(it)}" }).joinToString(" "),
            fontSize = 14.sp, color = colors.ink,
        )
        l.note?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
        if (l.canMark == true || l.canConfirm == true || l.canObject == true || l.canWithdraw == true) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // the seller's hand-over mark (`orders/lines/{id}/delivered/`) — the buyer confirms after it
                if (l.canMark == true) LineAction(stringResource(if (l.service == true) R.string.line_mark_service else R.string.line_mark_delivered), colors.accentText, !busy) { onMark(l) }
                if (l.canConfirm == true) LineAction(stringResource(R.string.ap_confirm_delivery), colors.accentText, !busy) { onConfirm(l) }
                if (l.canObject == true) LineAction(stringResource(R.string.ap_object), colors.danger, !busy) { onObject(l) }
                if (l.canWithdraw == true) LineAction(stringResource(R.string.ap_object_withdraw), colors.accentText, !busy) { onWithdraw(l) }
            }
        }
    }
}

@Composable
private fun LineAction(label: String, tint: Color, enabled: Boolean, onClick: () -> Unit) {
    Text(
        label, fontSize = 13.sp, fontWeight = FontWeight.Medium,
        color = if (enabled) tint else WorkisTheme.colors.faint,
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
    )
}

/** A door with an optional sub-line: accent words when it is this seat's move, ink otherwise. */
@Composable
private fun StageDoor(icon: ImageVector, title: String, sub: String?, accent: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp)) {
        Icon(icon, contentDescription = null, tint = if (accent) colors.accentText else colors.muted, modifier = Modifier.padding(top = 2.dp).size(16.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (accent) colors.accentText else colors.ink)
            sub?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp),
        )
    }
}

/** The objection's one field: the reason, posted to `orders/lines/{id}/objection/`. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ObjectionSheet(onSend: (String) -> Unit, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    var reason by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onClose, containerColor = colors.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.ap_object), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink, modifier = Modifier.weight(1f))
                TextButton(enabled = reason.isNotBlank(), onClick = { onSend(reason.trim()); onClose() }) {
                    Text(stringResource(R.string.done), color = if (reason.isNotBlank()) colors.accentText else colors.faint, fontWeight = FontWeight.SemiBold)
                }
            }
            FormSection(null) {
                FormRow("", reason, { reason = it }, {}, false, placeholder = stringResource(R.string.ap_reason), stacked = true, minLines = 2, maxLines = 5)
            }
        }
    }
}

// ---------- shared with the Siparişler card

/**
 * The steps as a compact horizontal walk. State is a shape AND a word, never
 * colour alone: done ✓ (filled, success), now ● (filled, accent), wait ○ and
 * skip ⊖ (faint) — each beside the server's label.
 */
@Composable
internal fun OrderWalk(steps: List<OrderStep>) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
    ) {
        steps.forEachIndexed { i, s ->
            if (i > 0) Text("›", fontSize = 11.sp, color = colors.faint)
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepGlyph(s.state)
                Spacer(Modifier.width(4.dp))
                Text(
                    s.label?.takeIf { it.isNotEmpty() } ?: s.key.orEmpty(),
                    fontSize = 11.sp,
                    fontWeight = if (s.state == "now") FontWeight.SemiBold else FontWeight.Normal,
                    color = when (s.state) {
                        "now" -> colors.ink
                        "done" -> colors.muted
                        else -> colors.faint
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * done = filled circle with a check (success) · now = filled circle (accent) ·
 * wait = ring (faint) · skip = ring with a minus (faint). `cut` is the colour
 * the check is cut in — the surface the glyph sits on.
 */
@Composable
internal fun StepGlyph(state: String?, size: Dp = 12.dp, cut: Color = WorkisTheme.colors.surface) {
    val colors = WorkisTheme.colors
    val tint = when (state) {
        "done" -> SuccessGreen
        "now" -> colors.accentText
        else -> colors.faint
    }
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val sw = this.size.minDimension * 0.13f
        val c = center
        when (state) {
            "done" -> {
                drawCircle(tint, r, c)
                val check = Path().apply {
                    moveTo(c.x - r * 0.45f, c.y + r * 0.02f)
                    lineTo(c.x - r * 0.1f, c.y + r * 0.38f)
                    lineTo(c.x + r * 0.48f, c.y - r * 0.32f)
                }
                drawPath(check, cut, style = Stroke(width = sw * 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "now" -> drawCircle(tint, r, c)
            "skip" -> {
                drawCircle(tint, r - sw / 2f, c, style = Stroke(sw))
                drawLine(tint, Offset(c.x - r * 0.45f, c.y), Offset(c.x + r * 0.45f, c.y), sw, cap = StrokeCap.Round)
            }
            else -> drawCircle(tint, r - sw / 2f, c, style = Stroke(sw))
        }
    }
}

/**
 * THE one sentence under an order — the server's `next.text`, prefixed with
 * whose move it is, on a band so it is not lost among the card's rows (ledger 111): the reader's
 * own move on blue at 14 % with "Sizde" in blue (blue's one meaning), anyone else's on the beige
 * band with the word in beige. Never green — green says "done".
 *
 * `onOpen` (the orders CARD, 2026-12-30): the band is the door to the order's page — where the step's own
 * doors live ("Bu teklifi kabul et", "Teslimatı onayla", "İtiraz et") — and ends with a chevron. A tester
 * read "Sizde: taşıma teklifleri geldi — birini kabul edin" on the card and found nothing to press.
 */
@Composable
internal fun OrderNextLine(next: OrderNext, whoWord: String = "", onOpen: (() -> Unit)? = null) {
    val text = next.text?.takeIf { it.isNotEmpty() } ?: return
    val colors = WorkisTheme.colors
    val mine = next.mine
    val who = when (next.who) {
        "me" -> R.string.order_who_me
        "buyer" -> R.string.order_who_buyer
        "seller" -> R.string.order_who_seller
        "carrier" -> R.string.order_who_carrier
        "workis" -> R.string.order_who_workis
        else -> null
    }
    val tint = if (mine) colors.blue else Beige
    Row(
        verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (mine) colors.blue.copy(alpha = 0.14f) else BeigeBg.copy(alpha = BeigeBg.alpha * 0.5f))
            .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        // the server's own word when it sends one (`whoLabel`, ledger 314), else the catalogue's
        (whoWord.takeIf { it.isNotEmpty() } ?: who?.let { stringResource(it) })?.let {
            Text(it, fontSize = 12.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1)
        }
        Text(text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = if (mine) FontWeight.Medium else FontWeight.Normal, color = colors.ink, modifier = Modifier.weight(1f))
        if (onOpen != null) Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

/** "Teslim tarihi · 2/7 · belirtin" — the ONE term asked of this seat now; null when none. */
@Composable
internal fun currentTermLine(cur: OrderCurrentTerm?): String? {
    if (cur == null) return null
    val parts = mutableListOf<String>()
    cur.label?.takeIf { it.isNotEmpty() }?.let(parts::add)
    val i = cur.i
    val n = cur.n
    if (i != null && n != null && n > 0) parts += "$i/$n"
    when (cur.turn) {
        "answer" -> parts += stringResource(R.string.order_term_turn_answer)
        "confirm" -> parts += stringResource(R.string.order_term_turn_confirm)
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

/** label … value — a fact of the job (dates and figures in mono). */
@Composable
internal fun StageFact(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, color = colors.muted, modifier = Modifier.weight(1f))
        Text(value, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink)
    }
}

/** The last hand-over day has passed — icon + words, never colour alone. */
@Composable
internal fun HandoverLate() {
    Row(verticalAlignment = Alignment.Top) {
        Icon(WorkisIcons.Warning, contentDescription = null, tint = Beige, modifier = Modifier.padding(top = 1.dp).size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.stage_handover_late), fontSize = 12.sp, lineHeight = 16.sp, color = Beige)
    }
}

/** Dates as the stage prints them: an instant → "dd.MM.yyyy HH:mm" (device zone), a day → "dd.MM.yyyy". */
private fun stageWhen(iso: String?): String {
    if (iso.isNullOrEmpty()) return ""
    if (iso.length > 10) {
        runCatching {
            return OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
        }
    }
    return WorkisClock.day(iso)
}
