package ai.workis.jowi.ui.screens.partner

import ai.workis.jowi.data.WorkisClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import ai.workis.jowi.ui.components.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.ApLine
import ai.workis.jowi.data.Approvals
import ai.workis.jowi.data.SatisfactionAsk
import ai.workis.jowi.data.SeatApproval
import ai.workis.jowi.data.SeatApprovalRow
import ai.workis.jowi.data.SeatApprovals
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.jsonBody
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.FormRow
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.components.PaymentWebView
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.Beige
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import ai.workis.jowi.ui.theme.capitals

/**
 * Onaylar (Django §8): nine kinds, one card each, one action each. The app
 * renders what the server sends and composes nothing. `counts.total` leaves
 * `returnOffer` out — an offer is a right, not a task — so that section sits
 * last. Money-moving and destructive actions ask first; the ones that need
 * words open one small form.
 */
class ApprovalsViewModel : ViewModel() {
    var data by mutableStateOf<Approvals?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var note by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    private val lang get() = Graph.language.value

    val total get() = data?.counts?.total ?: 0

    fun load() {
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.approvals() }
            if (r != null) { data = r; loadError = null } else if (data == null) loadError = err
        }
        loadSeat()
    }

    /**
     * Ledger 188: what a preparing seat sent for a full seat's yes — its own door, read beside
     * the inbox. A failed read (an older server's 404 included) changes nothing and sinks nothing.
     */
    var seat by mutableStateOf<SeatApprovals?>(null)
        private set
    val seatRows: List<SeatApprovalRow> get() = seat?.waiting.orEmpty()
    /** The Panel's door count: `counts.total`, else the board's rows (a preparer's own sends). */
    val doorCount get() = SeatApproval.doorCount(total, seatRows.size)

    private fun loadSeat() {
        viewModelScope.launch {
            val (r, _) = partnerCall(lang) { Graph.api.seatApprovals() }
            if (r != null) seat = r
        }
    }

    /** One tap, one POST: the server's sentence is the note, success or refusal; a 2xx carries
     *  the board (it replaces this one), a refusal carries none — the board is read again. */
    fun decideSeat(id: String, action: String, note: String? = null) {
        if (busy) return
        busy = true; this.note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.seatApprovalDecide(id, action, SeatApproval.declineBody(note)) }
            busy = false
            this@ApprovalsViewModel.note = r?.message?.takeIf { it.isNotBlank() } ?: r?.error ?: err
            if (r?.waiting != null) seat = r
            // the inbox moves too (an approved award opens orders); a refusal re-reads the board
            load()
        }
    }

    /** Every action ends the same way: the server speaks, the inbox reloads, the app echoes nothing. */
    fun act(block: suspend () -> Pair<Boolean, String?>) {
        busy = true; note = null
        viewModelScope.launch {
            val (ok, msg) = block()
            busy = false
            note = msg
            if (ok) load()
        }
    }

    private suspend fun simple(call: suspend () -> ai.workis.jowi.data.SimpleResult): Pair<Boolean, String?> {
        val (r, err) = partnerCall(lang, call)
        return (r?.success == true) to (r?.error ?: r?.message ?: err)
    }

    fun outward(mid: String, action: String) = act { simple { Graph.api.approvalOutward(mid, jsonBody("action" to action)) } }
    /**
     * Ledger 71: the PSP's hosted card page the fund door may answer — present =
     * the money is NOT held yet; the screen opens it and re-reads when it closes.
     */
    var payPage by mutableStateOf<String?>(null)
    fun fund(orderId: String) {
        busy = true; note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.orderFund(orderId) }
            val ok = r?.success == true
            busy = false
            note = r?.error ?: r?.message ?: err
            val page = r?.paymentUrl?.takeIf { ok && it.isNotBlank() }
            if (page != null) payPage = page else if (ok) load()
        }
    }
    fun acceptNewDate(orderId: String) = act {
        val (r, err) = partnerCall(lang) { Graph.api.orderTerm(orderId, "delivery_date", jsonBody("action" to "confirm")) }
        (r?.success == true) to (r?.error ?: err)
    }
    fun delayCancel(orderId: String) = act { simple { Graph.api.orderDelayCancel(orderId) } }
    fun requestReturn(lineId: String, reason: String) = act { simple { Graph.api.lineReturn(lineId, jsonBody("reason" to reason)) } }
    fun returnDecision(lineId: String, action: String, note: String, callCargo: Boolean) = act {
        simple { Graph.api.lineReturnDecision(lineId, jsonBody("action" to action, "note" to note.ifBlank { null }, "callCargo" to callCargo)) }
    }
    /** The live satisfaction ask the last confirmation carried — drawn first, above the inbox. */
    var ask by mutableStateOf<SatisfactionAsk?>(null)
        private set
    /** Per-line busy / chosen / thanks of the satisfaction tick (the live ask and the section's rows). */
    val ticks = SatisfactionTicks()

    fun confirmDelivery(lineId: String) = act {
        val (r, err) = partnerCall(lang) { Graph.api.lineConfirm(lineId) }
        if (r?.success == true) r.satisfaction?.takeIf { !it.lineId.isNullOrEmpty() }?.let { ask = it }
        (r?.success == true) to (r?.error ?: r?.message ?: err)
    }
    fun satisfaction(lineId: String, value: String, note: String, reason: String?) =
        ticks.post(viewModelScope, lineId, value, note, reason)
    fun objection(lineId: String, reason: String) = act { simple { Graph.api.lineObjection(lineId, jsonBody("reason" to reason)) } }
    fun objectionWithdraw(lineId: String) = act { simple { Graph.api.lineObjectionWithdraw(lineId) } }
    fun objectionResolve(lineId: String, action: String, amount: String, note: String) = act {
        simple {
            Graph.api.lineObjectionResolve(
                lineId,
                jsonBody("action" to action, "note" to note.ifBlank { null }, "amount" to amount.replace(',', '.').toDoubleOrNull()),
            )
        }
    }
    fun warrantyDecision(lineId: String, remedy: String, amount: String, note: String) = act {
        simple {
            Graph.api.lineWarrantyDecision(
                lineId,
                jsonBody("remedy" to remedy, "note" to note.ifBlank { null }, "amount" to amount.replace(',', '.').toDoubleOrNull()),
            )
        }
    }
}

