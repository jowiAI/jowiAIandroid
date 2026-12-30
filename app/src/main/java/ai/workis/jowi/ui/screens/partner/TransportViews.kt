package ai.workis.jowi.ui.screens.partner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.workis.jowi.R
import ai.workis.jowi.data.OrderJob
import ai.workis.jowi.data.TransportAnswer
import ai.workis.jowi.data.TransportBoard
import ai.workis.jowi.data.TransportLoad
import ai.workis.jowi.data.TransportLoadHint
import ai.workis.jowi.data.TransportOffer
import ai.workis.jowi.data.TransportPlace
import ai.workis.jowi.data.TransportRequest
import ai.workis.jowi.data.WorkisClock
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.ui.components.FormRow
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

/**
 * Transport quoted per job (ledger 176, Django `services/transport.py`): the carrier's
 * "Taşıma talepleri" rows on Kargo, the form that answers one, and the buyer's quotes under
 * the order stage's `transport` job. Every option, price word and sentence is the server's.
 */

/** "1.250,50 TRY + KDV" — the server's words, the number only when they are missing. */
@Composable
private fun priceLine(words: String?, price: Double?, currency: String?): String =
    "${words?.takeIf { it.isNotEmpty() } ?: WorkisMoney.text(price, currency)} + ${stringResource(R.string.vat_word)}"

/** One request on the carrier's Kargo screen: route, number, answer-by, the places, its own quote, the door. */
@Composable
fun TransportRequestCard(r: TransportRequest, enabled: Boolean, onStand: () -> Unit = {}, onQuote: () -> Unit) {
    val colors = WorkisTheme.colors
    SurfaceCard {
        Text(r.route.orEmpty(), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = colors.ink)
        val answerBy = stringResource(R.string.transport_answer_by)
        val head = listOfNotNull(
            r.number?.takeIf { it.isNotEmpty() },
            r.dueAt?.takeIf { r.isOpen && it.isNotEmpty() }?.let { "$answerBy: ${WorkisClock.stamp(it)}" },
        )
        if (head.isNotEmpty()) {
            Text(head.joinToString("   "), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
        }
        TransportPlaces(r)
        if (!r.isOpen) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(WorkisIcons.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.transport_accepted), fontWeight = FontWeight.Medium, fontSize = 13.sp, color = SuccessGreen)
            }
        }
        r.quote?.let { q ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.transport_my_quote), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.muted)
                Text(priceLine(q.priceWords, q.price, q.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
                q.vehicles?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, color = colors.ink) }
                q.note?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
            }
        }
        // ledger 297: the quote's record, then where it stands — the buyer declined, or asks for a lower price
        TransportTalkLines(r.talk)
        val waits = r.isOpen && r.asked == true
        when {
            r.isOpen && r.quote?.status == "declined" -> TransportStateLine(stringResource(R.string.transport_declined_carrier))
            waits -> TransportStateLine(stringResource(R.string.transport_asked_carrier))
        }
        if (r.isOpen) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                TransportDoor(
                    stringResource(if (r.quote == null) R.string.transport_quote_action else R.string.transport_correct),
                    WorkisIcons.Pencil, enabled, onQuote,
                )
                // "Fiyatım aynı": one press, as on the web and iOS — only while the buyer's ask waits
                if (waits) TransportPlainDoor(stringResource(R.string.transport_stand), enabled, onStand)
            }
        }
    }
}

/** Where the goods are collected, what they are, where they go. No price: the server sends none. */
@Composable
private fun TransportPlaces(r: TransportRequest) {
    val pickups = r.pickups.orEmpty()
    val pickupWord = stringResource(R.string.cargo_pickup)
    pickups.forEachIndexed { i, p ->
        Place(if (pickups.size > 1) "$pickupWord ${i + 1}" else pickupWord, p, WorkisIcons.ShippingBox)
    }
    r.dropoff?.takeIf { d -> listOf(d.district, d.city, d.street).any { !it.isNullOrEmpty() } }?.let { d ->
        Place(stringResource(R.string.cargo_dropoff), d, WorkisIcons.MapPin)
    }
    LoadHintLine(r.loadHint)
}

@Composable
private fun Place(title: String, p: TransportPlace, icon: ImageVector) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = colors.muted, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.muted)
        }
        p.name?.takeIf { it.isNotEmpty() }?.let { Text(it, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink) }
        val town = listOfNotNull(p.district, p.city).filter { it.isNotEmpty() }.joinToString(" / ")
        val address = listOf(p.street.orEmpty(), town).filter { it.isNotEmpty() }.joinToString(", ")
        if (address.isNotEmpty()) Text(address, fontSize = 12.sp, lineHeight = 16.sp, color = colors.ink)
        p.lines.orEmpty().forEach { l ->
            val qty = listOf(WorkisMoney.qty(l.qty), l.unit.orEmpty()).filter { it.isNotEmpty() }.joinToString(" ")
            Text(listOf(l.name.orEmpty(), qty).filter { it.isNotEmpty() }.joinToString(" · "), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
        }
        LoadSaidLine(p.load)
    }
}

