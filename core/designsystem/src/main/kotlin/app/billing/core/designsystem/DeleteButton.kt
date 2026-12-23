package app.billing.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** Deletes only after the user confirms. [consequence] says what else is deleted or kept. */
@Composable
fun DeleteButton(label: String, itemName: String, consequence: String, onDelete: () -> Unit) {
    var isAsking by remember { mutableStateOf(false) }
    TextButton(onClick = { isAsking = true }, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = MaterialTheme.colorScheme.error)
    }
    if (isAsking) {
        AlertDialog(
            onDismissRequest = { isAsking = false },
            title = { Text(stringResource(R.string.delete_title, itemName)) },
            text = { Text(consequence) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isAsking = false
                        onDelete()
                    },
                ) {
                    Text(label, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { isAsking = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
