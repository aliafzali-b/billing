package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow

/** Imports and sends transactions in the background when a new SMS arrives. */
interface AutoSend {
    val isEnabled: Flow<Boolean>

    fun setEnabled(enabled: Boolean)
}
