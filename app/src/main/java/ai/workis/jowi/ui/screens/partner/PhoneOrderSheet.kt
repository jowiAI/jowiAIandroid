package ai.workis.jowi.ui.screens.partner

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.ModalBottomSheet
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.PhoneOrderDraft
import ai.workis.jowi.data.PhoneOrderFacts
import ai.workis.jowi.data.PhoneOrderFix
import ai.workis.jowi.data.PhoneOrderFixLine
import ai.workis.jowi.data.PhoneOrderForm
import ai.workis.jowi.data.PhoneOrderLine
import ai.workis.jowi.data.PhoneOrderOpened
import ai.workis.jowi.data.SellerOffer
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.FormRow
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import ai.workis.jowi.ui.theme.readingStep
import kotlinx.coroutines.launch

/**
 * The phone order's door on Teklifler (ledger 202): `can` → a row that opens the form, its hint
 * under it; not `can` with a `why` → the title and the sentence, nothing to press; else nothing.
 */
@Composable
internal fun PhoneOrderDoor(form: PhoneOrderForm, onOpen: () -> Unit) {
    val colors = WorkisTheme.colors
    val why = form.why.orEmpty()
    if (form.can == true) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen)) {
                    Icon(WorkisIcons.Phone, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.phone_order_title), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
                    Text("›", fontSize = 16.sp, color = colors.faint)
                }
            }
            Text(stringResource(R.string.phone_order_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
        }
    } else if (why.isNotEmpty()) {
        FormSection(stringResource(R.string.phone_order_title)) {
            Text(why, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
        }
    }
}

