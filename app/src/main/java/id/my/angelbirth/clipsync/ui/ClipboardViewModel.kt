package id.my.angelbirth.clipsync.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.my.angelbirth.clipsync.data.local.ClipSyncDatabase
import id.my.angelbirth.clipsync.data.local.ClipboardItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ClipboardViewModel(application: Application) : AndroidViewModel(application) {
    private val database = ClipSyncDatabase.getDatabase(application)
    private val dao = database.clipboardDao()

    val history: StateFlow<List<ClipboardItem>> = dao.getAllItems()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun deleteItem(item: ClipboardItem) {
        viewModelScope.launch {
            dao.delete(item)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            dao.deleteAll()
        }
    }
}
