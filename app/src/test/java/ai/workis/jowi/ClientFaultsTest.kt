package ai.workis.jowi

import ai.workis.jowi.data.ClientFaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientFaultsTest {
    @Test fun hintPutsThePathFirstAndDropsTheBody() {
        val m = "Unexpected JSON token at offset 31: Expected numeric literal at path: $.quote.lines[0].qty\nJSON input: {\"quote\":{\"buyer\":\"Ayşe\"}}"
        val h = ClientFaults.hint(m)
        assertEquals("$.quote.lines[0].qty: Unexpected JSON token at offset 31: Expected numeric literal", h)
        assertFalse(h.contains("Ayşe"))
    }

    @Test fun hintDropsAQuotedValueAndIsCut() {
        val h = ClientFaults.hint("Failed to parse literal 'secret-value' as an int value at path: $.n")
        assertFalse(h.contains("secret-value"))
        assertTrue(ClientFaults.hint("x".repeat(500)).length == 200)
        assertEquals("", ClientFaults.hint(null))
    }

    @Test fun aDoorIsNamedOnceAndTheReportingDoorNever() {
        assertTrue(ClientFaults.first("/api/v1/workis/test-door/"))
        assertFalse(ClientFaults.first("/api/v1/workis/test-door/"))
        assertFalse(ClientFaults.first("/api/v1/workis/client-fault/"))
    }
}
