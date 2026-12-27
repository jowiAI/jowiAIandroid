package ai.workis.jowi.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ai.workis.jowi.R
import ai.workis.jowi.data.catalogImageUrl
import ai.workis.jowi.ui.theme.PaperWhite
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch

/*
 * A product's small picture opens large (ledger 153; Django's note 2026-11-27, the web does
 * the same). The tap ONLY enlarges: it never picks the row, adds the product or ticks
 * anything — so the thumbnail is its own clickable and consumes the tap, even inside a row
 * that is clickable itself. The server needs nothing new: the door that gives `thumb` gives
 * `card` (800×800) and the uploaded original (`r=master`) too, behind the same wall —
 * fetched through `ImageCache` (the shared client's session header).
 */

/**
 * The thumbnail as a door. [local] is a picture the app already holds (a photo just sent);
 * otherwise [key] is drawn in [rendition]. No key and no picture → nothing to tap (a
 * placeholder never enlarges). [onLongClick] keeps a surrounding long-press menu reachable.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ZoomThumb(
    key: String?,
    name: String,
    modifier: Modifier = Modifier,
    seller: String? = null,
    rendition: String = "thumb",
    corner: Dp = 8.dp,
    local: Bitmap? = null,
    onLongClick: (() -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    val hasPicture = local != null || !key.isNullOrEmpty()
    val hint = stringResource(R.string.image_enlarge)
    val door = modifier
        .clip(RoundedCornerShape(corner))
        .combinedClickable(
            enabled = hasPicture,
            onClickLabel = hint,
            role = Role.Button,
            onLongClick = onLongClick,
            onClick = { open = true },
        )
        .semantics { contentDescription = name }
    if (local != null) {
        Image(local.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = door)
    } else {
        AuthImage(catalogImageUrl(key, rendition, seller), door, corner = corner)
    }
    if (open) ImageZoomDialog(key = key, name = name, seller = seller, local = local) { open = false }
}

/**
 * The large picture: `card` first (on screen at once), the uploaded original once the reader
 * zooms past 1.5× — fetched ONCE and swapped in under the fingers (the zoom is kept). Pinch
 * and double tap zoom; the name stands under it; "Tamam" (and system back) closes.
 */
@Composable
fun ImageZoomDialog(key: String?, name: String, seller: String? = null, local: Bitmap? = null, onDismiss: () -> Unit) {
    val colors = WorkisTheme.colors
    var image by remember { mutableStateOf(local) }
    var loaded by remember { mutableStateOf(local != null) }
    var askedOriginal by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(key) {
        if (local != null) return@LaunchedEffect
        val url = catalogImageUrl(key, "card", seller)
        image = url?.let { ImageCache.load(it) }
        loaded = true
    }
    fun loadOriginal() {
        if (askedOriginal || local != null) return
        val url = catalogImageUrl(key, "master", seller) ?: return
        askedOriginal = true
        scope.launch { ImageCache.load(url, maxEdge = 2048)?.let { image = it } }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(colors.canvas).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = colors.ink, fontWeight = FontWeight.SemiBold) }
            }
            Column(
                Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val b = image
                    when {
                        b != null -> ZoomableImage(b, onZoomedIn = ::loadOriginal)
                        loaded -> Icon(WorkisIcons.Photo, contentDescription = null, tint = colors.faint, modifier = Modifier.size(28.dp))
                        else -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.faint)
                    }
                }
                Text(
                    name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.ink,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Pinch (1–6×), pan while zoomed, double tap = 2.5× at the finger / back to 1×. */
@Composable
private fun ZoomableImage(bitmap: Bitmap, onZoomedIn: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    fun clamp(o: Offset, s: Float): Offset {
        val maxX = size.width * (s - 1f) / 2f
        val maxY = size.height * (s - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }
    // the white card is the photo's own square; the dialog's ground shows around it (ledger 210)
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(PaperWhite.copy(alpha = 0.92f))
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { p ->
                    if (scale > 1f) {
                        scale = 1f; offset = Offset.Zero
                    } else {
                        val s = 2.5f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        scale = s
                        offset = clamp((c - p) * s, s)
                        onZoomedIn()
                    }
                })
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val s = (scale * zoom).coerceIn(1f, 6f)
                    scale = s
                    offset = clamp(offset + pan, s)
                    if (s > 1.5f) onZoomedIn()
                }
            },
    ) {
        Image(
            bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale; scaleY = scale
                translationX = offset.x; translationY = offset.y
            },
        )
    }
}
