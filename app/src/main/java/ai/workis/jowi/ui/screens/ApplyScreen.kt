package ai.workis.jowi.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import ai.workis.jowi.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import ai.workis.jowi.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.workis.jowi.Graph
import ai.workis.jowi.R
import ai.workis.jowi.data.ApplySubmitBody
import ai.workis.jowi.data.applyErrorMessage
import ai.workis.jowi.data.errorCodeFromBody
import ai.workis.jowi.data.statusMessage
import ai.workis.jowi.ui.components.AgreementLoader
import ai.workis.jowi.ui.components.AgreementPaper
import ai.workis.jowi.ui.components.MarkdownText
import ai.workis.jowi.ui.components.OutcomeView
import ai.workis.jowi.ui.components.WorkisMark
import ai.workis.jowi.ui.theme.WorkisIcons
import ai.workis.jowi.ui.theme.Kiremit400
import ai.workis.jowi.ui.theme.Kiremit500
import ai.workis.jowi.ui.theme.OnKiremitFill
import ai.workis.jowi.ui.theme.SuccessGreen
import ai.workis.jowi.ui.theme.WorkisMono
import ai.workis.jowi.ui.theme.WorkisTheme
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.ByteArrayOutputStream

/**
 * Ledger 183: no role is asked. Intro (ADIM 0), then 01 tax certificate · 02 e-mail · 03 agreement
 * and signature. A cargo / courier company is another application — the intro's door turns this
 * wizard into it ([ApplyViewModel.carrier]); the expert's door opens its own form.
 */
enum class ApplyStep { Intro, Tax, Email, Sign, Success }

/** The `role` the application sends: none for a firm, `carrier` for the carrier's application. */
fun applyWireRole(carrier: Boolean): String? = if (carrier) "carrier" else null

/** What the agreement loader reads (`agreement/?role=`): the carrier's text or the firm's. */
fun applyAgreementRole(carrier: Boolean): String = if (carrier) "carrier" else "buyer"

class ApplyViewModel : ViewModel() {
    var step by mutableStateOf(ApplyStep.Intro)
    /** The carrier's application (the intro's door); a firm's application is the default. */
    var carrier by mutableStateOf(false)
    /** The expert door (a person, not a company — own screen, not a wizard step). */
    var showExpert by mutableStateOf(false)

    /** Step-03 paper text: the carrier signs the carrier text, a firm the firm's. */
    val agreement = AgreementLoader(viewModelScope)

    var company by mutableStateOf("")
    var shortName by mutableStateOf("")
    var taxNumber by mutableStateOf("")
    var taxOffice by mutableStateOf("")
    var city by mutableStateOf("")
    var address by mutableStateOf("")
    var entityType by mutableStateOf<String?>(null)
    var confidence by mutableStateOf<Double?>(null)
    var showTaxFields by mutableStateOf(false)

    var email by mutableStateOf("")
    var sector by mutableStateOf("")
    var signerName by mutableStateOf("")
    var agree by mutableStateOf(false)

    var taxFileBytes: ByteArray? = null
    var taxFileName: String? = null
    var taxFileMime: String? = null

    var parsing by mutableStateOf(false)
    var submitting by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var successMessage by mutableStateOf<String?>(null)

    private val lang get() = Graph.language.value

    fun back() {
        error = null
        step = when (step) {
            ApplyStep.Tax -> ApplyStep.Intro
            ApplyStep.Email -> ApplyStep.Tax
            ApplyStep.Sign -> ApplyStep.Email
            else -> step
        }
    }

    /** The intro's carrier door: the same wizard becomes the carrier's application (and back). */
    fun toggleCarrier() {
        carrier = !carrier
        agreement.loadRole(applyAgreementRole(carrier))
    }

    fun start() {
        agreement.loadRole(applyAgreementRole(carrier))
        step = ApplyStep.Tax
    }

    fun parse(bytes: ByteArray, name: String, mime: String) {
        taxFileBytes = bytes; taxFileName = name; taxFileMime = mime
        parsing = true
        error = null
        viewModelScope.launch {
            try {
                val part = MultipartBody.Part.createFormData(
                    "file", name, bytes.toRequestBody(mime.toMediaType()),
                )
                val r = Graph.api.applyParse(part)
                if (r.success && r.data != null) {
                    company = r.data.company_name ?: company
                    shortName = r.data.short_name ?: shortName
                    taxNumber = r.data.tax_number ?: taxNumber
                    taxOffice = r.data.tax_office ?: taxOffice
                    address = r.data.business_address ?: address
                    city = r.data.city ?: city
                    entityType = r.data.entity_type ?: entityType
                    confidence = r.confidence
                } else {
                    // never a dead end — surface the message, keep the manual path
                    error = applyErrorMessage(r.error, lang)
                }
            } catch (e: HttpException) {
                error = applyErrorMessage(errorCodeFromBody(e), lang)
            } catch (e: Exception) {
                error = statusMessage(null, lang)
            }
            showTaxFields = true
            parsing = false
        }
    }