/** Ledger 196, under a pickup: "Yük, satıcının söylediği: {words} · {packaging}" — the server's words, only what was said. */
@Composable
internal fun LoadSaidLine(load: TransportLoad?) {
    val line = load?.line?.takeIf { it.isNotEmpty() } ?: return
    Text("${stringResource(R.string.transport_load_said)}: $line", fontSize = 12.sp, lineHeight = 16.sp, color = WorkisTheme.colors.ink)
}

/** Ledger 196, under the request: a lightbulb + "Araç ipucu: {hint} — yalnız en büyük parçaya göre; aracı siz seçersiniz". */
@Composable
internal fun LoadHintLine(hint: TransportLoadHint?) {
    val h = hint?.shown ?: return
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Icon(WorkisIcons.Lightbulb, contentDescription = null, tint = colors.muted, modifier = Modifier.padding(top = 2.dp).size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            "${stringResource(R.string.transport_vehicle_hint)}: $h — ${stringResource(R.string.transport_vehicle_hint_note)}",
            fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted,
        )
    }
}

/** A plain door: accent icon + words, no fill — the screen keeps its one tinted control. */
@Composable
internal fun TransportDoor(text: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    val tint = if (enabled) colors.accentText else colors.faint
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(enabled = enabled, onClick = onClick).padding(vertical = 4.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = tint)
    }
}

/** A picker row of a grouped form over the server's (key, words) pairs. */
@Composable
internal fun KeyPickerRow(label: String, value: String, options: List<Pair<String, String>>, enabled: Boolean, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = enabled) { open = true }.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = 14.sp, color = colors.muted)
            Spacer(Modifier.width(8.dp))
            Spacer(Modifier.weight(1f))
            Text(value.ifEmpty { "—" }, fontSize = 14.sp, color = colors.accentText, maxLines = 2)
            Text(" ⌄", color = colors.faint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (key, words) -> DropdownMenuItem(text = { Text(words) }, onClick = { open = false; onPick(key) }) }
        }
        Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(colors.border).align(Alignment.BottomStart))
    }
}

/**
 * "Gönderilecek tutar · 1,25 TRY + KDV" (ledger 179) under a typed amount; nothing while it is empty or not a number.
 * [vat] false = no "+ KDV" (ledger 198: what a carrier pays its own driver is not a price to the buyer).
 */
@Composable
internal fun ReadBackRow(typed: String, currency: String?, vat: Boolean = true) {
    val amount = TransportAnswer.readBack(typed, currency) ?: return
    val colors = WorkisTheme.colors
    Box {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.transport_will_send), fontSize = 14.sp, color = colors.muted, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(if (vat) "$amount + ${stringResource(R.string.vat_word)}" else amount, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
        }
        Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(colors.border).align(Alignment.BottomStart))
    }
}

