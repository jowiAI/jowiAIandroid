package ai.workis.jowi.ui.screens.partner

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import ai.workis.jowi.ui.components.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.CargoDeliverBody
import ai.workis.jowi.data.CargoDriver
import ai.workis.jowi.data.CargoDriversBoard
import ai.workis.jowi.data.CargoRun
import ai.workis.jowi.data.CargoStop
import ai.workis.jowi.data.CargoStopBody
import ai.workis.jowi.data.CrewPostBody
import ai.workis.jowi.data.CrewTalk
import ai.workis.jowi.data.CrewTurn
import ai.workis.jowi.data.DriverAvailableBody
import ai.workis.jowi.data.DriverBodies
import ai.workis.jowi.data.DriverHome
import ai.workis.jowi.data.ScreenContext
import ai.workis.jowi.data.WorkisClock
import ai.workis.jowi.data.crewByline
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.data.talkTitle
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import ai.workis.jowi.ui.theme.readingStep
import kotlinx.coroutines.launch

/*
 * Ledger 187 — the DRIVER's own screen and what the carrier keeps about its drivers (Django note
 * 2026-12-19_surucu_koltugu.md; iOS WorkisDriverView.swift; web twin panel_surucu.html,
 * panel_ic_yazisma.html and the "Sürücüler" card of panel_kargo.html).
 *
 *  · `DriverTab` / `DriverView` — who it is, ONE switch (available ⇄ busy), its stops in order. A
 *    pickup is recorded with the label's code, a delivery with the receiver's code — the same two
 *    sheets the Kargo screen uses. A driver seat has no other screen: every other door answers 403,
 *    so there is no change watch here (`changes/` is closed to it) — pull to refresh only.
 *  · `CrewTalkScreen` — the carrier's inner correspondence about one shipment. The sentence at its
 *    head is the server's. No delete, no edit.
 *  · `CarrierDriversScreen` — the firm's list: add (an invitation), "Kendim sürüyorum", remove.
 *    Every refusal is the server's sentence.
 *
 * §7.1 holds here too: names, streets, plates, phones — no money.
 */

// --- the driver's screen ------------------------------------------------------------------

class DriverViewModel : ViewModel() {
    var home by mutableStateOf<DriverHome?>(null)
        private set
    /** The switch's own answer replaces the row without a second read. */
    var driver by mutableStateOf<CargoDriver?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var note by mutableStateOf<String?>(null)
        private set
    var switching by mutableStateOf(false)
        private set
    var refreshing by mutableStateOf(false)
        private set
    private val lang get() = Graph.language.value

    fun load() { viewModelScope.launch { fetch() } }

    fun refresh() { refreshing = true; load() }

    /** 404: the account is not tied to a driver record — the server's sentence. */
    private suspend fun fetch() {
        val (r, err) = partnerCall(lang) { Graph.api.cargoDriverHome() }
        refreshing = false
        if (r != null) { home = r; driver = r.driver; loadError = null } else if (home == null) loadError = err
    }

    /** The switch moves only when the server has said so; a refusal is its sentence. */
    fun setAvailable(on: Boolean) {
        if (switching) return
        switching = true; note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.cargoDriverAvailable(DriverAvailableBody(on)) }
            switching = false
            val d = r?.driver
            if (d != null) driver = d else note = r?.error ?: err
        }
    }

    /**
     * Ledger 198: the driver's word on an offer (`{accept|decline: true, note?}`) → the server answers with the driver's
     * whole home, which replaces the screen; null = taken, else the refusal's sentence for the offer's own card.
     */
    suspend fun answerOffer(offerId: String, body: kotlinx.serialization.json.JsonObject): String? {
        val (r, err) = partnerCall(lang) { Graph.api.cargoDriverOffer(offerId, body) }
        if (r == null) return err ?: ""
        home = r; r.driver?.let { driver = it }; note = null
        return null
    }

    /** `cargo/runs/{id}/stops/` with the label's code (ledger 89) → null when recorded, else the sheet's sentence. */
    suspend fun pickup(run: CargoRun, stop: CargoStop, code: String, via: String): String? {
        val runId = run.id ?: return null
        val shipmentId = stop.shipmentId ?: return null
        val (r, err) = partnerCall(lang) { Graph.api.cargoRunStop(runId, CargoStopBody(shipmentId, "pickup", code, via)) }
        if (r == null) return err ?: ""
        note = null
        fetch()
        return null
    }

    /** `shipments/{id}/deliver/` with the receiver's 6 digits; the reply's `message` is the note. */
    suspend fun deliver(stop: CargoStop, otp: String): Pair<Boolean, String?> {
        val id = stop.shipmentId ?: return false to null
        val (r, err) = partnerCall(lang) { Graph.api.cargoDeliver(id, CargoDeliverBody(otp)) }
        val ok = r != null && r.success != false
        if (ok) { note = r?.message; fetch() }
        return ok to (if (ok) r?.message else r?.error ?: err)
    }
}

