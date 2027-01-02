package ai.workis.jowi.ui.screens.partner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import ai.workis.jowi.data.PushService
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.PartnerBadges
import ai.workis.jowi.data.PartnerCompany
import ai.workis.jowi.data.PartnerSeatState
import ai.workis.jowi.data.ScreenContext
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.ChangesWatch
import ai.workis.jowi.ui.components.WorkisMark
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch

/** The partner Panel ("bugünün masası", 2026-10-05) and the doors it opens by seat. */
sealed interface MarketDest {
    data object Home : MarketDest
    data object Lists : MarketDest
    /** `back`: Listeler, Siparişler when its quote-stage strip opened the list, the Panel from a "Sizde" row. */
    data class ListDetail(val id: String, val back: MarketDest = Lists, val step: String = "") : MarketDest
    data object Quotes : MarketDest
    data class Compose(val invitationId: String) : MarketDest
    data object Catalog : MarketDest
    data class Family(val id: String, val group: FamilyGroupSeed = FamilyGroupSeed()) : MarketDest
    data object Orders : MarketDest
    /** One order's stage (`orders/{id}/stage/`) — opened from the card's title row. */
    data class Stage(val orderId: String, val back: MarketDest, val step: String = "", val line: String = "") : MarketDest
    data object Approvals : MarketDest
    data class Thread(val door: ThreadDoor, val back: MarketDest) : MarketDest
    /** `seat` comes from the door that opened the paper — the reader's own acceptance card. */
    data class Contract(val orderId: String, val back: MarketDest, val seat: String? = null) : MarketDest
    /** `firm` = a `cariFirm` key (ledger 112): that one firm's accounts, back to the door that opened it. */
    data class Ledger(val firm: String? = null, val back: MarketDest = Home) : MarketDest
    data object Calendar : MarketDest
    /** "Tedarikçilerim" (ledger 308): the buyer's own firms. */
    data object Suppliers : MarketDest
    /** Alımlar (`buy`) / Satışlar (`sell`) — ledger 314. */
    data class Works(val side: String) : MarketDest
    /** "Arşivlenen taslaklar" off Alımlar (ledger 315). */
    data object ArchivedLists : MarketDest
    /** The carrier seat's board. */
    data object Cargo : MarketDest
    /** Rotalar — the carrier's runs per vehicle and day, off the Kargo toolbar (2026-10-03). */
    data object CargoRuns : MarketDest
    data object CargoFleet : MarketDest
    /** Ledger 187: the carrier's inner correspondence about one shipment, off a Kargo row. */
    data class Crew(val shipmentId: String, val number: String?) : MarketDest
}

/**
 * The menu circles (`GET badges/`, the web poll's one reading) — read each
 * time Pazar opens, never on a timer.
 */
class BadgesViewModel : ViewModel() {
    var badges by mutableStateOf<PartnerBadges?>(null)
        private set

    /** Ledger 256: kept apart from the circles — `badges/seen/` answers without it and must not wipe it. */
    var lastMove by mutableStateOf<PartnerBadges.LastMove?>(null)
        private set

    fun load() {
        viewModelScope.launch {
            val (r, _) = partnerCall(Graph.language.value) { Graph.api.badges() }
            if (r != null) { badges = r; lastMove = r.lastMove }
            // the Panel is a page too: being on it reads its own notices
            seen("panel")
        }
    }

    /** Ledger 223: `POST badges/seen/ {page}` only while `pages[page] > 0`; the circles are redrawn from the answer. */
    fun seen(page: String?) {
        val p = badges?.unreadPage(page) ?: return
        viewModelScope.launch {
            val (r, _) = partnerCall(Graph.language.value) { Graph.api.badgesSeen(ai.workis.jowi.data.jsonBody("page" to p)) }
            if (r != null) badges = r
        }
    }

    fun page(tag: String): Int? = badges?.pages?.get(tag)
}

