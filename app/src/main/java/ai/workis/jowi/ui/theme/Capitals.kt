package ai.workis.jowi.ui.theme

import ai.workis.jowi.Graph
import java.util.Locale

/**
 * A label set in capitals, in the APP's language (ledger 235): Turkish rules for `tr` ("Sipariş" → "SİPARİŞ",
 * never "SIPARIŞ"), plain rules for `en`. Every word the app capitalises goes through here; a plain
 * `uppercase()` is only for codes (a language code, an IBAN, a typed pickup code, a server key).
 */
fun String.capitals(): String = capitals(Graph.language.value)

/** The rule apart from the app's state. */
fun String.capitals(lang: String): String = uppercase(Locale.forLanguageTag(if (lang == "en") "en" else lang))
