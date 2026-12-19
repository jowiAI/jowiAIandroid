package ai.workis.jowi.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The electronic business card of the coordinator and the field lead (ledger 180, iOS 82beac4;
 * Django `docs/ios_notes/2026-12-17_kartvizit.md`, rule `workis/services/my_card.py`, door
 * `GET|POST workis/me/card/`). The card itself is a public web page (`/kart/<token>/`); the app
 * shares its address and edits what it says. `title` and `region` come from the account.
 * While `on` is false `url`, `message`, `whatsappUrl` and `photoUrl` are empty.
 */
@Serializable
data class MyCard(
    val name: String? = null,
    val title: String? = null,
    val region: String? = null,
    val phone: String? = null,
    val phoneSaid: String? = null,
    val whatsapp: Boolean? = null,
    val email: String? = null,
    /** Relative (`/kart/<token>/foto/?v=…`) — the `v` changes with every new photo. */
    val photoUrl: String? = null,
    val hasPhoto: Boolean? = null,
    val on: Boolean? = null,
    val url: String? = null,
    val message: String? = null,
    val whatsappUrl: String? = null,
    /**
     * The coordinator's second face (ledger 185, Django note `2026-12-18_jowi_karti.md`): the same card
     * in Jowi's name at its own address, with its own switch. Null for everybody else.
     */
    val jowi: MyCardJowi? = null,
) {
    val isOn: Boolean get() = on == true && !url.isNullOrEmpty()

    /** The faces that are on, Workis first. Empty = the card is off. */
    val faces: List<MyCardFace>
        get() = buildList {
            if (isOn) add(MyCardFace(MyCardFace.WORKIS, titleLine, url.orEmpty(), message.orEmpty(), whatsappUrl.orEmpty()))
            jowi?.takeIf { it.isOn }?.let { j ->
                add(MyCardFace(MyCardFace.JOWI, j.titleLine, j.url.orEmpty(), j.message.orEmpty(), j.whatsappUrl.orEmpty()))
            }
        }

    /** "title · region", the empty ones left out. */
    val titleLine: String get() = listOfNotNull(title, region).filter { it.isNotBlank() }.joinToString(" · ")

    /**
     * The photo's absolute address — only a path on the Workis host is joined (the shared client
     * puts the session token on every request, so nothing is fetched from another host).
     */
    val photoAddress: String?
        get() {
            val p = photoUrl?.trim().orEmpty()
            return when {
                p.startsWith("/") && !p.startsWith("//") -> WORKIS_ORIGIN + p
                p.startsWith("$WORKIS_ORIGIN/") -> p
                else -> null
            }
        }

    companion object {
        /** The seats that have a card, by `workis.console.seat`; the server has the last word (403 `no_card`). */
        fun offered(seat: String?): Boolean = seat == "coordinator" || seat == "lead"
    }
}

/**
 * `card.jowi`. `company` and `title` are the server's, printed as sent. `email` "" = the Workis card's
 * address shows; `link` "" = `linkDefault`. `url`, `message`, `whatsappUrl` are empty while it is off.
 */
@Serializable
data class MyCardJowi(
    val on: Boolean? = null,
    val company: String? = null,
    val title: String? = null,
    val email: String? = null,
    val link: String? = null,
    val linkDefault: String? = null,
    val url: String? = null,
    val message: String? = null,
    val whatsappUrl: String? = null,
) {
    val isOn: Boolean get() = on == true && !url.isNullOrEmpty()

    /** "title · company", the empty ones left out. */
    val titleLine: String get() = listOfNotNull(title, company).filter { it.isNotBlank() }.joinToString(" · ")
}

/** One face of the card as the sharing screen draws it (`id` = [WORKIS] | [JOWI]). */
data class MyCardFace(val id: String, val line: String, val url: String, val message: String, val whatsappUrl: String) {
    companion object {
        const val WORKIS = "workis"
        const val JOWI = "jowi"
    }
}

@Serializable
data class MyCardReply(val success: Boolean? = null, val card: MyCard? = null, val error: String? = null)

/**
 * The edit form. Only what was changed is sent — a field that is not sent stays as it is on the
 * server. The phone starts as the server says it (`phoneSaid`); left untouched it is not sent.
 */
data class MyCardDraft(
    val name: String,
    val phone: String,
    val whatsapp: Boolean,
    val email: String,
    val on: Boolean,
    val jowiOn: Boolean = false,
    val jowiEmail: String = "",
    val jowiLink: String = "",
    val removePhoto: Boolean = false,
) {
    /** The changed fields; `removePhoto` only when no new photo goes with them (a new one replaces the old). */
    fun fields(against: MyCard, withPhoto: Boolean): Map<String, Any> {
        val was = of(against)
        return buildMap {
            if (name != was.name) put("name", name)
            if (phone != was.phone) put("phone", phone)
            if (whatsapp != was.whatsapp) put("whatsapp", whatsapp)
            if (email != was.email) put("email", email)
            if (on != was.on) put("on", on)
            if (against.jowi != null) { // the three Jowi fields exist only on the coordinator's card
                if (jowiOn != was.jowiOn) put("jowiOn", jowiOn)
                if (jowiEmail != was.jowiEmail) put("jowiEmail", jowiEmail)
                if (jowiLink != was.jowiLink) put("jowiLink", jowiLink)
            }
            if (removePhoto && !withPhoto) put("removePhoto", true)
        }
    }

    fun changed(against: MyCard, withPhoto: Boolean): Boolean = withPhoto || fields(against, false).isNotEmpty()

    companion object {
        fun of(c: MyCard) = MyCardDraft(
            name = c.name.orEmpty(),
            phone = c.phoneSaid ?: c.phone.orEmpty(),
            whatsapp = c.whatsapp ?: true,
            email = c.email.orEmpty(),
            on = c.on == true,
            jowiOn = c.jowi?.on == true,
            jowiEmail = c.jowi?.email.orEmpty(),
            jowiLink = c.jowi?.link.orEmpty(),
        )
    }
}

/** The JSON body of a save without a photo. */
fun Map<String, Any>.asCardJson(): JsonObject = JsonObject(mapValues { (_, v) ->
    when (v) {
        is Boolean -> JsonPrimitive(v)
        else -> JsonPrimitive(v.toString())
    }
})
