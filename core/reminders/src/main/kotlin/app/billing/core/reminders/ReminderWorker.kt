package app.billing.core.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.billing.core.designsystem.formatDate
import app.billing.core.designsystem.label
import app.billing.shared.domain.Installment
import app.billing.shared.domain.InstallmentRepository
import app.billing.shared.domain.SolarDate
import app.billing.shared.domain.installmentsToRemind
import kotlinx.coroutines.flow.first
import app.billing.core.designsystem.R as DesignR

private const val CHANNEL_ID = "installments"

internal class ReminderWorker(
    private val context: Context,
    parameters: WorkerParameters,
    private val repository: InstallmentRepository,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val notifications = context.getSystemService(NotificationManager::class.java)
        if (!notifications.areNotificationsEnabled()) return Result.success()

        val today = SolarDate.at(System.currentTimeMillis())
        val installments = installmentsToRemind(repository.observePlans().first(), today)
        if (installments.isEmpty()) return Result.success()

        notifications.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminders_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        installments.forEach { installment ->
            // The same installment replaces its own notification from the day before.
            val tag = "${installment.plan.id}-${installment.number}"
            notifications.notify(tag, 0, notificationFor(installment, today))
        }
        return Result.success()
    }

    private fun notificationFor(installment: Installment, today: SolarDate): Notification {
        val title = if (installment.plan.isIncome) R.string.reminders_income_title else R.string.reminders_title
        val amount = installment.plan.amount.label(context.resources)
        val text = if (installment.due == today) {
            context.getString(R.string.reminders_due_today, amount)
        } else {
            context.getString(R.string.reminders_due_on, amount, formatDate(installment.due))
        }
        val openApp = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { intent ->
            PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        }
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(DesignR.drawable.ic_calendar)
            .setContentTitle(context.getString(title, installment.plan.title))
            .setContentText(text)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
    }
}
