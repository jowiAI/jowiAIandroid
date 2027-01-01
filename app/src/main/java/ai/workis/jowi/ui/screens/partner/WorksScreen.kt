package ai.workis.jowi.ui.screens.partner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.PhoneOrderForm
import ai.workis.jowi.data.PurchaseListRow
import ai.workis.jowi.data.Work
import ai.workis.jowi.data.WorkisTarget
import ai.workis.jowi.data.WorksPage
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.data.statusMessage
import ai.workis.jowi.ui.components.ChangesWatch
import ai.workis.jowi.ui.components.RereadOnReturn
import ai.workis.jowi.ui.components.WorkisMark
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.screens.expert.NoteBand
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Alımlar / Satışlar (ledger 314): one page per side, three segments, one card per job. The state lives here so
 * the way back from a job's page lands on the segment it left.
 */
class WorksViewModel : ViewModel() {
    var side = ""
    var page by mutableStateOf<WorksPage?>(null)
    var items by mutableStateOf<List<Work>>(emptyList())
    /** "" until the first answer: the server chooses (the segment holding the reader's move). */
    var segment by mutableStateOf("")
    var loadError by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
    /** Ledger 315: a list action's refusal / an upload's sentence — the beige row on top. */
    var note by mutableStateOf<String?>(null)
    /** A list action, a copy, an upload or the sample is on its way. */
    var acting by mutableStateOf(false)
        private set

    /**
     * archive · retry · withdraw on a `list` card — the server decides (`canArchive` / `canRetry` / `canWithdraw`); a
     * refusal's sentence is shown as sent. Nothing is deleted.
     */
    fun act(row: PurchaseListRow, action: String) {
        val id = row.id ?: return
        if (acting) return
        acting = true; note = null
        viewModelScope.launch {
            val lang = Graph.language.value
            val (r, err) = partnerCall(lang) {
                when (action) {
                    "archive" -> Graph.api.listArchive(id)
                    "withdraw" -> Graph.api.listWithdraw(id)
                    else -> Graph.api.listRetry(id)
                }
            }
            acting = false
            if (r == null || !r.success) note = r?.error ?: r?.message ?: err ?: statusMessage(-1, lang)
            load()
        }
    }

    /** `POST lists/{id}/copy/`: the new draft's page opens; a refusal is the page's note. */
    fun copy(row: PurchaseListRow, onOpen: (String) -> Unit) {
        val id = row.id ?: return
        if (acting) return
        acting = true; note = null
        viewModelScope.launch {
            val lang = Graph.language.value
            val (r, err) = partnerCall(lang) { Graph.api.listCopy(id) }
            acting = false
            val newId = r?.list?.id?.takeIf { r.success && it.isNotEmpty() }
            if (newId == null) note = r?.error ?: r?.message ?: err ?: statusMessage(-1, lang)
            load()
            if (newId != null) onOpen(newId)
        }
    }

    /** The buyer's own starts; after either the page shows Teklifte. */
    fun upload(bytes: ByteArray, name: String) = start {
        Graph.api.listUpload(MultipartBody.Part.createFormData("file", name, bytes.toRequestBody("application/pdf".toMediaType())))
    }

    fun sample() = start { Graph.api.listSample() }

    private fun start(call: suspend () -> ai.workis.jowi.data.ListCreated) {
        if (acting) return
        acting = true; note = null
        viewModelScope.launch {
            val (r, err) = partnerCall(Graph.language.value) { call() }
            acting = false
            (r?.message ?: r?.error ?: err)?.let { note = it }
            if (segment != "quoting") pick("quoting") else load()
        }
    }

    fun pick(key: String) {
        if (key == segment && items.isNotEmpty()) return
        segment = key; items = emptyList()
        load()
    }

    /** What is on the screen is read again in one request (up to the server's limit). */
    fun load() {
        val asked = segment
        busy = true
        viewModelScope.launch {
            val lang = Graph.language.value
            val (r, err) = partnerCall(lang) { Graph.api.works(side, asked.takeIf { it.isNotEmpty() }, 0, items.size.coerceIn(20, 50)) }
            if (asked != segment) return@launch
            busy = false
            if (r != null) {
                val p = WorksPage.from(r)
                page = p; items = p.items; loadError = null
                if (segment.isEmpty()) segment = p.segment
            } else if (page == null) loadError = err ?: statusMessage(-1, lang)
        }
    }