/** `onAskJowi`: Jowi's line on the desk opens the Jowi tab (MainScreen switches tabs). */
@Composable
fun MarketRoot(onAskJowi: () -> Unit = {}) {
    var dest by remember { mutableStateOf<MarketDest>(MarketDest.Home) }
    val listsVm: ListsViewModel = viewModel()
    val quotesVm: QuotesViewModel = viewModel()
    val catalogVm: CatalogViewModel = viewModel()
    val ordersVm: OrdersViewModel = viewModel()
    val approvalsVm: ApprovalsViewModel = viewModel()
    val badgesVm: BadgesViewModel = viewModel()
    val ledgerVm: LedgerViewModel = viewModel()
    val calendarVm: CalendarViewModel = viewModel()
    val cargoVm: CargoViewModel = viewModel()
    val deskVm: PanelDeskViewModel = viewModel()
    // ledger 299: the invitation a `request` target named — Teklif istekleri opens on its pile and card, once
    var quotesFocus by remember { mutableStateOf<String?>(null) }
    // Teklif istekleri opened from a Satışlar card goes back there, once (ledger 314)
    var quotesBack by remember { mutableStateOf<MarketDest>(MarketDest.Home) }
    // the order book opened by a works page's magnifier goes back there (ledger 315)
    var ordersBack by remember { mutableStateOf<MarketDest>(MarketDest.Home) }
    // a tapped push (ledger 45): the first scope's screen, which re-reads on appear
    val openScope by PushService.openScope.collectAsState()
    LaunchedEffect(openScope) {
        val s = openScope ?: return@LaunchedEffect
        when (s) {
            "orders" -> MarketDest.Orders
            "quotes" -> MarketDest.Quotes
            "cargo" -> MarketDest.Cargo
            "lists" -> MarketDest.Lists
            else -> null
        }?.let { dest = it }
        PushService.openScope.value = null
    }
    // Jowi's order card (ledger 172): "Siparişlerde göster" opens Siparişler with the query filled
    // in, a row opens its order — MainScreen has already switched to this tab
    val bookOpen by OrderBookDoor.open.collectAsState()
    LaunchedEffect(bookOpen) {
        when (val o = bookOpen ?: return@LaunchedEffect) {
            is OrderBookOpen.Search -> { ordersVm.openSearch(o.ask); dest = MarketDest.Orders }
            is OrderBookOpen.Stage -> dest = MarketDest.Stage(o.orderId, MarketDest.Home)
            OrderBookOpen.Catalog -> dest = MarketDest.Catalog
        }
        OrderBookDoor.open.value = null
    }
    BackHandler(enabled = dest != MarketDest.Home) {
        dest = when (val d = dest) {
            is MarketDest.ListDetail -> d.back
            is MarketDest.Compose -> MarketDest.Quotes
            is MarketDest.Family -> MarketDest.Catalog
            is MarketDest.Thread -> d.back
            is MarketDest.Contract -> d.back
            is MarketDest.Stage -> d.back
            is MarketDest.Ledger -> d.back
            MarketDest.CargoRuns -> MarketDest.Cargo
            MarketDest.CargoFleet -> MarketDest.Cargo
            is MarketDest.Crew -> MarketDest.Cargo
            MarketDest.Quotes -> quotesBack.also { quotesBack = MarketDest.Home }
            MarketDest.Orders -> ordersBack.also { ordersBack = MarketDest.Home }
            MarketDest.ArchivedLists -> MarketDest.Works("buy")
            else -> MarketDest.Home
        }
    }
    // ledger 223: entering a door's page reads its notices (the server's page names)
    LaunchedEffect(dest) {
        badgesVm.seen(
            when (val d = dest) {
                MarketDest.Quotes -> "quotes"
                MarketDest.Lists -> "lists"
                // ledger 315: Alımlar reads the lists page's notices, Satışlar the quotes page's
                is MarketDest.Works -> if (d.side == "sell") "quotes" else "lists"
                MarketDest.Cargo -> "kargo"
                MarketDest.Catalog -> "products"
                else -> null
            },
        )
    }
    when (val d = dest) {
        MarketDest.Home -> MarketHome(listsVm, quotesVm, catalogVm, ordersVm, approvalsVm, badgesVm, cargoVm, deskVm, onAskJowi) {
            // Siparişler from the Panel starts without an earlier visit's search (ledger 172)
            if (it == MarketDest.Orders) ordersVm.fresh()
            dest = it
        }
        is MarketDest.Ledger -> LedgerScreen(ledgerVm, d.firm, onBack = { dest = d.back })
        MarketDest.Calendar -> CalendarScreen(calendarVm, onBack = { dest = MarketDest.Home })
        MarketDest.Suppliers -> SuppliersScreen(onBack = { dest = MarketDest.Home })
        MarketDest.ArchivedLists -> ConsoleSub(stringResource(R.string.lists_archived_title), { dest = MarketDest.Works("buy") }) {
            ListsScreen(listsVm, archivedOnly = true) { dest = MarketDest.ListDetail(it, back = MarketDest.ArchivedLists) }
        }
        is MarketDest.Works -> WorksScreen(
            d.side, quotesVm.phoneForm, onBack = { dest = MarketDest.Home },
            // the order book: every order, searched and filtered (the old Siparişler page)
            onSearch = { ordersVm.fresh(); ordersBack = d; dest = MarketDest.Orders },
            onArchived = { dest = MarketDest.ArchivedLists },
        ) { t ->
            // the job's own page, at the step the server names
            when (t.kind) {
                "order" -> dest = MarketDest.Stage(t.id, d, t.step, t.lineId)
                "list" -> dest = MarketDest.ListDetail(t.id, back = d, step = t.step)
                "request" -> { quotesFocus = t.id; quotesBack = d; dest = MarketDest.Quotes }
            }
        }
        MarketDest.Cargo -> CarrierScreen(
            cargoVm, onBack = { dest = MarketDest.Home }, onRuns = { dest = MarketDest.CargoRuns }, onFleet = { dest = MarketDest.CargoFleet },
            onCrew = { sh -> sh.id?.let { dest = MarketDest.Crew(it, sh.number) } },
            // ledger 270: the order's yazışma from a shipment's card — back lands on Kargo as it was left
            onThread = { orderId -> dest = MarketDest.Thread(ThreadDoor.Order(orderId), MarketDest.Cargo) },
        )
        is MarketDest.Crew -> CrewTalkScreen(d.shipmentId, d.number, onBack = { dest = MarketDest.Cargo })
        MarketDest.CargoRuns -> CarrierRunsScreen(onBack = { dest = MarketDest.Cargo })
        MarketDest.CargoFleet -> CarrierFleetScreen(onBack = { dest = MarketDest.Cargo })
        MarketDest.Orders -> OrdersScreen(
            ordersVm,
            onBack = { dest = ordersBack; ordersBack = MarketDest.Home },
            onThread = { o -> o.id?.let { dest = MarketDest.Thread(ThreadDoor.Order(it), MarketDest.Orders) } },
            onContract = { o -> o.id?.let { dest = MarketDest.Contract(it, MarketDest.Orders, o.role) } },
            // the card's band opens the page at the step the server names (ledger 299)
            onStage = { o -> o.id?.let { dest = MarketDest.Stage(it, MarketDest.Orders, o.next?.target?.takeIf { t -> t.kind == "order" }?.step.orEmpty()) } },
            onList = { dest = MarketDest.ListDetail(it, back = MarketDest.Orders) },
            onCari = { dest = MarketDest.Ledger(it, MarketDest.Orders) },
            onOrder = { dest = MarketDest.Stage(it, MarketDest.Orders) },
        )
        is MarketDest.Stage -> {
            // the named step is walked to ONCE: the way back from a door of this page names none
            val here = d.copy(step = "", line = "")
            OrderStageScreen(
                d.orderId,
                ordersVm,
                onBack = { dest = d.back },
                // the stage's yazışma / contract doors come back to the stage
                onThread = { o -> o.id?.let { dest = MarketDest.Thread(ThreadDoor.Order(it), here) } },
                onContract = { o -> o.id?.let { dest = MarketDest.Contract(it, here, o.role) } },
                onCari = { dest = MarketDest.Ledger(it, here) },
                onOpenList = { dest = MarketDest.ListDetail(it, back = here) },
                focusStep = d.step, focusLine = d.line,
                onOpenOrder = { dest = MarketDest.Stage(it, here) },
            )
        }
        MarketDest.Approvals -> ApprovalsScreen(
            approvalsVm,
            onBack = { dest = MarketDest.Home },
            onList = { dest = MarketDest.ListDetail(it, back = MarketDest.Approvals) },
            // ledger 188: a quote kept for a full seat's yes opens the seller's requests
            onQuotes = { dest = MarketDest.Quotes },
            // ledger 299: the place the server names, at its step
            onTarget = { t ->
                when (t.kind) {
                    "order" -> dest = MarketDest.Stage(t.id, MarketDest.Approvals, t.step, t.lineId)
                    "list" -> dest = MarketDest.ListDetail(t.id, back = MarketDest.Approvals, step = t.step)
                    "request" -> { quotesFocus = t.id; dest = MarketDest.Quotes }
                }
            },
        )
        is MarketDest.Thread -> ThreadScreen(
            d.door,
            onBack = { dest = d.back },
            onContract = { id, seat -> dest = MarketDest.Contract(id, MarketDest.Thread(d.door, d.back), seat) },
        )
        is MarketDest.Contract -> OrderContractScreen(d.orderId, d.seat, onBack = { dest = d.back })
        // a firm that does not sell yet starts selling here (ledger 207); once it does, the same door is the catalogue
        MarketDest.Catalog -> if ((Graph.partner.seat.collectAsState().value as? PartnerSeatState.Seat)?.company?.isSeller == false) ProductsStartScreen(onBack = { dest = MarketDest.Home })
        else CatalogScreen(catalogVm, onBack = { dest = MarketDest.Home }, onOpenFamily = { id, group -> dest = MarketDest.Family(id, group) })
        is MarketDest.Family -> FamilyScreen(d.id, onBack = { dest = MarketDest.Catalog; catalogVm.familyClosed() }, group = d.group)
        MarketDest.Lists -> ConsoleSub(stringResource(R.string.lists_title), { dest = MarketDest.Home }, trailing = { ListsMenu(listsVm) }, onRefresh = { listsVm.load() }) {
            ListsScreen(listsVm) { dest = MarketDest.ListDetail(it) }
        }
        is MarketDest.ListDetail -> ListDetailScreen(
            d.id,
            opens = d.step,
            // the lists row's `canWithdraw` (the detail's `list` lacks it) until the detail reads its own
            canWithdraw = listsVm.lists?.firstOrNull { it.id == d.id }?.canWithdraw == true,
            onBack = { dest = d.back; listsVm.load() },
            onThread = { invId -> dest = MarketDest.Thread(ThreadDoor.Invitation(invId), d.copy(step = "")) },
            // "Kaynak liste" / "Devamı" (ledger 79): the linked list, back = this one
            onOpenList = { id -> dest = MarketDest.ListDetail(id, back = d.copy(step = "")) },
            onCari = { dest = MarketDest.Ledger(it, d.copy(step = "")) },
        )
        MarketDest.Quotes -> ConsoleSub(stringResource(R.string.quotes_title), { dest = quotesBack; quotesBack = MarketDest.Home }, onRefresh = { quotesVm.load() }) {
            QuotesScreen(
                quotesVm,
                focus = quotesFocus, onFocused = { quotesFocus = null },
                onCompose = { dest = MarketDest.Compose(it) },
                onThread = { invId -> dest = MarketDest.Thread(ThreadDoor.Invitation(invId), MarketDest.Quotes) },
                onCari = { dest = MarketDest.Ledger(it, MarketDest.Quotes) },
            )
        }
        is MarketDest.Compose -> QuoteComposerScreen(quotesVm, d.invitationId) { dest = MarketDest.Quotes }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarketHome(
    listsVm: ListsViewModel,
    quotesVm: QuotesViewModel,
    catalogVm: CatalogViewModel,
    ordersVm: OrdersViewModel,
    approvalsVm: ApprovalsViewModel,
    badgesVm: BadgesViewModel,
    cargoVm: CargoViewModel,
    deskVm: PanelDeskViewModel,
    onAskJowi: () -> Unit,
    onOpen: (MarketDest) -> Unit,
) {
    // a tab root: no seller screen is open (2026-09-17)
    LaunchedEffect(Unit) { ScreenContext.clear() }
    val colors = WorkisTheme.colors
    val seat by Graph.partner.seat.collectAsState()
    val c = (seat as? PartnerSeatState.Seat)?.company
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    // ledger 262: the phone order's sheet and a waiting correction's sheet open from the Panel
    var phoneOrder by remember { mutableStateOf(false) }
    var phoneFix by remember { mutableStateOf<ai.workis.jowi.data.PhoneOrderFix?>(null) }
    // the whole desk, read on appear, on pull and when a watched scope moved — no timer
    fun load(company: PartnerCompany, onHistory: () -> Unit = {}) {
        // the menu circles, one reading per visit (`feed.badges`)
        badgesVm.load()
        if (company.isCarrier) cargoVm.load()
        if (company.isBuyer) listsVm.load()
        if (company.isSeller) { quotesVm.load(); catalogVm.load() }
        // the order loop is every seat's — `orders/` also carries the buyer's `quoting[]`
        ordersVm.load(); approvalsVm.load()
        // Jowi's line + the empty day's last move: the Jowi thread itself
        scope.launch { deskVm.loadHistory(); onHistory() }
        // Jowi speaks first (ledger 54): the buyer's due-now nudges — a failed read draws nothing
        scope.launch { deskVm.loadNudges(company.isBuyer) }
        // ledger 315: the two doors' words
        if (company.isBuyer) scope.launch { deskVm.loadWorks("buy") }
        if (company.isSeller) scope.launch { deskVm.loadWorks("sell") }
    }
    LaunchedEffect(c?.isBuyer, c?.isSeller, c?.isCarrier) { if (c != null) load(c) }
    if (phoneOrder) quotesVm.phoneForm?.let { f -> PhoneOrderSheet(f, onOpened = { c?.let { load(it) } }) { phoneOrder = false } }
    phoneFix?.let { fix -> PhoneFixSheet(fix, onDone = { phoneFix = null; c?.let { load(it) } }) { phoneFix = null } }
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            if (c == null) { scope.launch { Graph.partner.refresh() }; return@PullToRefreshBox }
            refreshing = true
            // the history is the slowest door of the page: the spinner rides on it
            load(c) { refreshing = false }
        },
        modifier = Modifier.fillMaxSize().background(colors.canvas),
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // the first page's title: the lone kiremit slash (2026-10-05)
            PanelSlash()
            if (c == null) {
                // verdict pending (company/ not yet answered): the loading idiom, not an empty door
                if (seat is PartnerSeatState.Unknown) {
                    Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) { WorkisMark(size = 28, breathing = true) }
                }
                return@Column
            }
            // the other party moved something (changes/ stamps, 20 s while resumed, or a push)
            // ONE watcher over the Panel's scopes: scopes moving together are one re-read
            ChangesWatch("orders", "quotes", "lists", *(if (c.isCarrier) arrayOf("cargo") else emptyArray())) { load(c) }

            val firm = c.company
            IdentityRow(
                short = c.shortLabel, name = firm?.name ?: c.shortLabel,
                markName = firm?.shortName ?: firm?.name ?: c.shortLabel,
                logoUrl = firm?.logoUrl,
                seats = buildList {
                    if (c.isBuyer) add(stringResource(R.string.seat_buyer))
                    if (c.isSeller) add(stringResource(R.string.seat_seller))
                    if (c.isCarrier) add(stringResource(R.string.seat_carrier))
                },
            )

            val lists = listsVm.lists
            val orders = ordersVm.orders
            // ledger 327: a request the seller may not answer now is not counted as waiting on it
            val openInv = quotesVm.invitations?.count { it.mayQuote }
            // ledger 188: a preparing seat's own sends are not in `counts` — the board's rows keep the door
            val nApprovals = approvalsVm.doorCount
            val rows = mineRows(orders, ordersVm.quoting, quotesVm.invitations, c.isBuyer, c.isSeller,
                transport = if (c.isCarrier) cargoVm.transport?.requests else null,
                phoneFixes = quotesVm.phoneForm?.pendingFixes.orEmpty())
            val footer = buildList {
                add(DeskCount(nApprovals, stringResource(R.string.panel_approvals_word)))
                // the orders still RUNNING (ledger 226) — a finished order is not a waiting job
                add(DeskCount(ordersVm.orderCount ?: 0, stringResource(R.string.orders_unit)))
                if (c.isBuyer) add(DeskCount(lists?.size ?: 0, stringResource(R.string.lists_unit)))
                if (c.isSeller) {
                    add(DeskCount(openInv ?: 0, stringResource(R.string.panel_quote_requests_word)))
                    add(DeskCount(catalogVm.page?.counts?.proposed ?: 0, stringResource(R.string.panel_in_review_word)))
                }
                if (c.isCarrier) add(DeskCount(cargoVm.board?.panelCount ?: 0, stringResource(R.string.cargo_title).lowercase()))
            }
            MineCard(rows, badgesVm.badges?.invUnread, footer, badgesVm.lastMove) { row ->
                when (row) {
                    is MineRow.Order -> row.o.id?.let { onOpen(MarketDest.Stage(it, MarketDest.Home, row.o.next?.target?.takeIf { t -> t.kind == "order" }?.step.orEmpty())) }
                    is MineRow.Quoting -> row.q.listId?.let { onOpen(MarketDest.ListDetail(it, back = MarketDest.Home)) }
                    is MineRow.Invite -> onOpen(MarketDest.Quotes)
                    is MineRow.Transport -> onOpen(MarketDest.Cargo)
                    is MineRow.PhoneFix -> phoneFix = row.fix
                }
            }

            // Jowi speaks first: quiet rows between "Sizde" and the doors (buyer seat, hidden when empty)
            if (c.isBuyer) {
                NudgeRows(deskVm.nudges, deskVm.nudgeBusy, deskVm.nudgeError) { n ->
                    scope.launch { deskVm.openNudge(n) { id -> onOpen(MarketDest.ListDetail(id, back = MarketDest.Home)) } }
                }
            }

            // the server's badge when it came; the cards' own counts until then
            val unread = badgesVm.badges?.ordersUnread ?: ordersVm.unreadTotal
            // ledger 261: unread yazışma messages read "N mesaj" wherever they are counted
            val unreadWord = stringResource(R.string.msg_word)
            // the quotes door says what it counts: the invitations' unread messages, then the page's own notices
            val (quoteMsgs, quoteRest) = (badgesVm.badges ?: ai.workis.jowi.data.PartnerBadges()).quotesSplit(quotesVm.invitations.orEmpty().map { it.id })
            val quotesBadge = listOfNotNull(quoteMsgs.takeIf { it > 0 }?.let { "$it $unreadWord" }, newLine(quoteRest)).joinToString(" · ").ifEmpty { null }
            // unread yazışma on the orders of each side (the cards' own counts say whose they are)
            fun msgs(role: String): String? = orders.orEmpty().filter { it.role == role }.sumOf { it.unread ?: 0 }.takeIf { it > 0 }?.let { "$it $unreadWord" }
            val doors = buildList {
                // Onaylar leads — and only when something waits there
                if (nApprovals > 0) add(DeskDoor(stringResource(R.string.approvals_title), WorkisIcons.Checklist, nApprovals, null, MarketDest.Approvals))
                // one page per side (ledgers 314 / 315): lists, orders and quote requests are its cards. The door says
                // the two open segments as the server counts them; the old doors' unread words only until that is read
                if (c.isBuyer) add(DeskDoor(stringResource(R.string.works_buy_title), WorkisIcons.Bag, null,
                    deskVm.worksBuy?.doorLine ?: listOfNotNull(newLine(badgesVm.page("lists")), msgs("buyer")).joinToString(" · ").ifEmpty { null }, MarketDest.Works("buy")))
                if (c.isSeller) add(DeskDoor(stringResource(R.string.works_sell_title), WorkisIcons.Tag, null,
                    deskVm.worksSell?.doorLine ?: listOfNotNull(quotesBadge, msgs("seller")).joinToString(" · ").ifEmpty { null }, MarketDest.Works("sell")))
                if (c.isCarrier) add(DeskDoor(stringResource(R.string.cargo_title), WorkisIcons.Truck, cargoVm.board?.panelCount, newLine(badgesVm.page("kargo")), MarketDest.Cargo))
                // the carrier is not in `works/`: its orders keep their own door
                if (c.isCarrier) add(DeskDoor(stringResource(R.string.orders_screen_title), WorkisIcons.DocText, ordersVm.orderCount, unread.takeIf { it > 0 }?.let { "$it $unreadWord" }, MarketDest.Orders))
                // ledger 262: the seller's own start (a customer on the line) — a door of the Panel, only while the
                // server says `can`; it opens the sheet, not a page
                if (c.isSeller && quotesVm.phoneForm?.can == true) add(DeskDoor(stringResource(R.string.phone_order_title), WorkisIcons.Phone, null, null, MarketDest.Home) { phoneOrder = true })
                // the buyer's own firms (ledger 308): always listed when a request is written
                if (c.isBuyer) add(DeskDoor(stringResource(R.string.suppliers_title), WorkisIcons.Building, null, null, MarketDest.Suppliers))
                // Ürünler for every firm that buys or sells (ledger 207): the catalogue for a seller, where selling
                // starts for a firm that only buys. The number is the PUBLISHED products, what waits in review is
                // the badge (ledger 209); a firm that does not sell gets neither
                if (c.showsProducts) add(DeskDoor(
                    stringResource(R.string.catalog_title), WorkisIcons.ShippingBox,
                    if (c.isSeller) catalogVm.page?.counts?.approved else null,
                    if (c.isSeller) ai.workis.jowi.data.reviewBadge(catalogVm.page?.counts?.proposed, stringResource(R.string.panel_in_review_word)) else null,
                    MarketDest.Catalog,
                ))
                // every partner seat: the money it owes / is owed, and its commitments by day
                add(DeskDoor(stringResource(R.string.cari_title), WorkisIcons.CreditCard, null, null, MarketDest.Ledger()))
                add(DeskDoor(stringResource(R.string.calendar_title), WorkisIcons.Calendar, null, null, MarketDest.Calendar))
            }
            DoorRow(doors, onOpen)

            JowiLineCard(deskVm.jowiRow, onAskJowi)

            if (!c.isBuyer && !c.isSeller && !c.isCarrier) {
                Text(stringResource(R.string.market_empty), fontSize = 14.sp, color = colors.muted)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

/** "3 yeni" — a page's unread circle in words (a count is never colour alone). */
@Composable
private fun newLine(n: Int?): String? =
    n?.takeIf { it > 0 }?.let { "$it " + stringResource(R.string.badge_new_word) }
