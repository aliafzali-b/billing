package app.billing

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.billing.core.designsystem.AppIcon
import app.billing.core.designsystem.BillingTheme
import app.billing.feature.bills.BillEditorRoute
import app.billing.feature.bills.BillsRoute
import app.billing.feature.cards.CardEditorRoute
import app.billing.feature.cards.CardsRoute
import app.billing.feature.dashboard.DashboardRoute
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
private data object DashboardKey : NavKey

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

private enum class Tab(val key: NavKey, @param:StringRes val label: Int, val icon: AppIcon) {
    DASHBOARD(DashboardKey, R.string.tab_dashboard, AppIcon.HOME),
    BILLS(BillsKey, R.string.tab_bills, AppIcon.LIST),
    INSTALLMENTS(InstallmentsKey, R.string.tab_installments, AppIcon.CALENDAR),
    CARDS(CardsKey, R.string.tab_cards, AppIcon.CARD),
}

@Composable
private fun BillingNavigation() {
    val backStack = rememberNavBackStack(DashboardKey)
    // The dashboard must stay, even when the user taps "Back" twice quickly.
    val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    // "Back" on any other tab returns to the dashboard.
    val openTab: (NavKey) -> Unit = { key ->
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        if (key != DashboardKey) backStack.add(key)
    }
    val currentTab = Tab.entries.find { it.key == backStack.last() }

    Column(Modifier.fillMaxSize()) {
        // The bar already keeps clear of the system navigation area, so the screens above it must not.
        val insets = if (currentTab == null) Modifier else Modifier.consumeWindowInsets(WindowInsets.navigationBars)
        Box(Modifier.weight(1f).then(insets)) { Screens(backStack, goBack, openTab) }
        if (currentTab != null) {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == currentTab,
                        onClick = { if (tab != currentTab) openTab(tab.key) },
                        icon = { AppIcon(tab.icon, description = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Screens(backStack: NavBackStack<NavKey>, goBack: () -> Unit, openTab: (NavKey) -> Unit) {
    val editCard: (Long) -> Unit = { cardId -> backStack.add(CardEditorKey(cardId)) }
    val editBill: (String) -> Unit = { billId -> backStack.add(BillEditorKey(billId)) }
    val openGuide: () -> Unit = { backStack.add(GuideKey) }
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
                is DashboardKey -> NavEntry(key) {
                    DashboardRoute(
                        onEditCard = editCard,
                        onEditBill = editBill,
                        onOpenBills = { openTab(BillsKey) },
                        onOpenInstallments = { openTab(InstallmentsKey) },
                        onOpenGuide = openGuide,
                    )
                }
                is BillsKey -> NavEntry(key) {
                    BillsRoute(
                        onManageCards = { openTab(CardsKey) },
                        onOpenGuide = openGuide,
                        onEditBill = editBill,
                    )
                }
                is BillEditorKey -> NavEntry(key) { BillEditorRoute(key.billId, onDone = goBack) }
                is InstallmentsKey -> NavEntry(key) {
                    InstallmentsRoute(onEditPlan = { planId -> backStack.add(PlanEditorKey(planId)) })
                }
                is PlanEditorKey -> NavEntry(key) { PlanEditorRoute(key.planId, onDone = goBack) }
                is GuideKey -> NavEntry(key) { GuideRoute(onBack = goBack) }
                is CardsKey -> NavEntry(key) { CardsRoute(onEditCard = editCard) }
                is CardEditorKey -> NavEntry(key) { CardEditorRoute(key.cardId, onDone = goBack) }
                else -> error("Unknown destination: $key")
            }
        },
    )
}
