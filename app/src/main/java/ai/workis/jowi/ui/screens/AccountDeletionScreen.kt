package ai.workis.jowi.ui.screens

import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.AccountDeletion
import ai.workis.jowi.data.AccountDeletionConfirm
import ai.workis.jowi.data.serverSentence
import ai.workis.jowi.data.statusMessage
import ai.workis.jowi.ui.components.ImageCache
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import retrofit2.HttpException
import ai.workis.jowi.ui.theme.capitals

/**
 * "Hesabımı sil" (ledger 162, iOS b9091c8; Django `docs/ios_notes/2026-12-01_hesap_silme.md`).
 * The server says what deletion means for THIS person — what goes, what is kept, what a request
 * must wait for — and the page prints those sentences as sent; the app writes no rule and no
 * sentence of its own. Door: `workis/account/deletion/` (GET · POST `{confirm}` · DELETE).
 *
 * `done: true` + `scope: "full"` → every key of this sign-in is dead: the phone forgets what it
 * holds ([ai.workis.jowi.data.AuthRepository.signOutLocally]) and calls NOTHING — no logout door,
 * no push unregister. `scope: "workis"` → the sign-in stays; the seat is read again and the page
 * closes ([onClosed]).
 */
@Composable
fun AccountDeletionScreen(onBack: () -> Unit, onClosed: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    var d by remember { mutableStateOf<AccountDeletion?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var typed by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    /** The server's `error` sentence, else the status idiom. */
    fun refusal(e: Throwable): String {
        val lang = Graph.language.value
        return when (e) {
            is HttpException -> serverSentence(e) ?: statusMessage(e.code(), lang)
            is java.io.IOException -> statusMessage(null, lang)
            else -> statusMessage(-1, lang)
        }
    }

    fun load() {
        loadError = null
        scope.launch {
            runCatching { Graph.api.accountDeletion() }
                .onSuccess { d = it }
                .onFailure { loadError = refusal(it) }
        }
    }
    LaunchedEffect(Unit) { if (d == null) load() }

    fun ask() {
        busy = true; note = null
        scope.launch {
            val r = runCatching { Graph.api.accountDeletionAsk(AccountDeletionConfirm(typed.trim())) }
            busy = false
            val out = r.getOrElse { note = refusal(it); return@launch }
            if (out.done != true) { d = out; typed = ""; return@launch } // recorded, waiting
            if (out.scope == "workis") {
                // the sign-in stays (it also opens a Jowi workspace): only the Workis seat went
                Graph.partner.clear()
                Graph.partner.refresh()
                runCatching { Graph.workspaces.refresh() }
                onClosed()
            } else {
                // every key of this sign-in is dead: clear what the phone holds, call nothing
                ImageCache.clear()
                Graph.auth.signOutLocally()
            }
        }
    }

    fun takeBack() {
        busy = true; note = null
        scope.launch {
            runCatching { Graph.api.accountDeletionCancel() }
                .onSuccess { d = it }
                .onFailure { note = refusal(it) }
            busy = false
        }
    }

    ConsoleSub(stringResource(R.string.delete_account), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            val s = d
            when {
                s != null -> {
                    val waits = s.waits.orEmpty().mapNotNull { it.text?.takeIf { t -> t.isNotBlank() } }
                    if (s.waiting) {
                        // icon + words on the beige band — never colour alone
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                                .background(colors.beigeBg, RoundedCornerShape(20.dp))
                                .padding(16.dp),
                        ) {
                            Icon(WorkisIcons.Hourglass, contentDescription = null, tint = colors.beige, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.delete_account_pending), color = colors.beige, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    Sentences(stringResource(R.string.delete_account_removes), s.removes.orEmpty())
                    Sentences(stringResource(R.string.delete_account_keeps), s.keeps.orEmpty())
                    Sentences(stringResource(R.string.delete_account_waits), waits)
                    note?.let {
                        Text(it, color = colors.danger, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 4.dp))
                        Spacer(Modifier.height(12.dp))
                    }
                    if (s.waiting) {
                        DeletionCard {
                            ActionRow(WorkisIcons.Undo, stringResource(R.string.delete_account_cancel), colors.ink, Kiremit500, enabled = !busy, busy = busy) { takeBack() }
                        }
                    } else {
                        Eyebrow(stringResource(R.string.account_email))
                        OutlinedTextField(
                            value = typed,
                            onValueChange = { typed = it; note = null },
                            singleLine = true,
                            enabled = !busy,
                            placeholder = { Text(s.email.orEmpty(), color = colors.faint) },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
                                focusedTextColor = colors.ink, unfocusedTextColor = colors.ink,
                                focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                capitalization = KeyboardCapitalization.None,
                                autoCorrectEnabled = false,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            stringResource(R.string.delete_account_hint),
                            color = colors.faint, fontSize = 12.sp, lineHeight = 17.sp,
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp),
                        )
                        Spacer(Modifier.height(16.dp))
                        val enabled = !busy && typed.isNotBlank()
                        DeletionCard {
                            ActionRow(
                                Icons.Filled.Delete,
                                stringResource(if (waits.isEmpty()) R.string.delete_account else R.string.delete_account_request),
                                if (enabled) colors.danger else colors.faint,
                                if (enabled) colors.danger else colors.faint,
                                enabled = enabled, busy = busy,
                            ) { ask() }
                        }
                    }
                }
                loadError != null -> Text(loadError.orEmpty(), color = colors.danger, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
                else -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    WorkisMark(breathing = true)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

/** One server list under its heading, a sentence a row; nothing drawn for an empty list. */
@Composable
private fun Sentences(title: String, lines: List<String>) {
    if (lines.isEmpty()) return
    val colors = WorkisTheme.colors
    Eyebrow(title)
    DeletionCard {
        lines.forEachIndexed { i, line ->
            if (i > 0) HorizontalDivider(color = colors.border, thickness = 1.dp)
            Text(line, color = colors.ink, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(vertical = 10.dp))
        }
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun Eyebrow(text: String) {
    Text(
        text.capitals(),
        fontFamily = WorkisMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.5.sp,
        color = WorkisTheme.colors.faint, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 6.dp),
    )
}

@Composable
private fun DeletionCard(content: @Composable () -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) { content() }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    ink: androidx.compose.ui.graphics.Color,
    tint: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        if (busy) CircularProgressIndicator(strokeWidth = 2.dp, color = WorkisTheme.colors.muted, modifier = Modifier.size(16.dp))
    }
}
