package ai.workis.jowi.ui.components

import ai.workis.jowi.Graph
import ai.workis.jowi.data.PublicSocial
import ai.workis.jowi.ui.theme.WorkisTheme
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri

/**
 * Workis's own social accounts as small marks (ledger 186, iOS `WorkisSocialMarks`). The list is the
 * server's (`public/home/` › `social`, kept per language with the rest of that answer); the app carries
 * only the five outlines — the web's `_social.html` (Remix Icon) path data, as vectors.
 *
 * One mark per account the app has a mark for, in the server's order: 19dp glyph in a 36dp touch
 * target, 6dp apart, in the faint ink in both appearances. A tap leaves the app (plain ACTION_VIEW —
 * the system's browser or the account's own app), never `openInApp()`. Nothing to draw = no row at all.
 *
 * [modifier] reaches the row only when it is drawn, so a caller's padding leaves nothing behind.
 * Reads [Graph.publicHome]: the kept copy first, then ONE fresh read per process unless the login's
 * Jowi tab already brought one.
 */
@Composable
fun SocialMarks(modifier: Modifier = Modifier) {
    val lang by Graph.language.collectAsState()
    val rows by Graph.publicHome.social.collectAsState()
    LaunchedEffect(lang) {
        Graph.publicHome.seedSocial(lang)
        if (!Graph.publicHome.freshRead) Graph.publicHome.publicHome(lang)
    }
    val drawn = rows.orEmpty()
    if (drawn.isEmpty()) return
    val context = LocalContext.current
    val tint = WorkisTheme.colors.faint
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (account in drawn) {
            val glyph = SocialGlyphs.of(account.id) ?: continue
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clickable(role = Role.Button) { openOutside(context, account.url) }
                    .semantics { contentDescription = "Workis · " + (account.name ?: account.id) },
            ) {
                Icon(glyph, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
        }
    }
}

private fun openOutside(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // nothing on the device opens a web address — nothing to do
    }
}

