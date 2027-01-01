package ai.workis.jowi

import ai.workis.jowi.data.AskHistory
import ai.workis.jowi.data.AskResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ledger 313: `targetText` beside `listId` on the `ask/` answer and on a history row. */
class ListDoorWordTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

    @Test fun answer() {
        val r = json.decodeFromString<AskResponse>("""{"success":true,"answer":"Liste açıldı.","listId":41,"targetText":"Listeyi aç","target":{"kind":"list","id":41}}""")
        assertEquals("41", r.listId)
        assertEquals("Listeyi aç", r.targetText)
        assertNull(json.decodeFromString<AskResponse>("""{"success":true,"answer":"x","listId":"41"}""").targetText)
    }

    @Test fun historyRow() {
        val h = json.decodeFromString<AskHistory>("""{"success":true,"lines":[{"id":7,"who":"jowi","text":"x","listId":"41","targetText":"Open the list"},{"id":8,"who":"jowi","text":"y"}]}""")
        assertEquals("Open the list", h.lines!![0].targetText)
        assertNull(h.lines!![1].targetText)
    }
}
