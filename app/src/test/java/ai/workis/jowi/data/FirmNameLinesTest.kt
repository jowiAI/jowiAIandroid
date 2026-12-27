package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FirmNameLinesTest {
    @Test fun theShortNameIsTheHeading() {
        val l = firmNameLines("Mavi Zeytin A", "Mavi Zeytin A Alıcı (Deneme)")
        assertEquals("Mavi Zeytin A", l.first)
        assertEquals("Mavi Zeytin A Alıcı (Deneme)", l.second)
    }

    @Test fun noShortNameMeansTheOfficialNameAlone() {
        val l = firmNameLines("", "Uzman Kişi")
        assertEquals("Uzman Kişi", l.first)
        assertNull(l.second)
        assertNull(firmNameLines(null, "X").second)
    }

    @Test fun theSameNameIsNotDrawnTwice() {
        assertNull(firmNameLines("IŞIK VANA", "ışık vana").second)
    }
}