/**
 * The carrier's answer to one request (a sheet). `exclusiveNote` on top as sent; price, currency
 * (`currencies`), vehicle and an optional second one (`vehicles`), note; with a `mate`, the two
 * jobs' total. An earlier quote fills everything. Send waits only for a price and a vehicle and
 * runs once at a time; [send] answers null when the form may close, else the server's sentence,
 * printed here.
 *
 * Ledger 198: the vehicle starts only from an earlier quote or from the seller's load hint (196) — the inner round's
 * cost row and "Bunu al" are gone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransportQuoteSheet(
    r: TransportRequest, board: TransportBoard, onClose: () -> Unit,
    send: suspend (JsonObject) -> String?,
) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    val currencies = board.currencies.orEmpty()
    val vehicles = board.vehicles.orEmpty().map { v ->
        v.key.orEmpty() to listOf(v.label?.takeIf { it.isNotEmpty() } ?: v.key.orEmpty(), v.measures.orEmpty()).filter { it.isNotEmpty() }.joinToString(" · ")
    }
    fun vehicleWords(key: String) = vehicles.firstOrNull { it.first == key }?.second ?: key
    var answer by remember(r.id) {
        val known = board.vehicles.orEmpty().mapNotNull { it.key }
        // an earlier quote, then (ledger 196) the seller's load hint — only into an EMPTY form
        mutableStateOf(TransportAnswer.of(r, currencies).suggest(r.loadHint, known))
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val fallback = stringResource(R.string.st_error)
    val canSend = answer.ready && !busy

    ModalBottomSheet(onDismissRequest = { if (!busy) onClose() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colors.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(r.number?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.transport_title), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink)
            board.exclusiveNote?.takeIf { it.isNotEmpty() }?.let { NoteBand(it) }
            error?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
            FormSection(r.route?.takeIf { it.isNotEmpty() }) {
                FormRow(
                    stringResource(R.string.transport_price), answer.price, { answer = answer.copy(price = it) }, {}, false,
                    placeholder = "0", keyboardType = KeyboardType.Decimal, mono = true,
                )
                KeyPickerRow(stringResource(R.string.currency_field), answer.currency, currencies.map { it to it }, !busy) {
                    answer = answer.copy(currency = it)
                }
                ReadBackRow(answer.price, answer.currency)
                KeyPickerRow(
                    stringResource(R.string.cargo_plan_vehicle),
                    if (answer.vehicle.isEmpty()) stringResource(R.string.transport_choose) else vehicleWords(answer.vehicle),
                    vehicles, !busy,
                ) { answer = answer.copy(vehicle = it) }
                KeyPickerRow(
                    stringResource(R.string.transport_second_vehicle),
                    if (answer.vehicle2.isEmpty()) "—" else vehicleWords(answer.vehicle2),
                    listOf("" to "—") + vehicles, !busy,
                ) { answer = answer.copy(vehicle2 = it) }
                FormRow(
                    stringResource(R.string.transport_note), answer.note, { answer = answer.copy(note = it) }, {}, false,
                    stacked = true, minLines = 1, maxLines = 4,
                )
            }
            r.dueAt?.takeIf { it.isNotEmpty() }?.let {
                Text("${stringResource(R.string.transport_answer_by)}: ${WorkisClock.stamp(it)}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
            }
            r.mate?.let { m ->
                FormSection(stringResource(R.string.transport_together_title)) {
                    FormRow(
                        stringResource(R.string.transport_together) + (m.currency?.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""),
                        answer.combined, { answer = answer.copy(combined = it) }, {}, false,
                        placeholder = "—", keyboardType = KeyboardType.Decimal, mono = true,
                    )
                    ReadBackRow(answer.combined, m.currency)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
                    // ledger 198: a group (n > 1) — %1$s = how many, %2$s = their numbers, %3$s = what they bring now;
                    // else %1$s = the accepted job's number, %2$s = its price on its own. `members` is not drawn.
                    val ask = if (m.isGroup) stringResource(R.string.transport_together_ask_many, (m.n ?: 0).toString(), m.number.orEmpty(), m.aloneWords.orEmpty())
                    else stringResource(R.string.transport_together_ask, m.number.orEmpty(), m.aloneWords.orEmpty())
                    Text(ask, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
                    val a = m.day?.takeIf { it.isNotEmpty() }
                    val b = m.myDay?.takeIf { it.isNotEmpty() }
                    // %1$s = the mate's delivery day, %2$s = this request's
                    if (a != null && b != null) Text(stringResource(R.string.transport_days, WorkisClock.day(a), WorkisClock.day(b)), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
                }
            }
            SurfaceCard { TransportPlaces(r) }
            Button(
                onClick = {
                    // read live, not from the composition: a second tap in the same frame finds busy set
                    if (busy || !answer.ready) return@Button
                    busy = true; error = null
                    scope.launch {
                        val said = send(answer.body(r))
                        busy = false
                        if (said == null) onClose() else error = said.ifEmpty { fallback }
                    }
                },
                enabled = canSend,
                colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill, disabledContainerColor = colors.canvas, disabledContentColor = colors.faint),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnKiremitFill)
                else Text(stringResource(R.string.send), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

/**
 * The buyer's side under the order's live step (`job.kind == "transport"`): route and answer-by,
 * then the carriers' quotes in the server's order (cheapest first). `canAccept` → the door, asked
 * first by the stage.
 */
