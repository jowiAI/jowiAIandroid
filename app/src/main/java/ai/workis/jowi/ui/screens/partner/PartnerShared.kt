package ai.workis.jowi.ui.screens.partner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import ai.workis.jowi.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.workis.jowi.R
import ai.workis.jowi.data.PLCompliance
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme

/** Status pill: text + quiet well, never colour alone. */
@Composable
fun StatusPill(text: String, tint: Color = WorkisTheme.colors.muted) {
    Text(
        // the in-app language's capitals (ledger 229): "TESLİM EDİLDİ", not "TESLIM EDILDI"
        text.uppercase(java.util.Locale.forLanguageTag(ai.workis.jowi.Graph.language.value)),
        fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.sp, color = tint,
        maxLines = 1, softWrap = false,
        modifier = Modifier.background(WorkisTheme.colors.ink.copy(alpha = 0.06f), CircleShape).padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/** "✓m ✗f ?u" — compliance counts in mono; the fails digit is the only red. */
@Composable
fun ComplianceChip(c: PLCompliance?) {
    if (c == null) return
    val colors = WorkisTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("✓${c.meets ?: 0}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = SuccessGreen)
        Text("✗${c.fails ?: 0}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = if ((c.fails ?: 0) > 0) colors.danger else colors.faint)
        Text("?${c.unclear ?: 0}", fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = colors.faint)
    }
}

@Composable
/** A card; `border` / `fill` say what a block IS (ledger 64: Jowi's note in beige, a draft's rows in kiremit) — the hairline otherwise. */
fun SurfaceCard(modifier: Modifier = Modifier, border: Color? = null, fill: Color? = null, content: @Composable () -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(fill ?: colors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, border ?: colors.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
fun Eyebrow(text: String) {
    Text(text, fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.5.sp, color = WorkisTheme.colors.faint, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable
fun listStatusText(s: String?): String = stringResource(
    when (s) { "quoting" -> R.string.ls_quoting; "ordered" -> R.string.ls_ordered; "closed" -> R.string.ls_closed; "withdrawn" -> R.string.ls_withdrawn; else -> R.string.ls_draft },
)

@Composable
fun listStageText(s: String?): String? = when (s) {
    "parsing" -> stringResource(R.string.st_parsing)
    "matching" -> stringResource(R.string.st_matching)
    "compliance" -> stringResource(R.string.st_compliance)
    "error" -> stringResource(R.string.st_error)
    else -> null
}

@Composable
fun inviteStatusText(s: String?): String = when (s) {
    "quoted" -> stringResource(R.string.st_quoted)
    "declined" -> stringResource(R.string.st_declined)
    "emailed" -> stringResource(R.string.st_emailed)
    "parsed" -> stringResource(R.string.st_parsed)
    "invited", "viewed" -> stringResource(R.string.st_invited)
    else -> s.orEmpty()
}

/**
 * Ledger 163: where the secured payment stands — `company/` › `securedPaymentOff`. While it is
 * true no sentence promises a block; the screens choose their words by it, nothing else.
 * Ledger 165: a seat without `company/` (coordinator · pilot · lead) takes it from
 * `auth/workspaces/` › `workis.securedPaymentOff`; a firm seat reads both doors (the same
 * value, `company/` first — it is the one read again). Neither sent = the old wording.
 */
@Composable
fun securedPaymentOff(): Boolean {
    val seat by ai.workis.jowi.Graph.partner.seat.collectAsState()
    val everySeat by ai.workis.jowi.Graph.workspaces.securedPaymentOff.collectAsState()
    return ((seat as? ai.workis.jowi.data.PartnerSeatState.Seat)?.company?.securedPaymentOff ?: everySeat) == true
}

/** Ledger 163: `on` normally, `off` while the secured payment is off. */
@Composable
fun payWords(on: Int, off: Int): String = stringResource(if (securedPaymentOff()) off else on)
