package com.imperionite.mdf.data.session

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Minimal local account partition selector. Authentication is intentionally not
 * implemented here; the Ktor API will provide the authenticated account UUID later.
 */
class AccountSessionManager(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences("mdf_account_session", Context.MODE_PRIVATE)

    private val _activeAccountId = MutableStateFlow(
        preferences.getString(KEY_ACTIVE_ACCOUNT, LOCAL_ACCOUNT_ID) ?: LOCAL_ACCOUNT_ID
    )
    val activeAccountId: StateFlow<String> = _activeAccountId.asStateFlow()

    /** Selects a local partition. Call only after authentication is established later. */
    fun selectAccount(accountId: String) {
        require(accountId.isNotBlank()) { "Account ID cannot be blank." }
        preferences.edit { putString(KEY_ACTIVE_ACCOUNT, accountId) }
        _activeAccountId.value = accountId
    }

    fun signOutToLocalAccount() = selectAccount(LOCAL_ACCOUNT_ID)

    companion object {
        const val LOCAL_ACCOUNT_ID = "local"
        private const val KEY_ACTIVE_ACCOUNT = "active_account_id"
    }
}