    fun more() {
        val off = page?.nextOffset ?: return
        if (busy) return
        val asked = segment
        busy = true
        viewModelScope.launch {
            val (r, _) = partnerCall(Graph.language.value) { Graph.api.works(side, asked.takeIf { it.isNotEmpty() }, off, null) }
            if (asked != segment) return@launch
            busy = false
            val p = r?.let(WorksPage::from) ?: return@launch
            page = p
            val have = items.map { it.key }.toHashSet()
            items = items + p.items.filter { it.key !in have }
        }
    }
}

@Composable
fun WorksScreen(
    side: String, phoneForm: PhoneOrderForm?, onBack: () -> Unit,
    onSearch: () -> Unit, onArchived: () -> Unit,
    onOpen: (WorkisTarget) -> Unit,
) {
    val vm: WorksViewModel = viewModel(key = "works-$side")
    val colors = WorkisTheme.colors
    var phoneOrder by remember { mutableStateOf(false) }
    LaunchedEffect(side) { vm.side = side; vm.load() }
    RereadOnReturn { vm.load() }
    // the `lists` (buy) / `quotes` (sell) stamp moves the page too (ledger 315)
    ChangesWatch("orders", if (side == "sell") "quotes" else "lists") { vm.load() }
    // the list card whose "Talebi geri çek" was swiped — waits for the second press
    var armedWithdraw by remember { mutableStateOf<String?>(null) }

    ConsoleSub(stringResource(if (side == "sell") R.string.works_sell_title else R.string.works_buy_title), onBack, trailing = {
        // every order, searched and filtered: the order book
        IconButton(onClick = onSearch) { Icon(WorkisIcons.Search, contentDescription = stringResource(R.string.ob_search_prompt), tint = colors.ink, modifier = Modifier.size(20.dp)) }
        if (side != "sell") WorksNewMenu(vm)
    }, onRefresh = { vm.load() }) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            NoteBand(vm.note)
            val page = vm.page
            when {
                page == null && vm.loadError != null -> Text(vm.loadError.orEmpty(), fontSize = 14.sp, lineHeight = 20.sp, color = colors.muted)
                page == null -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) { WorkisMark(breathing = true) }
                else -> {
                    // the label and the count are the server's
                    if (page.segments.isNotEmpty()) SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        page.segments.forEachIndexed { i, s ->
                            SegmentedButton(
                                selected = vm.segment == s.key, onClick = { vm.pick(s.key) },
                                shape = SegmentedButtonDefaults.itemShape(index = i, count = page.segments.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = colors.ink.copy(alpha = 0.08f), activeContentColor = colors.ink,
                                    inactiveContainerColor = colors.surface, inactiveContentColor = colors.muted,
                                    activeBorderColor = colors.border, inactiveBorderColor = colors.border,
                                ),
                                icon = {},
                            ) { Text(s.word, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
                        }
                    }
                    if (vm.items.isEmpty() && !vm.busy) Text(stringResource(R.string.works_empty), fontSize = 14.sp, lineHeight = 20.sp, color = colors.muted)
                    vm.items.forEach { w ->
                        val row = w.list
                        if (row == null) WorkCard(w, onOpen) { vm.load() }
                        else {
                            // the `lists/` row's swipe, as on Listeler: archive is not delete (neutral, no bin)
                            val card: @Composable () -> Unit = { WorkCard(w, onOpen) { vm.load() } }
                            when {
                                row.canArchive == true -> SwipeRow(stringResource(R.string.list_archive), WorkisIcons.Archive, colors.muted, !vm.acting, { vm.act(row, "archive") }, card)
                                row.canRetry == true -> SwipeRow(stringResource(R.string.list_retry), WorkisIcons.Retry, colors.blue, !vm.acting, { vm.act(row, "retry") }, card)
                                // the swipe is the FIRST press: the confirming button then stands under the card
                                row.canWithdraw == true -> SwipeRow(stringResource(R.string.list_withdraw), WorkisIcons.Undo, colors.muted, !vm.acting, { armedWithdraw = row.id }, card)
                                else -> card()
                            }
                            if (row.canWithdraw == true && armedWithdraw != null && armedWithdraw == row.id) WithdrawButton(
                                busy = vm.acting, startArmed = true,
                                onConfirm = { armedWithdraw = null; vm.act(row, "withdraw") },
                                onReset = { if (armedWithdraw == row.id) armedWithdraw = null },
                            )
                            // a withdrawn request starts again as a NEW draft (nothing is deleted)
                            if (row.canCopy == true) CopyAsDraftButton(vm.acting) { vm.copy(row) { id -> onOpen(WorkisTarget(kind = "list", id = id)) } }
                        }
                    }
                    if (page.nextOffset != null) MoreRow(stringResource(R.string.works_more), null, !vm.busy) { vm.more() }
                    // unsent drafts taken off this page come back from here
                    if (side != "sell" && vm.segment == "quoting") SurfaceCard {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 32.dp).clickable(role = Role.Button, onClick = onArchived),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(WorkisIcons.Archive, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.lists_archived_title), fontSize = 14.sp, color = colors.muted, modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp))
                        }
                    }
                    // the seller's own start: a customer ordered on the phone (only when the server says `can`)
                    if (side == "sell" && phoneForm?.can == true) MoreRow(stringResource(R.string.works_phone_order), true, true) { phoneOrder = true }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
    if (phoneOrder) phoneForm?.let { f -> PhoneOrderSheet(f, onOpened = { if (vm.segment == "ordered") vm.load() else vm.pick("ordered") }) { phoneOrder = false } }
}

