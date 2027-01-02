package com.contagious.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

const val BUY_ME_A_TEA_URL = "https://paypal.me/IdanDrinksTea"

enum class SortOption(val label: String) {
    PUBLISH_DATE_DESC("Publish Date ↓"),
    IMPACT_FACTOR_DESC("Impact Factor ↓"),
    H_INDEX_DESC("h-index ↓"),
    CITATIONS_DESC("Citations ↓")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class AiPickFilter(val label: String) {
    ALL("All"),
    AI_PICKS("AI Picks"),
    BREAKTHROUGH_ONLY("Breakthrough")
}

data class DiseaseCategory(
    val id: String,
    val name: String,
    val shortName: String,
    val description: String,
    val queryTerms: List<String>,
    val matchKeywords: List<String>
)

data class ScientificJournal(
    val id: String,
    val name: String,
    val shortCode: String,
    val mastheadSubtitle: String,
    val publisher: String,
    val issn: String,
    val eIssn: String,
    val impactFactor: Double,
    val isGeneralMedicine: Boolean,
    val isOpenAccess: Boolean,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val textColorHex: Long = 0xFFFFFFFF,
    val isDefaultPreset: Boolean = true
)

@Serializable
data class Article(
    val id: String,
    val title: String,
    val description: String,
    val fullTextUrl: String,
    val firstAuthor: String,
    val journalId: String,
    val journalName: String,
    val impactFactor: Double,
    val publishedDateIso: String, // YYYY-MM-DD
    val categoryIds: List<String>,
    val doi: String? = null,
    val pmid: String? = null,
    val pmcid: String? = null,
    val isOpenAccess: Boolean = false,
    val firstAuthorProfileUrl: String? = null,
    val firstAuthorOrcidUrl: String? = null,
    val firstAuthorHIndex: Int? = null,
    val firstAuthorCountryCode: String? = null,
    val firstAuthorAffiliation: String? = null,
    val citedByCount: Int = 0,
    val publicationType: String? = null,
    val keywords: List<String> = emptyList(),
    val tldr: String? = null
) {
    fun publishedLocalDate(): LocalDate? = runCatching { LocalDate.parse(publishedDateIso) }.getOrNull()
}

data class CitingArticle(
    val id: String,
    val title: String,
    val authors: String,
    val journal: String,
    val pubYear: String,
    val citedByCount: Int = 0,
    val url: String
)

data class AuthorPaper(
    val id: String,
    val title: String,
    val journal: String,
    val pubYear: String,
    val citedByCount: Int = 0,
    val url: String
)

data class AuthorProfile(
    val name: String,
    val countryCode: String? = null,
    val affiliation: String? = null,
    val hIndex: Int? = null,
    val paperCount: Int? = null,
    val citationCount: Int? = null,
    val semanticScholarUrl: String,
    val orcidUrl: String? = null,
    val pubMedUrl: String,
    val googleScholarUrl: String,
    val papers: List<AuthorPaper> = emptyList(),
    val isNameSearchFallback: Boolean = false
)

@Serializable
data class AiPickWindow(
    val from: String = "",
    val to: String = ""
)

@Serializable
data class AiPickEntry(
    val tier: String = "watchlist",
    val score: Int = 0,
    @SerialName("primary_domain") val primaryDomain: String = "",
    @SerialName("is_negative_or_deescalation") val isNegativeOrDeescalation: Boolean = false,
    @SerialName("cap_applied") val capApplied: String? = null,
    @SerialName("evidence_basis") val evidenceBasis: String = "abstract_only",
    @SerialName("short_reason") val shortReason: String = "",
    @SerialName("evidence_caveat") val evidenceCaveat: String = "None noted.",
    val confidence: String = "medium",
    @SerialName("scored_at") val scoredAt: String = ""
) {
    val isBreakthrough: Boolean
        get() = tier.equals("breakthrough", ignoreCase = true)

    val tierLabel: String
        get() = if (isBreakthrough) "Breakthrough" else "Watchlist"

    val primaryDomainLabel: String
        get() = when (primaryDomain.trim().lowercase(Locale.US)) {
            "paradigm_shift" -> "Paradigm Shift"
            "novel_therapeutic" -> "Novel Therapeutic"
            "workflow_diagnostic" -> "Workflow & Diagnostic"
            "vaccine_public_health" -> "Vaccine & Public Health"
            "" -> "General"
            else -> primaryDomain.replace('_', ' ')
                .split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                    }
                }
        }

    val capAppliedLabel: String?
        get() = when (val cap = capApplied?.trim()?.lowercase(Locale.US)) {
            null, "" -> null
            "preprint_cap" -> "Preprint cap (max 79)"
            "early_phase_cap" -> "Early-phase cap (max 79)"
            "preclinical_cap" -> "Preclinical cap (max 79)"
            else -> cap.replace('_', ' ').replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
            }
        }

    val evidenceBasisLabel: String
        get() = when (evidenceBasis.trim().lowercase(Locale.US)) {
            "full_text" -> "Full text"
            "abstract_only" -> "Abstract only"
            "metadata_only" -> "Metadata only"
            "" -> "Abstract only"
            else -> evidenceBasis.replace('_', ' ').replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
            }
        }

    val confidenceLabel: String
        get() = when (confidence.trim().lowercase(Locale.US)) {
            "high" -> "High"
            "medium" -> "Medium"
            "low" -> "Low"
            "" -> "Medium"
            else -> confidence.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
            }
        }
}

