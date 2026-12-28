package ai.workis.jowi.data

import ai.workis.jowi.R

/**
 * The order screens tell Jowi what they draw (ledger 239): the server's screen id `partner.orders`, what is
 * open on it (`view`: list | order | buy_again, `po`) and the screen's OWN labels in the reader's language.
 * The lists name every control the screen CAN draw; the one tinted action is `primary`. `s` resolves a
 * string resource (the composition's context), so the lists stay testable.
 */
object TradeScreenLabels {
    const val SCREEN = "partner.orders"

    /** Siparişler: the list, its filters and the doors of a card. */
    fun orders(s: (Int) -> String): List<VisibleItem> =
        listOf(vis(s(R.string.orders_screen_title)), vis(s(R.string.ob_filters))) +
            listOf(
                R.string.clear_filter, R.string.order_ready_action, R.string.order_ready_seller, R.string.cargo_level_action,
                R.string.order_fund, R.string.order_line_received, R.string.order_rate_carrier, R.string.order_driver_call,
                R.string.buy_again,
            ).map { vis(s(it), VisStyle.SECONDARY) } +
            listOf(
                R.string.order_po_form_pdf, R.string.shipment_label_pdf, R.string.thread_open, R.string.contract_open,
                R.string.cari_title, R.string.order_delivery_code,
            ).map { vis(s(it)) }

    /** One order's page: the "sıra sizde" actions and the order's doors. */
    fun orderStage(s: (Int) -> String): List<VisibleItem> =
        listOf(
            R.string.order_ready_action, R.string.order_ready_seller, R.string.ap_confirm_delivery, R.string.ap_object,
            R.string.ap_object_withdraw, R.string.transport_accept, R.string.invoice_pay, R.string.order_fund, R.string.buy_again,
        ).map { vis(s(it), VisStyle.SECONDARY) } +
            listOf(
                R.string.stage_job_terms, R.string.stage_job_contract, R.string.stage_delivery_date, R.string.stage_handover,
                R.string.stage_invoice, R.string.cari_due, R.string.total_label, R.string.order_delivery_code,
                R.string.thread_open, R.string.contract_open, R.string.cari_title,
            ).map { vis(s(it)) }

    /** "Tekrar al": only the doors the server opened are named. */
    fun buyAgain(s: (Int) -> String, canOrder: Boolean, canAsk: Boolean, askBinds: Boolean?): List<VisibleItem> = buildList {
        add(vis(s(R.string.buy_again))); add(vis(s(R.string.qty_field)))
        if (canOrder) {
            add(vis(s(R.string.buy_again_order_now), VisStyle.PRIMARY))
            if (canAsk) add(vis(s(R.string.buy_again_ask_anyway), VisStyle.SECONDARY))
        } else if (canAsk) {
            if (askBinds == false) add(vis(s(R.string.buy_again_ask_seller), VisStyle.PRIMARY))
            else {
                add(vis(s(R.string.buy_again_send_seller), VisStyle.PRIMARY))
                if (askBinds == true) { add(vis(s(R.string.buy_again_new_price), VisStyle.SECONDARY)); add(vis(s(R.string.buy_again_total))) }
            }
        }
        add(vis(s(R.string.add_to_list), VisStyle.SECONDARY)); add(vis(s(R.string.buy_again_which_list))); add(vis(s(R.string.close_lead)))
    }
}