/** A card's "are you sure": its own words, and whether it destroys anything. */
private data class ApConfirm(
    val title: String,
    val body: String,
    val destructive: Boolean,
    val run: () -> Unit,
)

/** What one small form has to collect, and what to do with it. */
private data class ApForm(
    val title: String,
    val lineId: String,
    val kind: String, // objection | returnRequest | returnDecision | objectionResolve | warranty
)

@Composable
fun ApprovalsScreen(
    vm: ApprovalsViewModel, onBack: () -> Unit, onList: (String) -> Unit, onQuotes: () -> Unit = {},
    /** Ledger 299: the page a row's `target` names (order · list · request), at its step. */
    onTarget: (ai.workis.jowi.data.WorkisTarget) -> Unit = {},
) {
    val colors = WorkisTheme.colors
    // the seat row whose decline asks for its (optional) reason
    var declining by remember { mutableStateOf<SeatApprovalRow?>(null) }
    var form by remember { mutableStateOf<ApForm?>(null) }
    // whether the tap destroys something is the caller's word, not a guess from
    // its title: "Teslimatı onayla" and "yeni tarihi kabul et" build something
    var confirm by remember { mutableStateOf<ApConfirm?>(null) }
    LaunchedEffect(Unit) { vm.load() }
    // ledger 250: the page's own labels for Jowi; the scope reads the page's name
    val jowiCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        ai.workis.jowi.data.ScreenContext.setPage("onaylar")
        ai.workis.jowi.data.ScreenContext.set(
            ai.workis.jowi.data.TradeScreenLabels.APPROVALS, visible = ai.workis.jowi.data.TradeScreenLabels.approvals(jowiCtx::getString),
            title = jowiCtx.getString(R.string.approvals_title),
        )
    }
    val d = vm.data

    ConsoleSub(stringResource(R.string.approvals_title), onBack, trailing = {
        if (vm.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
    }, onRefresh = { vm.load() }) {
        when {
            d == null && vm.loadError != null -> Text(vm.loadError.orEmpty(), fontSize = 13.sp, color = colors.danger)
            d == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                NoteBand(vm.note)
                // changes/ (ledger 86): the page's scope is `orders`; an open answer form holds the
                // re-read back and the pill is drawn here
                ai.workis.jowi.ui.components.ChangesWatch("orders", typing = form != null) { vm.load() }
                // ledger 299: a row whose target opens a page of this app has its head as the door
                val door: (ai.workis.jowi.data.WorkisTarget?) -> (() -> Unit)? = { t -> t?.takeIf { it.opens }?.let { { onTarget(it) } } }
                val privateLine = stringResource(R.string.satisfaction_private)
                val tick: @Composable (SatisfactionAsk, Boolean) -> Unit = { a, showQuestion ->
                    val id = a.lineId.orEmpty()
                    SatisfactionCard(
                        a, privateLine,
                        busy = vm.ticks.busy[id] == true,
                        chosen = vm.ticks.chosen[id],
                        thanks = vm.ticks.thanks[id],
                        error = vm.ticks.error[id],
                        showQuestion = showQuestion,
                    ) { value, note, reason -> vm.satisfaction(id, value, note, reason) }
                }
                // the ask the confirmation just carried — right here, first
                vm.ask?.let { tick(it, true) }
                val satisfaction = d.satisfaction.orEmpty().filter { !it.lineId.isNullOrEmpty() && it.lineId != vm.ask?.lineId }
                val empty = (d.counts?.total ?: 0) == 0 && d.returnOffer.orEmpty().isEmpty() && satisfaction.isEmpty() && vm.ask == null && vm.seatRows.isEmpty()
                if (empty) Text(stringResource(R.string.approvals_empty), fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(4.dp))

                // 0 · what a preparing seat sent for a full seat's yes (ledger 188) — or, on the
                // preparing seat, what it sent itself. "Aç" = the list, or the seller's requests.
                SeatSection(
                    vm.seatRows, canApprove = vm.seat?.canApprove == true, busy = vm.busy,
                    onApprove = { r -> r.id?.let { vm.decideSeat(it, "approve") } },
                    onDecline = { r -> declining = r },
                    onWithdraw = { r -> r.id?.let { vm.decideSeat(it, "withdraw") } },
                    // the server names where the send stands; an older server: the act chooses the screen
                    onOpen = { r -> r.target?.takeIf { it.opens }?.let(onTarget) ?: r.listId?.let(onList) ?: onQuotes() },
                )

                // 1 · quotes ready to award — a link to the list the app already has
                Section(stringResource(R.string.ap_award), d.award.orEmpty().size) {
                    d.award.orEmpty().forEach { a ->
                        ApCard(a.title.orEmpty(), listOfNotNull(
                            a.nQuotes?.let { "$it " + stringResource(R.string.ap_quotes) },
                            a.uncovered?.takeIf { it > 0 }?.let { "$it " + stringResource(R.string.ap_uncovered) },
                        ).joinToString(" · ")) {
                            Action(stringResource(R.string.ap_award_open)) { a.target?.takeIf { it.opens && it.kind == "list" }?.let(onTarget) ?: a.listId?.let(onList) }
                        }
                    }
                }
                // 2 · outward messages waiting for consent
                Section(stringResource(R.string.ap_outward), d.outward.orEmpty().size) {
                    d.outward.orEmpty().forEach { o ->
                        ApCard(o.po ?: o.target.orEmpty(), o.draft.orEmpty()) {
                            Action(stringResource(R.string.ap_outward_send)) { o.mid?.let { vm.outward(it, "send") } }
                            Action(stringResource(R.string.ap_outward_cancel), destructive = true) { o.mid?.let { vm.outward(it, "cancel") } }
                        }
                    }
                }
                // 3 · payments to hold — money moves, so it asks first. A settled
                // deferred term closes the door: the server leaves those rows out,
                // and a `canFund: false` that slips through is not drawn either.
                val fundTitle = stringResource(R.string.order_fund)
                val fundable = d.fund.orEmpty().filter { it.canFund != false }
                Section(stringResource(R.string.ap_fund), fundable.size) {
                    fundable.forEach { f ->
                        // PO and the blocked total on one line; the VAT and cargo sentences each
                        // on a line of its own, never summed; the question is the server's
                        val fundBody = fundQuestion(f.question, f.vatWords, f.cargoWords)
                        ApCard(
                            listOfNotNull(f.po?.takeIf { it.isNotEmpty() }, f.total?.let { WorkisMoney.text(it, f.currency) }).joinToString(" · "),
                            "",
                            words = listOfNotNull(f.vatWords, f.cargoWords).filter { it.isNotEmpty() }.joinToString("\n"),
                            onDoor = door(f.target),
                        ) {
                            Action(fundTitle) {
                                confirm = ApConfirm(fundTitle, fundBody, destructive = false) { f.orderId?.let { vm.fund(it) } }
                            }
                        }
                    }
                }
                // 4 · late deliveries: accept the new date, or cancel for delay
                val cancelTitle = stringResource(R.string.ap_overdue_cancel)
                val cancelBody = payWords(R.string.ap_overdue_cancel_confirm, R.string.ap_overdue_cancel_confirm_open)
                val acceptTitle = stringResource(R.string.ap_overdue_accept)
                val amendBody = stringResource(R.string.term_confirm_amend_body)
                Section(stringResource(R.string.ap_overdue), d.overdue.orEmpty().size) {
                    d.overdue.orEmpty().forEach { o ->
                        ApCard(
                            o.po.orEmpty(),
                            listOfNotNull(o.proposal?.display, o.proposal?.prev?.let { stringResource(R.string.term_previous) + ": $it" }).joinToString(" · "),
                            onDoor = door(o.target),
                        ) {
                            // the same second signature as "Onayla" on an amended term
                            // card — it writes the next version of a signed contract,
                            // so it asks first, with that card's sentence
                            o.proposal?.display?.takeIf { it.isNotEmpty() }?.let { shown ->
                                val change = o.proposal?.prev?.takeIf { it.isNotEmpty() }?.let { "$it → $shown" } ?: shown
                                Action(acceptTitle) {
                                    confirm = ApConfirm(acceptTitle, "$change\n\n$amendBody", destructive = false) {
                                        o.orderId?.let { vm.acceptNewDate(it) }
                                    }
                                }
                            }
                            Action(cancelTitle, destructive = true) {
                                confirm = ApConfirm(cancelTitle, cancelBody, destructive = true) { o.orderId?.let { vm.delayCancel(it) } }
                            }
                        }
                    }
                }
                // 5 · deliveries under inspection. What happens to the money is
                // the server's sentence (`moneyWords`) — on open account nothing
                // is released, the invoice simply runs to its due date.
                val releaseTitle = stringResource(R.string.ap_confirm_delivery)
                val releaseBody = payWords(R.string.ap_confirm_delivery_confirm, R.string.ap_confirm_delivery_open_account)
                val releaseBodyOpen = stringResource(R.string.ap_confirm_delivery_open_account)
                val objectTitle = stringResource(R.string.ap_object)
                Section(stringResource(R.string.ap_inspection), d.inspection.orEmpty().size) {
                    d.inspection.orEmpty().forEach { l ->
                        ApCard(l.name.orEmpty(), lineSub(l), words = moneyLine(l), onDoor = door(l.target)) {
                            if (l.status == "objected") {
                                Action(stringResource(R.string.ap_object_withdraw)) { l.lineId?.let { vm.objectionWithdraw(it) } }
                            } else {
                                val body = if (l.moneyPath == "open_account") releaseBodyOpen else releaseBody
                                Action(releaseTitle) {
                                    confirm = ApConfirm(releaseTitle, body, destructive = false) { l.lineId?.let { vm.confirmDelivery(it) } }
                                }
                                Action(objectTitle, destructive = true) { l.lineId?.let { form = ApForm(objectTitle, it, "objection") } }
                            }
                        }
                    }
                }
                // 6 · objections to answer
                val resolveTitle = stringResource(R.string.ap_resolve)
                Section(stringResource(R.string.ap_objection), d.objection.orEmpty().size) {
                    d.objection.orEmpty().forEach { l ->
                        ApCard(l.name.orEmpty(), lineSub(l), words = moneyLine(l), onDoor = door(l.target)) {
                            Action(resolveTitle) { l.lineId?.let { form = ApForm(resolveTitle, it, "objectionResolve") } }
                        }
                    }
                }
                // 7 · return requests to decide
                val decideTitle = stringResource(R.string.ap_resolve)
                Section(stringResource(R.string.ap_return_decision), d.returnDecision.orEmpty().size) {
                    d.returnDecision.orEmpty().forEach { l ->
                        ApCard(l.name.orEmpty(), lineSub(l), onDoor = door(l.target)) {
                            Action(decideTitle) { l.lineId?.let { form = ApForm(decideTitle, it, "returnDecision") } }
                        }
                    }
                }
                // 8 · warranty claims
                Section(stringResource(R.string.ap_warranty), d.warranty.orEmpty().size) {
                    d.warranty.orEmpty().forEach { l ->
                        ApCard(l.name.orEmpty(), listOfNotNull(l.po, l.description, l.discoveredOn?.let(WorkisClock::day)).joinToString(" · "), onDoor = door(l.target)) {
                            Action(resolveTitle) { l.lineId?.let { form = ApForm(resolveTitle, it, "warranty") } }
                        }
                    }
                }
                // 9 · the return right — a right, not a task, so it sits last
                val returnTitle = stringResource(R.string.ap_return_request)
                Section(stringResource(R.string.ap_return_offer), d.returnOffer.orEmpty().size) {
                    d.returnOffer.orEmpty().forEach { l ->
                        ApCard(l.name.orEmpty(), lineSub(l), onDoor = door(l.target)) {
                            Action(returnTitle) { l.lineId?.let { form = ApForm(returnTitle, it, "returnRequest") } }
                        }
                    }
                }
                // 10 · the satisfaction tick — a right, not a task (not in counts.total); the line
                // just confirmed is already asked above, not twice. The section title asks.
                Section(stringResource(R.string.satisfaction_title), satisfaction.size) {
                    satisfaction.forEach { tick(it, false) }
                }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
    confirm?.let { c ->
        ConfirmDialog(c.title, c.body, c.destructive, onDismiss = { confirm = null }) { c.run() }
    }
    form?.let { f -> ApFormSheet(f, vm) { form = null } }
    declining?.let { r ->
        SeatDeclineDialog(r.label.orEmpty(), onDismiss = { declining = null }) { why ->
            declining = null
            r.id?.let { vm.decideSeat(it, "decline", why) }
        }
    }
    vm.payPage?.let { u -> PaymentWebView(u) { vm.payPage = null; vm.load() } }
}

/**
 * The preparing seat's board: act · what · "hazırlayan: name · stamp", a changed row says so with a
 * triangle and the words. Plain text buttons only (the screen has no fill): a changed row offers the
 * screen FIRST and accented, never a yes (it would send nothing); otherwise "Aç" is last and quiet.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SeatSection(
    rows: List<SeatApprovalRow>,
    canApprove: Boolean,
    busy: Boolean,
    onApprove: (SeatApprovalRow) -> Unit,
    onDecline: (SeatApprovalRow) -> Unit,
    onWithdraw: (SeatApprovalRow) -> Unit,
    onOpen: (SeatApprovalRow) -> Unit,
) {
    val colors = WorkisTheme.colors
    val by = stringResource(R.string.ap_seat_by)
    Section(stringResource(if (canApprove) R.string.ap_seat_title else R.string.ap_seat_mine), rows.size) {
        rows.forEach { r ->
            val changed = r.changed == true
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(colors.surface, RoundedCornerShape(16.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                r.actLabel?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.muted) }
                r.label?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink) }
                SeatApproval.byline(by, r.askedBy, WorkisClock.stamp(r.askedAt)).takeIf { it.isNotEmpty() }?.let {
                    Text(it, fontSize = 12.sp, color = colors.muted)
                }
                if (changed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(WorkisIcons.Warning, contentDescription = null, tint = Beige, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.ap_seat_changed), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Beige)
                    }
                }
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (changed) SeatAction(stringResource(R.string.ap_seat_open), quiet = false, enabled = true) { onOpen(r) }
                    if (r.canApprove == true) {
                        if (!changed) SeatAction(stringResource(R.string.ap_seat_approve), quiet = false, enabled = !busy) { onApprove(r) }
                        SeatAction(stringResource(R.string.ap_seat_decline), quiet = true, enabled = !busy) { onDecline(r) }
                    }
                    if (r.canWithdraw == true) SeatAction(stringResource(R.string.ap_seat_withdraw), quiet = true, enabled = !busy) { onWithdraw(r) }
                    if (!changed) SeatAction(stringResource(R.string.ap_seat_open), quiet = true, enabled = true) { onOpen(r) }
                }
            }
        }
    }
}

@Composable
private fun SeatAction(label: String, quiet: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Text(
        label, fontSize = 13.sp, fontWeight = FontWeight.Medium,
        color = if (!enabled) colors.faint else if (quiet) colors.muted else colors.accentText,
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
    )
}

/** "Geri çevir" asks for one optional reason; `{note}` leaves only when something was written. */
@Composable
private fun SeatDeclineDialog(label: String, onDismiss: () -> Unit, onDecline: (String) -> Unit) {
    val colors = WorkisTheme.colors
    var why by remember { mutableStateOf("") }
    val title = stringResource(R.string.ap_seat_decline)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(title, color = colors.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (label.isNotBlank()) Text(label, fontSize = 13.sp, color = colors.muted)
                OutlinedTextField(
                    value = why, onValueChange = { why = it },
                    placeholder = { Text(stringResource(R.string.ap_seat_decline_why), color = colors.faint, fontSize = 13.sp) },
                    minLines = 2, maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onDecline(why) }) { Text(title, color = colors.danger, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.muted) } },
    )
}

