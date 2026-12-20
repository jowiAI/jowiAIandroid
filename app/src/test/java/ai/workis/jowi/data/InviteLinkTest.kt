package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** iOS `SeatApprovalTests.testTheTokenIsReadFromALinkAMessageOrItself` (d153902) + the caught link's path. */
class InviteLinkTest {
    private val tok = "3f2b8c1e-1111-4222-8333-0123456789ab"

    @Test
    fun theTokenIsReadFromALinkAMessageOrItself() {
        assertEquals(tok, InviteLink.token("https://workis.ai/workis/panel/davet/$tok/"))
        assertEquals(
            tok,
            InviteLink.token("Hızlı Kargo sizi sürücü olarak davet ediyor:\nhttps://workis.ai/workis/panel/davet/${tok.uppercase()}/ "),
        )
        assertEquals(tok, InviteLink.token("  $tok "))
        assertNull(InviteLink.token("https://workis.ai/workis/panel/"))
        assertNull(InviteLink.token("https://workis.ai/workis/panel/listeler/$tok/"))
        assertNull(InviteLink.token(""))
    }

    @Test
    fun aQueryAfterTheLinkDoesNotMatter() {
        assertEquals(tok, InviteLink.token("https://workis.ai/workis/panel/davet/$tok/?utm=wa"))
        assertEquals(tok, InviteLink.token("https://workis.ai/workis/panel/davet/$tok"))
    }

    @Test
    fun onlyTheInvitationItselfIsCaught() {
        assertEquals(tok, InviteLink.tokenFromLink("https", "workis.ai", "/workis/panel/davet/$tok/"))
        assertEquals(tok, InviteLink.tokenFromLink("https", "workis.ai", "/workis/panel/davet/${tok.uppercase()}"))
        // the pages under it stay in the browser
        assertNull(InviteLink.tokenFromLink("https", "workis.ai", "/workis/panel/davet/$tok/sohbet/"))
        assertNull(InviteLink.tokenFromLink("https", "workis.ai", "/workis/panel/davet/$tok/teklif-yukle/"))
        assertNull(InviteLink.tokenFromLink("https", "workis.ai", "/workis/panel/davet/12/sohbet/abcdefghijklmnopqrstu"))
        assertNull(InviteLink.tokenFromLink("https", "evil.example", "/workis/panel/davet/$tok/"))
        assertNull(InviteLink.tokenFromLink("http", "workis.ai", "/workis/panel/davet/$tok/"))
        assertNull(InviteLink.tokenFromLink("https", "workis.ai", null))
    }
}
