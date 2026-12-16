package ai.workis.jowi.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * What this account can walk into — `GET auth/workspaces/`, read once per session
 * (ledger 20). A HOSPITALITY room puts Kararlar on the bar and takes the seatless
 * "Başvuru" door OFF it; a room and no Workis seat (`jowiOnly`) also takes the Jowi
 * tab off — the manager writes questions and instructions into the same field.
 * Unreachable → the last verdict stays (null = not yet read: nothing on the bar changes).
 */
class WorkspacesStore(private val api: WorkisApi) {
    private val _value = MutableStateFlow<JowiWorkspaces?>(null)
    val value: StateFlow<JowiWorkspaces?> = _value

    /**
     * Ledger 165: `workis.securedPaymentOff` as last SENT — an answer without the key leaves
     * the last known word standing (null = never sent: the old wording).
     */
    private val _securedPaymentOff = MutableStateFlow<Boolean?>(null)
    val securedPaymentOff: StateFlow<Boolean?> = _securedPaymentOff

    /**
     * Ledger 172: `workis.canTrade` — false = a view seat, which is not offered "Tekrar al" (the
     * server refuses it anyway). Unknown (not read yet, or the key absent) reads as true. Held in
     * memory only and reset on sign-out, so one account's word never reaches the next.
     */
    private val _canTrade = MutableStateFlow(true)
    val canTrade: StateFlow<Boolean> = _canTrade

    suspend fun refresh() {
        runCatching { api.workspaces() }.getOrNull()?.let {
            _value.value = it
            it.workis?.securedPaymentOff?.let { off -> _securedPaymentOff.value = off }
            _canTrade.value = it.workis?.canTrade ?: true
        }
    }

    fun clear() { _value.value = null; _securedPaymentOff.value = null; _canTrade.value = true }
}
