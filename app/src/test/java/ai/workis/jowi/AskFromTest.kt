package ai.workis.jowi

import ai.workis.jowi.data.PurchaseListDetail
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ledger 302: firms per product decode leniently, and an older answer reads as before. */
class AskFromTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun rowFirmsAndTheSendSentence() {
        val d = json.decodeFromString(PurchaseListDetail.serializer(), """
            {"items": [
              {"id": 1, "n": 1, "name": "Gazlı bez", "askFrom": {"own": false, "firms": [
                 {"key": "44", "name": "Mavi Zeytin B", "mine": true, "ticked": true, "carries": true, "note": "L beden",
                  "channel": "platform", "canAsk": true, "why": "", "state": "", "stateText": ""},
                 {"key": "vp:9f3a", "name": "Örnek Medikal", "mine": true, "ticked": true, "carries": false, "note": "", "channel": "email", "canAsk": true, "why": "", "state": ""},
                 {"name": "anahtarsız"}, "bozuk",
                 {"key": 46, "name": "Mavi Zeytin D", "mine": false, "ticked": false, "canAsk": false, "why": "Talep almıyor"}]}},
              {"id": 2, "n": 2, "name": "Eski sunucu"},
              {"id": 3, "n": 3, "name": "Tuhaf", "askFrom": "yok"}],
             "sendSummary": {"text": "2 ürün · 3 firmaya gidecek · 5 istek satırı", "items": 2, "ready": true, "blockers": []}}
        """.trimIndent())
        val a = d.items!![0].askFrom!!
        assertEquals(listOf("44", "vp:9f3a", "46"), a.firms.map { it.key })   // the keyless and the odd one are dropped
        assertEquals(listOf("Mavi Zeytin B", "Örnek Medikal"), a.ticked.map { it.name })
        assertTrue(!a.firms[1].carries && a.firms[1].channel == "email")
        assertTrue(!a.firms[2].canAsk && a.firms[2].carries)                  // not said = nothing to warn about
        assertNull(d.items!![1].askFrom)
        assertNull(d.items!![2].askFrom)
        assertEquals(listOf("2 ürün · 3 firmaya gidecek · 5 istek satırı"), d.sendSummary?.lines)
        assertEquals(false, d.sendSummary?.blocked)
    }

    @Test
    fun olderAnswer() {
        val d = json.decodeFromString(PurchaseListDetail.serializer(), """{"items": [{"id": 1, "name": "x"}], "sendSummary": "yok"}""")
        assertNull(d.sendSummary)
    }

    /** Ledger 307: while the send is not ready the foot reads the blockers, and the button is closed. */
    @Test
    fun blockedSend() {
        val d = json.decodeFromString(PurchaseListDetail.serializer(), """
            {"sendSummary": {"text": "2 ürün · 3 firmaya gidecek", "ready": false,
              "blockers": [{"itemId": "a", "code": "product", "text": "Eldiven için ürünü seçin."}, {"code": "qty"}, "bozuk"]}}
        """.trimIndent())
        assertEquals(true, d.sendSummary?.blocked)
        assertEquals(listOf("Eldiven için ürünü seçin."), d.sendSummary?.lines)
        val bare = json.decodeFromString(PurchaseListDetail.serializer(), """{"sendSummary": {"text": "1 ürün", "ready": false, "blockers": []}}""")
        assertEquals(listOf("1 ürün"), bare.sendSummary?.lines)          // blocked, nothing named: the sentence
        val old = json.decodeFromString(PurchaseListDetail.serializer(), """{"sendSummary": {"text": "1 ürün"}}""")
        assertEquals(false, old.sendSummary?.blocked)                    // not said = the button stays open
    }

    @Test
    fun matrixStatesAndCells() {
        val d = json.decodeFromString(PurchaseListDetail.serializer(), """
            {"proposal": {"matrix": {
               "sellers": [{"sellerId": "44", "state": "quoted", "stateText": "teklif verdi"}, {"sellerId": 46, "state": "waiting", "stateText": "bekleniyor"}],
               "rows": [{"itemId": "a", "itemName": "Gazlı bez", "qty": 5, "unit": "kutu", "quoted": true, "asked": [true, false], "emptyText": ["", "sorulmadı"], "cells": [[], []]}]}}}
        """.trimIndent())
        val m = d.proposal!!.matrix!!
        assertEquals("waiting", m.sellers[1].state)
        assertEquals(listOf(true, false), m.rows[0].asked)
        assertEquals(listOf("", "sorulmadı"), m.rows[0].emptyText)
    }
}
