package app.billing

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import app.billing.core.designsystem.BillingTheme
import app.billing.feature.bills.BillsRoute
import kotlinx.serialization.Serializable

class MainActivity : ComponentActivity() {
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

@Composable
private fun BillingNavigation() {
    val backStack = rememberNavBackStack(BillsKey)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = { key ->
            when (key) {
                is BillsKey -> NavEntry(key) { BillsRoute() }
                else -> error("Unknown destination: $key")
            }
        },
    )
}