/**
 * "Telefon siparişi": who the customer is (an earlier one, or a firm with its invoice facts), the
 * seller's own published products with amount and price, the terms (opened with the standard
 * ones), a note. After the question the order is opened; the sheet then holds the words and the
 * link the seller sends from its own number. A refusal is the server's sentence on top — everything
 * typed stays. The app checks no term.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhoneOrderSheet(form: PhoneOrderForm, onOpened: () -> Unit, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    val customers = remember(form) { form.customerRows }
    var draft by remember { mutableStateOf(PhoneOrderDraft.opening(form.standardTerms, customers)) }
    var offers by remember { mutableStateOf<List<SellerOffer>?>(null) }
    var picking by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var opened by remember { mutableStateOf<PhoneOrderOpened?>(null) }
    val failWord = stringResource(R.string.phone_order_failed)
    LaunchedEffect(Unit) {
        offers = partnerCall(Graph.language.value) { Graph.api.sellerOffers() }.first?.offers.orEmpty().filter { !it.sku.isNullOrEmpty() }
    }
    fun open() {
        if (!draft.ready || busy) return
        busy = true; error = null
        scope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.phoneOrderOpen(draft.body) }
            busy = false
            if (r != null && r.success != false) { opened = r; onOpened() } else error = r?.error ?: err ?: failWord
        }
    }
    if (asking) {
        ConfirmDialog(
            stringResource(R.string.phone_order_open), stringResource(R.string.phone_order_confirm),
            destructive = false, onDismiss = { asking = false },
        ) { open() }
    }
    ModalBottomSheet(
        onDismissRequest = { if (!busy) onClose() },
        containerColor = colors.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !busy }),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val o = opened
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 40.dp)) {
                Text(
                    stringResource(if (picking) R.string.phone_order_add_product else R.string.phone_order_title),
                    fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink, modifier = Modifier.weight(1f),
                )
                when {
                    busy -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
                    o != null -> TextButton(onClick = onClose) { Text(stringResource(R.string.done), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
                    picking -> TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel), color = colors.muted) }
                    else -> TextButton(onClick = { asking = true }, enabled = draft.ready) {
                        Text(stringResource(R.string.phone_order_open), color = if (draft.ready) colors.accentText else colors.faint, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            when {
                o != null -> PhoneOrderResult(o)
                picking -> PhoneOrderProductPicker(offers.orEmpty().filter { of -> draft.lines.none { it.sku == of.sku } }) { of ->
                    draft = draft.copy(lines = draft.lines + PhoneOrderLine(of.sku.orEmpty(), of.name?.takeIf { it.isNotEmpty() } ?: of.sku.orEmpty(), of.currency, price = WorkisMoney.field(of.price)))
                    picking = false
                }
                else -> PhoneOrderFields(form, draft, offers, error, onDraft = { draft = it }) { picking = true }
            }
        }
    }
}

@Composable
private fun Footer(text: String) =
    Text(text, fontSize = 12.sp, lineHeight = 16.sp, color = WorkisTheme.colors.faint, modifier = Modifier.padding(horizontal = 4.dp))

@Composable
private fun Hairline() = Box(Modifier.fillMaxWidth().height(1.dp).background(WorkisTheme.colors.border))

@Composable
private fun PhoneOrderFields(
    form: PhoneOrderForm, draft: PhoneOrderDraft, offers: List<SellerOffer>?, error: String?,
    onDraft: (PhoneOrderDraft) -> Unit, onPick: () -> Unit,
) {
    val colors = WorkisTheme.colors
    val customers = remember(form) { form.customerRows }
    val newFirm = stringResource(R.string.phone_order_new_firm)
    error?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }

    // the customer: one is CHOSEN, never assumed; the new firm is the last choice
    FormSection(stringResource(R.string.phone_order_customer)) {
        KeyPickerRow(
            stringResource(R.string.phone_order_customer),
            when (draft.customer) {
                "" -> stringResource(R.string.phone_order_choose)
                PhoneOrderDraft.NEW_FIRM -> newFirm
                else -> customers.firstOrNull { it.key == draft.customer }?.line.orEmpty()
            },
            customers.map { it.key to it.line } + (PhoneOrderDraft.NEW_FIRM to newFirm),
            enabled = true,
        ) { onDraft(draft.copy(customer = it)) }
        if (draft.customer == PhoneOrderDraft.NEW_FIRM) {
            val f = draft.facts
            fun set(n: PhoneOrderFacts) = onDraft(draft.copy(facts = n))
            FormRow(stringResource(R.string.phone_order_company), f.company, { set(f.copy(company = it)) }, onCommit = {}, tick = false)
            FormRow(stringResource(R.string.phone_order_tax_number), f.taxNumber, { set(f.copy(taxNumber = it)) }, onCommit = {}, tick = false, keyboardType = KeyboardType.Number, mono = true)
            FormRow(stringResource(R.string.phone_order_tax_office), f.taxOffice, { set(f.copy(taxOffice = it)) }, onCommit = {}, tick = false)
            FormRow(stringResource(R.string.phone_order_address), f.address, { set(f.copy(address = it)) }, onCommit = {}, tick = false, stacked = true, maxLines = 3)
            FormRow(stringResource(R.string.phone_order_district), f.district, { set(f.copy(district = it)) }, onCommit = {}, tick = false)
            FormRow(stringResource(R.string.phone_order_city), f.city, { set(f.copy(city = it)) }, onCommit = {}, tick = false)
            FormRow(stringResource(R.string.phone_order_phone), f.phone, { set(f.copy(phone = it)) }, onCommit = {}, tick = false, keyboardType = KeyboardType.Phone)
            FormRow(stringResource(R.string.phone_order_email), f.email, { set(f.copy(email = it)) }, onCommit = {}, tick = false, keyboardType = KeyboardType.Email)
        }
    }
    if (draft.customer == PhoneOrderDraft.NEW_FIRM) Footer(stringResource(R.string.phone_order_facts_hint))

    // the seller's own published products: amount × unit price, without VAT
    FormSection(stringResource(R.string.phone_order_products)) {
        draft.lines.forEach { line ->
            fun set(n: PhoneOrderLine) = onDraft(draft.copy(lines = draft.lines.map { if (it.sku == line.sku) n else it }))
            PhoneOrderLineRow(line, onChange = ::set) { onDraft(draft.copy(lines = draft.lines.filter { it.sku != line.sku })) }
            Hairline()
        }
        when {
            offers == null -> Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            offers.isEmpty() -> Text(stringResource(R.string.phone_order_no_products), fontSize = 13.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
            else -> Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onPick).padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.phone_order_add_product), fontSize = 14.sp, color = colors.ink)
            }
        }
    }
    Footer(stringResource(R.string.phone_order_products_hint))

    // the terms, opened with the standard ones; an empty one is not sent — the server fills or refuses
    FormSection(stringResource(R.string.phone_order_terms)) {
        FormRow(stringResource(R.string.lead_time_field), draft.leadTime, { v -> onDraft(draft.copy(leadTime = v.filter(Char::isDigit))) }, onCommit = {}, tick = false, placeholder = "—", keyboardType = KeyboardType.Number, mono = true)
        val vadeWord: @Composable (Int) -> String = { d ->
            if (d == 0) payWords(R.string.vade_advance, R.string.vade_on_delivery) else "$d " + stringResource(R.string.vade_days_word)
        }
        KeyPickerRow(
            stringResource(R.string.vade_field), vadeWord(draft.vade),
            (listOf(0) + PhoneOrderDraft.vadeChoices(draft.vade)).map { it.toString() to vadeWord(it) },
            enabled = true,
        ) { k -> k.toIntOrNull()?.let { onDraft(draft.copy(vade = it)) } }
        // the delivery is always the seller's: read, never chosen, never sent
        FormRow(stringResource(R.string.delivery_field), stringResource(R.string.delivery_seller), {}, onCommit = {}, tick = false, frozen = true)
        FormRow(stringResource(R.string.term_packaging), draft.packaging, { onDraft(draft.copy(packaging = it)) }, onCommit = {}, tick = false, stacked = true, maxLines = 3)
        FormRow(stringResource(R.string.term_warranty_months), draft.warrantyMonths, { v -> onDraft(draft.copy(warrantyMonths = v.filter(Char::isDigit))) }, onCommit = {}, tick = false, placeholder = "—", keyboardType = KeyboardType.Number, mono = true)
        FormRow(stringResource(R.string.term_returns), draft.returnsText, { onDraft(draft.copy(returnsText = it)) }, onCommit = {}, tick = false, stacked = true, maxLines = 3)
    }
    Footer(stringResource(R.string.phone_order_terms_hint))

    FormSection(stringResource(R.string.note_title)) {
        FormRow("", draft.note, { onDraft(draft.copy(note = it)) }, onCommit = {}, tick = false, placeholder = stringResource(R.string.note_placeholder), stacked = true, minLines = 2, maxLines = 5)
    }
}

@Composable
private fun PhoneOrderLineRow(line: PhoneOrderLine, onChange: (PhoneOrderLine) -> Unit, onRemove: () -> Unit) {
    val colors = WorkisTheme.colors
    val fc = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, cursorColor = Kiremit500)
    val number = TextStyle(fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = colors.ink).readingStep()
    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(line.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 2)
                Text(line.sku, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
            }
            Icon(
                WorkisIcons.Cross, contentDescription = stringResource(R.string.delete_item), tint = colors.muted,
                modifier = Modifier.clickable(role = Role.Button, onClick = onRemove).padding(6.dp).size(14.dp),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = line.qty, onValueChange = { onChange(line.copy(qty = it)) }, singleLine = true, textStyle = number,
                placeholder = { Text(stringResource(R.string.qty_field), fontSize = 13.sp, color = colors.faint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = fc, shape = RoundedCornerShape(10.dp),
                modifier = Modifier.width(96.dp),
            )
            Text("×", color = colors.faint, modifier = Modifier.padding(horizontal = 10.dp))
            OutlinedTextField(
                value = line.price, onValueChange = { onChange(line.copy(price = it)) }, singleLine = true,
                textStyle = number.copy(textAlign = TextAlign.End),
                placeholder = { Text(stringResource(R.string.unit_price_field), fontSize = 13.sp, color = colors.faint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = fc, shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
            )
            line.currency?.takeIf { it.isNotEmpty() }?.let {
                Spacer(Modifier.width(8.dp))
                Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.faint)
            }
        }
    }
}

/** The seller's own published products, searched by name or code; a tap adds the row. */
@Composable
private fun PhoneOrderProductPicker(offers: List<SellerOffer>, onPick: (SellerOffer) -> Unit) {
    val colors = WorkisTheme.colors
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val shown = if (q.isEmpty()) offers else offers.filter { it.name.orEmpty().contains(q, ignoreCase = true) || it.sku.orEmpty().contains(q, ignoreCase = true) }
    OutlinedTextField(
        value = query, onValueChange = { query = it }, singleLine = true,
        leadingIcon = { Icon(WorkisIcons.Search, contentDescription = null, tint = colors.faint, modifier = Modifier.size(16.dp)) },
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, cursorColor = Kiremit500),
        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
    )
    if (shown.isEmpty()) {
        Text(stringResource(R.string.search_no_results), fontSize = 13.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
        return
    }
    FormSection(null) {
        // a catalogue can be long: the sheet scrolls as one column, so the list is cut to what a search narrows
        shown.take(80).forEachIndexed { i, o ->
            if (i > 0) Hairline()
            Column(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onPick(o) }.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(o.name?.takeIf { it.isNotEmpty() } ?: o.sku.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(o.sku.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted, modifier = Modifier.weight(1f))
                    o.price?.let { Text(WorkisMoney.text(it, o.currency), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.muted) }
                }
            }
        }
    }
    if (shown.size > 80) Footer(stringResource(R.string.search_more))
}

