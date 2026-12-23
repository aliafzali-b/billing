package app.billing.core.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.billing.shared.domain.InstallmentReminders
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "installment-reminders"
private val REMINDER_TIME = LocalTime.of(9, 0)

internal class WorkManagerReminders(private val context: Context) : InstallmentReminders {
    override fun schedule() {
        val now = ZonedDateTime.now()
        val todayAtReminderTime = now.with(REMINDER_TIME)
        val first = if (todayAtReminderTime > now) todayAtReminderTime else todayAtReminderTime.plusDays(1)

        val work = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(Duration.between(now, first).toMillis(), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, work)
    }
}
