package ai.workis.jowi.ui.screens.console

import ai.workis.jowi.data.ApplicationRow
import ai.workis.jowi.data.WorkisClock
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.TextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import ai.workis.jowi.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.workis.jowi.R
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.SuccessGreen
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme

@Composable
fun ConsolePartnersScreen(
    vm: ConsoleViewModel,
    initialSeat: String = "partner",
    /** Ledger 190: the firm's own screen — the application detail, opened with the row's partner. */
    onOpenApplication: (ApplicationRow) -> Unit = {},
) {
    val colors = WorkisTheme.colors
    // read on every entry and on return from the background (ledger 292), never once per launch
    LaunchedEffect(Unit) { vm.loadPartners() }
    ai.workis.jowi.ui.components.RereadOnReturn { vm.loadPartners() }

    var seat by remember { mutableStateOf(initialSeat) }
    var query by remember { mutableStateOf("") }

    val all = vm.partners?.partners.orEmpty()
    val rows = all.filter { (it.seat ?: "partner") == seat }
        .filter {
            query.isBlank() ||
                (it.name ?: "").contains(query, ignoreCase = true) ||
                (it.shortName ?: "").contains(query, ignoreCase = true)
        }

    Column(Modifier.fillMaxWidth()) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val seats = listOf(
                "partner" to stringResource(R.string.seat_partner),
                "virtual" to stringResource(R.string.seat_virtual),
                "expert" to stringResource(R.string.seat_expert),
            )
            seats.forEachIndexed { i, (value, label) ->
                SegmentedButton(
                    selected = seat == value,
                    onClick = { seat = value },
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = seats.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.surface,
                        activeContentColor = colors.ink,
                        inactiveContentColor = colors.muted,
                    ),
                ) { Text(label, fontSize = 13.sp) }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.partners_filter_prompt), color = colors.faint) },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Kiremit500,
                unfocusedBorderColor = colors.border,
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink,
                cursorColor = colors.blue,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(rows) { p ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface, RoundedCornerShape(20.dp))
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                ) {
                    Row {
                        ConsoleFirmName(p.shortName, p.name, Modifier.weight(1f))
                        // unread/open indicator is success-green: "someone wrote to you"
                        if ((p.openConversations ?: 0) > 0 || (p.openQuestions ?: 0) > 0) {
                            Text("●", color = SuccessGreen, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        // one flowing line — a long sector name wraps here, never the status or the days
                        Text(
                            listOfNotNull(p.city, p.sector, p.status).joinToString("  "),
                            color = colors.muted, fontSize = 12.sp, lineHeight = 16.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        p.lastActivityDays?.let {
                            Spacer(Modifier.width(8.dp))
                            Text("$it " + stringResource(R.string.days_word), color = colors.faint, fontSize = 11.sp, maxLines = 1, softWrap = false)
                        }
                    }
                    // the seller opened its catalogue to its lead (2026-09-15)
                    p.catalogHelper?.lead?.takeIf { it.isNotEmpty() }?.let { lead ->
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(WorkisIcons.PersonKey, contentDescription = null, tint = colors.faint, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.catalog_helper_tag) + ": $lead" + (
                                    // ledger 173: open by default → "varsayılan", never the firm's own day
                                    if (p.catalogHelper.byDefault == true) " · " + stringResource(R.string.catalog_helper_by_default)
                                    else p.catalogHelper.since?.let(WorkisClock::day)?.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""
                                ),
                                fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp, color = colors.faint, maxLines = 2,
                            )
                        }
                    }
                    // the seats line (2026-09-13): who signs in, what moved
                    p.activity?.takeIf { !it.seats.isNullOrEmpty() }?.let { a ->
                        val seats = a.seats.orEmpty()
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "👥 ${a.activeSeats ?: 0}/${seats.size} " + stringResource(R.string.active_seats_pill) + " · " +
                                seats.take(3).joinToString(", ") { (it.name ?: it.email.orEmpty()) + (if (it.active == true) " ✓" else "") } +
                                " · ${a.lists ?: 0} " + stringResource(R.string.lists_unit) + " · ${a.quotes ?: 0} " + stringResource(R.string.quotes_unit) + " · ${a.orders ?: 0} " + stringResource(R.string.orders_unit),
                            fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp, color = colors.faint, maxLines = 2,
                        )
                    }
                    // ledger 190: the firm's own screen (fields, agreement, the account's address) —
                    // only when the row carries both its application and its partner
                    p.applicationRow?.let { app ->
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = { onOpenApplication(app) },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(32.dp).border(1.dp, colors.border, CircleShape),
                        ) {
                            Icon(WorkisIcons.Building, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.partner_app_door), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.accentText)
                        }
                    }
                }
            }
            item {
                vm.error?.let { Text(it, color = colors.danger, fontSize = 13.sp) }
                if (rows.isEmpty() && vm.partners != null && vm.error == null) {
                    Text(stringResource(R.string.partners_empty), color = colors.muted, fontSize = 14.sp)
                }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

/** Ledgers 227 / 228: the firm's short name as the heading (17 semibold, two lines at most), the official
 *  name under it (12, muted, one line cut at the end) — the rule is `firmNameLines`. */
@Composable
internal fun ConsoleFirmName(short: String?, name: String?, modifier: Modifier = Modifier) {
    val colors = WorkisTheme.colors
    val (head, official) = ai.workis.jowi.data.firmNameLines(short, name)
    Column(modifier) {
        Text(
            head.ifEmpty { "—" }, color = colors.ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        official?.let {
            Text(it, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
