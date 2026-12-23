package app.billing

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.billing.core.designsystem.BillingTheme
import app.billing.feature.bills.BillEditorRoute
import app.billing.feature.bills.BillsRoute
import app.billing.feature.cards.CardEditorRoute
import app.billing.feature.cards.CardsRoute
import app.billing.feature.guide.GuideRoute
import app.billing.feature.installments.InstallmentsRoute
import app.billing.feature.installments.PlanEditorRoute
import kotlinx.serialization.Serializable
import java.util.Locale

class MainActivity : ComponentActivity() {
    /** The app is Persian and right-to-left whatever language the phone uses. */
    override fun attachBaseContext(newBase: Context) {
        val persian = Configuration().apply {
            fontScale = 0f // Not set, so the user's own font size stays.
            setLocale(Locale.forLanguageTag("fa-IR"))
        }
        super.attachBaseContext(newBase.createConfigurationContext(persian))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            BillingTheme { BillingNavigation() }
        }
    }
}

@Serializable
private data object BillsKey : NavKey

@Serializable
private data class BillEditorKey(val billId: String) : NavKey

@Serializable
private data object CardsKey : NavKey

@Serializable
private data class CardEditorKey(val cardId: Long) : NavKey

@Serializable
private data object InstallmentsKey : NavKey

@Serializable
private data class PlanEditorKey(val planId: Long) : NavKey

@Serializable
private data object GuideKey : NavKey

@Composable
private fun BillingNavigation() {
    val backStack = rememberNavBackStack(BillsKey)
    // The first screen must stay, even when the user taps "Back" twice quickly.
    val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    NavDisplay(
        backStack = backStack,
        onBack = goBack,
        // Gives each screen its own ViewModels, so an abandoned card edit is forgotten.
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = { key ->
            when (key) {
                is BillsKey -> NavEntry(key) {
                    BillsRoute(
                        onManageCards = { backStack.add(CardsKey) },
                        onOpenInstallments = { backStack.add(InstallmentsKey) },
                        onOpenGuide = { backStack.add(GuideKey) },
                        onEditBill = { billId -> backStack.add(BillEditorKey(billId)) },
                    )
                }
                is BillEditorKey -> NavEntry(key) { BillEditorRoute(key.billId, onDone = goBack) }
                is InstallmentsKey -> NavEntry(key) {
                    InstallmentsRoute(onBack = goBack, onEditPlan = { planId -> backStack.add(PlanEditorKey(planId)) })
                }
                is PlanEditorKey -> NavEntry(key) { PlanEditorRoute(key.planId, onDone = goBack) }
                is GuideKey -> NavEntry(key) { GuideRoute(onBack = goBack) }
                is CardsKey -> NavEntry(key) {
                    CardsRoute(onBack = goBack, onEditCard = { cardId -> backStack.add(CardEditorKey(cardId)) })
                }
                is CardEditorKey -> NavEntry(key) { CardEditorRoute(key.cardId, onDone = goBack) }
                else -> error("Unknown destination: $key")
            }
        },
    )
}
