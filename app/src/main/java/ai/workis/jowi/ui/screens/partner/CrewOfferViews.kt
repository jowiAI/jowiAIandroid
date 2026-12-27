package ai.workis.jowi.ui.screens.partner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.workis.jowi.R
import ai.workis.jowi.data.CrewOffer
import ai.workis.jowi.data.CrewOfferBoard
import ai.workis.jowi.data.CrewOfferBodies
import ai.workis.jowi.data.CrewOfferDoor
import ai.workis.jowi.data.CrewOfferPlate
import ai.workis.jowi.data.CrewOfferRefusal
import ai.workis.jowi.data.CrewOfferShipment
import ai.workis.jowi.data.CrewOfferState
import ai.workis.jowi.data.DriverOffer
import ai.workis.jowi.data.WorkisClock
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.offerLine
import ai.workis.jowi.data.offerTown
import ai.workis.jowi.ui.components.FormRow
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

/*
 * Ledger 198 — the job OFFERED to a driver (Django note 2026-12-21_surucuye_is_teklifi.md, rule
 * `workis/services/crew_offer.py`; iOS WorkisCrewOfferViews.swift). It replaced the inner price round of ledger 188.
 *
 *  · `CrewOfferCard` — on the carrier's Kargo: one shipment, who was offered what, "İşi teklif et", "İşi ver",
 *    "İşi geri al".
 *  · `CrewOfferSheet` — which drivers, at what price.
 *  · `DriverOfferCard` — on the driver's Rotam: the job, its own price, yes or no.
 *
 * The app computes no rule: `canOffer`, `early`, `crew`, `state` and `given` are the server's. The driver reads
 * districts, item names, quantities, parcels, the load sentence, the day and its own price — nothing else is fetched.
 * These sections carry no fill of their own: the Kargo screen's and Rotam's buttons are bordered or plain; only the
 * offer sheet's confirm is filled (that sheet's one action).
 */

/** A bordered small door. */
@Composable
private fun OfferButton(text: String, icon: ImageVector?, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    val tint = if (enabled) colors.ink else colors.faint
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.height(34.dp)) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = tint)
    }
}

/** Icon + words — a state is never a colour alone. */
@Composable
private fun StateLine(icon: ImageVector, text: String, tint: Color = WorkisTheme.colors.muted, size: Int = 13) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(top = 2.dp).size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontWeight = FontWeight.Medium, fontSize = size.sp, lineHeight = (size + 5).sp, color = tint)
    }
}

/** "WSH-… · 22.12.2026 · Koli: 4" — the parcels only above zero. */
@Composable
private fun headLine(number: String?, day: String?, packages: Int?): String = listOfNotNull(
    number?.takeIf { it.isNotEmpty() },
    day?.takeIf { it.isNotEmpty() }?.let { WorkisClock.day(it) },
    packages?.takeIf { it > 0 }?.let { stringResource(R.string.crew_offer_parcels, it.toString()) },
).joinToString(" · ")

// --- the carrier's shipment -------------------------------------------------------------------------------------

/**
 * One shipment on Kargo's "Sürücüye iş teklifi" section. [post] sends one body to `cargo/shipments/{id}/offer/` and
 * answers null when the server's board replaced the screen's, else the refusal (its sentence, and the plates when it
 * asks which vehicle). [onOffer] opens the offer sheet (held by the screen).
 */