@Serializable
data class AiPicksEnvelope(
    @SerialName("schema_version") val schemaVersion: Int = 1,
    @SerialName("rubric_version") val rubricVersion: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val window: AiPickWindow = AiPickWindow(),
    val picks: Map<String, AiPickEntry> = emptyMap()
)

object AiPicksMatcher {
    private val DOI_PREFIX_REGEX = Regex("^https?://(?:dx\\.)?doi\\.org/", RegexOption.IGNORE_CASE)

    /**
     * Exact O(1) lookup of an [Article] in the normalized AI Picks map.
     * Checks `"PMID:<digits>"` first, then falls back to lowercased `"DOI:<doi>"`.
     */
    fun resolvePick(article: Article, picks: Map<String, AiPickEntry>): AiPickEntry? {
        if (picks.isEmpty()) return null
        val pmid = article.pmid?.trim()?.takeIf { it.isNotEmpty() }
        if (pmid != null) {
            picks["PMID:$pmid"]?.let { return it }
        }
        val rawDoi = article.doi?.trim()?.takeIf { it.isNotEmpty() }
        if (rawDoi != null) {
            val normalizedDoi = DOI_PREFIX_REGEX.replace(rawDoi, "").trim().lowercase(Locale.US)
            if (normalizedDoi.isNotEmpty()) {
                picks["DOI:$normalizedDoi"]?.let { return it }
            }
        }
        return null
    }
}

data class FeedConfig(
    val selectedCategoryIds: Set<String> = ContagiousCatalog.defaultCategoryIds,
    val selectedJournalIds: Set<String> = ContagiousCatalog.defaultJournalIds,
    val maxDaysToKeep: Int = DEFAULT_MAX_DAYS,
    val sortOption: SortOption = SortOption.PUBLISH_DATE_DESC,
    val savedSortOption: SortOption = SortOption.PUBLISH_DATE_DESC,
    val removedArticleIds: Set<String> = emptySet(),
    val savedArticleIds: Set<String> = emptySet(),
    val fontScale: Float = DEFAULT_FONT_SCALE,
    val onlyWithAbstract: Boolean = false,
    val hideLettersAndEditorials: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val watchlistKeywords: List<String> = emptyList(),
    val watchlistNotificationsEnabled: Boolean = false,
    val aiPicksEnabled: Boolean = true,
    val showAiPickBadges: Boolean = true,
    val aiPickFilter: AiPickFilter = AiPickFilter.ALL
) {
    companion object {
        const val DEFAULT_MAX_DAYS = 30
        const val MIN_DAYS = 1
        const val MAX_DAYS = 365
        const val DEFAULT_FONT_SCALE = 1.0f
        const val MIN_FONT_SCALE = 0.85f
        const val MAX_FONT_SCALE = 1.40f
        const val MAX_WATCHLIST_KEYWORDS = 20
        const val MAX_SAVED_NOTE_LENGTH = 240
    }
}

object ContagiousCatalog {

