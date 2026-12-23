package app.billing.core.autosend

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.billing.shared.domain.AutoSend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

private const val PERIODIC_WORK = "auto-send-periodic"
private const val NEW_SMS_WORK = "auto-send-new-sms"
private const val EDIT_WORK = "auto-send-edit"

private val needsNetwork = Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)
    .build()

/** The scheduled periodic work doubles as the saved on/off setting, because it survives restarts. */
internal class WorkManagerAutoSend(private val context: Context) : AutoSend {
    private val workManager get() = WorkManager.getInstance(context)

    override val isEnabled: Flow<Boolean>
        get() = workManager.getWorkInfosForUniqueWorkFlow(PERIODIC_WORK)
            .map { works -> works.any { !it.state.isFinished } }

    override fun setEnabled(enabled: Boolean) {
        setReceiverEnabled(enabled)
        if (enabled) {
            // Runs once right away, then catches anything the SMS receiver missed.
            val work = PeriodicWorkRequestBuilder<AutoSendWorker>(6, TimeUnit.HOURS)
                .setConstraints(needsNetwork)
                .build()
            workManager.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, work)
        } else {
            workManager.cancelUniqueWork(PERIODIC_WORK)
            workManager.cancelUniqueWork(NEW_SMS_WORK)
            workManager.cancelUniqueWork(EDIT_WORK)
        }
    }

    override suspend fun sendSoon() {
        // Each edit restarts the delay, so several quick edits are sent together.
        if (isEnabled.first()) {
            workManager.enqueueUniqueWork(EDIT_WORK, ExistingWorkPolicy.REPLACE, delayedSend())
        }
    }

    private fun setReceiverEnabled(enabled: Boolean) {
        val state = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, SmsReceivedReceiver::class.java),
            state,
            PackageManager.DONT_KILL_APP,
        )
    }
}

internal fun sendAfterNewSms(context: Context) {
    // The delay gives the phone's SMS app time to store the message in the inbox.
    WorkManager.getInstance(context)
        .enqueueUniqueWork(NEW_SMS_WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, delayedSend())
}

private fun delayedSend() = OneTimeWorkRequestBuilder<AutoSendWorker>()
    .setInitialDelay(15, TimeUnit.SECONDS)
    .setConstraints(needsNetwork)
    .build()
