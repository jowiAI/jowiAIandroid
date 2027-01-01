package ai.workis.jowi.ui.screens.partner

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.PlateReading
import ai.workis.jowi.data.Supplier
import ai.workis.jowi.data.SupplierBodies
import ai.workis.jowi.data.SupplierBook
import ai.workis.jowi.data.SupplierHit
import ai.workis.jowi.data.SupplierReply
import ai.workis.jowi.data.jsonBody
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.data.statusMessage
import ai.workis.jowi.data.supplierRefusal
import ai.workis.jowi.ui.components.ModalBottomSheet
import ai.workis.jowi.ui.components.OutlinedTextField
import ai.workis.jowi.ui.components.RereadOnReturn
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import ai.workis.jowi.ui.theme.readingStep
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/*
 * "Tedarikçilerim" (ledgers 308 / 309; boards "Tedarikçilerim", "Tedarikçi ekle"). The word on a row says where
 * the buyer's OWN last request stands, never membership. Nothing here deletes a record: "Listemden çıkar" closes
 * the buyer's bond with the firm.
 */

/** One supplier door: the answer, or the refusal's sentence (a 2xx that says `success: false` is a refusal too). */
private suspend fun supplierCall(call: suspend () -> JsonObject): Pair<JsonObject?, String?> {
    val lang = Graph.language.value
    val (r, err) = partnerCall(lang, call)
    if (r == null) return null to (err ?: statusMessage(-1, lang))
    supplierRefusal(r)?.let { return null to it.ifEmpty { statusMessage(-1, lang) } }
    return r to null
}

/** A picked plate: PDF / JPG / PNG, at most 5 MB (the server's limit). */
class PlateFile(val bytes: ByteArray, val name: String, val mime: String) {
    fun part(): MultipartBody.Part = MultipartBody.Part.createFormData("plate", name, bytes.toRequestBody(mime.toMediaType()))

    companion object {
        val TYPES = arrayOf("application/pdf", "image/jpeg", "image/png")

        /** null = unreadable or too big. */
        fun read(context: Context, uri: Uri): PlateFile? {
            val mime = context.contentResolver.getType(uri)?.takeIf { it in TYPES } ?: "image/jpeg"
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull() ?: return null
            if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) return null
            val named = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull()
            val fallback = "levha." + when (mime) { "application/pdf" -> "pdf"; "image/png" -> "png"; else -> "jpg" }
            return PlateFile(bytes, named?.takeIf { it.isNotBlank() } ?: fallback, mime)
        }
    }
}

class SuppliersViewModel : ViewModel() {
    var book by mutableStateOf<SupplierBook?>(null)
        private set
    /** The firm-wide default as shown: the tap moves it at once, a refusal puts the server's back. */
    var only by mutableStateOf(false)
        private set
    var note by mutableStateOf<String?>(null)

    fun load() {
        viewModelScope.launch {
            val (r, err) = supplierCall { Graph.api.suppliers() }
            if (r != null) SupplierBook.from(r).let { book = it; only = it.only } else note = err
        }
    }

    fun setDefault(v: Boolean) {
        if (v == only) return
        val was = only
        only = v
        viewModelScope.launch {
            val (r, err) = supplierCall { Graph.api.supplierDefault(jsonBody("only" to v)) }
            if (r == null) { only = was; note = err }
        }
    }
}

@Composable
fun SuppliersScreen(onBack: () -> Unit) {
    val vm: SuppliersViewModel = viewModel()
    val colors = WorkisTheme.colors
    var open by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.load() }
    RereadOnReturn { vm.load() }

    val firm = open?.let { k -> vm.book?.rows?.firstOrNull { it.key == k } }
    if (firm != null) {
        BackHandler { open = null }
        SupplierPage(firm, onBack = { open = null }, onChange = { vm.load() }, onGone = { open = null; vm.load() })
        return
    }

    ConsoleSub(
        stringResource(R.string.suppliers_title), onBack,
        trailing = {
            IconButton(onClick = { adding = true }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.supplier_add), tint = colors.accentText)
            }
        },
        onRefresh = { vm.load() },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.suppliers_intro), fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
            vm.note?.takeIf { it.isNotEmpty() }?.let { SurfaceCard { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink) } }
            val book = vm.book
            if (book == null) {
                if (vm.note == null) Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = colors.muted)
                }
            } else {
                SurfaceCard {
                    if (book.rows.isEmpty()) Text(stringResource(R.string.suppliers_empty), fontSize = 14.sp, color = colors.muted)
                    book.rows.forEach { s ->
                        SupplierRow(s) { open = s.key }
                        HorizontalDivider(color = colors.border)
                    }
                    if (book.rows.isEmpty()) HorizontalDivider(color = colors.border)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button) { adding = true },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.supplier_add), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.accentText)
                    }
                }
                // "Teklifler kimden toplansın": two radio rows, the choice written at once
                Text(stringResource(R.string.suppliers_from_title), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.ink, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                SurfaceCard {
                    ChoiceRow(stringResource(R.string.suppliers_from_all), !vm.only) { vm.setDefault(false) }
                    HorizontalDivider(color = colors.border)
                    ChoiceRow(stringResource(R.string.suppliers_from_only), vm.only) { vm.setDefault(true) }
                }
                Text(stringResource(R.string.suppliers_from_hint), fontSize = 12.sp, lineHeight = 17.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.suppliers_note), fontSize = 12.sp, lineHeight = 17.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
            }
            Spacer(Modifier.height(30.dp))
        }
    }
    if (adding) SupplierAddSheet(onDismiss = { adding = false }) { notice ->
        adding = false
        vm.note = notice.takeIf { it.isNotEmpty() }
        vm.load()
    }
}