/** The opened order: the server's sentence, the buyer, the order numbers, then what the seller sends. */
@Composable
private fun PhoneOrderResult(o: PhoneOrderOpened) {
    val colors = WorkisTheme.colors
    val context = LocalContext.current
    SurfaceCard {
        Row(verticalAlignment = Alignment.Top) {
            Icon(WorkisIcons.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(18.dp).padding(top = 1.dp))
            Spacer(Modifier.width(8.dp))
            Text(o.said.orEmpty(), fontSize = 15.sp, lineHeight = 21.sp, color = colors.ink)
        }
        o.buyer?.name?.takeIf { it.isNotEmpty() }?.let { name ->
            Row {
                Text(stringResource(R.string.phone_order_customer), fontSize = 14.sp, color = colors.muted, modifier = Modifier.weight(1f))
                Text(name, fontSize = 14.sp, color = colors.ink)
            }
        }
        o.poNumbers.orEmpty().filterNotNull().filter { it.isNotEmpty() }.forEach { po ->
            SelectionContainer { Text(po, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink) }
        }
        if (o.signed == false) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(WorkisIcons.QuestionCircle, contentDescription = null, tint = colors.beige, modifier = Modifier.size(14.dp).padding(top = 1.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.phone_order_not_signed), fontSize = 13.sp, lineHeight = 18.sp, color = colors.beige)
            }
        }
    }
    val text = o.message?.text.orEmpty()
    if (text.isEmpty()) return
    Text(stringResource(R.string.phone_order_send), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
    SurfaceCard {
        SelectionContainer { Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink) }
        // the address as sent: WhatsApp, or the browser when it is not installed
        o.message?.whatsapp?.takeIf { it.startsWith("https://") }?.let { w ->
            Hairline()
            OrderDoorRow(WorkisIcons.ArrowRightCircle, stringResource(R.string.phone_order_whatsapp)) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, w.toUri())) }
            }
        }
        Hairline()
        OrderDoorRow(WorkisIcons.Reply, stringResource(R.string.phone_order_share)) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            runCatching { context.startActivity(Intent.createChooser(send, null)) }
        }
    }
    Footer(stringResource(R.string.phone_order_send_hint))
}

