package ai.workis.jowi.ui.screens.console

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.ModalBottomSheet
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.GroupCardChoice
import ai.workis.jowi.data.GroupListRow
import ai.workis.jowi.data.GroupPick
import ai.workis.jowi.data.GroupProposeReply
import ai.workis.jowi.data.NewGroupName
import ai.workis.jowi.data.GroupTarget
import ai.workis.jowi.data.GroupTargetParent
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import java.text.Normalizer
import java.util.Locale

/**
 * The one group card (ledger 65; web `group_picker.js`): the same sheet opens from a heading on
 * Gruplar's headings tab and from a waiting family on Ürünler. Three sections in the web's order —
 * Jowi suggests ([picks]: null = not read, drawn only as the reading line while [reading]; empty =
 * read, nothing fits), New group (only when [canMakeNew] and [targets] is non-empty; a sector/parent
 * picker opening on [homeSectorSlug] at top level, a name prefilled with [suggestedName], the sheet's
 * one kiremit action), and Choose an existing group (a search over [groups] that starts at two
 * letters, 40 rows at most). [forProduct] only switches the "no fit" / "no match" wording. Nothing
 * here posts: the card calls [onChoose] and the CALLER posts and closes the sheet; [busy] disables
 * every choice while a post is out.
 * Ledger 171: [notice] = the server's sentence when publishing was refused (`code: "group"`), a beige
 * line on top; [onLeave] = "Uygun grup yok, böyle yayınla" as the last section — a WAITING family
 * only, null = not drawn (never on Gruplar's headings). The caller closes the card and posts.
 * [sellerSeat] = a seller's own seat (no `seller` param): it cannot make a group, so "New group" is never
 * drawn and the sentences never ask for one (`group_no_fit_seller` / `group_no_match_seller`). Every sector's
 * "Genel" stays in the search, told apart by its sector line, and a tap always chooses its id.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupCardSheet(
    title: String,
    picks: List<GroupPick>?,
    reading: Boolean,
    forProduct: Boolean,
    canMakeNew: Boolean,
    targets: List<GroupTarget>,
    suggestedName: String,
    homeSectorSlug: String?,
    groups: List<GroupListRow>,
    busy: Boolean,
    onChoose: (GroupCardChoice) -> Unit,
    onDismiss: () -> Unit,
    notice: String? = null,
    onLeave: (() -> Unit)? = null,
    sellerSeat: Boolean = false,
    propose: GroupPropose? = null,
    picksTitle: String? = null,
    noFitText: String? = null,
    noMatchText: String? = null,
) {
    val colors = WorkisTheme.colors
    val lang by Graph.language.collectAsState()
    val locale = remember(lang) { Locale.forLanguageTag(lang) }
    // a proposal on its way is never cut by a swipe (its second step, approve/, would be lost from sight)
    var sending by remember { mutableStateOf(false) }
    val sendingNow by rememberUpdatedState(sending)
    ModalBottomSheet(
        onDismissRequest = { if (!sendingNow) onDismiss() },
        containerColor = colors.canvas,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || !sendingNow }),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            Spacer(Modifier.height(16.dp))

            // why the card opened by itself (ledger 171): the refusal's sentence, beige on its band
            if (!notice.isNullOrBlank()) {
                Text(
                    notice, fontSize = 13.sp, lineHeight = 18.sp, color = colors.beige,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.beigeBg, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
                Spacer(Modifier.height(18.dp))
            }

            // 1. Jowi suggests
            if (picks != null || reading) {
                CardEyebrow(picksTitle ?: stringResource(R.string.groups_jowi_suggests), locale)
                CardBox {
                    when {
                        picks == null -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.muted)
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.groups_reading), fontSize = 13.sp, color = colors.muted)
                        }
                        picks.isEmpty() -> Text(
                            noFitText ?: stringResource(
                                when {
                                    !forProduct -> R.string.groups_no_fit_heading
                                    sellerSeat -> R.string.group_no_fit_seller
                                    else -> R.string.groups_no_fit_product
                                },
                            ),
                            fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted, modifier = Modifier.padding(vertical = 8.dp),
                        )
                        else -> {
                            val rows = picks.filter { !it.groupId.isNullOrEmpty() }
                            rows.forEachIndexed { i, p ->
                                CardRow(
                                    title = p.name.orEmpty(),
                                    subtitle = listOfNotNull(p.sector, p.why).filter { it.isNotBlank() }.joinToString(" · "),
                                    strong = true,
                                    enabled = !busy,
                                ) { onChoose(GroupCardChoice.Existing(p.groupId.orEmpty(), p.name.orEmpty())) }
                                if (i < rows.lastIndex) Hairline()
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            // 2. New group
            val drawNew = !sellerSeat && canMakeNew && targets.isNotEmpty()
            if (drawNew) {
                NewGroupSection(targets, suggestedName, homeSectorSlug, busy, locale, onChoose)
                Spacer(Modifier.height(18.dp))
            }

            // 3. Choose an existing group
            if (groups.isNotEmpty()) {
                var query by remember { mutableStateOf("") }
                CardEyebrow(stringResource(R.string.groups_choose_existing), locale)
                CardField(
                    query, { query = it },
                    stringResource(if (drawNew) R.string.groups_search_two_letters else R.string.groups_search_group),
                )
                val q = query.trim()
                if (q.length >= 2) {
                    val f = cardFold(q, locale)
                    fun hit(s: String?) = s != null && cardFold(s, locale).contains(f)
                    val matches = groups.filter { it.id != null && (hit(it.name) || hit(it.sector) || hit(it.parent)) }.take(40)
                    Spacer(Modifier.height(8.dp))
                    if (matches.isEmpty()) {
                        Text(
                            noMatchText ?: stringResource(
                                when {
                                    !forProduct -> R.string.groups_no_match_heading
                                    sellerSeat -> R.string.group_no_match_seller
                                    else -> R.string.groups_no_match_product
                                },
                            ),
                            fontSize = 13.sp, lineHeight = 18.sp, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        )
                    } else CardBox {
                        matches.forEachIndexed { i, g ->
                            CardRow(
                                title = g.name.orEmpty(),
                                subtitle = listOfNotNull(g.sector, g.parent).filter { it.isNotBlank() }.joinToString(" › "),
                                strong = false,
                                enabled = !busy,
                            ) { onChoose(GroupCardChoice.Existing(g.id.orEmpty(), g.name.orEmpty())) }
                            if (i < matches.lastIndex) Hairline()
                        }
                    }
                } else if (!drawNew) {
                    Text(
                        stringResource(R.string.groups_search_two_letters), fontSize = 12.sp, color = colors.faint,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }

            // 4. No group fits, a name for it (ledger 177): a seat that cannot make a group proposes one
            if (propose != null) {
                Spacer(Modifier.height(18.dp))
                ProposeSection(propose, busy, onSending = { sending = it }, onSent = onDismiss) { g ->
                    onChoose(GroupCardChoice.Existing(g.id.orEmpty(), g.name.orEmpty()))
                }
            }

            // 5. No group fits (ledger 171): the product goes live in Genel and Workis owes it a group
            if (onLeave != null) {
                Spacer(Modifier.height(18.dp))
                CardBox {
                    Text(
                        stringResource(R.string.group_leave), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clickable(enabled = !busy, onClick = onLeave)
                            .padding(vertical = 12.dp),
                    )
                }
                Text(
                    stringResource(R.string.group_leave_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp),
                )
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

/**
 * The seller's way on when the group is missing (ledger 177). [names] asks Jowi's new names once the section is
 * opened (an empty list on a failure — then only the name box stands); [send] posts the name (`sure` only from
 * "propose anyway") in the caller's scope and answers once. The caller decides what a sent proposal does next.
 */