/** A card as the envelope says: title, one line under it, the strip and THE one sentence. Nothing derived. */
@Composable
private fun WorkCard(w: Work, onOpen: (WorkisTarget) -> Unit, onChange: () -> Unit) {
    val colors = WorkisTheme.colors
    SurfaceCard {
        Column(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(w.door) },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // a PO is data (mono); a list's name and a request's heading are words
                if (w.kind == "order") Text(w.title, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.ink, modifier = Modifier.weight(1f, fill = false))
                else Text(w.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = colors.ink, modifier = Modifier.weight(1f, fill = false))
                if (w.label.isNotEmpty()) Text(w.label, fontSize = 12.sp, color = colors.muted, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(18.dp))
            }
            // the order's origin, when the server names one ("Telefonla alınan sipariş")
            if (w.kind == "order" && w.originText.isNotEmpty()) Text(w.originText, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
            if (w.subtitle.isNotEmpty()) Text(w.subtitle, fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted)
        }
        // a phone order: the buyer's right / the seller's record and message (ledger 310)
        w.order?.let { PhoneCardBlock(it, onChange = onChange) }
        if (w.steps.isNotEmpty()) OrderWalk(w.steps)
        w.next?.let { OrderNextLine(it, whoWord = w.whoLabel) { onOpen(w.nextDoor) } }
    }
}

@Composable
private fun MoreRow(label: String, plus: Boolean?, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    SurfaceCard {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 32.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (plus == true) Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (enabled) colors.accentText else colors.faint)
        }
    }
}

/** Alımlar's "+" (ledger 315): upload a spec PDF, or try the example project. */
@Composable
private fun WorksNewMenu(vm: WorksViewModel) {
    val colors = WorkisTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    var open by remember { mutableStateOf(false) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull() ?: return@rememberLauncherForActivityResult
        vm.upload(bytes, "spec.pdf")
    }
    Box {
        IconButton(onClick = { open = true }, enabled = !vm.acting) {
            if (vm.acting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
            else Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.upload_spec), tint = colors.ink)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.upload_spec), color = colors.ink, fontSize = 14.sp) }, onClick = { open = false; picker.launch(arrayOf("application/pdf")) })
            DropdownMenuItem(text = { Text(stringResource(R.string.try_sample), color = colors.ink, fontSize = 14.sp) }, onClick = { open = false; vm.sample() })
        }
    }
}
