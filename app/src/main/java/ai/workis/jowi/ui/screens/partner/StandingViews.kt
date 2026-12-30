package ai.workis.jowi.ui.screens.partner

import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.StandingForm
import ai.workis.jowi.data.StandingPermission
import ai.workis.jowi.data.WorkisClock
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.WorkisMark
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Ledger 238: "Verdiğiniz fiyat izinleri" on Teklifler — drawn only while a permission stands; the badge is the count. */
@Composable
internal fun StandingDoorRow(count: Int, onOpen: () -> Unit) {
    val colors = WorkisTheme.colors
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen)) {
            Icon(WorkisIcons.Tag, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.standing_door), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
            Text(
                WorkisMoney.count(count), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.muted,
                modifier = Modifier.border(1.dp, colors.border, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("›", fontSize = 16.sp, color = colors.faint)
        }
    }
}

/**
 * The seller's standing price permissions that stand now (`GET seller/standing/`): who may order what at
 * which price until when, and the one action — taking a permission back. Forward only: orders already
 * placed stand, which the question says before anything is sent. `onCount` hands the list's size back.
 */
@Composable
internal fun StandingPricesScreen(onCount: (Int) -> Unit, onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<StandingPermission>?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf<StandingPermission?>(null) }
    var busy by remember { mutableStateOf(false) }
    val failWord = stringResource(R.string.st_error)
    var readNo by remember { mutableStateOf(0) }
    ai.workis.jowi.ui.components.RereadOnReturn { readNo++ } // ledger 292
    LaunchedEffect(readNo) {
        val (r, err) = partnerCall(Graph.language.value) { Graph.api.sellerStanding() }
        val list = r?.rows
        if (list != null) { rows = list; onCount(list.size) } else error = r?.error ?: err ?: failWord
    }
    fun revoke(p: StandingPermission) {
        val id = p.quoteId ?: return
        if (busy) return
        busy = true; error = null
        scope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.sellerStandingRevoke(id) }
            busy = false
            if (r != null && r.success != false) {
                val list = r.rows.orEmpty()
                rows = list; note = r.message; onCount(list.size)
            } else error = r?.error ?: err ?: failWord
        }
    }
    asking?.let { p ->
        ConfirmDialog(
            stringResource(R.string.standing_revoke), stringResource(R.string.standing_revoke_ask),
            destructive = false, onDismiss = { asking = null },
        ) { asking = null; revoke(p) }
    }
    ConsoleSub(stringResource(R.string.standing_door), onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            note?.takeIf { it.isNotEmpty() }?.let {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(WorkisIcons.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(18.dp).padding(top = 1.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(it, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink)
                }
            }
            error?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
            val list = rows
            when {
                list != null -> {
                    if (list.isEmpty()) Text(stringResource(R.string.standing_empty), fontSize = 13.sp, color = colors.faint)
                    list.forEach { p -> StandingCard(p, enabled = !busy) { asking = p } }
                }
                error == null -> Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                    WorkisMark(size = 26, breathing = true)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun StandingCard(p: StandingPermission, enabled: Boolean, onRevoke: () -> Unit) {
    val colors = WorkisTheme.colors
    SurfaceCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(p.buyer.orEmpty(), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
                listOfNotNull(p.number, p.until?.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.standing_until_line, WorkisClock.day(it)) })
                    .filter { it.isNotEmpty() }.joinToString(" · ").takeIf { it.isNotEmpty() }
                    ?.let { Text(it, fontSize = 13.sp, color = colors.muted) }
            }
            p.lines.orEmpty().forEach { l ->
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(l.name ?: l.sku.orEmpty(), fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(WorkisMoney.text(l.unitPrice, l.currency), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = colors.ink)
                    }
                    l.maxQty?.let { Text(stringResource(R.string.standing_max_qty, WorkisMoney.field(it)), fontSize = 12.sp, color = colors.muted) }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onRevoke).padding(vertical = 2.dp),
            ) {
                Icon(WorkisIcons.Undo, contentDescription = null, tint = if (enabled) colors.accentText else colors.faint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.standing_revoke), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (enabled) colors.accentText else colors.faint)
            }
        }
    }
}

/**
 * The quote form's standing price permission (ledger 238): the switch, and while it is on the last day
 * (tomorrow … `lastDay`) and the per-order limit (1 … `maxTimes`); the server's sentence under it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StandingFormSection(
    form: StandingForm, on: Boolean, until: LocalDate, times: Int,
    onToggle: (Boolean) -> Unit, onUntil: (LocalDate) -> Unit, onTimes: (Int) -> Unit,
) {
    val colors = WorkisTheme.colors
    var picking by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SurfaceCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.standing_toggle), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.ink, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    Switch(checked = on, onCheckedChange = onToggle, colors = SwitchDefaults.colors(checkedTrackColor = colors.blue))
                }
                if (on) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { picking = true }.padding(vertical = 4.dp)) {
                        Text(stringResource(R.string.standing_until), fontSize = 14.sp, color = colors.muted, modifier = Modifier.weight(1f))
                        Text(WorkisClock.day(until.toString()), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                        Text(" ⌄", color = colors.faint)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.standing_times, times.toString()), fontSize = 14.sp, lineHeight = 19.sp, color = colors.ink, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StandingStepKey("−", times > 1) { onTimes(times - 1) }
                        Spacer(Modifier.width(6.dp))
                        StandingStepKey("+", times < form.most) { onTimes(times + 1) }
                    }
                }
            }
        }
        form.words?.takeIf { it.isNotEmpty() }?.let {
            Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
    if (picking) {
        val (first, last) = remember(form) { form.range(LocalDate.now()) }
        // the picker speaks UTC midnights; the day is a calendar day, so UTC both ways
        val state = rememberDatePickerState(
            initialSelectedDateMillis = until.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !d.isBefore(first) && !d.isAfter(last)
                }
                override fun isSelectableYear(year: Int): Boolean = year in first.year..last.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onUntil(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    picking = false
                }) { Text(stringResource(R.string.done), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun StandingStepKey(sign: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(40.dp).border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) { Text(sign, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = if (enabled) colors.ink else colors.faint) }
}
