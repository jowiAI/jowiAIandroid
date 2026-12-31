package ai.workis.jowi.ui.screens.partner

import androidx.compose.foundation.background
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.ModalBottomSheet
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.BuyAgainOffer
import ai.workis.jowi.data.BuyAgainRow
import ai.workis.jowi.data.OrderBookAsk
import ai.workis.jowi.data.OrderBookFirmChoice
import ai.workis.jowi.data.OrderBookRow
import ai.workis.jowi.data.WorkisClock
import ai.workis.jowi.data.WorkisMoney
import ai.workis.jowi.data.buyAgainBody
import ai.workis.jowi.data.buyAgainOrderBody
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import ai.workis.jowi.ui.theme.readingStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.OnKiremitFill
import androidx.compose.foundation.border

/*
 * Every order of the firm as rows (ledger 172; iOS WorkisOrderBookViews / WorkisOrderBookService,
 * Django note 2026-12-16_siparis_arama): the Tamamlananlar list and the search on Siparişler, the
 * filters, "Tekrar al", and the rows Jowi found. Nothing is ordered here: the products go onto a list.
 */

// MARK: - The list, page after page

/**
 * One `orders/search/` reading — `tab` "done" for Tamamlananlar, null for a search (a search or a
 * filter sends NO tab). A new question empties the list; the same one again reads as many rows as
 * were open, so coming back from an order keeps the place. An answer to an older question is dropped.
 */
class OrderBookPager(private val tab: String?, private val scope: CoroutineScope) {
    var rows by mutableStateOf<List<OrderBookRow>>(emptyList())
        private set
    var mode by mutableStateOf("orders")
        private set
    var total by mutableStateOf(0)
        private set
    var next by mutableStateOf<Int?>(null)
        private set
    var loaded by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var firms by mutableStateOf<List<OrderBookFirmChoice>>(emptyList())
        private set
    var roles by mutableStateOf<List<String>>(emptyList())
        private set

    private var ask = OrderBookAsk()
    private var run = 0

    fun load(a: OrderBookAsk) {
        val same = a == ask && loaded
        if (!same) { rows = emptyList(); loaded = false; next = null; total = 0 }
        ask = a
        run += 1
        read(a, 0, emptyList(), if (same) rows.size else 0, run)
    }

    fun more() {
        val n = next ?: return
        if (loading) return
        read(ask, n, rows, 0, run)
    }

    private fun read(a: OrderBookAsk, offset: Int, have: List<OrderBookRow>, wanted: Int, r: Int) {
        loading = true; error = null
        scope.launch {
            val (page, err) = partnerCall(Graph.language.value) {
                Graph.api.ordersSearch(
                    q = a.q.trim().ifEmpty { null }, firm = a.firm.ifEmpty { null },
                    from = a.from.ifEmpty { null }, to = a.to.ifEmpty { null }, role = a.role.ifEmpty { null },
                    tab = tab, offset = offset.takeIf { it > 0 },
                )
            }
            if (r != run) return@launch
            if (page == null) { loading = false; loaded = true; error = err; return@launch }
            // an order that came in between two pages moves the rows by one: never twice
            val seen = have.map { it.key }.toMutableSet()
            val all = have + page.rows.orEmpty().filter { seen.add(it.key) }
            val n = page.nextOffset
            if (n != null && n > offset && all.size < wanted) { read(a, n, all, wanted, r); return@launch }
            rows = all
            mode = page.mode ?: "orders"
            total = page.total ?: all.size
            next = n
            firms = page.firms.orEmpty()
            roles = page.roles.orEmpty()
            loading = false; loaded = true
        }
    }
}

/**
 * Jowi's card opens a page of the Pazar tab (MainScreen switches tabs, MarketRoot opens it and
 * clears the value) — the same road as a tapped push.
 */
sealed interface OrderBookOpen {
    data class Search(val ask: OrderBookAsk) : OrderBookOpen
    data class Stage(val orderId: String) : OrderBookOpen
    /** Ledger 183: Firma's selling card (`owed`) opens Ürünler on the Pazar tab. */
    data object Catalog : OrderBookOpen
}

