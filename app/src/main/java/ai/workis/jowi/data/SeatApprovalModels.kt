package ai.workis.jowi.data

import kotlinx.serialization.Serializable

/**
 * The preparing seat (ledger 188, Django `services/seat_approval.py`). Its three sends —
 * `lists/{id}/request-quotes/`, `seller/invitations/{id}/quote/`, `lists/{id}/award/` — do NOT
 * go out: the door answers 202 `{success, code: "sent_for_approval", message, approvalId}` with
 * no `held`, `invitation` or `orderIds`. The app prints the sentence and re-reads; nothing moved.
 *
 * `GET approvals/seat/` is what waits for a full seat's yes: a full seat reads every row, the
 * asker its own. `POST approvals/seat/{id}/approve|decline|withdraw/ {note?}` answers
 * `{success, message, waiting, canApprove}`; a refusal (409 `changed` · 409 `gone` · 403
 * `need_full` · 403 `not_yours` · 404 · 400 the act's own) carries `{error, code}` and NO board.
 * Ids are UUID strings on the wire (`str(row.id)`, `str(row.object_id)`); FlexString anyway.
 */
object SeatApproval {
    /** A send that did not go out: it waits for a full seat's yes. */
    const val SENT = "sent_for_approval"

    /** The decline's body: `{note}` only when something was written. */
    fun declineBody(note: String?): Map<String, String> =
        note?.trim()?.takeIf { it.isNotEmpty() }?.let { mapOf("note" to it) } ?: emptyMap()

    /** "hazırlayan Ayşe Kaya · 20.12.2026 14:02" — `when` already formatted by the caller. */
    fun byline(word: String, by: String?, `when`: String?): String = listOfNotNull(
        by?.takeIf { it.isNotBlank() }?.let { "$word $it" },
        `when`?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    /** The Panel's Onaylar count: `counts.total` when above zero, else the seat board's rows
     *  (a preparing seat's own sends are not ITS decisions, so they are not in `counts`). */
    fun doorCount(countsTotal: Int, seatRows: Int): Int = if (countsTotal > 0) countsTotal else seatRows
}

@Serializable
data class SeatApprovalRow(
    @Serializable(with = FlexString::class) val id: String? = null,
    /** list_rfq · quote_send · list_award — read only to pick the screen "Aç" opens. */
    val act: String? = null,
    val actLabel: String? = null,
    val label: String? = null,
    val askedBy: String? = null,
    val askedAt: String? = null,
    @Serializable(with = FlexString::class) val objectId: String? = null,
    /** The content moved after it was asked: a yes would send nothing (409 `changed`). */
    val changed: Boolean? = null,
    val canApprove: Boolean? = null,
    val canWithdraw: Boolean? = null,
    /** Ledger 299: where the send stands — the approver READS there, the yes stays on Onaylar. */
    @Serializable(with = WorkisTargetTolerant::class) val target: WorkisTarget? = null,
    @Serializable(with = TurnTolerant::class) val turn: Boolean? = null,
) {
    /** The list this row is about; null for a quote (its screen is the seller's requests). */
    val listId: String?
        get() = objectId?.takeIf { (act == "list_rfq" || act == "list_award") && it.isNotEmpty() }
}

/** `GET approvals/seat/` and the 2xx answer of every decision on it. */
@Serializable
data class SeatApprovals(
    val success: Boolean? = null,
    val message: String? = null,
    val error: String? = null,
    val code: String? = null,
    val waiting: List<SeatApprovalRow>? = null,
    val canApprove: Boolean? = null,
)
