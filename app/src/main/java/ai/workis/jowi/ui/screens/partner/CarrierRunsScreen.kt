package ai.workis.jowi.ui.screens.partner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import ai.workis.jowi.ui.components.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.ArrowDropDown
import ai.workis.jowi.data.VehicleKind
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
import androidx.compose.ui.res.stringResource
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
import ai.workis.jowi.data.CargoPlanBody
import ai.workis.jowi.data.CargoRun
import ai.workis.jowi.data.CargoStop
import ai.workis.jowi.data.CargoStopBody
import ai.workis.jowi.data.CargoVehicle
import ai.workis.jowi.data.CargoDriver
import ai.workis.jowi.data.DriverBodies
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.ChangesWatch
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import ai.workis.jowi.ui.theme.readingStep
import ai.workis.jowi.ui.theme.capitals

/**
 * Rotalar — the carrier's runs per vehicle AND per day (Django note 2026-10-03 §I,
 * slice 5): `GET cargo/runs/`, `POST cargo/runs/plan/`, `POST cargo/runs/{id}/stops/`,
 * and the vehicles behind them (`cargo/vehicles/`). Read-mostly and plain: the stop
 * order, the deadlines and what did not fit are the server's. Only a PICKUP is ticked
 * here — a dropoff closes through the OTP delivery door (Kargo screen), so the app
 * never offers that tick. §7.1: names, streets and plates only — no money here.
 */
class CargoRunsViewModel : ViewModel() {
    var runs by mutableStateOf<List<CargoRun>?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    /** a refusal's sentence (tick, retire) */
    var note by mutableStateOf<String?>(null)
        private set
    /** the numbers the last plan could not fit; the screen words them */
    var leftOut by mutableStateOf<List<String>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var vehicles by mutableStateOf<List<CargoVehicle>?>(null)
        private set
    var vehiclesError by mutableStateOf<String?>(null)
        private set
    var vehiclesNote by mutableStateOf<String?>(null)
        private set
    /** Ledger 187: the firm's drivers — names for the vehicle rows and the sheet's picker; a refusal leaves them out. */
    var drivers by mutableStateOf<List<CargoDriver>>(emptyList())
        private set
    /** Ledger 199: the drivers' list was read — only then "no driver" is a fact worth a warning. */
    var driversRead by mutableStateOf(false)
        private set

    /** Ledger 199: the vehicle sheet reads the drivers again after "Sürücü ekle"; a refusal keeps what stands. */
    suspend fun fetchDrivers() {
        partnerCall(lang) { Graph.api.cargoDrivers() }.first?.let { drivers = it.drivers.orEmpty(); driversRead = true }
    }
    private val lang get() = Graph.language.value

    fun load() {
        viewModelScope.launch { fetch() }
    }

    fun refresh() { refreshing = true; load() }

    private suspend fun fetch() {
        val (r, err) = partnerCall(lang) { Graph.api.cargoRuns() }
        refreshing = false
        if (r != null) { runs = r.runs.orEmpty(); loadError = null } else if (runs == null) loadError = err
    }

    /** Ledger 193: the type picker's list as the last `cargo/vehicles/` answer sent it (null = an older server). */
    var vehicleKinds by mutableStateOf<List<VehicleKind>?>(null)
        private set

    fun loadVehicles() {
        viewModelScope.launch { fetchVehicles() }
    }

    private suspend fun fetchVehicles() {
        val (r, err) = partnerCall(lang) { Graph.api.cargoVehicles() }
        if (r != null) { vehicles = r.vehicles.orEmpty(); vehicleKinds = r.kinds; vehiclesError = null } else if (vehicles == null) vehiclesError = err
        fetchDrivers()
    }

    /**
     * A pickup only — the dropoff is never offered (the server refuses it; the OTP door closes it).
     * Ledger 89: the stop is recorded only with the label's code (`code`, `via` = camera | typed),
     * never the stop's own number. → null when recorded, else the server's sentence for the sheet.
     */
    suspend fun pickup(run: CargoRun, stop: CargoStop, code: String, via: String): String? {
        val runId = run.id ?: return null
        val shipmentId = stop.shipmentId ?: return null
        val (r, err) = partnerCall(lang) { Graph.api.cargoRunStop(runId, CargoStopBody(shipmentId, "pickup", code, via)) }
        if (r == null) return err ?: ""
        note = null
        fetch()
        return null
    }