class GroupPropose(
    val sendLabel: String,
    val names: (done: (List<NewGroupName>) -> Unit) -> Unit,
    val send: (name: String, sure: Boolean, done: (GroupProposeReply) -> Unit) -> Unit,
)

/** Closed: one row + its note. Open: Jowi's names (a tap fills the box), the box, the refusal with its groups
 *  (a tap chooses that group), "propose anyway" only for `group_similar`, the send button (from 3 letters). */
@Composable
private fun ProposeSection(
    p: GroupPropose,
    busy: Boolean,
    onSending: (Boolean) -> Unit,
    onSent: () -> Unit,
    onPick: (ai.workis.jowi.data.GroupLike) -> Unit,
) {
    val colors = WorkisTheme.colors
    val lang by Graph.language.collectAsState()
    val locale = remember(lang) { Locale.forLanguageTag(lang) }
    var open by remember { mutableStateOf(false) }
    var proposed by remember { mutableStateOf("") }
    var newNames by remember { mutableStateOf<List<NewGroupName>?>(null) }   // null = Jowi is still looking
    var refusal by remember { mutableStateOf<GroupProposeReply.Refused?>(null) }
    var sending by remember { mutableStateOf(false) }
    val name = proposed.trim()
    fun send(sure: Boolean) {
        if (sending || busy || name.length < 3) return
        sending = true; onSending(true)
        p.send(name, sure) { reply ->
            sending = false; onSending(false)
            when (reply) {
                GroupProposeReply.Sent -> onSent()
                is GroupProposeReply.Refused -> refusal = reply
            }
        }
    }
    if (!open) {
        CardBox {
            Text(
                stringResource(R.string.group_propose), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.accentText,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable(enabled = !busy) { open = true; p.names { newNames = it } }
                    .padding(vertical = 12.dp),
            )
        }
    } else {
        CardEyebrow(stringResource(R.string.group_propose_title), locale)
        CardBox {
            val names = newNames
            if (names == null) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.muted)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.group_propose_reading), fontSize = 13.sp, color = colors.muted)
            } else names.filter { !it.name.isNullOrBlank() }.forEach { n ->
                CardRow(n.name.orEmpty(), n.why.orEmpty(), strong = true, enabled = !sending) { proposed = n.name.orEmpty(); refusal = null }
                Hairline()
            }
            Spacer(Modifier.height(8.dp))
            CardField(proposed, { proposed = it; refusal = null }, stringResource(R.string.group_propose_placeholder))
            refusal?.let { r ->
                Text(r.sentence, fontSize = 13.sp, lineHeight = 18.sp, color = colors.beige, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp))
                r.groups.forEachIndexed { i, g ->
                    CardRow(g.name.orEmpty(), g.place, strong = true, enabled = !sending && !busy) { onPick(g) }
                    if (i < r.groups.lastIndex) Hairline()
                }
                if (r.similar) Text(
                    stringResource(R.string.group_propose_anyway), fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    color = if (sending) colors.faint else colors.accentText,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(enabled = !sending && !busy) { send(sure = true) }.padding(vertical = 12.dp),
                )
            }
            val enabled = !sending && !busy && name.length >= 3
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(enabled = enabled) { send(sure = false) }.padding(vertical = 12.dp),
            ) {
                Text(
                    p.sendLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    color = if (enabled) colors.accentText else colors.faint, modifier = Modifier.weight(1f),
                )
                if (sending) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.muted)
            }
        }
    }
    Text(
        stringResource(R.string.group_propose_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp),
    )
}

