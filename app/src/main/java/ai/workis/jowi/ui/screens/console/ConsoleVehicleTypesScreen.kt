package ai.workis.jowi.ui.screens.console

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import ai.workis.jowi.ui.components.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.ConsoleVehicleType
import ai.workis.jowi.data.ConsoleVehicleTypes
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.FormRow
import ai.workis.jowi.ui.components.FormSection
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import ai.workis.jowi.ui.theme.capitals

/**
 * Konsol › Kargo › Araç tipleri (ledger 195, iOS `WorkisConsoleVehicleTypesView`): the ONE vehicle
 * table (Django `services/vehicles.py`) under the coordinator's hand — the web's "Araç tipleri" card.
 * A carrier chooses its vehicle's type from these rows and writes nothing of its own. A type is never
 * deleted: it is closed (offered to nobody, still named where it is carried) and can be opened again.
 * Who may write is the server's `canWrite`: without it the rows are read and no door is drawn. Every
 * refusal is the server's sentence (`error`; `code` is not read).
 */
class ConsoleVehicleTypesViewModel : ViewModel() {
    var page by mutableStateOf<ConsoleVehicleTypes?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var refreshing by mutableStateOf(false)
        private set
    /** A save or a close / reopen is on its way — the sheet holds still. */
    var busy by mutableStateOf(false)
        private set

    val canWrite: Boolean get() = page?.canWrite == true
    val types: List<ConsoleVehicleType> get() = page?.types.orEmpty().filter { !it.key.isNullOrEmpty() }

    private val lang get() = Graph.language.value

    fun load() {
        viewModelScope.launch {
            val (p, err) = partnerCall(lang) { Graph.api.consoleVehicleTypes() }
            refreshing = false
            if (p != null) { page = p; loadError = null } else if (page == null) loadError = err
        }
    }

    fun refresh() { refreshing = true; load() }

    /** One POST; [done] gets null on a 2xx (the list is then the answer's `types`) or the server's sentence. */
    fun post(body: kotlinx.serialization.json.JsonObject, done: (String?) -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            val (r, err) = partnerCall(lang) { Graph.api.consoleVehicleTypeSave(body) }
            busy = false
            if (r != null && r.success != false) {
                val sent = r.types
                if (sent != null) page = (page ?: ConsoleVehicleTypes()).copy(types = sent) else load()
                done(null)
            } else done(err ?: "")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleVehicleTypesScreen(onBack: () -> Unit, vm: ConsoleVehicleTypesViewModel = viewModel()) {
    val colors = WorkisTheme.colors
    LaunchedEffect(Unit) { vm.load() }
    // the sheet: a type to correct, or a new one
    var editing by remember { mutableStateOf<ConsoleVehicleType?>(null) }
    var adding by remember { mutableStateOf(false) }
    ConsoleSub(stringResource(R.string.console_vt_title), onBack, trailing = {
        if (vm.canWrite) IconButton(onClick = { adding = true }) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.console_vt_new), tint = colors.ink)
        }
    }) {
        val page = vm.page
        when {
            page == null && vm.loadError != null -> Text(vm.loadError.orEmpty(), fontSize = 13.sp, color = colors.danger)
            page == null -> Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
            }
            else -> PullToRefreshBox(isRefreshing = vm.refreshing, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
                val rows = vm.types
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth()
                                .background(colors.surface, RoundedCornerShape(20.dp))
                                .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                                .padding(vertical = 4.dp),
                        ) {
                            rows.forEachIndexed { i, type ->
                                if (i > 0) HorizontalDivider(color = colors.border, modifier = Modifier.padding(start = 16.dp))
                                TypeRow(type, canWrite = vm.canWrite) { editing = type }
                            }
                        }
                    }
                    item {
                        val hint = stringResource(R.string.console_vt_hint)
                        Text(
                            if (vm.canWrite) hint else hint + " " + stringResource(R.string.console_vt_read_only),
                            fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        )
                    }
                    item { Spacer(Modifier.height(30.dp)) }
                }
            }
        }
    }
    if (vm.canWrite) {
        val count = vm.types.size
        val classes = vm.page?.classes.orEmpty()
        editing?.let { type -> VehicleTypeSheet(vm, type, classes, count) { editing = null } }
        if (adding) VehicleTypeSheet(vm, null, classes, count) { adding = false }
    }
}

