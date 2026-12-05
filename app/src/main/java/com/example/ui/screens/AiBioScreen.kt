package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ai.AiContentRepository
import com.example.domain.CaptionSpacerEngine
import com.example.domain.UnicodeFontEngine
import com.example.ui.components.CompactMetricChip
import com.example.ui.components.OnlineOfflineIndicator
import com.example.ui.components.StudioActionIconRow
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareFancyText
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LightEmeraldSuccess
import com.example.viewmodel.AiBioGenerationState
import com.example.viewmodel.AiBioUiState
import com.example.viewmodel.AiBioViewModel
import com.example.viewmodel.BioStudioMode

@Composable
fun AiBioScreen(
    viewModel: AiBioViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedSet by viewModel.savedContents.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val shareTitle = stringResource(R.string.share_chooser_title)
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f

    LaunchedEffect(Unit) {
        viewModel.refreshConnectivity()
    }

    fun copyBio(bioText: String) {
        copyTextToClipboard(context, "AI Bio", bioText)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.recordCopy(bioText)
        onShowMessage("Bio copied for ${state.selectedPlatform.name}")
    }

    fun copyFormattedCaption() {
        val formatted = state.formattedCaptionForClipboard
        if (formatted.isBlank()) return
        copyTextToClipboard(context, "Formatted Caption", formatted)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.recordCopy(formatted, "Formatted Caption")
        onShowMessage("Copied caption with clean line breaks")
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudioHeader(
            title = stringResource(R.string.ai_bio_title),
            subtitle = stringResource(R.string.ai_bio_subtitle),
            badge = { OnlineOfflineIndicator(isOnline = state.isOnline) }
        )

        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            StudioSegmentedBar(
                items = listOf(
                    BioStudioMode.AI_BIO to stringResource(R.string.mode_ai_bio),
                    BioStudioMode.CAPTION_SPACER to stringResource(R.string.mode_caption_spacer)
                ),
                selected = state.studioMode,
                onSelect = viewModel::selectStudioMode,
                testTagPrefix = "bio_studio_mode"
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (state.studioMode == BioStudioMode.CAPTION_SPACER) {
            CaptionSpacerWorkspace(
                state = state,
                savedSet = savedSet,
                viewModel = viewModel,
                onCopyFormatted = ::copyFormattedCaption,
                onShare = { text -> shareFancyText(context, text, shareTitle) },
                onShowMessage = onShowMessage
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Platform & Vibe Controls
            item {
                StudioCard {
                    Text(
                        text = "Target Platform",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AiContentRepository.socialPlatforms, key = { it.id }) { platform ->
                            val selected = state.selectedPlatform.id == platform.id
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectPlatform(platform) },
                                label = { Text("${platform.name} (${platform.charLimit})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = scheme.primary,
                                    selectedLabelColor = scheme.onPrimary
                                ),
                                modifier = Modifier.testTag("bio_platform_${platform.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Niche & Vibe",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AiContentRepository.bioVibes) { vibe ->
                            val selected = state.selectedVibe == vibe
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectVibe(vibe) },
                                label = { Text(vibe) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = scheme.secondaryContainer,
                                    selectedLabelColor = scheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("bio_vibe_${vibe.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = state.keywords,
                        onValueChange = viewModel::updateKeywords,
                        label = { Text("Keywords or Interests") },
                        placeholder = { Text(stringResource(R.string.ai_bio_keywords_placeholder)) },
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
                            .testTag("bio_keywords_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.ai_bio_emojis_toggle),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = state.includeEmojis,
                                onCheckedChange = viewModel::toggleEmojis,
                                modifier = Modifier.testTag("bio_emojis_switch")
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.ai_bio_fancy_toggle),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = state.useFancyFont,
                                onCheckedChange = viewModel::toggleFancyFont,
                                modifier = Modifier.testTag("bio_fancy_switch")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = viewModel::generateWithAi,
                            enabled = state.generationState !is AiBioGenerationState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("bio_generate_ai_btn")
                        ) {
                            if (state.generationState is AiBioGenerationState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = scheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Crafting…")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (state.isOnline) stringResource(R.string.ai_bio_generate_btn)
                                    else "Generate Offline"
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = viewModel::generateOfflineTemplates,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, scheme.outline),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("bio_offline_templates_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflineBolt,
                                contentDescription = "Instant Offline Templates",
                                tint = scheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Live Mobile Profile Preview Card
            item {
                val limit = state.selectedPlatform.charLimit
                val currentLen = UnicodeFontEngine.codePointLength(state.editablePreviewBio)
                val isOverLimit = currentLen > limit
                val progress = (currentLen.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
                val successColor = if (isDark) EmeraldSuccess else LightEmeraldSuccess

                StudioCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.selectedPlatform.name} • ${stringResource(R.string.ai_bio_preview_header)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.secondary
                        )
                        CompactMetricChip(
                            label = "$currentLen / $limit chars",
                            isPositive = !isOverLimit
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(scheme.primary, scheme.tertiary, scheme.secondary)
                                    )
                                )
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(scheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.selectedPlatform.handlePrefix}${state.profileHandle}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "12.4K Followers • 148 Posts",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = state.editablePreviewBio,
                        onValueChange = viewModel::updateEditablePreview,
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = scheme.surface,
                            unfocusedContainerColor = scheme.surface,
                            focusedBorderColor = if (isOverLimit) scheme.error else scheme.secondary,
                            unfocusedBorderColor = scheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bio_live_preview_editor")
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (isOverLimit) scheme.error else successColor,
                        trackColor = scheme.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { copyBio(state.editablePreviewBio) },
                            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
                            modifier = Modifier.testTag("bio_copy_preview_btn")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Bio")
                        }

                        val isSaved = savedSet.contains(state.editablePreviewBio)
                        StudioActionIconRow(
                            isSaved = isSaved,
                            onCopy = { copyBio(state.editablePreviewBio) },
                            onShare = { shareFancyText(context, state.editablePreviewBio, shareTitle) },
                            onToggleSave = {
                                viewModel.toggleFavorite(
                                    content = state.editablePreviewBio,
                                    title = "${state.selectedPlatform.name} Bio"
                                )
                                onShowMessage(if (!isSaved) "Bio saved to favorites" else "Removed from favorites")
                            },
                            tagPrefix = "bio_preview"
                        )
                    }
                }
            }

            // AI / Offline Results or Error State
            when (val genState = state.generationState) {
                is AiBioGenerationState.Idle -> Unit
                is AiBioGenerationState.Loading -> {
                    item {
                        StudioCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = scheme.secondary,
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = "Generating tailored ${state.selectedPlatform.name} bios with Gemini AI…",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                is AiBioGenerationState.Error -> {
                    item {
                        StudioCard {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = scheme.error
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AI Generation Issue",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.error
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = genState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = viewModel::generateWithAi,
                                    colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
                                    modifier = Modifier.testTag("bio_error_retry_btn")
                                ) {
                                    Text(stringResource(R.string.action_retry))
                                }
                                OutlinedButton(
                                    onClick = viewModel::generateOfflineTemplates,
                                    modifier = Modifier.testTag("bio_error_offline_btn")
                                ) {
                                    Text(stringResource(R.string.ai_bio_offline_btn))
                                }
                            }
                        }
                    }
                }
                is AiBioGenerationState.Success -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Generated Variations",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (genState.isOfflineTemplate) "Offline Templates" else "Gemini AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (genState.isOfflineTemplate) scheme.primary else scheme.secondary
                            )
                        }
                    }

                    itemsIndexed(genState.bios) { idx, bio ->
                        val isSelected = idx == state.selectedBioIndex
                        val isSaved = savedSet.contains(bio.bioText)
                        StudioCard(
                            highlighted = isSelected,
                            onClick = { viewModel.selectGeneratedBio(idx, bio) },
                            modifier = Modifier.testTag("bio_result_card_$idx")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${bio.title} • ${bio.vibeLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.primary
                                )
                                StudioActionIconRow(
                                    isSaved = isSaved,
                                    onCopy = { copyBio(bio.bioText) },
                                    onShare = { shareFancyText(context, bio.bioText, shareTitle) },
                                    onToggleSave = {
                                        viewModel.toggleFavorite(bio.bioText, bio.title)
                                        onShowMessage(if (!isSaved) "Bio saved" else "Removed from favorites")
                                    },
                                    tagPrefix = "bio_card_$idx"
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = bio.bioText,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CaptionSpacerWorkspace(
    state: AiBioUiState,
    savedSet: Set<String>,
    viewModel: AiBioViewModel,
    onCopyFormatted: () -> Unit,
    onShare: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val analysis = state.captionAnalysis
    val formattedCaption = state.formattedCaptionForClipboard
    val isSaved = formattedCaption.isNotEmpty() && savedSet.contains(formattedCaption)

    val hookActions = listOf(
        "Bold Hook" to "bold",
        "Italic Hook" to "italic",
        "Small Caps" to "small_caps",
        "Script Hook" to "script"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editor + 1-Tap Opening Hook Styler
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.FormatLineSpacing,
                            contentDescription = null,
                            tint = scheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Clean Line-Break Spacer",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.primary
                        )
                    }
                    if (state.captionDraft.isNotEmpty()) {
                        IconButton(
                            onClick = viewModel::clearCaptionDraft,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("caption_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Strips trailing spaces and preserves blank paragraphs on Instagram, TikTok, and Threads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = state.captionDraft,
                    onValueChange = viewModel::updateCaptionDraft,
                    placeholder = { Text(stringResource(R.string.caption_input_placeholder)) },
                    minLines = 5,
                    maxLines = 9,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceVariant,
                        unfocusedContainerColor = scheme.surface,
                        focusedBorderColor = if (analysis.exceedsInstagramLimit) scheme.error else scheme.primary,
                        unfocusedBorderColor = scheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("caption_draft_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Live Metrics Row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        CompactMetricChip(
                            label = "${analysis.charCount}/${CaptionSpacerEngine.INSTAGRAM_CAPTION_LIMIT} ch",
                            isPositive = !analysis.exceedsInstagramLimit
                        )
                    }
                    item {
                        CompactMetricChip(
                            label = "${analysis.hashtagCount}/${CaptionSpacerEngine.INSTAGRAM_HASHTAG_LIMIT} tags",
                            isPositive = !analysis.exceedsHashtagLimit
                        )
                    }
                    item {
                        CompactMetricChip(
                            label = "${analysis.emptyLineCount} clean breaks",
                            isPositive = analysis.emptyLineCount > 0
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Style Opening Hook (keeps body readable & searchable)",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(hookActions) { (label, styleId) ->
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.styleCaptionHook(styleId) },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = scheme.surfaceVariant,
                                labelColor = scheme.onSurface
                            ),
                            modifier = Modifier.testTag("caption_hook_$styleId")
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.appendCaptionDivider("────── ⋆⋅☆⋅⋆ ──────") },
                            label = { Text("+ Divider", style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = scheme.secondaryContainer,
                                labelColor = scheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("caption_add_divider_btn")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onCopyFormatted,
                    enabled = state.captionDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("caption_copy_formatted_btn")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.caption_copy_btn))
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioActionIconRow(
                        isSaved = isSaved,
                        onCopy = onCopyFormatted,
                        onShare = { if (formattedCaption.isNotBlank()) onShare(formattedCaption) },
                        onToggleSave = {
                            if (formattedCaption.isNotBlank()) {
                                viewModel.toggleFavorite(
                                    content = formattedCaption,
                                    title = "Formatted Caption",
                                    subtitle = "Caption Spacer"
                                )
                                onShowMessage(if (!isSaved) "Caption saved to favorites" else "Removed from favorites")
                            }
                        },
                        tagPrefix = "caption_spacer"
                    )
                }
            }
        }

        // Live Instagram 125-Char Fold Preview Card
        item {
            StudioCard(
                highlighted = true,
                onClick = { if (analysis.isFolded) viewModel.toggleCaptionPreviewExpanded() },
                modifier = Modifier.testTag("caption_fold_preview_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Instagram Feed Fold Preview",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.secondary
                    )
                    CompactMetricChip(
                        label = if (analysis.isFolded) "Folds at 125 ch" else "Fits above fold",
                        isPositive = true
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surface,
                    border = BorderStroke(1.dp, scheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(scheme.primary, scheme.tertiary, scheme.secondary)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.profileHandle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val previewText = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = scheme.onSurface)) {
                                append("${state.profileHandle} ")
                            }
                            if (state.captionDraft.isBlank()) {
                                withStyle(SpanStyle(color = scheme.onSurfaceVariant)) {
                                    append("Start typing above to preview where Instagram cuts off your opening hook.")
                                }
                            } else if (analysis.isFolded && !state.captionPreviewExpanded) {
                                withStyle(SpanStyle(color = scheme.onSurface)) {
                                    append(analysis.beforeFoldPreview)
                                }
                                withStyle(SpanStyle(color = scheme.onSurfaceVariant, fontWeight = FontWeight.Medium)) {
                                    append("… more")
                                }
                            } else {
                                withStyle(SpanStyle(color = scheme.onSurface)) {
                                    append(state.captionDraft)
                                }
                            }
                        }

                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        if (analysis.isFolded) {
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(
                                onClick = viewModel::toggleCaptionPreviewExpanded,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("caption_fold_toggle_btn")
                            ) {
                                Text(
                                    text = if (state.captionPreviewExpanded) "Collapse to 125-char fold" else "Tap to expand full caption",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