object OrderBookDoor {
    val open = MutableStateFlow<OrderBookOpen?>(null)
}

// MARK: - One row

/**
 * One row: an order LINE when the server searched for a product (`item`), else the order. A
 * carrier's row carries no money and no product name — nothing is drawn for them. State and
 * satisfaction are an icon AND a word. The role word only when the reader is not the buyer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderBookRowView(row: OrderBookRow, modifier: Modifier = Modifier) {
    val colors = WorkisTheme.colors
    val o = row.order ?: return
    val roleWord = when (o.role) {
        "seller" -> stringResource(R.string.ob_selling)
        "carrier" -> stringResource(R.string.ob_carrying)
        "buyer" -> stringResource(R.string.ob_buying)
        else -> ""
    }.takeIf { o.role != "buyer" }
    @Composable
    fun sub(parts: List<String?>) {
        val s = parts.filterNotNull().filter { it.isNotEmpty() }.joinToString(" · ")
        if (s.isNotEmpty()) Text(s, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        val it = row.item
        if (it != null) {
            Text(it.name.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            sub(listOf(o.firm?.short, o.po, it.sku, roleWord))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val amount = listOf(WorkisMoney.field(it.qty), it.unit.orEmpty()).filter { s -> s.isNotEmpty() }.joinToString(" ")
                if (amount.isNotEmpty()) Text(amount, fontSize = 13.sp, color = colors.ink)
                it.unitPrice?.let { p ->
                    Text(WorkisMoney.text(p, o.currency), fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = colors.ink)
                }
            }
            if (it.unitPrice != null) sub(listOf(stringResource(R.string.ob_unit_price)))
        } else {
            Text(o.firm?.short.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            sub(listOf(o.po, roleWord, o.shipment))
            val items = row.items.orEmpty()
            items.take(2).forEach { l ->
                Text(
                    listOfNotNull(l.name, l.qty?.let { q -> "× " + WorkisMoney.field(q) }).joinToString(" "),
                    fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink, maxLines = 2,
                )
            }
            if (items.size > 2) sub(listOf("+${items.size - 2} " + stringResource(R.string.ob_more_lines)))
            o.total?.let { t ->
                Text(WorkisMoney.text(t, o.currency), fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            o.at?.let(WorkisClock::day)?.takeIf { d -> d.isNotEmpty() }?.let { d ->
                Text(d, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = colors.faint, modifier = Modifier.align(Alignment.CenterVertically))
            }
            when {
                o.cancelled == true -> BookMark(WorkisIcons.Cross, stringResource(R.string.ob_cancelled), colors.muted)
                o.done == true -> BookMark(WorkisIcons.CheckCircle, stringResource(R.string.ob_completed), colors.success)
                else -> BookMark(WorkisIcons.Dot, stringResource(R.string.ob_active), colors.ink)
            }
            when (it?.satisfaction) {
                "good" -> BookMark(WorkisIcons.ThumbsUp, stringResource(R.string.ob_good), colors.muted)
                "ok" -> BookMark(WorkisIcons.MinusCircle, stringResource(R.string.ob_ok), colors.muted)
                "bad" -> BookMark(WorkisIcons.ThumbsDown, stringResource(R.string.ob_bad), colors.muted)
            }
        }
        row.times?.takeIf { n -> n > 1 }?.let { n -> sub(listOf("$n " + stringResource(R.string.ob_times))) }
    }
}

@Composable
private fun BookMark(icon: ImageVector, word: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(word, fontSize = 12.sp, color = tint)
    }
}

/** "Tekrar al" — a door of its own under a row (never the row's tap). */
@Composable
fun BuyAgainDoor(onClick: () -> Unit) =
    OrderDoorRow(WorkisIcons.Retry, stringResource(R.string.buy_again), onClick = onClick)

/**
 * The rows of one pager in a card: a row opens its order, "Tekrar al" under the buyer's own rows
 * (`canTrade`), "Daha fazla göster (n kaldı)" while `nextOffset` stands.
 */
