package app.billing.feature.dashboard

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.core.designsystem.AppIcon
import app.billing.core.designsystem.AppScreen
import app.billing.core.designsystem.BillRow
import app.billing.core.designsystem.EmptyState
import app.billing.core.designsystem.Section
import app.billing.core.designsystem.formatDate
import app.billing.core.designsystem.formatDay
import app.billing.core.designsystem.label
import app.billing.shared.domain.Bill
import app.billing.shared.domain.CardBalance
import app.billing.shared.domain.Dashboard
import app.billing.shared.domain.Forecast
import app.billing.shared.domain.OwnTransfer
import app.billing.shared.domain.Period
import app.billing.shared.domain.total
import org.koin.compose.viewmodel.koinViewModel
import app.billing.shared.domain.Card as BankCard

private const val SHOWN_GAPS = 3
private const val SHOWN_TRANSFERS = 3

/** [onEditCard] receives [BankCard.NEW_ID] when the user adds a card. */
@Composable
fun DashboardRoute(
    onEditCard: (Long) -> Unit,
    onEditBill: (String) -> Unit,
    onOpenBills: () -> Unit,
    onOpenInstallments: () -> Unit,
    onOpenGuide: () -> Unit,
) {
    val viewModel = koinViewModel<DashboardViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val smsPermission = rememberLauncherForActivityResult(RequestPermission()) { viewModel.refresh() }
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    AppScreen(
        title = stringResource(R.string.dashboard_title),
        actions = {
            IconButton(onClick = onOpenGuide) { AppIcon(AppIcon.HELP, stringResource(R.string.dashboard_guide)) }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val current = state ?: return@LazyColumn
            val dashboard = current.dashboard
            if (dashboard.cards.isEmpty()) {
                item { NoCards(onAdd = { onEditCard(BankCard.NEW_ID) }, onOpenGuide = onOpenGuide) }
            } else if (current.needsSmsPermission) {
                item { SmsPermissionMessage(onAllow = { smsPermission.launch(Manifest.permission.READ_SMS) }) }
            }
            if (current.paymentSuggestions > 0) {
                item { SuggestionsMessage(current.paymentSuggestions, onOpenInstallments) }
            }
            items(current.transferSuggestions.take(SHOWN_TRANSFERS), key = { it.key.toString() }) { transfer ->
                TransferQuestion(
                    transfer = transfer,
                    onConfirm = { viewModel.confirm(transfer) },
                    onReject = { viewModel.reject(transfer) },
                )
            }
            if (dashboard.cards.isNotEmpty()) {
                item { Balances(dashboard, onEditCard) }
            }
            if (dashboard.totalBalance != null) {
                item { ForecastSection(current.forecast, onOpenInstallments) }
            }
            if (dashboard.cards.isNotEmpty() || dashboard.recentBills.isNotEmpty()) {
                item { PeriodSection(dashboard.period) }
            }
            if (dashboard.cards.any { it.gaps != null }) item { BalanceCheck(dashboard.cards) }
            recentBills(dashboard.recentBills, onEditBill, onOpenBills)
        }
    }
}

@Composable
private fun NoCards(onAdd: () -> Unit, onOpenGuide: () -> Unit) {
    EmptyState(
        icon = AppIcon.CARD,
        title = stringResource(R.string.dashboard_no_cards_title),
        text = stringResource(R.string.dashboard_no_cards),
    ) {
        Button(onClick = onAdd) { Text(stringResource(R.string.dashboard_add_card)) }
        TextButton(onClick = onOpenGuide) { Text(stringResource(R.string.dashboard_read_guide)) }
    }
}

@Composable
private fun SmsPermissionMessage(onAllow: () -> Unit) {
    Section(stringResource(R.string.dashboard_permission_title)) {
        Text(stringResource(R.string.dashboard_permission_text))
        Button(onClick = onAllow) { Text(stringResource(R.string.dashboard_permission_allow)) }
    }
}

