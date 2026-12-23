package app.billing.shared.domain

/** The Google Sheet that belongs to the signed-in user. */
interface BillSheet {
    /** Adds missing bills and updates edited ones, creating the sheet when needed. */
    suspend fun sendChanges(): SendResult
}

sealed interface SendResult {
    /** [sentBills] counts added and updated bills. */
    data class Success(val sentBills: Int, val sheetUrl: String) : SendResult
    data object SignInRequired : SendResult
    data object Offline : SendResult
    data object Failed : SendResult
}