/** The driver seat's bar tab (MainScreen). */
@Composable
fun DriverTab() {
    // a tab root: no seller screen is open
    LaunchedEffect(Unit) { ScreenContext.clear() }
    DriverView(onBack = null)
}

/** A stop waiting for its code. */
private data class StopAct(val run: CargoRun, val stop: CargoStop)

/**
 * Rotam. `onBack` null = the bar's own tab (a headline, no back); else the carrier admin's
 * "Sürücü sayfam" (a sub-page with its back). The crew room opens inside it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverView(onBack: (() -> Unit)?, vm: DriverViewModel = viewModel()) {
    val colors = WorkisTheme.colors
    var crew by remember { mutableStateOf<Pair<String, String?>?>(null) }
    crew?.let { (id, number) ->
        BackHandler { crew = null; vm.load() }
        CrewTalkScreen(id, number, onBack = { crew = null; vm.load() })
        return
    }
    LaunchedEffect(Unit) { vm.load() }
    ai.workis.jowi.ui.components.RereadOnReturn { vm.load() } // ledger 292
    // ledger 296: `changes/` answers a driver with `cargo` alone — a route given or re-planned, a job offered or taken back
    ai.workis.jowi.ui.components.ChangesWatch("cargo") { vm.load() }
    var pickupAct by remember { mutableStateOf<StopAct?>(null) }
    var deliverAct by remember { mutableStateOf<StopAct?>(null) }

    val body: @Composable () -> Unit = {
        val home = vm.home
        when {
            home == null && vm.loadError != null -> Text(vm.loadError.orEmpty(), fontSize = 13.sp, color = colors.danger, modifier = Modifier.padding(horizontal = 4.dp))
            home == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> PullToRefreshBox(isRefreshing = vm.refreshing, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
                val runs = home.runs.orEmpty()
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { DriverHead(vm, home.carrier) }
                    item { NoteBand(vm.note) }
                    // ledger 198: the jobs the firm offers — above the route, one section per offer (the push leads here)
                    items(home.offers.orEmpty(), key = { "offer-" + it.id }) { offer ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.driver_offer_title), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
                            DriverOfferCard(offer) { body -> vm.answerOffer(offer.id, body) }
                        }
                    }
                    if (runs.isEmpty()) item {
                        Text(stringResource(R.string.driver_no_work), fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                    items(runs, key = { it.id ?: it.hashCode().toString() }) { run ->
                        DriverRun(
                            run,
                            onAct = { stop -> if (stop.kind == "pickup") pickupAct = StopAct(run, stop) else deliverAct = StopAct(run, stop) },
                            onTalk = { stop -> stop.shipmentId?.let { crew = it to stop.number } },
                        )
                    }
                    item { Spacer(Modifier.height(30.dp)) }
                }
            }
        }
    }
    if (onBack != null) {
        ConsoleSub(stringResource(R.string.driver_tab), onBack) { body() }
    } else {
        Column(Modifier.fillMaxSize().background(colors.canvas).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.driver_tab), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Spacer(Modifier.height(16.dp))
            body()
        }
    }

    pickupAct?.let { a ->
        PickupSheet(a.stop.number.orEmpty(), a.stop.place, onClose = { pickupAct = null }) { code, via -> vm.pickup(a.run, a.stop, code, via) }
    }
    deliverAct?.let { a ->
        DeliverOtpSheet(a.stop.number.orEmpty(), onClose = { deliverAct = null }) { otp -> vm.deliver(a.stop, otp) }
    }
}

/** Name, "carrier · Sürücü", then THE switch: its label is the state word with an icon — never the switch's colour alone. */
@Composable
private fun DriverHead(vm: DriverViewModel, carrier: String?) {
    val colors = WorkisTheme.colors
    val available = vm.driver?.available == true
    val driverWord = stringResource(R.string.driver_word)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(vm.driver?.name.orEmpty(), fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = colors.ink)
            Text(listOfNotNull(carrier, driverWord).filter { it.isNotEmpty() }.joinToString(" · "), fontSize = 13.sp, color = colors.muted)
        }
        SurfaceCard {
            val word = stringResource(if (available) R.string.driver_available else R.string.driver_busy)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Icon(
                    if (available) WorkisIcons.CheckCircle else WorkisIcons.PauseCircle, contentDescription = null,
                    tint = if (available) SuccessGreen else colors.muted, modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(word, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = colors.ink, modifier = Modifier.weight(1f))
                if (vm.switching) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Kiremit500)
                    Spacer(Modifier.width(10.dp))
                }
                // `checked` is the server's word: the switch moves only with its answer
                Switch(
                    checked = available, onCheckedChange = { vm.setAvailable(it) }, enabled = !vm.switching,
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.blue),
                )
            }
        }
        Text(stringResource(R.string.driver_switch_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

/** "plate · Bugün|Yarın … done/total durak", then the stops in the server's `seq` order. */
@Composable
private fun DriverRun(run: CargoRun, onAct: (CargoStop) -> Unit, onTalk: (CargoStop) -> Unit) {
    val colors = WorkisTheme.colors
    val stops = run.stops.orEmpty().sortedBy { it.seq ?: 0 }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(run.plate ?: "—", fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
            Text("  ·  ", fontSize = 12.sp, color = colors.faint)
            Text(
                stringResource(if (run.day == "tomorrow") R.string.cargo_runs_tomorrow else R.string.cargo_runs_today),
                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.muted,
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${run.doneCount ?: 0}/${stops.size} ${stringResource(R.string.cargo_stops_word)}",
                fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.muted,
            )
        }
        SurfaceCard {
            stops.forEachIndexed { i, stop ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                DriverStop(stop, onAct = { onAct(stop) }, onTalk = { onTalk(stop) })
            }
        }
    }
}

@Composable
private fun DriverStop(stop: CargoStop, onAct: () -> Unit, onTalk: () -> Unit) {
    val colors = WorkisTheme.colors
    val pickup = stop.kind == "pickup"
    val done = !stop.doneAt.isNullOrEmpty()
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            "${stop.seq ?: 0}", fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.muted,
            modifier = Modifier.width(24.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (pickup) WorkisIcons.ShippingBox else WorkisIcons.MapPin, contentDescription = null, tint = colors.muted, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(if (pickup) R.string.cargo_pickup else R.string.cargo_dropoff), fontSize = 12.sp, color = colors.muted)
            }
            val where = listOfNotNull(stop.district, stop.place).filter { it.isNotEmpty() }
            if (where.isNotEmpty()) Text(where.joinToString(" · "), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
            stop.street?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 13.sp, color = colors.muted) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                stop.number?.takeIf { it.isNotEmpty() }?.let {
                    Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
                }
                stop.packages?.let {
                    Text("$it ${stringResource(R.string.cargo_packages_word)}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
                }
                (stop.deadlineWords?.takeIf { it.isNotEmpty() } ?: stop.deadline?.takeIf { it.isNotEmpty() })?.let { d ->
                    // late = a triangle AND the word, never the colour alone
                    val late = stop.late == true
                    val tint = if (late) colors.danger else colors.muted
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (late) WorkisIcons.Warning else WorkisIcons.Clock, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (late) "$d · ${stringResource(R.string.cargo_stop_late)}" else d,
                            fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = tint,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
                if (done) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(WorkisIcons.Check, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(WorkisClock.clock(stop.doneAt).ifEmpty { stop.doneAt.orEmpty() }, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = SuccessGreen)
                    }
                } else {
                    StopButton(
                        stringResource(if (pickup) R.string.cargo_act_scan else R.string.driver_enter_code),
                        if (pickup) WorkisIcons.QrScan else WorkisIcons.Key, onAct,
                    )
                }
                StopButton(talkTitle(stringResource(R.string.driver_write_firm), stop.talk), WorkisIcons.Bubble, onTalk)
            }
        }
    }
}

