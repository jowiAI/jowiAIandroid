package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 200 (iOS 8e97d67): Konsol › Kargo's transport-quote switch and the trial-carrier ticks. */
class TransportSwitchTest {
    @Test
    fun thePageCarriesTheSwitch() {
        val page = WorkisJson.decodeFromString<ConsoleCargo>(
            """{"success": true, "dormant": false, "canWrite": true, "transportQuotes": {"position": "trial", "positions": ["off", "trial", "on"], "trialCarriers": ["c-1", 7], "canSwitch": false}, "carriers": [{"id": "c-1", "short": "K-0001", "ownFleet": false}]}""",
        )
        val q = TransportSwitch.from(page.transportQuotes)!!
        assertEquals("trial", q.position)
        assertEquals("the server's order", listOf("off", "trial", "on"), q.choices)
        assertEquals("an id sent as a number still matches", setOf("c-1", "7"), q.trialCarriers)
        assertEquals(true, page.canWrite)
        assertFalse("writing the page is not turning the switch", q.canSwitch)
    }

    @Test
    fun anOlderServerSendsNoSwitchAndAnOddShapeIsNone() {
        assertNull(TransportSwitch.from(WorkisJson.decodeFromString<ConsoleCargo>("""{"success": true, "canWrite": true}""").transportQuotes))
        assertNull(TransportSwitch.from(WorkisJson.decodeFromString<ConsoleCargo>("""{"transportQuotes": null}""").transportQuotes))
        assertNull(TransportSwitch.from(WorkisJson.decodeFromString<ConsoleCargo>("""{"transportQuotes": "on"}""").transportQuotes))
    }

    @Test
    fun aPostsAnswerIsTheSwitchAsItStands() {
        val r = WorkisJson.decodeFromString<TransportSwitchResult>(
            """{"success": true, "transportQuotes": {"position": "on", "positions": ["off", "trial", "on"], "trialCarriers": ["a", "b"], "canSwitch": true}}""",
        )
        val q = TransportSwitch.from(r.transportQuotes)!!
        assertEquals("on", q.position)
        assertEquals(setOf("a", "b"), q.trialCarriers)
        assertTrue(q.canSwitch)
        assertNull(TransportSwitch.from(WorkisJson.decodeFromString<TransportSwitchResult>("""{"success": true}""").transportQuotes))
    }

    @Test
    fun aPositionOutsideTheListIsStillARow() {
        val q = TransportSwitch.from(WorkisJson.parseToJsonElement("""{"position": "paused", "positions": ["off", "on"]}"""))!!
        assertEquals(listOf("paused", "off", "on"), q.choices)
        assertFalse(q.canSwitch)
    }
}