    private class CatalogIndex(val specialty: com.contagious.app.specialty.SpecialtyConfig) {
        val defaultCategoryIds: Set<String> = specialty.categories.map { it.id }.toSet()
        val defaultJournals: List<ScientificJournal> = specialty.journals.filter { it.isDefaultPreset }
        val optionalJournals: List<ScientificJournal> = specialty.journals.filter { !it.isDefaultPreset }
        val defaultJournalIds: Set<String> = defaultJournals.map { it.id }.toSet()
        val journalByIdMap: Map<String, ScientificJournal> = specialty.journals.associateBy { it.id }
        val categoryByIdMap: Map<String, DiseaseCategory> = specialty.categories.associateBy { it.id }
        val journalsByLongestName: List<ScientificJournal> = specialty.journals.sortedByDescending { it.name.length }
        val journalByIssnMap: Map<String, ScientificJournal> = buildMap {
            specialty.journals.forEach { journal ->
                put(journal.issn.trim().uppercase(), journal)
                put(journal.eIssn.trim().uppercase(), journal)
            }
        }
    }

    private val NON_ALNUM_TITLE_REGEX = Regex("[^a-z0-9]+")

    private fun normalizeJournalTitle(raw: String): String =
        NON_ALNUM_TITLE_REGEX.replace(raw.trim().lowercase(), " ").trim()

    @Volatile
    private var cachedIndex: CatalogIndex = CatalogIndex(com.contagious.app.specialty.ActiveSpecialty.current)

    private fun index(): CatalogIndex {
        val active = com.contagious.app.specialty.ActiveSpecialty.current
        val current = cachedIndex
        if (current.specialty === active) return current
        return CatalogIndex(active).also { cachedIndex = it }
    }

    val categories: List<DiseaseCategory>
        get() = index().specialty.categories

    val journals: List<ScientificJournal>
        get() = index().specialty.journals

    val defaultJournals: List<ScientificJournal>
        get() = index().defaultJournals

    val optionalJournals: List<ScientificJournal>
        get() = index().optionalJournals

    val defaultCategoryIds: Set<String>
        get() = index().defaultCategoryIds

    val defaultJournalIds: Set<String>
        get() = index().defaultJournalIds

