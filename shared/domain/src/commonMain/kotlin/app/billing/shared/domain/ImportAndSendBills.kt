package app.billing.shared.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** The work done by [AutoSend]. It runs without the user, so it reports only what to do next. */
class ImportAndSendBills(
    private val importBills: ImportBillsFromSms,
    private val billRepository: BillRepository,
    private val billSheet: BillSheet,
) {
    enum class Outcome { DONE, RETRY, USER_ACTION_NEEDED }

    suspend operator fun invoke(sinceEpochMillis: Long): Outcome {
        try {
            importBills(sinceEpochMillis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The SMS permission may have been removed. Bills found earlier can still be sent.
        }
        if (billRepository.observeUnsentCount().first() == 0) return Outcome.DONE

        return when (billSheet.sendChanges()) {
            is SendResult.Success -> Outcome.DONE
            SendResult.SignInRequired -> Outcome.USER_ACTION_NEEDED
            SendResult.Offline, SendResult.Failed -> Outcome.RETRY
        }
    }
}
