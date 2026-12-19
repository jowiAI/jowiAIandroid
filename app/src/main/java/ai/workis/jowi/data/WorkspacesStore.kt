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
class WorkspacesStore(private val api: WorkisApi, private val prefs: android.content.SharedPreferences) {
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

    /**
     * Ledger 187: `workis.scope` as the server last said it (`full` · `view` · `driver`), kept in
     * prefs (`workis_seat_scope`) so a DRIVER's bar does not flash the marketplace on the next
     * launch; wiped on sign-out. The ONE place the app compares the scope string.
     */
    private val _isDriver = MutableStateFlow(prefs.getString(SCOPE_KEY, "") == DRIVER_SCOPE)
    val isDriver: StateFlow<Boolean> = _isDriver

    private fun storeScope(scope: String?) {
        _isDriver.value = scope == DRIVER_SCOPE
        prefs.edit().putString(SCOPE_KEY, scope.orEmpty()).apply()
    }

    /** `company/` answered 403 `code: "driver_seat"` — the seat is a driver's (then re-read). */
    fun markDriver() = storeScope(DRIVER_SCOPE)

    suspend fun refresh() {
        runCatching { api.workspaces() }.getOrNull()?.let {
            _value.value = it
            storeScope(it.workis?.scope)
            it.workis?.securedPaymentOff?.let { off -> _securedPaymentOff.value = off }
            _canTrade.value = it.workis?.canTrade ?: true
        }
    }

    fun clear() { _value.value = null; _securedPaymentOff.value = null; _canTrade.value = true; storeScope(null) }

    companion object {
        const val SCOPE_KEY = "workis_seat_scope"
        const val DRIVER_SCOPE = "driver"
        /** Every door closed to a driver seat answers 403 with this code. */
        const val DRIVER_REFUSAL = "driver_seat"
    }
}
