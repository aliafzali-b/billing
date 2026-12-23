package app.billing.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.billing.shared.domain.SolarDate

/** Shows a few options as chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Choices(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
            )
        }
    }
}

/** Picks a solar Hijri date from three menus, so an impossible date cannot be entered. */
@Composable
fun SolarDateField(label: String, date: SolarDate, years: IntRange, onChange: (SolarDate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Menu(
                options = (1..SolarDate.monthLength(date.year, date.month)).toList(),
                selected = date.day,
                label = { formatPlainNumber(it) },
                onSelect = { onChange(date.copy(day = it)) },
                modifier = Modifier.weight(1f),
            )
            Menu(
                options = (1..12).toList(),
                selected = date.month,
                label = ::monthName,
                onSelect = { onChange(SolarDate.of(date.year, it, date.day)) },
                modifier = Modifier.weight(1.6f),
            )
            Menu(
                options = (years + date.year).distinct().sorted(),
                selected = date.year,
                label = { formatPlainNumber(it) },
                onSelect = { onChange(SolarDate.of(it, date.month, date.day)) },
                modifier = Modifier.weight(1.3f),
            )
        }
    }
}

@Composable
private fun Menu(
    options: List<Int>,
    selected: Int,
    label: (Int) -> String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { isOpen = true },
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(label(selected), Modifier.weight(1f), maxLines = 1)
            AppIcon(AppIcon.EXPAND, description = null)
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = {
                        onSelect(option)
                        isOpen = false
                    },
                )
            }
        }
    }
}