@Composable
internal fun TransportOffers(job: OrderJob, busy: Boolean, onAccept: (TransportOffer) -> Unit, onSay: (TransportOffer, String) -> Unit = { _, _ -> }) {
    val colors = WorkisTheme.colors
    job.route?.takeIf { it.isNotEmpty() }?.let { route ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(route, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 19.sp, color = colors.ink)
            job.dueAt?.takeIf { it.isNotEmpty() }?.let {
                Text("${stringResource(R.string.transport_answer_by)}: ${WorkisClock.stamp(it)}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
            }
        }
    }
    val quotes = job.quotes.orEmpty()
    if (quotes.isEmpty()) Text(stringResource(R.string.transport_none), fontSize = 13.sp, color = colors.muted)
    quotes.forEach { q ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 2.dp)) {
            // ledger 297: a declined quote stays in the list, muted, and says so
            val head = if (q.declined == true) colors.muted else colors.ink
            Text(q.carrier.orEmpty(), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = head)
            Text(priceLine(q.priceWords, q.price, q.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = head)
            q.vehicles?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, color = colors.ink) }
            q.aloneWords?.takeIf { q.combined == true && it.isNotEmpty() }?.let { alone ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(WorkisIcons.Link, contentDescription = null, tint = SuccessGreen, modifier = Modifier.padding(top = 2.dp).size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.transport_combined, alone), fontSize = 12.sp, lineHeight = 16.sp, color = SuccessGreen)
                }
            }
            q.note?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
            TransportTalkLines(q.talk)
            when {
                q.declined == true -> Text(stringResource(R.string.transport_declined), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
                q.asked == true -> TransportStateLine(stringResource(R.string.transport_asked))
            }
            if (q.canAccept == true) TransportDoor(stringResource(R.string.transport_accept), WorkisIcons.Check, !busy) { onAccept(q) }
            if (q.canAsk == true || q.canDecline == true) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    if (q.canAsk == true) TransportPlainDoor(stringResource(R.string.transport_ask_lower), !busy) { onSay(q, "ask") }
                    if (q.canDecline == true) TransportPlainDoor(stringResource(R.string.transport_decline), !busy) { onSay(q, "decline") }
                }
            }
        }
    }
    Text(stringResource(R.string.transport_price_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
}

/** The accept question: "carrier · price + KDV", then the server-side consequence sentence. */
@Composable
internal fun transportAcceptQuestion(q: TransportOffer): String {
    val which = listOfNotNull(q.carrier?.takeIf { it.isNotEmpty() }, priceLine(q.priceWords, q.price, q.currency)).joinToString(" · ")
    return listOf(which, stringResource(R.string.transport_accept_confirm)).filter { it.isNotEmpty() }.joinToString("\n")
}

/** Ledger 297: a transport quote's record, oldest first — the server's sentence as sent, its time under it. No sentence is built here. */
@Composable
internal fun TransportTalkLines(talk: List<ai.workis.jowi.data.TransportTalk>?) {
    val colors = WorkisTheme.colors
    talk.orEmpty().forEach { line ->
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(line.words.orEmpty(), fontSize = 12.sp, lineHeight = 16.sp, color = colors.ink)
            line.at?.takeIf { it.isNotEmpty() }?.let {
                Text(WorkisClock.stamp(it), fontFamily = WorkisMono, fontSize = 10.sp, color = colors.faint)
            }
        }
    }
}

/** Where a bargained quote stands: beige words with the hourglass — a state, never an action. */
@Composable
internal fun TransportStateLine(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(WorkisIcons.Hourglass, contentDescription = null, tint = ai.workis.jowi.ui.theme.Beige, modifier = Modifier.padding(top = 2.dp).size(13.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 12.sp, lineHeight = 16.sp, color = ai.workis.jowi.ui.theme.Beige)
    }
}

/** A plain text door in ink, not tinted: "İndirim iste", "Reddet", "Fiyatım aynı". */
@Composable
internal fun TransportPlainDoor(text: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Text(
        text, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = if (enabled) colors.ink else colors.faint,
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick).padding(vertical = 8.dp),
    )
}

/** "carrier · price + KDV", then what the door does. */
@Composable
internal fun transportSayMessage(q: TransportOffer, decline: Boolean): String {
    val which = listOfNotNull(q.carrier?.takeIf { it.isNotEmpty() }, priceLine(q.priceWords, q.price, q.currency)).joinToString(" · ")
    return listOf(which, stringResource(if (decline) R.string.transport_decline_confirm else R.string.transport_ask_lower_hint)).filter { it.isNotEmpty() }.joinToString("\n")
}

/** The buyer's word to the carrier: the title is the door's own word, one optional note (400 at most). */
@Composable
internal fun TransportSayDialog(title: String, message: String, confirm: String, destructive: Boolean, onDismiss: () -> Unit, onSend: (String) -> Unit) {
    val colors = WorkisTheme.colors
    var said by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(title, color = colors.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(message, color = colors.muted)
                ai.workis.jowi.ui.components.OutlinedTextField(
                    value = said, onValueChange = { said = it.take(400) },
                    placeholder = { Text(stringResource(R.string.transport_say_field), color = colors.faint) },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ai.workis.jowi.ui.theme.Kiremit500, unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue,
                    ),
                    maxLines = 3, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onDismiss(); onSend(said) }) {
                Text(confirm, color = if (destructive) colors.danger else colors.accentText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.muted) } },
    )
}
