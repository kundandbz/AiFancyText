package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedFontPreviewDao {
    @Query(
        """
        SELECT sourceText,
               COUNT(*) AS previewCount,
               MAX(updatedAt) AS lastUpdated,
               MIN(renderedText) AS sampleRendered
        FROM cached_font_previews
        GROUP BY sourceText
        ORDER BY lastUpdated DESC
        """
    )
    fun observeCachedPhraseSummaries(): Flow<List<CachedPhraseSummary>>

    @Query("SELECT * FROM cached_font_previews WHERE sourceText = :sourceText ORDER BY styleId ASC")
    fun observePreviewsForPhrase(sourceText: String): Flow<List<CachedFontPreviewEntity>>

    @Query("SELECT * FROM cached_font_previews WHERE sourceText = :sourceText")
    suspend fun getPreviewsForPhraseOnce(sourceText: String): List<CachedFontPreviewEntity>

    @Query("SELECT COUNT(*) FROM cached_font_previews")
    fun observeTotalCachedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM cached_font_previews")
    suspend fun getTotalCachedCountOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(previews: List<CachedFontPreviewEntity>)

    @Query("DELETE FROM cached_font_previews WHERE sourceText = :sourceText")
    suspend fun deleteByPhrase(sourceText: String)

    @Query("DELETE FROM cached_font_previews")
    suspend fun clearAll()
}

@Dao
interface SavedItemDao {
    @Query("SELECT * FROM saved_items ORDER BY createdAt DESC")
    fun observeAllSaved(): Flow<List<SavedItemEntity>>

    @Query("SELECT content FROM saved_items")
    fun observeSavedContents(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SavedItemEntity)

    @Query("DELETE FROM saved_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM saved_items WHERE content = :content")
    suspend fun countByContent(content: String): Int

    @Query("DELETE FROM saved_items WHERE content = :content")
    suspend fun deleteByContent(content: String)
}

@Dao
interface CopyHistoryDao {
    @Query("SELECT * FROM copy_history ORDER BY copiedAt DESC LIMIT 60")
    fun observeRecentHistory(): Flow<List<CopyHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CopyHistoryEntity)

    @Query("DELETE FROM copy_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """
        DELETE FROM copy_history
        WHERE id NOT IN (
            SELECT id FROM copy_history ORDER BY copiedAt DESC LIMIT 60
        )
        """
    )
    suspend fun pruneOldEntries()

    @Query("DELETE FROM copy_history")
    suspend fun clearAll()
}