/** One type: its name (faint + `console_vt_closed` when closed), the server's sizes under it, the volume trailing. */
@Composable
private fun TypeRow(type: ConsoleVehicleType, canWrite: Boolean, onOpen: () -> Unit) {
    val colors = WorkisTheme.colors
    val open = type.open
    val sizes = type.sizes(stringResource(R.string.console_vt_door_word))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .clickable(enabled = canWrite, onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(type.name, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = if (open) colors.ink else colors.faint, modifier = Modifier.weight(1f, fill = false))
                // closed: icon + word, never the faint ink alone
                if (!open) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(WorkisIcons.MinusCircle, contentDescription = null, tint = colors.faint, modifier = Modifier.size(12.dp))
                    Text(stringResource(R.string.console_vt_closed), fontSize = 12.sp, color = colors.faint)
                }
            }
            if (sizes.isNotEmpty()) Text(
                sizes, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp,
                color = if (open) colors.muted else colors.faint,
            )
        }
        type.volumeText?.let {
            Spacer(Modifier.width(8.dp))
            Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.faint)
        }
        if (canWrite) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun classWord(c: String): String = when (c) {
    "motosiklet" -> stringResource(R.string.cargo_kind_motosiklet)
    "panelvan" -> stringResource(R.string.cargo_kind_panelvan)
    "kamyonet" -> stringResource(R.string.cargo_kind_kamyonet)
    "kamyon" -> stringResource(R.string.cargo_kind_kamyon)
    else -> c
}

/**
 * A new type (`type == null`) or the correction of one. Names, the load class over the server's
 * `classes`, the place (1 … count; count + 1 for a new one, preset there), the load space and the door
 * in metres — seeded with two decimals, sent as typed, empty = "". Confirm waits for the Turkish name;
 * an existing type's last row closes or reopens it. The sheet holds still while a call is out.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleTypeSheet(vm: ConsoleVehicleTypesViewModel, type: ConsoleVehicleType?, classes: List<String>, count: Int, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    val seed = { d: Double? -> ConsoleVehicleType.seed(d) }
    var tr by remember { mutableStateOf(type?.tr.orEmpty()) }
    var en by remember { mutableStateOf(type?.en.orEmpty()) }
    var klass by remember { mutableStateOf(type?.klass?.takeIf { it.isNotEmpty() } ?: "panelvan") }
    val places = ConsoleVehicleType.places(count, type == null)
    var pos by remember { mutableStateOf(ConsoleVehicleType.initialPos(type, count)) }
    var w by remember { mutableStateOf(seed(type?.w)) }
    var l by remember { mutableStateOf(seed(type?.l)) }
    var h by remember { mutableStateOf(seed(type?.h)) }
    var dw by remember { mutableStateOf(seed(type?.dw)) }
    var dh by remember { mutableStateOf(seed(type?.dh)) }
    var refusal by remember { mutableStateOf<String?>(null) }
    val busy = vm.busy
    val canSave = tr.isNotBlank()
    val fallback = stringResource(R.string.st_error)
    val after = { sentence: String? -> if (sentence == null) onClose() else refusal = sentence.ifEmpty { fallback } }
    ModalBottomSheet(
        onDismissRequest = { if (!vm.busy) onClose() },
        containerColor = colors.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !vm.busy }),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(type?.name ?: stringResource(R.string.console_vt_new), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            Column {
                FormSection(null) {
                    FormRow(stringResource(R.string.console_vt_name_tr), tr, { tr = it; refusal = null }, {}, tick = false)
                    FormRow(stringResource(R.string.console_vt_name_en), en, { en = it; refusal = null }, {}, tick = false)
                    ClassRow(classes, klass) { klass = it; refusal = null }
                    PlaceRow(pos, places) { pos = it; refusal = null }
                }
                Hint(stringResource(R.string.console_vt_class_hint))
            }
            FormSection(stringResource(R.string.cargo_vehicle_load_space).capitals()) {
                Measure(stringResource(R.string.console_vt_inner_width), w) { w = it; refusal = null }
                Measure(stringResource(R.string.console_vt_length), l) { l = it; refusal = null }
                Measure(stringResource(R.string.console_vt_height), h) { h = it; refusal = null }
            }
            Column {
                FormSection(stringResource(R.string.cargo_vehicle_door).capitals()) {
                    Measure(stringResource(R.string.console_vt_door_width), dw) { dw = it; refusal = null }
                    Measure(stringResource(R.string.console_vt_door_entry), dh) { dh = it; refusal = null }
                }
                Hint(stringResource(R.string.console_vt_metres))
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
                        vm.post(ConsoleVehicleType.body(type?.key, tr, en, klass, pos, w, l, h, dw, dh), after)
                    },
                    enabled = !busy && canSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Kiremit400, contentColor = OnKiremitFill,
                        disabledContainerColor = colors.canvas, disabledContentColor = colors.faint,
                    ),
                    modifier = Modifier.height(46.dp),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = OnKiremitFill)
                    else Text(stringResource(if (type == null) R.string.console_vt_add else R.string.cargo_vehicle_save), fontWeight = FontWeight.SemiBold)
                }
            }
            // an existing type: close it, or open it again — never deleted
            val key = type?.key
            if (type != null && !key.isNullOrEmpty()) {
                HorizontalDivider(color = colors.border)
                TextButton(
                    onClick = { refusal = null; vm.post(ConsoleVehicleType.openBody(key, on = !type.open), after) },
                    enabled = !busy,
                ) {
                    Text(
                        stringResource(if (type.open) R.string.console_vt_close else R.string.console_vt_reopen),
                        fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.accentText,
                    )
                }
            }
        }
    }
}

@Composable
private fun Hint(words: String) {
    Text(words, fontSize = 12.sp, lineHeight = 16.sp, color = WorkisTheme.colors.faint, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
}

/** A measure: label, the number as typed (mono, decimal keyboard). */
@Composable
private fun Measure(label: String, value: String, onChange: (String) -> Unit) {
    FormRow(label, value, onChange, {}, tick = false, keyboardType = KeyboardType.Decimal, mono = true)
}

