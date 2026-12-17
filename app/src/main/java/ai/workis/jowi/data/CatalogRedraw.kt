package ai.workis.jowi.data

// The live catalogue redraws what an act touched (ledger 178; Django docs/ios_notes/
// 2026-11-27_canli_katalog_yerinde_guncelleme.md, catalog_seat.py `_tr_key` / `_band_key` /
// `live_bands_for`). Pure functions — no Compose, no network — so the order can be checked alone.

object CatalogRedraw {
    /** `bands/?products=` takes at most this many ids a call (`LIVE_REDRAW_LIMIT`). */
    const val PRODUCTS_LIMIT = 60

    /** The server's `_TR_ALPHA`: a letter's place; every other character keeps its code point, so digits and
     *  signs come before every letter ("24VDC" before "Alarm"). */
    private const val ALPHA = "abcçdefgğhıijklmnoöprsştuüvwxyzq"

    /** `_tr_key`: I → ı, İ → i before lowering, whitespace runs folded to one space, then letter places. */
    fun turkishKey(s: String?): IntArray {
        val lowered = s.orEmpty().replace("I", "ı").replace("İ", "i").lowercase(java.util.Locale.ROOT)
        val words = ArrayList<String>()
        val w = StringBuilder()
        for (c in lowered) {
            if (c.isWhitespace()) { if (w.isNotEmpty()) { words += w.toString(); w.setLength(0) } }
            else w.append(c)
        }
        if (w.isNotEmpty()) words += w.toString()
        val folded = words.joinToString(" ")
        val out = ArrayList<Int>(folded.length)
        var i = 0
        while (i < folded.length) {
            val cp = folded.codePointAt(i)
            val at = if (Character.charCount(cp) == 1) ALPHA.indexOf(cp.toChar()) else -1
            out += if (at >= 0) 1000 + at else cp
            i += Character.charCount(cp)
        }
        return out.toIntArray()
    }

    /**
     * `_band_key`: sector › group › sub-group › family for a band in a Workis group; the catalogue's own heading
     * (`mainGroup` ≠ `group`, a product still in Genel) after every group, by heading and family. A sub-group
     * follows its parent's letters behind a -1 separator (the server appends a tuple there — the latent error
     * iOS reported; the separator orders it the way it means).
     */
    fun treeKey(b: CatalogBand): List<IntArray> {
        if (b.mainGroup.orEmpty() != b.group.orEmpty()) return listOf(intArrayOf(1), turkishKey(b.group), IntArray(0), turkishKey(b.family))
        val parent = b.mainParent.orEmpty()
        val group = if (parent.isEmpty()) turkishKey(b.group) else turkishKey(parent) + intArrayOf(-1) + turkishKey(b.group)
        return listOf(intArrayOf(0), turkishKey(b.mainSector), group, turkishKey(b.family))
    }

    private fun lexLess(a: IntArray, b: IntArray): Boolean {
        for (i in 0 until minOf(a.size, b.size)) if (a[i] != b[i]) return a[i] < b[i]
        return a.size < b.size
    }

    fun comesBefore(a: List<IntArray>, b: List<IntArray>): Boolean {
        for (i in 0 until minOf(a.size, b.size)) if (!a[i].contentEquals(b[i])) return lexLess(a[i], b[i])
        return a.size < b.size
    }

    /** The tree order as a comparator (a stable sort with it equals the server's order). */
    val treeOrder: Comparator<CatalogBand> = Comparator { x, y ->
        val a = treeKey(x); val b = treeKey(y)
        when { comesBefore(a, b) -> -1; comesBefore(b, a) -> 1; else -> 0 }
    }

    /**
     * The touched bands' product ids split into calls of at most [limit]: a band's products are NEVER split over
     * two calls (the answer counts only the products asked for). null = read whole instead — nothing to ask, or
     * one band holds more than [limit] products.
     */
    fun redrawParts(touched: List<CatalogBand>, limit: Int = PRODUCTS_LIMIT): List<List<String>>? {
        val parts = mutableListOf(mutableListOf<String>())
        for (ids in touched.map { it.productIds }) {
            val fresh = ids.filter { id -> parts.none { id in it } }
            if (parts.last().size + fresh.size > limit) parts += mutableListOf<String>()
            parts.last() += fresh
        }
        if (parts.first().isEmpty() || parts.any { it.size > limit }) return null
        return parts
    }

    /**
     * The list after a redraw: a band in [old] (by `uid`) that came back under the same (group, family) keeps its
     * place and its `uid`; one that did not come back goes; a new one enters at its place in the tree. null = a
     * band of the answer has the (group, family) of a band that was NOT asked for (it would fold into it — only a
     * full read counts that), or the answer names one pair twice.
     */
    fun settled(bands: List<CatalogBand>, old: Set<Long>, got: List<CatalogBand>): List<CatalogBand>? {
        val fresh = LinkedHashMap<String, CatalogBand>()
        for (g in got) if (g.key !in fresh) fresh[g.key] = g
        if (fresh.size != got.size) return null
        val out = ArrayList<CatalogBand>(bands.size + got.size)
        for (b in bands) {
            if (b.uid !in old) {
                if (b.key in fresh) return null
                out += b
                continue
            }
            fresh.remove(b.key)?.let { out += it.copy(uid = b.uid) }
        }
        for (n in got) {
            if (n.key !in fresh) continue
            val k = treeKey(n)
            val at = out.indexOfFirst { comesBefore(k, treeKey(it)) }
            if (at < 0) out += n else out.add(at, n)
        }
        return out
    }
}
