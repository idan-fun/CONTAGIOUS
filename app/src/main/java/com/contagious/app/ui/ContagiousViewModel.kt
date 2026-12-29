package com.contagious.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.contagious.app.data.AuthorMetricsClient
import com.contagious.app.data.CitationsResult
import com.contagious.app.data.EuropePmcClient
import com.contagious.app.data.PreferencesRepository
import com.contagious.app.model.Article
import com.contagious.app.model.CitingArticle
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
    val lastUpdatedLabel: String? = null,
    val newArticleIds: Set<String> = emptySet(),
    val pendingScrollToTopToken: Int = 0,
    val citationsSheetArticle: Article? = null,
    val citationsSheetItems: List<CitingArticle> = emptyList(),
    val citationsSheetTotalCount: Int = 0,
    val isLoadingCitations: Boolean = false,
    val citationsErrorMessage: String? = null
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
    private var silentRefreshJob: Job? = null
    private var remoteSearchJob: Job? = null
    private var firstWaveEnrichJob: Job? = null
    private var enrichAuthorsJob: Job? = null
    private var enrichSearchJob: Job? = null
    private var citationsJob: Job? = null
    private val sessionEnrichedIds = mutableSetOf<String>()
    private val citationsCache = mutableMapOf<String, CitationsResult>()
    private var lastFetchedSignature: String? = null
    private var lastSuccessfulFetchAtMs: Long = 0L

    companion object {
        private const val ON_RESUME_STALE_THRESHOLD_MS = 30L * 60L * 1000L
    }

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
            val prioritizedCached = prioritizedMissingForEnrichment(
                articles = cached,
                config = initialConfig,
                searchQuery = "",
                skipAlreadyAttempted = false
            )
            if (prioritizedCached.isNotEmpty()) {
                enrichAuthorsInBackground(prioritizedCached, persistCache = true)
            }
            refreshFeed(force = true)

            launch {
                prefs.configFlow.collect { latestConfig ->
                    applyState(
                        config = latestConfig,
                        articles = _rawArticles.value,
                        saved = _savedArticles.value
                    )
                    if (fetchJob?.isActive != true &&
                        firstWaveEnrichJob?.isActive != true &&
                        enrichAuthorsJob?.isActive != true
                    ) {
                        val newlyVisible = prioritizedMissingForEnrichment(
                            articles = _rawArticles.value,
                            config = latestConfig,
                            searchQuery = _uiState.value.searchQuery,
                            skipAlreadyAttempted = true
                        )
                        if (newlyVisible.isNotEmpty()) {
                            enrichAuthorsInBackground(newlyVisible, persistCache = true)
                        }
                    }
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

    private fun descriptionPriority(text: String): Int {
        val trimmed = text.trimStart()
        return when {
            AuthorMetricsClient.isPlaceholderDescription(trimmed) -> 0
            trimmed.startsWith("Comment on:") -> 1
            trimmed.startsWith("Summary:") -> 2
            trimmed.startsWith("Excerpt:") -> 3
            else -> 4 // Full formal abstract
        }
    }

    private fun mergeArticleMetadata(incoming: Article, existing: Article?): Article {
        return if (existing != null) {
            val mergedDescription = when {
                descriptionPriority(incoming.description) > descriptionPriority(existing.description) -> incoming.description
                descriptionPriority(existing.description) > descriptionPriority(incoming.description) -> existing.description
                !AuthorMetricsClient.isPlaceholderDescription(incoming.description) -> incoming.description
                !AuthorMetricsClient.isPlaceholderDescription(existing.description) -> existing.description
                else -> ""
            }
            val mergedPublicationType = when {
                !incoming.publicationType.isNullOrBlank() && incoming.publicationType != "ARTICLE" -> incoming.publicationType
                !existing.publicationType.isNullOrBlank() -> existing.publicationType
                else -> incoming.publicationType ?: "ARTICLE"
            }
            incoming.copy(
                description = mergedDescription,
                pmcid = incoming.pmcid ?: existing.pmcid,
                firstAuthorHIndex = incoming.firstAuthorHIndex ?: existing.firstAuthorHIndex,
                firstAuthorProfileUrl = incoming.firstAuthorProfileUrl ?: existing.firstAuthorProfileUrl,
                firstAuthorCountryCode = incoming.firstAuthorCountryCode ?: existing.firstAuthorCountryCode,
                lastAuthor = incoming.lastAuthor ?: existing.lastAuthor,
                lastAuthorHIndex = incoming.lastAuthorHIndex ?: existing.lastAuthorHIndex,
                lastAuthorProfileUrl = incoming.lastAuthorProfileUrl ?: existing.lastAuthorProfileUrl,
                lastAuthorCountryCode = incoming.lastAuthorCountryCode ?: existing.lastAuthorCountryCode,
                citedByCount = maxOf(incoming.citedByCount, existing.citedByCount),
                publicationType = mergedPublicationType,
                keywords = incoming.keywords.ifEmpty { existing.keywords },
                tldr = incoming.tldr ?: existing.tldr
            )
        } else {
            incoming
        }
    }

    private fun mergeEnrichedSnapshot(current: List<Article>, enriched: List<Article>): List<Article> {
        if (current.isEmpty()) return enriched
        val enrichedById = enriched.associateBy { it.id }
        return current.map { existing ->
            val updated = enrichedById[existing.id] ?: return@map existing
            mergeArticleMetadata(incoming = updated, existing = existing)
        }
    }

    private fun needsEnrichment(article: Article): Boolean {
        if (AuthorMetricsClient.isPlaceholderDescription(article.description)) return true
        val hasLookupId = !article.doi.isNullOrBlank() || !article.pmid.isNullOrBlank()
        if (!hasLookupId) return false
        val needsFirst = article.firstAuthorHIndex == null || article.firstAuthorProfileUrl.isNullOrBlank()
        val needsLast = !article.lastAuthor.isNullOrBlank() &&
            (article.lastAuthorHIndex == null || article.lastAuthorProfileUrl.isNullOrBlank())
        return needsFirst || needsLast || article.tldr.isNullOrBlank()
    }

    private fun prioritizedMissingForEnrichment(
        articles: List<Article>,
        config: FeedConfig,
        searchQuery: String,
        skipAlreadyAttempted: Boolean,
        extraPriorityIds: Set<String> = emptySet()
    ): List<Article> {
        val effectiveSeenIds = if (extraPriorityIds.isEmpty()) {
            sessionPreviouslySeenIds
        } else {
            sessionPreviouslySeenIds - extraPriorityIds
        }
        return FeedEngine.prioritizeForEnrichment(
            articles = articles,
            config = config,
            previouslySeenIds = effectiveSeenIds,
            searchQuery = searchQuery
        ).filter { article ->
            needsEnrichment(article) && (!skipAlreadyAttempted || article.id !in sessionEnrichedIds)
        }
    }

    private suspend fun publishEnrichedSnapshot(snapshot: List<Article>, persistCache: Boolean) {
        val merged = mergeEnrichedSnapshot(_rawArticles.value, snapshot)
        if (merged != _rawArticles.value) {
            _rawArticles.value = merged
            if (persistCache) {
                prefs.saveCachedArticles(merged)
            }
            applyState(articles = merged)
        }
    }

    private fun launchEnrichment(articles: List<Article>, persistCache: Boolean): Job {
        articles.forEach { sessionEnrichedIds.add(it.id) }
        return viewModelScope.launch {
            val enriched = authorMetricsClient.enrichFirstAuthors(
                articles = articles,
                onProgress = { partial -> publishEnrichedSnapshot(partial, persistCache) }
            )
            publishEnrichedSnapshot(enriched, persistCache)
        }
    }

    private fun enrichAuthorsInBackground(articles: List<Article>, persistCache: Boolean) {
        if (articles.isEmpty()) return
        enrichAuthorsJob?.cancel()
        enrichAuthorsJob = launchEnrichment(articles, persistCache)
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
        silentRefreshJob?.cancel()
        firstWaveEnrichJob?.cancel()
        enrichAuthorsJob?.cancel()
        if (force) {
            sessionEnrichedIds.clear()
        }
        fetchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isLoadingMore = false, errorMessage = null) }
            var startedFirstWaveEnrichment = false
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
                    mergeArticleMetadata(incoming, existingById[incoming.id])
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

                if (!progress.isOfflineSample && mergedArticles.isNotEmpty()) {
                    if (progress.isLoadingMore && !startedFirstWaveEnrichment) {
                        // Start enriching the newest visible wave immediately instead of waiting for older slices
                        startedFirstWaveEnrichment = true
                        val firstWaveTargets = prioritizedMissingForEnrichment(
                            articles = mergedArticles,
                            config = latestConfig,
                            searchQuery = latestSearch,
                            skipAlreadyAttempted = true
                        )
                        if (firstWaveTargets.isNotEmpty()) {
                            firstWaveEnrichJob = launchEnrichment(firstWaveTargets, persistCache = true)
                        }
                    } else if (!progress.isLoadingMore) {
                        lastSuccessfulFetchAtMs = System.currentTimeMillis()
                        prefs.saveCachedArticles(mergedArticles)
                        prefs.markArticlesSeen(mergedArticles.map { it.id }.toSet())
                        val remainingTargets = prioritizedMissingForEnrichment(
                            articles = mergedArticles,
                            config = latestConfig,
                            searchQuery = latestSearch,
                            skipAlreadyAttempted = true
                        )
                        if (remainingTargets.isNotEmpty()) {
                            enrichAuthorsInBackground(remainingTargets, persistCache = true)
                        }
                    }
                }
            }
        }
    }

    fun onAppResumed(isAtTop: Boolean) {
        val elapsed = System.currentTimeMillis() - lastSuccessfulFetchAtMs
        if (lastSuccessfulFetchAtMs == 0L || elapsed >= ON_RESUME_STALE_THRESHOLD_MS) {
            performSilentRefresh(isAtTop = isAtTop)
        }
    }

    fun onPeriodicCheckTick(isAtTop: Boolean) {
        performSilentRefresh(isAtTop = isAtTop)
    }

    fun clearNewArticleIndicators() {
        if (_uiState.value.newArticleIds.isNotEmpty()) {
            _uiState.update { it.copy(newArticleIds = emptySet()) }
        }
    }

    private fun performSilentRefresh(isAtTop: Boolean) {
        val currentState = _uiState.value
        if (currentState.isLoading || currentState.isLoadingMore || currentState.isSearchingRemote) return
        if (currentState.searchQuery.isNotBlank()) return
        if (fetchJob?.isActive == true || silentRefreshJob?.isActive == true) return

        val currentConfig = currentState.config
        val sig = querySignature(currentConfig)

        silentRefreshJob = viewModelScope.launch {
            var startedSilentFirstWave = false
            client.fetchArticlesProgressively(currentConfig).collect { progress ->
                if (progress.isOfflineSample) return@collect
                if (progress.articles.isEmpty()) return@collect

                val existingList = _rawArticles.value
                val existingIds = existingList.map { it.id }.toSet()
                val existingById = existingList.associateBy { it.id }

                val mergedMap = LinkedHashMap<String, Article>()
                progress.articles.forEach { incoming ->
                    mergedMap[incoming.id] = mergeArticleMetadata(incoming, existingById[incoming.id])
                }
                existingList.forEach { existing ->
                    mergedMap.putIfAbsent(existing.id, existing)
                }
                val mergedArticles = mergedMap.values.toList()
                val newlyAddedIds = progress.articles
                    .map { it.id }
                    .filter { it !in existingIds }
                    .toSet()

                val latestConfig = _uiState.value.config
                val latestSearch = _uiState.value.searchQuery

                if (newlyAddedIds.isNotEmpty()) {
                    _rawArticles.value = mergedArticles
                    lastFetchedSignature = sig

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
                    _uiState.update { state ->
                        val nextNewIds = if (isAtTop) emptySet() else state.newArticleIds + newlyAddedIds
                        val nextToken = if (isAtTop) state.pendingScrollToTopToken + 1 else state.pendingScrollToTopToken
                        state.copy(
                            visibleArticles = processed,
                            previouslyShownDividerIndex = dividerIndex,
                            totalFetchedCount = mergedArticles.size,
                            totalHits = maxOf(state.totalHits, progress.totalHits),
                            isOfflineSample = false,
                            newArticleIds = nextNewIds,
                            pendingScrollToTopToken = nextToken,
                            lastUpdatedLabel = java.time.LocalTime.now().let { t ->
                                String.format("%02d:%02d", t.hour, t.minute)
                            }
                        )
                    }

                    if (progress.isLoadingMore && !startedSilentFirstWave) {
                        startedSilentFirstWave = true
                        val newTargets = prioritizedMissingForEnrichment(
                            articles = mergedArticles,
                            config = latestConfig,
                            searchQuery = latestSearch,
                            skipAlreadyAttempted = true,
                            extraPriorityIds = newlyAddedIds
                        )
                        if (newTargets.isNotEmpty()) {
                            firstWaveEnrichJob?.cancel()
                            firstWaveEnrichJob = launchEnrichment(newTargets, persistCache = true)
                        }
                    }
                }

                if (!progress.isLoadingMore && !progress.isOfflineSample) {
                    lastSuccessfulFetchAtMs = System.currentTimeMillis()
                    if (newlyAddedIds.isNotEmpty()) {
                        prefs.saveCachedArticles(mergedArticles)
                        prefs.markArticlesSeen(mergedArticles.map { it.id }.toSet())
                    }
                    if (newlyAddedIds.isNotEmpty() || enrichAuthorsJob?.isActive != true) {
                        val remainingTargets = prioritizedMissingForEnrichment(
                            articles = mergedArticles,
                            config = latestConfig,
                            searchQuery = latestSearch,
                            skipAlreadyAttempted = true,
                            extraPriorityIds = newlyAddedIds
                        )
                        if (remainingTargets.isNotEmpty()) {
                            enrichAuthorsInBackground(remainingTargets, persistCache = true)
                        }
                    }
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
                    merged[incoming.id] = mergeArticleMetadata(incoming, existingById[incoming.id])
                }
                _rawArticles.value.forEach { existing ->
                    merged.putIfAbsent(existing.id, existing)
                }
                val mergedList = merged.values.toList()
                _rawArticles.value = mergedList
                applyState(articles = mergedList, searchQuery = query)

                val searchTargets = prioritizedMissingForEnrichment(
                    articles = mergedList,
                    config = _uiState.value.config,
                    searchQuery = query,
                    skipAlreadyAttempted = true
                )
                if (searchTargets.isNotEmpty()) {
                    enrichSearchJob?.cancel()
                    enrichSearchJob = launchEnrichment(searchTargets, persistCache = false)
                }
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

    fun setOnlyWithAbstract(onlyWithAbstract: Boolean) {
        viewModelScope.launch {
            prefs.updateOnlyWithAbstract(onlyWithAbstract)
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

    fun openCitationsSheet(article: Article) {
        citationsJob?.cancel()
        val cached = citationsCache[article.id]
        if (cached != null && cached.errorMessage == null) {
            _uiState.update {
                it.copy(
                    citationsSheetArticle = article,
                    citationsSheetItems = cached.citations,
                    citationsSheetTotalCount = maxOf(cached.totalCount, article.citedByCount),
                    isLoadingCitations = false,
                    citationsErrorMessage = null
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                citationsSheetArticle = article,
                citationsSheetItems = emptyList(),
                citationsSheetTotalCount = article.citedByCount,
                isLoadingCitations = true,
                citationsErrorMessage = null
            )
        }
        citationsJob = viewModelScope.launch {
            val result = client.fetchCitations(article)
            if (result.errorMessage == null) {
                citationsCache[article.id] = result
            }
            _uiState.update { state ->
                if (state.citationsSheetArticle?.id != article.id) return@update state
                state.copy(
                    citationsSheetItems = result.citations,
                    citationsSheetTotalCount = maxOf(result.totalCount, article.citedByCount),
                    isLoadingCitations = false,
                    citationsErrorMessage = result.errorMessage
                )
            }
        }
    }

    fun retryCitationsSheet() {
        val article = _uiState.value.citationsSheetArticle ?: return
        citationsCache.remove(article.id)
        openCitationsSheet(article)
    }

    fun dismissCitationsSheet() {
        citationsJob?.cancel()
        _uiState.update {
            it.copy(
                citationsSheetArticle = null,
                citationsSheetItems = emptyList(),
                citationsSheetTotalCount = 0,
                isLoadingCitations = false,
                citationsErrorMessage = null
            )
        }
    }
}