    /** `vehicleId` = a vehicle's id or "all". → null when planned, else the server's sentence. */
    suspend fun plan(vehicleId: String, day: String): String? {
        val (r, err) = partnerCall(lang) { Graph.api.cargoRunsPlan(CargoPlanBody(vehicleId, day)) }
        if (r == null) return err
        note = null
        leftOut = r.leftOut.orEmpty()
        fetch()
        return null
    }

    /**
     * Add (no id) or correct (ledger 187: with `id`). → null when saved, else the server's sentence as
     * sent (400 duplicate plate, 409 a plate in another carrier's record). Only a ready and available
     * driver stays on the vehicle — the server drops the others without a word.
     */
    suspend fun saveVehicle(
        id: String?, plate: String, kind: String, capacityKg: Int?,
        ownership: String, ownerName: String, driverUserIds: List<String>,
    ): String? {
        val body = DriverBodies.vehicle(id, plate, kind, capacityKg, ownership, ownerName, driverUserIds)
        val (r, err) = partnerCall(lang) { Graph.api.cargoVehicleSave(body) }
        if (r == null || r.success == false) return r?.error ?: err
        fetchVehicles()
        return null
    }

    /** Soft — runs and shipments keep the plate. */
    fun retire(v: CargoVehicle) {
        val id = v.id ?: return
        vehiclesNote = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.cargoVehicleRetire(id) }
            if (r == null || r.success == false) vehiclesNote = r?.error ?: err
            fetchVehicles()
        }
    }
}

private enum class FleetPage { Fleet, Area, Calendar, Reviews, Vehicles, Drivers, MyDriverPage }


@Composable
private fun kindWord(k: String): String = when (k) {
    "motosiklet" -> stringResource(R.string.cargo_kind_motosiklet)
    "panelvan" -> stringResource(R.string.cargo_kind_panelvan)
    "kamyonet" -> stringResource(R.string.cargo_kind_kamyonet)
    "kamyon" -> stringResource(R.string.cargo_kind_kamyon)
    else -> k
}

@Composable
private fun runStatusWord(s: String?): String = when (s) {
    "planned" -> stringResource(R.string.cargo_run_planned)
    "active" -> stringResource(R.string.cargo_run_active)
    "done" -> stringResource(R.string.cargo_run_done)
    else -> s.orEmpty()
}

private fun runStatusIcon(s: String?): ImageVector = when (s) {
    "active" -> WorkisIcons.Truck
    "done" -> WorkisIcons.Check
    else -> WorkisIcons.Calendar
}

/** An ISO stamp as HH:mm in the device's zone; anything else as sent. */
private fun clock(s: String): String = runCatching {
    OffsetDateTime.parse(s).atZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
}.getOrElse { s }

/** Rotalar: the runs per vehicle and day. The vehicles and the drivers live on "Bölge ve filo" (ledger 277). */
@Composable
fun CarrierRunsScreen(onBack: () -> Unit, vm: CargoRunsViewModel = viewModel()) {
    RunsPageView(vm, onBack)
}

/**
 * "Bölge ve filo" (ledgers 277 / 280): the web's third tab, a door of its own on the Kargo bar. Top to bottom:
 * Hizmet bölgesi · Takvim, then Sürücüler · Araçlar, then Puanlar, then the Workis tariff as a read-only section
 * (not drawn when its door does not answer). The inner pages are in `CarrierAreaScreens.kt`.
 */
@Composable
fun CarrierFleetScreen(onBack: () -> Unit, vm: CargoRunsViewModel = viewModel(), areaVm: CarrierAreaViewModel = viewModel()) {
    var page by rememberSaveable { mutableStateOf(FleetPage.Fleet) }
    if (page != FleetPage.Fleet && page != FleetPage.MyDriverPage) BackHandler { page = FleetPage.Fleet }
    when (page) {
        FleetPage.Fleet -> FleetPageView(areaVm, onBack) { page = it }
        FleetPage.Area -> CarrierAreaScreen(areaVm, onBack = { page = FleetPage.Fleet })
        FleetPage.Calendar -> CarrierCalendarScreen(areaVm, onBack = { page = FleetPage.Fleet })
        FleetPage.Reviews -> CarrierReviewsScreen(areaVm, onBack = { page = FleetPage.Fleet })
        FleetPage.Vehicles -> VehiclesPageView(vm, onBack = { page = FleetPage.Fleet })
        // ledger 187: the firm's drivers, and the admin's own driver page when it drives too
        FleetPage.Drivers -> CarrierDriversScreen(onBack = { page = FleetPage.Fleet }, onMyPage = { page = FleetPage.MyDriverPage })
        FleetPage.MyDriverPage -> {
            BackHandler { page = FleetPage.Drivers }
            DriverView(onBack = { page = FleetPage.Drivers })
        }
    }
}

