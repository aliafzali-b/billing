package app.billing.feature.installments

import android.app.NotificationManager
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.core.designsystem.AppIcon
import app.billing.core.designsystem.AppScreen
import app.billing.core.designsystem.EmptyState
import app.billing.core.designsystem.Section
import app.billing.core.designsystem.formatDate
import app.billing.core.designsystem.formatDay
import app.billing.core.designsystem.formatMonth
import app.billing.core.designsystem.label
import app.billing.shared.domain.Installment
import app.billing.shared.domain.InstallmentPlan
import app.billing.shared.domain.PaymentSuggestion
import org.koin.compose.viewmodel.koinViewModel

/** [onEditPlan] receives [InstallmentPlan.NEW_ID] when the user adds a plan. */
@Composable
fun InstallmentsRoute(onEditPlan: (Long) -> Unit) {
    val viewModel = koinViewModel<InstallmentsViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AppScreen(
        title = stringResource(R.string.installments_title),
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { onEditPlan(InstallmentPlan.NEW_ID) }) {
                AppIcon(AppIcon.ADD, description = null, Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.installments_add))
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            // The space at the bottom keeps the last row clear of the button.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state?.let { content(it, viewModel, onEditPlan) }
        }
    }
}

private fun LazyListScope.content(
    state: InstallmentsUiState,
    viewModel: InstallmentsViewModel,
    onEditPlan: (Long) -> Unit,
) {
    if (state.plans.isEmpty()) {
        item {
            EmptyState(
                icon = AppIcon.CALENDAR,
                title = stringResource(R.string.installments_empty_title),
                text = stringResource(R.string.installments_empty),
            )
        }
        return
    }

    item { NotificationsOffMessage() }
    items(state.suggestions, key = { "suggestion-${it.bill.id}" }) { suggestion ->
        SuggestionCard(
            suggestion = suggestion,
            onConfirm = { viewModel.confirm(suggestion) },
            onReject = { viewModel.reject(suggestion) },
        )
    }
    if (state.overdue.isNotEmpty()) {
        item { Heading(stringResource(R.string.installments_overdue), color = MaterialTheme.colorScheme.error) }
        installments(state.overdue, viewModel, onEditPlan)
    }
    state.months.forEach { month ->
        item {
            val totals = listOfNotNull(
                month.toPay?.let { stringResource(R.string.installments_to_pay, it.label()) },
                month.toReceive?.let { stringResource(R.string.installments_to_receive, it.label()) },
            )
            Heading(formatMonth(month.firstDay), totals.joinToString("\n"))
        }
        installments(month.installments, viewModel, onEditPlan)
    }
    item { Heading(stringResource(R.string.installments_plans)) }
    items(state.plans, key = { "plan-${it.id}" }) { plan -> PlanRow(plan, onClick = { onEditPlan(plan.id) }) }
}

private fun LazyListScope.installments(
    installments: List<Installment>,
    viewModel: InstallmentsViewModel,
    onEditPlan: (Long) -> Unit,
) = items(installments, key = { "installment-${it.plan.id}-${it.number}" }) { installment ->
    InstallmentRow(
        installment = installment,
        onClick = { onEditPlan(installment.plan.id) },
        onPaid = { viewModel.markPaid(installment) },
    )
}

@Composable
private fun Heading(text: String, detail: String = "", color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NotificationsOffMessage() {
    val context = LocalContext.current
    var areOn by remember { mutableStateOf(true) }
    LifecycleResumeEffect(context) {
        areOn = context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    if (areOn) return

    Section(stringResource(R.string.installments_notifications_off)) {
        Text(stringResource(R.string.installments_notifications_off_text))
        OutlinedButton(
            onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            },
        ) {
            Text(stringResource(R.string.installments_open_settings))
        }
    }
}

@Composable
private fun SuggestionCard(suggestion: PaymentSuggestion, onConfirm: () -> Unit, onReject: () -> Unit) {
    val (installment, bill) = suggestion
    val isIncome = installment.plan.isIncome
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(
                    if (isIncome) R.string.installments_suggestion_income else R.string.installments_suggestion_title,
                    installment.plan.title,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(
                    R.string.installments_suggestion_text,
                    bill.type.label(),
                    bill.amount.label(),
                    formatDay(bill.receivedAtEpochMillis),
                    formatDate(installment.due),
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onConfirm) { Text(stringResource(R.string.installments_suggestion_yes)) }
                TextButton(onClick = onReject) { Text(stringResource(R.string.installments_suggestion_no)) }
            }
        }
    }
}

@Composable
private fun InstallmentRow(installment: Installment, onClick: () -> Unit, onPaid: () -> Unit) {
    val plan = installment.plan
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = plan.amount.label(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = with(MaterialTheme.colorScheme) { if (plan.isIncome) tertiary else onSurface },
                )
                Text(
                    text = if (plan.count == 1) {
                        plan.title
                    } else {
                        stringResource(R.string.installments_number, plan.title, installment.number, plan.count)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = listOf(formatDate(installment.due), plan.cardName).filter(String::isNotEmpty)
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onPaid) {
                val text = if (plan.isIncome) R.string.installments_mark_received else R.string.installments_mark_paid
                Text(stringResource(text))
            }
        }
    }
}

@Composable
private fun PlanRow(plan: InstallmentPlan, onClick: () -> Unit) {
    val unpaid = plan.unpaid
    val paidCount = plan.count - unpaid.size
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(
                progress = { paidCount.toFloat() / plan.count },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = if (unpaid.isEmpty()) {
                    stringResource(R.string.installments_finished)
                } else {
                    val left = plan.amount.copy(minorUnits = plan.amount.minorUnits * unpaid.size)
                    stringResource(R.string.installments_progress, unpaid.size, left.label())
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