    fun searchOptionalJournals(query: String, limit: Int = 8): List<ScientificJournal> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return index().optionalJournals
            .mapNotNull { j ->
                val name = j.name.lowercase()
                val shortCode = j.shortCode.lowercase()
                val subtitle = j.mastheadSubtitle.lowercase()
                val publisher = j.publisher.lowercase()
                val score = when {
                    shortCode == q || name == q -> 0
                    name.startsWith(q) || shortCode.startsWith(q) -> 1
                    name.split(" ", "-", "&").any { it.startsWith(q) } -> 2
                    name.contains(q) || shortCode.contains(q) || subtitle.contains(q) -> 3
                    publisher.contains(q) -> 4
                    else -> null
                }
                score?.let { it to j }
            }
            .sortedWith(compareBy<Pair<Int, ScientificJournal>> { it.first }.thenByDescending { it.second.impactFactor })
            .take(limit)
            .map { it.second }
    }

    fun journalById(id: String): ScientificJournal? = index().journalByIdMap[id]

    fun categoryById(id: String): DiseaseCategory? = index().categoryByIdMap[id]

    fun matchJournal(issnRaw: String?, eIssnRaw: String?, titleRaw: String?): ScientificJournal? {
        val idx = index()
        val candidates = buildList {
            if (!issnRaw.isNullOrBlank()) {
                issnRaw.split(";", ",", " ").forEach { token ->
                    val clean = token.trim().uppercase()
                    if (clean.isNotEmpty()) add(clean)
                }
            }
            if (!eIssnRaw.isNullOrBlank()) {
                eIssnRaw.split(";", ",", " ").forEach { token ->
                    val clean = token.trim().uppercase()
                    if (clean.isNotEmpty()) add(clean)
                }
            }
        }
        for (issn in candidates) {
            idx.journalByIssnMap[issn]?.let { return it }
        }
        val rawTitle = titleRaw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        val normTitle = normalizeJournalTitle(rawTitle)
        val strippedTitle = normTitle.removePrefix("the ").trim()

        // 1. Exact journal name (with or without leading "The") across ALL journals first
        idx.specialty.journals.firstOrNull { j ->
            val jNorm = normalizeJournalTitle(j.name)
            val jStripped = jNorm.removePrefix("the ").trim()
            normTitle == jNorm || strippedTitle == jStripped
        }?.let { return it }

        // 2. Exact shortCode (e.g., "NEJM", "BMJ", "PNAS", "CID")
        idx.specialty.journals.firstOrNull { j ->
            normTitle == normalizeJournalTitle(j.shortCode)
        }?.let { return it }

        // 3. Multi-word substring fallback ordered longest journal name first so short single-word
        //    titles ("Science", "Nature", "Cell", "Gut", "Vaccine") never hijack longer titles.
        idx.journalsByLongestName.firstOrNull { j ->
            val jNorm = normalizeJournalTitle(j.name)
            val jStripped = jNorm.removePrefix("the ").trim()
            jStripped.contains(' ') && (
                strippedTitle.contains(jStripped) ||
                    (strippedTitle.contains(' ') && jStripped.contains(strippedTitle))
                )
        }?.let { return it }

        // 4. Unique mastheadSubtitle (e.g., "N ENGL J MED", "J AM MED ASSOC"), skipping shared
        //    publisher subtitles like "NATURE", "ELSEVIER", or "ASM JOURNALS".
        val subtitleMatches = idx.specialty.journals.filter { j ->
            rawTitle == j.mastheadSubtitle.lowercase()
        }
        return subtitleMatches.singleOrNull()
    }

    fun classifyCategories(title: String, abstractText: String): List<String> {
        val specialty = index().specialty
        val haystack = "$title $abstractText".lowercase()
        val matched = specialty.categories.filter { category ->
            category.matchKeywords.any { keyword -> haystack.contains(keyword) }
        }.map { it.id }
        return if (matched.isNotEmpty()) matched else listOf(specialty.fallbackCategoryId)
    }
}

object FeedEngine {

    fun matchesAiPickFilter(
        article: Article,
        aiPicks: Map<String, AiPickEntry>,
        filter: AiPickFilter,
        aiPicksEnabled: Boolean = true
    ): Boolean {
        if (!aiPicksEnabled || filter == AiPickFilter.ALL) return true
        val pick = AiPicksMatcher.resolvePick(article, aiPicks) ?: return false
        return when (filter) {
            AiPickFilter.ALL -> true
            AiPickFilter.AI_PICKS -> true
            AiPickFilter.BREAKTHROUGH_ONLY -> pick.isBreakthrough
        }
    }

    fun filterByAiPick(
        articles: List<Article>,
        aiPicks: Map<String, AiPickEntry>,
        filter: AiPickFilter,
        aiPicksEnabled: Boolean = true
    ): List<Article> {
        if (!aiPicksEnabled || filter == AiPickFilter.ALL) return articles
        return articles.filter { matchesAiPickFilter(it, aiPicks, filter, aiPicksEnabled = true) }
    }

