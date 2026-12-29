package ai.workis.jowi.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.activity.compose.BackHandler
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import ai.workis.jowi.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.PartnerSeatState
import ai.workis.jowi.data.PushService
import ai.workis.jowi.ui.screens.expert.ExpertDepartureScreen
import ai.workis.jowi.ui.screens.expert.ExpertRoot
import ai.workis.jowi.ui.screens.decisions.DecisionsScreen
import ai.workis.jowi.ui.screens.partner.MarketRoot
import ai.workis.jowi.ui.screens.partner.SeatlessScreen
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisTheme

/**
 * One screen at a time may take the whole surface: the order contract is read
 * and signed in one focused task, and the bar sat ON its sign button (seen on
 * device 2026-09-19). Leaving that screen puts the bar back.
 */
object BottomBar {
    var hidden by mutableStateOf(false)
}

private enum class MainTab(val labelRes: Int) {
    Panel(R.string.console_tab),
    Market(R.string.market_tab),
    Seatless(R.string.seatless_title),
    Decisions(R.string.decisions_tab),
    Driver(R.string.driver_tab),
    Account(R.string.tab_account),
    Jowi(R.string.jowi_tab),
}

/**
 * Tab sets (2026-09-13): role 3/4 and role 5 → Panel · Hesap · Jowi; everyone
 * else follows the `company/` verdict — a firm → Pazar · Hesap · Jowi,
 * `seat:"none"` → Başvuru · Hesap · Jowi (an operator gets no partner tab).
 * The Decora-era Talepler tab is retired from every set. A DRIVER seat (ledger 187,
 * `workis.scope == "driver"`) is another app: Rotam · Hesap, nothing else.
 */
