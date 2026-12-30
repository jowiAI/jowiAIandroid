package ai.workis.jowi.ui.screens.partner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.CargoArea
import ai.workis.jowi.data.CargoCalDay
import ai.workis.jowi.data.CargoCalDays
import ai.workis.jowi.data.CargoCalEvent
import ai.workis.jowi.data.CargoCalPlace
import ai.workis.jowi.data.CargoCalendar
import ai.workis.jowi.data.CargoReview
import ai.workis.jowi.data.CargoReviews
import ai.workis.jowi.data.CargoTariff
import ai.workis.jowi.data.WorkisClock
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.jsonBody
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.OutlinedTextField
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch

/**
 * The carrier's "Bölge ve filo" page beyond the fleet (ledger 280): the service area (read and write), the
 * calendar, the ratings with the objection, the tariff (read). One rule on the server (`carrier_seat.py`); the
 * doors are closed to a driver seat (403) — the page says the server's sentence.
 */
class CarrierAreaViewModel : ViewModel() {
    private val lang get() = Graph.language.value

    // ── the service area ──
    var area by mutableStateOf<CargoArea?>(null)
        private set
    var areaError by mutableStateOf<String?>(null)
        private set
    var name by mutableStateOf("")
        private set
    val cities = mutableStateListOf<String>()
    var picked by mutableStateOf<Set<String>>(emptySet())
        private set
    var dirty by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var note by mutableStateOf<String?>(null)
        private set
    var noteIsError by mutableStateOf(false)
        private set

    private fun seed(a: CargoArea) {
        area = a
        name = a.serviceArea.orEmpty()
        picked = a.districts.orEmpty().toSet()
        cities.clear(); cities.addAll(a.shownCities())
        dirty = false
    }

    fun loadArea() {
        areaError = null
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.cargoArea() }
            val a = r?.area
            if (a != null) seed(a) else if (area == null) areaError = r?.error ?: err ?: "—"
        }
    }

    fun rename(text: String) { name = text; dirty = true }
    fun toggle(district: String) { picked = if (district in picked) picked - district else picked + district; dirty = true }
    fun addCity(city: String) { if (city !in cities) cities += city; dirty = true }
    fun pickAll(city: String) { picked = picked + area?.choices?.get(city).orEmpty(); dirty = true }
    fun removeCity(city: String) { picked = picked - area?.choices?.get(city).orEmpty().toSet(); cities.remove(city); dirty = true }

    /** Nothing is written until here: the list is one decision, sent whole. */
    fun saveArea(saved: String) {
        val a = area ?: return
        if (busy) return
        busy = true
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) {
                Graph.api.cargoAreaSave(jsonBody("serviceArea" to name.trim(), "cities" to cities.toList(), "districts" to a.ordered(cities, picked)))
            }
            busy = false
            val ok = r != null && r.success != false
            note = if (ok) r?.message ?: saved else r?.error ?: err
            noteIsError = !ok
            if (ok) r?.area?.let { seed(it) } ?: loadArea()
        }
    }

    // ── the calendar ──
    var calendar by mutableStateOf<CargoCalendar?>(null)
        private set
    var calendarError by mutableStateOf<String?>(null)
        private set
    var calRefreshing by mutableStateOf(false)
        private set

    /** Ledger 288: the calendar pile on screen — 0 Planlanan, 1 Teslim edilen. */
    var calPile by mutableStateOf(0)

    fun loadCalendar(pulled: Boolean = false) {
        calendarError = null
        calRefreshing = pulled
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.cargoCalendar() }
            calRefreshing = false
            val c = r?.calendar
            if (c != null) calendar = c else if (calendar == null) calendarError = err ?: "—"
        }
    }

    // ── the ratings ──
    var reviews by mutableStateOf<CargoReviews?>(null)
        private set
    var reviewsError by mutableStateOf<String?>(null)
        private set
    var revRefreshing by mutableStateOf(false)
        private set
    var revBusy by mutableStateOf(false)
        private set
    var revNote by mutableStateOf<String?>(null)
        private set
    var revNoteIsError by mutableStateOf(false)
        private set

    fun loadReviews(pulled: Boolean = false) {
        reviewsError = null
        revRefreshing = pulled
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.cargoReviews() }
            revRefreshing = false
            val p = r?.reviews
            if (p != null) reviews = p else if (reviews == null) reviewsError = err ?: "—"
        }
    }

    /** The answer is `{status, reviews}`; a refusal comes in the server's sentence (window over, objected already). */
    fun objectTo(id: String, text: String) {
        if (revBusy) return
        revBusy = true
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.cargoReviewObject(id, jsonBody("text" to text.trim())) }
            revBusy = false
            val ok = r != null && r.success != false
            revNote = if (ok) r?.message else r?.error ?: err
            revNoteIsError = !ok
            r?.reviews?.let { reviews = it } ?: loadReviews()
        }
    }

    // ── the tariff (read on the page itself; no answer = no section) ──
    var tariff by mutableStateOf<CargoTariff?>(null)
        private set

    fun loadTariff() {
        viewModelScope.launch { partnerCall(lang) { Graph.api.cargoTariff() }.first?.tariff?.let { tariff = it } }
    }
}

