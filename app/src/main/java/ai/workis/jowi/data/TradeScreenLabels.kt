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

    const val QUOTES = "seller.quotes"
    const val LISTS = "buyer.lists"
    const val LIST_DETAIL = "buyer.list_detail"
    /** The screens whose snapshot `ScreenContext` drops when another page comes on. */
    const val APPROVALS = "partner.approvals"
    const val LEDGER = "partner.ledger"
    const val CARGO = "carrier.cargo"
    val ALL = setOf(SCREEN, QUOTES, LISTS, LIST_DETAIL, APPROVALS, LEDGER, CARGO)

    // Ledger 250: Onaylar, Cari and Kargo name the group titles and doors each page CAN draw. No primary on these
    // three — money and decision pages tint nothing by themselves.

    /** Onaylar (`page: "onaylar"`): every decision the page can ask for. */
    fun approvals(s: (Int) -> String): List<VisibleItem> = listOf(
        vis(s(R.string.approvals_title)), vis(s(R.string.ap_seat_mine)), vis(s(R.string.ap_seat_approve), VisStyle.SECONDARY),
        vis(s(R.string.ap_seat_decline), VisStyle.SECONDARY), vis(s(R.string.ap_seat_withdraw), VisStyle.SECONDARY),
        vis(s(R.string.ap_seat_open), VisStyle.SECONDARY), vis(s(R.string.ap_award)), vis(s(R.string.ap_outward)),
        vis(s(R.string.ap_outward_send), VisStyle.SECONDARY), vis(s(R.string.ap_fund)), vis(s(R.string.order_fund), VisStyle.SECONDARY),
        vis(s(R.string.ap_overdue)), vis(s(R.string.ap_overdue_accept), VisStyle.SECONDARY),
        vis(s(R.string.ap_overdue_cancel), VisStyle.SECONDARY), vis(s(R.string.ap_inspection)),
        vis(s(R.string.ap_confirm_delivery), VisStyle.SECONDARY), vis(s(R.string.ap_object), VisStyle.SECONDARY),
        vis(s(R.string.ap_object_withdraw), VisStyle.SECONDARY), vis(s(R.string.ap_objection)),
        vis(s(R.string.ap_resolve), VisStyle.SECONDARY), vis(s(R.string.ap_reduction)), vis(s(R.string.ap_return), VisStyle.SECONDARY),
        vis(s(R.string.ap_reject), VisStyle.SECONDARY), vis(s(R.string.ap_return_decision)), vis(s(R.string.ap_approve), VisStyle.SECONDARY),
        vis(s(R.string.ap_call_cargo), VisStyle.SECONDARY), vis(s(R.string.ap_warranty)), vis(s(R.string.ap_repair)),
        vis(s(R.string.ap_replace)), vis(s(R.string.ap_return_offer)), vis(s(R.string.ap_return_request), VisStyle.SECONDARY),
        vis(s(R.string.inspection_open)), vis(s(R.string.ap_window_ends)), vis(s(R.string.ap_release_due)), vis(s(R.string.ap_objected)),
        vis(s(R.string.ap_with_coordinator)), vis(s(R.string.satisfaction_title)),
    )

    /** Cari (`page: "ledger"`): the accounts, an invoice's words and its two declarations. */
    fun ledger(s: (Int) -> String): List<VisibleItem> = listOf(
        vis(s(R.string.cari_title)), vis(s(R.string.cari_open_invoices)), vis(s(R.string.cari_balance)), vis(s(R.string.cari_invoiced)),
        vis(s(R.string.cari_paid)), vis(s(R.string.cari_as_seller)), vis(s(R.string.cari_as_buyer)), vis(s(R.string.cari_due)),
        vis(s(R.string.cari_overdue)), vis(s(R.string.cari_disputed)), vis(s(R.string.cari_payee)),
        vis(s(R.string.cari_declare_paid), VisStyle.SECONDARY), vis(s(R.string.cari_collected), VisStyle.SECONDARY),
        vis(s(R.string.cari_official_no)), vis(s(R.string.cari_ref_hint)), vis(s(R.string.cari_fee_accrued)),
        vis(s(R.string.cari_workis_invoices)), vis(s(R.string.cari_status_paid)),
    )

    /** Kargo, the carrier's page (`page: "kargo"`): open jobs, own shipments and what each step asks for. */
    fun cargo(s: (Int) -> String): List<VisibleItem> = listOf(
        vis(s(R.string.cargo_title)), vis(s(R.string.cargo_scan), VisStyle.SECONDARY), vis(s(R.string.cargo_runs)),
        vis(s(R.string.cargo_area_fleet)), vis(s(R.string.transport_title)),
        vis(s(R.string.cargo_pile_mine)), vis(s(R.string.cargo_pile_open)), vis(s(R.string.cargo_pile_done)),
        vis(s(R.string.cargo_order_thread)), vis(s(R.string.cargo_directions)), vis(s(R.string.cargo_docs)),
        vis(s(R.string.cargo_fee_label)), vis(s(R.string.cargo_otp_scan)),
        vis(s(R.string.cargo_jobs_header)), vis(s(R.string.cargo_accept), VisStyle.SECONDARY),
        vis(s(R.string.cargo_bundle_take_all), VisStyle.SECONDARY), vis(s(R.string.cargo_dispatch_list)),
        vis(s(R.string.cargo_fee_consolidated)), vis(s(R.string.cargo_pickup_after)), vis(s(R.string.cargo_due_at)),
        vis(s(R.string.cargo_day_full)), vis(s(R.string.cargo_shipments_header)), vis(s(R.string.cargo_pickup)),
        vis(s(R.string.cargo_dropoff)), vis(s(R.string.order_promised)), vis(s(R.string.cargo_act_scan), VisStyle.SECONDARY),
        vis(s(R.string.cargo_act_out), VisStyle.SECONDARY), vis(s(R.string.cargo_act_retry), VisStyle.SECONDARY),
        vis(s(R.string.cargo_deliver), VisStyle.SECONDARY), vis(s(R.string.cargo_act_return), VisStyle.SECONDARY),
        vis(s(R.string.cargo_drop), VisStyle.SECONDARY), vis(s(R.string.shipment_label_pdf)), vis(s(R.string.crew_title)),
        vis(s(R.string.cargo_otp_title)), vis(s(R.string.cargo_pickup_title)), vis(s(R.string.cargo_pickup_confirm), VisStyle.SECONDARY),
        vis(s(R.string.cargo_status_kuryede)), vis(s(R.string.cargo_status_dagitimda)), vis(s(R.string.cargo_status_teslim_edilemedi)),
        vis(s(R.string.cargo_status_iade)), vis(s(R.string.cargo_status_iptal)),
    )

    /** Satın alma listeleri (ledger 247): the page's doors and the words of a card. */
    fun lists(s: (Int) -> String): List<VisibleItem> = buildList {
        add(vis(s(R.string.lists_title)))
        add(vis(s(R.string.upload_spec), VisStyle.SECONDARY)); add(vis(s(R.string.try_sample), VisStyle.SECONDARY))
        add(vis(s(R.string.lists_archived_title)))
        listOf(R.string.list_archive, R.string.list_unarchive, R.string.list_retry, R.string.list_withdraw, R.string.list_copy_as_draft)
            .forEach { add(vis(s(it), VisStyle.SECONDARY)) }
        listOf(R.string.awaiting_your_pick, R.string.awaiting_quote, R.string.processing, R.string.list_stuck, R.string.demo_tag, R.string.held_tag)
            .forEach { add(vis(s(it))) }
    }

    /**
     * One list's page (ledger 247), by the list's stage — the server's word. The one tinted action is
     * "Teklif iste" on a draft and the award on a comparison; an ordered / closed list has none.
     */
    fun listDetail(s: (Int) -> String, draft: Boolean, quoting: Boolean): List<VisibleItem> = buildList {
        fun bare(vararg ids: Int) = ids.forEach { add(vis(s(it))) }
        fun second(vararg ids: Int) = ids.forEach { add(vis(s(it), VisStyle.SECONDARY)) }
        bare(R.string.stage_list, R.string.stage_request, R.string.stage_quotes, R.string.stage_order, R.string.project_label)
        if (draft) {
            add(vis(s(R.string.request_quotes), VisStyle.PRIMARY)); second(R.string.add_item)
            bare(R.string.quote_from_title); second(R.string.quote_from_change)
            bare(R.string.qty_field); second(R.string.urgent_action, R.string.delete_item, R.string.use_tell)
            bare(
                R.string.row_choose_variant, R.string.row_choose_product, R.string.row_price_in_quote, R.string.row_free_text,
                R.string.suggestions_title, R.string.requirements_title, R.string.jowi_note_title, R.string.quote_currency_label,
                R.string.letter_title, R.string.note_title, R.string.send_preview_title, R.string.uncovered_group, R.string.list_provenance_title,
            )
        } else {
            bare(R.string.invited_word, R.string.quotes_in_word, R.string.quote_awaited_from); second(R.string.chase_silent)
            bare(R.string.sellers_not_quoted, R.string.chat_invites_title, R.string.thread_open, R.string.rfq_doc, R.string.quote_doc)
            if (quoting) {
                add(vis(s(R.string.award_action), VisStyle.PRIMARY)); second(R.string.pick_all_at_once)
                bare(R.string.jowi_pick, R.string.lowest_unit_price, R.string.proposal_title, R.string.total_label)
                second(R.string.place_order, R.string.list_withdraw)
            } else {
                bare(R.string.awarded_title, R.string.orders_title); second(R.string.requote_skipped, R.string.requote_fresh)
            }
            second(R.string.list_copy_as_draft); bare(R.string.cari_title)
        }
    }

    /**
     * Teklif istekleri (ledger 245): the doors the page can draw and the stage words of an invitation card.
     * `phone` / `standing` are the server's doors — a door the page does not draw is not named.
     */
    fun quotes(s: (Int) -> String, phone: Boolean, standing: Boolean): List<VisibleItem> = buildList {
        add(vis(s(R.string.quotes_title)))
        if (phone) add(vis(s(R.string.phone_order_title), VisStyle.SECONDARY))
        if (standing) add(vis(s(R.string.standing_door)))
        add(vis(s(R.string.quotes_tab_waiting))); add(vis(s(R.string.quotes_tab_sent)))
        add(vis(s(R.string.prepare_quote), VisStyle.SECONDARY)); add(vis(s(R.string.quote_revise), VisStyle.SECONDARY))
        listOf(
            R.string.thread_open, R.string.rfq_doc, R.string.quote_pdf, R.string.order_doc, R.string.stage_request,
            R.string.stage_quote, R.string.stage_order, R.string.stage_lost, R.string.delivery_place_label, R.string.phone_fix_correct,
        ).forEach { add(vis(s(it))) }
    }

    /** The quote form: "Teklif gönder" the ONE primary; the price-permission switch only when the server offers it. */
    fun quoteForm(s: (Int) -> String, standing: Boolean): List<VisibleItem> = buildList {
        add(vis(s(R.string.send_quote), VisStyle.PRIMARY)); add(vis(s(R.string.cancel), VisStyle.SECONDARY))
        listOf(
            R.string.prices_tab, R.string.letter_note_tab, R.string.qty_field, R.string.unit_price_field, R.string.discount_pct_field,
            R.string.vat_word, R.string.goods_total_ex_vat, R.string.quote_total_inc_vat, R.string.lead_time_field,
            R.string.valid_days_field, R.string.vade_field, R.string.delivery_field,
        ).forEach { add(vis(s(it))) }
        if (standing) add(vis(s(R.string.standing_toggle)))
        listOf(
            R.string.quote_terms_title, R.string.term_packaging, R.string.term_warranty_months, R.string.term_warranty_text,
            R.string.term_returns, R.string.quote_keep_standard, R.string.quote_load_title, R.string.letter_title, R.string.quote_note_title,
        ).forEach { add(vis(s(it))) }
        add(vis(s(R.string.polish_action), VisStyle.SECONDARY)); add(vis(s(R.string.preview_pdf), VisStyle.SECONDARY))
    }
}
