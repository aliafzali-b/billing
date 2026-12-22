package app.billing.feature.bills

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.billing.shared.domain.Bill
import app.billing.shared.domain.Money
import org.koin.compose.viewmodel.koinViewModel
import java.math.BigDecimal
import java.text.DateFormat
import java.util.Date

@Composable
fun BillsRoute() {
    val viewModel = koinViewModel<BillsViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permission = rememberLauncherForActivityResult(RequestPermission(), viewModel::onPermissionResult)

    // When the permission is already granted, the launcher reports that without showing a dialog.
    BillsScreen(state = state, onScan = { permission.launch(Manifest.permission.READ_SMS) })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillsScreen(state: BillsUiState, onScan: () -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.bills_title)) }) },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            val scanning = state.scan == ScanState.Running
            Button(
                onClick = onScan,
                enabled = !scanning,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Text(stringResource(if (scanning) R.string.bills_scanning else R.string.bills_scan))
            }

            scanMessage(state.scan)?.let { Text(it, Modifier.padding(16.dp)) }

            if (state.bills.isEmpty()) {
                Text(stringResource(R.string.bills_empty), Modifier.padding(16.dp))
            } else {
                LazyColumn {
                    items(state.bills, key = Bill::id) { bill ->
                        BillRow(bill)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun scanMessage(scan: ScanState): String? = when (scan) {
    ScanState.Idle, ScanState.Running -> null
    ScanState.PermissionDenied -> stringResource(R.string.bills_permission_denied)
    ScanState.Failed -> stringResource(R.string.bills_scan_failed)
    is ScanState.Finished -> pluralStringResource(R.plurals.bills_found, scan.newBills, scan.newBills)
}

@Composable
private fun BillRow(bill: Bill) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text(bill.amount.formatted(), style = MaterialTheme.typography.titleMedium)
        Text(bill.sender)
        Text(
            text = DateFormat.getDateInstance().format(Date(bill.receivedAtEpochMillis)),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

internal fun Money.formatted(): String =
    "${BigDecimal.valueOf(minorUnits, currency.fractionDigits).toPlainString()} ${currency.name}"