@Composable
private fun PageNote(words: String?, error: Boolean) {
    val colors = WorkisTheme.colors
    if (words.isNullOrEmpty()) return
    if (error) Text(words, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger, modifier = Modifier.padding(horizontal = 4.dp))
    else SurfaceCard(border = colors.beigeBg, fill = colors.beigeBg) { Text(words, fontSize = 13.sp, lineHeight = 18.sp, color = colors.beige) }
}

@Composable
private fun PageWait(error: String?, onRetry: () -> Unit) {
    val colors = WorkisTheme.colors
    if (error != null) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(error, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger)
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry), color = colors.accentText) }
    } else Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
    }
}

@Composable
private fun Head(words: String, modifier: Modifier = Modifier) {
    Text(words, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WorkisTheme.colors.ink, modifier = modifier.padding(horizontal = 4.dp))
}

@Composable
private fun Hint(words: String) {
    Text(words, fontSize = 12.sp, lineHeight = 16.sp, color = WorkisTheme.colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable
private fun FactLine(label: String, value: String, labelMuted: Boolean = false) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, fontSize = 14.sp, color = if (labelMuted) colors.muted else colors.ink, modifier = Modifier.weight(1f))
        Text(value, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.ink)
    }
}

// ── Hizmet bölgesi ───────────────────────────────────────────────────────────

/**
 * The districts the carrier serves: a section per province with its districts as tick rows. Nothing is written
 * until "Kaydet" (the page's one fill) — it posts `serviceArea`, `cities`, `districts` whole.
 */
@Composable
fun CarrierAreaScreen(vm: CarrierAreaViewModel, onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    LaunchedEffect(Unit) { if (vm.area == null) vm.loadArea() }
    // ledger 292: read again on return — never over unsaved ticks
    ai.workis.jowi.ui.components.RereadOnReturn(hold = vm.dirty) { vm.loadArea() }
    val saved = stringResource(R.string.src_saved)
    ConsoleSub(stringResource(R.string.cargo_area_title), onBack, trailing = {
        Button(
            onClick = { vm.saveArea(saved) }, enabled = vm.dirty && !vm.busy,
            colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
            contentPadding = PaddingValues(horizontal = 14.dp), modifier = Modifier.height(36.dp),
        ) { Text(stringResource(R.string.src_save), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1) }
    }) {
        val area = vm.area
        if (area == null) { PageWait(vm.areaError) { vm.loadArea() }; return@ConsoleSub }
        val choices = area.choices.orEmpty()
        val collator = remember { java.text.Collator.getInstance(java.util.Locale("tr", "TR")) }
        val others = choices.keys.filter { it !in vm.cities }.sortedWith(collator)
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (!vm.note.isNullOrEmpty()) item { PageNote(vm.note, vm.noteIsError) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Head(stringResource(R.string.cargo_area_name))
                    OutlinedTextField(
                        value = vm.name, onValueChange = vm::rename, singleLine = true,
                        placeholder = { Text(stringResource(R.string.cargo_area_name_prompt), fontSize = 14.sp, color = colors.faint) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Hint(stringResource(R.string.cargo_area_rule))
                }
            }
            items(vm.cities.toList(), key = { it }) { city -> CitySection(city, choices[city].orEmpty(), vm) }
            if (others.isNotEmpty()) item {
                var menu by remember { mutableStateOf(false) }
                Box {
                    SurfaceCard(Modifier.clickable { menu = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.cargo_area_add_city), fontSize = 15.sp, color = colors.ink)
                        }
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        others.forEach { c ->
                            DropdownMenuItem(text = { Text(c, fontSize = 14.sp, color = colors.ink) }, onClick = { menu = false; vm.addCity(c) })
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(30.dp)) }
        }
    }
}

