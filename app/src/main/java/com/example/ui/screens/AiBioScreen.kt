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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ai.AiContentRepository
import com.example.ui.components.CompactMetricChip
import com.example.ui.components.OnlineOfflineIndicator
import com.example.ui.components.StudioActionIconRow
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioHeader
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareFancyText
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SoftMagenta
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.viewmodel.AiBioGenerationState
import com.example.viewmodel.AiBioViewModel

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

    LaunchedEffect(Unit) {
        viewModel.refreshConnectivity()
    }

    fun copyBio(bioText: String) {
        copyTextToClipboard(context, "AI Bio", bioText)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.recordCopy(bioText)
        onShowMessage("Bio copied for ${state.selectedPlatform.name}")
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudioHeader(
            title = stringResource(R.string.ai_bio_title),
            subtitle = stringResource(R.string.ai_bio_subtitle),
            badge = { OnlineOfflineIndicator(isOnline = state.isOnline) }
        )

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
                        color = ElectricLavender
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
                                    selectedContainerColor = NeonViolet,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("bio_platform_${platform.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Niche & Vibe",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricLavender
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
                                    selectedContainerColor = DeepVioletContainer,
                                    selectedLabelColor = ElectricCyan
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
                            focusedContainerColor = StudioSurfaceElevated,
                            unfocusedContainerColor = StudioSurface,
                            focusedBorderColor = NeonViolet,
                            unfocusedBorderColor = StudioOutline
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
                            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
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
                                    color = MaterialTheme.colorScheme.onPrimary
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
                            border = BorderStroke(1.dp, StudioOutline),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("bio_offline_templates_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflineBolt,
                                contentDescription = "Instant Offline Templates",
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Live Mobile Profile Preview Card
            item {
                val limit = state.selectedPlatform.charLimit
                val currentLen = state.editablePreviewBio.length
                val isOverLimit = currentLen > limit
                val progress = (currentLen.toFloat() / limit.toFloat()).coerceIn(0f, 1f)

                StudioCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.selectedPlatform.name} • ${stringResource(R.string.ai_bio_preview_header)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricCyan
                        )
                        CompactMetricChip(
                            label = "$currentLen / $limit chars",
                            isPositive = !isOverLimit
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    // Mockup Social Header
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(NeonViolet, SoftMagenta, ElectricCyan)
                                    )
                                )
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(StudioSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = ElectricLavender,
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            focusedContainerColor = StudioSurface,
                            unfocusedContainerColor = StudioSurface,
                            focusedBorderColor = if (isOverLimit) CrimsonDanger else ElectricCyan,
                            unfocusedBorderColor = StudioOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bio_live_preview_editor")
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (isOverLimit) CrimsonDanger else EmeraldSuccess,
                        trackColor = StudioOutline,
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
                            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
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
                                    color = ElectricCyan,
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
                                    tint = CrimsonDanger
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AI Generation Issue",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CrimsonDanger
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = genState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = viewModel::generateWithAi,
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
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
                                color = if (genState.isOfflineTemplate) ElectricLavender else ElectricCyan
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
                                    color = ElectricLavender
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
