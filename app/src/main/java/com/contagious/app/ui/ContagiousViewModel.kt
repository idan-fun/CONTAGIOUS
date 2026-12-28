package com.contagious.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.contagious.app.data.AuthorMetricsClient
import com.contagious.app.data.EuropePmcClient
import com.contagious.app.data.PreferencesRepository
import com.contagious.app.model.Article
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.model.SortOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContagiousUiState(
    val config: FeedConfig = FeedConfig(),
    val visibleArticles: List<Article> = emptyList(),
    val previouslyShownDividerIndex: Int? = null,
    val savedArticles: List<Article> = emptyList(),
    val totalFetchedCount: Int = 0,
    val totalHits: Int = 0,
    val isSearchingRemote: Boolean = false,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isOfflineSample: Boolean = false,
    val errorMessage: String? = null,
    val lastUpdatedLabel: String? = null
)

class ContagiousViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesRepository(application.applicationContext)
    private val client = EuropePmcClient()
    private val authorMetricsClient = AuthorMetricsClient()

    private val _rawArticles = MutableStateFlow<List<Article>>(emptyList())
    private val _savedArticles = MutableStateFlow<List<Article>>(emptyList())
    private val _uiState = MutableStateFlow(ContagiousUiState())
    val uiState: StateFlow<ContagiousUiState> = _uiState.asStateFlow()

    // Frozen snapshot of article IDs seen in prior sessions so the divider stays stable while browsing
    private var sessionPreviouslySeenIds: Set<String> = emptySet()

    private var fetchJob: Job? = null
    private var remoteSearchJob: Job? = null
    private var enrichAuthorsJob: Job? = null
    private var lastFetchedSignature: String? = null

    init {
        viewModelScope.launch {
            sessionPreviouslySeenIds = prefs.loadSeenArticleIds()

            val cached = prefs.loadCachedArticles()
            if (cached.isNotEmpty()) {
                _rawArticles.value = cached
            }
            val initialSaved = prefs.savedArticlesFlow.first()
            _savedArticles.value = initialSaved
            val initialConfig = prefs.configFlow.first()
            applyState(config = initialConfig, articles = _rawArticles.value, saved = initialSaved)
            refreshFeed(force = true)

            launch {
                prefs.configFlow.collect { latestConfig ->
                    applyState(
                        config = latestConfig,
                        articles = _rawArticles.value,
                        saved = _savedArticles.value
                    )
                }
            }
            launch {
                prefs.savedArticlesFlow.collect { latestSaved ->
                    _savedArticles.value = latestSaved
                    applyState(
                        config = _uiState.value.config,
                        articles = _rawArticles.value,
                        saved = latestSaved
                    )
                }
            }
        }
    }

    private fun querySignature(config: FeedConfig): String {
        val j = config.selectedJournalIds.sorted().joinToString(",")
        val c = config.selectedCategoryIds.sorted().joinToString(",")
        return "$j|$c|${config.maxDaysToKeep}"
    }

    private fun sortArticles(list: List<Article>, sortOption: SortOption): List<Article> {
        return when (sortOption) {
            SortOption.PUBLISH_DATE_DESC -> list.sortedWith(
                compareByDescending<Article> { it.publishedDateIso }
                    .thenByDescending { it.impactFactor }
                    .thenBy { it.title }
            )
            SortOption.IMPACT_FACTOR_DESC -> list.sortedWith(
                compareByDescending<Article> { it.impactFactor }
                    .thenByDescending { it.publishedDateIso }
                    .thenBy { it.title }
            )
            SortOption.H_INDEX_DESC -> list.sortedWith(
                compareByDescending<Article> { it.firstAuthorHIndex ?: -1 }
                    .thenByDescending { it.impactFactor }
                    .thenByDescending { it.publishedDateIso }
                    .thenBy { it.title }
            )
            SortOption.CITATIONS_DESC -> list.sortedWith(
                compareByDescending<Article> { it.citedByCount }
                    .thenByDescending { it.impactFactor }
                    .thenByDescending { it.publishedDateIso }
                    .thenBy { it.title }
            )
        }
    }

    private fun enrichAuthorsInBackground(articles: List<Article>, persistCache: Boolean) {
        if (articles.isEmpty()) return
        enrichAuthorsJob?.cancel()
        enrichAuthorsJob = viewModelScope.launch {
            val enriched = authorMetricsClient.enrichFirstAuthors(articles)
            if (enriched != _rawArticles.value) {
                _rawArticles.value = enriched
                if (persistCache) {
                    prefs.saveCachedArticles(enriched)
                }
                applyState(articles = enriched)
            }
        }
    }

    private fun applyState(
        config: FeedConfig = _uiState.value.config,
        articles: List<Article> = _rawArticles.value,
        saved: List<Article> = _savedArticles.value,
        searchQuery: String = _uiState.value.searchQuery
    ) {
        val processed = FeedEngine.processFeed(
            articles = articles,
            config = config,
            searchQuery = searchQuery
        )
        val dividerIndex = FeedEngine.findPreviouslyShownDividerIndex(
            visibleArticles = processed,
            previouslySeenIds = sessionPreviouslySeenIds,
            sortOption = config.sortOption,
            searchQuery = searchQuery
        )
        val sortedSaved = sortArticles(saved, config.sortOption)
        _uiState.update {
            it.copy(
                config = config,
                visibleArticles = processed,
                previouslyShownDividerIndex = dividerIndex,
                savedArticles = sortedSaved,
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
            _uiState.update { it.copy(isLoading = true, isLoadingMore = false, errorMessage = null) }
            client.fetchArticlesProgressively(currentConfig).collect { progress ->
                if (progress.isOfflineSample && _rawArticles.value.isNotEmpty()) {
                    // Keep previously cached live articles if available, only show brief notice
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = "Showing cached feed — ${progress.errorMessage ?: "offline"}"
                        )
                    }
                    return@collect
                }

                // Preserve any already-enriched author metrics across progressive waves
                val existingById = _rawArticles.value.associateBy { it.id }
                val mergedArticles = progress.articles.map { incoming ->
                    val existing = existingById[incoming.id]
                    if (existing != null) {
                        incoming.copy(
                            firstAuthorHIndex = incoming.firstAuthorHIndex ?: existing.firstAuthorHIndex,
                            firstAuthorProfileUrl = incoming.firstAuthorProfileUrl ?: existing.firstAuthorProfileUrl,
                            firstAuthorCountryCode = incoming.firstAuthorCountryCode ?: existing.firstAuthorCountryCode,
                            citedByCount = maxOf(incoming.citedByCount, existing.citedByCount),
                            publicationType = incoming.publicationType ?: existing.publicationType
                        )
                    } else {
                        incoming
                    }
                }

                _rawArticles.value = mergedArticles
                lastFetchedSignature = sig

                val latestConfig = _uiState.value.config
                val latestSearch = _uiState.value.searchQuery
                val processed = FeedEngine.processFeed(
                    articles = mergedArticles,
                    config = latestConfig,
                    searchQuery = latestSearch
                )
                val dividerIndex = FeedEngine.findPreviouslyShownDividerIndex(
                    visibleArticles = processed,
                    previouslySeenIds = sessionPreviouslySeenIds,
                    sortOption = latestConfig.sortOption,
                    searchQuery = latestSearch
                )
                _uiState.update {
                    it.copy(
                        visibleArticles = processed,
                        previouslyShownDividerIndex = dividerIndex,
                        totalFetchedCount = mergedArticles.size,
                        totalHits = progress.totalHits,
                        isLoading = false,
                        isLoadingMore = progress.isLoadingMore,
                        isOfflineSample = progress.isOfflineSample,
                        errorMessage = if (progress.isOfflineSample) {
                            "Offline sample feed (${progress.errorMessage ?: "check internet connection"})"
                        } else {
                            null
                        },
                        lastUpdatedLabel = java.time.LocalTime.now().let { t ->
                            String.format("%02d:%02d", t.hour, t.minute)
                        }
                    )
                }

                if (!progress.isLoadingMore && !progress.isOfflineSample && mergedArticles.isNotEmpty()) {
                    prefs.saveCachedArticles(mergedArticles)
                    prefs.markArticlesSeen(mergedArticles.map { it.id }.toSet())
                    enrichAuthorsInBackground(mergedArticles, persistCache = true)
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        applyState(searchQuery = query)
        remoteSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(isSearchingRemote = false) }
            return
        }
        remoteSearchJob = viewModelScope.launch {
            delay(450L)
            _uiState.update { it.copy(isSearchingRemote = true) }
            val result = client.searchArticles(trimmed, _uiState.value.config)
            if (result.articles.isNotEmpty()) {
                val existingById = _rawArticles.value.associateBy { it.id }
                val merged = LinkedHashMap<String, Article>()
                result.articles.forEach { incoming ->
                    val existing = existingById[incoming.id]
                    merged[incoming.id] = if (existing != null) {
                        incoming.copy(
                            firstAuthorHIndex = incoming.firstAuthorHIndex ?: existing.firstAuthorHIndex,
                            firstAuthorProfileUrl = incoming.firstAuthorProfileUrl ?: existing.firstAuthorProfileUrl,
                            firstAuthorCountryCode = incoming.firstAuthorCountryCode ?: existing.firstAuthorCountryCode,
                            citedByCount = maxOf(incoming.citedByCount, existing.citedByCount),
                            publicationType = incoming.publicationType ?: existing.publicationType
                        )
                    } else {
                        incoming
                    }
                }
                _rawArticles.value.forEach { existing ->
                    merged.putIfAbsent(existing.id, existing)
                }
                _rawArticles.value = merged.values.toList()
                applyState(articles = _rawArticles.value, searchQuery = query)
            }
            _uiState.update { it.copy(isSearchingRemote = false) }
        }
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

    fun setFontScale(scale: Float) {
        val clamped = scale.coerceIn(FeedConfig.MIN_FONT_SCALE, FeedConfig.MAX_FONT_SCALE)
        viewModelScope.launch {
            prefs.updateFontScale(clamped)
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

    fun saveArticle(article: Article) {
        viewModelScope.launch {
            prefs.saveArticle(article)
        }
    }

    fun unsaveArticle(articleId: String) {
        viewModelScope.launch {
            prefs.unsaveArticle(articleId)
        }
    }

    fun returnSavedArticleToFeed(article: Article) {
        if (_rawArticles.value.none { it.id == article.id }) {
            _rawArticles.value = listOf(article) + _rawArticles.value
        }
        viewModelScope.launch {
            prefs.unsaveArticle(article.id)
        }
    }

    fun removeSavedArticlePermanently(articleId: String) {
        viewModelScope.launch {
            prefs.removeSavedArticlePermanently(articleId)
        }
    }

    fun clearAllSavedArticles() {
        viewModelScope.launch {
            prefs.clearAllSavedArticles()
        }
    }

    fun onLeaveConfigScreen() {
        refreshFeed(force = false)
    }
}
