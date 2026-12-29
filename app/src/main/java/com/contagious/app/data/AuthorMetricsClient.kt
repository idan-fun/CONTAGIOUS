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
 * using the free Semantic Scholar Academic Graph batch API (no API key required).
 */
class AuthorMetricsClient(
    private val batchUrl: String = "https://api.semanticscholar.org/graph/v1/paper/batch",
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
    private val openAlexWorksUrl: String = "https://api.openalex.org/works",
    private val pubMedEfetchUrl: String = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/efetch.fcgi",
    private val crossrefWorksUrl: String = "https://api.crossref.org/works"
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val BATCH_SIZE = 100
        private const val FIELDS = "authors.authorId,authors.name,authors.url,authors.hIndex,abstract"
        private const val OPENALEX_BATCH_SIZE = 40
        private const val PUBMED_BATCH_SIZE = 50
        private const val CROSSREF_MAX_LOOKUPS = 15
        private const val USER_AGENT = "CONTAGIOUS-Android/1.0 (Infectious Diseases Research Feed)"
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val MULTI_SPACE_REGEX = Regex("\\s+")
        private val SPACE_BEFORE_PUNCT_REGEX = Regex("\\s+([.,;:!?])")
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

        fun isPlaceholderDescription(text: String): Boolean =
            text.trim().isEmpty() || text.trim().startsWith("Recently published in ")

        internal fun cleanAbstract(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            return raw
                .replace(Regex("</?(?:jats:)?(?:p|title|sec|br\\s*/?)>", RegexOption.IGNORE_CASE), "\n")
                .replace(HTML_TAG_REGEX, " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&nbsp;", " ")
                .lines()
                .map {
                    it.replace(MULTI_SPACE_REGEX, " ")
                        .replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
                        .trim()
                }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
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
    }

    suspend fun enrichFirstAuthors(articles: List<Article>): List<Article> = withContext(Dispatchers.IO) {
        if (articles.isEmpty()) return@withContext articles

        val updated = articles.toMutableList()

        // 1. Semantic Scholar batch lookup (h-index, profile URL, abstract)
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
                updated[articleIndex] = existing.copy(
                    firstAuthorProfileUrl = resolvedProfileUrl,
                    firstAuthorHIndex = firstAuthor?.hIndex ?: existing.firstAuthorHIndex,
                    description = if (isPlaceholderDescription(existing.description)) {
                        cleanAbstract(paper.abstractText).ifBlank { existing.description }
                    } else {
                        existing.description
                    }
                )
            }
        }

        // 2. OpenAlex batch fallback for remaining missing abstracts (by DOI)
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

        // 4. Crossref DOI fallback for a small batch of remaining missing abstracts
        val missingForCrossref = updated.mapIndexedNotNull { idx, art ->
            if (isPlaceholderDescription(art.description) && !art.doi.isNullOrBlank()) {
                idx to art.doi.trim()
            } else null
        }.take(CROSSREF_MAX_LOOKUPS)
        missingForCrossref.forEach { (idx, doi) ->
            val found = runCatching { fetchCrossrefAbstract(doi) }.getOrNull()
            if (!found.isNullOrBlank()) {
                updated[idx] = updated[idx].copy(description = found)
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

    private fun fetchCrossrefAbstract(doi: String): String? {
        val url = crossrefWorksUrl.toHttpUrl().newBuilder()
            .addPathSegments(doi)
            .build()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return null
            val raw = json.decodeFromString<CrossrefWorkResponse>(body).message?.abstractText
            return cleanAbstract(raw).takeIf { it.isNotBlank() }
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
    @SerialName("abstract") val abstractText: String? = null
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
private data class CrossrefWorkResponse(
    val message: CrossrefWorkMessage? = null
)

@Serializable
private data class CrossrefWorkMessage(
    @SerialName("abstract") val abstractText: String? = null
)