    fun submit() {
        if (submitting) return
        submitting = true
        error = null
        viewModelScope.launch {
            try {
                val body = ApplySubmitBody(
                    role = applyWireRole(carrier),
                    company = company.trim(),
                    email = email.trim(),
                    agree = true,
                    signerName = signerName.trim(),
                    taxNumber = taxNumber.ifBlank { null },
                    taxOffice = taxOffice.ifBlank { null },
                    entityType = entityType,
                    address = address.ifBlank { null },
                    city = city.ifBlank { null },
                    sector = sector.ifBlank { null },
                    lang = lang,
                    shortName = shortName.ifBlank { null },
                    confidence = confidence,
                )
                val file = taxFileBytes
                val r = if (file != null) {
                    val fields = buildMap<String, RequestBody> {
                        fun putText(k: String, v: String?) {
                            if (!v.isNullOrBlank()) put(k, v.toRequestBody("text/plain".toMediaType()))
                        }
                        putText("role", body.role); putText("company", body.company)
                        putText("email", body.email); putText("agree", "true")
                        putText("signerName", body.signerName)
                        putText("taxNumber", body.taxNumber); putText("taxOffice", body.taxOffice)
                        putText("entityType", body.entityType); putText("address", body.address)
                        putText("city", body.city); putText("sector", body.sector)
                        putText("lang", body.lang); putText("shortName", body.shortName)
                        body.confidence?.let { putText("confidence", it.toString()) }
                    }
                    val part = MultipartBody.Part.createFormData(
                        "taxFile", taxFileName ?: "tax.jpg",
                        file.toRequestBody((taxFileMime ?: "image/jpeg").toMediaType()),
                    )
                    Graph.api.applySubmitWithFile(fields, part)
                } else {
                    Graph.api.applySubmit(body)
                }
                if (r.success) {
                    successMessage = r.message
                    step = ApplyStep.Success
                } else {
                    error = applyErrorMessage(r.error, lang)
                }
            } catch (e: HttpException) {
                error = applyErrorMessage(errorCodeFromBody(e), lang)
            } catch (e: Exception) {
                error = statusMessage(null, lang)
            }
            submitting = false
        }
    }
}

private const val MAX_FILE_BYTES = 5 * 1024 * 1024

/** Camera/gallery picks re-encode (long edge ≤2000 px, JPEG 0.8); PDFs gate at 5 MB. */
private fun prepareFile(bytes: ByteArray, mime: String): Triple<ByteArray, String, String>? {
    if (mime == "application/pdf") {
        return if (bytes.size <= MAX_FILE_BYTES) Triple(bytes, "tax.pdf", mime) else null
    }
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val longEdge = maxOf(bitmap.width, bitmap.height)
    val scaled = if (longEdge > 2000) {
        val f = 2000f / longEdge
        Bitmap.createScaledBitmap(
            bitmap, (bitmap.width * f).toInt(), (bitmap.height * f).toInt(), true,
        )
    } else bitmap
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
    val jpeg = out.toByteArray()
    return if (jpeg.size <= MAX_FILE_BYTES) Triple(jpeg, "tax.jpg", "image/jpeg") else null
}

