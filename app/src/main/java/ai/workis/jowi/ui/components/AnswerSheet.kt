package ai.workis.jowi.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import ai.workis.jowi.ui.components.ModalBottomSheet
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import ai.workis.jowi.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.workis.jowi.R
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.WorkisTheme

/**
 * Answer + "Jowi'ye öğret" in one action (iOS WorkisAnswerSheet) — shared by
 * the coordinator console and the expert seat; the caller decides which
 * endpoint `onSend` posts to.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnswerSheet(
    question: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSend: (answer: String, teach: Boolean) -> Unit,
    /** Where "teach Jowi" starts (ledger 190: off on an address request — still switchable). */
    teachDefault: Boolean = true,
    /** A line under the answer field (ledger 190: `answer_address_change_sub`); null = none. */
    footnote: String? = null,
    /**
     * Ledger 220: "Cevap vermeden kapat" as the sheet's last row — the coordinator desk's sheet only
     * (null = no row, the expert seat). Asked once, then the caller's existing `done/` door.
     */
    onCloseUnanswered: (() -> Unit)? = null,
) {
    val colors = WorkisTheme.colors
    var answer by remember { mutableStateOf("") }
    var teach by remember { mutableStateOf(teachDefault) }
    var confirmClose by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface) {
        Column(Modifier.padding(20.dp).imePadding()) {
            Text(question, color = colors.muted, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it },
                placeholder = { Text(stringResource(R.string.answer_placeholder), color = colors.faint) },
                minLines = 3,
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
            footnote?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, color = colors.muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = teach,
                    onCheckedChange = { teach = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.blue),
                )
                Spacer(Modifier.padding(4.dp))
                Text(stringResource(R.string.teach_toggle), color = colors.ink, fontSize = 14.sp)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onSend(answer.trim(), teach) },
                enabled = answer.isNotBlank() && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(stringResource(R.string.send), fontWeight = FontWeight.SemiBold) }
            if (onCloseUnanswered != null) {
                Spacer(Modifier.height(18.dp))
                Text(
                    stringResource(R.string.close_unanswered), fontSize = 15.sp, fontWeight = FontWeight.Medium,
                    color = if (busy) colors.faint else colors.accentText,
                    modifier = Modifier.fillMaxWidth().clickable(enabled = !busy, role = Role.Button) { confirmClose = true }.padding(vertical = 8.dp),
                )
                Text(stringResource(R.string.close_unanswered_sub), color = colors.muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (confirmClose && onCloseUnanswered != null) {
        ai.workis.jowi.ui.screens.partner.ConfirmDialog(
            title = stringResource(R.string.close_unanswered),
            message = stringResource(R.string.close_unanswered_sub),
            destructive = false,
            onDismiss = { confirmClose = false },
            onConfirm = { confirmClose = false; onCloseUnanswered() },
        )
    }
}
