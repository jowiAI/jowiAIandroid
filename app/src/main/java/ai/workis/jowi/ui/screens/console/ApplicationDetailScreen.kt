package ai.workis.jowi.ui.screens.console

import ai.workis.jowi.ui.theme.capitals
import ai.workis.jowi.data.WorkisClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ExperimentalMaterial3Api
import ai.workis.jowi.ui.components.ModalBottomSheet
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.readingStep
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.ui.theme.PaperWhite
import ai.workis.jowi.ui.theme.PaperInk
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.ApiResult
import ai.workis.jowi.data.AddressChange
import ai.workis.jowi.data.AddressPending
import ai.workis.jowi.data.AppReview
import ai.workis.jowi.data.ApplicationDetail
import ai.workis.jowi.data.ApplicationRow
import ai.workis.jowi.data.UpdateFieldBody
import ai.workis.jowi.data.absoluteWorkisUrl
import ai.workis.jowi.data.messageFromBody
import ai.workis.jowi.data.safeCall
import ai.workis.jowi.data.statusMessage
import ai.workis.jowi.ui.components.FormRow
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.components.PdfPages
import ai.workis.jowi.ui.components.WorkisMark
import ai.workis.jowi.ui.components.looksLikePdf
import ai.workis.jowi.ui.theme.Beige
import ai.workis.jowi.ui.theme.BeigeBg
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/**
 * Application detail — the web /console/basvuru/{id}/ page's native twin.
 * Review-before-approve: every field is inline-editable with the wizard's
 * cell-exit autosave, but the tick here is SERVER-confirmed (it lights only
 * after POST .../update/ succeeds). One field per call.
 */
class AppDetailViewModel : ViewModel() {
    var detail by mutableStateOf<ApplicationDetail?>(null)
        private set
    /**
     * The pre-check (ledger 174), apart from `detail`: after a saved field it is read again and ONLY
     * this is replaced — the form, the dirty set, the saved short name stay as they are.
     */
    var review by mutableStateOf<AppReview?>(null)
        private set
    /** Every read that may set `review` takes a number; only the newest one's answer lands. */
    private var reviewSeq = 0
    var loadError by mutableStateOf<String?>(null)
        private set
    var actionNote by mutableStateOf<String?>(null)
    /** The address the last read brought — where the field returns after a 202 (ledger 158). */
    private var emailInForce = ""
    var signedPdf by mutableStateOf<ByteArray?>(null)
    var loadingPdf by mutableStateOf(false)
        private set

    /** The SAVED short name: server value on load, edited value once its save succeeds. */
    var savedShortName by mutableStateOf<String?>(null)
        private set
    var tickField by mutableStateOf<String?>(null)
        private set

    val fields = mutableStateOf(mapOf<String, String>())
    private val dirty = mutableSetOf<String>()
    private var tickJob: Job? = null
    private var id: String? = null
    /** The partner the opening row handed along (Ortaklar, ledger 190) — before the detail answers. */
    private var rowPartnerId: String? = null

    /** A login stands behind this application's address (ledger 190: the detail's or the row's `partnerId`). */
    val hasAccount: Boolean get() = AddressChange.hasAccount(detail?.partnerId, rowPartnerId)

    /** The address-change sheet is sending (ledger 190) — one request at a time. */
    var askingAddress by mutableStateOf(false)
        private set

    /** Opened from a Sorular row (ledger 215): only the id is known; the address in force is read here. */
    fun bindId(appId: String) {
        if (id == appId) return
        id = appId
        load()
    }

    fun bind(appId: String, row: ApplicationRow) {
        if (id == appId) return
        id = appId
        rowPartnerId = row.partnerId
        load(row)
    }

    /** The address in force — what the sheet shows (the last read's, else the field's seed). */
    val addressInForce: String get() = emailInForce.ifEmpty { fields.value["email"].orEmpty() }

