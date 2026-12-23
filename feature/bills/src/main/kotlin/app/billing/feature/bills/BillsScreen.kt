package app.billing.feature.bills

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.core.designsystem.AppIcon
import app.billing.core.designsystem.AppScreen
import app.billing.core.designsystem.EmptyState
import app.billing.core.designsystem.formatDay
import app.billing.core.designsystem.formatTime
import app.billing.core.designsystem.label
import app.billing.core.googleauth.rememberSheetAccessLauncher
import app.billing.shared.domain.Bill
import app.billing.shared.domain.TransactionType
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BillsRoute(
    onManageCards: () -> Unit,
    onOpenInstallments: () -> Unit,
    onOpenGuide: () -> Unit,
    onEditBill: (String) -> Unit,
) {
    val viewModel = koinViewModel<BillsViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val paymentSuggestions by viewModel.paymentSuggestions.collectAsStateWithLifecycle()
    val smsPermission = rememberLauncherForActivityResult(RequestPermission(), viewModel::onSmsPermissionResult)
    val requestSheetAccess = rememberSheetAccessLauncher(viewModel::onSheetAccessResult)

    val requestAutoSendAccess = rememberSheetAccessLauncher(viewModel::onAutoSendAccessResult)
    val autoSendPermissions = rememberLauncherForActivityResult(RequestMultiplePermissions()) { granted ->
        when {
            granted.isEmpty() -> Unit // The request was interrupted.
            granted.values.all { it } -> requestAutoSendAccess()
            else -> viewModel.onSmsPermissionResult(granted = false)
        }
    }

    BillsScreen(
        state = state,
        paymentSuggestions = paymentSuggestions,
        onManageCards = onManageCards,
        onOpenInstallments = onOpenInstallments,
        onOpenGuide = onOpenGuide,
        onEditBill = onEditBill,
        onAutoSendChange = { enabled ->
            if (enabled) {
                autoSendPermissions.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
            } else {
                viewModel.turnOffAutoSend()
            }
        },
        // When the permission is already granted, the launcher reports that without showing a dialog.
        onScan = { smsPermission.launch(Manifest.permission.READ_SMS) },
        onSend = requestSheetAccess,
    )
}

@Composable
private fun BillsScreen(
    state: BillsUiState,
    paymentSuggestions: Int,
    onManageCards: () -> Unit,
    onOpenInstallments: () -> Unit,
    onOpenGuide: () -> Unit,
    onEditBill: (String) -> Unit,
    onAutoSendChange: (Boolean) -> Unit,
    onScan: () -> Unit,
    onSend: () -> Unit,
) {
    val billsByDay = remember(state.bills) { state.bills.groupBy { formatDay(it.receivedAtEpochMillis) } }

    AppScreen(
        title = stringResource(R.string.bills_title),
        actions = {
            IconButton(onClick = onOpenInstallments) {
                AppIcon(AppIcon.CALENDAR, stringResource(R.string.bills_installments))
            }
            IconButton(onClick = onManageCards) {
                AppIcon(AppIcon.CARD, stringResource(R.string.bills_manage_cards))
            }
            IconButton(onClick = onOpenGuide) { AppIcon(AppIcon.HELP, stringResource(R.string.bills_guide)) }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!state.hasCards && state.bills.isEmpty()) {
                item {
                    EmptyState(
                        icon = AppIcon.CARD,
                        title = stringResource(R.string.bills_no_cards_title),
                        text = stringResource(R.string.bills_no_cards),
                    ) {
                        Button(onClick = onManageCards) { Text(stringResource(R.string.bills_add_card)) }
                        TextButton(onClick = onOpenGuide) { Text(stringResource(R.string.bills_read_guide)) }
                    }
                }
                return@LazyColumn
            }

            item { Controls(state, onAutoSendChange, onScan, onSend) }
            if (state.status != Status.Idle) item { StatusMessage(state.status) }
            if (paymentSuggestions > 0) item { SuggestionsMessage(paymentSuggestions, onOpenInstallments) }

            if (state.bills.isEmpty()) {
                item {
                    EmptyState(
                        icon = AppIcon.INCOMING,
                        title = stringResource(R.string.bills_empty_title),
                        text = stringResource(R.string.bills_empty),
                    )
                }
            }
            billsByDay.forEach { (day, bills) ->
                item(key = day) {
                    Text(
                        text = day,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp, start = 4.dp).semantics { heading() },
                    )
                }
                items(bills, key = Bill::id) { bill -> BillRow(bill, onClick = { onEditBill(bill.id) }) }
            }
        }
    }
}