@Composable
private fun FleetPageView(areaVm: CarrierAreaViewModel, onBack: () -> Unit, open: (FleetPage) -> Unit) {
    LaunchedEffect(Unit) { areaVm.loadTariff() }
    ai.workis.jowi.ui.components.RereadOnReturn { areaVm.loadTariff() } // ledger 292
    ConsoleSub(stringResource(R.string.cargo_area_fleet), onBack) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // where the carrier works, and when: the area decides which jobs are offered
            FleetDoor(WorkisIcons.MapPin, stringResource(R.string.cargo_area_title)) { open(FleetPage.Area) }
            FleetDoor(WorkisIcons.Calendar, stringResource(R.string.cargo_calendar_title)) { open(FleetPage.Calendar) }
            Spacer(Modifier.height(4.dp))
            // the drivers first: a vehicle is driven by one of them
            FleetDoor(WorkisIcons.People, stringResource(R.string.drivers_title)) { open(FleetPage.Drivers) }
            FleetDoor(WorkisIcons.Truck, stringResource(R.string.cargo_vehicles)) { open(FleetPage.Vehicles) }
            Spacer(Modifier.height(4.dp))
            FleetDoor(androidx.compose.material.icons.Icons.Outlined.Star, stringResource(R.string.cargo_reviews_title)) { open(FleetPage.Reviews) }
            Spacer(Modifier.height(4.dp))
            TariffSection(areaVm.tariff)
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun FleetDoor(icon: ImageVector, title: String, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    SurfaceCard(Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(title, fontSize = 15.sp, color = colors.ink, modifier = Modifier.weight(1f))
            Text("›", fontSize = 18.sp, color = colors.faint)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RunsPageView(vm: CargoRunsViewModel, onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    LaunchedEffect(Unit) { vm.load() }
    // the server's `day`: today | tomorrow
    var day by rememberSaveable { mutableStateOf("today") }
    var planning by remember { mutableStateOf(false) }
    ConsoleSub(stringResource(R.string.cargo_runs), onBack, trailing = {
        if (vm.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
        IconButton(onClick = { planning = true }) {
            Icon(WorkisIcons.Route, contentDescription = stringResource(R.string.cargo_plan_run), tint = colors.ink, modifier = Modifier.size(22.dp))
        }
    }) {
        ChangesWatch("cargo", "orders") { vm.load() } // a pickup ticked elsewhere, a re-plan from the web
        DaySwitch(day) { day = it }
        Spacer(Modifier.height(12.dp))
        val runs = vm.runs
        when {
            runs == null && vm.loadError != null -> Text(vm.loadError.orEmpty(), fontSize = 13.sp, color = colors.danger)
            runs == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> {
                val shown = runs.filter { it.day == day }
                val leftWord = stringResource(R.string.cargo_left_out)
                PullToRefreshBox(isRefreshing = vm.refreshing, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { NoteBand(vm.note) }
                        if (vm.leftOut.isNotEmpty()) item { NoteBand("$leftWord ${vm.leftOut.joinToString(", ")}") }
                        if (shown.isEmpty()) item {
                            Text(stringResource(R.string.cargo_runs_empty), fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
                        }
                        items(shown, key = { it.id ?: it.hashCode().toString() }) { run -> RunSection(run, vm) }
                        item { Spacer(Modifier.height(30.dp)) }
                    }
                }
            }
        }
    }
    if (planning) PlanRunSheet(vm, day) { planning = false }
}

@Composable
private fun DaySwitch(day: String, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    val days = listOf("today" to stringResource(R.string.cargo_runs_today), "tomorrow" to stringResource(R.string.cargo_runs_tomorrow))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        days.forEachIndexed { i, (key, label) ->
            SegmentedButton(
                selected = day == key, onClick = { onPick(key) },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = days.size),
                colors = SegmentedButtonDefaults.colors(activeContainerColor = colors.surface, activeContentColor = colors.ink, inactiveContainerColor = colors.canvas, inactiveContentColor = colors.muted),
            ) { Text(label, fontSize = 13.sp) }
        }
    }
}

/** plate · status words · done/stops, then the stops in the server's `seq` order. */
@Composable
private fun RunSection(run: CargoRun, vm: CargoRunsViewModel) {
    val colors = WorkisTheme.colors
    val stops = run.stops.orEmpty().sortedBy { it.seq ?: 0 }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(run.plate ?: "—", fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.ink)
            Text("  ·  ", fontSize = 12.sp, color = colors.faint)
            Icon(runStatusIcon(run.status), contentDescription = null, tint = colors.muted, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(runStatusWord(run.status), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.muted)
            Spacer(Modifier.weight(1f))
            Text(
                "${run.doneCount ?: 0}/${stops.size} ${stringResource(R.string.cargo_stops_word)}",
                fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.muted,
            )
        }
        SurfaceCard {
            run.note?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, color = colors.muted) }
            stops.forEachIndexed { i, stop ->
                if (i > 0 || !run.note.isNullOrEmpty()) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                StopRow(run, stop, vm)
            }
        }
    }
}