    /**
     * Ledger 190: the account's address change is ASKED, never a cell-exit save. 202 = nothing moved
     * (the link went to the new address, the notice to the old one): the server's sentence goes to the
     * note band, the row keeps the address in force, no tick. A refusal comes back to the sheet as the
     * server's sentence ([onDone] with it); null = asked.
     */
    fun askAddress(value: String, onDone: (refusal: String?) -> Unit) {
        val appId = id ?: return
        if (askingAddress) return
        askingAddress = true
        val lang = Graph.language.value
        viewModelScope.launch {
            val refusal: String? = try {
                val resp = Graph.api.applicationUpdate(appId, UpdateFieldBody("email", value.trim()))
                if (!resp.isSuccessful) throw HttpException(resp)
                val r = resp.body() ?: ai.workis.jowi.data.SimpleResult()
                if (r.success) {
                    fields.value = fields.value + ("email" to emailInForce)
                    dirty -= "email"
                    actionNote = r.message
                    // a 200 would mean the address moved at once (no account after all): read it again.
                    // Asked (202): only the waiting change is read again (ledger 192) — the line is the server's.
                    if (resp.code() != 202) load() else rereadAddressChange()
                    null
                } else r.error ?: r.message ?: statusMessage(-1, lang)
            } catch (e: HttpException) {
                messageFromBody(e, lang)
            } catch (e: Exception) {
                statusMessage(null, lang)
            }
            askingAddress = false
            onDone(refusal)
        }
    }

    /** The change that waits (ledger 192), from the last read; null = no line. */
    val addressPending: AddressPending? get() = detail?.addressChange?.takeIf { hasAccount }

    /** The sentence of the last ask, handed to the screen that opened the sheet from a Sorular row. */
    fun takeNote(): String? = actionNote.also { actionNote = null }

    /** After an ask: `addressChange` alone is replaced — typed fields stay; a failed read changes nothing. */
    private suspend fun rereadAddressChange() {
        val appId = id ?: return
        val r = safeCall(Graph.language.value) { Graph.api.applicationDetail(appId) }
        if (r is ApiResult.Ok) detail = detail?.copy(addressChange = r.value.addressChange) ?: r.value
    }

    fun load(row: ApplicationRow? = null) {
        val appId = id ?: return
        loadError = null
        val seq = ++reviewSeq
        viewModelScope.launch {
            when (val r = safeCall(Graph.language.value) { Graph.api.applicationDetail(appId) }) {
                is ApiResult.Ok -> {
                    val d = r.value
                    detail = d
                    if (seq == reviewSeq) review = d.review
                    savedShortName = d.shortName
                    emailInForce = d.email ?: row?.email ?: ""
                    // seeding isn't a user edit — nothing goes dirty
                    fields.value = mapOf(
                        "shortName" to (d.shortName ?: row?.shortName ?: ""),
                        "email" to (d.email ?: row?.email ?: ""),
                        "sector" to (d.sector ?: ""),
                        "city" to (d.city ?: row?.city ?: ""),
                        "taxNumber" to (d.taxNumber ?: row?.vkn ?: ""),
                        "taxOffice" to (d.taxOffice ?: ""),
                        "entityType" to (d.entityType ?: ""),
                        "address" to (d.address ?: ""),
                        "catalogFormats" to (d.catalogFormats ?: ""),
                    )
                    dirty.clear()
                }
                is ApiResult.Err -> loadError = r.message
            }
        }
    }

    fun edit(field: String, value: String) {
        fields.value = fields.value + (field to value)
        dirty += field
    }