@Composable
private fun Controls(
    state: BillsUiState,
    onAutoSendChange: (Boolean) -> Unit,
    onScan: () -> Unit,
    onSend: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AutoSendSwitch(state, onAutoSendChange)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onScan,
                    enabled = state.hasCards && !state.status.isBusy,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.bills_scan))
                }
                OutlinedButton(
                    onClick = onSend,
                    enabled = state.bills.isNotEmpty() && !state.status.isBusy,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.bills_send))
                }
            }
        }
    }
}

@Composable
private fun AutoSendSwitch(state: BillsUiState, onChange: (Boolean) -> Unit) {
    val isEnabled = state.autoSend || state.hasCards
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = state.autoSend, enabled = isEnabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.bills_auto_send),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = when {
                    state.unsentBills > 0 ->
                        pluralStringResource(R.plurals.bills_unsent, state.unsentBills, state.unsentBills)
                    state.bills.isNotEmpty() -> stringResource(R.string.bills_all_sent)
                    else -> stringResource(R.string.bills_auto_send_help)
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(checked = state.autoSend, onCheckedChange = null, enabled = isEnabled)
    }
}

@Composable
private fun StatusMessage(status: Status) {
    val text = when (status) {
        Status.Idle -> return
        Status.Scanning -> stringResource(R.string.bills_scanning)
        Status.Sending -> stringResource(R.string.bills_sending)
        Status.SmsPermissionDenied -> stringResource(R.string.bills_permission_denied)
        Status.ScanFailed -> stringResource(R.string.bills_scan_failed)
        Status.GoogleSignInNeeded -> stringResource(R.string.bills_sign_in_needed)
        Status.GoogleSignInFailed -> stringResource(R.string.bills_sign_in_failed)
        Status.Offline -> stringResource(R.string.bills_offline)
        Status.SendFailed -> stringResource(R.string.bills_send_failed)
        is Status.Scanned -> pluralStringResource(R.plurals.bills_found, status.newBills, status.newBills)
        is Status.Sent -> pluralStringResource(R.plurals.bills_sent, status.bills, status.bills)
    }
    val isProblem = !status.isBusy && status !is Status.Scanned && status !is Status.Sent
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (isProblem) colors.errorContainer else colors.secondaryContainer,
        contentColor = if (isProblem) colors.onErrorContainer else colors.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (status.isBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(text, Modifier.weight(1f))
            if (status is Status.Sent) {
                val uriHandler = LocalUriHandler.current
                TextButton(onClick = { uriHandler.openUri(status.sheetUrl) }) {
                    Text(stringResource(R.string.bills_open_sheet))
                }
            }
        }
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
            text = pluralStringResource(R.plurals.bills_payment_suggestions, count, count),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun BillRow(bill: Bill, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BillSummary(bill)
            val details = with(bill.details) {
                (listOf(category) + tags.map { "#$it" } + note).filter(String::isNotEmpty)
            }
            if (details.isEmpty()) {
                Text(
                    text = stringResource(R.string.bills_add_category),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = details.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
internal fun BillSummary(bill: Bill, showDay: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val isDeposit = bill.type == TransactionType.DEPOSIT
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(if (isDeposit) colors.tertiaryContainer else colors.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                icon = if (isDeposit) AppIcon.INCOMING else AppIcon.OUTGOING,
                description = null,
                modifier = Modifier.size(20.dp),
                tint = if (isDeposit) colors.onTertiaryContainer else colors.onSurfaceVariant,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = bill.amount.label(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isDeposit) colors.tertiary else colors.onSurface,
            )
            Text(
                text = "${bill.type.label()} · ${bill.cardName.ifEmpty { bill.sender }}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (showDay) {
                Text(
                    text = formatDay(bill.receivedAtEpochMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Text(
            text = formatTime(bill.receivedAtEpochMillis),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}
