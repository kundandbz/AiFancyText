package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.CompatibilityTier
import com.example.domain.FontCategory
import com.example.domain.GlitchPreset
import com.example.domain.RenderedFontStyle
import com.example.domain.UnicodeFontEngine
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StudioActionIconRow
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.StudioHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.openWebsiteUrl
import com.example.ui.components.shareFancyText
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LightEmeraldSuccess
import com.example.viewmodel.FontsSubMode
import com.example.viewmodel.FontsUiState
import com.example.viewmodel.FontsViewModel

@Composable
fun FontsScreen(
    viewModel: FontsViewModel,
    isDarkTheme: Boolean,
    onToggleLightDark: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedSet by viewModel.savedContents.collectAsStateWithLifecycle()
    val totalCached by viewModel.totalCachedPreviews.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val shareTitle = stringResource(R.string.share_chooser_title)
    val copiedMsg = stringResource(R.string.copied_snackbar)
    val websiteUrl = stringResource(R.string.website_url)
    val websiteLabel = stringResource(R.string.website_display_label)
    val scheme = MaterialTheme.colorScheme

    fun performCopy(text: String, label: String) {
        copyTextToClipboard(context, label, text)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.recordCopy(text, label)
        onShowMessage("$copiedMsg ($label)")
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudioHeader(
            title = stringResource(R.string.fonts_title),
            subtitle = "${UnicodeFontEngine.allStyles.size} Unicode styles • $totalCached cached offline",
            badge = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPillBadge(
                        label = websiteLabel,
                        isAccentCyan = false,
                        icon = Icons.Rounded.Language,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                if (!openWebsiteUrl(context, websiteUrl)) {
                                    copyTextToClipboard(context, "Website URL", websiteUrl)
                                    onShowMessage("Copied $websiteUrl")
                                }
                            }
                            .testTag("fonts_website_badge")
                    )
                    Surface(
                        shape = CircleShape,
                        color = scheme.surface,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fonts_theme_toggle_btn")
                    ) {
                        IconButton(onClick = onToggleLightDark) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = stringResource(R.string.theme_toggle_cd),
                                tint = scheme.primary
                            )
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            StudioSegmentedBar(
                items = listOf(
                    FontsSubMode.FONTS to stringResource(R.string.mode_fonts),
                    FontsSubMode.GLITCH to stringResource(R.string.mode_glitch)
                ),
                selected = state.subMode,
                onSelect = viewModel::onSubModeChange,
                testTagPrefix = "fonts_mode"
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.inputText,
                onValueChange = viewModel::onInputChange,
                placeholder = { Text(stringResource(R.string.fonts_input_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = scheme.primary
                    )
                },
                trailingIcon = {
                    if (state.inputText.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.onInputChange("") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("fonts_clear_input")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = stringResource(R.string.action_clear)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceVariant,
                    unfocusedContainerColor = scheme.surface,
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fonts_text_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Sample Pills + Offline Cache Pill
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    StatusPillBadge(
                        label = if (state.isCurrentPhraseCached) "Cached Offline" else "Caching…",
                        isAccentCyan = state.isCurrentPhraseCached,
                        icon = Icons.Rounded.OfflinePin
                    )
                }
                items(UnicodeFontEngine.quickSamples) { sample ->
                    val selected = state.inputText == sample
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.onInputChange(sample) },
                        label = { Text(sample, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.primaryContainer,
                            selectedLabelColor = scheme.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = scheme.outline,
                            selectedBorderColor = scheme.primary
                        ),
                        modifier = Modifier.testTag("quick_sample_${sample.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        if (state.subMode == FontsSubMode.FONTS) {
            FontsListSection(
                state = state,
                savedSet = savedSet,
                onCategorySelect = viewModel::onCategorySelect,
                onToggleSafeFontsOnly = viewModel::onToggleSafeFontsOnly,
                onStyleSearchChange = viewModel::onStyleSearchChange,
                onResetFilters = {
                    viewModel.onCategorySelect(FontCategory.ALL)
                    if (state.onlySafeFonts) viewModel.onToggleSafeFontsOnly()
                    viewModel.onStyleSearchChange("")
                },
                onDecoratorSelect = viewModel::onDecoratorSelect,
                onCopy = { style -> performCopy(style.rendered, style.name) },
                onShare = { style -> shareFancyText(context, style.rendered, shareTitle) },
                onToggleSave = { style ->
                    val willSave = !savedSet.contains(style.rendered)
                    viewModel.toggleFavorite(style.name, style.rendered, style.category.label)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShowMessage(if (willSave) "Saved to favorites" else "Removed from favorites")
                }
            )
        } else {
            GlitchAndToolsSection(
                state = state,
                savedSet = savedSet,
                onZalgoAdjust = viewModel::onZalgoAdjust,
                onPreset = viewModel::onZalgoPreset,
                onRandomize = viewModel::randomizeZalgo,
                onRepeatCountChange = viewModel::onRepeatCountChange,
                onRepeatNewLineToggle = viewModel::onRepeatNewLineToggle,
                onCopy = ::performCopy,
                onShare = { text -> shareFancyText(context, text, shareTitle) },
                onToggleSave = { title, content ->
                    val willSave = !savedSet.contains(content)
                    viewModel.toggleFavorite(title, content, "Glitch & Tools")
                    onShowMessage(if (willSave) "Saved to favorites" else "Removed from favorites")
                }
            )
        }
    }
}

@Composable
private fun FontsListSection(
    state: FontsUiState,
    savedSet: Set<String>,
    onCategorySelect: (FontCategory) -> Unit,
    onToggleSafeFontsOnly: () -> Unit,
    onStyleSearchChange: (String) -> Unit,
    onResetFilters: () -> Unit,
    onDecoratorSelect: (com.example.domain.TextDecorator) -> Unit,
    onCopy: (RenderedFontStyle) -> Unit,
    onShare: (RenderedFontStyle) -> Unit,
    onToggleSave: (RenderedFontStyle) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxSize()) {
        // No-Tofu Safe Toggle + Category Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = state.onlySafeFonts,
                    onClick = onToggleSafeFontsOnly,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.fonts_safe_only)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.secondaryContainer,
                        selectedLabelColor = scheme.onSecondaryContainer,
                        selectedLeadingIconColor = scheme.onSecondaryContainer
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = state.onlySafeFonts,
                        borderColor = scheme.secondary.copy(alpha = 0.55f),
                        selectedBorderColor = scheme.secondary
                    ),
                    modifier = Modifier.testTag("fonts_safe_only_chip")
                )
            }
            items(FontCategory.entries) { category ->
                val selected = state.selectedCategory == category
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelect(category) },
                    label = { Text(category.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.primary,
                        selectedLabelColor = scheme.onPrimary
                    ),
                    modifier = Modifier.testTag("font_cat_${category.name.lowercase()}")
                )
            }
        }

        // Compact Style Search Field
        OutlinedTextField(
            value = state.styleSearchQuery,
            onValueChange = onStyleSearchChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.fonts_search_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (state.styleSearchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onStyleSearchChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fonts_style_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = stringResource(R.string.action_clear),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = scheme.surfaceVariant,
                unfocusedContainerColor = scheme.surface,
                focusedBorderColor = scheme.secondary,
                unfocusedBorderColor = scheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .testTag("fonts_style_search_input")
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Decorator Wrapper Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(UnicodeFontEngine.decorators, key = { it.id }) { dec ->
                val selected = state.selectedDecorator.id == dec.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) scheme.secondaryContainer else scheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) scheme.secondary else scheme.outline
                    ),
                    modifier = Modifier
                        .clickable { onDecoratorSelect(dec) }
                        .testTag("decorator_${dec.id}")
                ) {
                    Text(
                        text = if (dec.prefix.isEmpty()) dec.label else "${dec.prefix.trim()} ${dec.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = state.loadedFromOfflineCache) {
            Text(
                text = "Loaded instantaneously from local Room offline preview cache",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.secondary,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )
        }

        if (state.filteredStyles.isEmpty()) {
            StudioEmptyState(
                icon = Icons.Rounded.SearchOff,
                title = "No matching font styles",
                body = "No styles matched your current search or No-Tofu Safe filter.",
                actionLabel = "Reset Filters",
                onAction = onResetFilters,
                modifier = Modifier.testTag("fonts_empty_filter_state")
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.filteredStyles, key = { it.id }) { style ->
                    val isSaved = savedSet.contains(style.rendered)
                    StudioCard(
                        onClick = { onCopy(style) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("font_card_${style.id}")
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
                                    Text(
                                        text = style.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    CompatibilityTierBadge(tier = style.compatibility)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = style.rendered,
                                    fontSize = 20.sp,
                                    lineHeight = 28.sp,
                                    color = scheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            StudioActionIconRow(
                                isSaved = isSaved,
                                onCopy = { onCopy(style) },
                                onShare = { onShare(style) },
                                onToggleSave = { onToggleSave(style) },
                                tagPrefix = "font_${style.id}"
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun CompatibilityTierBadge(tier: CompatibilityTier) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val accent = when (tier) {
        CompatibilityTier.UNIVERSAL -> if (isDark) EmeraldSuccess else LightEmeraldSuccess
        CompatibilityTier.SOCIAL_SAFE -> scheme.secondary
        CompatibilityTier.DECORATIVE -> scheme.onSurfaceVariant
        CompatibilityTier.EXPERIMENTAL -> scheme.error
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = if (isDark) 0.14f else 0.10f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = tier.label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun GlitchAndToolsSection(
    state: FontsUiState,
    savedSet: Set<String>,
    onZalgoAdjust: (Int, Int, Int) -> Unit,
    onPreset: (GlitchPreset) -> Unit,
    onRandomize: () -> Unit,
    onRepeatCountChange: (Int) -> Unit,
    onRepeatNewLineToggle: (Boolean) -> Unit,
    onCopy: (String, String) -> Unit,
    onShare: (String) -> Unit,
    onToggleSave: (String, String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = scheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.glitch_preview_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.primary
                        )
                    }
                    IconButton(
                        onClick = onRandomize,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("glitch_randomize_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Randomize glitch pattern",
                            tint = scheme.secondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.zalgoOutput,
                    fontSize = 22.sp,
                    lineHeight = 36.sp,
                    color = scheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GlitchPreset.entries) { preset ->
                        FilterChip(
                            selected = state.zalgoUp == preset.up && state.zalgoDown == preset.down,
                            onClick = { onPreset(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("glitch_preset_${preset.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                GlitchSliderRow(
                    label = stringResource(R.string.glitch_up_label),
                    value = state.zalgoUp,
                    max = 10,
                    onChange = { onZalgoAdjust(it, state.zalgoMid, state.zalgoDown) }
                )
                GlitchSliderRow(
                    label = stringResource(R.string.glitch_mid_label),
                    value = state.zalgoMid,
                    max = 6,
                    onChange = { onZalgoAdjust(state.zalgoUp, it, state.zalgoDown) }
                )
                GlitchSliderRow(
                    label = stringResource(R.string.glitch_down_label),
                    value = state.zalgoDown,
                    max = 10,
                    onChange = { onZalgoAdjust(state.zalgoUp, state.zalgoMid, it) }
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onCopy(state.zalgoOutput, "Zalgo Glitch") },
                        colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
                        modifier = Modifier.testTag("glitch_copy_primary")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Glitch Text")
                    }
                    StudioActionIconRow(
                        isSaved = savedSet.contains(state.zalgoOutput),
                        onCopy = { onCopy(state.zalgoOutput, "Zalgo Glitch") },
                        onShare = { onShare(state.zalgoOutput) },
                        onToggleSave = { onToggleSave("Zalgo Glitch", state.zalgoOutput) },
                        tagPrefix = "glitch_main"
                    )
                }
            }
        }

        // Quick Flip & Reverse Cards
        item {
            StudioCard {
                Text(
                    text = stringResource(R.string.repeater_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))

                QuickUtilityOutputRow(
                    label = "Upside Down Flip",
                    value = state.flippedPreview,
                    onCopy = { onCopy(state.flippedPreview, "Upside Down") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                QuickUtilityOutputRow(
                    label = "Backwards Reverse",
                    value = state.reversedPreview,
                    onCopy = { onCopy(state.reversedPreview, "Reversed Text") }
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Repeat Count: ${state.repeatCount}x",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("New Line", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = state.repeatNewLine,
                            onCheckedChange = onRepeatNewLineToggle,
                            modifier = Modifier.testTag("repeat_newline_switch")
                        )
                    }
                }
                Slider(
                    value = state.repeatCount.toFloat(),
                    onValueChange = { onRepeatCountChange(it.toInt()) },
                    valueRange = 1f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.secondary,
                        activeTrackColor = scheme.primary
                    )
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surfaceVariant,
                    border = BorderStroke(1.dp, scheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.repeatedPreview,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onCopy(state.repeatedPreview, "Repeated (${state.repeatCount}x)") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("repeat_copy_btn")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Repeated Text (${state.repeatCount}x)")
                }
            }
        }
    }
}

@Composable
private fun GlitchSliderRow(
    label: String,
    value: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            Text("$value / $max", style = MaterialTheme.typography.labelSmall, color = scheme.secondary)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.secondary
            )
        )
    }
}

@Composable
private fun QuickUtilityOutputRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = scheme.surfaceVariant,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(value, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = "Copy $label",
                tint = scheme.secondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