@Composable
fun MainScreen() {
    val colors = WorkisTheme.colors
    val roleConsole = remember { Graph.auth.isCoordinator() }
    val isExpert = remember { Graph.auth.isExpert() }
    val seat by Graph.partner.seat.collectAsState()
    // What this account can walk into (`auth/workspaces/`, ledger 20): a HOSPITALITY room
    // puts Kararlar on the bar and takes the seatless Başvuru door OFF it — a hotel manager
    // has no Workis seat and never will. A room and no seat = Jowi is this account's whole
    // app, so the Jowi tab goes too: she writes questions and instructions into ONE field.
    val workspaces by Graph.workspaces.value.collectAsState()
    LaunchedEffect(Unit) { if (workspaces == null) Graph.workspaces.refresh() }
    val jowiWorkspace = workspaces?.hasHospitality == true
    val jowiOnly = jowiWorkspace && workspaces?.workis?.hasSeat != true
    // The console opens on the server's word (`workis.console`, ledger 113), not on a role
    // number: a pilot (6) has one, and so will whoever comes next. The role decides only
    // while that answer is not here yet (so a coordinator's bar does not flash) or on a
    // server that never sent the key. `seat` is read for no permission.
    val side = workspaces?.workis
    val isCoordinator = if (side?.consoleSent == true) side.consoleValue != null else roleConsole
    // the console's Jowi field is a tick of its own for a pilot — the server would answer 403
    val consoleJowiOff = isCoordinator && side?.consoleValue?.jowi == false
    // Ledger 187: a DRIVER seat walks only its route's doors — every other one answers 403
    // `driver_seat`, so its bar is Rotam · Hesap and `company/` is never asked. The scope is kept
    // in prefs, so the marketplace does not flash on the next launch; a `company/` 403 with that
    // code (an invitation just accepted) marks it and re-reads `auth/workspaces/`.
    val isDriver by Graph.workspaces.isDriver.collectAsState()
    // `company/` is asked at launch again (ledger 117): Django answers a pilot 403
    // `seat: "operator"` like roles 3|4, which draws neither Pazar nor Başvuru whichever
    // answer arrives first — no waiting for `auth/workspaces/`. Keyed on the driver scope: a
    // seat that stops being a driver's asks again.
    LaunchedEffect(isDriver) { if (!roleConsole && !isExpert && !isDriver) Graph.partner.refresh() }

    // Until company/ answers, the partner Panel tab stays (with its spinner) — never the
    // Başvuru tab, which is only for a 403 `seat:"none"` (2026-09-14: a stale verdict flashed it).
    val partnerTab: MainTab? = when {
        isCoordinator || isExpert -> null
        isDriver -> MainTab.Driver
        seat is PartnerSeatState.None -> if (jowiWorkspace) null else MainTab.Seatless
        seat is PartnerSeatState.Operator -> null
        else -> MainTab.Market // Seat, or Unknown while the verdict is pending
    }
    val tabs = buildList {
        if (isCoordinator || isExpert) add(MainTab.Panel)
        partnerTab?.let { add(it) }
        if (jowiWorkspace) add(MainTab.Decisions)
        add(MainTab.Account)
        // no ask field for a seat the server would refuse: Jowi-only, an unticked console, a driver
        if (!jowiOnly && !consoleJowiOff && !isDriver) add(MainTab.Jowi)
    }
    fun icon(tab: MainTab): ImageVector = when (tab) {
        MainTab.Panel -> if (isExpert && !isCoordinator) WorkisIcons.GraduationCap else WorkisIcons.Grid
        MainTab.Market -> Icons.Filled.ShoppingCart
        MainTab.Seatless -> Icons.Filled.Person
        MainTab.Decisions -> WorkisIcons.Checklist
        MainTab.Driver -> WorkisIcons.SteeringWheel
        MainTab.Account -> Icons.Filled.AccountCircle
        MainTab.Jowi -> WorkisIcons.Sparkle
    }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var userPicked by rememberSaveable { mutableStateOf(false) }
    // until the user taps a tab, land on the first door (it appears once the seat verdict arrives)
    val current = if (userPicked) tabs.firstOrNull { it.name == selected } ?: tabs.first() else tabs.first()
    // a tapped push (ledger 45) names a trade scope: the Pazar tab, where MarketRoot opens the
    // page and clears it; a bar without Pazar (the verdict still pending, or no seat) lets it go
    val openScope by PushService.openScope.collectAsState()
    LaunchedEffect(openScope, partnerTab) {
        if (openScope == null) return@LaunchedEffect
        if (partnerTab == MainTab.Market) { selected = MainTab.Market.name; userPicked = true }
        else if (seat !is PartnerSeatState.Unknown || isDriver) PushService.openScope.value = null
    }

    // a sheet's "Jowi'ye sor" (ledger 252): the Jowi tab, when the bar has one
    val jowiTab = MainTab.Jowi in tabs
    LaunchedEffect(jowiTab) { ai.workis.jowi.data.JowiDoor.reachable.value = jowiTab }
    val jowiAsk by ai.workis.jowi.data.JowiDoor.open.collectAsState()
    var jowiAskSeen by remember { mutableStateOf(jowiAsk) }
    LaunchedEffect(jowiAsk) {
        if (jowiAsk != jowiAskSeen) { jowiAskSeen = jowiAsk; if (jowiTab) { selected = MainTab.Jowi.name; userPicked = true } }
    }

    // Jowi's order card (ledger 172) opens Siparişler or an order on the Pazar tab; MarketRoot
    // opens the page and clears the value. Jowi draws those doors only while Pazar is a firm's.
    val ordersReachable = partnerTab == MainTab.Market && seat is PartnerSeatState.Seat
    val bookOpen by ai.workis.jowi.ui.screens.partner.OrderBookDoor.open.collectAsState()
    LaunchedEffect(bookOpen, ordersReachable) {
        if (bookOpen == null) return@LaunchedEffect
        if (ordersReachable) { selected = MainTab.Market.name; userPicked = true }
        else ai.workis.jowi.ui.screens.partner.OrderBookDoor.open.value = null
    }

    // §10.2 — the paper opens once per launch when pending; Hesap keeps the reminder row
    val pending by Graph.auth.agreementPending.collectAsState()
    var showReaccept by rememberSaveable { mutableStateOf(false) }
    var reacceptOffered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { Graph.auth.refreshAgreementPending() }
    // the paper opens by itself only for a seat that may actually accept it: a
    // colleague's only button there answers 403, which is a dead end pushed up
    // at launch. It reads the note in Hesap instead.
    LaunchedEffect(pending?.pending, pending?.canAccept) {
        if (pending?.pending == true && pending?.canAccept != false && !reacceptOffered) {
            reacceptOffered = true; showReaccept = true
        }
    }
    if (showReaccept) { AgreementReacceptScreen(onClose = { showReaccept = false }); return }
    // The passkey offer sits over the tab bar the same way — but strictly after
    // the paper: it is asked only once the re-acceptance is out of the way, and
    // once per account per device ("Şimdi değil" is an answer).
    val passkeyOffer = rememberPasskeyOffer(enabled = !showReaccept && pending?.pending != true)
    if (passkeyOffer.show) { PasskeyOfferScreen(passkeyOffer); return }
    var showDeparture by rememberSaveable { mutableStateOf(false) }
    if (showDeparture) { ExpertDepartureScreen(onClose = { showDeparture = false }, onLeft = {}); return }
    // the apply wizard as a full-screen cover from the Başvuru tab; company/ re-asked on close
    var showApply by rememberSaveable { mutableStateOf(false) }
    // the straight door opened itself once already (ledger 55) — back from the
    // wizard's intro lands on the plain page, never on the wizard again
    var applyAutoOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(showApply) { if (!showApply && partnerTab == MainTab.Seatless) Graph.partner.refresh() }
    if (showApply) {
        ApplyScreen(onClose = { showApply = false })
        return
    }
    // an invitation link the app caught (ledger 188, `MainActivity` → `InviteLinkInbox`): answered
    // here, where a session stands — whatever the seat; a seat that may not take it hears the
    // server's sentence. Cleared when the flow closes, accepted or not.
    val caughtLink by ai.workis.jowi.data.InviteLinkInbox.token.collectAsState()
    caughtLink?.let { tok ->
        androidx.compose.runtime.key(tok) {
            ai.workis.jowi.ui.screens.partner.InviteLinkFlow(
                token = tok,
                onClose = { ai.workis.jowi.data.InviteLinkInbox.token.value = null },
                onAccepted = { ai.workis.jowi.data.InviteLinkInbox.token.value = null },
            )
        }
    }

    Scaffold(
        containerColor = colors.canvas,
        bottomBar = {
            if (!BottomBar.hidden) {
                NavigationBar(containerColor = colors.surface) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab,
                            onClick = { selected = tab.name; userPicked = true },
                            icon = { Icon(icon(tab), contentDescription = null) },
                            label = { Text(stringResource(tab.labelRes), fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Kiremit500, selectedTextColor = colors.ink,
                                unselectedIconColor = colors.muted, unselectedTextColor = colors.muted,
                                indicatorColor = colors.canvas,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        // The tab bar's height is already reserved by `padding`. Without saying
        // so, a screen's own `imePadding()` adds the WHOLE keyboard inset on top
        // of it and the composer floats a tab-bar's height above the keyboard.
        // Consuming it lets the inset modifiers below subtract what is spent.
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            // Android's back on a tab that is not the first door returns to the first
            // door (Panel / Pazar) instead of leaving the app; from there it leaves.
            // Declared BEFORE the tab's content, so a screen's own BackHandler (an open
            // page inside the tab) still wins and closes that page first.
            BackHandler(enabled = current != tabs.first()) {
                selected = tabs.first().name; userPicked = true
            }
            when (current) {
                MainTab.Panel -> if (isExpert && !isCoordinator) ExpertRoot() else ai.workis.jowi.ui.screens.console.ConsoleRoot()
                MainTab.Market -> MarketRoot(onAskJowi = { selected = MainTab.Jowi.name; userPicked = true })
                MainTab.Seatless -> SeatlessScreen(
                    onApply = { showApply = true },
                    autoOpened = applyAutoOpened,
                    onAutoOpen = { applyAutoOpened = true },
                )
                MainTab.Decisions -> DecisionsScreen(workspace = workspaces?.hospitality)
                MainTab.Driver -> ai.workis.jowi.ui.screens.partner.DriverTab()
                MainTab.Account -> AccountScreen(onReaccept = { showReaccept = true }, onDeparture = { showDeparture = true })
                // ledger 119: the buying seat's Jowi reads a photo — the server's word when it sends
                // one (`workis.canAskPhoto`), else: not a console seat and not an expert
                MainTab.Jowi -> JowiScreen(photo = side?.canAskPhoto ?: (!isCoordinator && !isExpert), ordersPage = ordersReachable)
            }
        }
    }
}