/** A bordered small door — the screen has no fill of its own (the sheets carry theirs). */
@Composable
private fun StopButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    OutlinedButton(onClick = onClick, modifier = Modifier.height(34.dp)) {
        Icon(icon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink)
    }
}

// --- the inner correspondence -------------------------------------------------------------

/**
 * `cargo/shipments/{id}/crew/`: title = the shipment number; the server's `note` at the head with
 * a lock; turns as plain rows "name · Sürücü · stamp" over the text (the reader's clock). The typed
 * text stays in the field until the server has taken it. No delete, no edit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrewTalkScreen(shipmentId: String, number: String?, onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    val lang = Graph.language.value
    var talk by remember(shipmentId) { mutableStateOf<CrewTalk?>(null) }
    var loadError by remember(shipmentId) { mutableStateOf<String?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var draft by rememberSaveable(shipmentId) { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    fun load() {
        scope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.cargoCrew(shipmentId) }
            refreshing = false
            if (r != null) { talk = r; loadError = null } else if (talk == null) loadError = err
        }
    }
    LaunchedEffect(shipmentId) { load() }
    ai.workis.jowi.ui.components.RereadOnReturn { load() } // ledger 292
    val messages = talk?.messages.orEmpty()
    val listState = rememberLazyListState()
    LaunchedEffect(messages.lastOrNull()?.id) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size) // the note row sits first
    }
    val driverWord = stringResource(R.string.driver_word)

    ConsoleSub(talk?.number?.takeIf { it.isNotEmpty() } ?: number?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.crew_title), onBack) {
        Column(Modifier.fillMaxSize().imePadding()) {
            // ledger 296: a line the firm wrote moves `cargo`; while a line is being typed the pill stands instead of a re-read
            ai.workis.jowi.ui.components.ChangesWatch("cargo", typing = draft.isNotBlank()) { load() }
            val t = talk
            Box(Modifier.weight(1f)) {
                when {
                    t == null && loadError != null -> Text(loadError.orEmpty(), fontSize = 13.sp, color = colors.danger, modifier = Modifier.padding(horizontal = 4.dp))
                    t == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
                    }
                    else -> PullToRefreshBox(isRefreshing = refreshing, onRefresh = { refreshing = true; load() }, modifier = Modifier.fillMaxSize()) {
                        LazyColumn(Modifier.fillMaxSize(), state = listState, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item {
                                // the server's sentence about who reads this room — the app words nothing here
                                t.note?.takeIf { it.isNotEmpty() }?.let { note ->
                                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                                        Icon(WorkisIcons.Lock, contentDescription = null, tint = colors.muted, modifier = Modifier.padding(top = 2.dp).size(14.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(note, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
                                    }
                                }
                                if (messages.isEmpty()) {
                                    Text(stringResource(R.string.crew_empty), fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp))
                                }
                            }
                            items(messages, key = { it.id ?: it.hashCode().toString() }) { m -> CrewRow(m, driverWord) }
                            item { Spacer(Modifier.height(8.dp)) }
                        }
                    }
                }
            }
            if (t != null) {
                sendError?.let { Text(it, fontSize = 12.sp, color = colors.danger, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it; sendError = null },
                        placeholder = { Text(stringResource(R.string.crew_placeholder), color = colors.faint) },
                        shape = RoundedCornerShape(22.dp),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    val text = draft.trim()
                    val canSend = text.isNotEmpty() && !sending
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        if (sending) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
                        else IconButton(
                            onClick = {
                                // the typed text stays in the field until the server has taken it
                                sending = true; sendError = null
                                scope.launch {
                                    val (r, err) = partnerCall(lang) { Graph.api.cargoCrewPost(shipmentId, CrewPostBody(text.take(1000))) }
                                    sending = false
                                    if (r != null) { talk = r; draft = "" } else sendError = err
                                }
                            },
                            enabled = canSend,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.send), tint = if (canSend) Kiremit500 else colors.faint)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun CrewRow(m: CrewTurn, driverWord: String) {
    val colors = WorkisTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            crewByline(m.authorName, m.driver == true, driverWord, m.at?.let { WorkisClock.stamp(it) }),
            fontSize = 12.sp, color = colors.muted,
        )
        SelectionContainer { Text(m.text.orEmpty(), fontSize = 15.sp, lineHeight = 21.sp, color = colors.ink) }
    }
}

// --- the carrier's drivers ----------------------------------------------------------------

/** The server's three states; an unknown one is printed as sent. */
@Composable
internal fun driverStateWord(s: String?, gone: Boolean = false): String = if (gone) stringResource(R.string.driver_invite_gone) else when (s) {
    "invited" -> stringResource(R.string.driver_invited)
    "available" -> stringResource(R.string.driver_available)
    "busy" -> stringResource(R.string.driver_busy)
    else -> s.orEmpty()
}

