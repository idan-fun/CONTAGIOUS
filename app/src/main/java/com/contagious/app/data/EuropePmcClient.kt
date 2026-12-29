package com.contagious.app.data

import com.contagious.app.model.Article
import com.contagious.app.model.AuthorPaper
import com.contagious.app.model.CitingArticle
import com.contagious.app.model.ContagiousCatalog
import com.contagious.app.model.FeedConfig
import com.contagious.app.model.ScientificJournal
import com.contagious.app.ui.components.CountryFlagColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

data class FetchFeedResult(
    val articles: List<Article>,
    val isOfflineSample: Boolean,
    val errorMessage: String? = null
)

data class FetchFeedProgress(
    val articles: List<Article>,
    val isOfflineSample: Boolean,
    val isLoadingMore: Boolean,
    val totalHits: Int = 0,
    val errorMessage: String? = null
)

data class CitationsResult(
    val citations: List<CitingArticle>,
    val totalCount: Int = citations.size,
    val errorMessage: String? = null
)

data class AuthorPapersResult(
    val papers: List<AuthorPaper>,
    val totalCount: Int = papers.size,
    val isNameSearchFallback: Boolean = false,
    val errorMessage: String? = null
)

class EuropePmcClient(
    private val baseUrl: String = "https://www.ebi.ac.uk/europepmc/webservices/rest/search",
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val MULTI_SPACE_REGEX = Regex("\\s+")
        private const val GENERAL_ID_SCOPE =
            "(infection OR infectious OR virus OR viral OR bacteria OR bacterial OR pathogen OR " +
                "vaccine OR antimicrobial OR antibiotic OR sepsis OR outbreak OR pandemic OR " +
                "tuberculosis OR malaria OR HIV OR influenza OR dengue OR fungal OR mpox)"
    }

    suspend fun fetchRecentArticles(
        config: FeedConfig,
        today: LocalDate = LocalDate.now()
    ): FetchFeedResult = withContext(Dispatchers.IO) {
        val journalsToQuery = ContagiousCatalog.journals.filter {
            config.selectedJournalIds.isEmpty() || it.id in config.selectedJournalIds
        }
        if (journalsToQuery.isEmpty()) {
            return@withContext FetchFeedResult(emptyList(), isOfflineSample = false)
        }

        val maxDays = config.maxDaysToKeep.coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
        val fromDate = today.minusDays(maxDays.toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val toDate = today.format(DateTimeFormatter.ISO_LOCAL_DATE)

        val dedicatedJournals = journalsToQuery.filter { !it.isGeneralMedicine }
        val generalJournals = journalsToQuery.filter { it.isGeneralMedicine }

        val categoryClause = buildCategoryClause(config.selectedCategoryIds)
        val queries = mutableListOf<Pair<String, Int>>()

        val maxPagesPerQuery = when {
            maxDays <= 30 -> 2
            maxDays <= 90 -> 3
            else -> 5
        }
        val pageSize = 100

        if (dedicatedJournals.isNotEmpty()) {
            // Smaller batches reduce starvation of lower-volume journals inside each query
            dedicatedJournals.chunked(3).forEach { batch ->
                val issnClause = buildIssnClause(batch)
                val q = buildString {
                    append(issnClause)
                    append(" AND FIRST_PDATE:[$fromDate TO $toDate]")
                    if (categoryClause != null) {
                        append(" AND ").append(categoryClause)
                    }
                }
                queries.add(q to pageSize)
            }
        }

        if (generalJournals.isNotEmpty()) {
            val issnClause = buildIssnClause(generalJournals)
            val topicClause = categoryClause ?: GENERAL_ID_SCOPE
            val q = "$issnClause AND $topicClause AND FIRST_PDATE:[$fromDate TO $toDate]"
            queries.add(q to pageSize)
        }

        val fetchedArticles = mutableListOf<Article>()
        var lastError: String? = null
        var anySuccess = false

        coroutineScope {
            val tasks = queries.map { (query, pageSize) ->
                async {
                    runCatching { executeSearchAllPages(query, pageSize, maxPagesPerQuery) }
                }
            }
            tasks.awaitAll().forEach { result ->
                result.onSuccess { list ->
                    anySuccess = true
                    fetchedArticles.addAll(list)
                }.onFailure { err ->
                    lastError = err.message ?: "Network error"
                }
            }
        }

        if (!anySuccess) {
            return@withContext FetchFeedResult(
                articles = OfflineSampleData.buildSampleArticles(today),
                isOfflineSample = true,
                errorMessage = lastError ?: "Unable to reach Europe PMC"
            )
        }

        val deduplicated = fetchedArticles
            .distinctBy { it.id }

        FetchFeedResult(
            articles = deduplicated,
            isOfflineSample = false,
            errorMessage = null
        )
    }

    fun fetchArticlesProgressively(
        config: FeedConfig,
        today: LocalDate = LocalDate.now()
    ): Flow<FetchFeedProgress> = flow {
        val journalsToQuery = ContagiousCatalog.journals.filter {
            config.selectedJournalIds.isEmpty() || it.id in config.selectedJournalIds
        }
        if (journalsToQuery.isEmpty()) {
            emit(FetchFeedProgress(emptyList(), isOfflineSample = false, isLoadingMore = false, totalHits = 0))
            return@flow
        }

        val maxDays = config.maxDaysToKeep.coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
        val dedicatedJournals = journalsToQuery.filter { !it.isGeneralMedicine }
        val generalJournals = journalsToQuery.filter { it.isGeneralMedicine }
        val categoryClause = buildCategoryClause(config.selectedCategoryIds)

        // Split [today - maxDays, today] into 14-day slices (newest first)
        // so 7-30 day queries complete in 1-3 fast slices without starving smaller journals.
        val sliceDays = 14L
        val slices = mutableListOf<Pair<String, String>>()
        var sliceEnd = today
        val earliest = today.minusDays(maxDays.toLong())
        while (!sliceEnd.isBefore(earliest)) {
            val sliceStart = sliceEnd.minusDays(sliceDays - 1L).let { if (it.isBefore(earliest)) earliest else it }
            slices.add(
                sliceStart.format(DateTimeFormatter.ISO_LOCAL_DATE) to
                    sliceEnd.format(DateTimeFormatter.ISO_LOCAL_DATE)
            )
            sliceEnd = sliceStart.minusDays(1L)
        }

        val pageSize = 100
        val maxPagesPerSlice = 5
        val accumulated = LinkedHashMap<String, Article>()
        var totalEstimatedHits = 0
        var anySuccess = false
        var lastError: String? = null

        for ((sliceIdx, slice) in slices.withIndex()) {
            val (fromDate, toDate) = slice
            val queries = mutableListOf<String>()
            if (dedicatedJournals.isNotEmpty()) {
                dedicatedJournals.chunked(4).forEach { batch ->
                    val issnClause = buildIssnClause(batch)
                    val q = buildString {
                        append(issnClause)
                        append(" AND FIRST_PDATE:[$fromDate TO $toDate]")
                        if (categoryClause != null) append(" AND ").append(categoryClause)
                    }
                    queries.add(q)
                }
            }
            if (generalJournals.isNotEmpty()) {
                val issnClause = buildIssnClause(generalJournals)
                val topicClause = categoryClause ?: GENERAL_ID_SCOPE
                queries.add("$issnClause AND $topicClause AND FIRST_PDATE:[$fromDate TO $toDate]")
            }

            val activeCursors = queries.associateWith { "*" }.toMutableMap()
            var pageWave = 0

            while (activeCursors.isNotEmpty() && pageWave < maxPagesPerSlice) {
                currentCoroutineContext().ensureActive()
                val currentBatch = activeCursors.entries.map { it.key to it.value }
                val nextCursors = LinkedHashMap<String, String>()

                val results = coroutineScope {
                    currentBatch.map { (query, cursor) ->
                        async(Dispatchers.IO) {
                            Triple(query, cursor, runCatching { executeSearchPage(query, pageSize, cursor) })
                        }
                    }.awaitAll()
                }

                results.forEach { (query, usedCursor, result) ->
                    result.onSuccess { page ->
                        anySuccess = true
                        if (pageWave == 0) {
                            totalEstimatedHits += page.hitCount
                        }
                        page.articles.forEach { article ->
                            accumulated.putIfAbsent(article.id, article)
                        }
                        val next = page.nextCursorMark?.trim()
                        if (page.articles.isNotEmpty() && !next.isNullOrEmpty() && next != usedCursor) {
                            nextCursors[query] = next
                        }
                    }.onFailure { err ->
                        lastError = err.message ?: "Network error"
                    }
                }

                activeCursors.clear()
                activeCursors.putAll(nextCursors)
                pageWave++

                if (!anySuccess && sliceIdx == 0 && pageWave == 1) {
                    emit(
                        FetchFeedProgress(
                            articles = OfflineSampleData.buildSampleArticles(today),
                            isOfflineSample = true,
                            isLoadingMore = false,
                            totalHits = 0,
                            errorMessage = lastError ?: "Unable to reach Europe PMC"
                        )
                    )
                    return@flow
                }

                val hasMoreInSlice = activeCursors.isNotEmpty() && pageWave < maxPagesPerSlice
                val hasMoreSlices = sliceIdx < slices.lastIndex
                val sortedSoFar = accumulated.values.sortedWith(
                    compareByDescending<Article> { it.publishedDateIso }
                        .thenByDescending { it.impactFactor }
                        .thenBy { it.title }
                )
                emit(
                    FetchFeedProgress(
                        articles = sortedSoFar,
                        isOfflineSample = false,
                        isLoadingMore = hasMoreInSlice || hasMoreSlices,
                        totalHits = maxOf(totalEstimatedHits, sortedSoFar.size),
                        errorMessage = null
                    )
                )
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun searchArticles(
        searchText: String,
        config: FeedConfig,
        today: LocalDate = LocalDate.now()
    ): FetchFeedResult = withContext(Dispatchers.IO) {
        val cleaned = searchText.trim().replace("\"", "")
        if (cleaned.length < 2) {
            return@withContext FetchFeedResult(emptyList(), isOfflineSample = false)
        }
        val journalsToQuery = ContagiousCatalog.journals.filter {
            config.selectedJournalIds.isEmpty() || it.id in config.selectedJournalIds
        }
        if (journalsToQuery.isEmpty()) {
            return@withContext FetchFeedResult(emptyList(), isOfflineSample = false)
        }

        val maxDays = config.maxDaysToKeep.coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
        val fromDate = today.minusDays(maxDays.toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val toDate = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val issnClause = buildIssnClause(journalsToQuery)
        val categoryClause = buildCategoryClause(config.selectedCategoryIds)
        val termClause = "(AUTH:\"$cleaned\" OR TITLE:\"$cleaned\" OR ABSTRACT:\"$cleaned\")"

        val q = buildString {
            append(issnClause)
            append(" AND ").append(termClause)
            append(" AND FIRST_PDATE:[$fromDate TO $toDate]")
            if (categoryClause != null) append(" AND ").append(categoryClause)
        }

        val result = runCatching { executeSearchAllPages(q, pageSize = 100, maxPages = 3) }
        result.fold(
            onSuccess = { articles ->
                FetchFeedResult(articles.distinctBy { it.id }, isOfflineSample = false)
            },
            onFailure = { err ->
                FetchFeedResult(emptyList(), isOfflineSample = false, errorMessage = err.message)
            }
        )
    }

    suspend fun fetchCitations(
        article: Article,
        pageSize: Int = 25
    ): CitationsResult = withContext(Dispatchers.IO) {
        val (source, extId) = when {
            !article.pmid.isNullOrBlank() -> "MED" to article.pmid.trim()
            !article.pmcid.isNullOrBlank() -> "PMC" to article.pmcid.trim().uppercase()
            else -> return@withContext CitationsResult(
                citations = emptyList(),
                totalCount = article.citedByCount,
                errorMessage = "No PubMed or PMC ID available to look up citing articles."
            )
        }
        val restBase = baseUrl.removeSuffix("/search").trimEnd('/')
        val url = restBase.toHttpUrl().newBuilder()
            .addPathSegment(source)
            .addPathSegment(extId)
            .addPathSegment("citations")
            .addQueryParameter("format", "json")
            .addQueryParameter("page", "1")
            .addQueryParameter("pageSize", pageSize.coerceIn(1, 100).toString())
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "CONTAGIOUS-Android/1.1 (Infectious Diseases Research Feed)")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Europe PMC HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                parseCitationsJson(body)
            }
        }.getOrElse { err ->
            CitationsResult(
                citations = emptyList(),
                totalCount = article.citedByCount,
                errorMessage = err.message ?: "Unable to load citing articles"
            )
        }
    }

    internal fun parseCitationsJson(jsonText: String): CitationsResult {
        if (jsonText.isBlank()) return CitationsResult(emptyList(), 0)
        val parsed = json.decodeFromString<EpmcCitationsResponse>(jsonText)
        val items = parsed.citationList?.citation.orEmpty().mapNotNull { dto ->
            val title = cleanMarkup(dto.title).replace('\n', ' ').trim().trimEnd('.')
            if (title.isBlank()) return@mapNotNull null
            val source = dto.source?.trim()?.takeIf { it.isNotEmpty() } ?: "MED"
            val id = dto.id?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val url = if (source.equals("MED", ignoreCase = true)) {
                "https://pubmed.ncbi.nlm.nih.gov/$id/"
            } else {
                "https://europepmc.org/article/$source/$id"
            }
            CitingArticle(
                id = "${source}_$id",
                title = title,
                authors = dto.authorString?.trim()?.trimEnd('.')?.ifBlank { "Authors unavailable" }
                    ?: "Authors unavailable",
                journal = dto.journalAbbreviation?.trim()?.ifBlank { "Published article" }
                    ?: "Published article",
                pubYear = dto.pubYear?.content?.trim().orEmpty(),
                citedByCount = (dto.citedByCount ?: 0).coerceAtLeast(0),
                url = url
            )
        }.sortedWith(
            compareByDescending<CitingArticle> { it.pubYear }
                .thenByDescending { it.citedByCount }
                .thenBy { it.title }
        )
        return CitationsResult(
            citations = items,
            totalCount = maxOf(parsed.hitCount, items.size)
        )
    }

    /**
     * Fetches recent publications for [article]'s first author from Europe PMC.
     * Uses exact `AUTHORID:"<orcid>"` matching when [orcidId] is available, falling back to
     * `AUTH:"<name>"` name matching otherwise.
     */
    suspend fun fetchAuthorPapers(
        article: Article,
        orcidId: String? = null,
        pageSize: Int = 15
    ): AuthorPapersResult = withContext(Dispatchers.IO) {
        val cleanOrcid = orcidId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanName = article.firstAuthor.trim().replace("\"", "")
        if (cleanOrcid == null && (cleanName.isBlank() || cleanName.equals("Research Consortium", ignoreCase = true))) {
            return@withContext AuthorPapersResult(
                papers = emptyList(),
                totalCount = 0,
                isNameSearchFallback = true
            )
        }
        val query = if (cleanOrcid != null) {
            "AUTHORID:\"$cleanOrcid\""
        } else {
            "AUTH:\"$cleanName\""
        }
        val isNameFallback = cleanOrcid == null
        val url = baseUrl.toHttpUrl().newBuilder()
            .addQueryParameter("query", query)
            .addQueryParameter("resultType", "lite")
            .addQueryParameter("pageSize", (pageSize + 1).coerceIn(1, 50).toString())
            .addQueryParameter("format", "json")
            .addQueryParameter("sort", "P_PDATE_D desc")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "CONTAGIOUS-Android/1.1 (Infectious Diseases Research Feed)")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Europe PMC HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                parseAuthorPapersJson(
                    jsonText = body,
                    excludeArticle = article,
                    isNameSearchFallback = isNameFallback,
                    maxPapers = pageSize
                )
            }
        }.getOrElse { err ->
            AuthorPapersResult(
                papers = emptyList(),
                totalCount = 0,
                isNameSearchFallback = isNameFallback,
                errorMessage = err.message ?: "Unable to load publications"
            )
        }
    }

    internal fun parseAuthorPapersJson(
        jsonText: String,
        excludeArticle: Article? = null,
        isNameSearchFallback: Boolean = false,
        maxPapers: Int = 15
    ): AuthorPapersResult {
        if (jsonText.isBlank()) {
            return AuthorPapersResult(emptyList(), 0, isNameSearchFallback)
        }
        val parsed = json.decodeFromString<EpmcSearchResponse>(jsonText)
        val excludeDoi = excludeArticle?.doi?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val excludePmid = excludeArticle?.pmid?.trim()?.takeIf { it.isNotEmpty() }
        val excludeTitle = excludeArticle?.title?.trim()?.lowercase()?.trimEnd('.')?.takeIf { it.isNotEmpty() }

        val papers = parsed.resultList?.result.orEmpty().mapNotNull { item ->
            val title = cleanMarkup(item.title).replace('\n', ' ').trim().trimEnd('.')
            if (title.isBlank()) return@mapNotNull null
            val itemDoi = item.doi?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            val itemPmid = item.pmid?.trim()?.takeIf { it.isNotEmpty() }
            if ((excludeDoi != null && itemDoi == excludeDoi) ||
                (excludePmid != null && itemPmid == excludePmid) ||
                (excludeTitle != null && title.lowercase() == excludeTitle)
            ) {
                return@mapNotNull null
            }
            val url = resolveFullTextUrl(item) ?: return@mapNotNull null
            val id = itemDoi ?: itemPmid ?: item.id?.trim()?.takeIf { it.isNotEmpty() } ?: title.hashCode().toString()
            val journal = item.journalInfo?.journal?.title?.trim()?.takeIf { it.isNotEmpty() }
                ?: item.journalTitle?.trim()?.takeIf { it.isNotEmpty() }
                ?: "Published article"
            AuthorPaper(
                id = id,
                title = title,
                journal = journal,
                pubYear = item.pubYear?.trim().orEmpty(),
                citedByCount = (item.citedByCount ?: 0).coerceAtLeast(0),
                url = url
            )
        }.take(maxPapers)

        return AuthorPapersResult(
            papers = papers,
            totalCount = maxOf(parsed.hitCount, papers.size),
            isNameSearchFallback = isNameSearchFallback
        )
    }

    private fun buildIssnClause(journals: List<ScientificJournal>): String {
        val issns = journals.flatMap { listOf(it.issn, it.eIssn) }.distinct()
        return "(" + issns.joinToString(" OR ") { "ISSN:\"$it\"" } + ")"
    }

    private fun buildCategoryClause(selectedCategoryIds: Set<String>): String? {
        if (selectedCategoryIds.isEmpty() || selectedCategoryIds.size >= ContagiousCatalog.categories.size) {
            return null
        }
        val terms = ContagiousCatalog.categories
            .filter { it.id in selectedCategoryIds }
            .flatMap { it.queryTerms }
            .distinct()
        if (terms.isEmpty()) return null
        return "(" + terms.joinToString(" OR ") { term ->
            if (term.contains(" ")) "\"$term\"" else term
        } + ")"
    }

    private data class EpmcSearchPage(
        val articles: List<Article>,
        val nextCursorMark: String?,
        val hitCount: Int = 0
    )

    private fun executeSearchAllPages(
        query: String,
        pageSize: Int,
        maxPages: Int
    ): List<Article> {
        val collected = mutableListOf<Article>()
        var cursorMark = "*"
        var pageIndex = 0

        while (pageIndex < maxPages) {
            val page = executeSearchPage(query, pageSize, cursorMark)
            collected.addAll(page.articles)
            pageIndex++

            val nextCursor = page.nextCursorMark?.trim()
            if (page.articles.isEmpty() || nextCursor.isNullOrEmpty() || nextCursor == cursorMark) {
                break
            }
            cursorMark = nextCursor
        }
        return collected
    }

    private fun executeSearchPage(
        query: String,
        pageSize: Int,
        cursorMark: String
    ): EpmcSearchPage {
        val url = baseUrl.toHttpUrl().newBuilder()
            .addQueryParameter("query", query)
            .addQueryParameter("resultType", "core")
            .addQueryParameter("pageSize", pageSize.toString())
            .addQueryParameter("cursorMark", cursorMark)
            .addQueryParameter("format", "json")
            .addQueryParameter("sort", "P_PDATE_D desc")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "CONTAGIOUS-Android/1.0 (Infectious Diseases Research Feed)")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Europe PMC HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            return parseResponsePage(body)
        }
    }

    internal fun parseResponseJson(jsonText: String): List<Article> =
        parseResponsePage(jsonText).articles

    private fun parseResponsePage(jsonText: String): EpmcSearchPage {
        val parsed = json.decodeFromString<EpmcSearchResponse>(jsonText)
        val rawResults = parsed.resultList?.result.orEmpty()
        return EpmcSearchPage(
            articles = rawResults.mapNotNull { item -> mapToArticle(item) },
            nextCursorMark = parsed.nextCursorMark,
            hitCount = parsed.hitCount
        )
    }

    private fun mapToArticle(item: EpmcArticleDto): Article? {
        val cleanTitle = cleanMarkup(item.title).replace('\n', ' ').trim().trimEnd('.')
        if (cleanTitle.isBlank()) return null

        val journalDto = item.journalInfo?.journal
        val matchedJournal = ContagiousCatalog.matchJournal(
            issnRaw = journalDto?.issn ?: item.journalIssn,
            eIssnRaw = journalDto?.essn,
            titleRaw = journalDto?.title ?: item.journalTitle
        ) ?: return null

        val firstAuthor = extractFirstAuthor(item)
        val firstAuthorDto = item.authorList?.author?.firstOrNull()
        val firstAuthorOrcidUrl = extractAuthorOrcidUrl(firstAuthorDto)
        val firstAuthorAffiliation = extractAuthorAffiliation(
            author = firstAuthorDto,
            fallbackAffiliation = item.affiliation
        )
        val firstAuthorCountryCode = CountryFlagColors.detectCountryCode(firstAuthorAffiliation)
        val citedByCount = (item.citedByCount ?: 0).coerceAtLeast(0)
        val publicationType = extractEvidencePublicationType(item, cleanTitle)
        val rawAbstract = cleanMarkup(item.abstractText)
        if (rawAbstract.isBlank() && isNonSubstantiveCorrection(item, cleanTitle)) return null
        val description = rawAbstract

        val fullTextUrl = resolveFullTextUrl(item) ?: return null
        val pubDate = normalizeDate(item.firstPublicationDate, item.pubYear)
        val keywords = extractKeywords(item)
        val categoryContext = rawAbstract.ifBlank { keywords.joinToString(" ") }
        val categories = ContagiousCatalog.classifyCategories(cleanTitle, categoryContext)
        val stableId = item.doi?.lowercase()?.trim()?.takeIf { it.isNotEmpty() }
            ?: item.pmid?.takeIf { it.isNotEmpty() }
            ?: item.id?.takeIf { it.isNotEmpty() }
            ?: "${matchedJournal.id}_${cleanTitle.hashCode()}"

        val isOa = item.isOpenAccess.equals("Y", ignoreCase = true) ||
            !item.pmcid.isNullOrBlank() ||
            matchedJournal.isOpenAccess

        return Article(
            id = stableId,
            title = cleanTitle,
            description = description,
            fullTextUrl = fullTextUrl,
            firstAuthor = firstAuthor,
            journalId = matchedJournal.id,
            journalName = matchedJournal.name,
            impactFactor = matchedJournal.impactFactor,
            publishedDateIso = pubDate,
            categoryIds = categories,
            doi = item.doi,
            pmid = item.pmid,
            pmcid = item.pmcid?.trim()?.takeIf { it.isNotEmpty() },
            isOpenAccess = isOa,
            firstAuthorProfileUrl = firstAuthorOrcidUrl,
            firstAuthorOrcidUrl = firstAuthorOrcidUrl,
            firstAuthorCountryCode = firstAuthorCountryCode,
            firstAuthorAffiliation = firstAuthorAffiliation,
            citedByCount = citedByCount,
            publicationType = publicationType,
            keywords = keywords
        )
    }

    private fun extractKeywords(item: EpmcArticleDto): List<String> {
        val raw = item.keywordList?.keyword.orEmpty()
        if (raw.isEmpty()) return emptyList()
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        for (kw in raw) {
            val cleaned = cleanMarkup(kw).replace('\n', ' ').trim().trimEnd('.', ';', ',')
            if (cleaned.length < 2) continue
            if (seen.add(cleaned.lowercase())) {
                result.add(cleaned)
            }
        }
        return result
    }

    private fun isNonSubstantiveCorrection(item: EpmcArticleDto, cleanTitle: String): Boolean {
        val types = item.pubTypeList?.pubType.orEmpty().map { it.trim().lowercase() }
        if (types.any {
                it.contains("erratum") ||
                    it.contains("correction") ||
                    it.contains("corrigendum") ||
                    it.contains("corrected and republished")
            }
        ) {
            return true
        }
        val lowerTitle = cleanTitle.trim().lowercase()
        return lowerTitle.startsWith("correction to:") ||
            lowerTitle.startsWith("correction:") ||
            lowerTitle.startsWith("erratum for ") ||
            lowerTitle.startsWith("erratum:") ||
            lowerTitle.startsWith("publisher correction:") ||
            lowerTitle.startsWith("author correction:") ||
            lowerTitle.startsWith("corrigendum to ") ||
            lowerTitle.startsWith("corrigendum:") ||
            lowerTitle == "department of error"
    }

    private fun extractEvidencePublicationType(item: EpmcArticleDto, cleanTitle: String): String {
        val types = item.pubTypeList?.pubType.orEmpty()
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        val fromPubTypes = when {
            types.isEmpty() -> "ARTICLE"
            types.any { it.contains("meta-analysis") } -> "META"
            types.any { it.contains("systematic review") } -> "SYS REV"
            types.any { it.contains("randomized controlled trial") } -> "RCT"
            types.any { it.contains("guideline") || it.contains("consensus") } -> "GUIDE"
            types.any { it.contains("clinical trial") || it.contains("multicenter study") } -> "TRIAL"
            types.any { it.contains("observational study") || it.contains("cohort") } -> "OBS STUDY"
            types.any { it.contains("comparative study") } -> "COMP STUDY"
            types.any { it.contains("evaluation study") || it.contains("validation study") } -> "EVAL"
            types.any { it == "review" || it.endsWith(" review") } -> "REVIEW"
            types.any { it.contains("case report") } -> "CASE"
            types.any {
                it.contains("research letter") ||
                    it.contains("brief report") ||
                    it.contains("short communication") ||
                    it.contains("dispatch")
            } -> "BRIEF"
            types.any { it == "editorial" } -> "EDITORIAL"
            types.any { it == "news" } -> "NEWS"
            types.any { it == "letter" || it == "comment" || it.contains("correspondence") } -> "LETTER"
            types.any { it.contains("erratum") || it.contains("correction") || it.contains("corrigendum") } -> "ERRATUM"
            types.any { it.contains("retraction") || it.contains("retracted") } -> "RETRACTION"
            types.any { it.contains("preprint") } -> "PREPRINT"
            types.any {
                it == "journal article" ||
                    it == "research-article" ||
                    it == "research article" ||
                    it == "original article" ||
                    it == "clinical study" ||
                    it == "article"
            } -> "ARTICLE"
            else -> "ARTICLE"
        }
        if (fromPubTypes != "ARTICLE") return fromPubTypes

        val lowerTitle = cleanTitle.trim().lowercase()
        return when {
            lowerTitle.startsWith("reply to ") ||
                lowerTitle.startsWith("response to ") ||
                lowerTitle.startsWith("re: ") ||
                lowerTitle.startsWith("comment on:") ||
                lowerTitle.startsWith("comment on ") ||
                lowerTitle.startsWith("letter to the editor") -> "LETTER"
            lowerTitle.startsWith("editorial:") ||
                lowerTitle.startsWith("editorial commentary:") -> "EDITORIAL"
            else -> "ARTICLE"
        }
    }

    private fun extractAuthorName(author: EpmcAuthorDto?): String? {
        if (author == null) return null
        val combined = listOfNotNull(
            author.firstName?.trim()?.takeIf { it.isNotEmpty() },
            author.lastName?.trim()?.takeIf { it.isNotEmpty() }
        ).joinToString(" ")
        if (combined.isNotBlank()) return combined
        if (!author.fullName.isNullOrBlank()) return author.fullName.trim()
        if (!author.collectiveName.isNullOrBlank()) return author.collectiveName.trim()
        return null
    }

    private fun extractFirstAuthor(item: EpmcArticleDto): String {
        extractAuthorName(item.authorList?.author?.firstOrNull())?.let { return it }
        val fromString = item.authorString?.split(",")?.firstOrNull()?.trim()?.trimEnd('.')
        return if (!fromString.isNullOrBlank()) fromString else "Research Consortium"
    }

    private fun extractAuthorAffiliation(author: EpmcAuthorDto?, fallbackAffiliation: String?): String? {
        val rawAffiliation = author?.authorAffiliationDetailsList?.authorAffiliation?.firstOrNull()?.affiliation
            ?.takeIf { it.isNotBlank() }
            ?: author?.affiliation?.takeIf { it.isNotBlank() }
            ?: fallbackAffiliation?.takeIf { it.isNotBlank() }
            ?: return null
        return cleanMarkup(rawAffiliation)
            .replace('\n', ' ')
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .trimEnd('.')
            .takeIf { it.isNotEmpty() }
    }

    private fun extractAuthorOrcidUrl(author: EpmcAuthorDto?): String? {
        val authorId = author?.authorId ?: return null
        if (!authorId.type.equals("ORCID", ignoreCase = true)) return null
        val value = authorId.value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return if (value.startsWith("http", ignoreCase = true)) value else "https://orcid.org/$value"
    }

    private fun resolveFullTextUrl(item: EpmcArticleDto): String? {
        val urls = item.fullTextUrlList?.fullTextUrl.orEmpty()
        // Prefer free/open-access HTML full text first, then DOI link, then any valid URL
        val oaHtml = urls.firstOrNull {
            it.availabilityCode.equals("OA", ignoreCase = true) &&
                it.documentStyle.equals("html", ignoreCase = true) &&
                !it.url.isNullOrBlank()
        }?.url
        if (!oaHtml.isNullOrBlank()) return oaHtml

        val anyOa = urls.firstOrNull {
            it.availabilityCode.equals("OA", ignoreCase = true) && !it.url.isNullOrBlank()
        }?.url
        if (!anyOa.isNullOrBlank()) return anyOa

        if (!item.doi.isNullOrBlank()) {
            return "https://doi.org/${item.doi.trim()}"
        }

        val firstUrl = urls.firstOrNull { !it.url.isNullOrBlank() }?.url
        if (!firstUrl.isNullOrBlank()) return firstUrl

        if (!item.pmcid.isNullOrBlank()) {
            return "https://europepmc.org/article/PMC/${item.pmcid.trim()}"
        }
        if (!item.pmid.isNullOrBlank()) {
            return "https://pubmed.ncbi.nlm.nih.gov/${item.pmid.trim()}/"
        }
        return null
    }

    private fun normalizeDate(firstPublicationDate: String?, pubYear: String?): String {
        val trimmed = firstPublicationDate?.trim().orEmpty()
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) {
            return trimmed
        }
        val year = pubYear?.trim()?.takeIf { Regex("^\\d{4}$").matches(it) }
            ?: LocalDate.now().year.toString()
        return "$year-01-01"
    }

    internal fun cleanMarkup(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("</?(?:i|b|em|strong|sup|sub|u|span)\\b[^>]*>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("</?(?:h[1-6]|p|div|br\\s*/?)>", RegexOption.IGNORE_CASE), "\n")
            .replace(HTML_TAG_REGEX, " ")
            .replace(Regex("</?(?:i|b|em|strong|sup|sub|u|span)\\b[^>]*>", RegexOption.IGNORE_CASE), "")
            .lines()
            .map { it.replace(MULTI_SPACE_REGEX, " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
}

@Serializable
private data class EpmcSearchResponse(
    val hitCount: Int = 0,
    val nextCursorMark: String? = null,
    val resultList: EpmcResultList? = null
)

@Serializable
private data class EpmcResultList(
    val result: List<EpmcArticleDto> = emptyList()
)

@Serializable
private data class EpmcArticleDto(
    val id: String? = null,
    val pmid: String? = null,
    val pmcid: String? = null,
    val doi: String? = null,
    val title: String? = null,
    val abstractText: String? = null,
    val authorString: String? = null,
    val authorList: EpmcAuthorList? = null,
    val affiliation: String? = null,
    val firstPublicationDate: String? = null,
    val pubYear: String? = null,
    val isOpenAccess: String? = null,
    val journalTitle: String? = null,
    val journalIssn: String? = null,
    val journalInfo: EpmcJournalInfo? = null,
    val fullTextUrlList: EpmcFullTextUrlList? = null,
    val citedByCount: Int? = null,
    val pubTypeList: EpmcPubTypeList? = null,
    val keywordList: EpmcKeywordList? = null
)

@Serializable
private data class EpmcPubTypeList(
    val pubType: List<String> = emptyList()
)

@Serializable
private data class EpmcKeywordList(
    val keyword: List<String> = emptyList()
)

@Serializable
private data class EpmcAuthorList(
    val author: List<EpmcAuthorDto> = emptyList()
)

@Serializable
private data class EpmcAuthorDto(
    val fullName: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val collectiveName: String? = null,
    val authorId: EpmcAuthorIdDto? = null,
    val affiliation: String? = null,
    val authorAffiliationDetailsList: EpmcAffiliationList? = null
)

@Serializable
private data class EpmcAffiliationList(
    val authorAffiliation: List<EpmcAffiliationDto> = emptyList()
)

@Serializable
private data class EpmcAffiliationDto(
    val affiliation: String? = null
)

@Serializable
private data class EpmcAuthorIdDto(
    val type: String? = null,
    val value: String? = null
)

@Serializable
private data class EpmcJournalInfo(
    val journal: EpmcJournalDto? = null
)

@Serializable
private data class EpmcJournalDto(
    val title: String? = null,
    val issn: String? = null,
    val essn: String? = null
)

@Serializable
private data class EpmcFullTextUrlList(
    val fullTextUrl: List<EpmcFullTextUrlDto> = emptyList()
)

@Serializable
private data class EpmcFullTextUrlDto(
    val availabilityCode: String? = null,
    val documentStyle: String? = null,
    val url: String? = null
)

@Serializable
private data class EpmcCitationsResponse(
    val hitCount: Int = 0,
    val citationList: EpmcCitationList? = null
)

@Serializable
private data class EpmcCitationList(
    val citation: List<EpmcCitationDto> = emptyList()
)

@Serializable
private data class EpmcCitationDto(
    val source: String? = null,
    val id: String? = null,
    val title: String? = null,
    val authorString: String? = null,
    val journalAbbreviation: String? = null,
    val pubYear: kotlinx.serialization.json.JsonPrimitive? = null,
    val citedByCount: Int? = null
)

object OfflineSampleData {
    fun buildSampleArticles(today: LocalDate = LocalDate.now()): List<Article> = listOf(
        Article(
            id = "sample-lancet-id-1",
            title = "Global Genomic Surveillance of Carbapenem-Resistant Klebsiella pneumoniae Lineages Across 42 Referral Hospitals",
            description = "Prospective multicenter genomic sequencing reveals rapid clonal spread of high-risk hypervirulent carbapenemase-producing K. pneumoniae clusters and evaluates rapid molecular screening protocols to curtail nosocomial transmission.",
            fullTextUrl = "https://www.thelancet.com/journals/laninf/home",
            firstAuthor = "Elena Vance-Morales",
            journalId = "lancet_id",
            journalName = "The Lancet Infectious Diseases",
            impactFactor = 36.4,
            publishedDateIso = today.minusDays(1).toString(),
            categoryIds = listOf("amr", "bacterial", "epidemiology"),
            isOpenAccess = false,
            publicationType = "OBS STUDY"
        ),
        Article(
            id = "sample-nejm-2",
            title = "Phase 3 Randomized Trial of a Next-Generation Quadrivalent mRNA Influenza Vaccine in Older Adults",
            description = "In a double-blind trial involving 24,500 adults aged 65 years and older, an updated mRNA influenza candidate demonstrated superior hemagglutination-inhibition titers and reduced laboratory-confirmed hospitalization.",
            fullTextUrl = "https://www.nejm.org/infectious-disease",
            firstAuthor = "Marcus H. Lindholm",
            journalId = "nejm",
            journalName = "New England Journal of Medicine",
            impactFactor = 96.2,
            publishedDateIso = today.minusDays(2).toString(),
            categoryIds = listOf("vaccines", "virology", "diagnostics"),
            isOpenAccess = false,
            publicationType = "RCT"
        ),
        Article(
            id = "sample-eid-3",
            title = "Echinocandin-Resistant and Panresistant Candida auris Outbreak Investigations and Environmental Persistence",
            description = "Whole-genome epidemiology of clinical and environmental swabs from acute-care facilities characterizes FKS1 resistance mutations and validates sporicidal surface disinfection cycles.",
            fullTextUrl = "https://wwwnc.cdc.gov/eid/",
            firstAuthor = "Anna D. Baker",
            journalId = "eid",
            journalName = "Emerging Infectious Diseases",
            impactFactor = 7.2,
            publishedDateIso = today.minusDays(3).toString(),
            categoryIds = listOf("mycology", "amr", "epidemiology"),
            isOpenAccess = true,
            publicationType = "ARTICLE"
        ),
        Article(
            id = "sample-cid-4",
            title = "Short-Course Oral Bedaquiline-Pretomanid Regimens for Drug-Resistant Pulmonary Tuberculosis",
            description = "Longitudinal 12-month follow-up demonstrates sustained sputum culture conversion with markedly reduced peripheral neuropathy compared with standard-of-care regimens.",
            fullTextUrl = "https://academic.oup.com/cid",
            firstAuthor = "Priya N. Subramanian",
            journalId = "cid",
            journalName = "Clinical Infectious Diseases",
            impactFactor = 8.2,
            publishedDateIso = today.minusDays(5).toString(),
            categoryIds = listOf("tb", "amr", "diagnostics"),
            isOpenAccess = false,
            publicationType = "OBS STUDY"
        ),
        Article(
            id = "sample-lancet-5",
            title = "Twice-Yearly Lenacapavir Pre-Exposure Prophylaxis for HIV Prevention in High-Incidence Cohorts",
            description = "Extended cohort safety and efficacy analysis confirms high adherence and durable viral protection across diverse urban and rural clinics.",
            fullTextUrl = "https://www.thelancet.com/",
            firstAuthor = "Thandiwe M. Dlamini",
            journalId = "lancet",
            journalName = "The Lancet",
            impactFactor = 98.4,
            publishedDateIso = today.minusDays(6).toString(),
            categoryIds = listOf("hiv_sti", "diagnostics"),
            isOpenAccess = false,
            publicationType = "TRIAL"
        ),
        Article(
            id = "sample-nat-micro-6",
            title = "Bacteriophage-Antibiotic Synergy Resensitizes Multidrug-Resistant Pseudomonas aeruginosa Biofilms",
            description = "Mechanistic cryo-EM and murine lung infection models demonstrate how efflux-pump-targeting lytic phages restore beta-lactam susceptibility in chronic airway biofilms.",
            fullTextUrl = "https://www.nature.com/nmicrobiol/",
            firstAuthor = "Kenji Takahashi",
            journalId = "nat_micro",
            journalName = "Nature Microbiology",
            impactFactor = 20.5,
            publishedDateIso = today.minusDays(8).toString(),
            categoryIds = listOf("amr", "bacterial", "diagnostics"),
            isOpenAccess = false,
            publicationType = "ARTICLE"
        )
    )
}
