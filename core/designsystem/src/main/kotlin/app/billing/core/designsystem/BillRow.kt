package app.billing.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.billing.shared.domain.Bill
import app.billing.shared.domain.TransactionType

/** A transaction in a list. The note comes before the category and tags, because it is what users write most. */
@Composable
fun BillRow(bill: Bill, showDay: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val note = bill.details.note
    val labels = with(bill.details) { (listOf(category) + tags.map { "#$it" }).filter(String::isNotEmpty) }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BillSummary(bill, showDay)
            if (note.isNotEmpty()) {
                Text(note, style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(
                    text = stringResource(R.string.bill_add_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (labels.isNotEmpty()) {
                Text(
                    text = labels.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primary,
                )
            }
        }
    }
}

@Composable
fun BillSummary(bill: Bill, showDay: Boolean = false) {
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
