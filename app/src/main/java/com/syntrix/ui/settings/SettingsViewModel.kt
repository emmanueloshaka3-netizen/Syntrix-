package com.syntrix.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.syntrix.data.SettingsStore
import com.syntrix.syntrixContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val store: SettingsStore) : ViewModel() {
    val recentCount: StateFlow<Int> = store.recentCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsStore.DEFAULT_RECENT_COUNT)

    fun setRecentCount(count: Int) {
        viewModelScope.launch { store.setRecentCount(count) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SettingsViewModel(syntrixContainer().settingsStore) }
        }
    }
}
