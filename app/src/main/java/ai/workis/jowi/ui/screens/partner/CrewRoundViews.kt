package ai.workis.jowi.ui.screens.partner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.workis.jowi.R
import ai.workis.jowi.data.CrewCost
import ai.workis.jowi.data.CrewRound
import ai.workis.jowi.data.CrewRoundBodies
import ai.workis.jowi.data.DriverAsk
import ai.workis.jowi.data.DriverAskForm
import ai.workis.jowi.data.DriverBodies
import ai.workis.jowi.data.TransportLoad
import ai.workis.jowi.data.TransportVehicle
import ai.workis.jowi.data.WorkisClock
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.askLine
import ai.workis.jowi.data.askTown
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import ai.workis.jowi.ui.theme.readingStep
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

/*
 * Ledger 188 — the carrier's INNER price round (Django note 2026-12-20_ic_fiyat_turu.md, services/crew_quote.py;
 * iOS WorkisCrewRoundViews.swift):
 *
 *  · `DriverAskCard` — on the driver's Rotam: what the firm asks a price for. Only the server's `facts` are drawn
 *    (districts, item names, quantities, the day): no firm's name, no street, no phone, no price of the goods.
 *  · `CrewRoundCard` — on the carrier's Kargo, under an OPEN transport request: who answered what, who may still be
 *    asked. "Bunu al" sends NOTHING to the buyer: it opens the carrier's own form with the vehicle filled in and
 *    the cost beside it.
 */

private val fieldShape = RoundedCornerShape(14.dp)

/** A bordered small door — these sections carry no fill of their own. */
@Composable
private fun RoundButton(text: String, icon: ImageVector?, enabled: Boolean, onClick: () -> Unit) {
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

/** Icon + words, muted — a state is never a colour alone. */
@Composable
private fun StateLine(icon: ImageVector, text: String, tint: androidx.compose.ui.graphics.Color = WorkisTheme.colors.muted, size: Int = 13) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontWeight = FontWeight.Medium, fontSize = size.sp, color = tint)
    }
}

// --- the driver's answer --------------------------------------------------------------------------------------

/**
 * One ask on Rotam (its own section, under the [R.string.driver_ask_title] header drawn by the caller). [send]
 * posts `cargo/driver/quotes/{id}/` and answers null when the server took it (the caller has already replaced
 * the screen with the returned home), else the refusal's sentence, printed here.
 *
 * `currencies` / `vehicles` are the home's options: sent → a currency picker beside the price and a vehicle
 * picker with an empty "—" state; absent → the iOS fallback (the currency shown as text, an answer's own kept,
 * no vehicle picker).
 */
@Composable
fun DriverAskCard(ask: DriverAsk, currencies: List<String>, vehicles: List<TransportVehicle>, send: suspend (JsonObject) -> String?) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    // the server's answer is the form's start: a new home with other values starts the form again
    var form by remember(ask.id, ask.state, ask.price, ask.currency, ask.vehicle, ask.noteOwn) { mutableStateOf(DriverAskForm.of(ask, currencies)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember(ask.id) { mutableStateOf<String?>(null) }
    val fallback = stringResource(R.string.st_error)
    fun post(body: JsonObject) {
        if (busy) return
        busy = true; error = null
        scope.launch {
            val said = send(body)
            busy = false
            if (said != null) error = said.ifEmpty { fallback }
        }
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
        focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue,
    )

    SurfaceCard {
        ask.note?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted) }
        AskFacts(ask)
        if (ask.answered) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text(stringResource(R.string.driver_ask_mine), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.muted)
                Text(ask.priceWords.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
                ask.vehicleLabel?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, color = colors.ink) }
            }
        } else if (ask.declined) {
            StateLine(WorkisIcons.Cross, stringResource(R.string.driver_ask_decline))
        }
        if (ask.open == true) {
            OutlinedTextField(
                value = form.price, onValueChange = { form = form.copy(price = it); error = null }, singleLine = true,
                label = { Text(stringResource(R.string.driver_ask_price)) },
                placeholder = { Text("0", color = colors.faint) },
                textStyle = TextStyle(fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = colors.ink).readingStep(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                trailingIcon = {
                    if (currencies.isEmpty()) {
                        Text(form.shownCurrency, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.muted, modifier = Modifier.padding(end = 12.dp))
                    } else {
                        Picker(form.shownCurrency, currencies.map { it to it }, enabled = !busy, mono = true) { form = form.copy(currency = it) }
                    }
                },
                enabled = !busy, shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            )
            if (vehicles.isNotEmpty()) {
                val options = listOf("" to "—") + vehicles.map { v -> v.key.orEmpty() to (v.label?.takeIf { it.isNotEmpty() } ?: v.key.orEmpty()) }
                val shown = options.firstOrNull { it.first == form.vehicle }?.second ?: form.vehicle.ifEmpty { "—" }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    Text(stringResource(R.string.cargo_plan_vehicle), fontSize = 14.sp, color = colors.muted, modifier = Modifier.weight(1f))
                    Picker(shown, options, enabled = !busy, mono = false) { form = form.copy(vehicle = it) }
                }
            }
            OutlinedTextField(
                value = form.note, onValueChange = { form = form.copy(note = it.take(400)) },
                label = { Text(stringResource(R.string.transport_note)) },
                minLines = 1, maxLines = 3, enabled = !busy, shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            )
            error?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundButton(
                    stringResource(if (ask.answered) R.string.driver_ask_correct else R.string.driver_ask_send),
                    WorkisIcons.ArrowRightCircle, enabled = !busy && WorkisMoney.wire(form.price).isNotEmpty(),
                ) { post(form.body()) }
                if (!ask.declined) RoundButton(stringResource(R.string.driver_ask_decline), null, enabled = !busy) { post(DriverBodies.askDecline()) }
                if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
        } else {
            StateLine(WorkisIcons.Clock, stringResource(R.string.driver_ask_closed))
        }
    }
}