@Composable
private fun StopRow(run: CargoRun, stop: CargoStop, vm: CargoRunsViewModel) {
    val colors = WorkisTheme.colors
    val pickup = stop.kind == "pickup"
    val kindText = stringResource(if (pickup) R.string.cargo_pickup else R.string.cargo_dropoff)
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 2.dp)) {
        Icon(
            if (pickup) WorkisIcons.ShippingBox else WorkisIcons.MapPin,
            contentDescription = kindText, tint = colors.accentText, modifier = Modifier.padding(top = 2.dp).size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stop.number.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
                Spacer(Modifier.width(8.dp))
                Text(kindText, fontSize = 12.sp, color = colors.muted)
            }
            stop.place?.takeIf { it.isNotEmpty() }?.let { Text(it, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.ink) }
            val where = listOfNotNull(stop.district, stop.street).filter { it.isNotEmpty() }
            if (where.isNotEmpty()) Text(where.joinToString(" · "), fontSize = 12.sp, color = colors.muted)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (stop.deadlineWords?.takeIf { it.isNotEmpty() } ?: stop.deadline?.takeIf { it.isNotEmpty() })?.let { d ->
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
                stop.packages?.let {
                    Text("$it ${stringResource(R.string.cargo_packages_word)}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.muted)
                }
            }
            val done = stop.doneAt
            if (!done.isNullOrEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(WorkisIcons.Check, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(clock(done), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = SuccessGreen)
                }
            } else if (pickup) {
                // the pickup only, and only with the label's code (ledger 89); a dropoff closes through the OTP delivery door
                var pickupOpen by remember { mutableStateOf(false) }
                OutlinedButton(onClick = { pickupOpen = true }, enabled = !vm.busy, modifier = Modifier.height(34.dp)) {
                    Icon(WorkisIcons.QrScan, contentDescription = null, tint = colors.ink, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.cargo_act_scan), fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink)
                }
                if (pickupOpen) {
                    PickupSheet(stop.number.orEmpty(), stop.place, onClose = { pickupOpen = false }) { code, via -> vm.pickup(run, stop, code, via) }
                }
            }
        }
    }
}

/** One choice of a short list: selected = a solid kiremit border and a tick (selection grammar). */
@Composable
private fun ChoiceRow(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Kiremit500 else colors.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Text(text, fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
        if (selected) Icon(WorkisIcons.Check, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(16.dp))
    }
}

