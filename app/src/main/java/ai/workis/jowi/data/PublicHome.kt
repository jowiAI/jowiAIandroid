package ai.workis.jowi.data

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * `GET /workis/public/home/?lang=` (no token, Django 2026-10-14): the homepage's five
 * cards and the twelve-page "Nasıl çalışır?" story, in one language. Static content —
 * every word is the server's; nothing here goes into string resources.
 */
@Serializable
data class PublicHome(
    val success: Boolean = false,
    val lang: String? = null,
    val intro: String? = null,
    val cards: List<PublicCard> = emptyList(),
    val story: PublicStory? = null,
    /**
     * Workis's own social accounts (ledger 186, Django `content.SOCIAL`), the same in every language.
     * Kept RAW so an odd value or row never sinks the page — read through [PublicSocial.drawn].
     */
    val social: JsonElement? = null,
)

/** One social account as sent: `id` names the mark, `name` the accessibility label, `url` the address. */
data class PublicSocial(val id: String, val name: String?, val url: String) {
    companion object {
        /** The marks the app carries (the web's `_social.html` outlines, `SocialMarks.kt`). */
        val marks: Set<String> = setOf("linkedin", "youtube", "x", "instagram", "facebook")

        /**
         * What is drawn, in the server's order: rows with a known `id` and an `https://` `url`.
         * Anything else — no list, not a list, a row that is not an object, a missing id or url,
         * an unknown id, another scheme — is skipped without a word.
         */
        fun drawn(raw: JsonElement?): List<PublicSocial> {
            val rows = raw as? JsonArray ?: return emptyList()
            return rows.mapNotNull { row ->
                val o = row as? JsonObject ?: return@mapNotNull null
                val id = o.str("id") ?: return@mapNotNull null
                val url = o.str("url") ?: return@mapNotNull null
                if (id !in marks || !url.startsWith("https://")) return@mapNotNull null
                PublicSocial(id, o.str("name"), url)
            }
        }

        private fun JsonObject.str(key: String): String? =
            (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
    }
}

/** One homepage card — web order what · where · who · how · why; `how` opens the story. */
@Serializable
data class PublicCard(
    val id: String = "",
    val title: String = "",
    /** The one-word label of the chip row once something has been asked. */
    val short: String = "",
    val description: String = "",
    /** The sentence Jowi answers when the card is pressed. */
    val question: String = "",
)

@Serializable
data class PublicStory(
    val steps: List<PublicStoryStep> = emptyList(),
    val pages: List<PublicStoryPage> = emptyList(),
)

@Serializable
data class PublicStoryStep(val n: Int = 0, val label: String = "")

@Serializable
data class PublicStoryPage(
    val id: String = "",
    /** "1", "1–2", "9+", "→" — a place on the nine-step spine. */
    val step: String = "",
    /** live | partly | planned */
    val status: String = "live",
    val stepLabel: String = "",
    val feature: String = "",
    val hook: String = "",
    val what: String = "",
    /** A sample line in Jowi's voice — an illustration, never a fact. */
    val jowi: String = "",
    val screenTitle: String = "",
    /** Absolute, or null = draw nothing (the drawn stand-ins are web-only). */
    val frameUrl: String? = null,
)

/** Loads the public home per language; the last good answer is kept and drawn offline. */
class PublicHomeStore(private val api: WorkisApi, private val prefs: SharedPreferences) {
    private val _social = MutableStateFlow<List<PublicSocial>?>(null)

    /** The social marks of the last answer read (fresh or kept); null = nothing read yet. */
    val social: StateFlow<List<PublicSocial>?> = _social

    /** True once a fresh answer arrived in this process — the marks then never ask again. */
    @Volatile var freshRead = false
        private set

    /** The kept copy only, no network — seeds the marks (login, Hesap) before or without a read. */
    fun kept(lang: String): PublicHome? = prefs.getString("workis_public_home_$lang", null)?.let {
        runCatching { WorkisJson.decodeFromString(PublicHome.serializer(), it) }.getOrNull()
    }

    /** Seeds [social] from the kept copy when nothing has been read yet. */
    fun seedSocial(lang: String) {
        if (_social.value == null) kept(lang)?.let { _social.value = PublicSocial.drawn(it.social) }
    }

    suspend fun publicHome(lang: String): PublicHome? = load(lang)?.also { _social.value = PublicSocial.drawn(it.social) }

    private suspend fun load(lang: String): PublicHome? {
        val key = "workis_public_home_$lang"
        val fresh = try {
            api.publicHome(lang)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (fresh != null && fresh.success) {
            runCatching { prefs.edit().putString(key, WorkisJson.encodeToString(PublicHome.serializer(), fresh)).apply() }
            freshRead = true
            return fresh
        }
        return kept(lang)
    }
}
