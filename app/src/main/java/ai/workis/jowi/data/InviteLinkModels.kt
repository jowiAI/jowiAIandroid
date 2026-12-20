package ai.workis.jowi.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import retrofit2.HttpException

/*
 * An invitation reached by its LINK (ledger 188, iOS d153902): a carrier hands its driver's
 * invitation over by WhatsApp — `https://workis.ai/workis/panel/davet/<token>/`. The link opens
 * no session; the person signs in first and the app asks `team/invitations/link/{token}/`.
 * An invitation with no address written on it is not in `mine/` and has no other door.
 */

/** `GET team/invitations/link/{token}/` → `{success, invitation, ownAddress}`. */
@Serializable
data class LinkInvitation(
    val success: Boolean = false,
    /** `mine/`'s row (+ `open`, not read: `ownAddress` already says it). */
    val invitation: MyInvitation? = null,
    /** The account the seat opens for — "" when an address was written on the invitation. */
    val ownAddress: String? = null,
)

object InviteLink {
    private const val UUID = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
    private val bare = Regex("^$UUID$")
    private val inText = Regex("/davet/($UUID)")
    /** The ONLY path the app takes: the invitation itself, never a page under it (`…/sohbet/`, `…/teklif-yukle/`). */
    private val path = Regex("^/workis/panel/davet/($UUID)/?$")

    /**
     * The token inside `…/davet/<token>/` — the link alone or a whole pasted message around it —
     * or a bare token. null = not an invitation link (the app's own sentence; nothing is asked).
     * Lower-cased: Django's `<uuid:>` converter takes lower-case hex only. iOS `WorkisInviteLink.token`.
     */
    fun token(pasted: String): String? {
        val text = pasted.trim()
        if (bare.matches(text)) return text.lowercase()
        return inText.find(text)?.groupValues?.get(1)?.lowercase()
    }

    /** A caught address: ours only when it is `https://workis.ai/workis/panel/davet/<token>/` exactly. */
    fun tokenFromLink(scheme: String?, host: String?, path: String?): String? {
        if (!scheme.equals("https", ignoreCase = true) || !host.equals("workis.ai", ignoreCase = true)) return null
        return this.path.find(path.orEmpty())?.groupValues?.get(1)?.lowercase()
    }
}

/**
 * The link the app caught while nobody could answer it yet (opened before sign-in, or over
 * another screen). In memory, like iOS's `WorkisInviteLinkInbox`: never tied to an account,
 * never written down; `MainScreen` (a session stands there) opens the flow on it and clears it
 * when the flow closes — accepted, refused or left.
 */
object InviteLinkInbox {
    val token = MutableStateFlow<String?>(null)
    fun take(token: String) { this.token.value = token }
}

/** A link door's answer: the value, or the server's sentence (`error`, else the status idiom). */
sealed interface LinkOutcome<out T> {
    data class Ok<T>(val value: T) : LinkOutcome<T>
    data class Refused(val sentence: String, val code: String?) : LinkOutcome<Nothing>
}

suspend fun <T> linkCall(lang: String, call: suspend () -> T): LinkOutcome<T> =
    try {
        LinkOutcome.Ok(call())
    } catch (e: HttpException) {
        // 410 expired · 403 wrong_address · 409 driver_elsewhere | seated · member · 404 — as sent
        refusalBody(e, lang).let { LinkOutcome.Refused(it.sentence, it.code) }
    } catch (e: java.io.IOException) {
        LinkOutcome.Refused(statusMessage(null, lang), null)
    } catch (e: Exception) {
        LinkOutcome.Refused(statusMessage(-1, lang), null)
    }