    /** Cell exit → one POST; the tick lights only on success. */
    fun commit(field: String) {
        val appId = id ?: return
        if (!dirty.remove(field)) return
        // an account's address never saves on cell exit (ledger 190) — it is asked from its own sheet
        if (field == "email" && !AddressChange.emailSavesOnExit(hasAccount)) return
        val value = fields.value[field] ?: return
        val lang = Graph.language.value
        viewModelScope.launch {
            try {
                val resp = Graph.api.applicationUpdate(appId, UpdateFieldBody(field, value))
                if (!resp.isSuccessful) throw HttpException(resp)
                val r = resp.body() ?: ai.workis.jowi.data.SimpleResult()
                if (r.success && field == "email" && resp.code() == 202) {
                    // a firm with an account (ledger 158): nothing changed yet — the new address must
                    // confirm through its link. The field goes back to the address in force, the
                    // server's sentence is shown and no tick is drawn; the next read brings the new one.
                    fields.value = fields.value + ("email" to emailInForce)
                    dirty -= "email"
                    actionNote = r.message
                } else if (r.success) {
                    if (field == "shortName") savedShortName = value
                    // a corrected field may settle what the pre-check asked for
                    rereadReview()
                    tickJob?.cancel()
                    tickField = field
                    tickJob = launch {
                        delay(1400)
                        if (tickField == field) tickField = null
                    }
                } else {
                    actionNote = r.message ?: r.error ?: statusMessage(-1, lang)
                }
            } catch (e: HttpException) {
                actionNote = messageFromBody(e, lang)
            } catch (e: Exception) {
                actionNote = statusMessage(null, lang)
            }
        }
    }

    /**
     * Ledger 174: the detail read again after a saved field, and ONLY its `review` taken — never
     * `load()`, which re-seeds the form under the reader's fingers. A failed read changes nothing;
     * an older read landing after a newer one is dropped.
     */
    private fun rereadReview() {
        val appId = id ?: return
        val seq = ++reviewSeq
        viewModelScope.launch {
            val r = safeCall(Graph.language.value) { Graph.api.applicationDetail(appId) }
            if (r is ApiResult.Ok && seq == reviewSeq) review = r.value.review
        }
    }

    /** signedPdfUrl is a TOKEN-AUTH endpoint — fetched by us, shown natively. */
    fun openSignedPdf(path: String) {
        if (loadingPdf) return
        loadingPdf = true
        viewModelScope.launch {
            val bytes = runCatching {
                withContext(Dispatchers.IO) { Graph.api.download(absoluteWorkisUrl(path)).use { it.bytes() } }
            }.getOrNull()
            if (bytes != null && looksLikePdf(bytes)) signedPdf = bytes
            else actionNote = statusMessage(null, Graph.language.value)
            loadingPdf = false
        }
    }
}