@Composable
fun ApplyScreen(onClose: () -> Unit, prefillEmail: String? = null, vm: ApplyViewModel = viewModel()) {
    val colors = WorkisTheme.colors
    val context = LocalContext.current

    // The form opens with the address already known — the login door's (an unknown
    // address at sign-in, ledger 56) or the signed-in one (ledger 55) — like the web's
    // /basvuru/?e=. Only an empty field is filled; what the person typed stays.
    LaunchedEffect(prefillEmail) {
        if (vm.email.isBlank()) (prefillEmail ?: Graph.auth.email())?.let { vm.email = it.trim().lowercase() }
    }

    if (vm.showExpert) {
        ExpertApplyScreen(onClose = { vm.showExpert = false })
        return
    }
    // ledger 188: a signed-in person whose firm sent a link (a carrier's driver) needs no form;
    // the wizard is also reached from the login without a session — then there is no door
    val signedIn by Graph.auth.isAuthenticated.collectAsState()
    var showInviteLink by rememberSaveable { mutableStateOf(false) }
    if (showInviteLink) {
        // the seat exists from the yes on: the form leaves, the caller re-reads `company/`
        ai.workis.jowi.ui.screens.partner.InviteLinkFlow(
            onClose = { showInviteLink = false },
            onAccepted = { showInviteLink = false; onClose() },
        )
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "image/jpeg"
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
        val prepared = prepareFile(bytes, mime)
        if (prepared == null) {
            vm.error = applyErrorMessage("bad_file", Graph.language.value)
        } else {
            vm.parse(prepared.first, prepared.second, prepared.third)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
            .imePadding(),
    ) {
        Spacer(Modifier.height(16.dp))
        // header pattern: back-circle top-left
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (vm.step == ApplyStep.Intro || vm.step == ApplyStep.Success) onClose() else vm.back() },
                modifier = Modifier
                    .size(40.dp)
                    .background(colors.surface, CircleShape)
                    .border(1.dp, colors.border, CircleShape),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = colors.ink,
                )
            }
            Spacer(Modifier.weight(1f))
            stepLabel(vm.step)?.let {
                Text(
                    stringResource(it),
                    fontFamily = WorkisMono,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    color = colors.muted,
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            when (vm.step) {
                ApplyStep.Intro -> IntroStep(vm, onInviteLink = if (signedIn) ({ showInviteLink = true }) else null)
                    ApplyStep.Tax -> TaxStep(vm) { picker.launch(arrayOf("application/pdf", "image/*")) }
                ApplyStep.Email -> EmailStep(vm)
                ApplyStep.Sign -> SignStep(vm)
                ApplyStep.Success -> SuccessStep(vm, onClose)
            }

            vm.error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = colors.danger, fontSize = 13.sp)
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

private fun stepLabel(step: ApplyStep): Int? = when (step) {
    ApplyStep.Tax -> R.string.apply_tl1t
    ApplyStep.Email -> R.string.apply_tl2t
    ApplyStep.Sign -> R.string.apply_tl3t
    else -> null
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean, loading: Boolean = false, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        colors = ButtonDefaults.buttonColors(
            containerColor = Kiremit400,
            contentColor = OnKiremitFill,
        ),
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = OnKiremitFill)
        } else {
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun applyFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Kiremit500,
    unfocusedBorderColor = WorkisTheme.colors.border,
    focusedTextColor = WorkisTheme.colors.ink,
    unfocusedTextColor = WorkisTheme.colors.ink,
    cursorColor = WorkisTheme.colors.blue,
)

@Composable
/** Placeholder only (iOS parity): a resting M3 label inside the field read like a prefilled value. */
private fun ApplyField(value: String, onChange: (String) -> Unit, hintRes: Int, minLines: Int = 1) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(stringResource(hintRes), color = WorkisTheme.colors.faint) },
        singleLine = minLines == 1,
        minLines = minLines,
        shape = RoundedCornerShape(20.dp),
        colors = applyFieldColors(),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    )
}

@Composable
private fun IntroStep(vm: ApplyViewModel, onInviteLink: (() -> Unit)? = null) {
    val colors = WorkisTheme.colors
    Spacer(Modifier.height(24.dp))
    WorkisMark(size = 30)
    Spacer(Modifier.height(20.dp))
    Text(
        stringResource(R.string.apply_title),
        style = MaterialTheme.typography.headlineMedium,
        color = colors.ink,
    )
    Spacer(Modifier.height(12.dp))
    Text(stringResource(R.string.apply_intro_sub), color = colors.muted, fontSize = 15.sp, lineHeight = 22.sp)
    Spacer(Modifier.height(24.dp))
    // the three steps, as the web's side panel draws them
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TimelineRow(R.string.apply_tl1t, R.string.tl2s)
        TimelineRow(R.string.apply_tl2t, R.string.tl3s)
        TimelineRow(R.string.apply_tl3t, R.string.tl4s)
    }
    Spacer(Modifier.height(18.dp))
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Text("/", fontFamily = WorkisMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.faint)
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(if (vm.carrier) R.string.apply_note_carrier else R.string.apply_note),
            color = colors.muted, fontSize = 14.sp, lineHeight = 20.sp,
        )
    }
    Spacer(Modifier.height(18.dp))
    // Two other doors, drawn as doors (dashed, neutral): the carrier's application is this
    // wizard with the carrier's agreement (and back again); the expert's is its own form.
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DoorCard(
            icon = if (vm.carrier) WorkisIcons.Building else WorkisIcons.Truck,
            title = stringResource(if (vm.carrier) R.string.apply_company_door else R.string.apply_carrier_door),
            sub = stringResource(if (vm.carrier) R.string.apply_company_door_sub else R.string.apply_carrier_door_sub),
            onClick = vm::toggleCarrier,
        )
        DoorCard(
            icon = WorkisIcons.GraduationCap,
            title = stringResource(R.string.expert_card_title),
            sub = stringResource(R.string.expert_card_sub),
            onClick = { vm.showExpert = true },
        )
        onInviteLink?.let {
            DoorCard(
                icon = WorkisIcons.Link,
                title = stringResource(R.string.invite_link_door),
                sub = stringResource(R.string.invite_link_door_sub),
                onClick = it,
            )
        }
    }
    Spacer(Modifier.height(24.dp))
    PrimaryButton(stringResource(R.string.next), enabled = true) { vm.start() }
}