/**
 * "Rotayı planla": one vehicle (or every vehicle by direction, "all") for today or
 * tomorrow. Re-planning replaces that day's run(s); what did not fit comes back as
 * `leftOut` numbers, worded on the runs page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlanRunSheet(vm: CargoRunsViewModel, initialDay: String, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { vm.loadVehicles() }
    var vehicleId by remember { mutableStateOf("all") }
    var day by remember { mutableStateOf(initialDay) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val fallback = stringResource(R.string.st_error)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colors.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.cargo_plan_run), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink)
            Eyebrow(stringResource(R.string.cargo_plan_vehicle).capitals())
            ChoiceRow(stringResource(R.string.cargo_plan_all_vehicles), vehicleId == "all") { vehicleId = "all" }
            vm.vehicles.orEmpty().forEach { v ->
                val id = v.id ?: return@forEach
                ChoiceRow(listOfNotNull(v.plate, v.kindLabel).joinToString(" · "), vehicleId == id) { vehicleId = id }
            }
            Eyebrow(stringResource(R.string.cargo_plan_day).capitals())
            DaySwitch(day) { day = it }
            error?.let { Text(it, fontSize = 13.sp, color = colors.danger) }
            Button(
                onClick = {
                    busy = true; error = null
                    scope.launch {
                        val msg = vm.plan(vehicleId, day)
                        busy = false
                        if (msg == null) onClose() else error = msg.ifEmpty { fallback }
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill, disabledContainerColor = colors.canvas, disabledContentColor = colors.faint),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnKiremitFill)
                else Text(stringResource(R.string.cargo_plan_run), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

/**
 * The carrier's vehicles: plate · kind · capacities, whose vehicle it is and who drives it
 * (ledger 187). Swipe to retire (soft — runs and shipments keep the plate), behind a
 * confirmation; "+" adds one, a tap corrects one (the same sheet, with `id`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehiclesPageView(vm: CargoRunsViewModel, onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    LaunchedEffect(Unit) { vm.loadVehicles() }
    ai.workis.jowi.ui.components.RereadOnReturn { vm.loadVehicles() } // ledger 292
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CargoVehicle?>(null) }
    var retireTarget by remember { mutableStateOf<CargoVehicle?>(null) }
    ConsoleSub(stringResource(R.string.cargo_vehicles), onBack, trailing = {
        IconButton(onClick = { adding = true }) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cargo_vehicle_add), tint = colors.ink)
        }
    }) {
        val list = vm.vehicles
        when {
            list == null && vm.vehiclesError != null -> Text(vm.vehiclesError.orEmpty(), fontSize = 13.sp, color = colors.danger)
            list == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { NoteBand(vm.vehiclesNote) }
                if (list.isEmpty()) item {
                    Text(stringResource(R.string.cargo_vehicles_empty), fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
                }
                items(list, key = { it.id ?: it.hashCode().toString() }) { v ->
                    RetireSwipe(stringResource(R.string.cargo_vehicle_retire), onRetire = { retireTarget = v }) {
                        VehicleRow(v, vm.drivers, vm.driversRead) { editing = v }
                    }
                }
                item { Spacer(Modifier.height(30.dp)) }
            }
        }
    }
    retireTarget?.let { v ->
        ConfirmDialog(
            title = stringResource(R.string.cargo_vehicle_retire),
            message = listOfNotNull(v.plate, stringResource(R.string.cargo_vehicle_retire_confirm)).joinToString("\n"),
            destructive = true,
            onDismiss = { retireTarget = null },
        ) { vm.retire(v) }
    }
    if (adding) VehicleSheet(vm, null) { adding = false }
    editing?.let { v -> VehicleSheet(vm, v) { editing = null } }
}

/** A row that snaps back after the swipe — the confirmation decides, never the gesture. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RetireSwipe(label: String, onRetire: () -> Unit, content: @Composable () -> Unit) {
    val colors = WorkisTheme.colors
    val state = rememberSwipeToDismissBoxState(confirmValueChange = { v -> if (v == SwipeToDismissBoxValue.EndToStart) onRetire(); false })
    SwipeToDismissBox(
        state = state, enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(colors.danger.copy(alpha = 0.18f), RoundedCornerShape(20.dp)).padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.danger)
            }
        },
    ) { content() }
}

/** "Özmal" · "Sözleşmeli · Ayşe Demir" — null on a server that does not send `ownership`. */
@Composable
private fun whose(v: CargoVehicle): String? = when (v.ownership) {
    "contracted" -> listOfNotNull(stringResource(R.string.vehicle_contracted), v.ownerName).filter { it.isNotEmpty() }.joinToString(" · ")
    "own" -> stringResource(R.string.vehicle_own)
    else -> null
}

