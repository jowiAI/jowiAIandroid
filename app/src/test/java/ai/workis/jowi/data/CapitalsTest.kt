package ai.workis.jowi.data

import ai.workis.jowi.ui.theme.capitals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CapitalsTest {
    @Test fun capitalsFollowTheAppLanguage() {
        assertEquals("SİPARİŞ", "Sipariş".capitals("tr"))
        assertEquals("TESLİM EDİLDİ", "Teslim edildi".capitals("tr"))
        assertEquals("ORDER WON", "Order won".capitals("en"))
        assertEquals("SHIPPING", "shipping".capitals("en"))
    }

    @Test fun anInvitationCarriesTheServersOrderWord() {
        val i = WorkisJson.decodeFromString<SellerInvitation>("""{"id":7,"wonLabel":"Telefon siparişi","phoneOrder":true}""")
        assertEquals("Telefon siparişi", i.wonLabel)
        assertEquals(true, i.phoneOrder)
        assertNull(WorkisJson.decodeFromString<SellerInvitation>("""{"id":7}""").wonLabel)
    }
}
