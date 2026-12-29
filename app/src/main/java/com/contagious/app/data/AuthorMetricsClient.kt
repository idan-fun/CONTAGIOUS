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
    private val openAlexWorksUrl: String = "https://api.openalex.org/works"
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val BATCH_SIZE = 100
        private const val FIELDS = "authors.authorId,authors.name,authors.url,authors.hIndex,abstract"
        private const val OPENALEX_BATCH_SIZE = 40
        fun isPlaceholderDescription(text: String): Boolean = text.trim().isEmpty() || text.trim().startsWith("Recently published in ")
        internal fun cleanAbstract(raw: String?): String = raw?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        internal fun reconstructOpenAlexAbstract(invertedIndex: Map<String, List<Int>>?): String = if (invertedIndex.isNullOrEmpty()) "" else cleanAbstract(invertedIndex.flatMap { (word, positions) -> positions.map { it to word } }.sortedBy { it.first }.joinToString(" ") { it.second })
    }

    suspend fun enrichFirstAuthors(articles: List<Article>): List<Article> = withContext(Dispatchers.IO) {
        if (articles.isEmpty()) return@withContext articles

        // Map each lookup-eligible article index to its Semantic Scholar external paper ID
        val indexedLookupIds = articles.mapIndexedNotNull { index, article ->
            if (!isPlaceholderDescription(article.description) && article.firstAuthorHIndex != null && !article.firstAuthorProfileUrl.isNullOrBlank()) {
                return@mapIndexedNotNull null
            }
            val externalId = buildLookupId(article) ?: return@mapIndexedNotNull null
            index to externalId
        }
        if (indexedLookupIds.isEmpty()) return@withContext articles

        val updated = articles.toMutableList()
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
                    description = if (isPlaceholderDescription(existing.description)) cleanAbstract(paper.abstractText).ifBlank { existing.description } else existing.description
                )
            }
        }
        val missingAbstracts = updated.mapIndexedNotNull { idx, art -> if (isPlaceholderDescription(art.description) && !art.doi.isNullOrBlank()) idx to art.doi.trim() else null }; missingAbstracts.chunked(OPENALEX_BATCH_SIZE).forEach { chunk -> val byDoi = runCatching { fetchOpenAlexAbstracts(chunk.map { it.second }) }.getOrNull() ?: return@forEach; chunk.forEach { (idx, doi) -> val found = byDoi[doi.lowercase()]; if (!found.isNullOrBlank()) updated[idx] = updated[idx].copy(description = found) } }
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
            .header("User-Agent", "CONTAGIOUS-Android/1.0 (Infectious Diseases Research Feed)")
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
    private fun fetchOpenAlexAbstracts(dois: List<String>): Map<String, String> { val filter = "doi:" + dois.joinToString("|") { "https://doi.org/${it.lowercase()}" }; val url = openAlexWorksUrl.toHttpUrl().newBuilder().addQueryParameter("filter", filter).addQueryParameter("select", "doi,abstract_inverted_index").addQueryParameter("per-page", dois.size.toString()).build(); val request = Request.Builder().url(url).get().header("Accept", "application/json").header("User-Agent", "CONTAGIOUS-Android/1.0 (Infectious Diseases Research Feed)").build(); httpClient.newCall(request).execute().use { response -> if (!response.isSuccessful) throw IllegalStateException("OpenAlex HTTP ${response.code}"); val body = response.body?.string().orEmpty(); if (body.isBlank()) return emptyMap(); return json.decodeFromString<OpenAlexWorksResponse>(body).results.mapNotNull { w -> val d = w.doi?.removePrefix("https://doi.org/")?.removePrefix("http://doi.org/")?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null; val a = reconstructOpenAlexAbstract(w.abstractInvertedIndex).takeIf { it.isNotBlank() } ?: return@mapNotNull null; d to a }.toMap() } }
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
@Serializable private data class OpenAlexWorksResponse(val results: List<OpenAlexWorkDto> = emptyList())
@Serializable private data class OpenAlexWorkDto(val doi: String? = null, @SerialName("abstract_inverted_index") val abstractInvertedIndex: Map<String, List<Int>>? = null)