    /**
     * Filters articles by selected journals, selected categories, maximum age in days,
     * removed IDs, optional AI Pick filter, and optional search text, then sorts descending
     * by publishing date or descending by journal impact factor.
     */
    fun processFeed(
        articles: List<Article>,
        config: FeedConfig,
        searchQuery: String = "",
        today: LocalDate = LocalDate.now(),
        quickJournalId: String? = null,
        quickCategoryId: String? = null,
        quickPublicationType: String? = null,
        onlyWatchlistMatches: Boolean = false,
        aiPicks: Map<String, AiPickEntry> = emptyMap()
    ): List<Article> {
        val maxDays = config.maxDaysToKeep.coerceIn(FeedConfig.MIN_DAYS, FeedConfig.MAX_DAYS)
        val oldestAllowedDate = today.minusDays(maxDays.toLong())
        val normalizedSearch = searchQuery.trim().lowercase()
        val normalizedQuickPubType = quickPublicationType?.trim()?.takeIf { it.isNotEmpty() }

        val filtered = articles.asSequence()
            .filter { it.id !in config.removedArticleIds }
            .filter { it.id !in config.savedArticleIds }
            .filter {
                !config.onlyWithAbstract ||
                    (it.description.isNotBlank() && !it.description.trimStart().startsWith("Recently published in "))
            }
            .filter { article ->
                !config.hideLettersAndEditorials ||
                    normalizedQuickPubType != null ||
                    !isLetterOrEditorial(article.publicationType)
            }
            .filter {
                if (!quickJournalId.isNullOrBlank()) {
                    it.journalId == quickJournalId
                } else if (config.selectedJournalIds.isEmpty()) {
                    it.journalId in ContagiousCatalog.defaultJournalIds
                } else {
                    it.journalId in config.selectedJournalIds
                }
            }
            .filter { article ->
                if (!quickCategoryId.isNullOrBlank()) {
                    quickCategoryId in article.categoryIds
                } else {
                    config.selectedCategoryIds.isEmpty() ||
                        article.categoryIds.any { it in config.selectedCategoryIds }
                }
            }
            .filter { article ->
                normalizedQuickPubType == null ||
                    article.publicationType?.trim().equals(normalizedQuickPubType, ignoreCase = true)
            }
            .filter { article ->
                val date = article.publishedLocalDate() ?: return@filter true
                !date.isBefore(oldestAllowedDate)
            }
            .filter { article ->
                !onlyWatchlistMatches ||
                    config.watchlistKeywords.isEmpty() ||
                    findMatchedWatchlistKeywords(article, config.watchlistKeywords).isNotEmpty()
            }
            .filter { article ->
                matchesAiPickFilter(
                    article = article,
                    aiPicks = aiPicks,
                    filter = config.aiPickFilter,
                    aiPicksEnabled = config.aiPicksEnabled
                )
            }
            .filter { article -> matchesSearch(article, normalizedSearch) }
            .distinctBy { it.id }
            .toList()

        return sortArticles(filtered, config.sortOption)
    }

    /**
     * Returns the subset of [watchlistKeywords] matched by [article] (case-insensitive across
     * title, abstract, TL;DR, and author keywords).
     */
    fun findMatchedWatchlistKeywords(
        article: Article,
        watchlistKeywords: List<String>
    ): List<String> {
        if (watchlistKeywords.isEmpty()) return emptyList()
        val haystack = buildString {
            append(article.title)
            append(' ')
            append(article.description)
            if (!article.tldr.isNullOrBlank()) {
                append(' ')
                append(article.tldr)
            }
            if (article.keywords.isNotEmpty()) {
                append(' ')
                append(article.keywords.joinToString(" "))
            }
        }.lowercase()

        return watchlistKeywords.filter { raw ->
            val needle = raw.trim().lowercase()
            needle.isNotEmpty() && haystack.contains(needle)
        }
    }

    /**
     * Selects newly published, unseen, and not-yet-notified articles matching the user's
     * pinned [FeedConfig.watchlistKeywords] for the opt-in daily digest notification.
     */
    fun selectNewWatchlistDigestMatches(
        articles: List<Article>,
        config: FeedConfig,
        seenArticleIds: Set<String>,
        alreadyNotifiedIds: Set<String>,
        today: LocalDate = LocalDate.now()
    ): List<Article> {
        if (config.watchlistKeywords.isEmpty()) return emptyList()
        val digestConfig = config.copy(maxDaysToKeep = minOf(config.maxDaysToKeep, 7))
        return processFeed(
            articles = articles,
            config = digestConfig,
            today = today,
            onlyWatchlistMatches = true
        ).filter { article ->
            article.id !in seenArticleIds && article.id !in alreadyNotifiedIds
        }
    }

    fun filterAndSortSaved(
        articles: List<Article>,
        sortOption: SortOption,
        searchQuery: String = "",
        notesByArticleId: Map<String, String> = emptyMap(),
        aiPicks: Map<String, AiPickEntry> = emptyMap(),
        aiPickFilter: AiPickFilter = AiPickFilter.ALL,
        aiPicksEnabled: Boolean = true
    ): List<Article> {
        val normalizedSearch = searchQuery.trim().lowercase()
        val filtered = articles.filter { article ->
            matchesAiPickFilter(article, aiPicks, aiPickFilter, aiPicksEnabled) &&
                (normalizedSearch.isEmpty() ||
                    matchesSearch(article, normalizedSearch) ||
                    (notesByArticleId[article.id]?.lowercase()?.contains(normalizedSearch) == true))
        }
        return sortArticles(filtered, sortOption)
    }

