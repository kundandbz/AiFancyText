package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object SavedItemType {
    const val FONT = "FONT"
    const val BIO = "BIO"
    const val GAMER_TAG = "GAMER_TAG"
    const val DISCORD = "DISCORD"
    const val SYMBOL_COMBO = "SYMBOL_COMBO"
}

@Entity(
    tableName = "cached_font_previews",
    indices = [Index(value = ["sourceText"])]
)
data class CachedFontPreviewEntity(
    @PrimaryKey val id: String,
    val sourceText: String,
    val styleId: String,
    val styleName: String,
    val category: String,
    val renderedText: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class CachedPhraseSummary(
    val sourceText: String,
    val previewCount: Int,
    val lastUpdated: Long,
    val sampleRendered: String
)

@Entity(tableName = "saved_items")
data class SavedItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemType: String,
    val title: String,
    val content: String,
    val subtitle: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "copy_history")
data class CopyHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val sourceLabel: String,
    val copiedAt: Long = System.currentTimeMillis()
)
