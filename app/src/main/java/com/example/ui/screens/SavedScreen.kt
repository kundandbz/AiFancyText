package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.SavedItemType
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.StudioHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.WebsiteLinkCard
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.openWebsiteUrl
import com.example.ui.components.shareFancyText
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.SavedSubTab
import com.example.viewmodel.SavedViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedScreen(
    viewModel: SavedViewModel,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOpenPhraseInFonts: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filterState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedItems by viewModel.savedItems.collectAsStateWithLifecycle()
    val cachedPhrases by viewModel.cachedPhrases.collectAsStateWithLifecycle()
    val totalCachedCount by viewModel.totalCachedCount.collectAsStateWithLifecycle()
    val copyHistory by viewModel.copyHistory.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val shareTitle = stringResource(R.string.share_chooser_title)
    val websiteUrl = stringResource(R.string.website_url)
    val scheme = MaterialTheme.colorScheme

    fun copyNow(content: String, label: String) {
        copyTextToClipboard(context, label, content)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.recordCopy(content, label)
        onShowMessage("Copied to clipboard")
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudioHeader(
            title = stringResource(R.string.saved_title),
            subtitle = stringResource(R.string.saved_subtitle),
            badge = {
                StatusPillBadge(
                    label = "$totalCachedCount cached",
                    isAccentCyan = true,
                    icon = Icons.Rounded.OfflinePin
                )
            }
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Appearance Switcher (Dark / Light / System)
            StudioCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contrast,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.theme_appearance_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                StudioSegmentedBar(
                    items = listOf(
                        ThemeMode.DARK to stringResource(R.string.theme_mode_dark),
                        ThemeMode.LIGHT to stringResource(R.string.theme_mode_light),
                        ThemeMode.SYSTEM to stringResource(R.string.theme_mode_system)
                    ),
                    selected = themeMode,
                    onSelect = onThemeModeChange,
                    testTagPrefix = "appearance_mode"
                )
            }

            WebsiteLinkCard(
                url = websiteUrl,
                onOpen = {
                    if (!openWebsiteUrl(context, websiteUrl)) {
                        copyNow(websiteUrl, "Website URL")
                    }
                },
                onCopyUrl = {
                    copyTextToClipboard(context, "Website URL", websiteUrl)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onShowMessage("Copied $websiteUrl")
                }
            )

            StudioSegmentedBar(
                items = listOf(
                    SavedSubTab.FAVORITES to stringResource(R.string.tab_favorites),
                    SavedSubTab.OFFLINE_CACHE to stringResource(R.string.tab_offline_cache),
                    SavedSubTab.HISTORY to stringResource(R.string.tab_history)
                ),
                selected = filterState.activeSubTab,
                onSelect = viewModel::selectSubTab,
                testTagPrefix = "saved_tab"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (filterState.activeSubTab) {
            SavedSubTab.FAVORITES -> {
                val typeFilters = listOf(
                    "ALL" to "All",
                    SavedItemType.FONT to "Fonts",
                    SavedItemType.BIO to "Bios & Captions",
                    SavedItemType.GAMER_TAG to "Gamer",
                    SavedItemType.DISCORD to "Discord",
                    SavedItemType.SYMBOL_COMBO to "Combos"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(typeFilters) { (key, label) ->
                        FilterChip(
                            selected = filterState.selectedTypeFilter == key,
                            onClick = { viewModel.selectTypeFilter(key) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primary,
                                selectedLabelColor = scheme.onPrimary
                            )
                        )
                    }
                }

                val filtered = if (filterState.selectedTypeFilter == "ALL") {
                    savedItems
                } else {
                    savedItems.filter { it.itemType == filterState.selectedTypeFilter }
                }

                if (filtered.isEmpty()) {
                    StudioEmptyState(
                        icon = Icons.Rounded.StarOutline,
                        title = stringResource(R.string.empty_favorites_title),
                        body = stringResource(R.string.empty_favorites_body)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            StudioCard(
                                onClick = { copyNow(item.content, item.title) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.title} • ${item.subtitle}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.primary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row {
                                        IconButton(
                                            onClick = { copyNow(item.content, item.title) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", tint = scheme.secondary)
                                        }
                                        IconButton(
                                            onClick = { shareFancyText(context, item.content, shareTitle) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share")
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.deleteSavedItem(item.id)
                                                onShowMessage("Deleted favorite")
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = scheme.error)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.content, fontSize = 18.sp)
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }

            SavedSubTab.OFFLINE_CACHE -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        StudioCard(highlighted = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Offline Font Preview Cache",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scheme.secondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${cachedPhrases.size} phrases • $totalCachedCount pre-rendered font previews stored locally in Room SQLite.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.reseedDefaultCache()
                                        onShowMessage("Default offline showcase phrases restored")
                                    },
                                    modifier = Modifier.testTag("cache_reseed_btn")
                                ) {
                                    Text("Restore Showcase")
                                }
                                if (cachedPhrases.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            viewModel.clearAllCache()
                                            onShowMessage("Offline cache cleared")
                                        },
                                        modifier = Modifier.testTag("cache_clear_all_btn")
                                    ) {
                                        Text("Clear Cache", color = scheme.error)
                                    }
                                }
                            }
                        }
                    }

                    if (cachedPhrases.isEmpty()) {
                        item {
                            StudioEmptyState(
                                icon = Icons.Rounded.OfflinePin,
                                title = stringResource(R.string.empty_cache_title),
                                body = stringResource(R.string.empty_cache_body)
                            )
                        }
                    } else {
                        items(cachedPhrases, key = { it.sourceText }) { phrase ->
                            StudioCard(
                                onClick = { onOpenPhraseInFonts(phrase.sourceText) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("cached_phrase_${phrase.sourceText}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "\"${phrase.sourceText}\"",
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${phrase.previewCount} styles • Cached ${formatShortTime(phrase.lastUpdated)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.secondary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = phrase.sampleRendered,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Button(
                                            onClick = { onOpenPhraseInFonts(phrase.sourceText) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = scheme.primaryContainer,
                                                contentColor = scheme.onPrimaryContainer
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Open", style = MaterialTheme.typography.labelMedium)
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteCachedPhrase(phrase.sourceText) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete cached phrase", tint = scheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            SavedSubTab.HISTORY -> {
                if (copyHistory.isEmpty()) {
                    StudioEmptyState(
                        icon = Icons.Outlined.History,
                        title = stringResource(R.string.empty_history_title),
                        body = stringResource(R.string.empty_history_body)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recent Copies (${copyHistory.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.primary
                                )
                                TextButton(
                                    onClick = {
                                        viewModel.clearHistory()
                                        onShowMessage("Copy history cleared")
                                    },
                                    modifier = Modifier.testTag("history_clear_btn")
                                ) {
                                    Text("Clear All", color = scheme.error)
                                }
                            }
                        }
                        items(copyHistory, key = { it.id }) { entry ->
                            StudioCard(
                                onClick = { copyNow(entry.content, entry.sourceLabel) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.sourceLabel} • ${formatShortTime(entry.copiedAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.secondary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val isInvisibleOnly = entry.content.all {
                                            it.isWhitespace() || it == '\u3164' || it == '\u2800' || it == '\u200B' || it == '\u2063'
                                        }
                                        Text(
                                            text = if (isInvisibleOnly) {
                                                "[Invisible space • ${entry.content.codePointCount(0, entry.content.length)} chars — tap to copy]"
                                            } else {
                                                entry.content
                                            },
                                            fontSize = if (isInvisibleOnly) 14.sp else 17.sp,
                                            color = if (isInvisibleOnly) scheme.onSurfaceVariant else scheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { copyNow(entry.content, entry.sourceLabel) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Re-copy", tint = scheme.secondary)
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteHistoryItem(entry.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = scheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

private fun formatShortTime(epochMillis: Long): String {
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(epochMillis))
}