@Composable
private fun CitySection(city: String, all: List<String>, vm: CarrierAreaViewModel) {
    val colors = WorkisTheme.colors
    val n = all.count { it in vm.picked }
    var menu by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Head(
                "$city · " + if (n == 0) stringResource(R.string.cargo_area_none) else "$n " + stringResource(R.string.cargo_area_districts_word),
                Modifier.weight(1f),
            )
            Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.size(36.dp)) {
                    Icon(WorkisIcons.Dots, contentDescription = city, tint = colors.ink, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.cargo_area_all), fontSize = 14.sp, color = colors.ink) }, onClick = { menu = false; vm.pickAll(city) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.cargo_area_remove_city), fontSize = 14.sp, color = colors.danger) }, onClick = { menu = false; vm.removeCity(city) })
                }
            }
        }
        SurfaceCard {
            Column {
                all.forEachIndexed { i, d ->
                    if (i > 0) HorizontalDivider(color = colors.border)
                    val on = d in vm.picked
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Checkbox) { vm.toggle(d) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(d, fontSize = 14.sp, color = colors.ink, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, modifier = Modifier.weight(1f))
                        // the tick itself says "chosen" — a mark, not a colour alone
                        if (on) Icon(WorkisIcons.Check, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// ── Takvim ───────────────────────────────────────────────────────────────────

/** The calendar day of a moment on the reader's clock; a bare date as written. */
private fun calDay(at: String?): String? =
    WorkisClock.zoned(at)?.toLocalDate()?.toString() ?: at?.take(10)?.takeIf { it.length == 10 }

private fun calMoment(at: String?): Long = WorkisClock.zoned(at)?.toInstant()?.toEpochMilli() ?: 0L

/**
 * Two piles (ledger 288): "Planlanan" — the jobs not yet delivered on their promised day, today first and onward,
 * then "Geçmiş" (a promise that passed undelivered), the capacity row on top; "Teslim edilen" — by the day of
 * delivery, newest first. A list, not a month grid; a day with nothing is not drawn.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarrierCalendarScreen(vm: CarrierAreaViewModel, onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    LaunchedEffect(Unit) { vm.loadCalendar() }
    // ledger 292: the calendar watches `cargo` as Kargo and Seferler do, and reads again on return
    ai.workis.jowi.ui.components.ChangesWatch("cargo") { vm.loadCalendar() }
    ConsoleSub(stringResource(R.string.cargo_calendar_title), onBack) {
        val cal = vm.calendar
        if (cal == null) { PageWait(vm.calendarError) { vm.loadCalendar() }; return@ConsoleSub }
        val planned = remember(cal) { CargoCalDays.planned(cal, ::calDay) }
        val delivered = remember(cal) { CargoCalDays.delivered(cal, ::calDay, ::calMoment) }
        val today = cal.today.orEmpty()
        val coming = planned.filter { it.day >= today }
        val past = planned.filter { it.day < today }.reversed()
        PullToRefreshBox(isRefreshing = vm.calRefreshing, onRefresh = { vm.loadCalendar(pulled = true) }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf(
                            stringResource(R.string.cargo_cal_planned) + " (${planned.sumOf { it.load }})",
                            stringResource(R.string.cargo_cal_delivered) + " (${delivered.sumOf { it.load }})",
                        ).forEachIndexed { i, label ->
                            SegmentedButton(
                                selected = vm.calPile == i, onClick = { vm.calPile = i },
                                shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = colors.surface, activeContentColor = colors.ink,
                                    inactiveContainerColor = colors.canvas, inactiveContentColor = colors.muted,
                                ),
                                icon = {},
                            ) { Text(label, fontSize = 13.sp, maxLines = 1, softWrap = false) }
                        }
                    }
                }
                if (vm.calPile == 0) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SurfaceCard { FactLine(stringResource(R.string.cargo_cal_capacity), cal.capacity?.toString() ?: "—") }
                            if (cal.capacity == null) Hint(stringResource(R.string.cargo_cal_no_capacity))
                        }
                    }
                    if (planned.isEmpty()) item { Text(stringResource(R.string.cargo_cal_empty), fontSize = 14.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp)) }
                    items(coming, key = { it.day }) { d -> DaySection(d, cal.capacity, today, delivered = false) }
                    if (past.isNotEmpty()) {
                        item { Text(stringResource(R.string.cargo_cal_past), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.ink, modifier = Modifier.padding(horizontal = 4.dp)) }
                        items(past, key = { it.day }) { d -> DaySection(d, cal.capacity, today, delivered = false) }
                    }
                } else {
                    if (delivered.isEmpty()) item { Text(stringResource(R.string.cargo_cal_delivered_empty), fontSize = 14.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp)) }
                    // a delivered day is never measured against the fleet: "n gönderi"
                    items(delivered, key = { "d" + it.day }) { d -> DaySection(d, null, today, delivered = true) }
                }
                item { Spacer(Modifier.height(30.dp)) }
            }
        }
    }
}

@Composable
private fun DaySection(d: CargoCalDay, capacity: Int?, today: String, delivered: Boolean) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (d.day == today) stringResource(R.string.cargo_cal_today) + " · " else "") + WorkisClock.day(d.day),
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.ink, modifier = Modifier.weight(1f),
            )
            // the jobs shown on the day against the fleet's capacity; without a fleet, the count alone
            Text(
                capacity?.let { "${d.load}/$it" } ?: ("${d.load} " + stringResource(R.string.cargo_cal_load_word)),
                fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.muted,
            )
        }
        if (d.events.isNotEmpty()) SurfaceCard {
            d.events.forEachIndexed { i, e ->
                if (i > 0) HorizontalDivider(color = colors.border)
                EventRow(e, delivered)
            }
        }
    }
}

/** "A → B" from the two words that stand; a missing one drops the arrow, both missing drop the line. */
private fun routeWords(a: String?, b: String?): String? =
    listOfNotNull(a, b).filter { it.isNotEmpty() }.joinToString(" → ").ifEmpty { null }

@Composable
private fun EventRow(e: CargoCalEvent, delivered: Boolean) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(e.number.orEmpty(), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink, modifier = Modifier.weight(1f))
            e.statusLabel?.takeIf { it.isNotEmpty() }?.let { StatusPill(it) }
        }
        // ledger 286: the route (districts and direction) on its own line, the firms under it
        routeWords(e.pickup?.district, e.dropoff?.district)?.let {
            Text(it, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.ink)
        }
        routeWords(e.pickup?.name, e.dropoff?.name)?.let {
            Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
        }
        // the promise's hour is never printed (ledger 284); a delivered job prints the HOUR of its
        // delivery alone — the day is the section's heading (ledger 288)
        val hour = if (delivered) WorkisClock.clock(e.deliveredAt) else ""
        if (hour.isNotEmpty() || e.fee != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(hour, fontFamily = WorkisMono, fontSize = 12.sp, color = colors.muted, modifier = Modifier.weight(1f))
            e.fee?.let { Text(WorkisMoney.text(it, e.currency), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink) }
        }
    }
}

// ── Puanlar ──────────────────────────────────────────────────────────────────

/** What the buyers and the sellers gave this carrier, and the objection to one of them — only on `canObject`. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarrierReviewsScreen(vm: CarrierAreaViewModel, onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    LaunchedEffect(Unit) { vm.loadReviews() }
    ai.workis.jowi.ui.components.RereadOnReturn { vm.loadReviews() } // ledger 292
    // ledger 295: a carrier rating moves `cargo` — the page reads itself when one arrives
    ai.workis.jowi.ui.components.ChangesWatch("cargo") { vm.loadReviews() }
    var target by remember { mutableStateOf<CargoReview?>(null) }
    ConsoleSub(stringResource(R.string.cargo_reviews_title), onBack) {
        val page = vm.reviews
        if (page == null) { PageWait(vm.reviewsError) { vm.loadReviews() }; return@ConsoleSub }
        PullToRefreshBox(isRefreshing = vm.revRefreshing, onRefresh = { vm.loadReviews(pulled = true) }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!vm.revNote.isNullOrEmpty()) item { PageNote(vm.revNote, vm.revNoteIsError) }
                item {
                    SurfaceCard {
                        val count = page.count ?: 0
                        FactLine(stringResource(R.string.cargo_reviews_average), if (count > 0) String.format(java.util.Locale.US, "%.1f / 5", page.average ?: 0.0) else "—", labelMuted = true)
                        FactLine(stringResource(R.string.cargo_reviews_title), "$count", labelMuted = true)
                        FactLine(
                            // the window stands in the label ("Bırakılan iş · 30 gün"), the value is the count alone (ledger 282)
                            stringResource(R.string.cargo_reviews_drops) + (page.dropWindowDays?.let { " · $it " + stringResource(R.string.cargo_reviews_last_days) } ?: ""),
                            "${page.dropsRecent ?: 0}",
                            labelMuted = true,
                        )
                        page.objectionDays?.let { FactLine(stringResource(R.string.cargo_review_window), "$it", labelMuted = true) }
                    }
                }
                val rows = page.recent.orEmpty()
                if (rows.isEmpty()) item { Text(stringResource(R.string.cargo_reviews_none), fontSize = 14.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp)) }
                else item {
                    SurfaceCard {
                        rows.forEachIndexed { i, r ->
                            if (i > 0) HorizontalDivider(color = colors.border)
                            ReviewRow(r, vm.revBusy) { target = r }
                        }
                    }
                }
                item { Spacer(Modifier.height(30.dp)) }
            }
        }
    }
    target?.let { r ->
        var text by remember(r.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { target = null },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.cargo_review_object), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.cargo_review_object_hint), fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
                    OutlinedTextField(
                        value = text, onValueChange = { text = it }, minLines = 3,
                        placeholder = { Text(stringResource(R.string.cargo_review_object_field), fontSize = 14.sp, color = colors.faint) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = { TextButton(onClick = { target = null }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
            confirmButton = {
                TextButton(onClick = { target = null; r.id?.let { vm.objectTo(it, text) } }, enabled = text.isNotBlank()) {
                    Text(stringResource(R.string.send), color = if (text.isNotBlank()) colors.accentText else colors.faint, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}

@Composable
private fun ReviewRow(r: CargoReview, busy: Boolean, onObject: () -> Unit) {
    val colors = WorkisTheme.colors
    val rating = r.rating ?: 0
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // the rating in digits beside the stars — never the stars' colour alone
            Text("$rating/5", fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
            Row(Modifier.weight(1f).clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                for (i in 1..5) Icon(Icons.Outlined.Star, contentDescription = null, tint = if (i <= rating) colors.beige else colors.border, modifier = Modifier.size(13.dp))
            }
            r.at?.takeIf { it.isNotEmpty() }?.let { Text(WorkisClock.day(it), fontFamily = WorkisMono, fontSize = 12.sp, color = colors.muted) }
        }
        listOfNotNull(r.by, r.shipmentNumber).filter { it.isNotEmpty() }.joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
            Text(it, fontSize = 13.sp, color = colors.muted)
        }
        r.comment?.takeIf { it.isNotEmpty() }?.let { SelectionContainer { Text(it, fontSize = 14.sp, lineHeight = 19.sp, color = colors.ink) } }
        when (r.status) {
            "objected" -> StateLine(WorkisIcons.Hourglass, stringResource(R.string.cargo_review_objected), colors.beige)
            "removed" -> StateLine(WorkisIcons.MinusCircle, stringResource(R.string.cargo_review_removed), colors.muted)
        }
        if (r.canObject == true && r.id != null) OutlinedButton(onClick = onObject, enabled = !busy) {
            Text(stringResource(R.string.cargo_review_object), fontSize = 13.sp, color = colors.ink)
        }
    }
}

@Composable
private fun StateLine(icon: androidx.compose.ui.graphics.vector.ImageVector, words: String, tint: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(words, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tint)
    }
}

// ── Workis tarifesi (a section of the page itself) ───────────────────────────

/** Read, never set: the price of a job from the pool. Not drawn when the door did not answer or sent no level. */
@Composable
fun TariffSection(tariff: CargoTariff?) {
    val levels = tariff?.levels.orEmpty()
    if (levels.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Head(stringResource(R.string.cargo_tariff_title))
        SurfaceCard { levels.forEach { l -> FactLine(l.label?.takeIf { it.isNotEmpty() } ?: l.level.orEmpty(), WorkisMoney.text(l.fee, tariff?.currency)) } }
        Hint(stringResource(R.string.cargo_tariff_hint))
    }
}
