package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.GlitchAndTextTools
import com.example.domain.SymbolCatalog
import com.example.domain.UnicodeFontEngine
import com.example.ui.components.StudioActionIconRow
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.StudioHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareFancyText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.SymbolsSubTab
import com.example.viewmodel.SymbolsViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymbolsScreen(
    viewModel: SymbolsViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedSet by viewModel.savedContents.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val shareTitle = stringResource(R.string.share_chooser_title)
    val scheme = MaterialTheme.colorScheme

    fun handleTapItem(text: String, label: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (state.comboModeEnabled) {
            viewModel.appendToCombo(text)
        } else {
            copyTextToClipboard(context, label, text)
            viewModel.recordCopy(text, label)
            onShowMessage("Copied $text")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudioHeader(
            title = stringResource(R.string.symbols_title),
            subtitle = stringResource(R.string.symbols_subtitle),
            badge = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.combo_mode_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.comboModeEnabled) scheme.secondary else scheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = state.comboModeEnabled,
                        onCheckedChange = viewModel::toggleComboMode,
                        modifier = Modifier.testTag("symbols_combo_switch")
                    )
                }
            }
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            StudioSegmentedBar(
                items = listOf(
                    SymbolsSubTab.SYMBOLS to stringResource(R.string.tab_symbols_list),
                    SymbolsSubTab.DIVIDERS to stringResource(R.string.tab_dividers_list),
                    SymbolsSubTab.KAOMOJIS to stringResource(R.string.tab_kaomojis_list),
                    SymbolsSubTab.INVISIBLE to stringResource(R.string.tab_invisible_text)
                ),
                selected = state.activeSubTab,
                onSelect = viewModel::selectSubTab,
                testTagPrefix = "symbols_tab"
            )

            // Persistent Combo Builder Tray when active
            AnimatedVisibility(visible = state.comboModeEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.primaryContainer,
                    border = BorderStroke(1.dp, scheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        OutlinedTextField(
                            value = state.comboDraft,
                            onValueChange = viewModel::updateComboDraft,
                            placeholder = { Text(stringResource(R.string.combo_placeholder)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = scheme.surface,
                                unfocusedContainerColor = scheme.surface,
                                focusedBorderColor = scheme.secondary,
                                unfocusedBorderColor = scheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("symbols_combo_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = viewModel::backspaceCombo,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.Backspace,
                                        contentDescription = "Backspace",
                                        tint = scheme.onPrimaryContainer
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::clearCombo,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Outlined.Clear,
                                        contentDescription = "Clear combo",
                                        tint = scheme.onPrimaryContainer
                                    )
                                }
                                val isSaved = state.comboDraft.isNotEmpty() && savedSet.contains(state.comboDraft)
                                IconButton(
                                    onClick = {
                                        if (state.comboDraft.isNotBlank()) {
                                            viewModel.toggleFavorite("Custom Combo", state.comboDraft, "Symbol Vault")
                                            onShowMessage(if (!isSaved) "Combo saved" else "Removed")
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "Save combo",
                                        tint = if (isSaved) scheme.tertiary else scheme.onPrimaryContainer
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (state.comboDraft.isNotEmpty()) {
                                        copyTextToClipboard(context, "Symbol Combo", state.comboDraft)
                                        viewModel.recordCopy(state.comboDraft, "Symbol Combo")
                                        onShowMessage("Copied custom combo")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
                                modifier = Modifier.testTag("symbols_combo_copy_btn")
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Combo")
                            }
                        }
                    }
                }
            }

            if (state.activeSubTab != SymbolsSubTab.INVISIBLE) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = { Text(stringResource(R.string.symbols_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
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
                        .testTag("symbols_search_input")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (state.activeSubTab) {
            SymbolsSubTab.SYMBOLS -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedSymbolGroupId == "all",
                            onClick = { viewModel.selectSymbolGroup("all") },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primary,
                                selectedLabelColor = scheme.onPrimary
                            )
                        )
                    }
                    items(SymbolCatalog.symbolGroups, key = { it.id }) { group ->
                        FilterChip(
                            selected = state.selectedSymbolGroupId == group.id,
                            onClick = { viewModel.selectSymbolGroup(group.id) },
                            label = { Text(group.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primary,
                                selectedLabelColor = scheme.onPrimary
                            )
                        )
                    }
                }

                val symbolGroups = state.filteredSymbolGroups
                if (symbolGroups.isEmpty()) {
                    StudioEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "No symbols found",
                        body = "Try another keyword or clear your search filter.",
                        actionLabel = "Clear Search",
                        onAction = { viewModel.updateSearchQuery("") }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(symbolGroups, key = { it.id }) { group ->
                            StudioCard {
                                Text(
                                    text = group.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.primary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    group.items.forEach { sym ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = scheme.surfaceVariant,
                                            border = BorderStroke(1.dp, scheme.outline),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clickable { handleTapItem(sym, group.title) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = sym,
                                                    fontSize = 20.sp,
                                                    textAlign = TextAlign.Center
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
            }

            SymbolsSubTab.DIVIDERS -> {
                val query = state.searchQuery.trim()
                val dividers = SymbolCatalog.dividers.filter {
                    query.isEmpty() || it.label.contains(query, true) || it.category.contains(query, true)
                }
                if (dividers.isEmpty()) {
                    StudioEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "No dividers found",
                        body = "Try another keyword or clear your search filter.",
                        actionLabel = "Clear Search",
                        onAction = { viewModel.updateSearchQuery("") }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(dividers, key = { it.label }) { div ->
                            val isSaved = savedSet.contains(div.text)
                            StudioCard(
                                onClick = { handleTapItem(div.text, div.label) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${div.label} • ${div.category}", style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(div.text, fontSize = 15.sp)
                                    }
                                    StudioActionIconRow(
                                        isSaved = isSaved,
                                        onCopy = {
                                            copyTextToClipboard(context, div.label, div.text)
                                            viewModel.recordCopy(div.text, div.label)
                                            onShowMessage("Copied ${div.label}")
                                        },
                                        onShare = { shareFancyText(context, div.text, shareTitle) },
                                        onToggleSave = {
                                            viewModel.toggleFavorite(div.label, div.text, "Divider")
                                            onShowMessage(if (!isSaved) "Divider saved" else "Removed")
                                        },
                                        tagPrefix = "div_${div.label}"
                                    )
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }

            SymbolsSubTab.KAOMOJIS -> {
                val query = state.searchQuery.trim()
                val kaomojis = SymbolCatalog.kaomojis.filter {
                    query.isEmpty() || it.label.contains(query, true) || it.category.contains(query, true)
                }
                if (kaomojis.isEmpty()) {
                    StudioEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "No kaomojis found",
                        body = "Try another keyword or clear your search filter.",
                        actionLabel = "Clear Search",
                        onAction = { viewModel.updateSearchQuery("") }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(kaomojis, key = { it.label }) { kao ->
                            val isSaved = savedSet.contains(kao.text)
                            StudioCard(
                                onClick = { handleTapItem(kao.text, kao.label) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${kao.label} • ${kao.category}", style = MaterialTheme.typography.labelSmall, color = scheme.secondary)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(kao.text, fontSize = 18.sp)
                                    }
                                    StudioActionIconRow(
                                        isSaved = isSaved,
                                        onCopy = {
                                            copyTextToClipboard(context, kao.label, kao.text)
                                            viewModel.recordCopy(kao.text, kao.label)
                                            onShowMessage("Copied ${kao.text}")
                                        },
                                        onShare = { shareFancyText(context, kao.text, shareTitle) },
                                        onToggleSave = {
                                            viewModel.toggleFavorite(kao.label, kao.text, "Kaomoji")
                                            onShowMessage(if (!isSaved) "Kaomoji saved" else "Removed")
                                        },
                                        tagPrefix = "kao_${kao.label}"
                                    )
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }

            SymbolsSubTab.INVISIBLE -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        StudioCard(highlighted = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SpaceBar, contentDescription = null, tint = scheme.secondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Invisible Blank Space Generator", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Send blank messages or create invisible nicknames in Free Fire, Discord, Instagram, and WhatsApp.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            GlitchAndTextTools.invisibleOptions.forEach { option ->
                                val selected = state.selectedInvisibleOption.id == option.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) scheme.primaryContainer else scheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (selected) scheme.secondary else scheme.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable { viewModel.selectInvisibleOption(option) }
                                        .testTag("invisible_opt_${option.id}")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = option.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface
                                            )
                                            Text(
                                                text = option.codePointLabel,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.sp,
                                                color = scheme.secondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = option.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) scheme.onPrimaryContainer.copy(alpha = 0.85f) else scheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Repeat Length", style = MaterialTheme.typography.labelLarge)
                                Text("${state.invisibleRepeatCount} chars", style = MaterialTheme.typography.labelSmall, color = scheme.secondary)
                            }
                            Slider(
                                value = state.invisibleRepeatCount.toFloat(),
                                onValueChange = { viewModel.updateInvisibleRepeatCount(it.toInt()) },
                                valueRange = 1f..50f,
                                colors = SliderDefaults.colors(thumbColor = scheme.secondary, activeTrackColor = scheme.primary)
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val blank = state.invisibleOutput
                                    copyTextToClipboard(context, "Invisible Text", blank)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.recordCopy(
                                        blank,
                                        "Invisible Space (${state.selectedInvisibleOption.codePointLabel} x${state.invisibleRepeatCount})"
                                    )
                                    onShowMessage("Copied ${state.invisibleRepeatCount} invisible characters (${state.selectedInvisibleOption.codePointLabel})")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = scheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("invisible_copy_btn")
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Copy Invisible Space (${state.invisibleRepeatCount}x)")
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = state.invisibleTestBox,
                                onValueChange = viewModel::updateInvisibleTestBox,
                                label = { Text("Test Paste Box (${UnicodeFontEngine.codePointLength(state.invisibleTestBox)} chars)") },
                                placeholder = { Text("Paste here to verify invisible space…") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invisible_test_box")
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
