package ai.workis.jowi.ui.screens.partner

import ai.workis.jowi.data.WorkisClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.LedgerAccount
import ai.workis.jowi.data.LedgerOpenInvoice
import ai.workis.jowi.data.LedgerOrderGroup
import ai.workis.jowi.data.WorkisFeeInvoice
import ai.workis.jowi.data.WorkisFees
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.jsonBody
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.readingStep
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.theme.Beige
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch

/**
 * Cari — the web /workis/panel/cari/ twin (`GET ledger/`, 2026-09-30): every
 * current account this firm is a party to, as buyer and as seller; one row per
 * order that opens into its movements; the open invoices under the account.
 * Every amount and every state word is the server's — nothing here adds,
 * subtracts or decides a state. Ledger 164: an open invoice carries its payee,
 * its official number and the doors its flags open (collected · paid-declared ·
 * official); Workis's own invoices (`workisFees`) stand on top.
 */
class LedgerViewModel : ViewModel() {
    var accounts by mutableStateOf<List<LedgerAccount>?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var refreshing by mutableStateOf(false)
        private set
    /** Ledger 164: Workis's own invoices to this firm (only without a firm filter). */
    var fees by mutableStateOf<WorkisFees?>(null)
        private set
    /** The last door's sentence — the server's `message` or its refusal — as the beige note on top. */
    var note by mutableStateOf<String?>(null)
        private set

    /** A `cariFirm` key as the server sent it: the accounts with that one firm. null = every account. */
    private var firm: String? = null

    /** The screen opens for `key`; another firm's rows never stand in while the new ones are read. */
    fun open(key: String?) {
        val k = key?.takeIf { it.isNotEmpty() }
        if (k != firm) { firm = k; accounts = null; fees = null; note = null; loadError = null }
        load()
    }