@Composable
private fun VehicleRow(v: CargoVehicle, drivers: List<CargoDriver>, driversRead: Boolean, onOpen: () -> Unit) {
    val colors = WorkisTheme.colors
    val locale = Locale.forLanguageTag(Graph.language.value)
    val packagesWord = stringResource(R.string.cargo_packages_word)
    SurfaceCard(Modifier.clickable(onClick = onOpen)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(v.plate.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink)
            Spacer(Modifier.width(8.dp))
            (v.kindLabel ?: v.kind)?.let { Text(it, fontSize = 13.sp, color = colors.muted) }
        }
        val caps = listOfNotNull(
            v.capacityKg?.let { "$it kg" },
            v.capacityM3?.let { NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }.format(it) + " m³" },
            v.koliCapacity?.let { "$it $packagesWord" },
        )
        if (caps.isNotEmpty()) Text(caps.joinToString(" · "), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.muted)
        whose(v)?.let { Text(it, fontSize = 12.sp, color = colors.muted) }
        // ledger 199: who drives it, one line each with its state — the route goes to the first ready and available
        // one (the server's rule, only drawn here)
        ai.workis.jowi.data.VehicleCrew.of(v, drivers).forEach { d ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(WorkisIcons.SteeringWheel, contentDescription = null, tint = colors.muted, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("${d.name.orEmpty()} · ${driverStateWord(d.state)}", fontSize = 12.sp, color = colors.muted)
            }
        }
        if (driversRead && v.driverUserIds.isNullOrEmpty()) Row(verticalAlignment = Alignment.Top) {
            Icon(WorkisIcons.Warning, contentDescription = null, tint = colors.beige, modifier = Modifier.padding(top = 2.dp).size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.vehicle_no_driver), fontSize = 12.sp, lineHeight = 16.sp, color = colors.beige)
        }
    }
}