/** Ledger 188: an invitation that ran out reads as a clock (iOS clock-with-mark), with its own words. */
internal fun driverStateIcon(s: String?, gone: Boolean = false): ImageVector = if (gone) WorkisIcons.Hourglass else when (s) {
    "invited" -> WorkisIcons.Envelope
    "available" -> WorkisIcons.CheckCircle
    else -> WorkisIcons.PauseCircle
}

/** A driver's state: icon + word, muted — never a colour alone. */
@Composable
internal fun DriverState(s: String?, gone: Boolean = false) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(driverStateIcon(s, gone), contentDescription = null, tint = colors.muted, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(driverStateWord(s, gone), fontSize = 12.sp, color = colors.muted)
    }
}

/**
 * Kargo → Rotalar → Sürücüler (`cargo/drivers/`): name, `phoneMasked`, the state; `consent` under the
 * list; "Sürücü sayfam" when a row is `me`. With `canManage`: "+" (an invitation, or "Kendim
 * sürüyorum") and a swipe "Çıkar" behind a confirmation. Refusals are the server's sentences.
 */
@Composable
fun CarrierDriversScreen(onBack: () -> Unit, onMyPage: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    val lang = Graph.language.value
    var board by remember { mutableStateOf<CargoDriversBoard?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var retireTarget by remember { mutableStateOf<CargoDriver?>(null) }
    // ledger 188: the row whose new invitation is on its way (one at a time)
    var reinviting by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    // ledger 199: the firm's vehicles, for the plates under each driver; null until read — a refusal leaves the
    // plates out and nothing is warned about
    var vehicles by remember { mutableStateOf<List<ai.workis.jowi.data.CargoVehicle>?>(null) }
    fun load() {
        scope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.cargoDrivers() }
            if (r != null) { board = r; loadError = null } else if (board == null) loadError = err
        }
        scope.launch { partnerCall(lang) { Graph.api.cargoVehicles() }.first?.let { vehicles = it.vehicles.orEmpty() } }
    }
    LaunchedEffect(Unit) { load() }
    ai.workis.jowi.ui.components.RereadOnReturn { load() } // ledger 292
    val canManage = board?.canManage == true
    val rows = board?.drivers.orEmpty()
    val hasMe = rows.any { it.me == true }

    ConsoleSub(stringResource(R.string.drivers_title), onBack, trailing = {
        if (canManage) IconButton(onClick = { adding = true }) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.driver_add), tint = colors.ink)
        }
    }) {
        val b = board
        when {
            b == null && loadError != null -> Text(loadError.orEmpty(), fontSize = 13.sp, color = colors.danger)
            b == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { NoteBand(note) }
                if (rows.isEmpty()) item {
                    Text(stringResource(R.string.drivers_empty), fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
                }
                items(rows, key = { it.id ?: it.hashCode().toString() }) { d ->
                    val row: @Composable () -> Unit = {
                        DriverRow(
                            d, vehicles = vehicles, canManage = canManage, reinviting = reinviting,
                            onWhatsApp = { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                            onShare = { text ->
                                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                                runCatching { context.startActivity(Intent.createChooser(send, null)) }
                            },
                            onReinvite = {
                                val id = d.id
                                if (id != null && reinviting == null) {
                                    reinviting = id; note = null
                                    scope.launch {
                                        val (r, err) = partnerCall(lang) { Graph.api.cargoDriverSave(DriverBodies.reinvite(id, d.name.orEmpty(), d.phone.orEmpty())) }
                                        if (r == null || r.success == false) note = r?.error ?: err
                                        reinviting = null
                                        load()
                                    }
                                }
                            },
                        )
                    }
                    if (canManage) RetireSwipe(stringResource(R.string.driver_retire), onRetire = { retireTarget = d }) { row() }
                    else row()
                }
                // what adding a driver means — the server's sentence
                b.consent?.takeIf { it.isNotEmpty() }?.let { c ->
                    item { Text(c, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp)) }
                }
                if (hasMe) item {
                    SurfaceCard(Modifier.clickable(onClick = onMyPage)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(WorkisIcons.SteeringWheel, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.driver_my_page), fontSize = 15.sp, color = colors.ink, modifier = Modifier.weight(1f))
                            Text("›", fontSize = 18.sp, color = colors.faint)
                        }
                    }
                }
                item { Spacer(Modifier.height(30.dp)) }
            }
        }
    }
    retireTarget?.let { d ->
        ConfirmDialog(
            title = stringResource(R.string.driver_retire),
            message = listOfNotNull(d.name?.takeIf { it.isNotEmpty() }, stringResource(R.string.driver_retire_confirm)).joinToString("\n"),
            destructive = true,
            onDismiss = { retireTarget = null },
        ) {
            val id = d.id
            retireTarget = null; note = null
            if (id != null) scope.launch {
                val (r, err) = partnerCall(lang) { Graph.api.cargoDriverRetire(id) }
                if (r == null || r.success == false) note = r?.error ?: err // 409: work on the road
                load()
            }
        }
    }
    if (adding) DriverAddSheet(offersSelf = !hasMe, onClose = { adding = false }, onDone = { adding = false; load() })
}