@Composable
fun ApplicationDetailScreen(console: ConsoleViewModel, row: ApplicationRow, onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    val appId = row.applicationId
    if (appId == null) { // a row without an id has nothing to review
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val vm: AppDetailViewModel = viewModel(key = "app-detail-$appId")
    LaunchedEffect(appId) { vm.bind(appId, row) }
    val detail = vm.detail
    val fields by vm.fields
    // `workis.console.seat` (ledger 158 / 190): a field lead's e-mail row is locked and it is never
    // offered the address change — the server's own seat label, never the role
    val workspaces by Graph.workspaces.value.collectAsState()
    val consoleSeat = workspaces?.workis?.consoleValue?.seat
    var askingAddress by remember { mutableStateOf(false) }

    // Title follows the SAVED short name — never the list row's snapshot,
    // which goes stale on the first edit.
    val title = vm.savedShortName?.trim().takeUnless { it.isNullOrEmpty() }
        ?: row.shortName?.takeIf { it.isNotEmpty() }
        ?: row.company.orEmpty()

    ConsoleSub(
        title = title,
        onBack = onBack,
        trailing = { PrimaryAction(console, vm, row) },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Header(row, detail)

            vm.actionNote?.let {
                Text(
                    it,
                    fontSize = 13.sp, lineHeight = 18.sp, color = Beige,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BeigeBg, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                )
            }

            when {
                detail != null -> {
                    ReviewCard(vm.review)
                    FieldsCard(vm, fields, editable = detail.canEdit ?: true, consoleSeat = consoleSeat)
                    AgreementCard(vm, detail)
                    PriorQuestionsCard(detail)
                    // the last card on the page (ledger 191): used a few times a year
                    AccountAddressCard(vm.hasAccount, consoleSeat) { askingAddress = true }
                }
                vm.loadError != null -> Column(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(vm.loadError.orEmpty(), color = colors.danger, fontSize = 14.sp)
                    TextButton(onClick = { vm.load() }) {
                        Text(stringResource(R.string.retry), color = colors.accentText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
                else -> Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                    WorkisMark(size = 26, breathing = true)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }

    if (askingAddress) {
        AddressChangeSheet(vm, onClose = { askingAddress = false })
    }

    vm.signedPdf?.let { data ->
        Dialog(
            onDismissRequest = { vm.signedPdf = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(Modifier.fillMaxSize().background(PaperWhite)) {
                Row(Modifier.fillMaxWidth().padding(8.dp)) {
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { vm.signedPdf = null }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.done), tint = PaperInk)
                    }
                }
                PdfPages(data, Modifier.fillMaxSize(), spinnerColor = PaperInk)
            }
        }
    }
}

/** Review → approve on one screen: create partner, or approve a pending one. */
@Composable
private fun PrimaryAction(console: ConsoleViewModel, vm: AppDetailViewModel, row: ApplicationRow) {
    val d = vm.detail
    val partnerId = d?.partnerId ?: row.partnerId
    val partnerStatus = d?.partnerStatus ?: row.partnerStatus
    val appId = row.applicationId ?: return
    val busy = console.busyId != null
    val role = d?.role ?: row.role
    val (label, action) = when {
        partnerId == null && role == "expert" -> R.string.approve_expert to {
            console.approveExpert(appId) { vm.actionNote = it; vm.load() }
        }
        partnerId == null -> R.string.create_partner to {
            console.createPartner(appId) { vm.actionNote = it; vm.load() }
        }
        partnerStatus == "pending" -> R.string.approve to {
            console.approvePartner(partnerId) { vm.actionNote = it; vm.load() }
        }
        else -> return
    }
    Button(
        onClick = action,
        enabled = !busy,
        colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = Modifier.height(36.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = OnKiremitFill)
        } else {
            Text(stringResource(label), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Header(row: ApplicationRow, detail: ApplicationDetail?) {
    val colors = WorkisTheme.colors
    val selling = ai.workis.jowi.data.ConsoleSelling.from(detail?.selling)
    val buyerOnly = stringResource(R.string.console_selling_buyer_only)
    val both = stringResource(R.string.console_selling_both)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(row.company ?: detail?.company ?: "—", fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = colors.ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // ledger 333: an opened firm's sides stand where the application's role stood; no chip from the list row
            if (selling != null) Chip((if (selling.sells) both else buyerOnly).capitals(), colors.accentText)
            else if (detail != null) (detail.roleLabel?.takeIf { it.isNotBlank() }?.capitals() ?: detail.role?.takeIf { it.isNotEmpty() }?.uppercase())
                ?.let { Chip(it, colors.accentText) }
            // ledger 335: an opened account says so in the pre-check line — no status chip beside it
            if (detail?.review?.state != "active")
                (detail?.statusLabel?.takeIf { it.isNotBlank() }?.capitals() ?: detail?.status?.takeIf { it.isNotEmpty() }?.uppercase())?.let { Chip(it, Beige) }
            (detail?.resolvedAppliedAt ?: row.appliedAt)?.let {
                Text(WorkisClock.day(it), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint)
            }
            Spacer(Modifier.weight(1f))
            (detail?.confidence ?: row.confidence)?.let {
                Text("AI " + "%.2f".format(java.util.Locale.ROOT, it), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint)
            }
        }
        selling?.text?.takeIf { it.isNotEmpty() && it != buyerOnly }?.let {
            Text(it, fontSize = 12.sp, lineHeight = 17.sp, color = colors.muted)
        }
    }
}

@Composable
private fun Chip(text: String, color: Color) {
    Text(
        text,
        fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp,
        color = color,
        modifier = Modifier
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

@Composable
private fun FieldsCard(vm: AppDetailViewModel, fields: Map<String, String>, editable: Boolean, consoleSeat: String?) {
    // a field lead may not change an application's e-mail (ledger 158; the server answers 403
    // anyway) — the row is shown locked to that seat, keyed on the server's own seat label.
    // A firm with an account (ledger 190): the address IS the account — its own label, locked for
    // every seat, never saved on cell exit; the change is asked from the card below.
    val account = vm.hasAccount
    @Composable
    fun row(
        field: String, labelRes: Int, keyboard: KeyboardType = KeyboardType.Text,
        mono: Boolean = false, multiline: Boolean = false, locked: Boolean = false, saves: Boolean = true,
    ) = FormRow(
        label = stringResource(labelRes),
        value = fields[field].orEmpty(),
        onChange = { vm.edit(field, it) },
        onCommit = { if (saves) vm.commit(field) },
        tick = vm.tickField == field,
        keyboardType = keyboard,
        mono = mono,
        stacked = multiline,
        minLines = 1,
        maxLines = 4,
        locked = locked,
        frozen = !editable, // approved applications freeze (server 403s edits anyway)
    )
    FormSection(null) {
        row("shortName", R.string.f_short_name)
        row(
            "email", if (account) R.string.account_email_label else R.string.email_label,
            keyboard = KeyboardType.Email, mono = true,
            locked = AddressChange.emailLocked(account, consoleSeat),
            saves = AddressChange.emailSavesOnExit(account),
        )
        // ledger 192: the change that waits, its own row right under the account's address
        vm.addressPending?.let { AddressPendingLine(it, Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) }
        row("sector", R.string.f_sector, multiline = true)
        row("city", R.string.f_city)
        // legal identity from the tax certificate — server refuses writes
        row("taxNumber", R.string.f_tax_number, mono = true, locked = true)
        row("taxOffice", R.string.f_tax_office)
        row("entityType", R.string.f_entity_type)
        row("address", R.string.f_address, multiline = true)
        row("catalogFormats", R.string.f_catalog_formats)
    }
}

/**
 * Ledger 190: under the fields, only on a firm with an account — the seal sentence and, unless the
 * seat is a field lead, the bordered door to the address change (never a fill: the bar's action owns it).
 */
@Composable
private fun AccountAddressCard(hasAccount: Boolean, consoleSeat: String?, onAsk: () -> Unit) {
    if (!hasAccount) return
    val colors = WorkisTheme.colors
    EvidenceCard {
        Text(stringResource(R.string.account_email_seal), fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
        if (AddressChange.mayAsk(hasAccount, consoleSeat)) {
            TextButton(
                onClick = onAsk,
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.height(36.dp).border(1.dp, colors.border, CircleShape),
            ) {
                Icon(WorkisIcons.Envelope, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.account_email_ask), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText)
            }
        }
    }
}

/**
 * Ledger 190: the desk ASKS; nothing changes here. The address in force, the new one, the footer;
 * confirm once the text has an "@", busy-guarded. Asked → the sheet closes and the server's sentence
 * is the detail's note; a refusal stays here in the server's words, the typed value kept.
 */
/**
 * Ledger 215: a Sorular row's address request opens the SAME sheet for its application, the new
 * address written. Nothing is sent until the sheet's own button; asked → [onAsked] with the
 * server's sentence.
 */
@Composable
fun AddressAskFromQuestion(ask: ai.workis.jowi.data.AddressAsk, onAsked: (String?) -> Unit, onClose: () -> Unit) {
    val vm: AppDetailViewModel = viewModel(key = "app-detail-${ask.applicationId}")
    LaunchedEffect(ask.applicationId) { vm.bindId(ask.applicationId) }
    AddressChangeSheet(vm, prefill = ask.new, onAsked = { onAsked(vm.takeNote()) }, onClose = onClose)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddressChangeSheet(vm: AppDetailViewModel, prefill: String = "", onAsked: () -> Unit = {}, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    var address by remember { mutableStateOf(prefill) }
    val focus = remember { FocusRequester() }
    var refusal by remember { mutableStateOf<String?>(null) }
    val busy = vm.askingAddress
    val well = if (colors.isDark) colors.canvas else androidx.compose.ui.graphics.Color.Transparent
    ModalBottomSheet(
        onDismissRequest = { if (!busy) onClose() },
        containerColor = colors.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !vm.askingAddress }),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.account_email_ask_title), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            // the address in force under its label, whole (ledger 191)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.account_email_in_force), fontSize = 13.sp, color = colors.muted)
                SelectionContainer {
                    Text(
                        vm.addressInForce.ifEmpty { "—" },
                        fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.ink,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            // the row says what it is and that it can be written (ledger 216): a small label above,
            // a muted pencil at its end that puts the cursor in the field
            Text(stringResource(R.string.account_email_new), fontSize = 12.sp, color = colors.muted)
            OutlinedTextField(
                value = address,
                onValueChange = { address = it; refusal = null },
                placeholder = { Text(stringResource(R.string.account_email_new), color = colors.faint) },
                trailingIcon = {
                    IconButton(onClick = { focus.requestFocus() }, enabled = !busy) {
                        Icon(WorkisIcons.Pencil, contentDescription = stringResource(R.string.account_email_new), tint = colors.muted, modifier = Modifier.size(16.dp))
                    }
                },
                singleLine = true,
                enabled = !busy,
                textStyle = TextStyle(fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = colors.ink).readingStep(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Kiremit500,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink,
                    cursorColor = colors.blue,
                    // DARK only (ledger 216): the sheet stands on `surface`, its field is a well on `canvas`
                    focusedContainerColor = well, unfocusedContainerColor = well, disabledContainerColor = well,
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            Text(stringResource(R.string.account_email_ask_sub), fontSize = 12.sp, lineHeight = 17.sp, color = colors.muted)
            // written from the firm's own request (ledger 215): a note — beige ink on the beige band (216)
            if (prefill.isNotEmpty()) {
                Text(
                    stringResource(R.string.address_ask_from_request, vm.addressInForce.ifEmpty { "—" }, prefill),
                    fontSize = 13.sp, lineHeight = 18.sp, color = colors.beige,
                    modifier = Modifier.fillMaxWidth().background(colors.beigeBg, RoundedCornerShape(12.dp)).padding(12.dp),
                )
            }
            refusal?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClose, enabled = !busy) {
                    Text(stringResource(R.string.cancel), color = colors.muted, fontSize = 15.sp)
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        refusal = null
                        vm.askAddress(address) { sentence ->
                            if (sentence == null) { onAsked(); onClose() } else refusal = sentence
                        }
                    },
                    enabled = !busy && AddressChange.canSend(address),
                    colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
                    modifier = Modifier.height(46.dp),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = OnKiremitFill)
                    else Text(stringResource(R.string.account_email_ask_confirm), fontWeight = FontWeight.SemiBold)
                }
            }
            // ledger 192: a change already waits — said under the form; asking again stays open
            vm.addressPending?.let {
                HorizontalDivider(color = colors.border)
                AddressPendingLine(it)
                Text(stringResource(R.string.account_email_pending_again), fontSize = 12.sp, lineHeight = 17.sp, color = colors.muted)
            }
        }
    }
}

/** Ledger 192: clock + the sentence in the waiting (beige) ink — icon and words, never colour alone. */
@Composable
private fun AddressPendingLine(change: AddressPending, modifier: Modifier = Modifier) {
    val colors = WorkisTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Icon(WorkisIcons.Clock, contentDescription = null, tint = colors.beige, modifier = Modifier.padding(top = 2.dp).size(15.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.account_email_pending, change.new, change.until),
            fontSize = 13.sp, lineHeight = 18.sp, color = colors.beige,
        )
    }
}

/** Ledger 174: the server's pre-check on top — the eyebrow, the chip, the notes as sent. */
@Composable
private fun ReviewCard(review: AppReview?) {
    val r = review?.takeIf { !it.label.isNullOrEmpty() } ?: return
    val colors = WorkisTheme.colors
    EvidenceCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionEyebrow(R.string.app_pre_check)
            AppReviewChip(r)
        }
        r.notes.forEach { Text(it, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink) }
    }
}

/**
 * `review.label` as a chip (ledger 174) — icon and word together: ready / active green, desk beige,
 * anything else muted. No label → nothing. The state is only the colour key; the word is the server's.
 */
@Composable
fun AppReviewChip(review: AppReview?) {
    val label = review?.label?.takeIf { it.isNotEmpty() } ?: return
    val colors = WorkisTheme.colors
    val (icon, tint) = when (review.state) {
        "ready", "active" -> WorkisIcons.CheckCircle to SuccessGreen
        "desk" -> WorkisIcons.Warning to Beige
        else -> WorkisIcons.MinusCircle to colors.muted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tint)
    }
}