    fun sortArticles(list: List<Article>, sortOption: SortOption): List<Article> {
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

    private fun matchesSearch(article: Article, normalizedSearch: String): Boolean {
        if (normalizedSearch.isEmpty()) return true
        return article.title.lowercase().contains(normalizedSearch) ||
            article.description.lowercase().contains(normalizedSearch) ||
            article.firstAuthor.lowercase().contains(normalizedSearch) ||
            article.journalName.lowercase().contains(normalizedSearch) ||
            (article.publicationType?.lowercase()?.contains(normalizedSearch) == true) ||
            (article.tldr?.lowercase()?.contains(normalizedSearch) == true) ||
            article.keywords.any { it.lowercase().contains(normalizedSearch) }
    }

    /**
     * Returns the direct public researcher profile URL for [article]'s first author when known
     * (Semantic Scholar or ORCID), or falls back to a Semantic Scholar researcher search link.
     */
    fun resolveAuthorProfileUrl(article: Article): String {
        article.firstAuthorProfileUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        article.firstAuthorOrcidUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        val encoded = java.net.URLEncoder.encode(article.firstAuthor.trim(), "UTF-8")
        return "https://www.semanticscholar.org/search?q=$encoded"
    }

    private val ORCID_ID_REGEX = Regex("\\b(\\d{4}-\\d{4}-\\d{4}-\\d{3}[\\dX])\\b", RegexOption.IGNORE_CASE)
    private val S2_AUTHOR_ID_REGEX = Regex("semanticscholar\\.org/author/(?:[^/?#]+/)?(\\d+)", RegexOption.IGNORE_CASE)

    fun extractOrcidId(urlOrId: String?): String? {
        if (urlOrId.isNullOrBlank()) return null
        return ORCID_ID_REGEX.find(urlOrId.trim())?.groupValues?.get(1)?.uppercase()
    }

    fun extractSemanticScholarAuthorId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return S2_AUTHOR_ID_REGEX.find(url.trim())?.groupValues?.get(1)
    }

    /**
     * Builds the instant baseline [AuthorProfile] for [article]'s first author using
     * already-available metadata plus direct profile links (Semantic Scholar, ORCID, PubMed,
     * Google Scholar) so the author bottom sheet renders immediately before network enrichment.
     */
    fun buildInitialAuthorProfile(article: Article): AuthorProfile {
        val name = article.firstAuthor.trim().ifBlank { "Research Consortium" }
        val encoded = java.net.URLEncoder.encode(name, "UTF-8")
        val orcidId = extractOrcidId(article.firstAuthorOrcidUrl)
            ?: extractOrcidId(article.firstAuthorProfileUrl)
        val orcidUrl = orcidId?.let { "https://orcid.org/$it" }
        val s2AuthorId = extractSemanticScholarAuthorId(article.firstAuthorProfileUrl)
        val semanticScholarUrl = if (s2AuthorId != null) {
            "https://www.semanticscholar.org/author/$s2AuthorId"
        } else {
            "https://www.semanticscholar.org/search?q=$encoded"
        }
        val pubMedUrl = "https://pubmed.ncbi.nlm.nih.gov/?term=$encoded%5BAuthor%5D"
        val googleScholarUrl = "https://scholar.google.com/scholar?q=author%3A%22$encoded%22"

        return AuthorProfile(
            name = name,
            countryCode = article.firstAuthorCountryCode,
            affiliation = article.firstAuthorAffiliation?.trim()?.takeIf { it.isNotEmpty() },
            hIndex = article.firstAuthorHIndex,
            semanticScholarUrl = semanticScholarUrl,
            orcidUrl = orcidUrl,
            pubMedUrl = pubMedUrl,
            googleScholarUrl = googleScholarUrl
        )
    }

