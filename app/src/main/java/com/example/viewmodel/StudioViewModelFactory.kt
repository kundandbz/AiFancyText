package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.ai.AiContentRepository
import com.example.data.local.StudioDatabase
import com.example.data.repository.StudioRepository

class StudioAppContainer private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val database: StudioDatabase = StudioDatabase.getInstance(appContext)

    val studioRepository: StudioRepository = StudioRepository(
        cacheDao = database.cachedFontPreviewDao(),
        savedDao = database.savedItemDao(),
        historyDao = database.copyHistoryDao()
    )

    val aiContentRepository: AiContentRepository = AiContentRepository(appContext)

    companion object {
        @Volatile
        private var instance: StudioAppContainer? = null

        fun getInstance(context: Context): StudioAppContainer {
            return instance ?: synchronized(this) {
                instance ?: StudioAppContainer(context.applicationContext).also { instance = it }
            }
        }
    }
}

class StudioViewModelFactory(
    private val container: StudioAppContainer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(FontsViewModel::class.java) ->
                FontsViewModel(container.studioRepository) as T
            modelClass.isAssignableFrom(AiBioViewModel::class.java) ->
                AiBioViewModel(container.aiContentRepository, container.studioRepository) as T
            modelClass.isAssignableFrom(GamerDiscordViewModel::class.java) ->
                GamerDiscordViewModel(container.aiContentRepository, container.studioRepository) as T
            modelClass.isAssignableFrom(SymbolsViewModel::class.java) ->
                SymbolsViewModel(container.studioRepository) as T
            modelClass.isAssignableFrom(SavedViewModel::class.java) ->
                SavedViewModel(container.studioRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
