package ai.workis.jowi.ui.screens

import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.MyCard
import ai.workis.jowi.data.MyCardDraft
import ai.workis.jowi.data.MyCardFace
import ai.workis.jowi.data.applyErrorMessage
import ai.workis.jowi.data.asCardJson
import ai.workis.jowi.data.serverSentence
import ai.workis.jowi.data.statusMessage
import ai.workis.jowi.ui.components.ImageCache
import ai.workis.jowi.ui.components.WorkisMark
import ai.workis.jowi.ui.screens.console.ConsoleSub
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.Text
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.WorkisTheme
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

/**
 * "Kartımı paylaş" (ledger 180, iOS 82beac4; Django `docs/ios_notes/2026-12-17_kartvizit.md`).
 * On top what is done on a visit — the QR the other person reads, the message that is sent;
 * behind it what the card says. The other person's number is never asked and never kept:
 * WhatsApp and the share sheet ask for it. Nothing is stored on the device.
 */
@Composable
fun MyCardScreen(onBack: () -> Unit) {
    val colors = WorkisTheme.colors
    val scope = rememberCoroutineScope()
    var card by remember { mutableStateOf<MyCard?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    // which face is shown when both are on — one QR on the screen at a time
    var faceId by remember { mutableStateOf(MyCardFace.WORKIS) }

    fun load() {
        loadError = null
        scope.launch {
            runCatching { Graph.api.myCard() }
                .onSuccess { r -> r.card?.let { card = it } ?: run { loadError = r.error ?: statusMessage(-1, Graph.language.value) } }
                // 403 `no_card` and every failed read: the sentence and a retry — never a sign-out
                .onFailure { loadError = cardRefusal(it) }
        }
    }
    LaunchedEffect(Unit) { if (card == null) load() }

    val c = card
    if (editing && c != null) {
        BackHandler { editing = false }
        ConsoleSub(stringResource(R.string.my_card_title), { editing = false }) {
            val context = LocalContext.current
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(8.dp))
                if (c.isOn) {
                    CardBlock {
                        ShareRow(WorkisIcons.Globe, stringResource(R.string.my_card_see)) { openOutside(context, c.url.orEmpty()) }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                val j = c.jowi
                if (j != null && j.isOn) {
                    CardBlock {
                        ShareRow(WorkisIcons.Globe, stringResource(R.string.my_card_jowi_see)) { openOutside(context, j.url.orEmpty()) }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                MyCardForm(c) { card = it; editing = false }
                Spacer(Modifier.height(30.dp))
            }
        }
        return
    }

    ConsoleSub(stringResource(R.string.my_card_title), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            val faces = c?.faces.orEmpty()
            when {
                c != null && faces.isNotEmpty() -> {
                    val face = faces.firstOrNull { it.id == faceId } ?: faces.first()
                    if (faces.size > 1) {
                        FacePicker(faces, face.id) { faceId = it }
                        Spacer(Modifier.height(16.dp))
                    }
                    QrBlock(c, face)
                    Spacer(Modifier.height(16.dp))
                    ShareBlock(face) { editing = true }
                }
                c != null -> {
                    // icon + words on the beige band — never colour alone
                    Row(
                        Modifier.fillMaxWidth().background(colors.beigeBg, RoundedCornerShape(20.dp)).padding(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(WorkisIcons.Lock, contentDescription = null, tint = colors.beige, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(stringResource(R.string.my_card_off), color = colors.beige, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.my_card_off_note), color = colors.beige, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    MyCardForm(c) { card = it }
                }
                loadError != null -> {
                    Text(loadError.orEmpty(), color = colors.danger, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 4.dp))
                    TextButton(onClick = { load() }) {
                        Icon(WorkisIcons.Retry, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.retry), color = colors.accentText, fontSize = 14.sp)
                    }
                }
                else -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    WorkisMark(breathing = true)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

/** The server's `error` sentence (400, 403 `no_card`), else the status idiom. */
private fun cardRefusal(e: Throwable): String {
    val lang = Graph.language.value
    return when (e) {
        is HttpException -> serverSentence(e) ?: statusMessage(e.code(), lang)
        is java.io.IOException -> statusMessage(null, lang)
        else -> statusMessage(-1, lang)
    }
}

// ── the open card ────────────────────────────────────────────────────────────

/** Two faces on: the app's segmented idiom (the selected segment carries its tick), the faces in the server's order. */
@Composable
private fun FacePicker(faces: List<MyCardFace>, selected: String, onPick: (String) -> Unit) {
    val colors = WorkisTheme.colors
    val label = stringResource(R.string.my_card_face)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().semantics { contentDescription = label }) {
        faces.forEachIndexed { i, f ->
            SegmentedButton(
                selected = f.id == selected,
                onClick = { onPick(f.id) },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = faces.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colors.canvas,
                    activeContentColor = colors.ink,
                    inactiveContainerColor = colors.surface,
                    inactiveContentColor = colors.muted,
                ),
            ) {
                Text(stringResource(if (f.id == MyCardFace.JOWI) R.string.my_card_face_jowi else R.string.my_card_face_workis), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun QrBlock(c: MyCard, face: MyCardFace) {
    val colors = WorkisTheme.colors
    val url = face.url
    val qr = remember(url) { qrBitmap(url) }
    // full brightness only while the QR is on screen; the window's own value comes back when it leaves
    FullBrightness()
    CardBlock {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val qrWord = stringResource(R.string.my_card_qr)
            if (qr != null) {
                Image(
                    qr, contentDescription = qrWord,
                    filterQuality = FilterQuality.None, // crisp modules, no smoothing
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.height(12.dp))
            }
            Text(c.name.orEmpty(), color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            face.line.takeIf { it.isNotEmpty() }?.let {
                Spacer(Modifier.height(2.dp))
                Text(it, color = colors.muted, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.my_card_scan), color = colors.muted, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ShareBlock(c: MyCardFace, onEdit: () -> Unit) {
    val colors = WorkisTheme.colors
    val context = LocalContext.current
    var copied by remember(c.id) { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { delay(1600); copied = false } }
    CardBlock {
        val wa = c.whatsappUrl
        val msg = c.message
        var drawn = false
        if (wa.isNotEmpty()) {
            // as sent: WhatsApp or the browser — the person picks who it goes to
            ShareRow(Icons.AutoMirrored.Filled.Send, stringResource(R.string.my_card_whatsapp)) { openOutside(context, wa) }
            drawn = true
        }
        if (msg.isNotEmpty()) {
            if (drawn) HorizontalDivider(color = colors.border, thickness = 1.dp)
            ShareRow(Icons.Filled.Share, stringResource(R.string.my_card_other)) {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, msg)
                runCatching { context.startActivity(Intent.createChooser(send, null)) }
            }
            drawn = true
        }
        if (drawn) HorizontalDivider(color = colors.border, thickness = 1.dp)
        ShareRow(
            if (copied) WorkisIcons.Check else WorkisIcons.Link,
            stringResource(if (copied) R.string.my_card_copied else R.string.my_card_copy),
            tint = if (copied) colors.success else Kiremit500,
        ) {
            context.getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText("url", c.url))
            copied = true
        }
    }
    Spacer(Modifier.height(16.dp))
    CardBlock {
        ShareRow(WorkisIcons.Pencil, stringResource(R.string.my_card_edit), chevron = true, onClick = onEdit)
    }
}

/** ACTION_VIEW on the address as sent (an app that claims it, else the browser) — never the in-app tab. */
private fun openOutside(context: Context, address: String) {
    if (address.isEmpty()) return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address)))
    } catch (_: ActivityNotFoundException) {
    }
}

/** The window at full brightness while this is composed; the earlier value restored on leaving. */
@Composable
internal fun FullBrightness() {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity) {
        val window = activity.window
        val was = window.attributes.screenBrightness
        window.attributes = window.attributes.apply { screenBrightness = 1f }
        onDispose { window.attributes = window.attributes.apply { screenBrightness = was } }
    }
}

/**
 * A face's `url` as a QR made on the phone: error correction M, a 4-module quiet zone, one pixel a
 * module — pure black on pure white in both themes (a camera reads it); drawn without smoothing.
 */
internal fun qrBitmap(text: String): ImageBitmap? = runCatching {
    if (text.isEmpty()) return null
    val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 4)
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
    val w = m.width
    val h = m.height
    val px = IntArray(w * h) { i -> if (m.get(i % w, i / w)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
    Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}.getOrNull()

// ── the form ─────────────────────────────────────────────────────────────────

/**
 * What the card says. Only changed fields are sent; Save waits for a change. A new photo goes as
 * multipart `photo` (JPEG, upright, long edge ≤ 2000 — far under the server's 8 MB) and replaces
 * the old one; without it the body is JSON. A refusal's sentence stands above Save and the typed
 * values stay.
 */
@Composable
private fun MyCardForm(card: MyCard, onSaved: (MyCard) -> Unit) {
    val colors = WorkisTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember(card) { mutableStateOf(MyCardDraft.of(card)) }
    var staged by remember(card) { mutableStateOf<StagedPhoto?>(null) }
    var busy by remember { mutableStateOf(false) }
    var note by remember(card) { mutableStateOf<String?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val p = stagePhoto(context, uri)
            if (p != null) { staged = p; draft = draft.copy(removePhoto = false) }
            else note = applyErrorMessage("bad_file", Graph.language.value)
        }
    }

    fun save() {
        if (busy) return
        val withPhoto = staged != null
        if (!draft.changed(card, withPhoto)) return
        val fields = draft.fields(card, withPhoto)
        busy = true; note = null
        scope.launch {
            val photo = staged
            val r = runCatching {
                if (photo != null) {
                    val text = "text/plain; charset=utf-8".toMediaType()
                    Graph.api.myCardSaveWithPhoto(
                        fields.mapValues { (_, v) -> v.toString().toRequestBody(text) },
                        MultipartBody.Part.createFormData("photo", "photo.jpg", photo.jpeg.toRequestBody("image/jpeg".toMediaType())),
                    )
                } else Graph.api.myCardSave(fields.asCardJson())
            }
            busy = false
            val reply = r.getOrElse { note = cardRefusal(it); return@launch }
            val saved = reply.card ?: run { note = reply.error ?: statusMessage(-1, Graph.language.value); return@launch }
            // the answer may equal the card that stood (a replaced photo while the card is off): reset by hand
            draft = MyCardDraft.of(saved); staged = null
            onSaved(saved)
        }
    }

    // name, with title and region read from the account under it
    CardBlock {
        Column(Modifier.padding(vertical = 10.dp)) {
            CardField(stringResource(R.string.my_card_name), draft.name, 80, enabled = !busy, capitalization = KeyboardCapitalization.Words) { draft = draft.copy(name = it) }
            val line = card.titleLine
            Text(
                if (line.isEmpty()) stringResource(R.string.my_card_from_account) else "$line — " + stringResource(R.string.my_card_from_account),
                color = colors.muted, fontSize = 12.sp, lineHeight = 17.sp,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    CardBlock {
        Column(Modifier.padding(vertical = 10.dp)) {
            CardField(stringResource(R.string.my_card_phone), draft.phone, 24, enabled = !busy, keyboard = KeyboardType.Phone) { draft = draft.copy(phone = it) }
            SwitchRow(stringResource(R.string.my_card_on_whatsapp), draft.whatsapp, enabled = !busy) { draft = draft.copy(whatsapp = it) }
            CardField(stringResource(R.string.my_card_email), draft.email, 254, enabled = !busy, keyboard = KeyboardType.Email) { draft = draft.copy(email = it) }
        }
    }
    Spacer(Modifier.height(16.dp))
    CardBlock {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = !busy) {
                pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(WorkisIcons.Photo, contentDescription = null, tint = Kiremit500, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.my_card_photo), color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            CardThumb(staged?.image, if (draft.removePhoto) null else card.photoAddress, standing = card.hasPhoto == true && !draft.removePhoto)
        }
        if (staged != null || (card.hasPhoto == true && !draft.removePhoto)) {
            HorizontalDivider(color = colors.border, thickness = 1.dp)
            ShareRow(Icons.Filled.Delete, stringResource(R.string.my_card_photo_remove), tint = colors.danger, ink = colors.danger, enabled = !busy) {
                staged = null
                draft = draft.copy(removePhoto = card.hasPhoto == true)
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    CardBlock {
        Column(Modifier.padding(vertical = 4.dp)) {
            SwitchRow(stringResource(R.string.my_card_open), draft.on, enabled = !busy) { draft = draft.copy(on = it) }
        }
    }
    Text(
        stringResource(R.string.my_card_open_note), color = colors.muted, fontSize = 12.sp, lineHeight = 17.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
    )
    Spacer(Modifier.height(16.dp))
    card.jowi?.let { j ->
        // the coordinator's second face: its own switch, e-mail and site; the firm and the title on it are the server's
        Text(
            stringResource(R.string.my_card_jowi), color = colors.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
        )
        CardBlock {
            Column(Modifier.padding(vertical = 10.dp)) {
                SwitchRow(stringResource(R.string.my_card_jowi_open), draft.jowiOn, enabled = !busy) { draft = draft.copy(jowiOn = it) }
                CardField(
                    stringResource(R.string.my_card_jowi_email), draft.jowiEmail, 254, enabled = !busy,
                    keyboard = KeyboardType.Email, placeholder = card.email.orEmpty(),
                ) { draft = draft.copy(jowiEmail = it) }
                CardField(
                    stringResource(R.string.my_card_jowi_link), draft.jowiLink, 200, enabled = !busy,
                    keyboard = KeyboardType.Uri, placeholder = j.linkDefault.orEmpty(),
                ) { draft = draft.copy(jowiLink = it) }
            }
        }
        Text(
            listOf(j.titleLine, stringResource(R.string.my_card_jowi_note)).filter { it.isNotEmpty() }.joinToString(" — "),
            color = colors.muted, fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
        )
        Spacer(Modifier.height(16.dp))
    }
    note?.let {
        Text(it, color = colors.danger, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 4.dp))
        Spacer(Modifier.height(10.dp))
    }
    Button(
        onClick = { save() },
        enabled = !busy && draft.changed(card, staged != null),
        colors = ButtonDefaults.buttonColors(containerColor = Kiremit400, contentColor = OnKiremitFill),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (busy) CircularProgressIndicator(strokeWidth = 2.dp, color = OnKiremitFill, modifier = Modifier.size(16.dp))
        else Text(stringResource(R.string.my_card_save), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

/** The new photo, or the one that stands (its address comes only while the card is open). */
@Composable
private fun CardThumb(picked: Bitmap?, address: String?, standing: Boolean) {
    val colors = WorkisTheme.colors
    val loaded by produceState<Bitmap?>(initialValue = null, address, picked) {
        value = if (picked == null && address != null) ImageCache.load(address, maxEdge = 480) else null
    }
    val shown = picked ?: loaded
    if (shown == null && !standing) return
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(colors.canvas).border(1.dp, colors.border, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (shown != null) Image(shown.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(WorkisIcons.Photo, contentDescription = null, tint = colors.faint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun CardField(
    label: String,
    value: String,
    max: Int,
    enabled: Boolean,
    keyboard: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    /** What stands on the card while the field is empty (the server's default), drawn under the empty field. */
    placeholder: String = "",
    onChange: (String) -> Unit,
) {
    val colors = WorkisTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(max)) },
        singleLine = true,
        enabled = enabled,
        label = { Text(label) },
        // the server's default under an empty field, focused or not (iOS's prompt); typing hides it
        supportingText = if (placeholder.isEmpty() || value.isNotEmpty()) null else { { Text(placeholder, color = colors.faint, fontSize = 12.sp) } },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Kiremit500, unfocusedBorderColor = colors.border,
            focusedTextColor = colors.ink, unfocusedTextColor = colors.ink,
            focusedLabelColor = colors.muted, unfocusedLabelColor = colors.muted,
            focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard,
            capitalization = capitalization,
            autoCorrectEnabled = keyboard == KeyboardType.Text,
        ),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val colors = WorkisTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled, colors = SwitchDefaults.colors(checkedTrackColor = colors.blue))
    }
}

@Composable
private fun ShareRow(
    icon: ImageVector,
    label: String,
    tint: Color = Kiremit500,
    ink: Color = WorkisTheme.colors.ink,
    enabled: Boolean = true,
    chevron: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = WorkisTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        if (chevron) Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint)
    }
}

@Composable
private fun CardBlock(content: @Composable () -> Unit) {
    val colors = WorkisTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) { content() }
}
