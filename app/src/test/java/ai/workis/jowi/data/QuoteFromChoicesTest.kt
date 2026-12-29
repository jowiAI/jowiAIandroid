package ai.workis.jowi.data

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 243: a name several member firms fit is chosen among. */
class QuoteFromChoicesTest {
    private val reading = WorkisJson.decodeFromString(
        QuoteFromReading.serializer(),
        """{"record":{"n":3,"firms":[{"key":"7","name":"Ayvaz"}],"only":false},
            "choices":[{"said":"mavi zeytin","firms":[{"key":"11","name":"Mavi Zeytin B"},{"key":12,"name":"Mavi Zeytin C"},{"key":"13","name":"Mavi Zeytin D"}]}],
            "choose":"Hangileri?","saidOnly":true}""",
    )
    private fun keys(o: JsonObject) = o["firms"]!!.jsonArray.map { it.jsonObject["key"]!!.jsonPrimitive.content }

    @Test fun choicesAreReadWithTextOrNumberKeys() {
        val c = QuoteFromChoices.of(reading.choices)
        assertEquals(listOf("11", "12", "13"), c.map { it.key })
        assertEquals("Mavi Zeytin D", c.last().name)
        assertEquals("Hangileri?", reading.choose)
        assertEquals(true, reading.saidOnly)
        assertTrue(QuoteFromChoices.of(null).isEmpty())
        assertTrue(WorkisJson.decodeFromString(QuoteFromReading.serializer(), """{"record":{},"choices":"x"}""").let { QuoteFromChoices.of(it.choices) }.isEmpty())
    }

    @Test fun tickedFirmsJoinTheRecordAndOnlyFollowsTheSentence() {
        val c = QuoteFromChoices.of(reading.choices)
        val out = QuoteFromChoices.merged(reading.record!!, c, setOf("13"), true)
        assertEquals(listOf("7", "11", "12"), keys(out))
        assertEquals("true", out["only"].toString())
        assertEquals("3", out["n"].toString())
        val none = QuoteFromChoices.merged(reading.record!!, c, setOf("11", "12", "13"), true)
        assertEquals(1, keys(none).size)
        assertEquals("false", none["only"].toString())
    }

    @Test fun fiveFirmsAtMostAndNoChoicesLeavesTheRecord() {
        val full = WorkisJson.decodeFromString(JsonObject.serializer(), """{"firms":[{"key":"1"},{"key":"2"},{"key":"3"},{"key":"4"}]}""")
        val c = QuoteFromChoices.of(reading.choices)
        val out = QuoteFromChoices.merged(full, c, emptySet(), false)
        assertEquals(5, keys(out).size)
        assertNull(out["only"])
        val same = QuoteFromChoices.merged(full, emptyList(), emptySet(), true)
        assertTrue(same === full)
    }
}
