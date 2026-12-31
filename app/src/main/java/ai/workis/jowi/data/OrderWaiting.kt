package ai.workis.jowi.data

/**
 * "One job, one page" (ledger 301): what waits on ONE order, drawn on that order's page at the step the server
 * names (`target.step`) — the answer to an objection, the return request, the return decision, the warranty
 * decision, the new delivery date and the cancellation on delay. The rows are the Onaylar inbox's own
 * (`GET approvals/`); nothing is derived here but which of them belong to this order: `orderId` for a late
 * delivery, `target.id` for a line row, and for a row with no target (the return right) its `orderId` (the order's
 * number only on an older server).
 * `inspection` and `fund` are not repeated — the page's own job (`lines`, `fund`) carries them.
 */
data class OrderWaitRow(
    /** overdue · objection · returnDecision · warranty · returnOffer */
    val kind: String,
    /** "" = no step is named: drawn after the steps. */
    val step: String,
    val line: ApLine? = null,
    val overdue: ApOverdue? = null,
)

object OrderWaiting {
    fun rows(inbox: Approvals?, orderId: String, po: String?): List<OrderWaitRow> {
        if (inbox == null || orderId.isEmpty()) return emptyList()
        fun mine(t: WorkisTarget?) = t?.kind == "order" && t.id == orderId
        val out = mutableListOf<OrderWaitRow>()
        inbox.overdue.orEmpty().filter { it.orderId == orderId }.forEach { out += OrderWaitRow("overdue", it.target?.step.orEmpty(), overdue = it) }
        inbox.objection.orEmpty().filter { mine(it.target) }.forEach { out += OrderWaitRow("objection", it.target?.step.orEmpty(), line = it) }
        inbox.returnDecision.orEmpty().filter { mine(it.target) }.forEach { out += OrderWaitRow("returnDecision", it.target?.step.orEmpty(), line = it) }
        inbox.warranty.orEmpty().filter { mine(it.target) }.forEach { out += OrderWaitRow("warranty", it.target?.step.orEmpty(), line = it) }
        // a right, not a move: the server names no place for it — it is this order's by `orderId` (ledger 303);
        // the order's number only while the field is absent (an older server)
        inbox.returnOffer.orEmpty().filter { l ->
            if (!l.orderId.isNullOrEmpty()) l.orderId == orderId else !po.isNullOrEmpty() && l.po == po
        }.forEach { out += OrderWaitRow("returnOffer", "", line = it) }
        return out
    }

    fun at(rows: List<OrderWaitRow>, step: String?): List<OrderWaitRow> = if (step.isNullOrEmpty()) emptyList() else rows.filter { it.step == step }

    /** A row whose step the page does not draw falls to the end with the unplaced ones, never off the screen. */
    fun unplaced(rows: List<OrderWaitRow>, known: List<String>): List<OrderWaitRow> = rows.filter { it.step.isEmpty() || it.step !in known }
}