@Composable
fun OrderBookList(
    book: OrderBookPager,
    empty: String,
    canTrade: Boolean,
    onOpen: (String) -> Unit,
    onBuyAgain: (BuyAgainTarget) -> Unit,
) {
    val colors = WorkisTheme.colors
    if (book.rows.isNotEmpty()) {
        SurfaceCard {
            book.rows.forEachIndexed { i, r ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                OrderBookRowView(r, Modifier.clickable { onOpen(r.orderId) }.padding(vertical = 4.dp))
                if (r.order?.role == "buyer" && canTrade) {
                    BuyAgainDoor { onBuyAgain(BuyAgainTarget(r.orderId, r.item?.id?.takeIf { it.isNotEmpty() })) }
                    Spacer(Modifier.height(4.dp))
                }
            }
            if (book.next != null) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                Box(
                    Modifier.fillMaxWidth().clickable(enabled = !book.loading) { book.more() }.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (book.loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
                    else Text(
                        stringResource(R.string.ob_more) + " (" + WorkisMoney.count(maxOf(0, book.total - book.rows.size)) + " " + stringResource(R.string.ob_left) + ")",
                        fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText,
                    )
                }
            }
        }
    } else if (book.error == null) {
        if (book.loaded) Text(empty, fontSize = 14.sp, color = colors.muted, modifier = Modifier.padding(4.dp))
        else Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
        }
    }
    book.error?.let { Text(it, fontSize = 13.sp, color = colors.danger, modifier = Modifier.padding(horizontal = 4.dp)) }
}

// MARK: - Filters

/**
 * Firm, days, and (a firm that both buys and sells) which side. The firms and the sides are the
 * server's lists; a side is only offered when there is more than one. Days are the calendar day
 * picked, sent as "yyyy-MM-dd".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderFilterSheet(book: OrderBookPager, start: OrderBookAsk, onApply: (OrderBookAsk) -> Unit, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    var ask by remember { mutableStateOf(start) }
    var firmMenu by remember { mutableStateOf(false) }
    var roleMenu by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<String?>(null) } // "from" | "to"
    ModalBottomSheet(onDismissRequest = onClose, containerColor = colors.surface, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClose) { Text(stringResource(R.string.cancel), color = colors.muted) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onApply(ask); onClose() }) {
                    Text(stringResource(R.string.ob_apply), color = colors.accentText, fontWeight = FontWeight.SemiBold)
                }
            }
            // the title stands under the bar, large (ledger 219): two buttons leave it no room beside them
            Text(stringResource(R.string.ob_filters), fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = colors.ink)
            SurfaceCard {
                // firm
                val allFirms = stringResource(R.string.ob_all_firms)
                fun firmWord(f: OrderBookFirmChoice) = (f.name?.takeIf { it.isNotEmpty() } ?: f.key.orEmpty()) + (f.n?.let { " ($it)" } ?: "")
                val firmNow = if (ask.firm.isEmpty()) allFirms
                // Jowi may hand over a firm before the list is read
                else book.firms.firstOrNull { it.key == ask.firm }?.let { firmWord(it) } ?: "…"
                Box {
                    FilterRow(stringResource(R.string.ob_firm), firmNow) { firmMenu = true }
                    DropdownMenu(expanded = firmMenu, onDismissRequest = { firmMenu = false }, containerColor = colors.surface) {
                        MenuChoice(allFirms, ask.firm.isEmpty()) { ask = ask.copy(firm = ""); firmMenu = false }
                        book.firms.forEach { f ->
                            MenuChoice(firmWord(f), ask.firm == f.key) { ask = ask.copy(firm = f.key.orEmpty()); firmMenu = false }
                        }
                    }
                }
                // side — only when the firm has more than one
                if (book.roles.size > 1 || ask.role.isNotEmpty()) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                    val words = buildList {
                        add("" to stringResource(R.string.ob_all_roles))
                        add("buyer" to stringResource(R.string.ob_buying))
                        add("seller" to stringResource(R.string.ob_selling))
                        if ("carrier" in book.roles || ask.role == "carrier") add("carrier" to stringResource(R.string.ob_carrying))
                    }
                    Box {
                        FilterRow(stringResource(R.string.ob_role), words.firstOrNull { it.first == ask.role }?.second ?: ask.role) { roleMenu = true }
                        DropdownMenu(expanded = roleMenu, onDismissRequest = { roleMenu = false }, containerColor = colors.surface) {
                            words.forEach { (code, word) ->
                                MenuChoice(word, ask.role == code) { ask = ask.copy(role = code); roleMenu = false }
                            }
                        }
                    }
                }
            }
            SurfaceCard {
                DayRow(stringResource(R.string.ob_from), ask.from, onPick = { picking = "from" }, onClear = { ask = ask.copy(from = "") })
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                DayRow(stringResource(R.string.ob_to), ask.to, onPick = { picking = "to" }, onClear = { ask = ask.copy(to = "") })
            }
            if (ask.hasFilters) {
                TextButton(onClick = { ask = ask.copy(firm = "", role = "", from = "", to = "") }) {
                    Text(stringResource(R.string.ob_clear), color = colors.accentText, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
    picking?.let { which ->
        val today = remember { LocalDate.now() }
        val current = OrderBookAsk.date(if (which == "from") ask.from else ask.to) ?: today
        // the picker speaks UTC midnights; the day is a calendar day, so UTC both ways
        val state = rememberDatePickerState(
            initialSelectedDateMillis = current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(today)
                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        val d = OrderBookAsk.day(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                        ask = if (which == "from") ask.copy(from = d) else ask.copy(to = d)
                    }
                    picking = null
                }) { Text(stringResource(R.string.done), color = colors.accentText, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun FilterRow(label: String, value: String, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
    ) {
        Text(label, fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText, maxLines = 1, modifier = Modifier.widthIn(max = 220.dp))
    }
}

@Composable
private fun MenuChoice(word: String, on: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    DropdownMenuItem(
        text = { Text(word, fontSize = 14.sp, color = colors.ink) },
        trailingIcon = if (on) ({ Icon(Icons.Filled.Check, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(18.dp)) }) else null,
        onClick = onClick,
        modifier = Modifier.semantics { selected = on },
    )
}

@Composable
private fun DayRow(label: String, day: String, onPick: () -> Unit, onClear: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onPick).padding(vertical = 8.dp),
    ) {
        Icon(WorkisIcons.Calendar, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
        Text(
            if (day.isEmpty()) "—" else WorkisClock.day(day),
            fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 14.sp,
            color = if (day.isEmpty()) colors.faint else colors.accentText,
        )
        if (day.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.Close, contentDescription = stringResource(R.string.ob_clear), tint = colors.faint,
                modifier = Modifier.size(18.dp).clickable(role = Role.Button, onClick = onClear),
            )
        }
    }
}

// MARK: - "Tekrar al"

/** What "Tekrar al" opens: a whole order, or one of its lines. */
data class BuyAgainTarget(val orderId: String, val line: String? = null)

