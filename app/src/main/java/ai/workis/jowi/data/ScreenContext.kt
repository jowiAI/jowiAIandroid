package ai.workis.jowi.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * One control the screen draws. A bare label borrows the look of the same
 * label on the web screen map; a declared `style` wins over it, which is how
 * an app screen that differs from the web says so (Django fix 2026-09-17 —
 * without the look, "the orange button at the top right" matched nothing).
 * Unknown styles are dropped server-side, never guessed.
 */
@Serializable
data class VisibleItem(val label: String, val style: String? = null, val icon: String? = null)

/** primary · secondary · glass · outline · destructive · chip — the six the API takes. */
object VisStyle {
    const val PRIMARY = "primary"
    const val SECONDARY = "secondary"
    const val GLASS = "glass"
    const val OUTLINE = "outline"
    const val DESTRUCTIVE = "destructive"
    const val CHIP = "chip"
}

/** A bare label: the web screen map supplies the look. */
fun vis(label: String) = VisibleItem(label)

/** A label whose look on this screen is ours to declare. */
fun vis(label: String, style: String) = VisibleItem(label, style)

/**
 * Where the user is, for Jowi (Django `WORKIS_PARTNER_API` "Ask Jowi — where
 * the user is", 2026-09-17). Jowi lives in its own tab, so the screens Jowi
 * knows write themselves here on appear — the screen id, what is open on it,
 * and the labels the APP draws — and the Jowi tab sends the last snapshot
 * with every question. Tab roots clear it, so a stale screen never rides
 * along. Nothing is read from a URL.
 */
object ScreenContext {
    data class Snapshot(
        /** seller.products · seller.product_preview · seller.product · seller.settings · seller.company */
        val screen: String,
        /** ≤ 8 short keys: {tab} on products, {product, brand, notices[], web[]} on a product. */
        val state: JsonObject?,
        /** ≤ 60 controls, as drawn — label plus the look where it differs from the web. */
        val visible: List<VisibleItem>,
        /** Concierge: the seller whose catalogue is open (console seats). */
        val seller: String? = null,
        /**
         * What the READER calls the screen (ledger 246) — the Jowi tab prints it as the ask's scope
         * ("Teklif istekleri | Genel"). null = no scope shown. Never sent.
         */
        val title: String? = null,
    )

    @Volatile
    var current: Snapshot? = null
        private set

    /**
     * Which PAGE the asker came from — `lists` · `quotes` · `orders`; the server
     * picks its snapshot by it. It was hard-coded to "lists", so a seller asking
     * from Teklifler was answered from the buyer's lists (live run 2026-09-19).
     */
    @Volatile
    var page: String? = null
        private set

    /**
     * The purchase list open on screen, if any — sent as `ctxList` when the
     * asker keeps the scope on that list, so "bu listede kaç kalem var?" is
     * answered from THAT list (the web's list page does the same).
     */
    @Volatile
    var openListId: String? = null
        private set
    @Volatile
    var openListTitle: String? = null
        private set
    /** The open list is still a DRAFT — Jowi's picks may join it (`listId`, 2026-10-02). */
    @Volatile
    var openListDraft: Boolean = false
        private set

    /** A page without a list open: Listeler, Teklifler, Siparişler. */
    fun setPage(page: String) {
        this.page = page; openListId = null; openListTitle = null; openListDraft = false
        // a trade screen's snapshot (ledgers 239 / 245) never rides along from another page; those screens write theirs after this
        dropTrade()
    }

    /** A trade screen's snapshot stands only while that screen is the one on screen. */
    private fun dropTrade() { if (current?.screen in TradeScreenLabels.ALL) current = null }

    /** The list detail: its page is `lists` and the list rides as the scope. */
    fun openList(id: String, title: String?, draft: Boolean = false) {
        // another list's (or Listeler's) snapshot never stands for this one; the list page writes its own once it is read
        if (id != openListId) dropTrade()
        page = "lists"; openListId = id; openListTitle = title?.takeIf { it.isNotEmpty() }; openListDraft = draft
    }

    /** The list left the screen (closed inside the Jowi tab): the page stays, the scope goes. */
    fun closeList() {
        openListId = null; openListTitle = null; openListDraft = false
        if (current?.screen == TradeScreenLabels.LIST_DETAIL) current = null
    }

    fun set(screen: String, state: JsonObject? = null, visible: List<VisibleItem>, seller: String? = null, title: String? = null) {
        val labels = visible.map { it.copy(label = it.label.trim()) }
            .filter { it.label.isNotEmpty() }
            .distinctBy { it.label }
            .take(60)
        current = Snapshot(screen, state?.takeIf { it.isNotEmpty() }, labels, seller?.takeIf { it.isNotEmpty() }, title?.takeIf { it.isNotEmpty() })
    }

    fun clear() { current = null; page = null; openListId = null; openListTitle = null; openListDraft = false }
}

/**
 * A sheet's own door to Jowi (ledger 252): a sheet that covers the bottom bar cannot be asked about, so it
 * closes itself and bumps `open` — MainScreen switches to the Jowi tab, which reads its scope again (the
 * sheet's snapshot is still the last one written). `reachable` = the bar has a Jowi tab; no tab, no door.
 */
object JowiDoor {
    val open = kotlinx.coroutines.flow.MutableStateFlow(0)
    val reachable = kotlinx.coroutines.flow.MutableStateFlow(false)
    fun ask() { open.value += 1 }

    /**
     * "İtiraz et" under a selling suspension (ledger 316): `draft` = the words that stand in Jowi's field (the app never
     * sends them); `objecting` = the draft's opening while an objection is being written.
     */
    var draft: String? = null
    var objecting: String? = null

    fun object_(words: String) { draft = words; objecting = words; ask() }

    fun takeDraft(): String? = draft.also { draft = null }

    /** The NEXT ask drops the mark either way; it says `ctxObject` only while the question still opens with the draft's words. */
    fun takeObjection(q: String): Boolean? {
        val opening = objecting ?: return null
        objecting = null
        return if (q.startsWith(opening.trim())) true else null
    }
}
