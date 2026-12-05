package com.example.data.repository

import com.example.data.local.CachedFontPreviewDao
import com.example.data.local.CachedFontPreviewEntity
import com.example.data.local.CachedPhraseSummary
import com.example.data.local.CopyHistoryDao
import com.example.data.local.CopyHistoryEntity
import com.example.data.local.SavedItemDao
import com.example.data.local.SavedItemEntity
import com.example.domain.RenderedFontStyle
import com.example.domain.UnicodeFontEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class StudioRepository(
    private val cacheDao: CachedFontPreviewDao,
    private val savedDao: SavedItemDao,
    private val historyDao: CopyHistoryDao
) {
    val cachedPhraseSummaries: Flow<List<CachedPhraseSummary>> =
        cacheDao.observeCachedPhraseSummaries()

    val totalCachedPreviews: Flow<Int> = cacheDao.observeTotalCachedCount()

    val savedItems: Flow<List<SavedItemEntity>> = savedDao.observeAllSaved()

    val savedContentSet: Flow<Set<String>> = savedDao.observeSavedContents().map { it.toSet() }

    val copyHistory: Flow<List<CopyHistoryEntity>> = historyDao.observeRecentHistory()

    suspend fun ensureDefaultOfflineCacheSeeded() = withContext(Dispatchers.IO) {
        if (cacheDao.getTotalCachedCountOnce() == 0) {
            val now = System.currentTimeMillis()
            UnicodeFontEngine.defaultShowcasePhrases.forEachIndexed { idx, phrase ->
                val rendered = UnicodeFontEngine.renderAll(phrase)
                val entities = rendered.map { style ->
                    CachedFontPreviewEntity(
                        id = "$phrase|${style.id}",
                        sourceText = phrase,
                        styleId = style.id,
                        styleName = style.name,
                        category = style.category.name,
                        renderedText = style.rendered,
                        updatedAt = now - (idx * 1000L)
                    )
                }
                cacheDao.upsertAll(entities)
            }
        }
    }

    suspend fun cacheFontPreviews(
        sourceText: String,
        previews: List<RenderedFontStyle>
    ) = withContext(Dispatchers.IO) {
        val cleanKey = sourceText.trim()
        if (cleanKey.isEmpty() || previews.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        val entities = previews.map { style ->
            CachedFontPreviewEntity(
                id = "$cleanKey|${style.id}",
                sourceText = cleanKey,
                styleId = style.id,
                styleName = style.name,
                category = style.category.name,
                renderedText = style.rendered,
                updatedAt = now
            )
        }
        cacheDao.upsertAll(entities)
    }

    suspend fun getCachedPreviewsForPhrase(sourceText: String): List<CachedFontPreviewEntity> =
        withContext(Dispatchers.IO) {
            cacheDao.getPreviewsForPhraseOnce(sourceText.trim())
        }

    suspend fun deleteCachedPhrase(sourceText: String) = withContext(Dispatchers.IO) {
        cacheDao.deleteByPhrase(sourceText)
    }

    suspend fun clearOfflineCache() = withContext(Dispatchers.IO) {
        cacheDao.clearAll()
    }

    suspend fun toggleFavorite(
        itemType: String,
        title: String,
        content: String,
        subtitle: String,
        currentlySaved: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val existsInDb = savedDao.countByContent(content) > 0
        if (existsInDb) {
            savedDao.deleteByContent(content)
            false
        } else {
            savedDao.insert(
                SavedItemEntity(
                    itemType = itemType,
                    title = title,
                    content = content,
                    subtitle = subtitle
                )
            )
            true
        }
    }

    suspend fun deleteSavedItem(id: Long) = withContext(Dispatchers.IO) {
        savedDao.deleteById(id)
    }

    suspend fun recordCopy(content: String, sourceLabel: String) = withContext(Dispatchers.IO) {
        if (content.isEmpty()) return@withContext
        historyDao.insert(
            CopyHistoryEntity(
                content = content,
                sourceLabel = sourceLabel
            )
        )
        historyDao.pruneOldEntries()
    }

    suspend fun deleteHistoryItem(id: Long) = withContext(Dispatchers.IO) {
        historyDao.deleteById(id)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        historyDao.clearAll()
    }
}
