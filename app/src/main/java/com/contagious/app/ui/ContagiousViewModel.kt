package com.contagious.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.contagious.app.data.AiPicksClient
import com.contagious.app.data.AuthorMetricsClient
import com.contagious.app.data.CitationsResult
import com.contagious.app.data.EuropePmcClient
import com.contagious.app.data.PreferencesRepository
import com.contagious.app.model.AiPickEntry
import com.contagious.app.model.AiPickFilter
import com.contagious.app.model.Article
import com.contagious.app.model.AuthorProfile
import com.contagious.app.model.CitingArticle
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.FeedEngine
import com.contagious.app.model.SortOption
import com.contagious.app.model.ThemeMode
import com.contagious.app.ui.components.CountryFlagColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ContagiousUiState(
    val config: FeedConfig = FeedConfig(),
    val visibleArticles: List<Article> = emptyList(),
    val previouslyShownDividerIndex: Int? = null,
    val savedArticles: List<Article> = emptyList(),
    val savedArticleNotes: Map<String, String> = emptyMap(),
    val totalSavedCount: Int = 0,
    val savedSearchQuery: String = "",
    val quickJournalFilterId: String? = null,
    val quickCategoryFilterId: String? = null,
    val quickPublicationTypeFilter: String? = null,
    val isWatchlistFilterActive: Boolean = false,
    val watchlistMatchCount: Int = 0,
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
    val aiPicks: Map<String, AiPickEntry> = emptyMap(),
    val aiPicksUpdatedAt: String? = null,
    val aiPicksCount: Int = 0,
    val isRefreshingAiPicks: Boolean = false,
    val aiPickSheetArticle: Article? = null,
    val aiPickSheetEntry: AiPickEntry? = null,
    val citationsSheetArticle: Article? = null,
    val citationsSheetItems: List<CitingArticle> = emptyList(),
    val citationsSheetTotalCount: Int = 0,
    val isLoadingCitations: Boolean = false,
    val citationsErrorMessage: String? = null,
    val authorSheetArticle: Article? = null,
    val authorSheetProfile: AuthorProfile? = null,
    val isLoadingAuthorProfile: Boolean = false,
    val authorProfileErrorMessage: String? = null
)

class ContagiousViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesRepository(application.applicationContext)
    private val client = EuropePmcClient()
    private val authorMetricsClient = AuthorMetricsClient()
    private val aiPicksClient = AiPicksClient()

    private val _rawArticles = MutableStateFlow<List<Article>>(emptyList())
    private val _savedArticles = MutableStateFlow<List<Article>>(emptyList())
    private val _savedNotes = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _aiPicks = MutableStateFlow<Map<String, AiPickEntry>>(emptyMap())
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
    private var authorProfileJob: Job? = null
    private var aiPicksJob: Job? = null
    private val sessionEnrichedIds = mutableSetOf<String>()
    private val citationsCache = mutableMapOf<String, CitationsResult>()
    private val authorProfileCache = mutableMapOf<String, AuthorProfile>()
    private var lastFetchedSignature: String? = null
    private var lastSuccessfulFetchAtMs: Long = 0L
    private var aiPicksFetchedAtMs: Long = 0L

    companion object {
        private const val ON_RESUME_STALE_THRESHOLD_MS = 30L * 60L * 1000L
    }

    init {
        viewModelScope.launch {
            sessionPreviouslySeenIds = prefs.loadSeenArticleIds()

            val cachedAiPicks = aiPicksClient.loadCached(getApplication())
            if (cachedAiPicks != null) {
                aiPicksFetchedAtMs = cachedAiPicks.fetchedAtMs
                _aiPicks.value = cachedAiPicks.envelope.picks
                _uiState.update {
                    it.copy(
                        aiPicks = cachedAiPicks.envelope.picks,
                        aiPicksUpdatedAt = cachedAiPicks.envelope.updatedAt.takeIf { ts -> ts.isNotBlank() },
                        aiPicksCount = cachedAiPicks.envelope.picks.size
                    )
                }
            }

            val rawCached = prefs.loadCachedArticles()
            val cached = withContext(Dispatchers.Default) { rawCached.map(::backfillArticleCountry) }
            if (cached.isNotEmpty()) {
                _rawArticles.value = cached
            }
            val rawSaved = prefs.loadSavedArticles()
            val initialSaved = withContext(Dispatchers.Default) { rawSaved.map(::backfillArticleCountry) }
            _savedArticles.value = initialSaved
            val initialNotes = prefs.loadSavedNotes()
            _savedNotes.value = initialNotes
            val initialConfig = prefs.configFlow.first()
            com.contagious.app.data.WatchlistDigestScheduler.syncSchedule(getApplication(), initialConfig)
            applyState(
                config = initialConfig,
                articles = _rawArticles.value,
                saved = initialSaved,
                savedNotes = initialNotes,
                aiPicks = _aiPicks.value
            )
            if (initialConfig.aiPicksEnabled &&
                (cachedAiPicks == null || aiPicksClient.isCacheStale(cachedAiPicks.fetchedAtMs))
            ) {
                refreshAiPicks(force = false)
            }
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
                    com.contagious.app.data.WatchlistDigestScheduler.syncSchedule(getApplication(), latestConfig)
                    applyState(
                        config = latestConfig,
                        articles = _rawArticles.value,
                        saved = _savedArticles.value,
                        savedNotes = _savedNotes.value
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
                        saved = latestSaved,
                        savedNotes = _savedNotes.value
                    )
                }
            }
            launch {
                prefs.savedNotesFlow.collect { latestNotes ->
                    _savedNotes.value = latestNotes
                    applyState(
                        config = _uiState.value.config,
                        articles = _rawArticles.value,
                        saved = _savedArticles.value,
                        savedNotes = latestNotes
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

    private fun backfillArticleCountry(article: Article): Article {
        val refined = CountryFlagColors.refineCountryCode(
            countryCode = article.firstAuthorCountryCode,
            affiliation = article.firstAuthorAffiliation
        )
        return if (refined != article.firstAuthorCountryCode) {
            article.copy(firstAuthorCountryCode = refined)
        } else {
            article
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
            val mergedAffiliation = incoming.firstAuthorAffiliation ?: existing.firstAuthorAffiliation
            val mergedCountryCode = CountryFlagColors.refineSubNation(
                countryCode = incoming.firstAuthorCountryCode ?: existing.firstAuthorCountryCode,
                affiliation = mergedAffiliation
            )
            incoming.copy(
                description = mergedDescription,
                pmcid = incoming.pmcid ?: existing.pmcid,
                firstAuthorHIndex = incoming.firstAuthorHIndex ?: existing.firstAuthorHIndex,
                firstAuthorProfileUrl = incoming.firstAuthorProfileUrl ?: existing.firstAuthorProfileUrl,
                firstAuthorOrcidUrl = incoming.firstAuthorOrcidUrl ?: existing.firstAuthorOrcidUrl,
                firstAuthorCountryCode = mergedCountryCode,
                firstAuthorAffiliation = mergedAffiliation,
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
        return needsFirst || article.tldr.isNullOrBlank()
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
        val currentRaw = _rawArticles.value
        val currentUi = _uiState.value
        val currentSaved = _savedArticles.value
        val currentNotes = _savedNotes.value
        val computed = withContext(Dispatchers.Default) {
            val merged = mergeEnrichedSnapshot(currentRaw, snapshot)
            if (merged == currentRaw) return@withContext null
            val feedSnapshot = computeFeedSnapshot(
                articles = merged,
                config = currentUi.config,
                searchQuery = currentUi.searchQuery,
                quickJournalId = currentUi.quickJournalFilterId,
                quickCategoryId = currentUi.quickCategoryFilterId,
                quickPublicationType = currentUi.quickPublicationTypeFilter,
                onlyWatchlist = currentUi.isWatchlistFilterActive
            )
            val filteredSaved = FeedEngine.filterAndSortSaved(
                articles = currentSaved,
                sortOption = currentUi.config.savedSortOption,
                searchQuery = currentUi.savedSearchQuery,
                notesByArticleId = currentNotes
            )
            Triple(merged, feedSnapshot, filteredSaved)
        } ?: return

        val (merged, feedSnapshot, filteredSaved) = computed
        _rawArticles.value = merged
        _uiState.update {
            it.copy(
                visibleArticles = feedSnapshot.visibleArticles,
                previouslyShownDividerIndex = feedSnapshot.dividerIndex,
                savedArticles = filteredSaved,
                isWatchlistFilterActive = feedSnapshot.effectiveWatchlistFilter,
                watchlistMatchCount = feedSnapshot.watchlistMatchCount,
                totalFetchedCount = merged.size
            )
        }
        if (persistCache) {
            prefs.saveCachedArticles(merged)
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

    private data class FeedSnapshot(
        val visibleArticles: List<Article>,
        val dividerIndex: Int?,
        val effectiveWatchlistFilter: Boolean,
        val watchlistMatchCount: Int
    )

    private fun computeFeedSnapshot(
        articles: List<Article>,
        config: FeedConfig,
        searchQuery: String,
        quickJournalId: String?,
        quickCategoryId: String?,
        quickPublicationType: String?,
        onlyWatchlist: Boolean,
        aiPicks: Map<String, AiPickEntry> = _aiPicks.value
    ): FeedSnapshot {
        val effectiveWatchlistFilter = onlyWatchlist && config.watchlistKeywords.isNotEmpty()
        val baseProcessed = FeedEngine.processFeed(
            articles = articles,
            config = config,
            searchQuery = searchQuery,
            quickJournalId = quickJournalId,
            quickCategoryId = quickCategoryId,
            quickPublicationType = quickPublicationType,
            onlyWatchlistMatches = false,
            aiPicks = aiPicks
        )
        val watchlistMatches = if (config.watchlistKeywords.isEmpty()) {
            0
        } else {
            baseProcessed.count { article ->
                FeedEngine.findMatchedWatchlistKeywords(article, config.watchlistKeywords).isNotEmpty()
            }
        }
        val processed = if (effectiveWatchlistFilter) {
            baseProcessed.filter { article ->
                FeedEngine.findMatchedWatchlistKeywords(article, config.watchlistKeywords).isNotEmpty()
            }
        } else {
            baseProcessed
        }
        val hasAiPickFilter = config.aiPicksEnabled && config.aiPickFilter != AiPickFilter.ALL
        val hasQuickFilter = !quickJournalId.isNullOrBlank() ||
            !quickCategoryId.isNullOrBlank() ||
            !quickPublicationType.isNullOrBlank() ||
            effectiveWatchlistFilter ||
            hasAiPickFilter
        val dividerIndex = if (hasQuickFilter) {
            null
        } else {
            FeedEngine.findPreviouslyShownDividerIndex(
                visibleArticles = processed,
                previouslySeenIds = sessionPreviouslySeenIds,
                sortOption = config.sortOption,
                searchQuery = searchQuery
            )
        }
        return FeedSnapshot(
            visibleArticles = processed,
            dividerIndex = dividerIndex,
            effectiveWatchlistFilter = effectiveWatchlistFilter,
            watchlistMatchCount = watchlistMatches
        )
    }

    private fun applyState(
        config: FeedConfig = _uiState.value.config,
        articles: List<Article> = _rawArticles.value,
        saved: List<Article> = _savedArticles.value,
        savedNotes: Map<String, String> = _savedNotes.value,
        searchQuery: String = _uiState.value.searchQuery,
        savedSearchQuery: String = _uiState.value.savedSearchQuery,
        quickJournalId: String? = _uiState.value.quickJournalFilterId,
        quickCategoryId: String? = _uiState.value.quickCategoryFilterId,
        quickPublicationType: String? = _uiState.value.quickPublicationTypeFilter,
        onlyWatchlist: Boolean = _uiState.value.isWatchlistFilterActive,
        aiPicks: Map<String, AiPickEntry> = _aiPicks.value
    ) {
        val snapshot = computeFeedSnapshot(
            articles = articles,
            config = config,
            searchQuery = searchQuery,
            quickJournalId = quickJournalId,
            quickCategoryId = quickCategoryId,
            quickPublicationType = quickPublicationType,
            onlyWatchlist = onlyWatchlist,
            aiPicks = aiPicks
        )
        val filteredSaved = FeedEngine.filterAndSortSaved(
            articles = saved,
            sortOption = config.savedSortOption,
            searchQuery = savedSearchQuery,
            notesByArticleId = savedNotes,
            aiPicks = aiPicks,
            aiPickFilter = config.aiPickFilter,
            aiPicksEnabled = config.aiPicksEnabled
        )
        _uiState.update {
            it.copy(
                config = config,
                visibleArticles = snapshot.visibleArticles,
                previouslyShownDividerIndex = snapshot.dividerIndex,
                savedArticles = filteredSaved,
                savedArticleNotes = savedNotes,
                totalSavedCount = saved.size,
                savedSearchQuery = savedSearchQuery,
                quickJournalFilterId = quickJournalId,
                quickCategoryFilterId = quickCategoryId,
                quickPublicationTypeFilter = quickPublicationType,
                isWatchlistFilterActive = snapshot.effectiveWatchlistFilter,
                watchlistMatchCount = snapshot.watchlistMatchCount,
                totalFetchedCount = articles.size,
                searchQuery = searchQuery,
                aiPicks = aiPicks,
                aiPicksCount = aiPicks.size
            )
        }
    }

    fun refreshFeed(force: Boolean = true) {
        val currentConfig = _uiState.value.config
        if (force && currentConfig.aiPicksEnabled) {
            refreshAiPicks(force = true)
        }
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

                // Preserve any already-enriched author metrics across progressive waves off the main thread
                val existingRaw = _rawArticles.value
                val currentUi = _uiState.value
                val latestConfig = currentUi.config
                val latestSearch = currentUi.searchQuery
                val (mergedArticles, snapshot) = withContext(Dispatchers.Default) {
                    val existingById = existingRaw.associateBy { it.id }
                    val merged = progress.articles.map { incoming ->
                        mergeArticleMetadata(incoming, existingById[incoming.id])
                    }
                    val snap = computeFeedSnapshot(
                        articles = merged,
                        config = latestConfig,
                        searchQuery = latestSearch,
                        quickJournalId = currentUi.quickJournalFilterId,
                        quickCategoryId = currentUi.quickCategoryFilterId,
                        quickPublicationType = currentUi.quickPublicationTypeFilter,
                        onlyWatchlist = currentUi.isWatchlistFilterActive
                    )
                    merged to snap
                }

                _rawArticles.value = mergedArticles
                lastFetchedSignature = sig
                _uiState.update {
                    it.copy(
                        visibleArticles = snapshot.visibleArticles,
                        previouslyShownDividerIndex = snapshot.dividerIndex,
                        isWatchlistFilterActive = snapshot.effectiveWatchlistFilter,
                        watchlistMatchCount = snapshot.watchlistMatchCount,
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

                val currentUi = _uiState.value
                val latestConfig = currentUi.config
                val latestSearch = currentUi.searchQuery

                if (newlyAddedIds.isNotEmpty()) {
                    _rawArticles.value = mergedArticles
                    lastFetchedSignature = sig

                    val snapshot = computeFeedSnapshot(
                        articles = mergedArticles,
                        config = latestConfig,
                        searchQuery = latestSearch,
                        quickJournalId = currentUi.quickJournalFilterId,
                        quickCategoryId = currentUi.quickCategoryFilterId,
                        quickPublicationType = currentUi.quickPublicationTypeFilter,
                        onlyWatchlist = currentUi.isWatchlistFilterActive
                    )
                    _uiState.update { state ->
                        val nextNewIds = if (isAtTop) emptySet() else state.newArticleIds + newlyAddedIds
                        val nextToken = if (isAtTop) state.pendingScrollToTopToken + 1 else state.pendingScrollToTopToken
                        state.copy(
                            visibleArticles = snapshot.visibleArticles,
                            previouslyShownDividerIndex = snapshot.dividerIndex,
                            isWatchlistFilterActive = snapshot.effectiveWatchlistFilter,
                            watchlistMatchCount = snapshot.watchlistMatchCount,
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

    fun setSavedSortOption(option: SortOption) {
        viewModelScope.launch {
            prefs.updateSavedSortOption(option)
        }
    }

    fun updateSavedSearchQuery(query: String) {
        applyState(savedSearchQuery = query)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefs.updateThemeMode(mode)
        }
    }

    fun toggleQuickJournalFilter(journalId: String) {
        val next = if (_uiState.value.quickJournalFilterId == journalId) null else journalId
        applyState(quickJournalId = next)
    }

    fun toggleQuickCategoryFilter(categoryId: String) {
        val next = if (_uiState.value.quickCategoryFilterId == categoryId) null else categoryId
        applyState(quickCategoryId = next)
    }

    fun toggleQuickPublicationTypeFilter(pubType: String) {
        val normalized = pubType.trim().uppercase()
        if (normalized.isEmpty()) return
        val next = if (_uiState.value.quickPublicationTypeFilter.equals(normalized, ignoreCase = true)) {
            null
        } else {
            normalized
        }
        applyState(quickPublicationType = next)
    }

    fun toggleWatchlistFilter() {
        if (_uiState.value.config.watchlistKeywords.isEmpty()) return
        applyState(onlyWatchlist = !_uiState.value.isWatchlistFilterActive)
    }

    fun activateWatchlistFilter() {
        if (_uiState.value.config.watchlistKeywords.isEmpty()) return
        applyState(onlyWatchlist = true)
    }

    fun setWatchlistNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateWatchlistNotificationsEnabled(enabled)
        }
    }

    fun clearQuickFilters() {
        applyState(
            quickJournalId = null,
            quickCategoryId = null,
            quickPublicationType = null,
            onlyWatchlist = false
        )
    }

    fun addWatchlistKeyword(keyword: String) {
        viewModelScope.launch {
            prefs.addWatchlistKeyword(keyword)
        }
    }

    fun removeWatchlistKeyword(keyword: String) {
        viewModelScope.launch {
            prefs.removeWatchlistKeyword(keyword)
        }
    }

    fun clearWatchlistKeywords() {
        viewModelScope.launch {
            prefs.clearWatchlistKeywords()
        }
    }

    fun updateSavedArticleNote(articleId: String, note: String) {
        viewModelScope.launch {
            prefs.updateSavedArticleNote(articleId, note)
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
        val topIds = ContagiousCatalog.defaultJournals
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

    fun setHideLettersAndEditorials(hide: Boolean) {
        viewModelScope.launch {
            prefs.updateHideLettersAndEditorials(hide)
        }
    }

    fun setAiPickFilter(filter: AiPickFilter) {
        viewModelScope.launch {
            prefs.updateAiPickFilter(filter)
        }
    }

    fun setAiPicksEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateAiPicksEnabled(enabled)
            if (enabled && (_aiPicks.value.isEmpty() || aiPicksClient.isCacheStale(aiPicksFetchedAtMs))) {
                refreshAiPicksInternal(force = false)
            }
        }
    }

    fun setShowAiPickBadges(show: Boolean) {
        viewModelScope.launch {
            prefs.updateShowAiPickBadges(show)
        }
    }

    fun refreshAiPicks(force: Boolean = true) {
        if (!_uiState.value.config.aiPicksEnabled) return
        refreshAiPicksInternal(force = force)
    }

    private fun refreshAiPicksInternal(force: Boolean) {
        if (!force && _aiPicks.value.isNotEmpty() && !aiPicksClient.isCacheStale(aiPicksFetchedAtMs)) {
            return
        }
        if (aiPicksJob?.isActive == true) return
        aiPicksJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingAiPicks = true) }
            try {
                val refreshed = aiPicksClient.fetchAndCache(getApplication())
                if (refreshed != null) {
                    aiPicksFetchedAtMs = refreshed.fetchedAtMs
                    _aiPicks.value = refreshed.envelope.picks
                    _uiState.update {
                        it.copy(
                            aiPicks = refreshed.envelope.picks,
                            aiPicksUpdatedAt = refreshed.envelope.updatedAt.takeIf { ts -> ts.isNotBlank() },
                            aiPicksCount = refreshed.envelope.picks.size
                        )
                    }
                    applyState(aiPicks = refreshed.envelope.picks)
                }
            } finally {
                _uiState.update { it.copy(isRefreshingAiPicks = false) }
            }
        }
    }

    fun openAiPickSheet(article: Article, entry: AiPickEntry) {
        _uiState.update {
            it.copy(
                aiPickSheetArticle = article,
                aiPickSheetEntry = entry
            )
        }
    }

    fun dismissAiPickSheet() {
        _uiState.update {
            it.copy(
                aiPickSheetArticle = null,
                aiPickSheetEntry = null
            )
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

    fun clearAllSavedArticles(): List<Article> {
        val snapshot = _savedArticles.value
        applyState(savedSearchQuery = "")
        viewModelScope.launch {
            prefs.clearAllSavedArticles()
        }
        return snapshot
    }

    fun restoreSavedArticles(articles: List<Article>) {
        viewModelScope.launch {
            prefs.restoreSavedArticles(articles)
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

    private fun authorCacheKey(article: Article): String {
        val s2Id = FeedEngine.extractSemanticScholarAuthorId(article.firstAuthorProfileUrl)
        val orcidId = FeedEngine.extractOrcidId(article.firstAuthorOrcidUrl)
            ?: FeedEngine.extractOrcidId(article.firstAuthorProfileUrl)
        return listOfNotNull(
            s2Id?.let { "s2:$it" },
            orcidId?.let { "orcid:$it" },
            "name:${article.firstAuthor.trim().lowercase()}",
            "art:${article.id}"
        ).joinToString("|")
    }

    fun openAuthorSheet(article: Article) {
        authorProfileJob?.cancel()
        val cacheKey = authorCacheKey(article)
        val cached = authorProfileCache[cacheKey]
        if (cached != null) {
            _uiState.update {
                it.copy(
                    authorSheetArticle = article,
                    authorSheetProfile = cached,
                    isLoadingAuthorProfile = false,
                    authorProfileErrorMessage = null
                )
            }
            return
        }

        val initialProfile = FeedEngine.buildInitialAuthorProfile(article)
        _uiState.update {
            it.copy(
                authorSheetArticle = article,
                authorSheetProfile = initialProfile,
                isLoadingAuthorProfile = true,
                authorProfileErrorMessage = null
            )
        }

        authorProfileJob = viewModelScope.launch {
            val s2AuthorId = FeedEngine.extractSemanticScholarAuthorId(article.firstAuthorProfileUrl)
            val s2Result = if (s2AuthorId != null) {
                authorMetricsClient.fetchAuthorDetails(authorId = s2AuthorId, excludeArticle = article)
            } else {
                null
            }

            val currentHIndex = s2Result?.hIndex ?: initialProfile.hIndex
            val needsCountryFromOpenAlex = initialProfile.countryCode.isNullOrBlank() &&
                s2Result?.countryCode.isNullOrBlank() &&
                CountryFlagColors.detectCountryCode(initialProfile.affiliation ?: s2Result?.affiliation) == null
            val needsOpenAlex = currentHIndex == null ||
                s2Result?.paperCount == null ||
                s2Result?.citationCount == null ||
                needsCountryFromOpenAlex
            val initialOrcidId = FeedEngine.extractOrcidId(initialProfile.orcidUrl ?: s2Result?.orcidUrl)
            val openAlexResult = if (needsOpenAlex) {
                authorMetricsClient.fetchOpenAlexAuthorDetails(article = article, orcidId = initialOrcidId)
            } else {
                null
            }

            val resolvedOrcidUrl = initialProfile.orcidUrl ?: s2Result?.orcidUrl ?: openAlexResult?.orcidUrl
            val orcidId = FeedEngine.extractOrcidId(resolvedOrcidUrl)

            val needEpmcPapers = s2Result == null || s2Result.papers.isEmpty()
            val epmcResult = if (needEpmcPapers) {
                client.fetchAuthorPapers(article = article, orcidId = orcidId)
            } else {
                null
            }

            val papers = when {
                s2Result != null && s2Result.papers.isNotEmpty() -> s2Result.papers
                epmcResult != null -> epmcResult.papers
                else -> emptyList()
            }
            val isNameFallback = when {
                s2Result != null && s2Result.papers.isNotEmpty() -> false
                epmcResult != null -> epmcResult.isNameSearchFallback
                else -> s2AuthorId == null && orcidId == null
            }
            val resolvedHIndex = s2Result?.hIndex ?: openAlexResult?.hIndex ?: initialProfile.hIndex
            val resolvedPaperCount = s2Result?.paperCount
                ?: openAlexResult?.paperCount
                ?: epmcResult?.takeIf { !it.isNameSearchFallback && it.totalCount > 0 }?.totalCount
            val resolvedCitationCount = s2Result?.citationCount ?: openAlexResult?.citationCount

            val errorMessage = if (papers.isEmpty()) {
                epmcResult?.errorMessage ?: s2Result?.errorMessage ?: openAlexResult?.errorMessage
            } else {
                null
            }

            val resolvedAffiliation = initialProfile.affiliation
                ?: s2Result?.affiliation
                ?: openAlexResult?.affiliation
            val resolvedCountryCode = CountryFlagColors.refineCountryCode(
                countryCode = initialProfile.countryCode ?: s2Result?.countryCode ?: openAlexResult?.countryCode,
                affiliation = resolvedAffiliation
            )

            val enrichedProfile = initialProfile.copy(
                countryCode = resolvedCountryCode,
                affiliation = resolvedAffiliation,
                hIndex = resolvedHIndex,
                paperCount = resolvedPaperCount,
                citationCount = resolvedCitationCount,
                semanticScholarUrl = s2Result?.semanticScholarUrl ?: initialProfile.semanticScholarUrl,
                orcidUrl = resolvedOrcidUrl,
                papers = papers,
                isNameSearchFallback = isNameFallback
            )

            if (resolvedCountryCode != article.firstAuthorCountryCode ||
                resolvedAffiliation != article.firstAuthorAffiliation
            ) {
                var feedUpdated = false
                val updatedRaw = _rawArticles.value.map { item ->
                    if (item.id == article.id) {
                        val nextAff = item.firstAuthorAffiliation ?: resolvedAffiliation
                        val nextCc = CountryFlagColors.refineCountryCode(
                            countryCode = item.firstAuthorCountryCode ?: resolvedCountryCode,
                            affiliation = nextAff
                        )
                        if (nextAff != item.firstAuthorAffiliation || nextCc != item.firstAuthorCountryCode) {
                            feedUpdated = true
                            item.copy(firstAuthorAffiliation = nextAff, firstAuthorCountryCode = nextCc)
                        } else {
                            item
                        }
                    } else {
                        item
                    }
                }
                if (feedUpdated) {
                    _rawArticles.value = updatedRaw
                    applyState(
                        config = _uiState.value.config,
                        articles = updatedRaw,
                        saved = _savedArticles.value,
                        savedNotes = _savedNotes.value
                    )
                }
            }

            val hasAnyMetric = resolvedHIndex != null || resolvedPaperCount != null || resolvedCitationCount != null
            val hadMetricsTransientError = !hasAnyMetric &&
                (s2Result?.errorMessage != null || openAlexResult?.errorMessage != null)
            if (errorMessage == null && !hadMetricsTransientError) {
                authorProfileCache[cacheKey] = enrichedProfile
            }

            _uiState.update { state ->
                if (state.authorSheetArticle?.id != article.id) return@update state
                state.copy(
                    authorSheetProfile = enrichedProfile,
                    isLoadingAuthorProfile = false,
                    authorProfileErrorMessage = errorMessage
                )
            }
        }
    }

    fun retryAuthorSheet() {
        val article = _uiState.value.authorSheetArticle ?: return
        authorProfileCache.remove(authorCacheKey(article))
        openAuthorSheet(article)
    }

    fun dismissAuthorSheet() {
        authorProfileJob?.cancel()
        _uiState.update {
            it.copy(
                authorSheetArticle = null,
                authorSheetProfile = null,
                isLoadingAuthorProfile = false,
                authorProfileErrorMessage = null
            )
        }
    }
}