/**
 * Name, `phoneMasked`, the state (icon + words). Ledger 188: `inviteGone` → "Davetin süresi doldu" and, on the admin
 * seat, "Yeniden davet et"; a live `invite` → "WhatsApp'tan gönder" (`waUrl` as sent, hidden when empty) and "Paylaş"
 * (`text` to the system share sheet), one under the other — the carrier hands the link over itself.
 */
@Composable
private fun DriverRow(
    d: CargoDriver, vehicles: List<ai.workis.jowi.data.CargoVehicle>?, canManage: Boolean, reinviting: String?,
    onWhatsApp: (String) -> Unit, onShare: (String) -> Unit, onReinvite: () -> Unit,
) {
    val colors = WorkisTheme.colors
    val gone = d.inviteGone == true
    SurfaceCard {
        Text(d.name.orEmpty(), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            d.phoneMasked?.takeIf { it.isNotEmpty() }?.let {
                Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.muted)
            }
            DriverState(d.state, gone)
        }
        // ledger 199: the vehicles it is written on — "İşi ver" takes the plate from there; neither line for a driver
        // that has not accepted yet, nor while the vehicles are unread
        if (vehicles != null && !d.userId.isNullOrEmpty()) {
            val plates = ai.workis.jowi.data.VehicleCrew.plates(d, vehicles)
            if (plates.isEmpty()) Row(verticalAlignment = Alignment.Top) {
                Icon(WorkisIcons.Warning, contentDescription = null, tint = colors.beige, modifier = Modifier.padding(top = 2.dp).size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.driver_no_vehicle), fontSize = 12.sp, lineHeight = 16.sp, color = colors.beige)
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(WorkisIcons.Truck, contentDescription = null, tint = colors.muted, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(plates.joinToString(" · "), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.muted)
            }
        }
        val invite = d.invite
        if (gone && canManage) {
            val busy = reinviting != null
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onReinvite, enabled = !busy, modifier = Modifier.height(34.dp)) {
                    Icon(WorkisIcons.Retry, contentDescription = null, tint = if (busy) colors.faint else colors.ink, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.driver_invite_again), fontWeight = FontWeight.Medium, fontSize = 13.sp, color = if (busy) colors.faint else colors.ink)
                }
                if (reinviting == d.id) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
        } else if (invite != null) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                invite.waUrl?.takeIf { it.isNotEmpty() }?.let { wa ->
                    InviteDoor(stringResource(R.string.driver_invite_whats_app), WorkisIcons.Bubble) { onWhatsApp(wa) }
                }
                invite.text?.takeIf { it.isNotEmpty() }?.let { text ->
                    InviteDoor(stringResource(R.string.driver_invite_share), Icons.Filled.Share) { onShare(text) }
                }
            }
        }
    }
}

