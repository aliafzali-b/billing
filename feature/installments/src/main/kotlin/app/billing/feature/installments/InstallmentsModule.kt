package app.billing.feature.installments

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val installmentsModule = module {
    viewModelOf(::InstallmentsViewModel)
    viewModel { (planId: Long) -> PlanEditorViewModel(planId, get(), get(), get(), get()) }
}
