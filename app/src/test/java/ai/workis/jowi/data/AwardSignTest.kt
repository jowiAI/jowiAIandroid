package ai.workis.jowi.data

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Ledger 204 (iOS b700cb8): the seller's standard terms seed an untouched quote form; a request asked of one seller says so. */
class AwardSignTest {
    private fun page(json: String) = WorkisJson.decodeFromString<SellerInvitations>(json)

    @Test
    fun theStandardTermsSeedAndThePagesWords() {
        val p = page(
            """{"signNotice": "Göndermek imzanızdır.", "hasStandardTerms": true, "invitations": [{"id": 1, "draft":
                {"leadTimeDays": "3", "validDays": "30", "vadeDays": "45", "deliveryMode": "satici_teslim",
                 "terms": {"packaging": "koli", "warrantyMonths": "24", "returnsText": "14 gün"}, "lines": [], "standard": true}}]}""",
        )
        assertEquals("Göndermek imzanızdır.", p.signNotice); assertEquals(true, p.hasStandardTerms)
        val s = standardSeed(p.invitations!!.first().draft)
        assertNotNull(s)
        assertEquals(JsonPrimitive("3"), s!!["leadTimeDays"])
        assertEquals(JsonPrimitive("koli"), s["terms"]!!.jsonObject["packaging"])
    }

    @Test
    fun aTypedOrOddDraftIsNoSeed() {
        fun draft(d: String) = page("""{"invitations": [{"id": 1, "draft": $d}]}""").invitations!!.first().draft
        assertNull("only a draft marked `standard` seeds the form", standardSeed(draft("""{"leadTimeDays": 5, "lines": [{"sku": "K-1"}], "at": "2026-12-24"}""")))
        assertNull(standardSeed(draft("""{"standard": false}""")))
        assertNull(standardSeed(draft("""{"standard": "true"}""")))
        assertNull("an odd draft never sinks the invitation", standardSeed(draft("""["not", "a", "draft"]""")))
        assertNull(standardSeed(draft("null")))
        val old = page("""{"invitations": [{"id": 1}]}""")
        assertNull(old.signNotice); assertNull(old.hasStandardTerms); assertNull(standardSeed(old.invitations!!.first().draft))
    }

    @Test
    fun askedOfOneSeller() {
        assertEquals(true, WorkisJson.decodeFromString<PLProposal>("""{"nQuotes": 1, "single": true}""").single)
        assertNull(WorkisJson.decodeFromString<PLProposal>("""{"nQuotes": 2}""").single)
    }
}
