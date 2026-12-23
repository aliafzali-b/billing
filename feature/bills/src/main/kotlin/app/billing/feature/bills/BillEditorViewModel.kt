package app.billing.feature.bills

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.billing.shared.domain.AutoSend
import app.billing.shared.domain.Bill
import app.billing.shared.domain.BillDetails
import app.billing.shared.domain.BillRepository
import app.billing.shared.domain.parseTags
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class BillEditorViewModel(
    billId: String,
    private val repository: BillRepository,
    private val autoSend: AutoSend,
) : ViewModel() {
    /** Null while loading. */
    var bill by mutableStateOf<Bill?>(null)
        private set

    var category by mutableStateOf("")
    var tags by mutableStateOf("")
    var note by mutableStateOf("")

    val usedCategories = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val loaded = repository.observeBills().first().find { it.id == billId } ?: return@launch
            category = loaded.details.category
            tags = loaded.details.tags.joinToString()
            note = loaded.details.note
            bill = loaded
        }
    }

    fun save(onDone: () -> Unit) {
        val bill = bill ?: return
        val details = BillDetails(category.trim(), parseTags(tags), note.trim())
        viewModelScope.launch {
            if (details != bill.details) {
                repository.updateDetails(bill.id, details)
                autoSend.sendSoon()
            }
            onDone()
        }
    }
}
