package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.GamerDiscordEngine
import com.example.ui.components.CompactMetricChip
import com.example.ui.components.StudioActionIconRow
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareFancyText
import com.example.ui.theme.ChalkText
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.DiscordDarkBg
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LightEmeraldSuccess
import com.example.ui.theme.MutedSlate
import com.example.viewmodel.AiAliasState
import com.example.viewmodel.DiscordStyleMode
import com.example.viewmodel.GamerDiscordTab
import com.example.viewmodel.GamerDiscordUiState
import com.example.viewmodel.GamerDiscordViewModel

@Composable
fun GamerDiscordScreen(
    viewModel: GamerDiscordViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedSet by viewModel.savedContents.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val shareTitle = stringResource(R.string.share_chooser_title)

    fun copyValue(text: String, label: String) {
        copyTextToClipboard(context, label, text)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.recordCopy(text, label)
        onShowMessage("Copied $label")
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudioHeader(
            title = stringResource(R.string.gamer_title),
            subtitle = stringResource(R.string.gamer_subtitle)
        )

        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            StudioSegmentedBar(
                items = listOf(
                    GamerDiscordTab.GAMER_TAGS to stringResource(R.string.tab_gamer_tags),
                    GamerDiscordTab.DISCORD_STYLER to stringResource(R.string.tab_discord_styler),
                    GamerDiscordTab.TIMESTAMPS to stringResource(R.string.tab_timestamps)
                ),
                selected = state.activeTab,
                onSelect = viewModel::selectTab,
                testTagPrefix = "gamer_tab"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (state.activeTab) {
            GamerDiscordTab.GAMER_TAGS -> GamerTagsWorkspace(
                state = state,
                savedSet = savedSet,
                viewModel = viewModel,
                onCopy = ::copyValue,
                onShare = { shareFancyText(context, it, shareTitle) },
                onShowMessage = onShowMessage
            )
            GamerDiscordTab.DISCORD_STYLER -> DiscordStylerWorkspace(
                state = state,
                savedSet = savedSet,
                viewModel = viewModel,
                onCopy = ::copyValue,
                onShare = { shareFancyText(context, it, shareTitle) },
                onShowMessage = onShowMessage
            )
            GamerDiscordTab.TIMESTAMPS -> DiscordTimestampWorkspace(
                state = state,
                viewModel = viewModel,
                onCopy = ::copyValue
            )
        }
    }
}

@Composable
private fun GamerTagsWorkspace(
    state: GamerDiscordUiState,
    savedSet: Set<String>,
    viewModel: GamerDiscordViewModel,
    onCopy: (String, String) -> Unit,
    onShare: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val successColor = if (isDark) EmeraldSuccess else LightEmeraldSuccess

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Inputs + Game Byte Checker
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.nicknameInput,
                        onValueChange = viewModel::updateNickname,
                        label = { Text("Nickname") },
                        placeholder = { Text(stringResource(R.string.gamer_input_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = scheme.surfaceVariant,
                            unfocusedContainerColor = scheme.surface,
                            focusedBorderColor = scheme.primary,
                            unfocusedBorderColor = scheme.outline
                        ),
                        modifier = Modifier
                            .weight(1.7f)
                            .testTag("gamer_nickname_input")
                    )
                    OutlinedTextField(
                        value = state.clanTagInput,
                        onValueChange = viewModel::updateClanTag,
                        label = { Text("Clan") },
                        placeholder = { Text("PRO") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = scheme.surfaceVariant,
                            unfocusedContainerColor = scheme.surface,
                            focusedBorderColor = scheme.secondary,
                            unfocusedBorderColor = scheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gamer_clan_input")
                    )
                }

                AnimatedVisibility(visible = state.selectedGame.id == "valorant") {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.riotTagInput,
                            onValueChange = viewModel::updateRiotTag,
                            label = { Text("Valorant Riot #TAG (Optional)") },
                            prefix = { Text("#", color = scheme.secondary, fontWeight = FontWeight.Bold) },
                            placeholder = { Text("NA1") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = scheme.surfaceVariant,
                                unfocusedContainerColor = scheme.surface,
                                focusedBorderColor = scheme.secondary,
                                unfocusedBorderColor = scheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gamer_riot_tag_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GamerDiscordEngine.gamePlatforms, key = { it.id }) { game ->
                        val selected = state.selectedGame.id == game.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectGame(game) },
                            label = { Text(game.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primary,
                                selectedLabelColor = scheme.onPrimary
                            ),
                            modifier = Modifier.testTag("game_spec_${game.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val check = state.inputByteCheck
                val byteRatio = (check.utf8Bytes.toFloat() / state.selectedGame.maxUtf8Bytes.toFloat()).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surfaceVariant,
                    border = BorderStroke(1.dp, scheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${state.selectedGame.name} Byte Checker",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.secondary
                            )
                            CompactMetricChip(
                                label = "${check.charCount}/${state.selectedGame.maxChars} ch • ${check.utf8Bytes}/${state.selectedGame.maxUtf8Bytes} B",
                                isPositive = check.isValid
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { byteRatio },
                            color = if (check.isValid) successColor else scheme.error,
                            trackColor = scheme.outline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.selectedGame.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "V-Badge Creator",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary
                    )
                    Switch(
                        checked = state.includeVBadge,
                        onCheckedChange = viewModel::toggleVBadge,
                        modifier = Modifier.testTag("gamer_vbadge_switch")
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GamerDiscordEngine.vBadges) { badge ->
                        val selected = state.selectedVBadge == badge && state.includeVBadge
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) scheme.primaryContainer else scheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (selected) scheme.secondary else scheme.outline),
                            modifier = Modifier
                                .clickable { viewModel.selectVBadgeSymbol(badge) }
                                .testTag("vbadge_$badge")
                        ) {
                            Text(
                                text = badge,
                                fontSize = 18.sp,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = viewModel::generateAiAliases,
                    enabled = state.aiAliasState !is AiAliasState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("gamer_ai_alias_btn")
                ) {
                    if (state.aiAliasState is AiAliasState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = scheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating AI Aliases…")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate AI Pro Aliases for ${state.selectedGame.name}")
                    }
                }
            }
        }

        // Custom Manual Mix & Match Builder
        item {
            val mixTag = state.customMixTag
            val mixCheck = state.customMixByteCheck
            val isMixSaved = savedSet.contains(mixTag)

            StudioCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = scheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mix & Match Builder",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.primary
                        )
                    }
                    CompactMetricChip(
                        label = "${mixCheck.charCount}/${state.selectedGame.maxChars}ch · ${mixCheck.utf8Bytes}/${state.selectedGame.maxUtf8Bytes}B",
                        isPositive = mixCheck.isValid
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (mixCheck.isValid) scheme.secondary.copy(alpha = 0.5f) else scheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopy(mixTag, "Custom Mix Tag") }
                        .testTag("custom_mix_preview")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = mixTag,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StudioActionIconRow(
                            isSaved = isMixSaved,
                            onCopy = { onCopy(mixTag, "Custom Mix Tag") },
                            onShare = { onShare(mixTag) },
                            onToggleSave = {
                                viewModel.saveGamerFavorite("Custom Mix Tag", mixTag)
                                onShowMessage(if (!isMixSaved) "Custom tag saved" else "Removed from favorites")
                            },
                            tagPrefix = "custom_mix"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Font Style", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GamerDiscordEngine.customFontPresets, key = { it.id }) { preset ->
                        val selected = state.customFontId == preset.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectCustomFont(preset.id) },
                            label = { Text(preset.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primary,
                                selectedLabelColor = scheme.onPrimary
                            ),
                            modifier = Modifier.testTag("mix_font_${preset.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Left Symbol", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GamerDiscordEngine.leftDecors) { decor ->
                        val selected = state.customLeftDecor == decor
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) scheme.secondaryContainer else scheme.surface,
                            border = BorderStroke(1.dp, if (selected) scheme.secondary else scheme.outline),
                            modifier = Modifier
                                .clickable { viewModel.selectCustomLeftDecor(decor) }
                                .testTag("mix_left_${decor.ifEmpty { "none" }}")
                        ) {
                            Text(
                                text = decor.ifEmpty { "None" },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Right Suffix", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GamerDiscordEngine.rightSuffixes) { suffix ->
                        val selected = state.customRightSuffix == suffix
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) scheme.primaryContainer else scheme.surface,
                            border = BorderStroke(1.dp, if (selected) scheme.primary else scheme.outline),
                            modifier = Modifier
                                .clickable { viewModel.selectCustomRightSuffix(suffix) }
                                .testTag("mix_right_${suffix.ifEmpty { "none" }}")
                        ) {
                            Text(
                                text = suffix.ifEmpty { "None" },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Duo Matching Names Builder
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Duo Matching Names",
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Synchronized tags for teammates & couples",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = state.showDuoBuilder,
                        onCheckedChange = { viewModel.toggleDuoBuilder() },
                        modifier = Modifier.testTag("gamer_duo_switch")
                    )
                }

                AnimatedVisibility(visible = state.showDuoBuilder) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = state.duoPartnerInput,
                            onValueChange = viewModel::updateDuoPartner,
                            label = { Text("Partner / Teammate Name") },
                            placeholder = { Text("Luna") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = scheme.surfaceVariant,
                                unfocusedContainerColor = scheme.surface,
                                focusedBorderColor = scheme.primary,
                                unfocusedBorderColor = scheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gamer_duo_partner_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        state.duoPairs.forEach { pair ->
                            Text(
                                text = pair.themeName,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = scheme.surfaceVariant,
                                    border = BorderStroke(1.dp, scheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onCopy(pair.playerOneTag, "${pair.themeName} P1") }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = pair.playerOneTag,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy player 1 tag",
                                            tint = scheme.secondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = scheme.surfaceVariant,
                                    border = BorderStroke(1.dp, scheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onCopy(pair.playerTwoTag, "${pair.themeName} P2") }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = pair.playerTwoTag,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy player 2 tag",
                                            tint = scheme.secondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }

        // AI Alias Suggestions Section
        when (val aliasState = state.aiAliasState) {
            is AiAliasState.Error -> {
                item {
                    StudioCard {
                        Text(aliasState.message, style = MaterialTheme.typography.bodySmall, color = scheme.error)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = viewModel::generateAiAliases) { Text("Retry") }
                            OutlinedButton(onClick = viewModel::generateOfflineAliases) { Text("Offline Ideas") }
                        }
                    }
                }
            }
            is AiAliasState.Success -> {
                item {
                    Text(
                        text = if (aliasState.isOffline) "Offline Pro Alias Ideas" else "Gemini AI Pro Aliases",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.secondary
                    )
                }
                items(aliasState.aliases) { alias ->
                    val check = GamerDiscordEngine.checkBytes(alias.name, state.selectedGame)
                    val isSaved = savedSet.contains(alias.name)
                    StudioCard(
                        highlighted = true,
                        onClick = { onCopy(alias.name, "AI Alias") },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(alias.styleHint, style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                                    CompactMetricChip("${check.utf8Bytes}B", check.isValid)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(alias.name, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StudioActionIconRow(
                                isSaved = isSaved,
                                onCopy = { onCopy(alias.name, "AI Alias") },
                                onShare = { onShare(alias.name) },
                                onToggleSave = {
                                    viewModel.saveGamerFavorite(alias.styleHint, alias.name)
                                    onShowMessage(if (!isSaved) "Tag saved" else "Removed")
                                },
                                tagPrefix = "ai_alias_${alias.styleHint}"
                            )
                        }
                    }
                }
            }
            else -> Unit
        }

        // Instant Stylized Gamer Tags Header + Fits Game Limit Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Instant Gamer Tags",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilterChip(
                    selected = state.onlyFitsGameLimit,
                    onClick = viewModel::toggleOnlyFitsGameLimit,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Fits ${state.selectedGame.name}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.secondaryContainer,
                        selectedLabelColor = scheme.onSecondaryContainer,
                        selectedLeadingIconColor = scheme.onSecondaryContainer
                    ),
                    modifier = Modifier.testTag("gamer_fits_limit_chip")
                )
            }
        }

        if (state.filteredTags.isEmpty()) {
            item {
                StudioCard {
                    Text(
                        text = "All generated presets exceed ${state.selectedGame.name}'s ${state.selectedGame.maxChars} char / ${state.selectedGame.maxUtf8Bytes} byte cap.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Try shortening your nickname, turning off V-Badge, or using the Mix & Match Builder above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = viewModel::toggleOnlyFitsGameLimit,
                        modifier = Modifier.testTag("gamer_show_all_tags_btn")
                    ) {
                        Text("Show All Presets")
                    }
                }
            }
        } else {
            items(state.filteredTags, key = { it.styleName }) { item ->
                val check = GamerDiscordEngine.checkBytes(item.tag, state.selectedGame)
                val isSaved = savedSet.contains(item.tag)
                StudioCard(
                    onClick = { onCopy(item.tag, item.styleName) },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("gamer_tag_${item.styleName.lowercase().replace(" ", "_")}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(item.styleName, style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                                CompactMetricChip("${check.charCount}ch · ${check.utf8Bytes}B", check.isValid)
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = item.tag,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StudioActionIconRow(
                            isSaved = isSaved,
                            onCopy = { onCopy(item.tag, item.styleName) },
                            onShare = { onShare(item.tag) },
                            onToggleSave = {
                                viewModel.saveGamerFavorite(item.styleName, item.tag)
                                onShowMessage(if (!isSaved) "Gamer tag saved" else "Removed from favorites")
                            },
                            tagPrefix = "tag_${item.styleName}"
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DiscordStylerWorkspace(
    state: GamerDiscordUiState,
    savedSet: Set<String>,
    viewModel: GamerDiscordViewModel,
    onCopy: (String, String) -> Unit,
    onShare: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val channelEmojis = listOf("📢", "💬", "🎮", "🎵", "💎", "📌", "🔥", "⚡", "👑", "🛡️")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DiscordStyleMode.entries) { mode ->
                    val label = when (mode) {
                        DiscordStyleMode.CHANNELS -> "Channel Names"
                        DiscordStyleMode.ROLES -> "Role Tags"
                        DiscordStyleMode.MESSAGES -> "Markdown Composer"
                    }
                    FilterChip(
                        selected = state.discordStyleMode == mode,
                        onClick = { viewModel.selectDiscordStyleMode(mode) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DiscordBlurple,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("discord_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        if (state.discordStyleMode == DiscordStyleMode.MESSAGES) {
            item {
                StudioCard(highlighted = true) {
                    Text("Discord Message Composer", style = MaterialTheme.typography.titleMedium, color = scheme.secondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val markdownTokens = listOf(
                            "Bold" to ("**" to "**"),
                            "Italic" to ("*" to "*"),
                            "Underline" to ("__" to "__"),
                            "Code" to ("`" to "`"),
                            "Spoiler" to ("||" to "||"),
                            "H1" to ("# " to ""),
                            "Quote" to ("> " to "")
                        )
                        items(markdownTokens) { (label, pair) ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.wrapDiscordMarkdown(pair.first, pair.second) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.discordMessageDraft,
                        onValueChange = viewModel::updateDiscordMessageDraft,
                        placeholder = { Text(stringResource(R.string.discord_msg_placeholder)) },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discord_message_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    // Authentic Discord Dark Bubble Preview with high-contrast text in both app themes
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DiscordDarkBg,
                        border = BorderStroke(1.dp, DiscordBlurple.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(DiscordBlurple),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("StudioMod", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Today at 12:00 PM", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(state.discordMessageDraft, style = MaterialTheme.typography.bodyMedium, color = ChalkText)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onCopy(state.discordMessageDraft, "Discord Message") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DiscordBlurple,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("discord_msg_copy_btn")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Message")
                        }
                        val isSaved = savedSet.contains(state.discordMessageDraft)
                        StudioActionIconRow(
                            isSaved = isSaved,
                            onCopy = { onCopy(state.discordMessageDraft, "Discord Message") },
                            onShare = { onShare(state.discordMessageDraft) },
                            onToggleSave = {
                                viewModel.saveDiscordFavorite("Discord Message", state.discordMessageDraft)
                                onShowMessage(if (!isSaved) "Saved to favorites" else "Removed")
                            },
                            tagPrefix = "discord_msg"
                        )
                    }
                }
            }
        } else {
            item {
                StudioCard {
                    OutlinedTextField(
                        value = state.discordNameInput,
                        onValueChange = viewModel::updateDiscordName,
                        label = { Text(if (state.discordStyleMode == DiscordStyleMode.CHANNELS) "Channel Name" else "Role Name") },
                        placeholder = { Text(stringResource(R.string.discord_channel_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discord_name_input")
                    )
                    if (state.discordStyleMode == DiscordStyleMode.CHANNELS) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(channelEmojis) { emoji ->
                                val selected = state.discordChannelEmoji == emoji
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) DiscordBlurple.copy(alpha = 0.25f) else scheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (selected) DiscordBlurple else scheme.outline),
                                    modifier = Modifier.clickable { viewModel.selectDiscordEmoji(emoji) }
                                ) {
                                    Text(emoji, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                }
            }

            val itemsList = if (state.discordStyleMode == DiscordStyleMode.CHANNELS) {
                state.styledChannels
            } else {
                state.styledRoles
            }

            items(itemsList, key = { it.label }) { item ->
                val isSaved = savedSet.contains(item.formatted)
                StudioCard(
                    onClick = { onCopy(item.formatted, item.label) },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(item.formatted, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        StudioActionIconRow(
                            isSaved = isSaved,
                            onCopy = { onCopy(item.formatted, item.label) },
                            onShare = { onShare(item.formatted) },
                            onToggleSave = {
                                viewModel.saveDiscordFavorite(item.label, item.formatted)
                                onShowMessage(if (!isSaved) "Saved" else "Removed")
                            },
                            tagPrefix = "discord_${item.label}"
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DiscordTimestampWorkspace(
    state: GamerDiscordUiState,
    viewModel: GamerDiscordViewModel,
    onCopy: (String, String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val quickOffsets = listOf(
        "Now" to 0L,
        "+15m" to 900L,
        "+1h" to 3600L,
        "+3h" to 10800L,
        "Tomorrow" to 86400L,
        "+7 Days" to 604800L
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = scheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Discord Dynamic Timestamps", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "UNIX ${state.targetEpochSeconds}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickOffsets) { (label, offset) ->
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.applyTimestampOffsetSeconds(offset) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("ts_offset_${label.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.adjustTimestampBySeconds(-3600L) },
                        modifier = Modifier.weight(1f)
                    ) { Text("-1h") }
                    OutlinedButton(
                        onClick = { viewModel.adjustTimestampBySeconds(-900L) },
                        modifier = Modifier.weight(1f)
                    ) { Text("-15m") }
                    OutlinedButton(
                        onClick = { viewModel.adjustTimestampBySeconds(900L) },
                        modifier = Modifier.weight(1f)
                    ) { Text("+15m") }
                    OutlinedButton(
                        onClick = { viewModel.adjustTimestampBySeconds(3600L) },
                        modifier = Modifier.weight(1f)
                    ) { Text("+1h") }
                }
            }
        }

        items(state.timestampItems, key = { it.flag }) { item ->
            StudioCard(
                onClick = { onCopy(item.code, "Discord Timestamp (${item.label})") },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.testTag("ts_card_${item.flag}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.label, style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(item.preview, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.code,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = scheme.secondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy timestamp ${item.code}",
                        tint = scheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