/** The web's outlines (`workis/templates/workis/_social.html`), 24×24 viewport, filled. */
internal object SocialGlyphs {
    private const val LINKEDIN =
        "M18.34 18.34H15.67V14.16C15.67 13.17 15.65 11.88 14.28 11.88C12.89 11.88 12.68 12.97 12.68 14.09V18.34H10.01V9.75H12.57V10.92H12.61C12.97 10.25 13.84 9.53 15.14 9.53C17.84 9.53 18.34 11.31 18.34 13.62V18.34H18.34ZM7 8.57C6.14 8.57 5.46 7.88 5.46 7.03C5.46 6.17 6.15 5.48 7 5.48C7.86 5.48 8.55 6.17 8.55 7.03C8.55 7.88 7.86 8.57 7 8.57ZM8.34 18.34H5.67V9.75H8.34V18.34ZM19.67 3H4.33C3.59 3 3 3.58 3 4.3V19.7C3 20.42 3.59 21 4.33 21H19.67C20.4 21 21 20.42 21 19.7V4.3C21 3.58 20.4 3 19.67 3H19.67Z"
    private const val YOUTUBE =
        "M12.24 4C12.78 4 14.11 4.02 15.53 4.07L16.04 4.1C17.47 4.16 18.9 4.28 19.6 4.48C20.55 4.74 21.29 5.52 21.54 6.5C21.94 8.06 21.99 11.1 22 11.84L22 11.99L22 12C22 12 22 12 22 12.01L22 12.16C21.99 12.9 21.94 15.94 21.54 17.5C21.29 18.49 20.55 19.26 19.6 19.52C18.9 19.72 17.47 19.84 16.04 19.9L15.53 19.93C14.11 19.98 12.78 20 12.24 20L12.01 20L12 20C12 20 12 20 11.99 20L11.75 20C10.62 19.99 5.9 19.94 4.39 19.52C3.45 19.26 2.71 18.48 2.46 17.5C2.06 15.94 2.01 12.9 2 12.16V11.84C2.01 11.1 2.06 8.06 2.46 6.5C2.71 5.51 3.45 4.74 4.39 4.48C5.9 4.06 10.62 4.01 11.75 4H12.24ZM10 8.5V15.5L16 12L10 8.5Z"
    private const val X =
        "M18.2 2.25H21.51L14.28 10.51L22.79 21.75H16.13L10.92 14.93L4.95 21.75H1.64L9.37 12.91L1.21 2.25H8.04L12.75 8.48L18.2 2.25ZM17.04 19.77H18.88L7.04 4.13H5.08L17.04 19.77Z"
    private const val INSTAGRAM =
        "M13.03 2C14.15 2 14.72 2.01 15.22 2.02L15.41 2.03C15.63 2.04 15.86 2.05 16.12 2.06C17.19 2.11 17.91 2.28 18.55 2.53C19.21 2.78 19.77 3.12 20.32 3.68C20.88 4.23 21.22 4.79 21.48 5.45C21.72 6.09 21.89 6.81 21.94 7.88C21.95 8.14 21.96 8.37 21.97 8.59L21.98 8.78C21.99 9.28 22 9.85 22 10.97L22 11.72C22 11.81 22 11.9 22 12L22 12.28L22 13.03C22 14.15 21.99 14.72 21.98 15.22L21.97 15.41C21.96 15.63 21.95 15.86 21.94 16.12C21.89 17.19 21.72 17.91 21.48 18.55C21.22 19.21 20.88 19.77 20.32 20.32C19.77 20.88 19.21 21.22 18.55 21.48C17.91 21.72 17.19 21.89 16.12 21.94C15.86 21.95 15.63 21.96 15.41 21.97L15.22 21.98C14.72 21.99 14.15 22 13.03 22L12.28 22C12.19 22 12.1 22 12 22L11.72 22L10.97 22C9.85 22 9.28 21.99 8.78 21.98L8.59 21.97C8.37 21.96 8.14 21.95 7.88 21.94C6.81 21.89 6.09 21.72 5.45 21.48C4.79 21.22 4.23 20.88 3.68 20.32C3.12 19.77 2.78 19.21 2.53 18.55C2.28 17.91 2.11 17.19 2.06 16.12C2.05 15.86 2.04 15.63 2.03 15.41L2.02 15.22C2.01 14.72 2 14.15 2 13.03L2 10.97C2 9.85 2.01 9.28 2.02 8.78L2.03 8.59C2.04 8.37 2.05 8.14 2.06 7.88C2.11 6.81 2.28 6.09 2.53 5.45C2.78 4.79 3.12 4.23 3.68 3.68C4.23 3.12 4.79 2.78 5.45 2.53C6.09 2.28 6.81 2.11 7.88 2.06C8.14 2.05 8.37 2.04 8.59 2.03L8.78 2.02C9.28 2.01 9.85 2 10.97 2L13.03 2ZM12 7C9.24 7 7 9.24 7 12C7 14.76 9.24 17 12 17C14.76 17 17 14.76 17 12C17 9.24 14.76 7 12 7ZM12 9C13.66 9 15 10.34 15 12C15 13.66 13.66 15 12 15C10.34 15 9 13.66 9 12C9 10.34 10.34 9 12 9ZM17.25 5.5C16.56 5.5 16 6.06 16 6.75C16 7.44 16.56 8 17.25 8C17.94 8 18.5 7.44 18.5 6.75C18.5 6.06 17.94 5.5 17.25 5.5Z"
    private const val FACEBOOK =
        "M15.4 21V14.03H17.73L18.08 11.33H15.4V9.6C15.4 8.81 15.62 8.28 16.74 8.28L18.18 8.28V5.86C17.93 5.82 17.08 5.75 16.09 5.75C14.02 5.75 12.61 7.01 12.61 9.33V11.33H10.27V14.03H12.61V21H4C3.45 21 3 20.55 3 20V4C3 3.45 3.45 3 4 3H20C20.55 3 21 3.45 21 4V20C21 20.55 20.55 21 20 21H15.4Z"

    private fun filled(name: String, data: String): ImageVector = ImageVector.Builder(
        name = name, defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(pathData = addPathNodes(data), fill = SolidColor(Color.Black)).build()

    private val glyphs: Map<String, ImageVector> by lazy {
        mapOf(
            "linkedin" to filled("LinkedIn", LINKEDIN),
            "youtube" to filled("YouTube", YOUTUBE),
            "x" to filled("X", X),
            "instagram" to filled("Instagram", INSTAGRAM),
            "facebook" to filled("Facebook", FACEBOOK),
        )
    }

    /** Null for an id the app carries no mark for (also kept out by [PublicSocial.drawn]). */
    fun of(id: String): ImageVector? = glyphs[id]
}
