package app.billing.core.autosend

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.billing.shared.domain.ImportAndSendBills
import app.billing.shared.domain.ImportAndSendBills.Outcome
import app.billing.shared.domain.ImportBillsFromSms
import kotlinx.coroutines.CancellationException

internal class AutoSendWorker(
    context: Context,
    parameters: WorkerParameters,
    private val importAndSendBills: ImportAndSendBills,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val since = System.currentTimeMillis() - ImportBillsFromSms.SCAN_WINDOW.inWholeMilliseconds
        val outcome = try {
            importAndSendBills(since)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.RETRY
        }
        return when (outcome) {
            Outcome.DONE -> Result.success()
            Outcome.RETRY -> if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
            // The bills stay marked as waiting, which the app shows on its main screen.
            Outcome.USER_ACTION_NEEDED -> Result.failure()
        }
    }

    private companion object {
        const val MAX_RETRIES = 5
    }
}