/** The name; under it ONE line; at the right the server's short label — a door to the firm's page. */
@Composable
private fun SupplierRow(s: Supplier, onOpen: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(s.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            s.rowLines.forEach { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
        }
        if (s.short.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Text(s.short, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f, fill = false))
        }
        Spacer(Modifier.width(4.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp))
    }
}

/** A radio row: a ticked circle | a hollow one, the chosen label heavier — never the mark's absence alone. */
@Composable
private fun ChoiceRow(label: String, chosen: Boolean, onPick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.RadioButton, onClick = onPick), verticalAlignment = Alignment.CenterVertically) {
        if (chosen) Icon(WorkisIcons.CheckCircle, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
        else Box(Modifier.padding(1.5.dp).size(17.dp).border(1.2.dp, colors.faint, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal, color = colors.ink)
    }
}

@Composable
private fun DoorRow(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.ink)
    }
}

@Composable
private fun Fact(label: String, value: String, mono: Boolean = false) {
    val colors = WorkisTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Text(label, fontSize = 14.sp, color = colors.muted)
        Spacer(Modifier.width(12.dp))
        SelectionContainer(Modifier.weight(1f)) {
            Text(value, fontSize = 14.sp, lineHeight = 19.sp, fontFamily = if (mono) WorkisMono else null, color = colors.ink, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun OwnField(value: String, onChange: (String) -> Unit, hint: String, keyboard: KeyboardOptions = KeyboardOptions.Default, single: Boolean = true, mono: Boolean = false) {
    val colors = WorkisTheme.colors
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = single, keyboardOptions = keyboard,
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, color = colors.ink, fontFamily = if (mono) WorkisMono else null).readingStep(),
        placeholder = { Text(hint, fontSize = 15.sp, color = colors.faint) },
        modifier = Modifier.fillMaxWidth(),
    )
}

// ── one firm ────────────────────────────────────────────────────────────────

@Composable
private fun SupplierPage(supplier: Supplier, onBack: () -> Unit, onChange: () -> Unit, onGone: () -> Unit) {
    val colors = WorkisTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var now by remember(supplier.key) { mutableStateOf(supplier) }
    var email by remember(supplier.key) { mutableStateOf(supplier.email) }
    var phone by remember(supplier.key) { mutableStateOf(supplier.phone) }
    var memo by remember(supplier.key) { mutableStateOf(supplier.note) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf(false) }
    val tooBig = stringResource(R.string.pdf_too_big)
    val s = now
    val changed = email != s.email || phone != s.phone || memo != s.note

    fun took(r: JsonObject?, err: String?) {
        busy = false
        if (r == null) { note = err; return }
        val reply = SupplierReply.from(r)
        reply.supplier?.let { now = it; email = it.email; phone = it.phone; memo = it.note }
        note = reply.notice.takeIf { it.isNotEmpty() }
        onChange()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val f = PlateFile.read(context, uri) ?: run { note = tooBig; return@rememberLauncherForActivityResult }
        busy = true
        scope.launch { supplierCall { Graph.api.supplierPlate(s.key, f.part()) }.let { (r, err) -> took(r, err) } }
    }

    ConsoleSub(s.title, onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            note?.takeIf { it.isNotEmpty() }?.let { SurfaceCard { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink) } }
            SurfaceCard {
                if (s.legal.isNotEmpty()) Fact(stringResource(R.string.supplier_company), s.legal)
                if (s.taxNumber.isNotEmpty()) Fact(stringResource(R.string.supplier_tax_no), s.taxNumber, mono = true)
                if (s.taxOffice.isNotEmpty()) Fact(stringResource(R.string.supplier_tax_office), s.taxOffice)
                s.sentences.forEach { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted) }
            }
            SurfaceCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // a member's requests go to its panel: no address is written for it
                    if (!s.member) OwnField(email, { email = it }, stringResource(R.string.supplier_email), KeyboardOptions(keyboardType = KeyboardType.Email, capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false))
                    OwnField(phone, { phone = it }, stringResource(R.string.supplier_phone), KeyboardOptions(keyboardType = KeyboardType.Phone))
                    OwnField(memo, { memo = it }, stringResource(R.string.supplier_note), single = false)
                    Button(
                        onClick = {
                            busy = true
                            scope.launch {
                                supplierCall { Graph.api.supplierEdit(s.key, jsonBody("email" to email.trim(), "phone" to phone.trim(), "note" to memo)) }.let { (r, err) -> took(r, err) }
                            }
                        },
                        enabled = changed && !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text(stringResource(R.string.supplier_save_edit), fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
                }
            }
            Text(stringResource(R.string.supplier_own_hint), fontSize = 12.sp, lineHeight = 17.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
            if (s.wantsPlate) SurfaceCard { DoorRow(WorkisIcons.DocPlus, stringResource(R.string.supplier_plate_add), enabled = !busy) { picker.launch(PlateFile.TYPES) } }
            if (s.whatsapp.isNotEmpty()) {
                SurfaceCard {
                    // the address as sent; the message leaves from the reader's own number
                    DoorRow(WorkisIcons.Bubble, stringResource(R.string.supplier_tell)) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(s.whatsapp))) }
                    }
                }
                Text(stringResource(R.string.supplier_tell_hint), fontSize = 12.sp, lineHeight = 17.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
            }
            SurfaceCard {
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(enabled = !busy, role = Role.Button) { removing = true }, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.supplier_remove), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.danger)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
    if (removing) ConfirmDialog(
        title = stringResource(R.string.supplier_remove), message = stringResource(R.string.supplier_remove_ask), destructive = true,
        onDismiss = { removing = false },
    ) {
        removing = false; busy = true
        scope.launch {
            val (r, err) = supplierCall { Graph.api.supplierRemove(s.key) }
            busy = false
            if (r != null) onGone() else note = err
        }
    }
}

