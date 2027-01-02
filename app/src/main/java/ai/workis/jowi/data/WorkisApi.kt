package ai.workis.jowi.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

interface WorkisApi {

    // --- auth (contract: docs/API_CONTRACT.md in jowiAIs) ---
    // OTP pair is the proposed contract; backend gap — password login stays for testing.
    @POST("auth/otp/request/")
    suspend fun otpRequest(@Body body: OtpRequestBody): AuthResponse

    /** The address door (Django 7a908f51) — the login's first call since ledger 56; `otp/request/` stays for other clients. */
    @POST("auth/door/")
    suspend fun door(@Body body: DoorBody): DoorResponse

    @POST("auth/otp/verify/")
    suspend fun otpVerify(@Body body: OtpVerifyBody): AuthResponse

    /** The account is opened only after the person says so; answers otp/verify's shape. */
    @POST("auth/signup/confirm/")
    suspend fun signupConfirm(@Body body: SignupConfirmBody): AuthResponse

    @POST("auth/login/")
    suspend fun login(@Body body: LoginBody): AuthResponse

    @POST("auth/validate-token/")
    suspend fun validateToken(): AuthResponse

    // --- Jowi · hospitality (ledgers 20–33, data/DecisionModels.kt) — NOT behind the seat wall ---
    /** What this account can walk into: a Jowi room, a Workis seat, or both. */
    @GET("auth/workspaces/")
    suspend fun workspaces(): JowiWorkspaces

    /** The ONE door: the server says whether the line was an instruction, a question or `unsure`. Callers wrap in withTimeoutOrNull(30 s). */
    @POST("jowi/entry/")
    suspend fun jowiEntry(@Body body: DecisionRequest): DecisionEntry

    /** Jowi's reading before anything is written; `answers{}` makes it say the sentence again. 6 s first / 20 s re-preview, by the caller. */
    @POST("jowi/decisions/preview/")
    suspend fun decisionPreview(@Body body: DecisionRequest): DecisionPreview

    /** Her own decisions, oldest → newest as the server sends them, + `canWrite`. */
    @GET("jowi/decisions/")
    suspend fun decisions(): DecisionList

    /** Write the record → 201 `{decision}`; 409 `unanswered` carries `questions`. */
    @POST("jowi/decisions/")
    suspend fun decisionCreate(@Body body: DecisionRequest): DecisionWritten

    /** Only while unseen; the row stays with `retractedAt`. 409 `seen` = the server's sentence. */
    @POST("jowi/decisions/{id}/retract/")
    suspend fun decisionRetract(@Path("id") id: String): DecisionWritten

    // --- passkeys (API_CONTRACT §2): the system holds the key, the app carries JSON ---
    @POST("auth/passkey/register/options/")
    suspend fun passkeyRegisterOptions(): PasskeyOptions

    /** 201. A code-opened session on an account that has one answers 403 `need_passkey`. */
    @POST("auth/passkey/register/verify/")
    suspend fun passkeyRegisterVerify(@Body body: PasskeyRegisterBody): PasskeyRegisterResult

    /** No auth, no e-mail asked — the credential is discoverable. */
    @POST("auth/passkey/login/options/")
    suspend fun passkeyLoginOptions(): PasskeyOptions

    /** Answers in `otp/verify/`'s shape exactly: {success, message, token, user}. */
    @POST("auth/passkey/login/verify/")
    suspend fun passkeyLoginVerify(@Body body: PasskeyLoginBody): AuthResponse

    /** A fresh assertion for the one call that turns the e-mail-code door. */
    @POST("auth/passkey/step-up/options/")
    suspend fun passkeyStepUpOptions(): PasskeyOptions

    @POST("auth/passkey/code-sign-in/")
    suspend fun passkeyCodeSignIn(@Body body: PasskeyCodeSignInBody): CodeSignInResult

    @GET("auth/passkeys/")
    suspend fun passkeys(): PasskeyList

    @DELETE("auth/passkeys/{id}/")
    suspend fun passkeyDelete(@Path("id") id: Int): SimpleResult

    /** "Son girişler" — the last ten, refused attempts included. */
    @GET("auth/sign-ins/")
    suspend fun signIns(): SignIns

    @POST("auth/logout/")
    suspend fun logout(): AuthResponse

    /** "Hesabımı sil" (ledger 162): no seat asked — what deletion means for this person. */
    @GET("workis/account/deletion/")
    suspend fun accountDeletion(): AccountDeletion

    /** `{confirm: <the account's e-mail>}` → `{done: true, scope}` or `{done: false, …standing}`. */
    @POST("workis/account/deletion/")
    suspend fun accountDeletionAsk(@Body body: AccountDeletionConfirm): AccountDeletion

    /** Takes a standing request back → `{cancelled, …standing}`. */
    @DELETE("workis/account/deletion/")
    suspend fun accountDeletionCancel(): AccountDeletion

    /** The business card (ledger 180): coordinator and field lead; anyone else 403 `no_card`. */
    @GET("workis/me/card/")
    suspend fun myCard(): MyCardReply

    /** Any of `{name, phone, whatsapp, email, on, removePhoto}` → the card as it stands; 400 `{error}`. */
    @POST("workis/me/card/")
    suspend fun myCardSave(@Body body: kotlinx.serialization.json.JsonObject): MyCardReply

    /** The same with a new photo: `photo` (JPEG) + the changed fields as text parts. */
    @Multipart
    @POST("workis/me/card/")
    suspend fun myCardSaveWithPhoto(
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
        @Part photo: okhttp3.MultipartBody.Part,
    ): MyCardReply

    @PUT("auth/profile/update/")
    suspend fun updateProfile(@Body body: ProfileUpdateBody): AuthResponse

    // --- buyer ---
    @GET("workis/cases/")
    suspend fun cases(): List<Case>

    @POST("workis/cases/")
    suspend fun createCase(@Body body: CreateCaseBody): Case

    // --- public apply lane (no auth) ---
    @Multipart
    @POST("workis/apply/parse/")
    suspend fun applyParse(@Part file: okhttp3.MultipartBody.Part): ApplyParseResponse

    @POST("workis/apply/")
    suspend fun applySubmit(@Body body: ApplySubmitBody): ApplySubmitResponse

    @POST("workis/apply/ask/")
    suspend fun applyAsk(@Body body: ApplyAskBody): ApplyAskResponse

    /** The homepage's five cards + the "Nasıl çalışır?" story (no token, 2026-10-14). */
    @GET("workis/public/home/")
    suspend fun publicHome(@Query("lang") lang: String): PublicHome

    @Multipart
    @POST("workis/apply/")
    suspend fun applySubmitWithFile(
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
        @Part taxFile: okhttp3.MultipartBody.Part,
    ): ApplySubmitResponse

    /** Agreement metadata driving the paper: `?role=<wizard pick>` or `?key=supplier|carrier|expert`. */
    @GET("workis/agreement/")
    suspend fun agreement(
        @Query("role") role: String? = null,
        @Query("key") key: String? = null,
    ): AgreementMeta

    /** Raw fetch (PDFs). Goes through the same client, so the token header rides along. */
    @Streaming
    @GET
    suspend fun download(@Url url: String): okhttp3.ResponseBody

    // --- coordinator console (role 3 or 4, exact match) ---
    @GET("workis/console/summary/")
    suspend fun consoleSummary(): ConsoleSummary

    @GET("workis/console/applications/")
    suspend fun consoleApplications(): ConsoleApplications

    @GET("workis/console/applications/{id}/")
    suspend fun applicationDetail(@Path("id") id: String): ApplicationDetail

    /** ONE field per call — cell-exit autosave semantics (web detail's inline editing). */
    @POST("workis/console/applications/{id}/update/")
    /** The status matters (ledger 158): 202 on `email` = a firm with an account — nothing changed yet, `message` says so. */
    suspend fun applicationUpdate(@Path("id") id: String, @Body body: UpdateFieldBody): retrofit2.Response<SimpleResult>

    @POST("workis/console/applications/{id}/create-partner/")
    suspend fun applicationCreatePartner(@Path("id") id: String): SimpleResult

    @POST("workis/console/applications/{id}/invite/")
    suspend fun applicationInvite(@Path("id") id: String): SimpleResult

    @POST("workis/console/applications/{id}/close/")
    suspend fun applicationClose(@Path("id") id: String): SimpleResult

    @POST("workis/console/partners/{partnerId}/approve/")
    suspend fun partnerApprove(@Path("partnerId") partnerId: String): SimpleResult

    @GET("workis/console/questions/")
    suspend fun consoleQuestions(): ConsoleQuestions

    /** "Jowi answered" rows (roles 3|4); sources/topics re-aggregate under the active filter. */
    @GET("workis/console/jowi-answered/")
    suspend fun consoleJowiAnswered(
        @Query("days") days: Int,
        @Query("source") source: String? = null,
        @Query("topic") topic: String? = null,
    ): JowiAnsweredLane

    @POST("workis/console/questions/{id}/done/")
    suspend fun questionDone(@Path("id") id: String): SimpleResult

    @POST("workis/console/questions/{id}/answer/")
    suspend fun questionAnswer(@Path("id") id: String, @Body body: AnswerBody): SimpleResult