private sealed interface BuyAgainPick {
    data object None : BuyAgainPick
    data object New : BuyAgainPick
    data class Into(val id: String) : BuyAgainPick
}

/**
 * "Tekrar al": a tick and an amount per product, which list. The old price is information only; a
 * product that left the catalogue says so BEFORE it is ticked. `mode: "ask"` / `needsChoice` →
 * nothing is chosen and the add button waits. After success the server's sentence and "Listeyi
 * aç"; the same sheet never adds twice. A refusal prints the server's `error`.
 * Ledger 201: while the seller's quote to this buyer stands (`direct.can` — the server's word, no
 * seat gate here) the ticked rows can be ORDERED at once, after the signing question; adding to a
 * list stays beside it. `onOrdered` = the screen behind reads its orders again.
 * Ledger 236 (replacing 203's row): `direct.ask` → the server's `why` above one large "Satıcıya gönder",
 * asked once; its answer is a list, shown as an added one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyAgainSheet(target: BuyAgainTarget, onOpenList: (String) -> Unit, onOrdered: () -> Unit = {}, onClose: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    var offer by remember { mutableStateOf<BuyAgainOffer?>(null) }
    val ticked = remember { mutableStateMapOf<String, Boolean>() }
    val qty = remember { mutableStateMapOf<String, String>() }
    var pick by remember { mutableStateOf<BuyAgainPick>(BuyAgainPick.None) }
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var doneList by remember { mutableStateOf<String?>(null) }
    var doneWords by remember { mutableStateOf("") }
    // the order was placed at once: the server's sentence, shown as it came
    var orderedWords by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    val failWord = stringResource(R.string.buy_again_failed)
    val loadFail = stringResource(R.string.st_error)
    val jowiCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(target) {
        val (o, err) = partnerCall(Graph.language.value) { Graph.api.buyAgainOffer(target.orderId, target.line) }
        if (o == null) { error = err ?: loadFail; return@LaunchedEffect }
        o.rows.orEmpty().forEach { r ->
            val id = r.lineId ?: return@forEach
            ticked[id] = r.ticked == true
            qty[id] = WorkisMoney.field(r.qty)
        }
        name = o.newTitle.orEmpty()
        val d = o.destination
        pick = when {
            d?.needsChoice == true -> BuyAgainPick.None
            d?.default?.mode == "into" -> d.default.listId?.takeIf { it.isNotEmpty() }?.let { BuyAgainPick.Into(it) } ?: BuyAgainPick.None
            d?.default?.mode == "ask" -> BuyAgainPick.None
            else -> BuyAgainPick.New
        }
        offer = o
        // ledger 239: the sheet says what it draws — the question usually comes right after it closes
        ai.workis.jowi.data.ScreenContext.setPage("orders")
        ai.workis.jowi.data.ScreenContext.set(
            ai.workis.jowi.data.TradeScreenLabels.SCREEN, ai.workis.jowi.data.jsonBody("view" to "buy_again", "po" to o.po.orEmpty()),
            ai.workis.jowi.data.TradeScreenLabels.buyAgain(jowiCtx::getString, o.canOrderNow, o.canAskSeller, o.direct?.askBinds),
            title = jowiCtx.getString(R.string.buy_again),
        )
    }
    val anyTicked = ticked.values.any { it }
    val ready = offer != null && anyTicked && !busy && doneList == null && orderedWords == null && when (val p = pick) {
        BuyAgainPick.None -> false
        BuyAgainPick.New -> name.isNotBlank()
        is BuyAgainPick.Into -> p.id.isNotEmpty()
    }
    fun add() {
        val o = offer ?: return
        if (!ready) return
        busy = true; error = null
        val rows = o.rows.orEmpty().mapNotNull { r -> r.lineId?.takeIf { ticked[it] == true }?.let { it to WorkisMoney.wire(qty[it].orEmpty()) } }
        val into = (pick as? BuyAgainPick.Into)?.id
        scope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.buyAgain(target.orderId, buyAgainBody(rows, into, name.trim())) }
            busy = false
            val listId = r?.listId?.takeIf { r.success != false && it.isNotEmpty() }
            if (listId != null) { doneWords = r.message.orEmpty(); doneList = listId }
            else error = r?.error ?: err ?: failWord
        }
    }
    fun orderNow() {
        val o = offer ?: return
        if (!anyTicked || busy || orderedWords != null) return
        busy = true; error = null
        val rows = o.rows.orEmpty().mapNotNull { r -> r.lineId?.takeIf { ticked[it] == true }?.let { it to WorkisMoney.wire(qty[it].orEmpty()) } }
        scope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.buyAgainOrder(target.orderId, buyAgainOrderBody(rows)) }
            busy = false
            if (r != null && r.success != false) { orderedWords = r.message.orEmpty(); onOrdered() }
            else error = r?.error ?: err ?: failWord
        }
    }
    /** Asks that seller alone; the answer is a list, shown like an added one ("Listeyi aç"). */
    fun askSeller(fresh: Boolean = false) {
        val o = offer ?: return
        if (!anyTicked || busy || doneList != null || orderedWords != null) return
        busy = true; error = null
        val rows = o.rows.orEmpty().mapNotNull { r -> r.lineId?.takeIf { ticked[it] == true }?.let { it to WorkisMoney.wire(qty[it].orEmpty()) } }
        scope.launch {
            val (r, err) = partnerCall(Graph.language.value) { Graph.api.buyAgainAsk(target.orderId, buyAgainOrderBody(rows, fresh)) }
            busy = false
            val listId = r?.listId?.takeIf { r.success != false && it.isNotEmpty() }
            if (listId != null) { doneWords = r.message.orEmpty(); doneList = listId }
            else error = r?.error ?: err ?: failWord
        }
    }
    if (asking) {
        ConfirmDialog(
            stringResource(R.string.buy_again_order_now), stringResource(R.string.buy_again_order_confirm),
            destructive = false, onDismiss = { asking = false },
        ) { orderNow() }
    }
    // ledger 236: sending is signing — the same sentence once more, as the question
    val sendHint = stringResource(R.string.buy_again_send_hint, offer?.direct?.seller.orEmpty())
    val sendLine = offer?.direct?.sendLine(sendHint).orEmpty()
    if (sending) {
        ConfirmDialog(
            // ledger 238: beside "Sipariş ver" `why` is the permission's sentence, not the request's
            stringResource(R.string.buy_again_send_seller), if (offer?.canOrderNow == true) sendHint else sendLine,
            destructive = false, onDismiss = { sending = false },
        ) { askSeller() }
    }
    ModalBottomSheet(
        onDismissRequest = { if (!busy) onClose() },
        containerColor = colors.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !busy }),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 40.dp)) {
                // the sheet covers the bottom bar: its own door to Jowi (ledger 252) — uncoloured, gone once the
                // result stands. Nothing was sent yet, so closing loses only the quantities typed here.
                val jowiTab by ai.workis.jowi.data.JowiDoor.reachable.collectAsState()
                if (jowiTab && doneList == null && orderedWords == null && offer != null) {
                    val askJowi = stringResource(R.string.sheet_ask_jowi)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .border(1.dp, colors.border, androidx.compose.foundation.shape.CircleShape)
                            .clickable(enabled = !busy, role = Role.Button) { onClose(); ai.workis.jowi.data.JowiDoor.ask() }
                            .semantics { contentDescription = askJowi },
                    ) { Icon(WorkisIcons.Sparkle, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp)) }
                    Spacer(Modifier.width(10.dp))
                }
                Text(stringResource(R.string.buy_again), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = colors.ink, modifier = Modifier.weight(1f))
                when {
                    busy -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kiremit500)
                    doneList == null && orderedWords == null && offer != null -> TextButton(onClick = { add() }, enabled = ready) {
                        Text(stringResource(R.string.add_to_list), color = if (ready) colors.accentText else colors.faint, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            val o = offer
            val done = doneList
            val ordered = orderedWords
            when {
                ordered != null -> Row(verticalAlignment = Alignment.Top) {
                    Icon(WorkisIcons.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(18.dp).padding(top = 1.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(ordered, fontSize = 15.sp, lineHeight = 21.sp, color = colors.ink)
                }
                done != null -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(WorkisIcons.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(18.dp).padding(top = 1.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(doneWords, fontSize = 15.sp, lineHeight = 21.sp, color = colors.ink)
                    }
                    OrderDoorRow(WorkisIcons.Tray, stringResource(R.string.open_list)) { onClose(); onOpenList(done) }
                }
                o != null -> {
                    error?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger) }
                    listOfNotNull(o.po, o.at?.let(WorkisClock::day)).filter { it.isNotEmpty() }.joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
                        Text(it, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = colors.faint)
                    }
                    SurfaceCard {
                        o.rows.orEmpty().forEachIndexed { i, r ->
                            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                            BuyAgainProduct(
                                r, o.direct?.currency, o.canOrderNow, o.direct?.askBinds == true, ticked[r.lineId] == true, qty[r.lineId].orEmpty(),
                                onTick = { on -> r.lineId?.let { ticked[it] = on } },
                                onQty = { v -> r.lineId?.let { qty[it] = v } },
                            )
                        }
                    }
                    val can = anyTicked && !busy
                    val d = o.direct
                    if (o.canOrderNow && d != null) {
                        // ledger 238: the seller's standing price permission — the server's sentence (who, until when)
                        // above the sheet's one large action; asking the seller stays beside it, bordered
                        val stands = d.validUntil?.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.buy_again_stands, d.seller.orEmpty(), WorkisClock.day(it)) }.orEmpty()
                        d.sendLine(stands).takeIf { it.isNotEmpty() }?.let {
                            Text(it, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink, modifier = Modifier.padding(horizontal = 4.dp))
                        }
                        BigDoor(d.actionWord("standing", stringResource(R.string.buy_again_order_now)), primary = true, enabled = can) { asking = true }
                        if (o.canAskSeller) SmallDoor(stringResource(R.string.buy_again_ask_anyway), can) { sending = true }
                    } else if (o.canAskSeller && d != null) {
                        // the frequent-buying door (ledgers 236 / 237): the request goes with the seller's last price
                        // and terms and is the buyer's signature — what is signed and the server's sentence are read
                        // ABOVE one large button, the sheet's one fill
                        if (d.askBinds == false) {
                            // no last quote: one door, nothing signed, the quote comes back
                            Text(d.sendLine(stringResource(R.string.buy_again_ask_alone_hint, d.seller.orEmpty())), fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink, modifier = Modifier.padding(horizontal = 4.dp))
                            BigDoor(d.actionWord("ask_new", stringResource(R.string.buy_again_ask_seller)), primary = true, enabled = can) { askSeller(fresh = true) }
                        } else {
                            d.last?.let { last ->
                                Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LastQuoteLines(last)
                                    // the total for the quantities as they stand now — the app's sum, one per currency
                                    val picked = o.rows.orEmpty().filter { ticked[it.lineId] == true }
                                        .map { it to (WorkisMoney.wire(qty[it.lineId].orEmpty()).toDoubleOrNull() ?: 0.0) }
                                    ai.workis.jowi.data.buyAgainAskTotals(picked)?.let { totals ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(stringResource(R.string.buy_again_total), fontSize = 14.sp, color = colors.muted, modifier = Modifier.weight(1f))
                                            Spacer(Modifier.width(12.dp))
                                            Text(totals.joinToString(" + ") { (cur, sum) -> WorkisMoney.text(sum, cur) }, fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = colors.ink)
                                        }
                                    }
                                }
                            }
                            Text(sendLine, fontSize = 14.sp, lineHeight = 20.sp, color = colors.ink, modifier = Modifier.padding(horizontal = 4.dp))
                            BigDoor(d.actionWord("ask_last", stringResource(R.string.buy_again_send_seller)), primary = true, enabled = can) { sending = true }
                            if (d.askBinds == true) {
                                SmallDoor(stringResource(R.string.buy_again_new_price), can) { askSeller(fresh = true) }
                                Text(stringResource(R.string.buy_again_new_price_hint), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                    }
                    Text(stringResource(R.string.buy_again_which_list), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
                    SurfaceCard {
                        if (pick == BuyAgainPick.None) {
                            Text(stringResource(R.string.buy_again_choose), fontSize = 13.sp, color = colors.faint)
                        }
                        o.destination?.drafts.orEmpty().filter { !it.id.isNullOrEmpty() }.forEach { d ->
                            ListChoice(
                                "${d.title.orEmpty()} (${d.rows ?: 0} ${stringResource(R.string.dest_rows_word)})",
                                pick == BuyAgainPick.Into(d.id!!),
                            ) { pick = BuyAgainPick.Into(d.id) }
                        }
                        ListChoice(stringResource(R.string.dest_new_list), pick == BuyAgainPick.New) { pick = BuyAgainPick.New }
                        if (pick == BuyAgainPick.New) {
                            OutlinedTextField(
                                value = name, onValueChange = { name = it.take(110) }, singleLine = true,
                                placeholder = { Text(stringResource(R.string.buy_again_new_name), color = colors.faint) },
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, cursorColor = Kiremit500),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Text(stringResource(R.string.buy_again_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
                }
                error != null -> Text(error.orEmpty(), fontSize = 13.sp, lineHeight = 18.sp, color = colors.danger)
                else -> Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Kiremit500)
                }
            }
        }
    }
}