/** A borderless door: accent icon + words — the list keeps no fill of its own. */
@Composable
private fun InviteDoor(text: String, icon: ImageVector, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp)) {
        Icon(icon, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.accentText)
    }
}

/**
 * "+ Sürücü": name, phone and — if known — the address the invitation is ALSO mailed to (ledger 188: optional;
 * `driver_invite_note` under the fields). The admin may also seat its OWN
 * account as a driver ("Kendim sürüyorum") — phone only, no invitation; hidden once a `me` row exists.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DriverAddSheet(offersSelf: Boolean, onClose: () -> Unit, onDone: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    val lang = Graph.language.value
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val fallback = stringResource(R.string.st_error)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
        focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue,
    )
    fun send(body: kotlinx.serialization.json.JsonObject) {
        busy = true; error = null
        scope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.cargoDriverSave(body) }
            busy = false
            if (r != null && r.success != false) onDone() else error = r?.error ?: err ?: fallback
        }
    }
    // ledger 188: the address is optional — without it the carrier hands the link over itself
    val canAdd = name.isNotBlank() && phone.isNotBlank() && !busy
    ModalBottomSheet(
        onDismissRequest = { if (!busy) onClose() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colors.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.driver_add), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink)
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(120) }, singleLine = true,
                label = { Text(stringResource(R.string.driver_name)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone, onValueChange = { phone = it.take(32) }, singleLine = true,
                label = { Text(stringResource(R.string.driver_phone)) },
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = colors.ink).readingStep(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = email, onValueChange = { email = it.trim() }, singleLine = true,
                label = { Text(stringResource(R.string.driver_email)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
                shape = RoundedCornerShape(14.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.driver_invite_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
            if (offersSelf) {
                OutlinedButton(
                    onClick = { send(DriverBodies.self(phone.trim())) },
                    enabled = phone.isNotBlank() && !busy,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                ) {
                    Icon(WorkisIcons.SteeringWheel, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.driver_self), fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.ink)
                }
                Text(stringResource(R.string.driver_self_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
            }
            error?.let { Text(it, fontSize = 13.sp, color = colors.danger) }
            Button(
                onClick = { send(DriverBodies.driver(null, name.trim(), phone.trim(), email.trim())) },
                enabled = canAdd,
                colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill, disabledContainerColor = colors.canvas, disabledContentColor = colors.faint),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnKiremitFill)
                else Text(stringResource(R.string.driver_add), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}
