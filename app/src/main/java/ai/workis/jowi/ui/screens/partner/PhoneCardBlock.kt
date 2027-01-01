package ai.workis.jowi.ui.screens.partner

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.workis.jowi.R
import ai.workis.jowi.Graph
import ai.workis.jowi.data.PartnerOrder
import ai.workis.jowi.data.jsonBody
import ai.workis.jowi.data.partnerCall
import ai.workis.jowi.ui.components.OutlinedTextField
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * A phone order's block (ledger 310): on the order's card and in the head of its page, only while `order.phone`
 * stands. The buyer's three buttons are a RIGHT, not a turn — neutral, bordered, never blue, and only on the
 * page (`page`); each asks first. The seller reads the record of what the buyer did and can send the message
 * again from its own number. `onChange` re-reads the screen behind.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PhoneCardBlock(o: PartnerOrder, page: Boolean = false, onChange: () -> Unit) {
    val p = o.phone ?: return
    val id = o.id?.takeIf { it.isNotEmpty() } ?: return
    val colors = WorkisTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf<String?>(null) } // accept | dispute | deny
    var busy by remember { mutableStateOf(false) }
    var refusal by remember { mutableStateOf<String?>(null) }

    suspend fun act(action: String, note: String): String? {
        val (r, err) = partnerCall(Graph.language.value) { Graph.api.orderPhoneAct(id, action, jsonBody("note" to note.takeIf { it.isNotEmpty() })) }
        if (r == null) return err.orEmpty()
        if ((r["success"] as? JsonPrimitive)?.booleanOrNull == false) return (r["error"] as? JsonPrimitive)?.content.orEmpty()
        return null
    }

    // opening the order's page is the record's "link opened" — once, binds nothing
    if (page && o.role == "buyer" && p.state == "told") {
        LaunchedEffect(id) { if (act("seen", "") == null) onChange() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(p.text, fontSize = 13.sp, lineHeight = 18.sp, color = colors.ink, modifier = Modifier.weight(1f))
            // a right, or a record — never a turn
            val tag = when {
                o.role == "seller" -> stringResource(R.string.phone_card_record)
                p.mine -> stringResource(if (page) R.string.phone_card_right_note else R.string.phone_card_right)
                else -> ""
            }
            if (tag.isNotEmpty()) Text(tag, fontSize = 11.sp, lineHeight = 15.sp, color = colors.faint, textAlign = TextAlign.End)
        }
        if (page && p.mine) {
            Text(stringResource(R.string.phone_card_mine), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (p.canAccept) PhoneButton(stringResource(R.string.phone_card_accept), !busy) { refusal = null; asking = "accept" }
                if (p.canDispute) PhoneButton(stringResource(R.string.phone_card_dispute), !busy) { refusal = null; asking = "dispute" }
                if (p.canDeny) PhoneButton(stringResource(R.string.phone_card_deny), !busy) { refusal = null; asking = "deny" }
            }
        }
        if (p.readyWarning.isNotEmpty()) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(WorkisIcons.Warning, contentDescription = null, tint = colors.beige, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(p.readyWarning, fontSize = 12.sp, lineHeight = 16.sp, color = colors.beige)
            }
        }
        if (p.whatsapp.isNotEmpty() || p.messageText.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (p.whatsapp.isNotEmpty()) PhoneButton(stringResource(R.string.phone_card_whats_app), true) {
                    // the address as sent
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.whatsapp))) }
                }
                if (p.messageText.isNotEmpty()) PhoneButton(stringResource(R.string.phone_card_share), true) {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, p.messageText)
                    runCatching { context.startActivity(Intent.createChooser(send, null)) }
                }
            }
            if (p.messageText.isNotEmpty()) {
                Text(
                    "“" + p.messageText + "”", fontSize = 12.sp, lineHeight = 16.sp, color = colors.muted,
                    maxLines = if (page) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        refusal?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = colors.danger) }
    }

    asking?.let { a ->
        val word = stringResource(when (a) { "accept" -> R.string.phone_card_accept; "dispute" -> R.string.phone_card_dispute; else -> R.string.phone_card_deny })
        val ask = stringResource(when (a) { "accept" -> R.string.phone_card_accept_ask; "dispute" -> R.string.phone_card_dispute_ask; else -> R.string.phone_card_deny_ask })
        var memo by remember(a) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { asking = null },
            containerColor = colors.surface,
            title = { Text(word, color = colors.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(ask, color = colors.muted)
                    if (a != "accept") OutlinedTextField(
                        value = memo, onValueChange = { memo = it.take(400) },
                        placeholder = { Text(stringResource(R.string.supplier_note), color = colors.faint) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.ink, unfocusedTextColor = colors.ink, cursorColor = colors.blue,
                        ),
                        maxLines = 3, modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                // the correction needs its words (the server's rule)
                val ready = a != "dispute" || memo.isNotBlank()
                TextButton(enabled = ready, onClick = {
                    val note = if (a == "accept") "" else memo.trim()
                    asking = null; busy = true
                    scope.launch {
                        val said = act(a, note)
                        busy = false
                        if (said == null) onChange() else refusal = said
                    }
                }) { Text(word, color = if (!ready) colors.faint else if (a == "deny") colors.danger else colors.accentText, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(stringResource(R.string.cancel), color = colors.muted) } },
        )
    }
}

@Composable
private fun PhoneButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    OutlinedButton(
        onClick = onClick, enabled = enabled, border = BorderStroke(1.dp, colors.border),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
    ) { Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 1) }
}