/** One picker option: a target sector, and a top group there or null (top level). */
private data class CardWhere(val sector: GroupTarget, val parent: GroupTargetParent?) {
    val tag: String get() = sector.id.orEmpty() + (parent?.id?.let { ":$it" } ?: "")
}

@Composable
private fun NewGroupSection(
    targets: List<GroupTarget>,
    suggestedName: String,
    homeSectorSlug: String?,
    busy: Boolean,
    locale: Locale,
    onChoose: (GroupCardChoice) -> Unit,
) {
    val colors = WorkisTheme.colors
    val topWord = stringResource(R.string.groups_top_level_word)
    val options = remember(targets) {
        targets.filter { !it.id.isNullOrEmpty() }.flatMap { s ->
            listOf(CardWhere(s, null)) + s.parents.orEmpty().filter { !it.id.isNullOrEmpty() }.map { CardWhere(s, it) }
        }
    }
    fun home(): String? = (targets.firstOrNull { it.slug == homeSectorSlug && !it.id.isNullOrEmpty() }
        ?: targets.firstOrNull { !it.id.isNullOrEmpty() })?.id
    var where by remember { mutableStateOf(home()) }
    // the targets may land after the sheet opened: settle on home when the choice is gone
    LaunchedEffect(options) { if (options.none { it.tag == where }) where = home() }
    val chosen = options.firstOrNull { it.tag == where }
    var name by remember { mutableStateOf(suggestedName) }
    var open by remember { mutableStateOf(false) }
    fun label(o: CardWhere) =
        if (o.parent == null) "${o.sector.name.orEmpty()} — $topWord" else "${o.sector.name.orEmpty()} › ${o.parent.name.orEmpty()}"

    CardEyebrow(stringResource(R.string.groups_new_group), locale)
    CardBox {
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .clickable(enabled = !busy) { open = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    chosen?.let(::label).orEmpty(), fontSize = 14.sp, color = colors.ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.groups_parent), tint = colors.faint)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
                options.forEach { o ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                label(o), color = colors.ink,
                                fontWeight = if (o.tag == where) FontWeight.SemiBold else null,
                                modifier = Modifier.padding(start = if (o.parent != null) 12.dp else 0.dp),
                            )
                        },
                        onClick = { open = false; where = o.tag },
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        CardField(name, { name = it }, stringResource(R.string.groups_new_placeholder))
        val trimmed = name.trim()
        val path = listOfNotNull(chosen?.sector?.name, chosen?.parent?.name, trimmed).filter { it.isNotBlank() }.joinToString(" › ")
        if (path.isNotEmpty()) {
            Text(path, fontSize = 12.sp, color = colors.faint, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
        }
        Spacer(Modifier.height(12.dp))
        val enabled = trimmed.length >= 2 && chosen != null && !busy
        Button(
            onClick = {
                val c = chosen ?: return@Button
                onChoose(GroupCardChoice.New(trimmed, c.sector.id.orEmpty(), c.sector.slug.orEmpty(), c.parent?.id))
            },
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.muted)
            } else {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.groups_make_new), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

// MARK: - small pieces (the card's own; GroupsScreen's are file-private)

private fun cardFold(s: String, locale: Locale): String =
    Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(locale)
        .replace('ı', 'i')

@Composable
private fun CardRow(title: String, subtitle: String, strong: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, fontSize = 14.sp, fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Medium, color = colors.ink)
        if (subtitle.isNotBlank()) Text(subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted)
    }
}

@Composable
private fun CardBox(content: @Composable () -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) { content() }
}

@Composable
private fun Hairline() = Box(Modifier.fillMaxWidth().height(1.dp).background(WorkisTheme.colors.border))

@Composable
private fun CardEyebrow(text: String, locale: Locale) {
    Text(
        text.uppercase(locale),
        fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.sp,
        color = WorkisTheme.colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 6.dp),
    )
}

@Composable
private fun CardField(value: String, onChange: (String) -> Unit, placeholder: String) {
    val colors = WorkisTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text(placeholder, color = colors.faint, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
            focusedTextColor = colors.ink, unfocusedTextColor = colors.ink,
            focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
