package app.billing.core.reminders

import app.billing.shared.domain.InstallmentReminders
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val remindersModule = module {
    singleOf(::WorkManagerReminders) { bind<InstallmentReminders>() }
    workerOf(::ReminderWorker)
}