@Composable
fun CrewOfferCard(sh: CrewOfferShipment, enabled: Boolean, post: suspend (JsonObject) -> CrewOfferRefusal?, onOffer: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember(sh.id) { mutableStateOf<String?>(null) }
    // "İşi ver" waiting for its plate: the offer and the vehicles to choose from
    var plateAsk by remember(sh.id) { mutableStateOf<Pair<CrewOffer, List<CrewOfferPlate>>?>(null) }
    var confirmWithdraw by remember(sh.id) { mutableStateOf(false) }
    val fallback = stringResource(R.string.st_error)

    fun send(body: JsonObject, offer: CrewOffer? = null, chosen: Boolean = false) {
        if (busy) return
        busy = true; error = null; plateAsk = null
        scope.launch {
            val refused = post(body)
            busy = false
            if (refused == null) return@launch
            // the server asks the plate: the same door again, with the choice
            if (offer != null && !chosen && refused.plates.isNotEmpty()) plateAsk = offer to refused.plates
            else error = refused.sentence.ifEmpty { fallback }
        }
    }
    fun give(o: CrewOffer) {
        val plates = CrewOfferBodies.platesToAsk(o)
        if (plates != null) plateAsk = o to plates else send(CrewOfferBodies.assign(o.id, null), offer = o)
    }
    val can = enabled && !busy

    SurfaceCard {
        Text(sh.route.orEmpty(), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = colors.ink)
        headLine(sh.number, sh.day, sh.packages).takeIf { it.isNotEmpty() }?.let {
            Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
        }
        val g = sh.given
        if (g != null) {
            // the job was given: who drives, with which plate, for how much — and the way back. Nothing else.
            StateLine(WorkisIcons.CheckCircle, stringResource(R.string.crew_offer_given), tint = SuccessGreen)
            sh.givenLine?.takeIf { it.isNotEmpty() }?.let { Text(it, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink) }
            g.priceWords?.takeIf { it.isNotEmpty() }?.let { Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OfferButton(stringResource(R.string.crew_offer_withdraw), WorkisIcons.Undo, enabled = can) { confirmWithdraw = true }
                if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
        } else {
            sh.plate?.takeIf { it.isNotEmpty() }?.let { StateLine(WorkisIcons.Truck, stringResource(R.string.crew_offer_own_plate, it), tint = colors.ink) }
            sh.offers.orEmpty().forEach { o ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(vertical = 2.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(o.driver.orEmpty(), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(o.priceWords.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
                    }
                    when (o.offerState) {
                        CrewOfferState.Accepts -> StateLine(WorkisIcons.CheckCircle, stringResource(R.string.crew_offer_accepts), tint = SuccessGreen, size = 12)
                        CrewOfferState.Declines -> StateLine(WorkisIcons.Cross, stringResource(R.string.crew_offer_declines), size = 12)
                        CrewOfferState.Given -> StateLine(WorkisIcons.CheckCircle, stringResource(R.string.crew_offer_given), tint = SuccessGreen, size = 12)
                        CrewOfferState.Waiting -> StateLine(WorkisIcons.Clock, stringResource(R.string.crew_offer_waiting), size = 12)
                    }
                    o.replyNote?.takeIf { it.isNotEmpty() }?.let { Text("“$it”", fontSize = 12.sp, lineHeight = 16.sp, color = colors.ink) }
                    if (o.offerState == CrewOfferState.Accepts) {
                        OfferButton(stringResource(R.string.crew_offer_give), WorkisIcons.Check, enabled = can) { give(o) }
                    }
                }
            }
            when (sh.door) {
                CrewOfferDoor.Offer -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransportDoor(stringResource(R.string.crew_offer_action), WorkisIcons.People, can, onOffer)
                    if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Kiremit500)
                }
                CrewOfferDoor.NoCrew -> Text(stringResource(R.string.crew_offer_no_crew), fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
                CrewOfferDoor.Early -> StateLine(WorkisIcons.Calendar, sh.early.orEmpty())
                CrewOfferDoor.None -> if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
        }
        error?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.danger) }
    }

    plateAsk?.let { (o, plates) ->
        AlertDialog(
            onDismissRequest = { plateAsk = null },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.crew_offer_which_plate), color = colors.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    o.driver?.takeIf { it.isNotEmpty() }?.let { Text(it, color = colors.muted, modifier = Modifier.padding(bottom = 6.dp)) }
                    plates.forEach { p ->
                        TextButton(onClick = { send(CrewOfferBodies.assign(o.id, p.id), offer = o, chosen = true) }, modifier = Modifier.fillMaxWidth()) {
                            Text(p.shown, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, color = colors.accentText, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { plateAsk = null }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
        )
    }
    if (confirmWithdraw) {
        ConfirmDialog(stringResource(R.string.crew_offer_withdraw), sh.number.orEmpty(), destructive = true, onDismiss = { confirmWithdraw = false }) {
            send(CrewOfferBodies.withdraw())
        }
    }
}

/**
 * The carrier offers one shipment (a sheet): the `crew` as tick rows (several may be chosen), the price it pays (a
 * decimal field), the currency from the board's `currencies` (the first preset), the amount read back as it will be
 * sent, a note; the board's `note` under it as sent. Confirm waits for a driver and a price, runs once at a time and
 * the sheet does not close mid-call. [send] answers null when the board was replaced, else the server's sentence.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrewOfferSheet(sh: CrewOfferShipment, board: CrewOfferBoard, onClose: () -> Unit, send: suspend (JsonObject) -> String?) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    val currencies = board.currencies.orEmpty()
    val crew = sh.crew.orEmpty()
    var picked by remember(sh.id) { mutableStateOf(setOf<String>()) }
    var price by remember(sh.id) { mutableStateOf("") }
    var currency by remember(sh.id) { mutableStateOf(currencies.firstOrNull().orEmpty()) }
    var note by remember(sh.id) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val fallback = stringResource(R.string.st_error)
    // the server's order of the crew, not the taps'; a driver no longer offered cannot stay ticked
    val drivers = crew.map { it.id }.filter { it in picked }
    val ready = drivers.isNotEmpty() && WorkisMoney.wire(price).isNotEmpty()

    ModalBottomSheet(onDismissRequest = { if (!busy) onClose() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colors.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(sh.number?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.crew_offer_title), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink)
            error?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
            FormSection(stringResource(R.string.drivers_title)) {
                crew.forEach { m ->
                    val on = m.id in picked
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().toggleable(value = on, enabled = !busy, role = Role.Checkbox) {
                            picked = if (it) picked + m.id else picked - m.id
                        }.padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Checkbox(checked = on, onCheckedChange = null, enabled = !busy, colors = CheckboxDefaults.colors(checkedColor = Kiremit500, uncheckedColor = colors.muted))
                        Spacer(Modifier.width(8.dp))
                        Text(m.name.orEmpty(), fontSize = 14.sp, color = colors.ink, modifier = Modifier.padding(vertical = 10.dp))
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FormSection(sh.route?.takeIf { it.isNotEmpty() }) {
                    FormRow(
                        stringResource(R.string.crew_offer_price), price, { price = it; error = null }, {}, false,
                        placeholder = "0", keyboardType = KeyboardType.Decimal, mono = true,
                    )
                    if (currencies.isNotEmpty()) KeyPickerRow(stringResource(R.string.currency_field), currency, currencies.map { it to it }, !busy) { currency = it }
                    // the amount as it will be read: one mark is the decimal mark
                    ReadBackRow(price, currency, vat = false)
                    FormRow(stringResource(R.string.crew_offer_note), note, { note = it.take(400) }, {}, false, stacked = true, minLines = 1, maxLines = 3)
                }
                board.note?.takeIf { it.isNotEmpty() }?.let {
                    Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
            Button(
                onClick = {
                    if (busy || !ready) return@Button
                    busy = true; error = null
                    scope.launch {
                        val said = send(CrewOfferBodies.offer(drivers, price, currency, note))
                        busy = false
                        if (said == null) onClose() else error = said.ifEmpty { fallback }
                    }
                },
                enabled = ready && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill, disabledContainerColor = colors.canvas, disabledContentColor = colors.faint),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnKiremitFill)
                else Text(stringResource(R.string.crew_offer_action), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

// --- the driver's card ------------------------------------------------------------------------------------------

/**
 * One offer on Rotam (its own section, under the [R.string.driver_offer_title] header drawn by the caller). [send]
 * posts `cargo/driver/offers/{id}/` and answers null when the server's home replaced the screen, else the refusal's
 * sentence, printed here. Only the server's `facts` are drawn.
 */
@Composable
fun DriverOfferCard(offer: DriverOffer, send: suspend (JsonObject) -> String?) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    var note by remember(offer.id) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember(offer.id) { mutableStateOf<String?>(null) }
    val fallback = stringResource(R.string.st_error)
    fun answer(accept: Boolean) {
        if (busy) return
        busy = true; error = null
        scope.launch {
            val said = send(CrewOfferBodies.driverAnswer(accept, note))
            busy = false
            if (said != null) error = said.ifEmpty { fallback }
        }
    }
    val f = offer.facts

    SurfaceCard {
        offer.note?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted) }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            headLine(f?.number, f?.day, null).takeIf { it.isNotEmpty() }?.let {
                Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
            }
            offerTown(f?.pickup).takeIf { it.isNotEmpty() }?.let { OfferPlace(stringResource(R.string.cargo_pickup), it, WorkisIcons.ShippingBox) }
            offerTown(f?.dropoff).takeIf { it.isNotEmpty() }?.let { OfferPlace(stringResource(R.string.cargo_dropoff), it, WorkisIcons.MapPin) }
            f?.lines.orEmpty().map(::offerLine).filter { it.isNotEmpty() }.forEach { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
            f?.packageNote?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
            // ledger 196's two lines, from `facts.load`
            LoadSaidLine(f?.load)
            LoadHintLine(f?.loadHint)
        }
        offer.priceWords?.takeIf { it.isNotEmpty() }?.let {
            Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink)
        }
        offer.firmNote?.takeIf { it.isNotEmpty() }?.let {
            Text("${stringResource(R.string.driver_offer_firm_note)}: $it", fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink)
        }
        if (offer.accepted) StateLine(WorkisIcons.CheckCircle, stringResource(R.string.driver_offer_accepted), tint = SuccessGreen)
        OutlinedTextField(
            value = note, onValueChange = { note = it.take(400) },
            label = { Text(stringResource(R.string.driver_offer_note)) },
            minLines = 1, maxLines = 3, enabled = !busy, shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
                focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (offer.offered) OfferButton(stringResource(R.string.driver_offer_accept), WorkisIcons.Check, enabled = !busy) { answer(true) }
            OfferButton(stringResource(R.string.driver_ask_decline), null, enabled = !busy) { answer(false) }
            if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Kiremit500)
        }
    }
}

@Composable
private fun OfferPlace(title: String, town: String, icon: ImageVector) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Icon(icon, contentDescription = null, tint = colors.muted, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text("$title · $town", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
    }
}