/** A form row of the sheet that is not a text field: label left, its control right, the hairline under it. */
@Composable
private fun SheetRow(label: String, content: @Composable () -> Unit) {
    val colors = WorkisTheme.colors
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp).heightIn(min = 42.dp)) {
            Text(label, fontSize = 14.sp, color = colors.muted, modifier = Modifier.weight(1f))
            content()
        }
        Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(colors.border))
    }
}

/** The load class over the server's `classes`; a class not among them (the type's own) stays first, as sent. */
@Composable
private fun ClassRow(classes: List<String>, chosen: String, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    var open by remember { mutableStateOf(false) }
    val options = if (chosen in classes) classes else listOf(chosen) + classes
    SheetRow(stringResource(R.string.console_vt_class)) {
        Box {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { open = true }.padding(vertical = 8.dp)) {
                Text(classWord(chosen), fontSize = 14.sp, color = colors.ink)
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = colors.muted)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
                options.forEach { c ->
                    DropdownMenuItem(
                        text = { Text(classWord(c), fontSize = 15.sp, color = colors.ink) },
                        trailingIcon = { if (c == chosen) Icon(WorkisIcons.Check, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(16.dp)) },
                        onClick = { open = false; onPick(c) },
                    )
                }
            }
        }
    }
}

/** The place stepper: − n + over 1 … [last]. */
@Composable
private fun PlaceRow(pos: Int, last: Int, onChange: (Int) -> Unit) {
    val colors = WorkisTheme.colors
    SheetRow(stringResource(R.string.console_vt_place)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StepButton("−", enabled = pos > 1) { onChange(pos - 1) }
            Text("$pos", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.ink)
            StepButton("+", enabled = pos < last) { onChange(pos + 1) }
        }
    }
}

@Composable
private fun StepButton(sign: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(30.dp)
            .clip(CircleShape)
            .border(1.dp, colors.border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(sign, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = if (enabled) colors.ink else colors.faint)
    }
}
