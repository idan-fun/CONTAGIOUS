package com.contagious.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.contagious.app.data.EuropePmcClient
import com.contagious.app.data.PreferencesRepository
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.model.SortOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContagiousUiState(
    val config: FeedConfig = FeedConfig(),
    val visibleArticles: List<Article> = emptyList(),
    val totalFetchedCount: Int = 0,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isOfflineSample: Boolean = false,
    val errorMessage: String? = null,
    val lastUpdatedLabel: String? = null
)

class ContagiousViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesRepository(application.applicationContext)
    private val client = EuropePmcClient()

    private val _rawArticles = MutableStateFlow<List<Article>>(emptyList())
    private val _uiState = MutableStateFlow(ContagiousUiState())
    val uiState: StateFlow<ContagiousUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var lastFetchedSignature: String? = null

    init {
        viewModelScope.launch {
            val cached = prefs.loadCachedArticles()
            if (cached.isNotEmpty()) {
                _rawArticles.value = cached
            }
            val initialConfig = prefs.configFlow.first()
            applyState(config = initialConfig, articles = _rawArticles.value)
            refreshFeed(force = true)

            prefs.configFlow.collect { latestConfig ->
                applyState(config = latestConfig, articles = _rawArticles.value)
            }
        }
    }

    private fun querySignature(config: FeedConfig): String {
        val j = config.selectedJournalIds.sorted().joinToString(",")
        val c = config.selectedCategoryIds.sorted().joinToString(",")
        return "$j|$c|${config.maxDaysToKeep}"
    }

    private fun applyState(
        config: FeedConfig = _uiState.value.config,
        articles: List<Article> = _rawArticles.value,
        searchQuery: String = _uiState.value.searchQuery
    ) {
        val processed = FeedEngine.processFeed(
            articles = articles,
            config = config,
            searchQuery = searchQuery
        )
        _uiState.update {
            it.copy(
                config = config,
                visibleArticles = processed,
                totalFetchedCount = articles.size,
                searchQuery = searchQuery
            )
        }
    }

    fun refreshFeed(force: Boolean = true) {
        val currentConfig = _uiState.value.config
        val sig = querySignature(currentConfig)
        if (!force && sig == lastFetchedSignature && _rawArticles.value.isNotEmpty()) {
            return
        }

        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = client.fetchRecentArticles(currentConfig)
            if (result.isOfflineSample && _rawArticles.value.isNotEmpty()) {
                // Keep previously cached live articles if available, only show brief notice
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Showing cached feed — ${result.errorMessage ?: "offline"}"
                    )
                }
            } else {
                _rawArticles.value = result.articles
                if (!result.isOfflineSample && result.articles.isNotEmpty()) {
                    prefs.saveCachedArticles(result.articles)
                }
                lastFetchedSignature = sig
                val processed = FeedEngine.processFeed(
                    articles = result.articles,
                    config = _uiState.value.config,
                    searchQuery = _uiState.value.searchQuery
                )
                _uiState.update {
                    it.copy(
                        visibleArticles = processed,
                        totalFetchedCount = result.articles.size,
                        isLoading = false,
                        isOfflineSample = result.isOfflineSample,
                        errorMessage = if (result.isOfflineSample) {
                            "Offline sample feed (${result.errorMessage ?: "check internet connection"})"
                        } else {
                            null
                        },
                        lastUpdatedLabel = java.time.LocalTime.now().let { t ->
                            String.format("%02d:%02d", t.hour, t.minute)
                        }
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        applyState(searchQuery = query)
    }

    fun setSortOption(option: SortOption) {
        viewModelScope.launch {
            prefs.updateSortOption(option)
        }
    }

    fun toggleCategory(categoryId: String) {
        val current = _uiState.value.config.selectedCategoryIds
        val updated = if (categoryId in current) current - categoryId else current + categoryId
        viewModelScope.launch {
            prefs.updateSelectedCategories(updated)
        }
    }

    fun selectAllCategories() {
        viewModelScope.launch {
            prefs.updateSelectedCategories(ContagiousCatalog.defaultCategoryIds)
        }
    }

    fun clearAllCategories() {
        viewModelScope.launch {
            prefs.updateSelectedCategories(emptySet())
        }
    }

    fun toggleJournal(journalId: String) {
        val current = _uiState.value.config.selectedJournalIds
        val updated = if (journalId in current) current - journalId else current + journalId
        viewModelScope.launch {
            prefs.updateSelectedJournals(updated)
        }
    }

    fun selectAllJournals() {
        viewModelScope.launch {
            prefs.updateSelectedJournals(ContagiousCatalog.defaultJournalIds)
        }
    }

    fun selectHighImpactJournals() {
        val topIds = ContagiousCatalog.journals
            .filter { it.impactFactor >= 15.0 }
            .map { it.id }
            .toSet()
        viewModelScope.launch {
            prefs.updateSelectedJournals(topIds)
        }
    }

    fun clearAllJournals() {
        viewModelScope.launch {
            prefs.updateSelectedJournals(emptySet())
        }
    }

    fun setMaxDaysToKeep(days: Int) {
        val clamped = days.coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
        viewModelScope.launch {
            prefs.updateMaxDaysToKeep(clamped)
        }
    }

    fun removeArticle(articleId: String) {
        viewModelScope.launch {
            prefs.removeArticle(articleId)
        }
    }

    fun restoreArticle(articleId: String) {
        viewModelScope.launch {
            prefs.restoreArticle(articleId)
        }
    }

    fun restoreAllRemovedArticles() {
        viewModelScope.launch {
            prefs.restoreAllRemovedArticles()
        }
    }

    fun onLeaveConfigScreen() {
        refreshFeed(force = false)
    }
}