    /**
     * Returns the index of the first previously shown article in [visibleArticles] when a
     * chronological boundary exists (at least one new item above and one previously shown
     * item below). Returns null for Impact Factor sort, active search, or when no boundary exists.
     */
    fun findPreviouslyShownDividerIndex(
        visibleArticles: List<Article>,
        previouslySeenIds: Set<String>,
        sortOption: SortOption,
        searchQuery: String = ""
    ): Int? {
        if (sortOption != SortOption.PUBLISH_DATE_DESC) return null
        if (searchQuery.isNotBlank() || previouslySeenIds.isEmpty()) return null
        val firstSeenIndex = visibleArticles.indexOfFirst { it.id in previouslySeenIds }
        return firstSeenIndex.takeIf { it > 0 }
    }

    /**
     * Orders articles for background abstract & author-metric enrichment:
     * 1. New (unseen) articles matching the active filters (in the active sort order)
     * 2. Remaining visible articles matching the active filters (in the active sort order)
     *
     * Always evaluates eligibility with [FeedConfig.onlyWithAbstract] disabled so articles
     * currently missing an abstract still get enriched and can appear once recovered.
     * Removed, saved, and filtered-out articles are excluded so enrichment budget goes to
     * what the user is actually viewing.
     */
    fun prioritizeForEnrichment(
        articles: List<Article>,
        config: FeedConfig,
        previouslySeenIds: Set<String>,
        searchQuery: String = "",
        today: LocalDate = LocalDate.now()
    ): List<Article> {
        val eligible = processFeed(
            articles = articles,
            config = config.copy(onlyWithAbstract = false),
            searchQuery = searchQuery,
            today = today
        )
        if (previouslySeenIds.isEmpty()) return eligible
        val (seen, unseen) = eligible.partition { it.id in previouslySeenIds }
        return unseen + seen
    }

    /**
     * Builds a clean plain-text share payload containing the article's title and URL.
     */
    fun buildArticleShareText(article: Article): String {
        val title = article.title.trim()
        val url = article.fullTextUrl.trim()
        return when {
            title.isNotEmpty() && url.isNotEmpty() -> "$title\n$url"
            title.isNotEmpty() -> title
            else -> url
        }
    }

    /**
     * Builds a clean, WhatsApp-friendly plain-text list of saved articles (title, optional
     * personal note, and clickable URL).
     */
    fun buildSavedArticlesShareText(
        articles: List<Article>,
        today: LocalDate = LocalDate.now(),
        notesByArticleId: Map<String, String> = emptyMap()
    ): String {
        if (articles.isEmpty()) return ""
        return buildString {
            appendLine("${com.contagious.app.specialty.ActiveSpecialty.current.shareSavedHeaderPrefix} ($today)")
            appendLine()
            articles.forEachIndexed { index, article ->
                appendLine("${index + 1}. ${article.title.trim()}")
                val note = notesByArticleId[article.id]?.trim()?.takeIf { it.isNotEmpty() }
                if (note != null) {
                    appendLine("Note: $note")
                }
                appendLine(article.fullTextUrl.trim())
                if (index < articles.lastIndex) {
                    appendLine()
                }
            }
        }.trimEnd()
    }

    /**
     * Finds non-overlapping, case-insensitive character ranges for all [terms] inside [text].
     * Longer terms take precedence when substrings overlap.
     */
    fun findHighlightRanges(text: String, terms: List<String>): List<IntRange> {
        if (text.isBlank() || terms.isEmpty()) return emptyList()
        val cleaned = terms
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinctBy { it.lowercase() }
            .sortedByDescending { it.length }
        if (cleaned.isEmpty()) return emptyList()

        val lowerText = text.lowercase()
        val rawRanges = mutableListOf<IntRange>()
        for (term in cleaned) {
            val lowerTerm = term.lowercase()
            var start = lowerText.indexOf(lowerTerm, 0)
            while (start >= 0) {
                rawRanges.add(start until (start + lowerTerm.length))
                start = lowerText.indexOf(lowerTerm, start + lowerTerm.length)
            }
        }
        if (rawRanges.isEmpty()) return emptyList()

        val sorted = rawRanges.sortedWith(compareBy<IntRange> { it.first }.thenByDescending { it.last })
        val merged = mutableListOf<IntRange>()
        for (range in sorted) {
            val prev = merged.lastOrNull()
            if (prev == null || range.first > prev.last) {
                merged.add(range)
            }
        }
        return merged
    }