@Composable
private fun SuggestionsMessage(count: Int, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = pluralStringResource(R.plurals.dashboard_payment_suggestions, count, count),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun TransferQuestion(transfer: OwnTransfer, onConfirm: () -> Unit, onReject: () -> Unit) {
    val (withdrawal, deposit) = transfer
    Section(stringResource(R.string.dashboard_transfer_title)) {
        Text(stringResource(R.string.dashboard_transfer_from, withdrawal.amount.label(), withdrawal.cardName))
        Text(stringResource(R.string.dashboard_transfer_to, deposit.amount.label(), deposit.cardName))
        Text(
            text = listOfNotNull(
                formatDay(withdrawal.receivedAtEpochMillis),
                transfer.fee.takeIf { it.minorUnits > 0 }
                    ?.let { stringResource(R.string.dashboard_transfer_fee, it.label()) },
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onConfirm) { Text(stringResource(R.string.dashboard_transfer_yes)) }
            TextButton(onClick = onReject) { Text(stringResource(R.string.dashboard_transfer_no)) }
        }
    }
}

@Composable
private fun Balances(dashboard: Dashboard, onEditCard: (Long) -> Unit) {
    val unknown = dashboard.cards.count { it.balance == null }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.dashboard_total_balance), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = dashboard.totalBalance?.label() ?: stringResource(R.string.dashboard_unknown),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            if (unknown > 0 && dashboard.totalBalance != null) {
                Text(
                    text = pluralStringResource(R.plurals.dashboard_without_cards, unknown, unknown),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        dashboard.cards.forEach { CardBalanceRow(it, onClick = { onEditCard(it.card.id) }) }
    }
}

@Composable
private fun CardBalanceRow(cardBalance: CardBalance, onClick: () -> Unit) {
    val bill = cardBalance.bill
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIcon(AppIcon.CARD, description = null)
        Column(Modifier.weight(1f)) {
            Text(cardBalance.card.name, style = MaterialTheme.typography.titleSmall)
            Text(
                text = if (bill == null) {
                    stringResource(R.string.dashboard_balance_missing)
                } else {
                    stringResource(R.string.dashboard_balance_date, formatDay(bill.receivedAtEpochMillis))
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            text = cardBalance.balance?.label() ?: stringResource(R.string.dashboard_unknown),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ForecastSection(forecast: Forecast?, onOpenInstallments: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Section(stringResource(R.string.dashboard_forecast_title)) {
        if (forecast == null) {
            Text(stringResource(R.string.dashboard_forecast_unknown))
            TextButton(onClick = onOpenInstallments) { Text(stringResource(R.string.dashboard_forecast_add)) }
            return@Section
        }
        val days = forecast.daysLeft
        Text(
            text = if (days == 0) {
                stringResource(R.string.dashboard_forecast_today)
            } else {
                pluralStringResource(R.plurals.dashboard_forecast_until, days, formatDate(forecast.until), days)
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Amount(AppIcon.CARD, stringResource(R.string.dashboard_forecast_balance), forecast.balance.label())
        if (forecast.income.isNotEmpty()) {
            Amount(
                icon = AppIcon.INCOMING,
                label = stringResource(R.string.dashboard_forecast_income, forecast.income.size),
                amount = forecast.income.map { it.plan.amount }.total().label(),
                color = colors.tertiary,
            )
        }
        Amount(
            icon = AppIcon.OUTGOING,
            label = stringResource(R.string.dashboard_forecast_installments, forecast.installments.size),
            amount = forecast.installments.map { it.plan.amount }.total().label(),
            color = colors.error,
        )
        ForecastResult(forecast)
        if (forecast.isDateGuessed) {
            Text(
                text = stringResource(R.string.dashboard_forecast_guessed),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ForecastResult(forecast: Forecast) {
    val remaining = forecast.remaining
    val isShort = remaining.minorUnits < 0
    val perDay = forecast.perDay
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = if (isShort) {
                val missing = remaining.copy(minorUnits = -remaining.minorUnits)
                stringResource(R.string.dashboard_forecast_short, missing.label())
            } else {
                stringResource(R.string.dashboard_forecast_left, remaining.label())
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = with(MaterialTheme.colorScheme) { if (isShort) error else primary },
        )
        if (perDay != null) Text(stringResource(R.string.dashboard_forecast_per_day, perDay.label()))
    }
}

@Composable
private fun BalanceCheck(cards: List<CardBalance>) {
    val colors = MaterialTheme.colorScheme
    Section(stringResource(R.string.dashboard_check_title)) {
        cards.forEach { (card, _, gaps) ->
            if (gaps == null) return@forEach
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(card.name, style = MaterialTheme.typography.titleSmall)
                if (gaps.isEmpty()) {
                    Text(
                        text = stringResource(R.string.dashboard_check_ok),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.tertiary,
                    )
                }
                gaps.take(SHOWN_GAPS).forEach { gap ->
                    Text(
                        text = stringResource(
                            if (gap.isDeposit) R.string.dashboard_check_deposit else R.string.dashboard_check_withdrawal,
                            gap.missing.label(),
                            formatDay(gap.afterEpochMillis),
                            formatDay(gap.untilEpochMillis),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.error,
                    )
                }
                val hidden = gaps.size - SHOWN_GAPS
                if (hidden > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.dashboard_check_more, hidden, hidden),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        if (cards.any { !it.gaps.isNullOrEmpty() }) {
            Text(
                text = stringResource(R.string.dashboard_check_help),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PeriodSection(period: Period) {
    val title = if (period.startsWithSalary) R.string.dashboard_since_salary else R.string.dashboard_this_month
    Section(stringResource(title)) {
        Text(
            text = stringResource(R.string.dashboard_since, formatDate(period.start)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Amount(
            icon = AppIcon.INCOMING,
            label = stringResource(R.string.dashboard_income),
            amount = period.income.label(),
            color = MaterialTheme.colorScheme.tertiary,
        )
        Amount(
            icon = AppIcon.OUTGOING,
            label = stringResource(R.string.dashboard_spending),
            amount = period.spending.label(),
            color = MaterialTheme.colorScheme.error,
        )
        val hint = when {
            !period.startsWithSalary -> R.string.dashboard_salary_help
            period.isSalaryOverdue -> R.string.dashboard_salary_overdue
            else -> null
        }
        if (hint != null) {
            Text(
                text = stringResource(hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Amount(
    icon: AppIcon,
    label: String,
    amount: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AppIcon(icon, description = null, tint = color)
        Text(label, Modifier.weight(1f))
        Text(amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

private fun LazyListScope.recentBills(bills: List<Bill>, onEditBill: (String) -> Unit, onOpenBills: () -> Unit) {
    if (bills.isEmpty()) return
    item {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.dashboard_recent),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = onOpenBills) { Text(stringResource(R.string.dashboard_all_bills)) }
        }
    }
    items(bills, key = Bill::id) { bill -> BillRow(bill, showDay = true, onClick = { onEditBill(bill.id) }) }
}
