package app.billing.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource

/** Lets the user type a new category, or choose one from [usedCategories] and a few common ones. */
@Composable
fun CategoryField(
    label: String,
    category: String,
    usedCategories: List<String>,
    onChange: (String) -> Unit,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val options = (usedCategories + stringArrayResource(R.array.common_categories)).distinct()

    OutlinedTextField(
        value = category,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        trailingIcon = {
            Box {
                IconButton(onClick = { isMenuOpen = true }) {
                    AppIcon(AppIcon.EXPAND, stringResource(R.string.category_choose))
                }
                DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                onChange(option)
                                isMenuOpen = false
                            },
                        )
                    }
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
