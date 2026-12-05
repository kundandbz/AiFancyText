package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiContentRepository
import com.example.data.ai.AiGamerAliasItem
import com.example.data.local.SavedItemType
import com.example.data.repository.StudioRepository
import com.example.domain.ByteCheckResult
import com.example.domain.DiscordStyledItem
import com.example.domain.DiscordTimestampItem
import com.example.domain.DuoGamerPair
import com.example.domain.GamePlatformSpec
import com.example.domain.GamerDiscordEngine
import com.example.domain.StyledGamerTag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GamerDiscordTab {
    GAMER_TAGS,
    DISCORD_STYLER,
    TIMESTAMPS
}

enum class DiscordStyleMode {
    CHANNELS,
    ROLES,
    MESSAGES
}

sealed interface AiAliasState {
    data object Idle : AiAliasState
    data object Loading : AiAliasState
    data class Success(val aliases: List<AiGamerAliasItem>, val isOffline: Boolean) : AiAliasState
    data class Error(val message: String) : AiAliasState
}

data class GamerDiscordUiState(
    val activeTab: GamerDiscordTab = GamerDiscordTab.GAMER_TAGS,
    // Gamer tags state
    val nicknameInput: String = "ShadowX",
    val clanTagInput: String = "",
    val riotTagInput: String = "",
    val selectedGame: GamePlatformSpec = GamerDiscordEngine.gamePlatforms.first(),
    val includeVBadge: Boolean = true,
    val selectedVBadge: String = GamerDiscordEngine.vBadges.first(),
    val onlyFitsGameLimit: Boolean = false,
    // Custom Manual Mix & Match Builder state
    val customLeftDecor: String = "メ",
    val customRightSuffix: String = "ツ",
    val customFontId: String = "small_caps",
    // Duo Matching Names state
    val showDuoBuilder: Boolean = false,
    val duoPartnerInput: String = "Luna",
    val generatedTags: List<StyledGamerTag> = GamerDiscordEngine.generateGamerTags("ShadowX", "", true, "Ⓥ"),
    val aiAliasState: AiAliasState = AiAliasState.Idle,
    // Discord styler state
    val discordStyleMode: DiscordStyleMode = DiscordStyleMode.CHANNELS,
    val discordNameInput: String = "announcements",
    val discordChannelEmoji: String = "📢",
    val discordMessageDraft: String = "# ✧ Welcome to the Server\n**Read the rules** and grab your `roles`!",
    val styledChannels: List<DiscordStyledItem> = GamerDiscordEngine.generateDiscordChannels("announcements", "📢"),
    val styledRoles: List<DiscordStyledItem> = GamerDiscordEngine.generateDiscordRoles("announcements"),
    // Discord timestamps state
    val targetEpochSeconds: Long = System.currentTimeMillis() / 1000L + 3600L,
    val nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
) {
    val customMixTag: String
        get() = GamerDiscordEngine.buildCustomMixTag(
            leftDecor = customLeftDecor,
            fontId = customFontId,
            rawName = nicknameInput,
            clanTag = clanTagInput,
            rightSuffix = customRightSuffix,
            includeVBadge = includeVBadge,
            vBadgeSymbol = selectedVBadge,
            riotTag = if (selectedGame.id == "valorant") riotTagInput else ""
        )

    val customMixByteCheck: ByteCheckResult
        get() {
            // For Valorant, Riot ID limit applies to the name portion before #TAG
            val checkTarget = if (selectedGame.id == "valorant" && riotTagInput.isNotBlank()) {
                customMixTag.substringBefore(" #")
            } else {
                customMixTag
            }
            return GamerDiscordEngine.checkBytes(checkTarget, selectedGame)
        }

    val filteredTags: List<StyledGamerTag>
        get() = if (!onlyFitsGameLimit) {
            generatedTags
        } else {
            generatedTags.filter { GamerDiscordEngine.checkBytes(it.tag, selectedGame).isValid }
        }

    val duoPairs: List<DuoGamerPair>
        get() = GamerDiscordEngine.generateDuoPairs(nicknameInput, duoPartnerInput)

    val inputByteCheck: ByteCheckResult
        get() = GamerDiscordEngine.checkBytes(nicknameInput, selectedGame)

    val timestampItems: List<DiscordTimestampItem>
        get() = GamerDiscordEngine.buildDiscordTimestamps(targetEpochSeconds, nowEpochSeconds)
}

