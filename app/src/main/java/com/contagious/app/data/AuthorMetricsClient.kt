package com.contagious.app.data

import com.contagious.app.model.Article
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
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
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val BATCH_SIZE = 100
        private const val FIELDS = "authors.authorId,authors.name,authors.url,authors.hIndex"
    }

    suspend fun enrichFirstAuthors(articles: List<Article>): List<Article> = withContext(Dispatchers.IO) {
        if (articles.isEmpty()) return@withContext articles

        // Map each lookup-eligible article index to its Semantic Scholar external paper ID
        val indexedLookupIds = articles.mapIndexedNotNull { index, article ->
            if (article.firstAuthorHIndex != null && !article.firstAuthorProfileUrl.isNullOrBlank()) {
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
                val firstAuthor = paper.authors.firstOrNull() ?: return@forEachIndexed
                val existing = updated[articleIndex]
                val resolvedProfileUrl = firstAuthor.url?.takeIf { it.isNotBlank() }
                    ?: firstAuthor.authorId?.takeIf { it.isNotBlank() }
                        ?.let { "https://www.semanticscholar.org/author/$it" }
                    ?: existing.firstAuthorProfileUrl
                updated[articleIndex] = existing.copy(
                    firstAuthorProfileUrl = resolvedProfileUrl,
                    firstAuthorHIndex = firstAuthor.hIndex ?: existing.firstAuthorHIndex
                )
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
}

@Serializable
private data class S2BatchRequest(
    val ids: List<String>
)

@Serializable
private data class S2BatchPaperDto(
    val paperId: String? = null,
    val authors: List<S2AuthorDto> = emptyList()
)

@Serializable
private data class S2AuthorDto(
    val authorId: String? = null,
    val name: String? = null,
    val url: String? = null,
    val hIndex: Int? = null
)