    fun load() {
        val asked = firm
        viewModelScope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.ledger(asked) }
            if (asked != firm) return@launch
            refreshing = false
            if (r != null) { accounts = r.accounts.orEmpty(); fees = r.workisFees; loadError = null } else if (accounts == null) loadError = err
        }
    }

    /**
     * One open-account door (ledger 164): `collected` / `paid-declared` take an optional `ref`
     * (left out when empty), `official` the number. The answer's sentence becomes the note and
     * the ledger is read again.
     */
    fun act(invoiceId: String, door: String, typed: String) {
        val t = typed.trim()
        if (door == "official" && t.isEmpty()) return
        val body = if (door == "official") jsonBody("number" to t) else jsonBody("ref" to t.takeIf { it.isNotEmpty() })
        viewModelScope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.invoiceAction(invoiceId, door, body) }
            note = (if (r?.success == true) r.message else r?.error ?: r?.message)?.takeIf { it.isNotEmpty() } ?: err
            load()
        }
    }

    fun refresh() { refreshing = true; load() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(vm: LedgerViewModel, firm: String? = null, onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    LaunchedEffect(firm) { vm.open(firm) }
    // ledger 250: the page's own labels for Jowi; the scope reads the page's name
    val jowiCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        ai.workis.jowi.data.ScreenContext.setPage("ledger")
        ai.workis.jowi.data.ScreenContext.set(
            ai.workis.jowi.data.TradeScreenLabels.LEDGER, visible = ai.workis.jowi.data.TradeScreenLabels.ledger(jowiCtx::getString),
            title = jowiCtx.getString(R.string.cari_title),
        )
    }
    // one open-account door waiting for its one line (a receipt no., an invoice no.)
    var act by remember { mutableStateOf<Pair<LedgerOpenInvoice, String>?>(null) }
    var actText by remember { mutableStateOf("") }
    ConsoleSub(stringResource(R.string.cari_title), onBack) {
        val accounts = vm.accounts
        ai.workis.jowi.ui.components.ChangesWatch("orders") { vm.load() } // changes/ (ledger 86)
        when {
            accounts == null && vm.loadError != null -> Text(vm.loadError.orEmpty(), fontSize = 13.sp, color = colors.danger)
            accounts == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> PullToRefreshBox(isRefreshing = vm.refreshing, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    vm.note?.takeIf { it.isNotEmpty() }?.let { n -> item { NoteBand(n) } }
                    vm.fees?.let { f -> if (feesShown(f)) item { FeesSection(f) } }
                    if (accounts.isEmpty()) item {
                        Text(stringResource(R.string.cari_empty), fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(4.dp))
                    }
                    items(accounts) { a ->
                        AccountSection(a) { i, door -> actText = if (door == "official") i.officialNumber.orEmpty() else ""; act = i to door }
                    }
                    item { Spacer(Modifier.height(30.dp)) }
                }
            }
        }
    }
    act?.let { (i, door) ->
        AlertDialog(
            onDismissRequest = { act = null },
            title = { Text(actTitle(door), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    i.number?.takeIf { it.isNotEmpty() }?.let { Text(it, fontFamily = WorkisMono, fontSize = 12.sp, color = colors.muted) }
                    OutlinedTextField(
                        actText, { actText = it }, singleLine = true,
                        placeholder = { Text(stringResource(if (door == "official") R.string.cari_official_no else R.string.cari_ref_hint), fontSize = 14.sp, color = colors.faint) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = colors.ink).readingStep(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.accentText, unfocusedBorderColor = colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                val ok = door != "official" || actText.isNotBlank()
                TextButton(onClick = { act = null; i.id?.let { vm.act(it, door, actText) } }, enabled = ok) {
                    Text(stringResource(R.string.done), color = if (ok) colors.accentText else colors.faint, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { act = null }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
            containerColor = colors.surface,
        )
    }
}

@Composable
private fun actTitle(door: String): String = stringResource(
    when (door) { "collected" -> R.string.cari_collected; "paid-declared" -> R.string.cari_declare_paid; else -> R.string.cari_official_no },
)

@Composable
private fun AccountSection(a: LedgerAccount, onAct: (LedgerOpenInvoice, String) -> Unit) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // counterparty · role word · currency · balance
        Column(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
            Text(a.counterparty ?: "—", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(
                        a.roleLabel?.takeIf { it.isNotBlank() } ?: stringResource(if (a.role == "seller") R.string.cari_as_seller else R.string.cari_as_buyer),
                        a.currency,
                    ).joinToString(" · "),
                    fontSize = 12.sp, color = colors.muted, modifier = Modifier.weight(1f),
                )
                Text(stringResource(R.string.cari_balance) + " ", fontSize = 12.sp, color = colors.muted)
                Text(WorkisMoney.text(a.balance, a.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
            }
        }
        val groups = a.orders.orEmpty()
        val invoices = a.openInvoices.orEmpty()
        if (groups.isNotEmpty() || invoices.isNotEmpty()) SurfaceCard {
            groups.forEachIndexed { i, g ->
                if (i > 0) HorizontalDivider(color = colors.border)
                OrderGroupRow(g, a.currency)
            }
            if (invoices.isNotEmpty()) {
                if (groups.isNotEmpty()) HorizontalDivider(color = colors.border)
                Text(stringResource(R.string.cari_open_invoices), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
                invoices.forEach { InvoiceRow(it, onAct) }
            }
        }
    }
}

/** One row per order (po · state words · balance); a tap opens its movements. */
@Composable
private fun OrderGroupRow(g: LedgerOrderGroup, currency: String?) {
    val colors = WorkisTheme.colors
    var open by rememberSaveable(g.orderId ?: g.po) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(g.po ?: "—", fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
                val movements = stringResource(R.string.cari_movements_word)
                Text(
                    listOfNotNull(g.state, g.movements?.let { "$it $movements" }).filter { it.isNotEmpty() }.joinToString(" · "),
                    fontSize = 12.sp, color = colors.muted,
                )
            }
            Text(WorkisMoney.text(g.balance, currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
            Spacer(Modifier.width(6.dp))
            Text(if (open) "▾" else "▸", fontSize = 12.sp, color = colors.faint)
        }
        if (open) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Figure(stringResource(R.string.cari_invoiced), g.invoiced, currency)
                Figure(stringResource(R.string.cari_paid), g.paid, currency)
            }
            val balanceWord = stringResource(R.string.cari_balance)
            g.rows.orEmpty().forEach { r ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(r.typeLabel ?: r.type.orEmpty(), fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink, modifier = Modifier.weight(1f))
                        Text(WorkisMoney.text(r.amount, null), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            listOfNotNull(r.at?.let(WorkisClock::day), r.note, r.extra).filter { it.isNotEmpty() }.joinToString(" · "),
                            fontSize = 11.sp, color = colors.muted, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("$balanceWord ${WorkisMoney.text(r.balance, null)}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint)
                    }
                }
            }
        }
    }
}

@Composable
private fun Figure(label: String, value: Double?, currency: String?) {
    val colors = WorkisTheme.colors
    Column {
        Text(label, fontSize = 11.sp, color = colors.muted)
        Text(WorkisMoney.text(value, currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.ink)
    }
}

/** Overdue / disputed are words with an icon — colour never carries them alone. */
@Composable
private fun InvoiceRow(i: LedgerOpenInvoice, onAct: (LedgerOpenInvoice, String) -> Unit) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row {
            Text(i.number ?: "—", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.ink, modifier = Modifier.weight(1f))
            Text(WorkisMoney.text(i.total, i.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            i.dueDate?.let { Text(stringResource(R.string.cari_due) + " " + WorkisClock.day(it), fontSize = 11.sp, color = colors.muted) }
            if (i.overdue == true) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(WorkisIcons.Warning, contentDescription = null, tint = colors.danger, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(stringResource(R.string.cari_overdue), fontSize = 11.sp, color = colors.danger)
            }
            if (i.disputed == true) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(WorkisIcons.Shield, contentDescription = null, tint = Beige, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(stringResource(R.string.cari_disputed), fontSize = 11.sp, color = Beige)
            }
        }
        i.officialNumber?.takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.cari_official_no) + ": " + it, fontSize = 11.sp, color = colors.muted)
        }
        // the account the buyer pays into — the server's words, selectable for the bank app
        i.payee?.takeIf { it.isNotEmpty() }?.let {
            SelectionContainer { Text(stringResource(R.string.cari_payee) + ": " + it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.ink) }
        }
        // what this seat may do, from the server's flags — borderless words, never a fill
        if (i.canCollect == true || i.canDeclarePaid == true || i.canBindOfficial == true) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 2.dp)) {
                if (i.canCollect == true) ActWord(stringResource(R.string.cari_collected)) { onAct(i, "collected") }
                if (i.canDeclarePaid == true) ActWord(stringResource(R.string.cari_declare_paid)) { onAct(i, "paid-declared") }
                if (i.canBindOfficial == true) ActWord(stringResource(R.string.cari_official_no)) { onAct(i, "official") }
            }
        }
    }
}