class GamerDiscordViewModel(
    private val aiRepository: AiContentRepository,
    private val studioRepository: StudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GamerDiscordUiState())
    val uiState: StateFlow<GamerDiscordUiState> = _uiState.asStateFlow()

    val savedContents: StateFlow<Set<String>> = studioRepository.savedContentSet.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    fun selectTab(tab: GamerDiscordTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                nowEpochSeconds = System.currentTimeMillis() / 1000L
            )
        }
    }

    fun updateNickname(value: String) {
        _uiState.update { state ->
            state.copy(
                nicknameInput = value,
                generatedTags = GamerDiscordEngine.generateGamerTags(
                    value,
                    state.clanTagInput,
                    state.includeVBadge,
                    state.selectedVBadge
                )
            )
        }
    }

    fun updateClanTag(value: String) {
        val clean = value.take(6)
        _uiState.update { state ->
            state.copy(
                clanTagInput = clean,
                generatedTags = GamerDiscordEngine.generateGamerTags(
                    state.nicknameInput,
                    clean,
                    state.includeVBadge,
                    state.selectedVBadge
                )
            )
        }
    }

    fun updateRiotTag(value: String) {
        _uiState.update { it.copy(riotTagInput = value.filter { ch -> ch.isLetterOrDigit() }.take(5)) }
    }

    fun selectGame(game: GamePlatformSpec) {
        _uiState.update { it.copy(selectedGame = game) }
    }

    fun toggleOnlyFitsGameLimit() {
        _uiState.update { it.copy(onlyFitsGameLimit = !it.onlyFitsGameLimit) }
    }

    fun selectCustomLeftDecor(decor: String) {
        _uiState.update { it.copy(customLeftDecor = decor) }
    }

    fun selectCustomRightSuffix(suffix: String) {
        _uiState.update { it.copy(customRightSuffix = suffix) }
    }

    fun selectCustomFont(fontId: String) {
        _uiState.update { it.copy(customFontId = fontId) }
    }

    fun toggleDuoBuilder() {
        _uiState.update { it.copy(showDuoBuilder = !it.showDuoBuilder) }
    }

    fun updateDuoPartner(value: String) {
        _uiState.update { it.copy(duoPartnerInput = value) }
    }

    fun toggleVBadge(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                includeVBadge = enabled,
                generatedTags = GamerDiscordEngine.generateGamerTags(
                    state.nicknameInput,
                    state.clanTagInput,
                    enabled,
                    state.selectedVBadge
                )
            )
        }
    }

    fun selectVBadgeSymbol(symbol: String) {
        _uiState.update { state ->
            state.copy(
                selectedVBadge = symbol,
                includeVBadge = true,
                generatedTags = GamerDiscordEngine.generateGamerTags(
                    state.nicknameInput,
                    state.clanTagInput,
                    true,
                    symbol
                )
            )
        }
    }

    fun generateAiAliases() {
        val state = _uiState.value
        if (!aiRepository.isNetworkAvailable()) {
            val offline = aiRepository.generateOfflineGamerAliases(
                state.nicknameInput,
                state.includeVBadge
            )
            _uiState.update { it.copy(aiAliasState = AiAliasState.Success(offline, isOffline = true)) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(aiAliasState = AiAliasState.Loading) }
            try {
                val aliases = aiRepository.generateLiveGamerAliases(
                    baseName = state.nicknameInput,
                    gameName = state.selectedGame.name,
                    includeVBadge = state.includeVBadge
                )
                _uiState.update { it.copy(aiAliasState = AiAliasState.Success(aliases, isOffline = false)) }
            } catch (e: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(aiAliasState = AiAliasState.Error("AI alias generation timed out. Tap Offline Ideas or Retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(aiAliasState = AiAliasState.Error(e.localizedMessage ?: "Failed to generate AI aliases."))
                }
            }
        }
    }

    fun generateOfflineAliases() {
        val state = _uiState.value
        val offline = aiRepository.generateOfflineGamerAliases(state.nicknameInput, state.includeVBadge)
        _uiState.update { it.copy(aiAliasState = AiAliasState.Success(offline, isOffline = true)) }
    }

    fun selectDiscordStyleMode(mode: DiscordStyleMode) {
        _uiState.update { it.copy(discordStyleMode = mode) }
    }

    fun updateDiscordName(value: String) {
        _uiState.update { state ->
            state.copy(
                discordNameInput = value,
                styledChannels = GamerDiscordEngine.generateDiscordChannels(value, state.discordChannelEmoji),
                styledRoles = GamerDiscordEngine.generateDiscordRoles(value)
            )
        }
    }

    fun selectDiscordEmoji(emoji: String) {
        _uiState.update { state ->
            state.copy(
                discordChannelEmoji = emoji,
                styledChannels = GamerDiscordEngine.generateDiscordChannels(state.discordNameInput, emoji)
            )
        }
    }

    fun updateDiscordMessageDraft(value: String) {
        _uiState.update { it.copy(discordMessageDraft = value) }
    }

    fun wrapDiscordMarkdown(prefix: String, suffix: String) {
        _uiState.update { state ->
            val draft = state.discordMessageDraft
            val isBlockPrefix = suffix.isEmpty() && (prefix.startsWith("#") || prefix.startsWith(">"))
            val sampleText = when {
                prefix.startsWith("#") -> "Heading"
                prefix.startsWith(">") -> "Quote"
                else -> "text"
            }
            val token = "$prefix$sampleText$suffix"
            val updated = when {
                draft.isBlank() -> token
                isBlockPrefix -> "${draft.trimEnd()}\n$token"
                else -> "$draft $token"
            }
            state.copy(discordMessageDraft = updated)
        }
    }

    fun applyTimestampOffsetSeconds(offsetFromNowSeconds: Long) {
        val now = System.currentTimeMillis() / 1000L
        _uiState.update {
            it.copy(
                nowEpochSeconds = now,
                targetEpochSeconds = now + offsetFromNowSeconds
            )
        }
    }

    fun adjustTimestampBySeconds(deltaSeconds: Long) {
        val now = System.currentTimeMillis() / 1000L
        _uiState.update {
            it.copy(
                nowEpochSeconds = now,
                targetEpochSeconds = (it.targetEpochSeconds + deltaSeconds).coerceAtLeast(0L)
            )
        }
    }

    fun recordCopy(content: String, sourceLabel: String) {
        viewModelScope.launch {
            studioRepository.recordCopy(content, sourceLabel)
        }
    }

    fun toggleFavorite(itemType: String, title: String, content: String, subtitle: String) {
        viewModelScope.launch {
            val isSaved = savedContents.value.contains(content)
            studioRepository.toggleFavorite(
                itemType = itemType,
                title = title,
                content = content,
                subtitle = subtitle,
                currentlySaved = isSaved
            )
        }
    }

    fun saveGamerFavorite(title: String, content: String) {
        toggleFavorite(
            itemType = SavedItemType.GAMER_TAG,
            title = title,
            content = content,
            subtitle = _uiState.value.selectedGame.name
        )
    }

    fun saveDiscordFavorite(title: String, content: String) {
        toggleFavorite(
            itemType = SavedItemType.DISCORD,
            title = title,
            content = content,
            subtitle = "Discord Studio"
        )
    }
}
