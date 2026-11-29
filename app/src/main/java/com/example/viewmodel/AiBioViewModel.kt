package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiContentRepository
import com.example.data.ai.GeneratedBioItem
import com.example.data.ai.SocialPlatformSpec
import com.example.data.local.SavedItemType
import com.example.data.repository.StudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AiBioGenerationState {
    data object Idle : AiBioGenerationState
    data object Loading : AiBioGenerationState
    data class Success(
        val bios: List<GeneratedBioItem>,
        val isOfflineTemplate: Boolean
    ) : AiBioGenerationState
    data class Error(val message: String) : AiBioGenerationState
}

data class AiBioUiState(
    val selectedPlatform: SocialPlatformSpec = AiContentRepository.socialPlatforms.first(),
    val selectedVibe: String = AiContentRepository.bioVibes.first(),
    val keywords: String = "",
    val profileHandle: String = "neon.studio",
    val includeEmojis: Boolean = true,
    val useFancyFont: Boolean = true,
    val isOnline: Boolean = true,
    val generationState: AiBioGenerationState = AiBioGenerationState.Idle,
    val selectedBioIndex: Int = 0,
    val editablePreviewBio: String = "✦ 𝗔𝗲𝘀𝘁𝗵𝗲𝘁𝗶𝗰 𝗖𝗿𝗲𝗮𝘁𝗼𝗿\n✧ ᴅɪɢɪᴛᴀʟ ᴀʀᴛ & ᴍɪᴅɴɪɢʜᴛ ᴠɪʙᴇs\n↳ New drops every Friday"
)

class AiBioViewModel(
    private val aiRepository: AiContentRepository,
    private val studioRepository: StudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AiBioUiState(isOnline = aiRepository.isNetworkAvailable())
    )
    val uiState: StateFlow<AiBioUiState> = _uiState.asStateFlow()

    val savedContents: StateFlow<Set<String>> = studioRepository.savedContentSet.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    fun refreshConnectivity() {
        _uiState.update { it.copy(isOnline = aiRepository.isNetworkAvailable()) }
    }

    fun selectPlatform(platform: SocialPlatformSpec) {
        _uiState.update {
            it.copy(
                selectedPlatform = platform,
                editablePreviewBio = it.editablePreviewBio.take(platform.charLimit)
            )
        }
    }

    fun selectVibe(vibe: String) {
        _uiState.update { it.copy(selectedVibe = vibe) }
    }

    fun updateKeywords(value: String) {
        _uiState.update { it.copy(keywords = value) }
    }

    fun updateProfileHandle(value: String) {
        _uiState.update { it.copy(profileHandle = value.take(28)) }
    }

    fun toggleEmojis(enabled: Boolean) {
        _uiState.update { it.copy(includeEmojis = enabled) }
    }

    fun toggleFancyFont(enabled: Boolean) {
        _uiState.update { it.copy(useFancyFont = enabled) }
    }

    fun updateEditablePreview(value: String) {
        _uiState.update { it.copy(editablePreviewBio = value) }
    }

    fun selectGeneratedBio(index: Int, bio: GeneratedBioItem) {
        _uiState.update {
            it.copy(
                selectedBioIndex = index,
                editablePreviewBio = bio.bioText
            )
        }
    }

    fun generateWithAi() {
        val current = _uiState.value
        val online = aiRepository.isNetworkAvailable()
        _uiState.update { it.copy(isOnline = online) }

        if (!online) {
            generateOfflineTemplates()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(generationState = AiBioGenerationState.Loading) }
            try {
                val bios = aiRepository.generateLiveBios(
                    platform = current.selectedPlatform,
                    vibe = current.selectedVibe,
                    keywords = current.keywords,
                    includeEmojis = current.includeEmojis,
                    useFancyFont = current.useFancyFont
                )
                _uiState.update {
                    it.copy(
                        generationState = AiBioGenerationState.Success(
                            bios = bios,
                            isOfflineTemplate = false
                        ),
                        selectedBioIndex = 0,
                        editablePreviewBio = bios.first().bioText
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(
                        generationState = AiBioGenerationState.Error(
                            "AI generation timed out after 60 seconds. Retry or use Offline Templates."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        generationState = AiBioGenerationState.Error(
                            e.localizedMessage
                                ?: "Live AI generation failed. Check connection or try Offline Templates."
                        )
                    )
                }
            }
        }
    }

    fun generateOfflineTemplates() {
        val current = _uiState.value
        val bios = aiRepository.generateOfflineBios(
            platform = current.selectedPlatform,
            vibe = current.selectedVibe,
            keywords = current.keywords,
            includeEmojis = current.includeEmojis,
            useFancyFont = current.useFancyFont
        )
        _uiState.update {
            it.copy(
                generationState = AiBioGenerationState.Success(
                    bios = bios,
                    isOfflineTemplate = true
                ),
                selectedBioIndex = 0,
                editablePreviewBio = bios.first().bioText
            )
        }
    }

    fun recordCopy(content: String) {
        viewModelScope.launch {
            studioRepository.recordCopy(content, "${_uiState.value.selectedPlatform.name} Bio")
        }
    }

    fun toggleFavorite(content: String, title: String) {
        viewModelScope.launch {
            val isSaved = savedContents.value.contains(content)
            studioRepository.toggleFavorite(
                itemType = SavedItemType.BIO,
                title = title,
                content = content,
                subtitle = "${_uiState.value.selectedPlatform.name} • ${_uiState.value.selectedVibe}",
                currentlySaved = isSaved
            )
        }
    }
}