@Composable
private fun ActWord(title: String, onClick: () -> Unit) {
    Text(
        title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = WorkisTheme.colors.accentText,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
    )
}

private fun feesShown(f: WorkisFees): Boolean =
    f.invoices.orEmpty().isNotEmpty() || f.accrued.orEmpty().any { (it.total ?: 0.0) != 0.0 } || !f.blocked.isNullOrEmpty()

/**
 * Workis's own invoices to this firm (ledger 164): subscription and service fee in one list —
 * the blocked sentence on top, what has accrued per currency, each invoice with its state as
 * icon + word, and the account Workis is paid into while one is unpaid.
 */
@Composable
private fun FeesSection(f: WorkisFees) {
    val colors = WorkisTheme.colors
    val invoices = f.invoices.orEmpty()
    val accrued = f.accrued.orEmpty().filter { (it.total ?: 0.0) != 0.0 }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.cari_workis_invoices), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
        f.blocked?.takeIf { it.isNotEmpty() }?.let { b ->
            Row(
                Modifier.fillMaxWidth().background(colors.beigeBg, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(WorkisIcons.Warning, contentDescription = null, tint = Beige, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                Spacer(Modifier.width(6.dp))
                Text(b, fontSize = 13.sp, lineHeight = 18.sp, color = Beige)
            }
        }
        if (accrued.isNotEmpty() || invoices.isNotEmpty()) SurfaceCard {
            accrued.forEach { a ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.cari_fee_accrued), fontSize = 13.sp, color = colors.muted, modifier = Modifier.weight(1f))
                    Text(WorkisMoney.text(a.total, a.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
                }
            }
            invoices.forEachIndexed { n, i ->
                if (n > 0 || accrued.isNotEmpty()) HorizontalDivider(color = colors.border)
                FeeInvoiceRow(i)
            }
            f.payInto?.takeIf { it.isNotEmpty() && invoices.any { i -> i.status != "paid" } }?.let {
                HorizontalDivider(color = colors.border)
                SelectionContainer { Text(stringResource(R.string.cari_payee) + ": " + it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.ink) }
            }
        }
    }
}

@Composable
private fun FeeInvoiceRow(i: WorkisFeeInvoice) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row {
            Text(i.number ?: "—", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.ink, modifier = Modifier.weight(1f))
            Text(WorkisMoney.text(i.total, i.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(if (i.kind == "subscription") R.string.cari_fee_kind_subscription else R.string.cari_fee_kind_fee), fontSize = 11.sp, color = colors.muted)
            if (i.status == "paid") Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(WorkisIcons.Check, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(stringResource(R.string.cari_status_paid), fontSize = 11.sp, color = SuccessGreen)
            } else {
                i.dueDate?.let { Text(stringResource(R.string.cari_due) + " " + WorkisClock.day(it), fontSize = 11.sp, color = colors.muted) }
                if (i.overdue == true) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(WorkisIcons.Warning, contentDescription = null, tint = colors.danger, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.cari_overdue), fontSize = 11.sp, color = colors.danger)
                }
            }
        }
        i.officialNumber?.takeIf { it.isNotEmpty() }?.let {
            Text(stringResource(R.string.cari_official_no) + ": " + it, fontSize = 11.sp, color = colors.muted)
        }
    }
}
