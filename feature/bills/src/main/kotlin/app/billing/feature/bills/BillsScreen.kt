package app.billing.feature.bills

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.core.designsystem.label
import app.billing.core.googleauth.rememberSheetAccessLauncher
import app.billing.shared.domain.Bill
import org.koin.compose.viewmodel.koinViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun BillsRoute(onManageCards: () -> Unit, onOpenGuide: () -> Unit, onEditBill: (String) -> Unit) {
    val viewModel = koinViewModel<BillsViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
        onManageCards = onManageCards,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillsScreen(
    state: BillsUiState,
    onManageCards: () -> Unit,
    onOpenGuide: () -> Unit,
    onEditBill: (String) -> Unit,
    onAutoSendChange: (Boolean) -> Unit,
    onScan: () -> Unit,
    onSend: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.bills_title)) },
                actions = {
                    TextButton(onClick = onOpenGuide) { Text(stringResource(R.string.bills_guide)) }
                    TextButton(onClick = onManageCards) { Text(stringResource(R.string.bills_manage_cards)) }
                },
            )
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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

            AutoSendSwitch(state, onAutoSendChange)
            StatusMessage(state.status)

            if (state.bills.isEmpty()) {
                val hint = if (state.hasCards) R.string.bills_empty else R.string.bills_no_cards
                Text(stringResource(hint), Modifier.padding(16.dp))
            } else {
                LazyColumn {
                    items(state.bills, key = Bill::id) { bill ->
                        BillRow(bill, onClick = { onEditBill(bill.id) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoSendSwitch(state: BillsUiState, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = state.autoSend,
                enabled = state.autoSend || state.hasCards,
                role = Role.Switch,
                onValueChange = onChange,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.bills_auto_send))
            if (state.unsentBills > 0) {
                Text(
                    text = pluralStringResource(R.plurals.bills_unsent, state.unsentBills, state.unsentBills),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Switch(checked = state.autoSend, onCheckedChange = null, enabled = state.autoSend || state.hasCards)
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
    Text(text, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

    if (status is Status.Sent) {
        val uriHandler = LocalUriHandler.current
        TextButton(onClick = { uriHandler.openUri(status.sheetUrl) }) {
            Text(stringResource(R.string.bills_open_sheet))
        }
    }
}

@Composable
private fun BillRow(bill: Bill, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp)) {
        BillSummary(bill)
        val details = with(bill.details) {
            (listOf(category) + tags.map { "#$it" } + note).filter(String::isNotEmpty)
        }
        if (details.isNotEmpty()) {
            Text(details.joinToString(" · "), color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun BillSummary(bill: Bill) {
    Column {
        Text(
            text = "${bill.type.label()}: ${bill.amount.toDecimalString()} ${bill.amount.currency.label()}",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(bill.cardName.ifEmpty { bill.sender })
        Text(
            text = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(Date(bill.receivedAtEpochMillis)),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
