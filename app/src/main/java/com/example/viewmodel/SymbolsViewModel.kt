package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SavedItemType
import com.example.data.repository.StudioRepository
import com.example.domain.GlitchAndTextTools
import com.example.domain.InvisibleCharOption
import com.example.domain.SymbolCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SymbolsSubTab {
    SYMBOLS,
    DIVIDERS,
    KAOMOJIS,
    INVISIBLE
}

data class SymbolsUiState(
    val activeSubTab: SymbolsSubTab = SymbolsSubTab.SYMBOLS,
    val searchQuery: String = "",
    val selectedSymbolGroupId: String = "all",
    val comboModeEnabled: Boolean = false,
    val comboDraft: String = "",
    // Invisible text state
    val selectedInvisibleOption: InvisibleCharOption = GlitchAndTextTools.invisibleOptions.first(),
    val invisibleRepeatCount: Int = 3,
    val invisibleTestBox: String = ""
) {
    val invisibleOutput: String
        get() = GlitchAndTextTools.buildInvisibleString(selectedInvisibleOption, invisibleRepeatCount)

    val filteredSymbolGroups: List<com.example.domain.SymbolGroup>
        get() {
            val q = searchQuery.trim()
            return SymbolCatalog.symbolGroups.filter { group ->
                val groupMatch = selectedSymbolGroupId == "all" || group.id == selectedSymbolGroupId
                val queryMatch = q.isEmpty() ||
                    group.title.contains(q, ignoreCase = true) ||
                    group.items.any { it.contains(q, ignoreCase = true) }
                groupMatch && queryMatch
            }
        }
}

class SymbolsViewModel(
    private val repository: StudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SymbolsUiState())
    val uiState: StateFlow<SymbolsUiState> = _uiState.asStateFlow()

    val savedContents: StateFlow<Set<String>> = repository.savedContentSet.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    fun selectSubTab(tab: SymbolsSubTab) {
        _uiState.update { it.copy(activeSubTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectSymbolGroup(groupId: String) {
        _uiState.update { it.copy(selectedSymbolGroupId = groupId) }
    }

    fun toggleComboMode(enabled: Boolean) {
        _uiState.update { it.copy(comboModeEnabled = enabled) }
    }

    fun appendToCombo(text: String) {
        _uiState.update { it.copy(comboDraft = it.comboDraft + text) }
    }

    fun updateComboDraft(value: String) {
        _uiState.update { it.copy(comboDraft = value) }
    }

    fun backspaceCombo() {
        _uiState.update { state ->
            if (state.comboDraft.isEmpty()) state
            else {
                val count = state.comboDraft.length
                val lastStart = runCatching {
                    state.comboDraft.offsetByCodePoints(count, -1)
                }.getOrDefault((count - 1).coerceAtLeast(0))
                state.copy(comboDraft = state.comboDraft.substring(0, lastStart))
            }
        }
    }

    fun clearCombo() {
        _uiState.update { it.copy(comboDraft = "") }
    }

    fun selectInvisibleOption(option: InvisibleCharOption) {
        _uiState.update { it.copy(selectedInvisibleOption = option) }
    }

    fun updateInvisibleRepeatCount(count: Int) {
        _uiState.update { it.copy(invisibleRepeatCount = count.coerceIn(1, 50)) }
    }

    fun updateInvisibleTestBox(value: String) {
        _uiState.update { it.copy(invisibleTestBox = value) }
    }

    fun recordCopy(content: String, sourceLabel: String) {
        viewModelScope.launch {
            repository.recordCopy(content, sourceLabel)
        }
    }

    fun toggleFavorite(title: String, content: String, subtitle: String) {
        viewModelScope.launch {
            val isSaved = savedContents.value.contains(content)
            repository.toggleFavorite(
                itemType = SavedItemType.SYMBOL_COMBO,
                title = title,
                content = content,
                subtitle = subtitle,
                currentlySaved = isSaved
            )
        }
    }
}
