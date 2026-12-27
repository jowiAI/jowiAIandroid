package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ledger 190 (iOS `AddressChangeTests`, 7795436): the desk reaches an account's address change from
 * Ortaklar; the address request in Sorular is never taught.
 */
class AddressChangeTest {
    private fun partners(json: String): List<PartnerRow> =
        WorkisJson.decodeFromString<ConsolePartners>(json).partners.orEmpty()

    @Test
    fun aPartnerRowOpensItsApplicationAndNeverOffersToCreateAFirm() {
        val rows = partners("""{"partners":[{"id":7,"key":"partner:7","name":"ACME A.Ş.","shortName":"ACME","status":"approved","city":"İzmir","seat":"partner","applicationId":41}]}""")
        val app = rows[0].applicationRow
        assertNotNull(app)
        assertEquals("41", app!!.applicationId)
        assertEquals("7", app.partnerId) // a partner exists: no "create" action
        assertEquals("approved", app.partnerStatus)
        assertEquals("ACME A.Ş.", app.company)
    }

    @Test
    fun aVirtualSellerOrAnExpertRowHasNoApplicationDoor() {
        val rows = partners("""{"partners":[{"id":null,"key":"virtual:x","name":"Gölge","seat":"virtual"},{"id":9,"key":"partner:9","name":"Eski satır","seat":"partner"},{"id":12,"key":"expert:12","name":"Uzman","seat":"expert"}]}""")
        assertNull(rows[0].applicationRow)
        assertNull(rows[1].applicationRow) // an older server without applicationId
        assertNull(rows[2].applicationRow)
    }

    @Test
    fun theAddressRequestIsKnownByItsTagAlone() {
        val qs = WorkisJson.decodeFromString<ConsoleQuestions>(
            """{"questions":[
              {"id":1,"q":"[E-posta değişikliği talebi · ACME · a@x.com → b@x.com] adresimi değiştirin","days":0,"kind":"handoff","tag":"address-change"},
              {"id":2,"q":"[E-posta değişikliği talebi · ACME · a@x.com → b@x.com] adresimi değiştirin","days":0,"kind":"handoff"},
              {"id":3,"q":"Vade nasıl işler?","days":1,"kind":"unmatched","tag":""}]}""",
        ).questions.orEmpty()
        assertTrue(qs[0].isAddressChange)
        assertFalse(qs[1].isAddressChange) // the text is never read for it
        assertFalse(qs[2].isAddressChange)
        assertFalse(AddressChange.teachDefault(qs[0].tag))
        assertTrue(AddressChange.teachDefault(qs[1].tag))
        assertTrue(AddressChange.teachDefault(qs[2].tag))

        val summary = WorkisJson.decodeFromString<ConsoleSummary>(
            """{"unansweredQuestions":[{"id":5,"q":"x","days":0,"kind":"handoff","tag":"address-change"}]}""",
        )
        assertTrue(summary.unansweredQuestions!![0].isAddressChange)
    }

    @Test
    fun anAccountsAddressIsLockedForEverySeatAndAskedOnlyByTheDesk() {
        // an account = a partner, from the detail or handed by the row
        assertTrue(AddressChange.hasAccount("7", null))
        assertTrue(AddressChange.hasAccount(null, "7"))
        assertFalse(AddressChange.hasAccount(null, null))

        assertTrue(AddressChange.emailLocked(hasAccount = true, consoleSeat = "coordinator"))
        assertTrue(AddressChange.emailLocked(hasAccount = true, consoleSeat = null))
        assertFalse(AddressChange.emailSavesOnExit(hasAccount = true))
        assertTrue(AddressChange.mayAsk(hasAccount = true, consoleSeat = "coordinator"))
        assertTrue(AddressChange.mayAsk(hasAccount = true, consoleSeat = "pilot"))
        assertFalse(AddressChange.mayAsk(hasAccount = true, consoleSeat = "lead"))

        // without an account: as ledger 158 — editable, locked for a lead, no card
        assertFalse(AddressChange.emailLocked(hasAccount = false, consoleSeat = "coordinator"))
        assertTrue(AddressChange.emailLocked(hasAccount = false, consoleSeat = "lead"))
        assertTrue(AddressChange.emailSavesOnExit(hasAccount = false))
        assertFalse(AddressChange.mayAsk(hasAccount = false, consoleSeat = "coordinator"))
    }

    @Test
    fun theSheetSendsOnceTheAddressHasAnAt() {
        assertFalse(AddressChange.canSend(""))
        assertFalse(AddressChange.canSend("   "))
        assertFalse(AddressChange.canSend("yeni.adres"))
        assertTrue(AddressChange.canSend(" yeni@firma.com "))
    }

    /** Ledger 192 (iOS 5a5c293): the change that waits is the server's note; absent, null or junk = no line. */
    @Test
    fun theWaitingChangeIsReadFromTheDetailAndNothingElse() {
        fun detail(json: String) = WorkisJson.decodeFromString<ApplicationDetail>(json)
        val with = detail("""{"id":41,"partnerId":7,"addressChange":{"new":"b@x.com","askedAt":"2026-12-20T20:47:00+03:00","expiresAt":"2026-12-23T20:47:00+03:00"}}""")
        assertEquals("b@x.com", with.addressChange?.new)
        assertEquals("2026-12-23T20:47:00+03:00", with.addressChange?.expiresAt)
        assertTrue(Regex("""\d{2}\.\d{2}\.2026 \d{2}:\d{2}""").matches(with.addressChange!!.until))
        assertNull(detail("""{"id":41,"partnerId":7,"addressChange":null}""").addressChange)
        assertNull(detail("""{"id":41,"partnerId":7}""").addressChange)
        assertNull(detail("""{"id":41,"addressChange":{"new":"","expiresAt":"2026-12-23T20:47:00+03:00"}}""").addressChange)
        assertNull(detail("""{"id":41,"addressChange":"soon"}""").addressChange)
        assertEquals("—", detail("""{"id":41,"addressChange":{"new":"b@x.com"}}""").addressChange!!.until)
    }

    @Test
    fun theSorularRowCarriesTheShortcutOnlyWhenWhole() {
        fun q(body: String) = WorkisJson.decodeFromString<ConsoleQuestion>(body)
        val a = q("""{"id": 812, "tag": "address-change", "addressChange": {"applicationId": 6, "new": "yeni@firma.com"}}""").addressChange
        assertEquals(AddressAsk("6", "yeni@firma.com"), a)
        assertNull(q("""{"id": 1, "tag": "address-change", "addressChange": null}""").addressChange)
        assertNull(q("""{"id": 1, "addressChange": {"applicationId": 6, "new": ""}}""").addressChange)
        assertNull(q("""{"id": 1, "addressChange": {"new": "a@b.c"}}""").addressChange)
        assertNull(q("""{"id": 1, "addressChange": "x"}""").addressChange)
        assertNull(q("""{"id": 1}""").addressChange)
    }
}