    fun formatRelativeAge(publishedDateIso: String, today: LocalDate = LocalDate.now()): String {
        val date = runCatching { LocalDate.parse(publishedDateIso) }.getOrNull() ?: return publishedDateIso
        val days = ChronoUnit.DAYS.between(date, today)
        return when {
            days <= 0L -> "Today"
            days == 1L -> "Yesterday"
            days < 7L -> "${days}d ago"
            days < 30L -> "${days / 7}w ago"
            else -> publishedDateIso
        }
    }

    /**
     * Concise date label for card metadata rows so dates don't truncate beside IF / Open Access pills.
     */
    fun formatCompactDate(publishedDateIso: String, today: LocalDate = LocalDate.now()): String {
        val date = runCatching { LocalDate.parse(publishedDateIso) }.getOrNull() ?: return publishedDateIso
        val days = ChronoUnit.DAYS.between(date, today)
        return when {
            days <= 0L -> "Today"
            days == 1L -> "Yesterday"
            days < 14L -> "${days}d ago"
            date.year == today.year -> date.format(java.time.format.DateTimeFormatter.ofPattern("MMM d", java.util.Locale.US))
            else -> date.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.US))
        }
    }

    /**
     * Returns true for study-type badges that convey meaningful clinical/editorial signal,
     * hiding generic "ARTICLE" labels to reduce card badge fatigue.
     */
    fun isHighSignalPublicationType(pubType: String?): Boolean {
        val normalized = pubType?.trim()?.uppercase() ?: return false
        return normalized.isNotEmpty() && normalized != "ARTICLE"
    }

    private val LETTERS_AND_EDITORIALS_TYPES = setOf("LETTER", "EDITORIAL")

    /**
     * Returns true for letters, comments/correspondence, and editorials that users can optionally
     * hide from their feed via Config.
     */
    fun isLetterOrEditorial(pubType: String?): Boolean {
        val normalized = pubType?.trim()?.uppercase() ?: return false
        return normalized in LETTERS_AND_EDITORIALS_TYPES
    }

    private val ABSTRACT_SECTION_HEADINGS = listOf(
        "Materials and Methods",
        "Patients and Methods",
        "Main Outcomes and Measures",
        "Clinical Significance",
        "Trial Registration",
        "Study Design",
        "Background",
        "Introduction",
        "Objectives",
        "Objective",
        "Purpose",
        "Aims",
        "Aim",
        "Rationale",
        "Importance",
        "Context",
        "Methodology",
        "Methods",
        "Method",
        "Design",
        "Setting",
        "Participants",
        "Patients",
        "Interventions",
        "Intervention",
        "Results",
        "Result",
        "Findings",
        "Interpretation",
        "Discussion",
        "Conclusions",
        "Conclusion",
        "Significance",
        "Limitations",
        "Funding",
        "Summary",
        "Excerpt",
        "Comment on",
        "Keywords"
    )

    private val ABSTRACT_SECTION_REGEX: Regex = run {
        val joined = ABSTRACT_SECTION_HEADINGS.joinToString("|") { Regex.escape(it) }
        Regex(
            "(?:^|(?<=\\n)|(?<=\\.\\s))($joined)(?:\\s*[:.])?(?=\\s|$)",
            setOf(RegexOption.IGNORE_CASE)
        )
    }

    /**
     * Returns character ranges of biomedical abstract section titles (e.g. Background, Methods,
     * Results, Conclusions) so the UI can highlight them in bold.
     */
    fun findAbstractSectionRanges(text: String): List<IntRange> {
        if (text.isBlank()) return emptyList()
        return ABSTRACT_SECTION_REGEX.findAll(text).mapNotNull { match ->
            val matchedText = match.value
            val hasPunctuation = matchedText.endsWith(":") || matchedText.endsWith(".")
            val headingGroup = match.groups[1]?.value ?: return@mapNotNull null
            // If there's no colon/period, require the heading to start with an uppercase letter
            // so lowercase prose words like "results" mid-sentence aren't bolded.
            if (!hasPunctuation && headingGroup.firstOrNull()?.isUpperCase() != true) {
                return@mapNotNull null
            }
            match.range
        }.toList()
    }
}