@Composable
private fun lineSub(l: ApLine): String = listOfNotNull(
    l.po,
    l.reason,
    l.status,
    l.daysLeft?.let { "$it " + stringResource(R.string.ap_days_left) },
    // "serbest kalır" is an escrow word: on open account no money is held and
    // what the clock ends is the right to object
    l.releaseDue?.let(WorkisClock::stamp)?.takeIf { it.isNotEmpty() }?.let {
        stringResource(if (l.moneyPath == "open_account") R.string.ap_window_ends else R.string.ap_release_due) + " $it"
    },
    l.due?.let(WorkisClock::stamp)?.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.ap_with_coordinator) + " $it" },
).joinToString(" · ")

/** The money's fate in the server's own words, with the invoice it hangs on. */
private fun moneyLine(l: ApLine): String? {
    val words = l.moneyWords?.takeIf { it.isNotEmpty() } ?: return null
    val invoice = l.invoice?.takeIf { it.isNotEmpty() } ?: return words
    return "$words · $invoice"
}

@Composable
private fun Section(title: String, count: Int, content: @Composable () -> Unit) {
    if (count == 0) return
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "${title.capitals()} · $count",
            fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.sp,
            color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
private fun ApCard(title: String, sub: String, words: String? = null, onDoor: (() -> Unit)? = null, actions: @Composable () -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(16.dp))
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // ledger 299: when the server names the place, the head is the door to it — a faint chevron says so
        Row(
            (if (onDoor != null) Modifier.fillMaxWidth().clickable(onClick = onDoor) else Modifier.fillMaxWidth()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (sub.isNotEmpty()) Text(sub, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp, color = colors.faint, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (onDoor != null) Icon(
                androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = colors.faint, modifier = Modifier.size(18.dp),
            )
        }
        // printed as it arrives: whether the money is held or the invoice runs
        // is a fact of this order, not a sentence for the app to compose
        words?.takeIf { it.isNotEmpty() }?.let {
            Text(it, fontSize = 12.sp, lineHeight = 17.sp, color = colors.muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { actions() }
    }
}

@Composable
private fun Action(label: String, destructive: Boolean = false, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Text(
        label, fontSize = 13.sp, fontWeight = FontWeight.Medium,
        color = if (destructive) colors.danger else colors.accentText,
        modifier = Modifier.clickable(onClick = onClick),
    )
}

/**
 * Ledger 301: what waits on one order, on that order's page — a small muted caption (the Onaylar section's name),
 * the line's name, the other side's words in quotes, the server's money sentence, then the door. The SAME forms,
 * doors and questions as Onaylar's cards (this file's `ApFormSheet` / `ApConfirm`, the same view model).
 * `onLinePlaced` reports where a line's row stands (the page scrolls to the one its target named).
 */
@Composable
internal fun OrderWaitingRows(
    rows: List<ai.workis.jowi.data.OrderWaitRow>,
    vm: ApprovalsViewModel,
    onLinePlaced: (String, androidx.compose.ui.layout.LayoutCoordinates) -> Unit = { _, _ -> },
) {
    if (rows.isEmpty()) return
    val colors = WorkisTheme.colors
    var form by remember { mutableStateOf<ApForm?>(null) }
    var confirm by remember { mutableStateOf<ApConfirm?>(null) }
    val resolveTitle = stringResource(R.string.ap_resolve)
    val returnTitle = stringResource(R.string.ap_return_request)
    val acceptTitle = stringResource(R.string.ap_overdue_accept)
    val cancelTitle = stringResource(R.string.ap_overdue_cancel)
    val cancelBody = payWords(R.string.ap_overdue_cancel_confirm, R.string.ap_overdue_cancel_confirm_open)
    val amendBody = stringResource(R.string.term_confirm_amend_body)
    val previous = stringResource(R.string.term_previous)
    val daysLeft = stringResource(R.string.ap_days_left)
    @Composable
    fun door(label: String, quiet: Boolean = false, destructive: Boolean = false, onClick: () -> Unit) {
        Text(
            label, fontSize = 14.sp, fontWeight = if (quiet) FontWeight.Normal else FontWeight.Medium,
            color = if (destructive) colors.danger else if (quiet) colors.muted else colors.accentText,
            modifier = Modifier.clickable(enabled = !vm.busy, onClick = onClick).padding(vertical = 4.dp),
        )
    }
    @Composable
    fun said(words: String?) {
        words?.takeIf { it.isNotEmpty() }?.let {
            Text("“$it”", fontSize = 13.sp, lineHeight = 18.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = colors.ink)
        }
    }
    rows.forEach { r ->
        val l = r.line
        Column(
            Modifier.fillMaxWidth().then(
                l?.lineId?.takeIf { it.isNotEmpty() }?.let { id -> Modifier.onGloballyPositioned { c -> onLinePlaced(id, c) } } ?: Modifier,
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(when (r.kind) {
                    "overdue" -> R.string.ap_overdue
                    "objection" -> R.string.ap_objection
                    "returnDecision" -> R.string.ap_return_decision
                    "warranty" -> R.string.ap_warranty
                    else -> R.string.ap_return_offer
                }),
                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.muted,
            )
            l?.name?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 14.sp, lineHeight = 19.sp, color = colors.ink) }
            when (r.kind) {
                "overdue" -> r.overdue?.let { o ->
                    val shown = o.proposal?.display?.takeIf { it.isNotEmpty() }
                    if (shown != null) {
                        val prev = o.proposal?.prev?.takeIf { it.isNotEmpty() }
                        Text(shown + prev?.let { " · $previous: $it" }.orEmpty(), fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink)
                        // a second signature on a signed contract: it asks first
                        door(acceptTitle) {
                            confirm = ApConfirm(acceptTitle, (prev?.let { "$it → " }.orEmpty()) + shown + "\n\n" + amendBody, destructive = false) {
                                o.orderId?.let { vm.acceptNewDate(it) }
                            }
                        }
                    }
                    door(cancelTitle, destructive = true) {
                        confirm = ApConfirm(cancelTitle, cancelBody, destructive = true) { o.orderId?.let { vm.delayCancel(it) } }
                    }
                }
                "objection" -> if (l != null) {
                    said(l.reason)
                    moneyLine(l)?.let { Text(it, fontSize = 12.sp, lineHeight = 17.sp, color = colors.muted) }
                    door(resolveTitle) { l.lineId?.let { form = ApForm(resolveTitle, it, "objectionResolve") } }
                }
                "returnDecision" -> if (l != null) {
                    said(l.reason)
                    door(resolveTitle) { l.lineId?.let { form = ApForm(resolveTitle, it, "returnDecision") } }
                }
                "warranty" -> if (l != null) {
                    l.description?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink) }
                    l.discoveredOn?.takeIf { it.isNotEmpty() }?.let { Text(WorkisClock.day(it), fontFamily = WorkisMono, fontSize = 10.sp, color = colors.faint) }
                    door(resolveTitle) { l.lineId?.let { form = ApForm(resolveTitle, it, "warranty") } }
                }
                else -> if (l != null) {
                    l.daysLeft?.let { Text("$it $daysLeft", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint) }
                    // a right, not a move: quiet
                    door(returnTitle, quiet = true) { l.lineId?.let { form = ApForm(returnTitle, it, "returnRequest") } }
                }
            }
        }
    }
    confirm?.let { c -> ConfirmDialog(c.title, c.body, c.destructive, onDismiss = { confirm = null }) { c.run() } }
    form?.let { f -> ApFormSheet(f, vm) { form = null } }
}