    @GET("workis/console/partners/")
    suspend fun consolePartners(): ConsolePartners

    @GET("workis/console/conversations/")
    suspend fun consoleConversations(): ConsoleConversations

    @GET("workis/console/conversations/{id}/")
    suspend fun conversationDetail(@Path("id") id: String): ConversationDetail

    @POST("workis/console/conversations/{id}/reply/")
    suspend fun conversationReply(@Path("id") id: String, @Body body: ReplyBody): SimpleResult

    /** Ledger 321: the desk's switch on a firm's selling — `{on: true}` | `{on: false, reason}`. */
    @POST("workis/console/partners/{partnerId}/selling/")
    suspend fun partnerSelling(@Path("partnerId") partnerId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** Ledger 321: the suspension stays, `{answer}` goes to the firm and its objection closes. */
    @POST("workis/console/partners/{partnerId}/selling/objection/")
    suspend fun partnerSellingObjection(@Path("partnerId") partnerId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    @POST("workis/console/partners/{partnerId}/conversation/")
    suspend fun startConversation(@Path("partnerId") partnerId: String, @Body body: StartConvBody): SimpleResult

    /** Expert applicant = a person, not a partner: approve makes the expert seat + invite. */
    @POST("workis/console/applications/{id}/approve-expert/")
    suspend fun applicationApproveExpert(@Path("id") id: String): SimpleResult

    // --- expert seat (role 5 only; every endpoint 403s for other seats) — slice 1 ---
    @GET("workis/expert/summary/")
    suspend fun expertSummary(): ExpertSummary

    @GET("workis/expert/questions/")
    suspend fun expertQuestions(): ConsoleQuestions

    @POST("workis/expert/questions/{id}/answer/")
    suspend fun expertAnswer(@Path("id") id: String, @Body body: ExpertAnswerBody): SimpleResult

    @GET("workis/expert/reviews/")
    suspend fun expertReviews(): ExpertReviews

    @POST("workis/expert/reviews/{sessionKey}/")
    suspend fun expertCloseReview(@Path("sessionKey") sessionKey: String, @Body body: CloseReviewBody): SimpleResult

    @GET("workis/expert/knowledge/")
    suspend fun expertKnowledge(@Query("q") q: String? = null): ExpertKnowledge

    @POST("workis/expert/knowledge/")
    suspend fun expertAddKnowledge(@Body body: KnowledgeBody): KnowledgeSaveResult

    @POST("workis/expert/knowledge/units/{id}/toggle/")
    suspend fun expertToggleUnit(@Path("id") id: String): ToggleResult

    @GET("workis/expert/consults/")
    suspend fun expertConsults(): ExpertConsults

    @GET("workis/expert/consults/{id}/")
    suspend fun expertConsult(@Path("id") id: String): ExpertConsultDetail

    @POST("workis/expert/consults/{id}/reply/")
    suspend fun expertConsultReply(@Path("id") id: String, @Body body: TextBody): SimpleResult

    @POST("workis/expert/consults/{id}/unavailable/")
    suspend fun expertConsultUnavailable(@Path("id") id: String, @Body body: UnavailableBody): SimpleResult

    // --- expert slice 2: earnings · profile · payout · departure ---
    @GET("workis/expert/earnings/")
    suspend fun expertEarnings(): ExpertEarnings

    @POST("workis/expert/statements/{id}/object/")
    suspend fun expertObjectStatement(@Path("id") id: String, @Body body: TextBody): SimpleResult

    @GET("workis/expert/profile/")
    suspend fun expertProfile(): ExpertProfile

    /** Partial update — only the given keys; the door answers with the record, not {success}. */
    @POST("workis/expert/profile/")
    suspend fun expertProfileUpdate(@Body body: kotlinx.serialization.json.JsonObject): ExpertProfile

    @GET("workis/payout/")
    suspend fun payout(): ExpertPayout

    @POST("workis/payout/")
    suspend fun payoutSave(@Body body: PayoutBody): ExpertPayout

    @POST("workis/expert/departure/")
    suspend fun expertDeparture(@Body body: DepartureBody): DepartureResult

    @POST("workis/expert/rejoin/")
    suspend fun expertRejoin(): SimpleResult

    // --- coordinator Bilgi (roles 3|4): the expert knowledge screen on the console door ---
    @GET("workis/console/knowledge/")
    suspend fun consoleKnowledge(@Query("q") q: String? = null, @Query("semantic") semantic: Int? = null): ExpertKnowledge

    @POST("workis/console/knowledge/")
    suspend fun consoleAddKnowledge(@Body body: ConsoleKnowledgeBody): KnowledgeSaveResult

    @POST("workis/console/knowledge/units/{id}/toggle/")
    suspend fun consoleToggleUnit(@Path("id") id: String): ToggleResult

    /** Product pairs (role 3; a lead gets 403 → the section stays hidden). */
    @GET("workis/console/companions/")
    suspend fun consoleCompanions(): ConsoleCompanions

    @POST("workis/console/companions/{id}/")
    suspend fun consoleCompanionVerdict(@Path("id") id: String, @Body body: VerdictBody): SimpleResult

    // --- partner seat (role 1): Firma · lists (buyer) · quotes (seller) — Django docs/WORKIS_PARTNER_API.md ---
    @GET("workis/company/")
    suspend fun company(): PartnerCompany

    @POST("workis/company/")
    suspend fun companySave(@Body body: kotlinx.serialization.json.JsonObject): CompanySaveResult

    @POST("workis/company/autonomy/")
    suspend fun companyAutonomy(@Body body: kotlinx.serialization.json.JsonObject): AutonomyResult

    @Streaming
    @GET("workis/company/tax-file/")
    suspend fun companyTaxFile(): retrofit2.Response<okhttp3.ResponseBody>

    /** Ledger 174 (Django 2026-12-14): "Sözleşmelerim" — the firm's acceptances, newest first. `pdfUrl` goes through `download`. */
    @GET("workis/company/agreements/")
    suspend fun companyAgreements(): MyAgreements

    @Multipart
    @POST("workis/company/tax-file/")
    suspend fun companyTaxFileUpload(@Part file: okhttp3.MultipartBody.Part, @Part keep: okhttp3.MultipartBody.Part? = null): SimpleResult

    /** Ledger 108: `{tariff}` and/or `{iban, holder}` and/or `{plateOffice, plateCode}` → `{success, sellerSetup}`; 400 + sentence. */
    @POST("workis/company/seller-setup/")
    suspend fun companySellerSetup(@Body body: kotlinx.serialization.json.JsonObject): SellerSetupResult

    /** Ledger 183: "Satış da yapacağım" — no body → `{success, selling}`; 400 + `error` for a seat that may not sign / a carrier. */
    @POST("workis/company/start-selling/")
    suspend fun companyStartSelling(): SimpleResult

    /** The seller opens its catalogue to its field lead — `{enabled}` (2026-09-15). */
    @POST("workis/company/catalog-helper/")
    suspend fun companyCatalogHelper(@Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    // --- partner seat, slice 2: the order loop (Django §5–§8) — money here is a JSON number ---
    /** One card per order per seat the firm holds. */
    @GET("workis/orders/")
    suspend fun orders(): PartnerOrders

    /**
     * Ledger 172: every order of the firm as rows, 30 a page. An empty field is passed as null and
     * left out of the address; a search or a filter sends no `tab`. Days are "yyyy-MM-dd".
     */
    @GET("workis/orders/search/")
    suspend fun ordersSearch(
        @Query("q") q: String? = null,
        @Query("firm") firm: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("role") role: String? = null,
        @Query("tab") tab: String? = null,
        @Query("offset") offset: Int? = null,
    ): OrderBookPage

    /** "Tekrar al" — `line` null = the whole order. */
    @GET("workis/orders/{id}/buy-again/")
    suspend fun buyAgainOffer(@Path("id") id: String, @Query("line") line: String? = null): BuyAgainOffer

    /** `{rows[{lineId, qty}], into | newTitle}` → the list the rows went to; refusal `{code, error}`. */
    @POST("workis/orders/{id}/buy-again/")
    suspend fun buyAgain(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): BuyAgainResult

    /** Ledger 201: `{rows[{lineId, qty}]}` ordered at once at the seller's standing quote; 409 `{code, error}`. */
    @POST("workis/orders/{id}/buy-again/order/")
    suspend fun buyAgainOrder(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): BuyAgainOrdered

    /** Ledger 203: `{rows[{lineId, qty}]}` asked of that seller alone → `{listId, title, filled, message}`; 409 `{code, error}`. */
    @POST("workis/orders/{id}/buy-again/ask/")
    suspend fun buyAgainAsk(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): BuyAgainResult

    /** Ledger 314: Alımlar / Satışlar — one page of cards; `segment` left out = the server chooses. */
    @GET("workis/works/")
    suspend fun works(
        @Query("side") side: String, @Query("segment") segment: String?, @Query("offset") offset: Int?, @Query("limit") limit: Int?,
    ): kotlinx.serialization.json.JsonObject

    /** Ledger 310: the buyer's door on a phone order — `act` = seen | accept | dispute | deny, `{note}` only when written. */
    @POST("workis/orders/{id}/phone/{act}/")
    suspend fun orderPhoneAct(@Path("id") id: String, @Path("act") act: String, @Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    /** The buyer escrows the total — only while the card says `canFund`. */
    @POST("workis/orders/{id}/fund/")
    suspend fun orderFund(@Path("id") id: String): OrderFundResult

    /** A deferred (open-account) invoice is paid through Workis (ledger 91, Django 9c8cad20): no body → `{success, message, order}`; 400 `{error}`. */
    @POST("workis/invoices/{id}/pay/")
    suspend fun invoicePay(@Path("id") id: String): OrderFundResult

    @POST("workis/orders/lines/{lineId}/received/")
    suspend fun orderLineReceived(@Path("lineId") lineId: String): SimpleResult

    @POST("workis/shipments/{id}/review/")
    suspend fun shipmentReview(@Path("id") id: String, @Body body: ReviewBody): SimpleResult

    // the dispatch doors (2026-09-30) — the PDFs (`orders/{id}/po-pdf/`,
    // `shipments/{id}/label/`) go through `download` with the token
    /** Seller: "Kargoya teslim" — the job opens to the carrier pool on `readyDate`. */
    @POST("workis/orders/{id}/ready/")
    suspend fun orderReady(@Path("id") id: String, @Body body: OrderReadyBody): OrderDoorResult

    @GET("workis/orders/{id}/carrier-options/")
    suspend fun orderCarrierOptions(@Path("id") id: String): CarrierOptions

    /** Buyer: the cargo level; refused once dispatch started. */
    @POST("workis/orders/{id}/service-level/")
    suspend fun orderServiceLevel(@Path("id") id: String, @Body body: ServiceLevelBody): OrderDoorResult

    /** Buyer: the carrier picked by hand. */
    @POST("workis/orders/{id}/dispatch/")
    suspend fun orderDispatch(@Path("id") id: String, @Body body: DispatchBody): OrderDoorResult

    /** ONE order as the web stage draws it: the card with dated rows under each step + `job` (2026-10-02). 404 = not this firm's. */
    @GET("workis/orders/{id}/stage/")
    suspend fun orderStage(@Path("id") id: String): OrderStageResult

    // the two threads — one screen, two doors
    @GET("workis/orders/{id}/thread/")
    suspend fun orderThread(@Path("id") id: String): ThreadPayload

    @GET("workis/invitations/{id}/thread/")
    suspend fun invitationThread(@Path("id") id: String): ThreadPayload

    @POST("workis/orders/{id}/thread/")
    suspend fun orderThreadPost(@Path("id") id: String, @Body body: ThreadPostBody): ThreadPostResult

    @POST("workis/invitations/{id}/thread/")
    suspend fun invitationThreadPost(@Path("id") id: String, @Body body: ThreadPostBody): ThreadPostResult

    /** Polled every 8 s while the screen is open — there is no push channel yet. */
    @GET("workis/orders/{id}/thread/new/")
    suspend fun orderThreadNew(@Path("id") id: String, @Query("after") after: String): ThreadNew

    @GET("workis/invitations/{id}/thread/new/")
    suspend fun invitationThreadNew(@Path("id") id: String, @Query("after") after: String): ThreadNew

    /**
     * A written record is never deleted: the sender's own message leaves the
     * screens while no other seat has seen it, and a trace stays in its place.
     * 400 carries the sentence to show.
     */
    @POST("workis/orders/{id}/thread/{messageId}/retract/")
    suspend fun orderThreadRetract(@Path("id") id: String, @Path("messageId") messageId: String): ThreadRetractResult

    @POST("workis/invitations/{id}/thread/{messageId}/retract/")
    suspend fun invitationThreadRetract(@Path("id") id: String, @Path("messageId") messageId: String): ThreadRetractResult

    /**
     * `{action:"confirm"}` · `{action:"edit", value:"<the sentence>"}` ·
     * `{action:"withdraw"|"decline"}` (the way out of a proposal) — buyer and seller only.
     */
    @POST("workis/orders/{id}/terms/{key}/")
    suspend fun orderTerm(@Path("id") id: String, @Path("key") key: String, @Body body: kotlinx.serialization.json.JsonObject): TermActionResult

    // the order contract
    @GET("workis/orders/{id}/contract/")
    suspend fun orderContract(@Path("id") id: String): ContractResponse

    @POST("workis/orders/{id}/contract/accept/")
    suspend fun orderContractAccept(@Path("id") id: String, @Body body: ContractAcceptBody): ContractAcceptResult

    // Onaylar — nine kinds, one action per card
    @GET("workis/approvals/")
    suspend fun approvals(): Approvals

    @POST("workis/approvals/outward/{mid}/")
    suspend fun approvalOutward(@Path("mid") mid: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** Ledger 188: what a preparing seat sent for a full seat's yes (`seat_approval.board`). */
    @GET("workis/approvals/seat/")
    suspend fun seatApprovals(): SeatApprovals

    /** `action` = approve · decline · withdraw; body `{note}` only on a decline with words. → the board again. */
    @POST("workis/approvals/seat/{id}/{action}/")
    suspend fun seatApprovalDecide(@Path("id") id: String, @Path("action") action: String, @Body body: Map<String, String>): SeatApprovals

    @POST("workis/orders/{id}/delay-cancel/")
    suspend fun orderDelayCancel(@Path("id") id: String): SimpleResult

    @POST("workis/orders/lines/{lineId}/return/")
    suspend fun lineReturn(@Path("lineId") lineId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    @POST("workis/orders/lines/{lineId}/return-decision/")
    suspend fun lineReturnDecision(@Path("lineId") lineId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** Releases the held payment for the line. */
    /** → `{success, message, satisfaction}` — the satisfaction ask is rendered right under the confirmation (ledger 54). */
    @POST("workis/orders/lines/{lineId}/confirm/")
    suspend fun lineConfirm(@Path("lineId") lineId: String): LineConfirmResult

    /** The satisfaction tick (ledger 54): `{value, note?, reason?}` → `{success, message}`; 400 unknown value / not yet accepted. */
    @POST("workis/orders/lines/{lineId}/satisfaction/")
    suspend fun lineSatisfaction(@Path("lineId") lineId: String, @Body body: SatisfactionBody): SimpleResult

    /** Jowi's nudges due now (buyer seat only, ledger 54) — read-only. */
    @GET("workis/memory/nudges/")
    suspend fun memoryNudges(): NudgesPage

    /** The one tap on a nudge: a draft list from the buyer's last order of that product → `{listId, listStage, listUrl}`. */
    @POST("workis/memory/nudges/{cpid}/list/")
    suspend fun memoryNudgeList(@Path("cpid") cpid: String): NudgeListResult

    @POST("workis/orders/lines/{lineId}/objection/")
    suspend fun lineObjection(@Path("lineId") lineId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    @POST("workis/orders/lines/{lineId}/objection-withdraw/")
    suspend fun lineObjectionWithdraw(@Path("lineId") lineId: String): SimpleResult

    /** The seller's hand-over mark (`canMark`, 2026-10-05) → `{success, message}`; 404 not the seller's line, 400 with the reason. */
    @POST("workis/orders/lines/{lineId}/delivered/")
    suspend fun lineMarkDelivered(@Path("lineId") lineId: String): SimpleResult

    @POST("workis/orders/lines/{lineId}/objection-resolve/")
    suspend fun lineObjectionResolve(@Path("lineId") lineId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    @POST("workis/orders/lines/{lineId}/warranty-decision/")
    suspend fun lineWarrantyDecision(@Path("lineId") lineId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    @GET("workis/geo/provinces/")
    suspend fun geoProvinces(): GeoProvinces

    // --- seller catalogue (Django docs/WORKIS_PARTNER_API.md §4, Phases A + B) — `?seller=` for a coordinator / granted lead ---
    /** Phase C: the seller picker for the console Ürünler door. */
    @GET("workis/console/catalog/sellers/")
    suspend fun consoleCatalogSellers(): CatalogSellers

    // --- Console Gruplar (ledger 62, Django groups_api.py) ---
    // Every POST answers the page re-read (+ `message`); a refusal is {success: false, error}.
    /** Missing / unknown slug = the fire sector. */
    /** Console → Kargo (ledger 114): the control tower's one page. */
    @GET("workis/console/cargo/")
    suspend fun consoleCargo(): ConsoleCargo

    /** USD numbers per level; only the levels sent change. */
    @POST("workis/console/cargo/tariff/")
    suspend fun consoleCargoTariff(@Body body: kotlinx.serialization.json.JsonObject): CargoNetResult

    /** The consolidation numbers (USD); only the keys sent change (ledger 115). */
    @POST("workis/console/cargo/rules/")
    suspend fun consoleCargoRules(@Body body: kotlinx.serialization.json.JsonObject): CargoNetResult

    /** The Workis-fleet tick: `{on}`. */
    @POST("workis/console/cargo/carriers/{id}/own-fleet/")
    suspend fun consoleCargoOwnFleet(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): CargoNetResult

    /** Ledger 200: `{position}` turns the transport-quote switch · `{carrier, trial}` ticks a trial carrier → `{success, transportQuotes}`; 403 / 400 `{error}`. */
    @POST("workis/console/cargo/transport-quotes/")
    suspend fun consoleCargoTransportQuotes(@Body body: kotlinx.serialization.json.JsonObject): TransportSwitchResult

    /** `{decision: keep|remove, note}`. */
    @POST("workis/console/cargo/objections/{id}/")
    suspend fun consoleCargoObjection(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): CargoNetResult

    @POST("workis/console/cargo/routes/{vehicleId}/plan/")
    suspend fun consoleCargoPlan(@Path("vehicleId") vehicleId: String, @Body body: kotlinx.serialization.json.JsonObject): CargoNetResult

    /** Ledger 195: the ONE vehicle type table — `{types, classes, canWrite}`. */
    @GET("workis/console/cargo/vehicle-types/")
    suspend fun consoleVehicleTypes(): ConsoleVehicleTypes

    /** `{key?, tr, en, w, l, h, dw, dh, klass, pos}` (no key = new) or `{key, on}` → `{success, types}`; 400 `{error, code}`. */
    @POST("workis/console/cargo/vehicle-types/")
    suspend fun consoleVehicleTypeSave(@Body body: kotlinx.serialization.json.JsonObject): ConsoleVehicleTypes

    // --- Console SOURCING (Tedarik) (ledger 128) ---
    /** Console → Tedarik: the board (one row per request out for quotes, the lane's state). */
    @GET("workis/console/sourcing/")
    suspend fun consoleSourcing(): SourcingBoard

    /** Tedarik › Ayarlar: the state plus the trial accounts and addresses. */
    @GET("workis/console/sourcing/settings/")
    suspend fun consoleSourcingSettings(): SourcingSettings

    /** `{on}` Jowi asks by itself · `{what: "join", on}` the mailed link opens the firm's account. */
    @POST("workis/console/sourcing/outreach/")
    suspend fun consoleSourcingOutreach(@Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /**
     * `{buyers, emails}` — the whole set, comma separated; or ONE act that leaves the rest as it stands (ledger 279):
     * `{add: mail}` · `{remove: partnerId}` · `{emails: "a, b"}`.
     */
    @POST("workis/console/sourcing/trial-buyers/")
    suspend fun consoleSourcingTrialBuyers(@Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** One request's sheet — rows × firms, read once, drawn by row or by firm. */
    @GET("workis/console/sourcing/lists/{listId}/sheet/")
    suspend fun consoleSourcingSheet(@Path("listId") listId: String): SourcingSheetAnswer

    /** `{to: {trialKey: address}}`. */
    @POST("workis/console/sourcing/lists/{listId}/trial-send/")
    suspend fun consoleSourcingTrialSend(@Path("listId") listId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** `{item_id, name, email, city?, district?}`. */
    @POST("workis/console/sourcing/lists/{listId}/firms/add/")
    suspend fun consoleSourcingFirmAdd(@Path("listId") listId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** A firm's act: `place` {city, district?} · `email` {email} · `send` {outcome?} · `drop` {item_id}. */
    @POST("workis/console/sourcing/lists/{listId}/firms/{profileId}/{act}/")
    suspend fun consoleSourcingFirmAct(
        @Path("listId") listId: String,
        @Path("profileId") profileId: String,
        @Path("act") act: String,
        @Body body: kotlinx.serialization.json.JsonObject,
    ): SimpleResult

    /** `{item_id}` — Jowi searches firms for the row (about a minute; mails nobody). */
    @POST("workis/console/sourcing/lists/{listId}/research/")
    suspend fun consoleSourcingResearch(@Path("listId") listId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** The firm's mailed reply read into a draft — multipart `file` (pdf · image · txt · eml). */
    @Multipart
    @POST("workis/console/sourcing/invitations/{invitationId}/quote/")
    suspend fun consoleSourcingQuote(@Path("invitationId") invitationId: String, @Part file: okhttp3.MultipartBody.Part): SimpleResult

    @POST("workis/console/sourcing/quotes/{quoteId}/approve/")
    suspend fun consoleSourcingApprove(@Path("quoteId") quoteId: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** The file itself: `form` · `reply` · `m<mail n>-<file n>`. */
    @GET("workis/console/sourcing/invitations/{invitationId}/files/{what}/")
    suspend fun consoleSourcingFile(@Path("invitationId") invitationId: String, @Path("what") what: String): retrofit2.Response<okhttp3.ResponseBody>

    // --- Console REGION P&L (Bölge K/Z) (ledger 128) ---
    /** Console → Bölge K/Z: per region the open month, `soFar`, assets, closed months (`totals` snake_case). */
    @GET("workis/console/region-pnl/")
    suspend fun consoleRegionPnl(): ConsoleRegionPnl

    /** `{region, kind (costKinds), amount (as typed, "1250,50"), note}` → `{success, id, message}` | `{success:false, error}`. */
    @POST("workis/console/region-pnl/cost/")
    suspend fun consoleRegionCost(@Body body: kotlinx.serialization.json.JsonObject): MoneyDeskResult

    // --- Console COVERAGE (Kapsama) (ledger 128) ---
    // The web's own JSON (snake_case). Research answers, stored results and batches come back
    // as raw objects: the found firms go to `batch/` exactly as received (CoverageModels.kt).
    /** `?days=` 1…365, the web's 30 by default. */
    @GET("workis/console/coverage/")
    suspend fun consoleCoverage(@Query("days") days: Int = 30): ConsoleCoveragePage

    /** ~60 s — called through the long-timeout instance (`CoverageNet.slow`), never `Graph.api`. */
    @POST("workis/console/coverage/groups/{id}/research/")
    suspend fun consoleCoverageResearchGroup(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    /** `{text}` — an unmet ask in its own words; ~60 s, the long-timeout instance too. */
    @POST("workis/console/coverage/research/")
    suspend fun consoleCoverageResearchText(@Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    /** The stored last research of the group; 404 = none kept. */
    @GET("workis/console/coverage/groups/{id}/found/")
    suspend fun consoleCoverageFound(@Path("id") id: String): kotlinx.serialization.json.JsonObject

    /** `{firms: [raw firm objects]}` → `{success, batch}`. */
    @POST("workis/console/coverage/batch/")
    suspend fun consoleCoverageBatch(@Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    @GET("workis/console/coverage/batch/{id}/")
    suspend fun consoleCoverageBatchState(@Path("id") id: String): kotlinx.serialization.json.JsonObject

    // --- Console MARKET (Pazar) (ledger 128) ---
    /** Console → Pazar (read-only): stats, requests' lifecycle, current accounts, the autonomy lane. */
    @GET("workis/console/market/")
    suspend fun consoleMarket(): ConsoleMarket

    // --- Console SUBSCRIPTIONS (Abonelikler) (ledger 128) ---
    /** Console → Abonelikler: mrr / openTotal / overdue, one row per firm with its invoices. */
    @GET("workis/console/subscriptions/")
    suspend fun consoleSubscriptions(): ConsoleSubscriptions

    /** `{ref}` → `{success, number, message}` — only on an invoice whose status is `issued`. */
    @POST("workis/console/subscriptions/invoices/{id}/paid/")
    suspend fun consoleInvoicePaid(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): MoneyDeskResult

    // --- Console SYSTEM (Sistem) (ledger 128) ---
    /** Ledger 283: an answer the app could not read — `{kind: "decode", path, method, hint}`; the reply is not read. */
    @POST("workis/client-fault/")
    suspend fun clientFault(@Body body: kotlinx.serialization.json.JsonObject): okhttp3.ResponseBody

    /** The app's broken doors, the coordinator alone → `{faults[{id, kind, sentence, hint, lastAt}], count}`. */
    @GET("workis/console/system/faults/")
    suspend fun consoleSystemFaults(): ConsoleFaults

    /** "Bakıldı" on one row; `all` closes every row. The answer is the rows left. */
    @POST("workis/console/system/faults/{id}/seen/")
    suspend fun consoleSystemFaultSeen(@Path("id") id: String): ConsoleFaults

    /** The coordinator alone: pilots, tester links, seals, tokens, webOnly. */
    @GET("workis/console/system/")
    suspend fun consoleSystem(): ConsoleSystemPage

    /** `{action: appoint, email}` · `{action: pages, userId, pages: [key]}` (the FULL list) · `{action: dismiss, userId}`. */
    @POST("workis/console/system/pilots/")
    suspend fun consoleSystemPilots(@Body body: kotlinx.serialization.json.JsonObject): ConsoleSystemPilotsReply

    /** `{emails, platform: android|ios, link ("" = the remembered one), lang}` → `{success, message}`. */
    @POST("workis/console/system/tester-invite/")
    suspend fun consoleSystemTesterInvite(@Body body: kotlinx.serialization.json.JsonObject): ConsoleSystemPilotsReply

    @GET("workis/console/groups/")
    suspend fun consoleGroups(@Query("sector") sector: String? = null): GroupsPage

    /** Coordinator only; the answer is the NEW sector's page. */
    @POST("workis/console/groups/sectors/")
    suspend fun consoleGroupsSectorAdd(@Body body: GroupsSectorAddBody): GroupsPage

    @POST("workis/console/groups/leads-write/")
    suspend fun consoleGroupsLeadsWrite(@Body body: GroupsLeadsWriteBody): GroupsPage

    /** Coordinator only; the answer is the TARGET sector's page. */
    @POST("workis/console/groups/sellers/{mpId}/sector/")
    suspend fun consoleGroupsSellerSector(@Path("mpId") mpId: String, @Body body: GroupsSellerSectorBody): GroupsPage

    @POST("workis/console/groups/add/")
    suspend fun consoleGroupsAdd(@Body body: GroupsAddBody): GroupsPage

    @POST("workis/console/groups/{id}/rename/")
    suspend fun consoleGroupsRename(@Path("id") id: String, @Body body: GroupsRenameBody): GroupsPage

    /** {sector, parentId: id|null} within the sector; {sector, toSectorId, parentId?} across. */
    @POST("workis/console/groups/{id}/move/")
    suspend fun consoleGroupsMove(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): GroupsPage

    @POST("workis/console/groups/{id}/merge/")
    suspend fun consoleGroupsMerge(@Path("id") id: String, @Body body: GroupsMergeBody): GroupsPage

    @POST("workis/console/groups/{id}/delete/")
    suspend fun consoleGroupsDelete(@Path("id") id: String, @Body body: GroupsSectorOnlyBody): GroupsPage

    /** {sector, key, groupId} → an existing group; {sector, key, name, parentId?} → a new one. */
    @POST("workis/console/groups/headings/bind/")
    suspend fun consoleGroupsHeadingBind(@Body body: GroupsHeadingBindBody): GroupsPage

    /** The headings tab (ledger 65): every seller's unbound headings, the targets, the groups a bind may name. */
    @GET("workis/console/groups/headings/")
    suspend fun consoleGroupsHeadings(): GroupsHeadingsPage

    /** Jowi's three for every heading on the tab — one slow call (cached an hour), fetched AFTER the list renders. */
    @GET("workis/console/groups/headings/suggestions/")
    suspend fun consoleGroupsHeadingSuggestions(): GroupSuggestions

    /** Jowi's three for the seller's waiting families (no parameter = every one), one family or one product;
     *  `groups` = the search list for a seat that cannot read the console's. */
    @GET("workis/seller/catalog/group-suggestions/")
    suspend fun catalogGroupSuggestions(@Query("family") family: String? = null, @Query("product") product: String? = null, @Query("seller") seller: String? = null): GroupSuggestions

    /** Ledger 177: `&new=1` with a family or a product → `{newNames: [{name, why}]}` (≤ 3) — the groups Jowi would OPEN. */
    @GET("workis/seller/catalog/group-suggestions/?new=1")
    suspend fun catalogNewGroupNames(@Query("family") family: String? = null, @Query("product") product: String? = null, @Query("seller") seller: String? = null): NewGroupNames

    /** A LIVE product in Genel: the missing group's name `{name, sure?}` → `{success, name}`; 409 `{code: group_exists |
     *  group_similar, error, groups}` (a waiting family goes through the cell door, field `groupDraft`). */
    @POST("workis/seller/catalog/products/{id}/group-draft/")
    suspend fun catalogProductGroupDraft(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): kotlinx.serialization.json.JsonObject

    /** A live band's products into a Workis group `{productIds, groupId}` → `{success, moved, leftShared, group}`. */
    @POST("workis/seller/catalog/bands/move/")
    suspend fun catalogBandMove(@Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): kotlinx.serialization.json.JsonObject

    /** What sellers proposed — every seat of the page reads it, also one that may not write groups. */
    @GET("workis/console/groups/drafts/")
    suspend fun consoleGroupDrafts(): GroupDraftsReply

    /** `{key}` opens it as proposed · `{key, name, toSectorId, parentId?}` corrected · `{key, groupId}` bound to a group. */
    @POST("workis/console/groups/drafts/settle/")
    suspend fun consoleGroupDraftSettle(@Body body: kotlinx.serialization.json.JsonObject): GroupDraftsReply

    @POST("workis/console/groups/{id}/aliases/remove/")
    suspend fun consoleGroupsAliasRemove(@Path("id") id: String, @Body body: GroupsAliasRemoveBody): GroupsPage

    /** Always `?live=0` (ledger 73): counts, uploads, the review tab — `live` arrives empty. The live
     *  rows come band by band (below); the parameterless read stalled the whole box. */
    @GET("workis/seller/catalog/?live=0")
    suspend fun catalog(@Query("seller") seller: String? = null): CatalogPage

    /** One slice of the live bands in tree order; keep reading `cursor = next` until `next` is null. */
    @GET("workis/seller/catalog/bands/")
    suspend fun catalogBands(@Query("cursor") cursor: Int, @Query("step") step: Int = 150, @Query("seller") seller: String? = null): CatalogBandsPage

    /** Ledger 178: the bands of the products an act just touched (≤ 60 ids, comma-joined) — the same band shape,
     *  no `next/done/total`. A product no longer live answers with no band. */
    @GET("workis/seller/catalog/bands/")
    suspend fun catalogBandsFor(@Query("products") products: String, @Query("seller") seller: String? = null): CatalogBandsPage

    /** The rows of one opened band: `src` = `productId:familyId` pairs comma-joined (familyId may be empty, ≤ 60 pairs). */
    @GET("workis/seller/catalog/rows/")
    suspend fun catalogRows(@Query("src") src: String, @Query("seller") seller: String? = null): CatalogRowsPage

    /** The one search box over the whole catalogue — rows, never bands. */
    @GET("workis/seller/catalog/search/")
    suspend fun catalogSearch(@Query("q") q: String, @Query("seller") seller: String? = null): CatalogSearchPage

    /** `source/{iid}/{page}/` read raw (ledger 81): a JPEG for a PDF upload, JSON `{sheet: true, header, rows}` for a
     *  spreadsheet — the caller branches on the Content-Type. The URL is `catalogSourceUrl(…)` (carries `?seller=`). */
    @GET
    suspend fun catalogSourcePage(@Url url: String): retrofit2.Response<okhttp3.ResponseBody>

    @Multipart
    @POST("workis/seller/catalog/upload/")
    suspend fun catalogUpload(
        @Part file: okhttp3.MultipartBody.Part,
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
        @Query("seller") seller: String? = null,
    ): CatalogUploadResult

    @GET("workis/seller/catalog/ingestions/{id}/")
    suspend fun catalogIngestion(@Path("id") id: String, @Query("seller") seller: String? = null): CatalogIngestion

    @GET("workis/seller/catalog/ingestions/{id}/web/")
    suspend fun catalogIngestionWeb(@Path("id") id: String, @Query("seller") seller: String? = null): CatalogWebProgress

    @POST("workis/seller/catalog/ingestions/{id}/web/")
    suspend fun catalogIngestionWebStart(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): CatalogWebProgress

    // the run doors (2026-09-27) — shown only by the row's can* flag; 409 `{error: code}` (resume / cancel) or a server sentence (delete)
    @POST("workis/seller/catalog/ingestions/{id}/resume/")
    suspend fun catalogIngestionResume(@Path("id") id: String, @Query("seller") seller: String? = null): SimpleResult

    @POST("workis/seller/catalog/ingestions/{id}/cancel/")
    suspend fun catalogIngestionCancel(@Path("id") id: String, @Query("seller") seller: String? = null): SimpleResult

    @POST("workis/seller/catalog/ingestions/{id}/delete/")
    suspend fun catalogIngestionDelete(@Path("id") id: String, @Query("seller") seller: String? = null): SimpleResult

    /** `{sections:[n…]}` | `{all:true}` → each ticked section becomes its own child row. */
    @POST("workis/seller/catalog/ingestions/{id}/sections/")
    suspend fun catalogIngestionSections(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): SimpleResult

    /** `{success, family:{…}}` on prod — decoded by `decodeFamily`. */
    @GET("workis/seller/catalog/families/{id}/")
    suspend fun catalogFamily(@Path("id") id: String, @Query("seller") seller: String? = null): kotlinx.serialization.json.JsonObject

    @POST("workis/seller/catalog/families/{id}/approve/")
    suspend fun catalogFamilyApprove(@Path("id") id: String, @Query("seller") seller: String? = null): SimpleResult

    @POST("workis/seller/catalog/families/{id}/reject/")
    suspend fun catalogFamilyReject(@Path("id") id: String, @Query("seller") seller: String? = null): SimpleResult

    @POST("workis/seller/catalog/families/{id}/withdraw/")
    suspend fun catalogFamilyWithdraw(@Path("id") id: String, @Query("seller") seller: String? = null): SimpleResult

    /** name · description · specDel · variantAdd · per-row label/price/currency/delete → the full family. */
    @POST("workis/seller/catalog/families/{id}/cell/")
    suspend fun catalogFamilyCell(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): kotlinx.serialization.json.JsonObject

    @Multipart
    @POST("workis/seller/catalog/families/{id}/image/")
    suspend fun catalogFamilyImage(@Path("id") id: String, @Part image: okhttp3.MultipartBody.Part, @Query("seller") seller: String? = null): SimpleResult

    /** One gallery item: `primary` (images only) · `retire` · `note` ({note} only for note). Serves proposed and approved families alike. */
    @POST("workis/seller/catalog/families/{id}/media/{mediaId}/{action}/")
    suspend fun catalogFamilyMediaAction(
        @Path("id") id: String,
        @Path("mediaId") mediaId: String,
        @Path("action") action: String,
        @Body body: kotlinx.serialization.json.JsonObject,
        @Query("seller") seller: String? = null,
    ): SimpleResult

    /** Adds to the gallery: a photo from the device … */
    @Multipart
    @POST("workis/seller/catalog/families/{id}/media/")
    suspend fun catalogFamilyMediaUpload(
        @Path("id") id: String,
        @Part image: okhttp3.MultipartBody.Part,
        @Query("seller") seller: String? = null,
    ): SimpleResult

    /** … or a YouTube link. */
    @POST("workis/seller/catalog/families/{id}/media/")
    suspend fun catalogFamilyMediaLink(
        @Path("id") id: String,
        @Body body: kotlinx.serialization.json.JsonObject,
        @Query("seller") seller: String? = null,
    ): SimpleResult

    /** "Web'den geleni kaldır" (ledger 155): 200 `{success, cleared:{…, message}}` · 404 `{success:false, error}`. */
    @DELETE("workis/seller/catalog/families/{id}/web/")
    suspend fun catalogFamilyWebClear(@Path("id") id: String, @Query("seller") seller: String? = null): kotlinx.serialization.json.JsonObject

    @POST("workis/seller/catalog/families/{id}/web/")
    suspend fun catalogFamilyWeb(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): SimpleResult

    @POST("workis/seller/catalog/families/{id}/teach/")
    suspend fun catalogFamilyTeach(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): CatalogTeachResult

    /** A product with no catalogue → `{family}`. */
    @POST("workis/seller/catalog/families/")
    suspend fun catalogFamilyCreate(@Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): kotlinx.serialization.json.JsonObject

    /** "Görünenlere iskonto" (ledger 159): `{value, productIds, q?, qProductIds?, dry?}` → `{success, n, pct, was, offerIds}`. */
    @POST("workis/seller/catalog/discount/")
    suspend fun catalogDiscount(@Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): kotlinx.serialization.json.JsonObject

    @POST("workis/seller/catalog/offers/{id}/cell/")
    suspend fun catalogOfferCell(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject, @Query("seller") seller: String? = null): SimpleResult

    @GET("workis/lists/")
    suspend fun lists(@Query("archived") archived: Int? = null): PurchaseListIndex

    // archive a draft (never delete), bring it back, retry a stuck one — 409 carries the sentence
    @POST("workis/lists/{id}/archive/")
    suspend fun listArchive(@Path("id") id: String): ListActionResult

    @POST("workis/lists/{id}/unarchive/")
    suspend fun listUnarchive(@Path("id") id: String): ListActionResult

    @POST("workis/lists/{id}/retry/")
    suspend fun listRetry(@Path("id") id: String): ListActionResult

    /** Takes a request out for quotes back before any award (2026-10-04): the sellers are told, the list is `withdrawn` + archived; 409 carries the sentence. */
    @POST("workis/lists/{id}/withdraw/")
    suspend fun listWithdraw(@Path("id") id: String): ListActionResult

    /** A withdrawn request starts again (2026-11-11, ledger 88): no body → `{success, list}`, `list` is
     *  the NEW draft's row (same rows; no request, quotes or yazışma); 409 = `error`. The old list stays. */
    @POST("workis/lists/{id}/copy/")
    suspend fun listCopy(@Path("id") id: String): ListActionResult

    /** The list's name, by its owner (2026-10-19): a draft or a list out for quotes; `{success, list}`,
     *  400 under two characters, 409 once ordered/closed — `error` carries the sentence. */
    @POST("workis/lists/{id}/rename/")
    suspend fun listRename(@Path("id") id: String, @Body body: ListRenameBody): ListActionResult

    @Multipart
    @POST("workis/lists/upload/")
    suspend fun listUpload(@Part file: okhttp3.MultipartBody.Part): ListCreated

    @POST("workis/lists/sample/")
    suspend fun listSample(): ListCreated

    @GET("workis/lists/{id}/")
    suspend fun listDetail(@Path("id") id: String): PurchaseListDetail

    /** A manual row `{name, qty?, unit?, fromItem?}` — the same door and reply as `listAddProduct`. */
    @POST("workis/lists/{id}/items/")
    suspend fun listAddItem(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): ListItemAdded

    @POST("workis/lists/items/{id}/bind/")
    suspend fun listItemBind(@Path("id") id: String, @Body body: BindBody): BindReply

    /** Jowi's stage (2026-10-20): the row's answer to "Ne için kullanacaksınız?" `{use}` | `{skip: true}` → `{success, card | null}`. */
    /** Ledger 302: the row's own firms — `{firms: [key…]}` (the FULL list) | `{reset: true}` → `{success, askFrom, sendSummary}`. */
    @POST("workis/lists/items/{id}/ask-from/")
    suspend fun listItemAskFrom(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    @POST("workis/lists/items/{id}/use/")
    suspend fun listItemUse(@Path("id") id: String, @Body body: UseBody): UseReply

    /** One spec of a sourced row's card (ledger 127): `{label, value}` → `{success, card}`; `value: ""` takes the
     *  answer back. 400 `unknown_spec` | `sent`, 404 not yours / not a draft. */
    @POST("workis/lists/items/{id}/spec/")
    suspend fun listItemSpec(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): UseReply

    /** `{urgent: true|false}` on a draft's row (2026-10-29, ledger 79) — the buyer's "acele". */
    @POST("workis/lists/items/{id}/edit/")
    suspend fun listItemEdit(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    @POST("workis/lists/items/{id}/delete/")
    suspend fun listItemDelete(@Path("id") id: String): SimpleResult

    @GET("workis/lists/items/{id}/search/")
    suspend fun listItemSearch(@Path("id") id: String, @Query("q") q: String): PLSearchResults

    /** The catalogue search for a NEW row before it exists (2026-10-05) — the per-row search's rows, prices null for a buyer. */
    @GET("workis/lists/search/")
    suspend fun listsSearch(@Query("q") q: String): PLSearchResults

    /** A product row `{cpid, sellerId?, sku?, q?, fromItem?}` → `{matched, item_id, needs_variant, askUse}` (2026-10-02 / -20). */
    @POST("workis/lists/{id}/items/")
    suspend fun listAddProduct(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): ListItemAdded

    // "Tedarikçilerim" (ledgers 308 / 309): every door answers a raw object, read by hand in SupplierModels.kt.
    // A key may hold a colon ("vp:…"); it is written into the path as it is.
    @GET("workis/suppliers/")
    suspend fun suppliers(): kotlinx.serialization.json.JsonObject

    /** `{invoice{…}, email?, phone?, note?}` | `{reading, …}` → `{success, supplier, created, joined, already, notice}`. */
    @POST("workis/suppliers/")
    suspend fun supplierSave(@Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    /** The older road: the plate itself (PDF / JPG / PNG, ≤ 5 MB) with the buyer's own words. */
    @Multipart
    @POST("workis/suppliers/")
    suspend fun supplierSavePlate(
        @Part plate: okhttp3.MultipartBody.Part,
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
    ): kotlinx.serialization.json.JsonObject

    @Multipart
    @POST("workis/suppliers/read-plate/")
    suspend fun supplierReadPlate(@Part plate: okhttp3.MultipartBody.Part): kotlinx.serialization.json.JsonObject

    /** `{taxNumber}` | `{name}` → `{firms[{key, name, listed, canAdd}]}`. */
    @POST("workis/suppliers/lookup/")
    suspend fun supplierLookup(@Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    @POST("workis/suppliers/add/")
    suspend fun supplierJoin(@Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    /** `{only}`; only the seat that binds the firm may write it (403 `seat`). */
    @POST("workis/suppliers/default/")
    suspend fun supplierDefault(@Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    @POST("workis/suppliers/{key}/")
    suspend fun supplierEdit(@Path("key") key: String, @Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    @Multipart
    @POST("workis/suppliers/{key}/plate/")
    suspend fun supplierPlate(@Path("key") key: String, @Part plate: okhttp3.MultipartBody.Part): kotlinx.serialization.json.JsonObject

    /** Closes the bond; the record, the past requests and the orders stay. */
    @POST("workis/suppliers/{key}/remove/")
    suspend fun supplierRemove(@Path("key") key: String): kotlinx.serialization.json.JsonObject

    @GET("workis/lists/items/{id}/variants/")
    suspend fun listItemVariants(@Path("id") id: String, @Query("cpid") cpid: String): PLVariantList

    @POST("workis/lists/{id}/note/")
    suspend fun listNote(@Path("id") id: String, @Body body: NoteBody): SimpleResult

    /** Ledger 123: `{text}` → `{reading}` (422 = not about this) · the reading's `record` as it came → `{quoteFrom}`. Draft only. */
    @POST("workis/lists/{id}/quote-from/")
    suspend fun listQuoteFrom(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): QuoteFromResult

    @POST("workis/lists/{id}/request-quotes/")
    suspend fun listRequestQuotes(@Path("id") id: String, @Body body: RequestQuotesBody): RequestQuotesResult

    @POST("workis/lists/{id}/chase/")
    suspend fun listChase(@Path("id") id: String): SimpleResult

    @POST("workis/lists/{id}/award/")
    suspend fun listAward(@Path("id") id: String): AwardResult

    /** The buyer's reason, saved by its own door before the award and after it (ledger 100): `{decisionNote}` (≤ 1000; "" clears). */
    @POST("workis/lists/{id}/decision-note/")
    suspend fun listDecisionNote(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): DecisionNoteResult

    /** The reason sentence for the picks AS THEY STAND (ledger 100): `{selections}` in the award's shape; reads only, quoting lists only. */
    @POST("workis/lists/{id}/reason/")
    suspend fun listReason(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): ReasonResult

    /** `{selections: {itemId: {skip: true}}}` leaves those items on the list (2026-10-01); at least one is ordered (400). */
    @POST("workis/lists/{id}/award/")
    suspend fun listAwardSelections(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): AwardResult

    /** Always `?offers=0` (ledger 74): the parameterless door carried the seller's whole live catalogue
     *  (`offers`, the web form's product picker) at every sign-in — 233 KB / 3–4.6 s on GELİŞİM with no
     *  invitation at all. The app's quote form prices the invitation's own lines and has no picker;
     *  the product list, if ever needed, is `GET seller/offers/` read when a form opens, never here. */
    /** A new list from the items the award left out (2026-10-29): `{carry}` → `{listId, invited, carried[], message}`; 400 + a sentence when closed. */
    @POST("workis/lists/{id}/requote-skipped/")
    suspend fun listRequoteSkipped(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): RequoteResult

    /** Ledger 202: may this seat open a phone order, the earlier customers, the standard terms. */
    @GET("workis/seller/phone-order/")
    suspend fun phoneOrderForm(): PhoneOrderForm

    /** `{buyer, lines[{sku, qty, unitPrice}], vadeDays, leadTimeDays?, terms?, note}` → the opened order; 409 / 400 `{code, error}`. */
    @POST("workis/seller/phone-order/")
    suspend fun phoneOrderOpen(@Body body: kotlinx.serialization.json.JsonObject): PhoneOrderOpened

    /** Ledger 205: `{lines: [{id, qty, unitPrice}], note}` — only the changed lines; `lines: []` = the figures stand. */
    @POST("workis/seller/phone-order/{orderId}/correct/")
    suspend fun phoneOrderCorrect(@Path("orderId") orderId: String, @Body body: kotlinx.serialization.json.JsonObject): PhoneOrderCorrected

    /** The seller's own published products — read when the phone-order form opens, never with the invitations. */
    @GET("workis/seller/offers/")
    suspend fun sellerOffers(): SellerOffers

    @GET("workis/seller/invitations/?offers=0")
    suspend fun sellerInvitations(): SellerInvitations

    /** Ledger 238: the standing price permissions that stand now. */
    @GET("workis/seller/standing/")
    suspend fun sellerStanding(): StandingBoard

    /** Forward only — orders already placed stand. → the list after it + `message`. */
    @POST("workis/seller/standing/{quoteId}/revoke/")
    suspend fun sellerStandingRevoke(@Path("quoteId") quoteId: String): StandingBoard

    @POST("workis/seller/invitations/{id}/quote/")
    suspend fun sellerQuote(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): QuoteSubmitResult

    @Streaming
    @POST("workis/seller/invitations/{id}/quote/preview/")
    suspend fun sellerQuotePreview(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): okhttp3.ResponseBody

    @POST("workis/seller/invitations/{id}/quote/revise/")
    suspend fun sellerQuoteRevise(@Path("id") id: String): SimpleResult

    /** The quote form as typed, kept SERVER-side (a colleague seat sees it) → `{draft, at}`; the stored draft is snake_case. */
    @GET("workis/seller/invitations/{id}/quote/draft/")
    suspend fun sellerQuoteDraft(@Path("id") id: String): kotlinx.serialization.json.JsonObject

    /** Autosave with the send body; Send clears it server-side. */
    @POST("workis/seller/invitations/{id}/quote/draft/")
    suspend fun sellerQuoteDraftSave(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): kotlinx.serialization.json.JsonObject

    /** Jowi's rewrite of a note / letter — a suggestion the user applies or ignores (never automatic). */
    @POST("workis/text/polish/")
    suspend fun textPolish(@Body body: TextBody): PolishResult

    // --- Ekip: a firm's colleagues (API_CONTRACT "Team seats"); dark while the switch is off ---
    @GET("workis/team/")
    suspend fun team(): Team

    @POST("workis/team/invite/")
    suspend fun teamInvite(@Body body: TeamInviteBody): Team

    @POST("workis/team/invitations/{id}/cancel/")
    suspend fun teamInvitationCancel(@Path("id") id: String): Team

    @POST("workis/team/seats/{userId}/remove/")
    suspend fun teamSeatRemove(@Path("userId") userId: String): Team

    /** Admin seat only; the admin seat's OWN scope can never be changed (400 `admin_scope`). */
    @POST("workis/team/seats/{userId}/scope/")
    suspend fun teamSeatScope(@Path("userId") userId: String, @Body body: TeamScopeBody): Team

    /** The person's own invitations — one of the writes a view seat may still make. */
    @GET("workis/team/invitations/mine/")
    suspend fun myInvitations(): MyInvitations

    @POST("workis/team/invitations/{id}/accept/")
    suspend fun acceptInvitation(@Path("id") id: String, @Body body: InvitationAcceptBody): InvitationAcceptResult

    /** The invitation behind a LINK (ledger 188) — the token is the UUID after `/davet/`, lower-case. */
    @GET("workis/team/invitations/link/{token}/")
    suspend fun linkInvitation(@Path("token") token: String): LinkInvitation

    @POST("workis/team/invitations/link/{token}/accept/")
    suspend fun acceptLinkInvitation(@Path("token") token: String, @Body body: InvitationAcceptBody): InvitationAcceptResult

    // --- "the missing doors" (2026-09-30): badges · Cari · Takvim · the carrier seat — money a JSON number ---
    /** The web menu poll verbatim; read once per Pazar visit, no timer. */
    @GET("workis/badges/")
    suspend fun badges(): PartnerBadges

    /** Ledger 223: entering a page reads its notices — `{page}` → `badges/`'s shape. The correspondence bells are not touched. */
    @POST("workis/badges/seen/")
    suspend fun badgesSeen(@Body body: kotlinx.serialization.json.JsonObject): PartnerBadges

    @GET("workis/ledger/")
    suspend fun ledger(@Query("firm") firm: String? = null): LedgerReply

    /** Ledger 164, the open invoice's doors: `collected` `{ref?}` · `paid-declared` `{ref?}` · `official` `{number}` →
     *  `{success, message, invoice}`; 400 `{error}`. */
    @POST("workis/invoices/{id}/{door}/")
    suspend fun invoiceAction(@Path("id") id: String, @Path("door") door: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    @GET("workis/calendar/")
    suspend fun calendar(): CalendarBoard

    /** Carrier seat only: open jobs + own shipments (§7.1 — never the goods' prices). */
    @GET("workis/cargo/")
    suspend fun cargoBoard(): CargoBoard

    /** Ledger 280: the carrier's service area — the picked districts, its provinces and the server's pick list. */
    @GET("workis/cargo/area/")
    suspend fun cargoArea(): CargoAreaAnswer

    /** `{serviceArea, cities[], districts[]}` — only the keys sent are written; `districts` replaces the whole list. */
    @POST("workis/cargo/area/")
    suspend fun cargoAreaSave(@Body body: kotlinx.serialization.json.JsonObject): CargoAreaAnswer

    /** The Workis tariff, read only: the price of a job from the pool. */
    @GET("workis/cargo/tariff/")
    suspend fun cargoTariff(): CargoTariffAnswer

    /** 30 days back, 60 on: the day's load against the fleet's capacity and the carrier's last shipments. */
    @GET("workis/cargo/calendar/")
    suspend fun cargoCalendar(): CargoCalendarAnswer

    @GET("workis/cargo/reviews/")
    suspend fun cargoReviews(): CargoReviewsAnswer

    /** `{text}` (ten characters at least) → `{status, reviews}`; a refusal is the server's sentence. */
    @POST("workis/cargo/reviews/{id}/object/")
    suspend fun cargoReviewObject(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): CargoReviewsAnswer

    /** Ledger 176: the transport requests this carrier was asked to price (empty while the switch is off). */
    @GET("workis/cargo/transport/")
    suspend fun cargoTransport(): TransportBoard

    /** `{price, currency, legs[{vehicle, note?}], note?, combinedTotal?}`; sent again while open it replaces the
     *  earlier quote. Refusals `{error, code}`: price · currency · vehicle · combined (400), closed (409), not_found (404). */
    @POST("workis/cargo/transport/{id}/quote/")
    suspend fun cargoTransportQuote(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): TransportQuoteResult

    /** Ledger 198: the carrier's shipments still to be collected and the jobs it offered its drivers (`crew_offer.board`). */
    @GET("workis/cargo/offers/")
    suspend fun cargoOffers(): CrewOfferBoard

    /** Ledger 198: `{action: "offer", drivers, price, currency?, note?}` · `{action: "assign", id, vehicleId?}` ·
     *  `{action: "withdraw"}` → the board again. Refusals `{error}` (400 · 404 · 409); a 409 on `assign` may carry
     *  `vehicles[{id, plate}]` — the driver stands on several vehicles, the plate is asked. */
    @POST("workis/cargo/shipments/{id}/offer/")
    suspend fun cargoShipmentOffer(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): CrewOfferBoard

    /** The buyer accepts one transport quote (order stage `job.kind == "transport"`); 409 `closed` once chosen. */
    @POST("workis/transport/{requestId}/quotes/{quoteId}/accept/")
    suspend fun transportQuoteAccept(@Path("requestId") requestId: String, @Path("quoteId") quoteId: String): SimpleResult

    /** Ledger 297: the buyer asks this carrier for a lower price · declines the quote; body `{note?}` (≤ 400). 409 `waiting` while one ask waits. */
    @POST("workis/transport/{requestId}/quotes/{quoteId}/{act}/")
    suspend fun transportQuoteSay(@Path("requestId") requestId: String, @Path("quoteId") quoteId: String, @Path("act") act: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** Ledger 297: the carrier's "my price stands" → the board again (+ `message`); 409 `nothing` when no ask waits. */
    @POST("workis/cargo/transport/{id}/stand/")
    suspend fun cargoTransportStand(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): SimpleResult

    /** First accept wins — 409 carries the server's "somebody was faster". */
    @POST("workis/cargo/jobs/{orderId}/accept/")
    suspend fun cargoAccept(@Path("orderId") orderId: String): CargoActionResult

    /** `status` only from the shipment's `nextStatuses`; delivery is never this door. */
    @POST("workis/cargo/shipments/{id}/status/")
    suspend fun cargoStatus(@Path("id") id: String, @Body body: CargoStatusBody): CargoActionResult

    /** Before pickup only (`canDrop`). */
    @POST("workis/cargo/shipments/{id}/drop/")
    suspend fun cargoDrop(@Path("id") id: String, @Body body: CargoDropBody): CargoActionResult

    /** The label's QR is the WSH number; 403 unless the shipment is the carrier's own. */
    @GET("workis/cargo/scan/")
    suspend fun cargoScan(@Query("code") code: String): CargoScanReply

    /** The receiver's 6-digit code closes the delivery. */
    @POST("workis/shipments/{id}/deliver/")
    suspend fun cargoDeliver(@Path("id") id: String, @Body body: CargoDeliverBody): CargoActionResult

    // the job's SEVK LİSTESİ (2026-10-03) is a PDF door: `workis/cargo/jobs/{orderId}/dispatch-list/` through PdfViewerDialog

    /** Vehicles + runs (2026-10-03, slice 5): the carrier's active vehicles. */
    @GET("workis/cargo/vehicles/")
    suspend fun cargoVehicles(): CargoVehiclesReply

    /** Add or update; 400 "Plate is required." / "This plate is already registered." */
    @POST("workis/cargo/vehicles/")
    suspend fun cargoVehicleSave(@Body body: kotlinx.serialization.json.JsonObject): CargoActionResult

    /** Soft — runs and shipments keep the plate. */
    @POST("workis/cargo/vehicles/{id}/retire/")
    suspend fun cargoVehicleRetire(@Path("id") id: String): CargoActionResult

    /** Today's and tomorrow's runs, per vehicle. */
    @GET("workis/cargo/runs/")
    suspend fun cargoRuns(): CargoRunsReply

    @POST("workis/cargo/runs/plan/")
    suspend fun cargoRunsPlan(@Body body: CargoPlanBody): CargoPlanReply

    /** A pickup tick only — a dropoff is refused (400): it closes through the OTP delivery door. */
    @POST("workis/cargo/runs/{id}/stops/")
    suspend fun cargoRunStop(@Path("id") id: String, @Body body: CargoStopBody): CargoStopReply

    // --- ledger 187: the driver seat, the carrier's drivers, the inner correspondence ---

    /** The driver's own screen; 404 with a sentence for an account that is no driver. */
    @GET("workis/cargo/driver/")
    suspend fun cargoDriverHome(): DriverHome

    /** The switch: available ⇄ busy → `{driver}`. */
    @POST("workis/cargo/driver/")
    suspend fun cargoDriverAvailable(@Body body: DriverAvailableBody): DriverReply

    /** Ledger 198: the driver's word on an offer `{accept: true, note?}` | `{decline: true, note?}` → the driver's home again.
     *  Refusals `{error}`: closed (409) · not_found (404). */
    @POST("workis/cargo/driver/offers/{id}/")
    suspend fun cargoDriverOffer(@Path("id") id: String, @Body body: kotlinx.serialization.json.JsonObject): DriverHome

    @GET("workis/cargo/drivers/")
    suspend fun cargoDrivers(): CargoDriversBoard

    /** `{name, phone, email?}` (invitation; ledger 188: the address optional) · `{self: true, phone}` · `{id, name, phone}` ·
     *  `{id, invite: true, name, phone}` (a new invitation for an `inviteGone` row) → 201 `{driver}`. */
    @POST("workis/cargo/drivers/")
    suspend fun cargoDriverSave(@Body body: kotlinx.serialization.json.JsonObject): DriverReply

    /** Switched off, never deleted; 409 with the sentence while it has work on the road. */
    @POST("workis/cargo/drivers/{id}/retire/")
    suspend fun cargoDriverRetire(@Path("id") id: String): CargoActionResult

    @GET("workis/cargo/shipments/{id}/crew/")
    suspend fun cargoCrew(@Path("id") id: String): CrewTalk

    /** One turn → the whole room again (201); an empty text is the server's 400 sentence. */
    @POST("workis/cargo/shipments/{id}/crew/")
    suspend fun cargoCrewPost(@Path("id") id: String, @Body body: CrewPostBody): CrewTalk

    // --- what moved (2026-10-03): one aggregate reading, compared per scope — `ChangeStamps` ---
    @GET("workis/changes/")
    suspend fun changes(): ChangeStampsReply

    // push (2026-10-03): this device asks to be told when a scope moved — `PushService`
    @POST("workis/push/register/")
    suspend fun pushRegister(@Body body: PushRegisterBody): PushReply

    @POST("workis/push/unregister/")
    suspend fun pushUnregister(@Body body: PushUnregisterBody): PushReply

    // --- §10.2 agreement re-acceptance (every seat) ---
    @GET("workis/agreement/pending/")
    suspend fun agreementPending(): AgreementPending

    @POST("workis/agreement/accept/")
    suspend fun agreementAccept(@Body body: AcceptAgreementBody): SimpleResult

    // --- ask jowi (seat-aware; one AskThread per user, shared with the web drawer) ---
    @POST("workis/ask/")
    suspend fun ask(@Body body: AskBody): AskResponse

    /** Ledger 119: a question with a photo — `image` + the same fields as form values (`q` may be empty). */
    @Multipart
    @POST("workis/ask/")
    suspend fun askPhoto(
        @Part image: okhttp3.MultipartBody.Part,
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
    ): AskResponse

    /** Compose-time rewrite — the caller falls back to the typed text on failure/timeout. */
    @POST("workis/ask/preview/")
    suspend fun askPreview(@Body body: AskPreviewBody): AskPreview

    @GET("workis/ask/history/")
    suspend fun askHistory(): AskHistory

    /** The archive, paged backwards: `before` = the previous page's `nextBefore`, null on the first page. */
    @GET("workis/ask/history/?archived=1")
    suspend fun askHistoryArchived(@Query("before") before: String?, @Query("limit") limit: Int = 40): AskHistory

    /** "Arşivle": nothing is deleted — the open history moves to the archive and a new one starts. */
    @POST("workis/ask/history/archive/")
    suspend fun askHistoryArchive(): SimpleResult

    // a written record is never deleted (2026-09-18): a turn is WITHDRAWN into a
    // stub in its place, and can come back
    /** Ledger 105: a full match run against today's catalogue (seconds); empty body. */
    @POST("workis/ask/history/{id}/rematch/")
    suspend fun askRematch(@Path("id") id: String): AskRematchResult

    @POST("workis/ask/history/{id}/hide/")
    suspend fun askHide(@Path("id") id: String): AskHideResult

    @POST("workis/ask/history/{id}/unhide/")
    suspend fun askUnhide(@Path("id") id: String): AskUnhideResult

    /** 👍/👎 on a knowledge-backed answer; first verdict wins (rated: false afterwards). */
    @POST("workis/ask/like/")
    suspend fun askLike(@Body body: AskLikeBody): AskLikeResult

    /** A need card's answer (2026-10-03): the same `kind: "need"` shape again — `kind: "list"` once built. */
    @POST("workis/ask/need/{needId}/answer/")
    suspend fun askNeedAnswer(@Path("needId") needId: String, @Body body: AskNeedAnswerBody): AskResponse

    /** "Listeyi kur": `{kind: "list", listId, listStage, listTitle, listUrl, answer}`; a second call returns the same list. */
    /** `{into}` appends to that open draft, `{newTitle}` names a new list, `{}` = the server's default (ledger 54); the reply adds `appended`. */
    @POST("workis/ask/need/{needId}/build/")
    suspend fun askNeedBuild(@Path("needId") needId: String, @Body body: AskNeedBuildBody = AskNeedBuildBody()): AskResponse

    /** The earnings guide as Markdown sections (public). */
    @GET("workis/expert/guide/")
    suspend fun expertGuide(): ExpertGuide
}
