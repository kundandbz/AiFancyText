package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CachedPhraseSummary
import com.example.data.local.CopyHistoryEntity
import com.example.data.local.SavedItemEntity
import com.example.data.repository.StudioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SavedSubTab {
    FAVORITES,
    OFFLINE_CACHE,
    HISTORY
}

data class SavedFilterState(
    val activeSubTab: SavedSubTab = SavedSubTab.FAVORITES,
    val selectedTypeFilter: String = "ALL"
)

class SavedViewModel(
    private val repository: StudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SavedFilterState())
    val uiState: StateFlow<SavedFilterState> = _uiState.asStateFlow()

    val savedItems: StateFlow<List<SavedItemEntity>> = repository.savedItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cachedPhrases: StateFlow<List<CachedPhraseSummary>> =
        repository.cachedPhraseSummaries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val totalCachedCount: StateFlow<Int> = repository.totalCachedPreviews.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val copyHistory: StateFlow<List<CopyHistoryEntity>> = repository.copyHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun selectSubTab(tab: SavedSubTab) {
        _uiState.update { it.copy(activeSubTab = tab) }
    }

    fun selectTypeFilter(type: String) {
        _uiState.update { it.copy(selectedTypeFilter = type) }
    }

    fun deleteSavedItem(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedItem(id)
        }
    }

    fun deleteCachedPhrase(phrase: String) {
        viewModelScope.launch {
            repository.deleteCachedPhrase(phrase)
        }
    }

    fun clearAllCache() {
        viewModelScope.launch {
            repository.clearOfflineCache()
        }
    }

    fun reseedDefaultCache() {
        viewModelScope.launch {
            repository.ensureDefaultOfflineCacheSeeded()
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun recordCopy(content: String, sourceLabel: String) {
        viewModelScope.launch {
            repository.recordCopy(content, sourceLabel)
        }
    }
}
