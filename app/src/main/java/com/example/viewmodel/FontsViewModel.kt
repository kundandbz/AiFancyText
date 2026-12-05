package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SavedItemType
import com.example.data.repository.StudioRepository
import com.example.domain.FontCategory
import com.example.domain.GlitchAndTextTools
import com.example.domain.GlitchPreset
import com.example.domain.RenderedFontStyle
import com.example.domain.TextDecorator
import com.example.domain.UnicodeFontEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FontsSubMode {
    FONTS,
    GLITCH
}

data class FontsUiState(
    val inputText: String = "AI Fancy Text",
    val subMode: FontsSubMode = FontsSubMode.FONTS,
    val selectedCategory: FontCategory = FontCategory.ALL,
    val selectedDecorator: TextDecorator = UnicodeFontEngine.decorators.first(),
    val onlySafeFonts: Boolean = false,
    val styleSearchQuery: String = "",
    val renderedStyles: List<RenderedFontStyle> = UnicodeFontEngine.renderAll("AI Fancy Text"),
    val isCurrentPhraseCached: Boolean = true,
    val loadedFromOfflineCache: Boolean = false,
    // Glitch / Zalgo Lab state
    val zalgoUp: Int = 3,
    val zalgoMid: Int = 2,
    val zalgoDown: Int = 3,
    val zalgoSeed: Int = 42,
    val zalgoOutput: String = GlitchAndTextTools.generateZalgo("AI Fancy Text", 3, 2, 3, 42),
    // Text Repeater & Flip state
    val repeatCount: Int = 5,
    val repeatNewLine: Boolean = true
) {
    val filteredStyles: List<RenderedFontStyle>
        get() {
            val q = styleSearchQuery.trim()
            return renderedStyles.filter { style ->
                val catMatch = selectedCategory == FontCategory.ALL || style.category == selectedCategory
                val safeMatch = !onlySafeFonts || style.compatibility.isSafeDefault
                val queryMatch = q.isEmpty() ||
                    style.name.contains(q, ignoreCase = true) ||
                    style.category.label.contains(q, ignoreCase = true) ||
                    style.compatibility.label.contains(q, ignoreCase = true)
                catMatch && safeMatch && queryMatch
            }
        }

    val repeatedPreview: String
        get() = GlitchAndTextTools.repeatText(inputText, repeatCount, repeatNewLine)

    val reversedPreview: String
        get() = GlitchAndTextTools.reverseText(inputText)

    val flippedPreview: String
        get() = GlitchAndTextTools.flipText(inputText)
}

class FontsViewModel(
    private val repository: StudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FontsUiState())
    val uiState: StateFlow<FontsUiState> = _uiState.asStateFlow()

    val savedContents: StateFlow<Set<String>> = repository.savedContentSet.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    val totalCachedPreviews: StateFlow<Int> = repository.totalCachedPreviews.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    private var cacheDebounceJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultOfflineCacheSeeded()
        }
    }

    fun onInputChange(newText: String) {
        val current = _uiState.value
        val styles = UnicodeFontEngine.renderAll(newText, current.selectedDecorator)
        val zalgo = GlitchAndTextTools.generateZalgo(
            newText,
            current.zalgoUp,
            current.zalgoMid,
            current.zalgoDown,
            current.zalgoSeed
        )
        val willScheduleCache = newText.trim().length >= 2
        _uiState.update {
            it.copy(
                inputText = newText,
                renderedStyles = styles,
                zalgoOutput = zalgo,
                loadedFromOfflineCache = false,
                isCurrentPhraseCached = !willScheduleCache
            )
        }
        scheduleOfflineCache(newText)
    }

    fun loadCachedPhraseFromRoom(phrase: String) {
        viewModelScope.launch {
            val cached = repository.getCachedPreviewsForPhrase(phrase)
            val decorator = UnicodeFontEngine.decorators.first()
            val styles = if (cached.isNotEmpty()) {
                val byId = cached.associateBy { it.styleId }
                UnicodeFontEngine.allStyles.map { def ->
                    val hit = byId[def.id]
                    RenderedFontStyle(
                        id = def.id,
                        name = def.name,
                        category = def.category,
                        compatibility = def.compatibility,
                        rendered = hit?.renderedText ?: def.transform(phrase)
                    )
                }
            } else {
                UnicodeFontEngine.renderAll(phrase, decorator)
            }
            val current = _uiState.value
            _uiState.update {
                it.copy(
                    inputText = phrase,
                    subMode = FontsSubMode.FONTS,
                    selectedDecorator = decorator,
                    renderedStyles = styles,
                    isCurrentPhraseCached = true,
                    loadedFromOfflineCache = cached.isNotEmpty(),
                    zalgoOutput = GlitchAndTextTools.generateZalgo(
                        phrase,
                        current.zalgoUp,
                        current.zalgoMid,
                        current.zalgoDown,
                        current.zalgoSeed
                    )
                )
            }
        }
    }

    fun onSubModeChange(mode: FontsSubMode) {
        _uiState.update { it.copy(subMode = mode) }
    }

    fun onCategorySelect(category: FontCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onToggleSafeFontsOnly() {
        _uiState.update { it.copy(onlySafeFonts = !it.onlySafeFonts) }
    }

    fun onStyleSearchChange(query: String) {
        _uiState.update { it.copy(styleSearchQuery = query) }
    }

    fun onDecoratorSelect(decorator: TextDecorator) {
        val current = _uiState.value
        _uiState.update {
            it.copy(
                selectedDecorator = decorator,
                renderedStyles = UnicodeFontEngine.renderAll(current.inputText, decorator)
            )
        }
    }

    fun onZalgoAdjust(up: Int, mid: Int, down: Int) {
        val current = _uiState.value
        _uiState.update {
            it.copy(
                zalgoUp = up,
                zalgoMid = mid,
                zalgoDown = down,
                zalgoOutput = GlitchAndTextTools.generateZalgo(
                    current.inputText,
                    up,
                    mid,
                    down,
                    current.zalgoSeed
                )
            )
        }
    }

    fun onZalgoPreset(preset: GlitchPreset) {
        onZalgoAdjust(preset.up, preset.mid, preset.down)
    }

    fun randomizeZalgo() {
        val current = _uiState.value
        val nextSeed = current.zalgoSeed + 17
        _uiState.update {
            it.copy(
                zalgoSeed = nextSeed,
                zalgoOutput = GlitchAndTextTools.generateZalgo(
                    current.inputText,
                    current.zalgoUp,
                    current.zalgoMid,
                    current.zalgoDown,
                    nextSeed
                )
            )
        }
    }

    fun onRepeatCountChange(count: Int) {
        _uiState.update { it.copy(repeatCount = count.coerceIn(1, 50)) }
    }

    fun onRepeatNewLineToggle(newLine: Boolean) {
        _uiState.update { it.copy(repeatNewLine = newLine) }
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
                itemType = SavedItemType.FONT,
                title = title,
                content = content,
                subtitle = subtitle,
                currentlySaved = isSaved
            )
        }
    }

    private fun scheduleOfflineCache(rawText: String) {
        cacheDebounceJob?.cancel()
        val trimmed = rawText.trim()
        if (trimmed.length < 2) return
        cacheDebounceJob = viewModelScope.launch {
            delay(750L)
            val baseStyles = UnicodeFontEngine.renderAll(trimmed)
            repository.cacheFontPreviews(trimmed, baseStyles)
            if (_uiState.value.inputText.trim() == trimmed) {
                _uiState.update { it.copy(isCurrentPhraseCached = true) }
            }
        }
    }
}