// ── "Tedarikçi ekle" ────────────────────────────────────────────────────────

/**
 * A firm on record joins by a search (tax number, or — a member — its name); a new firm enters with a document:
 * its tax plate (read by the server BEFORE the save and shown) or an invoice's facts (no file kept). A firm already
 * on record under that tax number is joined, never opened twice. `onDone` carries the server's `notice`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierAddSheet(prefill: String = "", onDismiss: () -> Unit, onDone: (String) -> Unit) {
    val colors = WorkisTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var byInvoice by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf<PlateFile?>(null) }
    var read by remember { mutableStateOf<PlateReading?>(null) }
    var reading by remember { mutableStateOf(false) }
    // a name the buyer already wrote (ledger 312) stands in the search field
    var query by remember { mutableStateOf(prefill) }
    var hits by remember { mutableStateOf<List<SupplierHit>?>(null) }
    var company by remember { mutableStateOf("") }
    var taxNumber by remember { mutableStateOf("") }
    var taxOffice by remember { mutableStateOf("") }
    var invoiceNo by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var memo by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val tooBig = stringResource(R.string.pdf_too_big)

    val ready = if (byInvoice) listOf(company, taxNumber, taxOffice, invoiceNo).none { it.isBlank() }
    else file != null && !reading && read?.listed != true

    fun done(r: JsonObject?, err: String?) {
        busy = false
        if (r != null) onDone(SupplierReply.from(r).notice) else error = err
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val f = PlateFile.read(context, uri) ?: run { error = tooBig; return@rememberLauncherForActivityResult }
        file = f; read = null; error = null; reading = true
        scope.launch {
            // the plate is read at once; an unreadable one is the server's sentence, and the file may be changed
            val (r, err) = supplierCall { Graph.api.supplierReadPlate(f.part()) }
            reading = false
            if (r != null) read = PlateReading.from(r) else error = err
        }
    }

    // from three characters, after a short rest
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 3) { hits = null; return@LaunchedEffect }
        delay(450)
        val (r, _) = supplierCall { Graph.api.supplierLookup(SupplierBodies.lookup(q)) }
        hits = r?.let { SupplierHit.rows(it) } ?: emptyList()
    }

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.supplier_add), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                leadingIcon = { Icon(WorkisIcons.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp)) },
                placeholder = { Text(stringResource(R.string.supplier_search), fontSize = 14.sp, color = colors.faint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.fillMaxWidth(),
            )
            hits?.let { rows ->
                if (rows.isEmpty()) Text(stringResource(R.string.supplier_search_none), fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
                rows.forEach { h ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(enabled = h.joins && !busy, role = Role.Button) {
                            busy = true; error = null
                            scope.launch { supplierCall { Graph.api.supplierJoin(jsonBody("key" to h.key)) }.let { (r, err) -> done(r, err) } }
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(h.name, fontSize = 15.sp, lineHeight = 20.sp, color = if (h.joins || h.listed) colors.ink else colors.faint, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        if (h.listed) Text(stringResource(R.string.supplier_listed), fontSize = 12.sp, color = colors.muted)
                        else if (h.joins) Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.supplier_add), tint = colors.accentText, modifier = Modifier.size(20.dp))
                    }
                    HorizontalDivider(color = colors.border)
                }
            }

            Text(stringResource(R.string.supplier_doc_head), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.muted, modifier = Modifier.padding(top = 8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(false to R.string.supplier_by_plate, true to R.string.supplier_by_invoice).forEachIndexed { i, (v, label) ->
                    SegmentedButton(
                        selected = byInvoice == v, onClick = { byInvoice = v },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colors.canvas, activeContentColor = colors.ink,
                            inactiveContainerColor = colors.surface, inactiveContentColor = colors.muted,
                        ),
                    ) { Text(stringResource(label), fontSize = 13.sp) }
                }
            }
            if (byInvoice) {
                OwnField(company, { company = it }, stringResource(R.string.supplier_company))
                OwnField(taxNumber, { taxNumber = it }, stringResource(R.string.supplier_tax_no), KeyboardOptions(keyboardType = KeyboardType.Number), mono = true)
                OwnField(taxOffice, { taxOffice = it }, stringResource(R.string.supplier_tax_office))
                OwnField(invoiceNo, { invoiceNo = it }, stringResource(R.string.supplier_invoice_no), KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false), mono = true)
            } else {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(enabled = !reading && !busy, role = Role.Button) { picker.launch(PlateFile.TYPES) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(WorkisIcons.DocText, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(file?.name ?: stringResource(R.string.supplier_pick_file), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    if (reading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.muted)
                    else {
                        if (read != null) {
                            Icon(WorkisIcons.Check, contentDescription = null, tint = colors.success, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.supplier_plate_read), fontSize = 12.sp, color = colors.success)
                            Spacer(Modifier.width(10.dp))
                        }
                        if (file != null) Text(stringResource(R.string.supplier_change_file), fontSize = 13.sp, color = colors.muted)
                    }
                }
                // what the server read on the plate — shown before anything is saved
                read?.let { r ->
                    Text(stringResource(R.string.supplier_read_head), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.muted)
                    Column {
                        Fact(stringResource(R.string.supplier_company), r.company)
                        Fact(stringResource(R.string.supplier_tax_no), r.taxNumber, mono = true)
                        Fact(stringResource(R.string.supplier_tax_office), r.taxOffice)
                    }
                    Text(
                        when {
                            r.listed -> stringResource(R.string.supplier_read_listed, r.name)
                            r.held -> stringResource(R.string.supplier_read_held, r.name)
                            else -> stringResource(R.string.supplier_read_new)
                        },
                        fontSize = 12.sp, lineHeight = 17.sp, color = colors.faint,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            OwnField(email, { email = it }, stringResource(R.string.supplier_email), KeyboardOptions(keyboardType = KeyboardType.Email, capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false))
            OwnField(phone, { phone = it }, stringResource(R.string.supplier_phone), KeyboardOptions(keyboardType = KeyboardType.Phone))
            OwnField(memo, { memo = it }, stringResource(R.string.supplier_note), single = false)
            Text(stringResource(R.string.supplier_email_hint), fontSize = 12.sp, lineHeight = 17.sp, color = colors.faint)

            error?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
            Button(
                onClick = {
                    busy = true; error = null
                    scope.launch {
                        val r = read; val f = file
                        val (a, err) = when {
                            byInvoice -> supplierCall { Graph.api.supplierSave(SupplierBodies.byInvoice(company, taxNumber, taxOffice, invoiceNo, email, phone, memo)) }
                            // the signed reading, never the file again
                            r != null -> supplierCall { Graph.api.supplierSave(SupplierBodies.byReading(r.reading, email, phone, memo)) }
                            f != null -> supplierCall {
                                Graph.api.supplierSavePlate(f.part(), SupplierBodies.fields(email, phone, memo).mapValues { it.value.toRequestBody("text/plain".toMediaType()) })
                            }
                            else -> null to null
                        }
                        done(a, err)
                    }
                },
                enabled = ready && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(stringResource(R.string.supplier_save), fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
            Text(stringResource(R.string.supplier_add_foot), fontSize = 12.sp, lineHeight = 17.sp, color = colors.faint)
            Text(stringResource(R.string.supplier_tell_after), fontSize = 12.sp, lineHeight = 17.sp, color = colors.faint)
        }
    }
}
