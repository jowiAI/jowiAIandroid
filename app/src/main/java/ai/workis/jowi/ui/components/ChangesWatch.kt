package ai.workis.jowi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import ai.workis.jowi.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import ai.workis.jowi.R
import ai.workis.jowi.data.ChangeStamps
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.delay

/**
 * Re-reads a trade screen when ITS scope moved (`GET changes/`, 2026-10-03): one tick on
 * appear and every 20 s while the app is in the foreground — never in the background —
 * plus every push naming the scope, plus ONE re-read on coming back to the foreground after
 * a minute or more away, whatever the stamps say. `scope` (+ `more`) = `orders` | `quotes` | `cargo` | `lists` | `catalog`.
 *
 * Never under a reader who is typing: with `typing` true the change is held and this
 * draws the web's "yenile" pill instead — an uncoloured glass pill, tap = `onChange`.
 * Place it where the pill may sit (the top of the screen's column); it draws nothing
 * otherwise. The yazışma keeps its own 8 s poll and does not use this.
 */
@Composable
fun ChangesWatch(scope: String, vararg more: String, typing: Boolean = false, onChange: () -> Unit) {
    // a page may watch two scopes (the web's `change_stamps.WATCH`): ONE re-read and ONE pill
    val scopes = remember(scope, more.toList()) { (listOf(scope) + more).toSet() }
    var stale by remember(scopes) { mutableStateOf(false) }
    val typingNow by rememberUpdatedState(typing)
    val reread by rememberUpdatedState(onChange)
    fun moved() { if (typingNow) stale = true else reread() }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(scopes, owner) {
        // what THIS watcher saw last for its scopes — the first reading is the baseline (the
        // screen has just loaded); it is kept across background/foreground
        var seen: Map<String, String>? = null
        // when the app last left the foreground under this watcher (elapsed clock); 0 = never
        var leftAt = 0L
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // back after a minute or more away: the screen is read again WHATEVER the stamps say —
            // not every change moves a stamp (a server sweep, a transport quote, a seat approval),
            // and a page that stood in the background is the one a reader trusts least
            val away = leftAt != 0L && android.os.SystemClock.elapsedRealtime() - leftAt >= 60_000
            leftAt = 0L
            var first = true
            try {
                while (true) {
                    val stamps = ChangeStamps.read()
                    val before = seen
                    val mine = stamps?.let { st -> scopes.associateWith { st[it] ?: "" } }
                    if (mine != null) seen = mine
                    if ((first && away && before != null) || (mine != null && before != null && before != mine)) moved()
                    first = false
                    delay(20_000)
                }
            } finally {
                leftAt = android.os.SystemClock.elapsedRealtime()
            }
        }
    }
    LaunchedEffect(scopes) {
        ChangeStamps.pushes.collect { pushed -> if (pushed.any { it in scopes }) moved() }
    }
    if (stale) {
        val colors = WorkisTheme.colors
        Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.changes_pill),
                fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.ink,
                modifier = Modifier
                    .background(colors.surface, CircleShape)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable { stale = false; reread() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * Ledger 292: a screen with NO `changes/` scope (the driver's route, the carrier's own pages, Ekip,
 * the console) reads itself again when the app comes back from the background (`ON_START` after
 * `ON_STOP`) — the same read as its pull. Only a composed screen hears it: a covered or off-tab one
 * reads on its next appearance. `hold` = unsaved typing or ticks on the page; nothing is read over them.
 */
@Composable
fun RereadOnReturn(hold: Boolean = false, reread: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val held by rememberUpdatedState(hold)
    val read by rememberUpdatedState(reread)
    androidx.compose.runtime.DisposableEffect(owner) {
        var stopped = false
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_STOP -> stopped = true
                Lifecycle.Event.ON_START -> if (stopped) { stopped = false; if (!held) read() }
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
}