/** A value with a menu over the given (key, words) pairs. */
@Composable
private fun Picker(shown: String, options: List<Pair<String, String>>, enabled: Boolean, mono: Boolean, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(enabled = enabled, role = Role.DropdownList) { open = true }.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(shown, fontFamily = if (mono) WorkisMono else null, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.accentText, maxLines = 2)
            Text(" ⌄", color = colors.faint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (key, words) -> DropdownMenuItem(text = { Text(words) }, onClick = { open = false; onPick(key) }) }
        }
    }
}

/** Where from, what, where to, which day — exactly the server's `facts`. */
@Composable
private fun AskFacts(ask: DriverAsk) {
    val colors = WorkisTheme.colors
    val f = ask.facts
    val answerBy = stringResource(R.string.transport_answer_by)
    val head = listOfNotNull(
        f?.number?.takeIf { it.isNotEmpty() },
        f?.day?.takeIf { it.isNotEmpty() }?.let { WorkisClock.day(it) },
        ask.dueAt?.takeIf { ask.open == true && it.isNotEmpty() }?.let { "$answerBy: ${WorkisClock.stamp(it)}" },
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (head.isNotEmpty()) Text(head.joinToString(" · "), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
        f?.pickups.orEmpty().forEach { p -> AskPlace(stringResource(R.string.cargo_pickup), askTown(p), p.lines.orEmpty().map(::askLine), WorkisIcons.ShippingBox, p.load) }
        f?.dropoff?.let { d -> askTown(d).takeIf { it.isNotEmpty() }?.let { AskPlace(stringResource(R.string.cargo_dropoff), it, emptyList(), WorkisIcons.MapPin) } }
        // ledger 196: the request's vehicle hint — read only; the driver's vehicle picker is never pre-filled by it
        LoadHintLine(f?.loadHint)
    }
}

@Composable
private fun AskPlace(title: String, town: String, lines: List<String>, icon: ImageVector, load: TransportLoad? = null) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = colors.muted, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(listOf(title, town).filter { it.isNotEmpty() }.joinToString(" · "), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
        }
        lines.filter { it.isNotEmpty() }.forEach { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
        LoadSaidLine(load)
    }
}

// --- the carrier's round --------------------------------------------------------------------------------------

/**
 * Under an OPEN transport request whose round is not empty (the caller decides): the server's `note`, the
 * answers in its order, then the askable drivers as check rows + "Fiyatlarını sor". [ask] answers null when the
 * board was replaced, else the sentence; [take] answers the taken cost (the caller opens the form) or the sentence.
 */
@Composable
fun CrewRoundCard(
    requestId: String,
    round: CrewRound,
    enabled: Boolean,
    ask: suspend (JsonObject) -> String?,
    take: suspend (JsonObject) -> Pair<CrewCost?, String?>,
    onTaken: (CrewCost) -> Unit,
) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    var picked by remember(requestId) { mutableStateOf(setOf<String>()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember(requestId) { mutableStateOf<String?>(null) }
    val fallback = stringResource(R.string.st_error)
    val crew = round.crew.orEmpty()
    // a driver no longer offered cannot stay ticked
    val ticked = picked.filter { id -> crew.any { it.id == id } }

    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(WorkisIcons.People, contentDescription = null, tint = colors.ink, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.crew_round_title), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
        }
        round.note?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
        round.asks.orEmpty().forEach { a ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(vertical = 2.dp)) {
                Text(a.driver.orEmpty(), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
                if (a.answered) {
                    Text(a.priceWords.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
                    a.vehicleLabel?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, color = colors.ink) }
                    a.note?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted) }
                    if (a.chosen == true) {
                        StateLine(WorkisIcons.CheckCircle, stringResource(R.string.crew_round_taken), tint = SuccessGreen, size = 12)
                    } else {
                        RoundButton(stringResource(R.string.crew_round_take), null, enabled = enabled && !busy) {
                            if (busy) return@RoundButton
                            busy = true; error = null
                            scope.launch {
                                val (cost, said) = take(CrewRoundBodies.choose(a.id))
                                busy = false
                                if (cost != null) onTaken(cost) else error = said?.ifEmpty { null } ?: fallback
                            }
                        }
                    }
                } else if (a.declined) {
                    StateLine(WorkisIcons.Cross, stringResource(R.string.crew_round_declined), size = 12)
                } else {
                    StateLine(WorkisIcons.Clock, stringResource(R.string.crew_round_asked), size = 12)
                }
            }
        }
        if (crew.isNotEmpty()) {
            crew.forEach { m ->
                val on = m.id in ticked
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().toggleable(value = on, enabled = !busy, role = Role.Checkbox) {
                        picked = if (it) picked + m.id else picked - m.id
                    },
                ) {
                    Checkbox(
                        checked = on, onCheckedChange = null, enabled = !busy,
                        colors = CheckboxDefaults.colors(checkedColor = Kiremit500, uncheckedColor = colors.muted),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(m.name.orEmpty(), fontSize = 14.sp, color = colors.ink)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundButton(stringResource(R.string.crew_round_ask), WorkisIcons.QuestionCircle, enabled = enabled && !busy && ticked.isNotEmpty()) {
                    if (busy) return@RoundButton
                    busy = true; error = null
                    scope.launch {
                        val said = ask(CrewRoundBodies.ask(ticked))
                        busy = false
                        if (said == null) picked = emptySet() else error = said.ifEmpty { fallback }
                    }
                }
                if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
        }
        error?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.danger) }
    }
}
