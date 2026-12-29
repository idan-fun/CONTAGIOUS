package com.contagious.app.data

import com.contagious.app.model.Article
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Enriches articles with first-author public researcher profile URLs and h-index
 * via Semantic Scholar, and recovers missing abstracts using a multi-source waterfall:
 * Semantic Scholar -> Batched Crossref (Polite Pool) -> PubMed E-utilities ->
 * Europe PMC fullTextXML (abstract or opening excerpt) -> OpenAlex -> Semantic Scholar TLDR.
 */
class AuthorMetricsClient(
    private val batchUrl: String = "https://api.semanticscholar.org/graph/v1/paper/batch",
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
    private val openAlexWorksUrl: String = "https://api.openalex.org/works",
    private val pubMedEfetchUrl: String = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/efetch.fcgi",
    private val crossrefWorksUrl: String = "https://api.crossref.org/works",
    private val epmcFullTextBaseUrl: String = "https://www.ebi.ac.uk/europepmc/webservices/rest"
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val BATCH_SIZE = 100
        private const val FIELDS = "authors.authorId,authors.name,authors.url,authors.hIndex,abstract,tldr"
        private const val CROSSREF_BATCH_SIZE = 25
        private const val PUBMED_BATCH_SIZE = 50
        private const val OPENALEX_BATCH_SIZE = 40
        private const val EPMC_FULLTEXT_MAX_LOOKUPS = 15
        private const val EXCERPT_TARGET_CHARS = 350
        private const val EXCERPT_MAX_CHARS = 650
        private const val POLITE_POOL_MAILTO = "contagious.app@users.noreply.github.com"
        private const val USER_AGENT =
            "CONTAGIOUS-Android/1.1 (Infectious Diseases Research Feed; mailto:$POLITE_POOL_MAILTO)"

        private val BLOCK_TAG_REGEX = Regex(
            "</?(?:jats:)?(?:p|title|sec|br\\s*/?|div|h[1-6]|li)\\b[^>]*>",
            RegexOption.IGNORE_CASE
        )
        private val INLINE_TAG_REGEX = Regex(
            "</?(?:jats:)?(?:italic|bold|i|b|em|strong|sup|sub|sc|u|span|a|xref|ext-link|named-content|monospace|styled-content)\\b[^>]*>",
            RegexOption.IGNORE_CASE
        )
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val MULTI_SPACE_REGEX = Regex("\\s+")
        private val SPACE_BEFORE_PUNCT_REGEX = Regex("\\s+([.,;:!?\\)\\]])")
        private val SPACE_AFTER_OPEN_BRACKET_REGEX = Regex("([(\\[])\\s+")
        private val LEADING_ABSTRACT_TITLE_REGEX = Regex("^abstract\\s*:?\\s*\\n+", RegexOption.IGNORE_CASE)

        private val PUBMED_ARTICLE_REGEX = Regex(
            "<PubmedArticle>(.*?)</PubmedArticle>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val PUBMED_PMID_REGEX = Regex(
            "<PMID[^>]*>(\\d+)</PMID>",
            RegexOption.IGNORE_CASE
        )
        private val PUBMED_ABSTRACT_TEXT_REGEX = Regex(
            "<AbstractText(?:\\s+[^>]*Label=\"([^\"]+)\"[^>]*)?[^>]*>(.*?)</AbstractText>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )

        private val JATS_ABSTRACT_REGEX = Regex(
            "<abstract([^>]*)>(.*?)</abstract>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_SEC_REGEX = Regex(
            "<sec\\b[^>]*>(.*?)</sec>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_TITLE_REGEX = Regex(
            "<title\\b[^>]*>(.*?)</title>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_BODY_REGEX = Regex(
            "<body\\b[^>]*>(.*?)</body>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_P_REGEX = Regex(
            "<p\\b[^>]*>(.*?)</p>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_BIBR_XREF_REGEX = Regex(
            "<xref\\b[^>]*ref-type=\"bibr\"[^>]*>.*?</xref>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val JATS_NON_PROSE_REGEX = Regex(
            "<(fig|table-wrap|disp-formula|supplementary-material)\\b[^>]*>.*?</\\1>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        private val EMPTY_CITATION_BRACKETS_REGEX = Regex("\\[\\s*[,;\\-–—\\s]*\\]|\\(\\s*[,;\\-–—\\s]*\\)")

        fun isPlaceholderDescription(text: String): Boolean =
            text.trim().isEmpty() || text.trim().startsWith("Recently published in ")

        fun isFallbackSummary(text: String): Boolean {
            val trimmed = text.trimStart()
            return trimmed.startsWith("Summary:") || trimmed.startsWith("Excerpt:")
        }

        fun isFullAbstract(text: String): Boolean =
            !isPlaceholderDescription(text) && !isFallbackSummary(text)

        internal fun cleanAbstract(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            return raw
                .replace(BLOCK_TAG_REGEX, "\n")
                .replace(INLINE_TAG_REGEX, "")
                .replace(HTML_TAG_REGEX, " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&nbsp;", " ")
                .replace("\u2005", " ")
                .lines()
                .map {
                    it.replace(MULTI_SPACE_REGEX, " ")
                        .replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
                        .replace(SPACE_AFTER_OPEN_BRACKET_REGEX, "$1")
                        .trim()
                }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
                .replace(LEADING_ABSTRACT_TITLE_REGEX, "")
                .trim()
        }

        internal fun reconstructOpenAlexAbstract(invertedIndex: Map<String, List<Int>>?): String =
            if (invertedIndex.isNullOrEmpty()) ""
            else cleanAbstract(
                invertedIndex.flatMap { (word, positions) -> positions.map { it to word } }
                    .sortedBy { it.first }
                    .joinToString(" ") { it.second }
            )

        internal fun parsePubMedAbstractsXml(xml: String): Map<String, String> {
            if (xml.isBlank()) return emptyMap()
            val result = mutableMapOf<String, String>()
            PUBMED_ARTICLE_REGEX.findAll(xml).forEach { articleMatch ->
                val block = articleMatch.groupValues[1]
                val pmid = PUBMED_PMID_REGEX.find(block)?.groupValues?.get(1)?.trim()
                    ?.takeIf { it.isNotEmpty() } ?: return@forEach
                val parts = PUBMED_ABSTRACT_TEXT_REGEX.findAll(block).mapNotNull { match ->
                    val label = match.groupValues[1].trim()
                    val body = cleanAbstract(match.groupValues[2])
                    if (body.isBlank()) null
                    else if (label.isNotBlank()) "$label: $body" else body
                }.toList()
                if (parts.isNotEmpty()) {
                    result[pmid] = parts.joinToString("\n")
                }
            }
            return result
        }

        /**
         * Extracts the formal <abstract> from Europe PMC JATS fullTextXML if present,
         * or falls back to the opening 1-2 prose paragraphs of <body> prefixed with "Excerpt: ".
         */
        internal fun parseEuropePmcFullTextXml(xml: String): String? {
            if (xml.isBlank()) return null

            val abstractMatches = JATS_ABSTRACT_REGEX.findAll(xml).toList()
            val preferredAbstract = abstractMatches.firstOrNull { match ->
                val attrs = match.groupValues[1].lowercase()
                !attrs.contains("graphical") &&
                    !attrs.contains("teaser") &&
                    !attrs.contains("toc") &&
                    !attrs.contains("highlights")
            } ?: abstractMatches.firstOrNull()

            if (preferredAbstract != null) {
                val inner = preferredAbstract.groupValues[2]
                val secMatches = JATS_SEC_REGEX.findAll(inner).toList()
                val formatted = if (secMatches.isNotEmpty()) {
                    secMatches.mapNotNull { sec ->
                        val secBody = sec.groupValues[1]
                        val titleMatch = JATS_TITLE_REGEX.find(secBody)
                        val title = titleMatch?.groupValues?.get(1)?.let { cleanAbstract(it) }
                            ?.trimEnd(':').orEmpty()
                        val remaining = if (titleMatch != null) {
                            secBody.removeRange(titleMatch.range)
                        } else {
                            secBody
                        }
                        val body = cleanAbstract(remaining)
                        when {
                            body.isBlank() -> null
                            title.isNotBlank() && !title.equals("Abstract", ignoreCase = true) -> "$title: $body"
                            else -> body
                        }
                    }.joinToString("\n")
                } else {
                    cleanAbstract(inner)
                }
                if (formatted.length >= 25) {
                    return formatted
                }
            }

            // Fall back to opening body prose paragraphs when no formal abstract exists
            val bodyXml = JATS_BODY_REGEX.find(xml)?.groupValues?.get(1) ?: return null
            val proseXml = bodyXml
                .replace(JATS_NON_PROSE_REGEX, " ")
                .replace(JATS_BIBR_XREF_REGEX, "")
            val paragraphs = mutableListOf<String>()
            var totalChars = 0
            for (pMatch in JATS_P_REGEX.findAll(proseXml)) {
                val cleaned = cleanAbstract(
                    pMatch.groupValues[1].replace(EMPTY_CITATION_BRACKETS_REGEX, "")
                )
                if (cleaned.length < 40) continue
                paragraphs.add(cleaned)
                totalChars += cleaned.length
                if (paragraphs.size >= 2 || totalChars >= EXCERPT_TARGET_CHARS) break
            }
            if (paragraphs.isEmpty()) return null
            val combined = paragraphs.joinToString("\n")
            val trimmed = if (combined.length > EXCERPT_MAX_CHARS) {
                val cut = combined.lastIndexOf(' ', EXCERPT_MAX_CHARS).takeIf { it > 200 } ?: EXCERPT_MAX_CHARS
                combined.substring(0, cut).trimEnd('.', ',', ';', ':') + "…"
            } else {
                combined
            }
            return "Excerpt: $trimmed"
        }
    }

    suspend fun enrichFirstAuthors(articles: List<Article>): List<Article> = withContext(Dispatchers.IO) {
        if (articles.isEmpty()) return@withContext articles

        val updated = articles.toMutableList()
        val tldrByIndex = mutableMapOf<Int, String>()

        // 1. Semantic Scholar batch lookup (h-index, profile URL, abstract, and fallback TLDR)
        val indexedLookupIds = updated.mapIndexedNotNull { index, article ->
            if (!isPlaceholderDescription(article.description) &&
                article.firstAuthorHIndex != null &&
                !article.firstAuthorProfileUrl.isNullOrBlank()
            ) {
                return@mapIndexedNotNull null
            }
            val externalId = buildLookupId(article) ?: return@mapIndexedNotNull null
            index to externalId
        }
        indexedLookupIds.chunked(BATCH_SIZE).forEach { chunk ->
            val paperIds = chunk.map { it.second }
            val batchResult = runCatching { fetchBatch(paperIds) }.getOrNull() ?: return@forEach
            chunk.forEachIndexed { offset, (articleIndex, _) ->
                val paper = batchResult.getOrNull(offset) ?: return@forEachIndexed
                val firstAuthor = paper.authors.firstOrNull()
                val existing = updated[articleIndex]
                val resolvedProfileUrl = firstAuthor?.url?.takeIf { it.isNotBlank() }
                    ?: firstAuthor?.authorId?.takeIf { it.isNotBlank() }
                        ?.let { "https://www.semanticscholar.org/author/$it" }
                    ?: existing.firstAuthorProfileUrl
                val recoveredAbstract = if (isPlaceholderDescription(existing.description)) {
                    cleanAbstract(paper.abstractText)
                } else {
                    ""
                }
                if (isPlaceholderDescription(existing.description) && recoveredAbstract.isBlank()) {
                    val tldrText = cleanAbstract(paper.tldr?.text)
                    if (tldrText.isNotBlank()) {
                        tldrByIndex[articleIndex] = tldrText
                    }
                }
                updated[articleIndex] = existing.copy(
                    firstAuthorProfileUrl = resolvedProfileUrl,
                    firstAuthorHIndex = firstAuthor?.hIndex ?: existing.firstAuthorHIndex,
                    description = recoveredAbstract.ifBlank { existing.description }
                )
            }
        }

        // 2. Batched Crossref DOI lookup (Polite Pool — fast and reliable without an API key)
        val missingForCrossref = updated.mapIndexedNotNull { idx, art ->
            if (isPlaceholderDescription(art.description) && !art.doi.isNullOrBlank()) {
                idx to art.doi.trim()
            } else null
        }
        missingForCrossref.chunked(CROSSREF_BATCH_SIZE).forEach { chunk ->
            val byDoi = runCatching { fetchCrossrefAbstractsBatch(chunk.map { it.second }) }.getOrNull()
                ?: return@forEach
            chunk.forEach { (idx, doi) ->
                val found = byDoi[doi.lowercase()]
                if (!found.isNullOrBlank()) {
                    updated[idx] = updated[idx].copy(description = found)
                }
            }
        }

        // 3. PubMed E-utilities batch fallback for remaining missing abstracts (by PMID)
        val missingForPubMed = updated.mapIndexedNotNull { idx, art ->
            if (isPlaceholderDescription(art.description) && !art.pmid.isNullOrBlank()) {
                idx to art.pmid.trim()
            } else null
        }
        missingForPubMed.chunked(PUBMED_BATCH_SIZE).forEach { chunk ->
            val byPmid = runCatching { fetchPubMedAbstracts(chunk.map { it.second }) }.getOrNull()
                ?: return@forEach
            chunk.forEach { (idx, pmid) ->
                val found = byPmid[pmid]
                if (!found.isNullOrBlank()) {
                    updated[idx] = updated[idx].copy(description = found)
                }
            }
        }

        // 4. Europe PMC fullTextXML fallback for Open Access / PMC articles (abstract or opening excerpt)
        val missingForEpmcFullText = updated.mapIndexedNotNull { idx, art ->
            if (isPlaceholderDescription(art.description) && !art.pmcid.isNullOrBlank()) {
                idx to art.pmcid.trim()
            } else null
        }.take(EPMC_FULLTEXT_MAX_LOOKUPS)
        missingForEpmcFullText.forEach { (idx, pmcid) ->
            val found = runCatching { fetchEuropePmcFullTextAbstractOrExcerpt(pmcid) }.getOrNull()
            if (!found.isNullOrBlank()) {
                updated[idx] = updated[idx].copy(description = found)
            }
        }

        // 5. OpenAlex batch fallback for any remaining missing abstracts (by DOI)
        val missingForOpenAlex = updated.mapIndexedNotNull { idx, art ->
            if (isPlaceholderDescription(art.description) && !art.doi.isNullOrBlank()) {
                idx to art.doi.trim()
            } else null
        }
        missingForOpenAlex.chunked(OPENALEX_BATCH_SIZE).forEach { chunk ->
            val byDoi = runCatching { fetchOpenAlexAbstracts(chunk.map { it.second }) }.getOrNull()
                ?: return@forEach
            chunk.forEach { (idx, doi) ->
                val found = byDoi[doi.lowercase()]
                if (!found.isNullOrBlank()) {
                    updated[idx] = updated[idx].copy(description = found)
                }
            }
        }

        // 6. Semantic Scholar TLDR fallback if no formal abstract or excerpt was recovered
        tldrByIndex.forEach { (idx, tldr) ->
            if (isPlaceholderDescription(updated[idx].description)) {
                updated[idx] = updated[idx].copy(description = "Summary: $tldr")
            }
        }

        updated
    }

    private fun buildLookupId(article: Article): String? {
        val doi = article.doi?.trim()?.takeIf { it.isNotEmpty() }
        if (doi != null) return "DOI:$doi"
        val pmid = article.pmid?.trim()?.takeIf { it.isNotEmpty() }
        if (pmid != null) return "PMID:$pmid"
        return null
    }

    private fun fetchBatch(paperIds: List<String>): List<S2BatchPaperDto?> {
        val url = batchUrl.toHttpUrl().newBuilder()
            .addQueryParameter("fields", FIELDS)
            .build()
        val payload = json.encodeToString(S2BatchRequest(ids = paperIds))
        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Semantic Scholar HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            return json.decodeFromString<List<S2BatchPaperDto?>>(body)
        }
    }

    private fun fetchCrossrefAbstractsBatch(dois: List<String>): Map<String, String> {
        val filter = dois.joinToString(",") { "doi:${it.lowercase()}" }
        val url = crossrefWorksUrl.toHttpUrl().newBuilder()
            .addQueryParameter("filter", filter)
            .addQueryParameter("select", "DOI,abstract")
            .addQueryParameter("rows", dois.size.toString())
            .addQueryParameter("mailto", POLITE_POOL_MAILTO)
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Crossref HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyMap()
            return json.decodeFromString<CrossrefBatchResponse>(body).message?.items.orEmpty()
                .mapNotNull { item ->
                    val doi = item.doi?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                        ?: return@mapNotNull null
                    val abstract = cleanAbstract(item.abstractText).takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    doi to abstract
                }.toMap()
        }
    }

    private fun fetchPubMedAbstracts(pmids: List<String>): Map<String, String> {
        val url = pubMedEfetchUrl.toHttpUrl().newBuilder()
            .addQueryParameter("db", "pubmed")
            .addQueryParameter("id", pmids.joinToString(","))
            .addQueryParameter("retmode", "xml")
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/xml")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("PubMed E-utilities HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            return parsePubMedAbstractsXml(body)
        }
    }

    private fun fetchEuropePmcFullTextAbstractOrExcerpt(pmcid: String): String? {
        val normalizedId = pmcid.trim().uppercase()
        val url = epmcFullTextBaseUrl.toHttpUrl().newBuilder()
            .addPathSegment(normalizedId)
            .addPathSegment("fullTextXML")
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/xml")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            return parseEuropePmcFullTextXml(body)
        }
    }

    private fun fetchOpenAlexAbstracts(dois: List<String>): Map<String, String> {
        val filter = "doi:" + dois.joinToString("|") { it.lowercase() }
        val url = openAlexWorksUrl.toHttpUrl().newBuilder()
            .addQueryParameter("filter", filter)
            .addQueryParameter("select", "doi,abstract_inverted_index")
            .addQueryParameter("per-page", dois.size.toString())
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("OpenAlex HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyMap()
            return json.decodeFromString<OpenAlexWorksResponse>(body).results.mapNotNull { work ->
                val doi = work.doi
                    ?.removePrefix("https://doi.org/")
                    ?.removePrefix("http://doi.org/")
                    ?.trim()
                    ?.lowercase()
                    ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val abstract = reconstructOpenAlexAbstract(work.abstractInvertedIndex)
                    .takeIf { it.isNotBlank() } ?: return@mapNotNull null
                doi to abstract
            }.toMap()
        }
    }
}

@Serializable
private data class S2BatchRequest(
    val ids: List<String>
)

@Serializable
private data class S2BatchPaperDto(
    val paperId: String? = null,
    val authors: List<S2AuthorDto> = emptyList(),
    @SerialName("abstract") val abstractText: String? = null,
    val tldr: S2TldrDto? = null
)

@Serializable
private data class S2TldrDto(
    val text: String? = null
)

@Serializable
private data class S2AuthorDto(
    val authorId: String? = null,
    val name: String? = null,
    val url: String? = null,
    val hIndex: Int? = null
)

@Serializable
private data class OpenAlexWorksResponse(
    val results: List<OpenAlexWorkDto> = emptyList()
)

@Serializable
private data class OpenAlexWorkDto(
    val doi: String? = null,
    @SerialName("abstract_inverted_index") val abstractInvertedIndex: Map<String, List<Int>>? = null
)

@Serializable
private data class CrossrefBatchResponse(
    val message: CrossrefBatchMessage? = null
)

@Serializable
private data class CrossrefBatchMessage(
    val items: List<CrossrefBatchItem> = emptyList()
)

@Serializable
private data class CrossrefBatchItem(
    @SerialName("DOI") val doi: String? = null,
    @SerialName("abstract") val abstractText: String? = null
)
