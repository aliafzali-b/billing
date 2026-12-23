package app.billing.core.autosend

import app.billing.shared.domain.AutoSend
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val autoSendModule = module {
    singleOf(::WorkManagerAutoSend) { bind<AutoSend>() }
    workerOf(::AutoSendWorker)
}