/**
 * "+ Araç" and the correction of one (ledger 187): plate, kind, capacity (kg, optional), whose vehicle
 * it is (a contracted one asks the name on its registration — declared, no paper; Save waits for it)
 * and the drivers written on it. Only a driver that accepted its invitation and marked itself available
 * can be ticked; the others are shown with their state. Refusals are the server's sentences.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleSheet(vm: CargoRunsViewModel, vehicle: CargoVehicle?, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    var plate by remember { mutableStateOf(vehicle?.plate.orEmpty()) }
    // ledgers 193 / 194: the picker is the server's `kinds`; the four words only without it
    val fallbackKinds = VehicleKind.FALLBACK.map { VehicleKind(it, kindWord(it)) }
    val options = VehicleKind.options(vm.vehicleKinds, fallbackKinds, vehicle?.kind, vehicle?.kindLabel)
    var kind by remember { mutableStateOf(VehicleKind.initial(vm.vehicleKinds, vehicle?.kind)) }
    val chosen = options.firstOrNull { it.key == kind }
    val loadSpace = chosen?.measures?.takeIf { it.isNotBlank() }
    val door = chosen?.door?.takeIf { it.isNotBlank() }
    var capacity by remember { mutableStateOf(vehicle?.capacityKg?.toString().orEmpty()) }
    var ownership by remember { mutableStateOf(if (vehicle?.ownership == "contracted") "contracted" else "own") }
    var ownerName by remember { mutableStateOf(vehicle?.ownerName.orEmpty()) }
    var picked by remember { mutableStateOf(vehicle?.driverUserIds.orEmpty()) }
    // ledger 199: "Sürücü ekle" opens the invitation over this sheet — what was typed here stays
    var addingDriver by remember { mutableStateOf(false) }
    val canSave = plate.isNotBlank() && kind != null && (ownership != "contracted" || ownerName.isNotBlank())
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val fallback = stringResource(R.string.st_error)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
        focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue,
    )
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colors.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(vehicle?.plate?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.cargo_vehicle_add), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink)
            OutlinedTextField(
                value = plate, onValueChange = { plate = it.take(16) },
                singleLine = true,
                label = { Text(stringResource(R.string.cargo_vehicle_plate)) },
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = colors.ink).readingStep(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                shape = RoundedCornerShape(14.dp), colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Eyebrow(stringResource(R.string.cargo_vehicle_kind).capitals())
            KindPickerRow(options, chosen) { kind = it }
            loadSpace?.let { FactRow(stringResource(R.string.cargo_vehicle_load_space), it) }
            door?.let { FactRow(stringResource(R.string.cargo_vehicle_door), it) }
            if (loadSpace != null || door != null) {
                Text(stringResource(R.string.cargo_vehicle_load_space_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
            }
            OutlinedTextField(
                value = capacity, onValueChange = { v -> capacity = v.filter { it.isDigit() }.take(6) },
                singleLine = true,
                label = { Text(stringResource(R.string.cargo_vehicle_capacity_kg)) },
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = colors.ink).readingStep(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp), colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Eyebrow(stringResource(R.string.vehicle_ownership).capitals())
            ChoiceRow(stringResource(R.string.vehicle_own), ownership == "own") { ownership = "own" }
            ChoiceRow(stringResource(R.string.vehicle_contracted), ownership == "contracted") { ownership = "contracted" }
            if (ownership == "contracted") {
                OutlinedTextField(
                    value = ownerName, onValueChange = { ownerName = it.take(160) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.vehicle_owner_name)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp), colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Eyebrow(stringResource(R.string.drivers_title).capitals())
            // ledger 199: every driver of the firm with its state; one without an account or not ready and available
            // cannot be picked — the server would drop it
            vm.drivers.forEach { d ->
                val uid = d.userId?.takeIf { it.isNotEmpty() }
                DriverPickRow(d, selected = d.assignable && uid != null && uid in picked) {
                    if (uid != null) picked = if (uid in picked) picked - uid else picked + uid
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) { addingDriver = true }.padding(horizontal = 4.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.driver_add), fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.accentText)
            }
            Text(stringResource(R.string.vehicle_drivers_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
            error?.let { Text(it, fontSize = 13.sp, color = colors.danger) }
            Button(
                onClick = {
                    busy = true; error = null
                    scope.launch {
                        // only who can be given work now is sent — what the server would keep anyway
                        val ok = vm.drivers.filter { it.assignable }.mapNotNull { it.userId }.toSet()
                        val msg = vm.saveVehicle(
                            vehicle?.id, plate.trim(), kind.orEmpty(), capacity.toIntOrNull(),
                            ownership, ownerName.trim(), picked.filter { it in ok },
                        )
                        busy = false
                        if (msg == null) onClose() else error = msg.ifEmpty { fallback }
                    }
                },
                enabled = canSave && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill, disabledContainerColor = colors.canvas, disabledContentColor = colors.faint),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OnKiremitFill)
                else Text(stringResource(R.string.cargo_vehicle_save), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
    if (addingDriver) DriverAddSheet(
        offersSelf = vm.drivers.none { it.me == true },
        onClose = { addingDriver = false },
        onDone = { addingDriver = false; scope.launch { vm.fetchDrivers() } },
    )
}

/** Ledger 193: the type picker — the chosen row's label as sent, `cargo_vehicle_kind_choose` until one is chosen. */
@Composable
private fun KindPickerRow(options: List<VehicleKind>, chosen: VehicleKind?, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    val shape = RoundedCornerShape(14.dp)
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().background(colors.surface, shape).border(1.dp, colors.border, shape)
                .clickable { open = true }.padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            Text(
                chosen?.label?.takeIf { it.isNotBlank() } ?: chosen?.key ?: stringResource(R.string.cargo_vehicle_kind_choose),
                fontSize = 15.sp, color = if (chosen == null) colors.faint else colors.ink, modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = colors.muted)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
            options.forEach { k ->
                val key = k.key ?: return@forEach
                DropdownMenuItem(
                    text = { Text(k.label?.takeIf { it.isNotBlank() } ?: key, fontSize = 15.sp, color = colors.ink) },
                    trailingIcon = { if (key == chosen?.key) Icon(WorkisIcons.Check, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(16.dp)) },
                    onClick = { open = false; onPick(key) },
                )
            }
        }
    }
}

/** A read-only fact of the chosen type (load space, door opening): label left, the server's sentence right. */
@Composable
private fun FactRow(label: String, value: String) {
    val colors = WorkisTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = colors.muted)
        Spacer(Modifier.width(10.dp))
        Text(value, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
    }
}

/**
 * A driver in the vehicle sheet (ledger 187): ticked = the selection grammar (kiremit border + tick).
 * One that is not `ready && available` shows its state (icon + word) and cannot be ticked.
 */
@Composable
private fun DriverPickRow(d: CargoDriver, selected: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val enabled = d.assignable
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Kiremit500 else colors.border, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(d.name.orEmpty(), fontSize = 14.sp, color = if (enabled) colors.ink else colors.muted)
            DriverState(d.state, d.inviteGone == true)
        }
        if (selected) Icon(WorkisIcons.Check, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(16.dp))
    }
}