@Composable
private fun TimelineRow(titleRes: Int, subRes: Int) {
    val colors = WorkisTheme.colors
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(7.dp)
                .background(colors.faint.copy(alpha = 0.6f), CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                stringResource(titleRes),
                fontFamily = WorkisMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                letterSpacing = 1.5.sp, color = colors.ink,
            )
            Spacer(Modifier.height(3.dp))
            Text(stringResource(subRes), color = colors.muted, fontSize = 14.sp)
        }
    }
}

/**
 * A different KIND of door: a DASHED neutral border and its own icon — never a coloured border
 * (that means "selected"), icon muted, chevron faint (ledger 183, iOS `doorCard`).
 */
@Composable
private fun DoorCard(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val colors = WorkisTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val dash = colors.faint
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = dash,
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                    ),
                )
            }
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.muted, modifier = Modifier.size(20.dp).padding(top = 1.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.height(4.dp))
            Text(sub, color = colors.muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.faint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun TaxStep(vm: ApplyViewModel, onPick: () -> Unit) {
    val colors = WorkisTheme.colors
    if (vm.parsing) {
        Spacer(Modifier.height(60.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            WorkisMark(size = 26, breathing = true)
        }
        return
    }
    if (!vm.showTaxFields) {
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.apply_pick_sub), color = colors.muted, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        PrimaryButton(stringResource(R.string.apply_pick_file), enabled = true, onClick = onPick)
        TextButton(
            onClick = { vm.showTaxFields = true },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.apply_manual), color = colors.accentText, fontSize = 14.sp) }
    } else {
        ApplyField(vm.company, { vm.company = it }, R.string.f_company)
        ApplyField(vm.shortName, { vm.shortName = it }, R.string.f_short_name)
        ApplyField(vm.taxNumber, { vm.taxNumber = it }, R.string.f_tax_number)
        ApplyField(vm.taxOffice, { vm.taxOffice = it }, R.string.f_tax_office)
        ApplyField(vm.city, { vm.city = it }, R.string.f_city)
        ApplyField(vm.address, { vm.address = it }, R.string.f_address, minLines = 2)
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            stringResource(R.string.next),
            enabled = vm.company.isNotBlank(),
        ) { vm.error = null; vm.step = ApplyStep.Email }
        TextButton(onClick = onPick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.apply_pick_file), color = colors.accentText, fontSize = 13.sp)
        }
    }
}

@Composable
private fun EmailStep(vm: ApplyViewModel) {
    ApplyField(vm.email, { vm.email = it }, R.string.email_placeholder)
    ApplyField(vm.sector, { vm.sector = it }, R.string.apply_sector_hint)
    Spacer(Modifier.height(12.dp))
    PrimaryButton(
        stringResource(R.string.next),
        enabled = vm.email.contains("@"),
    ) { vm.error = null; vm.step = ApplyStep.Sign }
}

@Composable
private fun SignStep(vm: ApplyViewModel) {
    val colors = WorkisTheme.colors
    LaunchedEffect(vm.carrier) { vm.agreement.loadRole(applyAgreementRole(vm.carrier)) }

    Text(
        stringResource(R.string.apply_step4_sub),
        color = colors.muted, fontSize = 14.sp, lineHeight = 20.sp,
    )
    Spacer(Modifier.height(12.dp))
    // Which text is shown comes from ?role= — a carrier signs the carrier PDF.
    AgreementPaper(
        loader = vm.agreement,
        signerName = vm.signerName,
        onSignerChange = { vm.signerName = it },
    )
    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.Top) {
        Checkbox(
            checked = vm.agree,
            onCheckedChange = { vm.agree = it },
            colors = CheckboxDefaults.colors(
                checkedColor = Kiremit500,
                checkmarkColor = OnKiremitFill,
            ),
        )
        // markdown links (agreement page, privacy, PDF) open in-app; a carrier
        // consents to the carrier agreement, not the supplier's
        MarkdownText(
            stringResource(if (vm.carrier) R.string.apply_agree_carrier else R.string.apply_agree),
            color = colors.muted, fontSize = 13.sp, lineHeight = 19.sp,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
    Spacer(Modifier.height(16.dp))
    PrimaryButton(
        stringResource(R.string.apply_submit),
        enabled = vm.agree && vm.signerName.isNotBlank(),
        loading = vm.submitting,
    ) { vm.submit() }
}

@Composable
private fun SuccessStep(vm: ApplyViewModel, onClose: () -> Unit) {
    OutcomeView(
        title = stringResource(R.string.apply_sent_title),
        message = vm.successMessage ?: stringResource(R.string.apply_sent),
        actionTitle = stringResource(R.string.done),
        onAction = onClose,
    )
}