/** The sheet's large action: the kiremit fill when `primary`, bordered otherwise. */
@Composable
private fun BigDoor(label: String, primary: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    if (primary) Button(
        onClick = onClick, enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill, disabledContainerColor = colors.border, disabledContentColor = colors.faint),
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
    else OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = if (enabled) colors.ink else colors.faint)
    }
}

/** The second, colourless door under it. */
@Composable
private fun SmallDoor(label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(44.dp)) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (enabled) colors.ink else colors.faint)
    }
}

@Composable
private fun BuyAgainProduct(
    r: BuyAgainRow, directCurrency: String?, canOrder: Boolean, askBinds: Boolean, on: Boolean, amount: String,
    onTick: (Boolean) -> Unit, onQty: (String) -> Unit,
) {
    val colors = WorkisTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(role = Role.Checkbox) { onTick(!on) }) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(r.name.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                listOf(r.sku, r.seller).filterNotNull().filter { it.isNotEmpty() }.joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
                    Text(it, fontSize = 12.sp, color = colors.muted)
                }
            }
            Checkbox(checked = on, onCheckedChange = onTick, colors = CheckboxDefaults.colors(checkedColor = Kiremit500, uncheckedColor = colors.faint))
        }
        // the standing quote's price now; the most taken at once only while that door is open (ledger 201)
        r.nowUnitPrice?.let { now ->
            val most = r.maxAtOnce(canOrder)?.let {
                " (" + stringResource(R.string.buy_again_max_at_once, WorkisMoney.field(it), r.unit.orEmpty()).trim() + ")"
            }.orEmpty()
            Text(
                stringResource(R.string.buy_again_now_price, WorkisMoney.text(now, r.nowCurrency(directCurrency))) + most,
                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.ink,
            )
        }
        // ledger 237: what the request stands on — the last QUOTE's price, not the old order's
        if (askBinds) {
            Text(
                r.askUnitPrice?.let { stringResource(R.string.buy_again_ask_price, WorkisMoney.text(it, r.askMoneyCurrency)) }
                    ?: stringResource(R.string.buy_again_price_from_seller),
                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.ink,
            )
        }
        // the price that day — information only, never the new price
        r.lastUnitPrice?.let { p ->
            Text(WorkisMoney.text(p, r.currency) + " · " + stringResource(R.string.buy_again_paid), fontSize = 12.sp, color = colors.muted)
        }
        // said before it is ticked: added by its name, similar products offered on the list
        if (r.onSale != true) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(WorkisIcons.QuestionCircle, contentDescription = null, tint = colors.beige, modifier = Modifier.size(14.dp).padding(top = 1.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.buy_again_not_on_sale), fontSize = 12.sp, lineHeight = 16.sp, color = colors.beige)
            }
        }
        if (on) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.qty_field), fontSize = 14.sp, color = colors.ink, modifier = Modifier.weight(1f))
                OutlinedTextField(
                    value = amount, onValueChange = onQty, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = WorkisMono, fontSize = 15.sp, color = colors.ink).readingStep(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border, cursorColor = Kiremit500),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.width(110.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(r.unit.orEmpty(), fontSize = 14.sp, color = colors.muted)
                // ledger 236: one tap for "one more box" — ±1, never under 1
                Spacer(Modifier.width(8.dp))
                StepKey("−", r.name.orEmpty() + ", " + stringResource(R.string.qty_field) + " −1") { onQty(ai.workis.jowi.data.buyAgainStepped(amount, -1)) }
                Spacer(Modifier.width(6.dp))
                StepKey("+", r.name.orEmpty() + ", " + stringResource(R.string.qty_field) + " +1") { onQty(ai.workis.jowi.data.buyAgainStepped(amount, 1)) }
            }
        }
    }
}

@Composable
private fun StepKey(sign: String, label: String, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(40.dp).border(1.dp, colors.border, RoundedCornerShape(10.dp))
            // ledger 240: read with its product — "<product>, Miktar +1", never the bare sign
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) { Text(sign, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = colors.ink) }
}

@Composable
private fun ListChoice(word: String, on: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().semantics { selected = on }.clickable(role = Role.RadioButton, onClick = onClick).padding(vertical = 8.dp),
    ) {
        Text(word, fontSize = 15.sp, color = colors.ink, modifier = Modifier.weight(1f))
        if (on) Icon(Icons.Filled.Check, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(20.dp))
    }
}