/** The one small form: a reason, or a decision + note (+ amount, + call the courier). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApFormSheet(f: ApForm, vm: ApprovalsViewModel, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    var reason by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var callCargo by remember { mutableStateOf(false) }
    var choice by remember {
        mutableStateOf(
            when (f.kind) {
                "returnDecision" -> "approve"
                "objectionResolve" -> "reduction"
                "warranty" -> "repair"
                else -> ""
            },
        )
    }
    val choices: List<Pair<String, Int>> = when (f.kind) {
        "returnDecision" -> listOf("approve" to R.string.ap_approve, "reject" to R.string.ap_reject)
        "objectionResolve" -> listOf("reduction" to R.string.ap_reduction, "return" to R.string.ap_return, "reject" to R.string.ap_reject)
        "warranty" -> listOf("repair" to R.string.ap_repair, "replace" to R.string.ap_replace, "reduction" to R.string.ap_reduction, "reject" to R.string.ap_reject)
        else -> emptyList()
    }
    val needsAmount = choice == "reduction"
    val wantsReason = f.kind == "objection" || f.kind == "returnRequest"
    val canSend = if (wantsReason) reason.isNotBlank() else choice.isNotEmpty()

    ModalBottomSheet(onDismissRequest = onClose, containerColor = colors.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(f.title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink, modifier = Modifier.weight(1f))
                TextButton(enabled = canSend, onClick = {
                    when (f.kind) {
                        "objection" -> vm.objection(f.lineId, reason)
                        "returnRequest" -> vm.requestReturn(f.lineId, reason)
                        "returnDecision" -> vm.returnDecision(f.lineId, choice, note, callCargo)
                        "objectionResolve" -> vm.objectionResolve(f.lineId, choice, amount, note)
                        "warranty" -> vm.warrantyDecision(f.lineId, choice, amount, note)
                    }
                    onClose()
                }) { Text(stringResource(R.string.done), color = if (canSend) colors.accentText else colors.faint, fontWeight = FontWeight.SemiBold) }
            }
            if (choices.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { (value, res) ->
                        val on = choice == value
                        Text(
                            stringResource(res),
                            fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (on) colors.ink else colors.muted,
                            modifier = Modifier
                                .background(if (on) colors.ink.copy(alpha = 0.10f) else colors.ink.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                                .clickable { choice = value }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
            FormSection(null) {
                if (wantsReason) {
                    FormRow("", reason, { reason = it }, {}, false, placeholder = stringResource(R.string.ap_reason), stacked = true, minLines = 2, maxLines = 5)
                } else {
                    FormRow("", note, { note = it }, {}, false, placeholder = stringResource(R.string.ap_note), stacked = true, minLines = 2, maxLines = 5)
                    if (needsAmount) {
                        FormRow(stringResource(R.string.ap_amount), amount, { amount = it }, {}, false, placeholder = "—", mono = true, keyboardType = KeyboardType.Decimal)
                    }
                    if (f.kind == "returnDecision" && choice == "approve") {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(stringResource(R.string.ap_call_cargo), fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                            Switch(checked = callCargo, onCheckedChange = { callCargo = it }, colors = SwitchDefaults.colors(checkedTrackColor = colors.blue))
                        }
                    }
                }
            }
        }
    }
}