// MARK: - The seller's correction (ledger 205)

@Composable
private fun PhoneFixSays() {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(horizontal = 4.dp)) {
        Icon(WorkisIcons.Bubble, contentDescription = null, tint = colors.muted, modifier = Modifier.padding(top = 2.dp).size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.phone_fix_says), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.muted)
    }
}

/** The buyer and the order's number, then what the buyer wrote at the link, in quotes. */
@Composable
private fun PhoneFixWho(fix: PhoneOrderFix) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(fix.buyer.orEmpty(), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(fix.poNumber.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint)
    }
    fix.note?.takeIf { it.isNotEmpty() }?.let { Text("“$it”", fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink) }
}

/**
 * Teklifler, above the phone order's door and whatever `can` says: a customer said a figure of a
 * phone order is wrong — it waits for the seller. The row opens the correction sheet.
 */
@Composable
internal fun PhoneFixSection(fix: PhoneOrderFix, onCorrect: () -> Unit) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PhoneFixSays()
        SurfaceCard {
            PhoneFixWho(fix)
            Hairline()
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onCorrect)) {
                Icon(WorkisIcons.Pencil, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.phone_fix_correct), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
                Text("›", fontSize = 16.sp, color = colors.faint)
            }
        }
    }
}

/**
 * The seller's correction of a phone order whose buyer said a figure is wrong: every line with its
 * amount and price as the order holds them, or "the figures are right". Only the CHANGED lines
 * leave; nothing is asked before either press. The server judges (a whole amount, a price, who may
 * sign): its refusal stands on top and what was typed stays; done → `said` goes to the page behind.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhoneFixSheet(fix: PhoneOrderFix, onDone: (String?) -> Unit, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    var qty by remember(fix.orderId) { mutableStateOf(fix.lines.associate { it.id to WorkisMoney.field(it.qty) }) }
    var price by remember(fix.orderId) { mutableStateOf(fix.lines.associate { it.id to WorkisMoney.field(it.unitPrice) }) }
    var note by remember(fix.orderId) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val failWord = stringResource(R.string.phone_order_failed)
    val changed = fix.changed(qty, price)
    fun send(lines: List<kotlinx.serialization.json.JsonObject>) {
        if (busy) return
        busy = true; error = null
        scope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.phoneOrderCorrect(fix.orderId, PhoneOrderFix.body(lines, note)) }
            busy = false
            if (r != null && r.success != false) onDone(r.said) else error = r?.error ?: err ?: failWord
        }
    }
    ModalBottomSheet(
        onDismissRequest = { if (!busy) onClose() },
        containerColor = colors.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !busy }),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 40.dp)) {
                Text(stringResource(R.string.phone_order_title), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink, modifier = Modifier.weight(1f))
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
                else TextButton(onClick = { send(changed) }, enabled = changed.isNotEmpty()) {
                    Text(stringResource(R.string.phone_fix_correct), color = if (changed.isNotEmpty()) colors.accentText else colors.faint, fontWeight = FontWeight.SemiBold)
                }
            }
            error?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
            PhoneFixSays()
            SurfaceCard { PhoneFixWho(fix) }
            FormSection(null) {
                fix.lines.forEach { l ->
                    PhoneFixLineRow(
                        l, fix.currency, qty[l.id].orEmpty(), price[l.id].orEmpty(),
                        onQty = { qty = qty + (l.id to it) }, onPrice = { price = price + (l.id to it) },
                    )
                    Hairline()
                }
                FormRow("", note, { note = it }, onCommit = {}, tick = false, placeholder = stringResource(R.string.phone_fix_note), stacked = true, maxLines = 4)
            }
            Footer(stringResource(R.string.phone_fix_hold))
            // "the figures are right": only while nothing was changed — it sends no line
            val stands = changed.isEmpty() && !busy
            SurfaceCard {
                Text(
                    stringResource(R.string.phone_fix_stand), fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    color = if (stands) colors.accentText else colors.faint,
                    modifier = Modifier.fillMaxWidth().clickable(enabled = stands, role = Role.Button) { send(emptyList()) },
                )
            }
        }
    }
}

@Composable
private fun PhoneFixLineRow(
    line: PhoneOrderFixLine, currency: String?, qty: String, price: String, onQty: (String) -> Unit, onPrice: (String) -> Unit,
) {
    val colors = WorkisTheme.colors
    val fc = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, cursorColor = Kiremit500)
    val number = TextStyle(fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = colors.ink).readingStep()
    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(line.name.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 2)
        line.sku?.takeIf { it.isNotEmpty() }?.let { Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = qty, onValueChange = onQty, singleLine = true, textStyle = number,
                placeholder = { Text(stringResource(R.string.qty_field), fontSize = 13.sp, color = colors.faint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fc, shape = RoundedCornerShape(10.dp),
                modifier = Modifier.width(88.dp),
            )
            line.unit?.takeIf { it.isNotEmpty() }?.let {
                Spacer(Modifier.width(8.dp))
                Text(it, fontSize = 12.sp, color = colors.muted)
            }
            Text("×", color = colors.faint, modifier = Modifier.padding(horizontal = 10.dp))
            OutlinedTextField(
                value = price, onValueChange = onPrice, singleLine = true, textStyle = number.copy(textAlign = TextAlign.End),
                placeholder = { Text(stringResource(R.string.unit_price_field), fontSize = 13.sp, color = colors.faint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = fc, shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
            )
            currency?.takeIf { it.isNotEmpty() }?.let {
                Spacer(Modifier.width(8.dp))
                Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.faint)
            }
        }
    }
}
