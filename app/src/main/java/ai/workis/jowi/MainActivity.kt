package ai.workis.jowi

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Modifier
import ai.workis.jowi.ui.theme.WorkisTheme
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ai.workis.jowi.data.InviteLink
import ai.workis.jowi.data.InviteLinkInbox
import ai.workis.jowi.data.PushService
import ai.workis.jowi.ui.JowiRoot
import ai.workis.jowi.ui.theme.JowiTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // apply the stored language on launch (TR-first product; device locale may differ)
        if (AppCompatDelegate.getApplicationLocales().isEmpty) {
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(Graph.language.value)
            )
        }
        // a tapped push (ledger 45): the launcher intent carries the message's data; only
        // on a fresh launch here — a rotation re-creates the activity with the same intent
        if (savedInstanceState == null) {
            PushService.tapped(intent?.extras)
            takeInviteLink(intent)
        }
        enableEdgeToEdge()
        setContent {
            val appearance by Graph.appearance.collectAsState()
            val darkTheme = when (appearance) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
            JowiTheme(darkTheme = darkTheme) {
                // Edge-to-edge: the canvas paints under the system bars, the content stays
                // above the navigation bar (a 3-button bar hid the login tabs and the
                // consent row, 2026-09-14). Screens add statusBarsPadding/imePadding themselves.
                Box(Modifier.fillMaxSize().background(WorkisTheme.colors.canvas).navigationBarsPadding()) {
                    JowiRoot()
                }
            }
        }
    }

    /** singleTop: a tap while the app is alive lands here instead of re-creating the activity. */
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PushService.tapped(intent.extras)
        takeInviteLink(intent)
    }

    /**
     * A firm's invitation link (ledger 188): `https://workis.ai/workis/panel/davet/<token>/` and
     * nothing under it — kept in [InviteLinkInbox] until a session stands; the link opens none.
     * The manifest's filter matches only a 36-character segment there; anything else it let in
     * (a segment that is no token) goes back to the browser, never to an error here.
     */
    private fun takeInviteLink(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val token = InviteLink.tokenFromLink(uri.scheme, uri.host, uri.path)
        if (token != null) { InviteLinkInbox.take(token); return }
        handBack(uri)
    }

    /** Not ours: the same address in another app that opens it (the browser), this one excluded. */
    private fun handBack(uri: Uri) {
        val view = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
        val chooser = Intent.createChooser(view, null).putExtra(
            Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(this, MainActivity::class.java)),
        )
        runCatching { startActivity(chooser) }
    }
}
