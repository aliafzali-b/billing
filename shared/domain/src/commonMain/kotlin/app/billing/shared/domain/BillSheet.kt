package app.billing.shared.domain

/** The Google Sheet that belongs to the signed-in user. */
interface BillSheet {
    /** Sends bills that are not in the sheet yet, creating the sheet when needed. */
    suspend fun sendNew(): SendResult
}

sealed interface SendResult {
    data class Success(val sentBills: Int, val sheetUrl: String) : SendResult
    data object SignInRequired : SendResult
    data object Offline : SendResult
    data object Failed : SendResult
}