@Composable
private fun SectionEyebrow(textRes: Int) {
    Text(
        stringResource(textRes),
        fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp,
        letterSpacing = 1.5.sp, color = WorkisTheme.colors.faint,
    )
}

@Composable
private fun EvidenceCard(content: @Composable () -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

/** Agreement acceptance — read-only evidence card. */
@Composable
private fun AgreementCard(vm: AppDetailViewModel, detail: ApplicationDetail) {
    val colors = WorkisTheme.colors
    EvidenceCard {
        SectionEyebrow(R.string.agreement_section)
        val ag = detail.agreement
        if (ag == null) {
            Text(stringResource(R.string.no_agreement), fontSize = 13.sp, color = colors.faint)
            return@EvidenceCard
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ag.version?.let { Chip("${(ag.kind ?: "supplier").uppercase()} V$it", SuccessGreen) }
            ag.acceptedAt?.let {
                Text(
                    WorkisClock.stamp(it),
                    fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted,
                )
            }
        }
        Text(
            listOfNotNull(
                ag.ip?.let { "IP $it" },
                ag.sha?.let { "#" + it.take(12) },
                ag.signerName?.let { "✍︎ $it" },
            ).joinToString(" · "),
            fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint,
        )
        ag.signedPdfUrl?.takeIf { it.isNotEmpty() }?.let { path ->
            TextButton(
                onClick = { vm.openSignedPdf(path) },
                enabled = !vm.loadingPdf,
                modifier = Modifier
                    .height(34.dp)
                    .border(1.dp, colors.border, CircleShape),
            ) {
                if (vm.loadingPdf) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.ink)
                } else {
                    Text("⬇ " + stringResource(R.string.signed_pdf), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                }
            }
        }
    }
}

/** The visitor's pre-application trail; dates render as yyyy-MM-dd (no trailing T). */
@Composable
private fun PriorQuestionsCard(detail: ApplicationDetail) {
    val colors = WorkisTheme.colors
    val questions = detail.priorQuestions.orEmpty().filter { !it.q.isNullOrEmpty() }
    if (questions.isEmpty()) return
    EvidenceCard {
        SectionEyebrow(R.string.prior_questions_section)
        questions.forEach { q ->
            Row(verticalAlignment = Alignment.Top) {
                q.at?.let {
                    Text(WorkisClock.day(it), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint)
                    Spacer(Modifier.width(8.dp))
                }
                Text("“${q.q}”", fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink, modifier = Modifier.weight(1f))
                q.tag?.takeIf { it.isNotEmpty() }?.let {
                    Spacer(Modifier.width(4.dp))
                    Text(it.uppercase(), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp, color = colors.faint)
                }
            }
        }
    }
}
